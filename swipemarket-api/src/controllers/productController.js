const db = require('../db');
const storageService = require('../services/storageService');
const { haversineKm, rankProducts } = require('../services/recommendationService');
const { ApiError } = require('../middleware/auth');

function baseProductSelect(userIdParamIdx) {
  return `
    SELECT p.id, p.seller_id, p.category_id, p.title, p.description,
           p.price_mxn::float AS price_mxn, p.tags, p.status, p.created_at,
           c.name AS category_name, c.slug AS category_slug,
           COALESCE(sp.display_name, u.full_name) AS seller_name,
           (sp.status = 'approved') AS is_seller_verified,
           u.zone_id AS seller_zone_id,
           z.name AS zone_name, z.lat AS zone_lat, z.lng AS zone_lng,
           COALESCE((SELECT ROUND(AVG(r.user_rating)::numeric, 1)::float FROM reviews r WHERE r.target_user_id = p.seller_id), 4.8) AS seller_rating,
           (SELECT COUNT(*)::int FROM reviews r WHERE r.target_user_id = p.seller_id) AS seller_reviews_count,
           COALESCE((SELECT json_agg(pi.url ORDER BY pi.sort_order) FROM product_images pi WHERE pi.product_id = p.id), '[]') AS images,
           ${userIdParamIdx ? `EXISTS(SELECT 1 FROM swipes sw WHERE sw.user_id = $${userIdParamIdx} AND sw.product_id = p.id AND sw.direction = 'like')` : 'FALSE'} AS is_favorite
    FROM products p
    JOIN categories c ON c.id = p.category_id
    JOIN users u ON u.id = p.seller_id
    LEFT JOIN seller_profiles sp ON sp.user_id = u.id
    LEFT JOIN zones z ON z.id = u.zone_id
  `;
}

function attachDistance(rows, reqUser) {
  return rows.map((r) => {
    const km = reqUser && reqUser.zone_lat != null && r.zone_lat != null
      ? haversineKm(reqUser.zone_lat, reqUser.zone_lng, r.zone_lat, r.zone_lng)
      : null;
    const distanceLabel = km === null ? (r.zone_name || 'Tu zona') : (km < 1 ? 'En tu zona (< 1 km)' : `A ${km} km`);
    return {
      ...r,
      distance_km: km,
      distance_label: distanceLabel,
    };
  });
}

async function listFeed(req, res, next) {
  try {
    const page = Math.max(1, Number(req.query.page || 1));
    const limit = Math.min(50, Math.max(1, Number(req.query.limit || 20)));
    const category = req.query.category ? String(req.query.category).trim().toLowerCase() : null;
    const search = req.query.q ? String(req.query.q).trim().toLowerCase() : null;
    const sort = String(req.query.sort || 'recommended').toLowerCase();
    const minPrice = req.query.min_price !== undefined && req.query.min_price !== '' ? Number(req.query.min_price) : null;
    const maxPrice = req.query.max_price !== undefined && req.query.max_price !== '' ? Number(req.query.max_price) : null;
    const maxKm = req.query.max_km !== undefined && req.query.max_km !== '' ? Number(req.query.max_km) : null;
    const verifiedOnly = String(req.query.verified_only || 'false') === 'true';

    const params = [];
    let userParamIdx = null;
    if (req.user) {
      params.push(req.user.id);
      userParamIdx = params.length;
    }

    const where = ["p.status = 'approved'", 'u.is_suspended = FALSE'];
    if (category && category !== 'all' && category !== 'todos') {
      params.push(category);
      where.push(`c.slug = $${params.length}`);
    }
    if (search) {
      params.push(`%${search}%`);
      const idx = params.length;
      where.push(`(LOWER(p.title) LIKE $${idx} OR LOWER(p.description) LIKE $${idx} OR EXISTS (SELECT 1 FROM unnest(p.tags) t WHERE LOWER(t) LIKE $${idx}))`);
    }
    if (minPrice !== null && !Number.isNaN(minPrice)) {
      params.push(minPrice);
      where.push(`p.price_mxn >= $${params.length}`);
    }
    if (maxPrice !== null && !Number.isNaN(maxPrice)) {
      params.push(maxPrice);
      where.push(`p.price_mxn <= $${params.length}`);
    }
    if (verifiedOnly) {
      where.push(`sp.status = 'approved'`);
    }

    const sql = `${baseProductSelect(userParamIdx)} WHERE ${where.join(' AND ')}`;
    const raw = (await db.query(sql, params)).rows;
    let items = attachDistance(raw, req.user);

    if (maxKm !== null && !Number.isNaN(maxKm)) {
      items = items.filter((it) => it.distance_km === null || it.distance_km <= maxKm);
    }

    if (sort === 'price_asc') {
      items.sort((a, b) => a.price_mxn - b.price_mxn);
    } else if (sort === 'price_desc') {
      items.sort((a, b) => b.price_mxn - a.price_mxn);
    } else if (sort === 'recent') {
      items.sort((a, b) => new Date(b.created_at) - new Date(a.created_at));
    } else {
      items = await rankProducts(req.user?.id, req.user?.zone_id, items, { applyExploration: false });
    }

    const start = (page - 1) * limit;
    const slice = items.slice(start, start + limit);
    res.json({
      success: true,
      data: slice,
      meta: { page, limit, total: items.length, hasMore: start + limit < items.length },
    });
  } catch (err) {
    next(err);
  }
}

async function listSwipeDeck(req, res, next) {
  try {
    const limit = Math.min(25, Math.max(1, Number(req.query.limit || 10)));
    const category = req.query.category ? String(req.query.category).trim().toLowerCase() : null;

    const params = [req.user.id];
    const where = [
      "p.status = 'approved'",
      'u.is_suspended = FALSE',
      'p.seller_id != $1',
      `NOT EXISTS (SELECT 1 FROM swipes sw WHERE sw.user_id = $1 AND sw.product_id = p.id AND sw.revisited = FALSE)`,
    ];
    if (category && category !== 'all' && category !== 'todos') {
      params.push(category);
      where.push(`c.slug = $${params.length}`);
    }

    const sql = `${baseProductSelect(1)} WHERE ${where.join(' AND ')}`;
    const raw = (await db.query(sql, params)).rows;
    const withDist = attachDistance(raw, req.user);
    const ranked = await rankProducts(req.user.id, req.user.zone_id, withDist, { applyExploration: !category || category === 'all' });

    res.json({
      success: true,
      data: ranked.slice(0, limit),
      meta: { page: 1, limit, total: ranked.length, hasMore: ranked.length > limit },
    });
  } catch (err) {
    next(err);
  }
}

async function getProductDetail(req, res, next) {
  try {
    const params = [req.params.id];
    let userParamIdx = null;
    if (req.user) {
      params.push(req.user.id);
      userParamIdx = params.length;
    }

    const rows = (await db.query(`${baseProductSelect(userParamIdx)} WHERE p.id = $1`, params)).rows;
    if (!rows.length) throw new ApiError(404, 'NOT_FOUND', 'Producto no encontrado');
    const item = attachDistance(rows, req.user)[0];
    res.json({ success: true, data: item });
  } catch (err) {
    next(err);
  }
}

async function createProduct(req, res, next) {
  try {
    // Regla de negocio: solo vendedores aprobados pueden publicar (SELLER_NOT_APPROVED 403)
    const sp = (await db.query('SELECT status FROM seller_profiles WHERE user_id = $1', [req.user.id])).rows[0];
    if (!sp || sp.status !== 'approved') {
      throw new ApiError(403, 'SELLER_NOT_APPROVED', 'Tu cuenta de vendedor aún debe ser aprobada por el administrador para publicar');
    }

    const title = String(req.body.title || '').trim();
    const description = String(req.body.description || '').trim();
    const price = Number(req.body.price_mxn ?? req.body.price ?? 0);
    const categorySlug = String(req.body.category_slug || req.body.category || '').trim().toLowerCase();
    const categoryIdInput = req.body.category_id ? Number(req.body.category_id) : null;
    const clientLocalId = req.body.client_local_id ? String(req.body.client_local_id).trim() : null;

    const fields = {};
    if (title.length < 3) fields.title = 'Escribe un título descriptivo (mínimo 3 caracteres)';
    if (description.length < 10) fields.description = 'Describe tu producto con al menos 10 caracteres';
    if (Number.isNaN(price) || price <= 0) fields.price_mxn = 'Ingresa un precio de referencia válido en MXN';
    if (Object.keys(fields).length) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Revisa los datos del producto', fields);
    }

    // Idempotencia para sincronización offline→nube
    if (clientLocalId) {
      const existing = (await db.query('SELECT id, status, title FROM products WHERE client_local_id = $1', [clientLocalId])).rows[0];
      if (existing) {
        return res.status(200).json({ success: true, data: existing });
      }
    }

    let categoryId = categoryIdInput;
    if (!categoryId) {
      const cat = (await db.query('SELECT id FROM categories WHERE slug = $1', [categorySlug || 'ropa'])).rows[0];
      categoryId = cat ? cat.id : 1;
    }

    let tags = [];
    if (Array.isArray(req.body.tags)) {
      tags = req.body.tags.map((t) => String(t).trim().toLowerCase()).filter(Boolean).slice(0, 8);
    } else if (typeof req.body.tags === 'string' && req.body.tags.trim()) {
      tags = req.body.tags.split(',').map((t) => t.trim().toLowerCase()).filter(Boolean).slice(0, 8);
    }

    const created = (await db.query(
      `INSERT INTO products (client_local_id, seller_id, category_id, title, description, price_mxn, tags, status)
       VALUES ($1, $2, $3, $4, $5, $6, $7, 'pending')
       RETURNING id, seller_id, category_id, title, description, price_mxn::float AS price_mxn, tags, status, created_at`,
      [clientLocalId, req.user.id, categoryId, title, description, price, tags]
    )).rows[0];

    const savedUrls = [];
    if (Array.isArray(req.files) && req.files.length) {
      for (let i = 0; i < Math.min(5, req.files.length); i++) {
        const f = req.files[i];
        const saved = await storageService.saveFile({
          ownerId: req.user.id, scope: 'product', buffer: f.buffer, mimeType: f.mimetype, filename: f.originalname,
        });
        const url = `/media/${saved.id}`;
        await db.query(
          `INSERT INTO product_images (product_id, file_id, url, sort_order) VALUES ($1, $2, $3, $4)`,
          [created.id, saved.id, url, i]
        );
        savedUrls.push(url);
      }
    } else if (Array.isArray(req.body.images_base64)) {
      for (let i = 0; i < Math.min(5, req.body.images_base64.length); i++) {
        const b64 = req.body.images_base64[i];
        if (!b64) continue;
        const saved = await storageService.saveBase64({
          ownerId: req.user.id, scope: 'product', base64: b64, mimeType: 'image/jpeg', filename: `prod_${i}.jpg`,
        });
        const url = `/media/${saved.id}`;
        await db.query(
          `INSERT INTO product_images (product_id, file_id, url, sort_order) VALUES ($1, $2, $3, $4)`,
          [created.id, saved.id, url, i]
        );
        savedUrls.push(url);
      }
    }

    res.status(201).json({ success: true, data: { ...created, images: savedUrls } });
  } catch (err) {
    next(err);
  }
}

async function updateProduct(req, res, next) {
  try {
    const product = (await db.query('SELECT * FROM products WHERE id = $1', [req.params.id])).rows[0];
    if (!product) throw new ApiError(404, 'NOT_FOUND', 'Producto no encontrado');
    if (product.seller_id !== req.user.id && req.user.role !== 'admin') {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'Solo el dueño del producto puede editarlo');
    }

    const title = req.body.title ? String(req.body.title).trim() : product.title;
    const description = req.body.description ? String(req.body.description).trim() : product.description;
    const price = req.body.price_mxn !== undefined ? Number(req.body.price_mxn) : product.price_mxn;
    const nextStatus = product.status === 'rejected' ? 'pending' : (req.body.status === 'paused' ? 'paused' : product.status);

    const updated = (await db.query(
      `UPDATE products SET title = $1, description = $2, price_mxn = $3, status = $4, rejection_reason = NULL
       WHERE id = $5
       RETURNING id, title, description, price_mxn::float AS price_mxn, status`,
      [title, description, price, nextStatus, product.id]
    )).rows[0];

    res.json({ success: true, data: updated });
  } catch (err) {
    next(err);
  }
}

module.exports = { listFeed, listSwipeDeck, getProductDetail, createProduct, updateProduct };

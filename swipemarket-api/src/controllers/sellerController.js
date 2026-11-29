const db = require('../db');
const storageService = require('../services/storageService');
const { ApiError } = require('../middleware/auth');

async function applySeller(req, res, next) {
  try {
    const displayName = String(req.body.display_name || req.body.displayName || '').trim();
    const phone = String(req.body.phone || '').trim();
    const bio = String(req.body.bio || '').trim().slice(0, 150);
    const docType = String(req.body.doc_type || req.body.docType || 'INE').toUpperCase();

    const fields = {};
    if (displayName.length < 2) fields.display_name = 'Ingresa tu nombre público o de tienda';
    if (phone.replace(/\D/g, '').length < 8) fields.phone = 'Ingresa un teléfono de contacto válido';
    if (!['INE', 'PASAPORTE'].includes(docType)) fields.doc_type = 'Usa INE o PASAPORTE';
    if (Object.keys(fields).length) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Revisa los datos de vendedor', fields);
    }

    let frontFileId = null;
    let backFileId = null;

    if (req.files && req.files.front && req.files.front[0]) {
      const f = req.files.front[0];
      const saved = await storageService.saveFile({
        ownerId: req.user.id, scope: 'id_doc', buffer: f.buffer, mimeType: f.mimetype, filename: f.originalname,
      });
      frontFileId = saved.id;
    } else if (req.body.front_base64) {
      const saved = await storageService.saveBase64({
        ownerId: req.user.id, scope: 'id_doc', base64: req.body.front_base64,
        mimeType: req.body.front_mime || 'image/jpeg', filename: 'id_front.jpg',
      });
      frontFileId = saved.id;
    }

    if (req.files && req.files.back && req.files.back[0]) {
      const f = req.files.back[0];
      const saved = await storageService.saveFile({
        ownerId: req.user.id, scope: 'id_doc', buffer: f.buffer, mimeType: f.mimetype, filename: f.originalname,
      });
      backFileId = saved.id;
    } else if (req.body.back_base64) {
      const saved = await storageService.saveBase64({
        ownerId: req.user.id, scope: 'id_doc', base64: req.body.back_base64,
        mimeType: req.body.back_mime || 'image/jpeg', filename: 'id_back.jpg',
      });
      backFileId = saved.id;
    }

    const row = (await db.query(
      `INSERT INTO seller_profiles (user_id, display_name, phone, bio, doc_type, front_file_id, back_file_id, status, rejection_reason, updated_at)
       VALUES ($1, $2, $3, $4, $5, $6, $7, 'pending', NULL, NOW())
       ON CONFLICT (user_id) DO UPDATE SET
         display_name = EXCLUDED.display_name,
         phone = EXCLUDED.phone,
         bio = EXCLUDED.bio,
         doc_type = EXCLUDED.doc_type,
         front_file_id = COALESCE(EXCLUDED.front_file_id, seller_profiles.front_file_id),
         back_file_id = COALESCE(EXCLUDED.back_file_id, seller_profiles.back_file_id),
         status = 'pending',
         rejection_reason = NULL,
         updated_at = NOW()
       RETURNING user_id, display_name, bio, doc_type, status, rejection_reason, updated_at`,
      [req.user.id, displayName, phone, bio, docType, frontFileId, backFileId]
    )).rows[0];

    res.status(201).json({ success: true, data: row });
  } catch (err) {
    next(err);
  }
}

async function getSellerStatus(req, res, next) {
  try {
    const row = (await db.query(
      `SELECT user_id, display_name, bio, doc_type,
              (front_file_id IS NOT NULL) AS has_front,
              (back_file_id IS NOT NULL) AS has_back,
              status, rejection_reason, reviewed_at, updated_at
       FROM seller_profiles WHERE user_id = $1`,
      [req.user.id]
    )).rows[0];

    res.json({
      success: true,
      data: row || { user_id: req.user.id, status: 'not_submitted', display_name: req.user.full_name, bio: '' },
    });
  } catch (err) {
    next(err);
  }
}

async function getMyProducts(req, res, next) {
  try {
    const status = req.query.status ? String(req.query.status).toLowerCase() : null;
    const params = [req.user.id];
    let filterSql = '';
    if (status && ['pending', 'approved', 'rejected', 'paused'].includes(status)) {
      params.push(status);
      filterSql = ` AND p.status = $${params.length}`;
    }

    const rows = (await db.query(
      `SELECT p.id, p.title, p.description, p.price_mxn::float AS price_mxn, p.tags, p.status,
              p.rejection_reason, p.created_at, c.id AS category_id, c.name AS category_name, c.slug AS category_slug,
              COALESCE((SELECT json_agg(pi.url ORDER BY pi.sort_order) FROM product_images pi WHERE pi.product_id = p.id), '[]') AS images
       FROM products p
       JOIN categories c ON c.id = p.category_id
       WHERE p.seller_id = $1 ${filterSql}
       ORDER BY p.created_at DESC`,
      params
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function getPublicSeller(req, res, next) {
  try {
    const sellerId = req.params.id;
    // NUNCA devolvemos el teléfono al comprador (sección 9.3)
    const seller = (await db.query(
      `SELECT u.id, COALESCE(sp.display_name, u.full_name) AS display_name,
              COALESCE(sp.bio, '') AS bio,
              (sp.status = 'approved') AS is_verified,
              z.name AS zone_name, z.state AS zone_state,
              u.created_at,
              (SELECT COUNT(*)::int FROM deals d WHERE d.seller_id = u.id AND d.status = 'confirmed') AS confirmed_deals,
              (SELECT COALESCE(ROUND(AVG(r.user_rating)::numeric, 1), 0)::float FROM reviews r WHERE r.target_user_id = u.id) AS rating_avg,
              (SELECT COUNT(*)::int FROM reviews r WHERE r.target_user_id = u.id) AS reviews_count
       FROM users u
       LEFT JOIN seller_profiles sp ON sp.user_id = u.id
       LEFT JOIN zones z ON z.id = u.zone_id
       WHERE u.id = $1`,
      [sellerId]
    )).rows[0];

    if (!seller) throw new ApiError(404, 'NOT_FOUND', 'Vendedor no encontrado');

    const products = (await db.query(
      `SELECT p.id, p.title, p.description, p.price_mxn::float AS price_mxn, p.tags, p.created_at,
              c.name AS category_name, c.slug AS category_slug,
              COALESCE((SELECT json_agg(pi.url ORDER BY pi.sort_order) FROM product_images pi WHERE pi.product_id = p.id), '[]') AS images
       FROM products p
       JOIN categories c ON c.id = p.category_id
       WHERE p.seller_id = $1 AND p.status = 'approved'
       ORDER BY p.created_at DESC`,
      [sellerId]
    )).rows;

    const reviews = (await db.query(
      `SELECT r.id, r.user_rating, r.product_rating, r.tags, r.comment, r.created_at,
              u.full_name AS author_name
       FROM reviews r
       JOIN users u ON u.id = r.author_id
       WHERE r.target_user_id = $1
       ORDER BY r.created_at DESC LIMIT 20`,
      [sellerId]
    )).rows;

    res.json({ success: true, data: { seller, products, reviews } });
  } catch (err) {
    next(err);
  }
}

module.exports = { applySeller, getSellerStatus, getMyProducts, getPublicSeller };

const db = require('../db');
const { applyPreferenceDelta, haversineKm } = require('../services/recommendationService');
const { ApiError } = require('../middleware/auth');

async function recordSwipe(req, res, next) {
  try {
    const productId = String(req.body.product_id || req.body.productId || '').trim();
    const direction = String(req.body.direction || '').toLowerCase();

    if (!productId || !['like', 'dislike'].includes(direction)) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Indica producto y dirección válida (like o dislike)');
    }

    const prod = (await db.query('SELECT id FROM products WHERE id = $1', [productId])).rows[0];
    if (!prod) throw new ApiError(404, 'NOT_FOUND', 'Producto no encontrado');

    await db.query(
      `INSERT INTO swipes (user_id, product_id, direction, revisited, created_at)
       VALUES ($1, $2, $3, FALSE, NOW())
       ON CONFLICT (user_id, product_id) DO UPDATE SET
         direction = EXCLUDED.direction,
         revisited = FALSE,
         created_at = NOW()`,
      [req.user.id, productId, direction]
    );

    // Regla 9.4: Like +2 puntos, Dislike -1 punto
    await applyPreferenceDelta(req.user.id, productId, direction === 'like' ? 2 : -1);

    res.status(201).json({ success: true, data: { product_id: productId, direction } });
  } catch (err) {
    next(err);
  }
}

async function listFavorites(req, res, next) {
  try {
    const category = req.query.category ? String(req.query.category).toLowerCase() : null;
    const params = [req.user.id];
    let catSql = '';
    if (category && category !== 'all' && category !== 'todos') {
      params.push(category);
      catSql = ` AND c.slug = $${params.length}`;
    }

    const rows = (await db.query(
      `SELECT p.id, p.seller_id, p.category_id, p.title, p.description,
              p.price_mxn::float AS price_mxn, p.tags, p.status, p.created_at,
              c.name AS category_name, c.slug AS category_slug,
              COALESCE(sp.display_name, u.full_name) AS seller_name,
              (sp.status = 'approved') AS is_seller_verified,
              z.name AS zone_name, z.lat AS zone_lat, z.lng AS zone_lng,
              COALESCE((SELECT ROUND(AVG(r.user_rating)::numeric, 1)::float FROM reviews r WHERE r.target_user_id = p.seller_id), 4.8) AS seller_rating,
              COALESCE((SELECT json_agg(pi.url ORDER BY pi.sort_order) FROM product_images pi WHERE pi.product_id = p.id), '[]') AS images,
              TRUE AS is_favorite,
              sw.created_at AS liked_at
       FROM swipes sw
       JOIN products p ON p.id = sw.product_id
       JOIN categories c ON c.id = p.category_id
       JOIN users u ON u.id = p.seller_id
       LEFT JOIN seller_profiles sp ON sp.user_id = u.id
       LEFT JOIN zones z ON z.id = u.zone_id
       WHERE sw.user_id = $1 AND sw.direction = 'like' AND p.status = 'approved' ${catSql}
       ORDER BY sw.created_at DESC`,
      params
    )).rows;

    const data = rows.map((r) => {
      const km = req.user.zone_lat != null && r.zone_lat != null
        ? haversineKm(req.user.zone_lat, req.user.zone_lng, r.zone_lat, r.zone_lng)
        : null;
      return {
        ...r,
        distance_km: km,
        distance_label: km === null ? (r.zone_name || 'Tu zona') : (km < 1 ? 'En tu zona (< 1 km)' : `A ${km} km`),
      };
    });

    res.json({ success: true, data });
  } catch (err) {
    next(err);
  }
}

async function removeFavorite(req, res, next) {
  try {
    await db.query(
      `DELETE FROM swipes WHERE user_id = $1 AND product_id = $2 AND direction = 'like'`,
      [req.user.id, req.params.productId]
    );
    res.json({ success: true, data: { removed: true } });
  } catch (err) {
    next(err);
  }
}

async function revisitDislikes(req, res, next) {
  try {
    const category = req.body.category ? String(req.body.category).toLowerCase() : null;
    // Las preferencias viven aparte de swipes: repasar descartados NO borra lo aprendido (sección 9.4)
    let result;
    if (category && category !== 'all' && category !== 'todos') {
      result = await db.query(
        `UPDATE swipes sw
         SET revisited = TRUE
         FROM products p JOIN categories c ON c.id = p.category_id
         WHERE sw.product_id = p.id AND sw.user_id = $1 AND sw.direction = 'dislike' AND c.slug = $2`,
        [req.user.id, category]
      );
    } else {
      result = await db.query(
        `UPDATE swipes SET revisited = TRUE WHERE user_id = $1 AND direction = 'dislike'`,
        [req.user.id]
      );
    }
    res.json({ success: true, data: { revisited_count: result.rowCount } });
  } catch (err) {
    next(err);
  }
}

module.exports = { recordSwipe, listFavorites, removeFavorite, revisitDislikes };

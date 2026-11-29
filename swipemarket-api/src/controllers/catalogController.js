const db = require('../db');
const storageService = require('../services/storageService');
const { ApiError } = require('../middleware/auth');

async function getCategories(_req, res, next) {
  try {
    const result = await db.query(
      `SELECT c.id, c.name, c.slug, c.description,
              COUNT(p.id) FILTER (WHERE p.status = 'approved')::int AS product_count
       FROM categories c
       LEFT JOIN products p ON p.category_id = c.id
       GROUP BY c.id
       ORDER BY c.id ASC`
    );
    res.json({ success: true, data: result.rows });
  } catch (err) {
    next(err);
  }
}

async function getZones(_req, res, next) {
  try {
    const result = await db.query(
      `SELECT id, name, state, region, lat, lng FROM zones ORDER BY id ASC`
    );
    res.json({ success: true, data: result.rows });
  } catch (err) {
    next(err);
  }
}

async function getPublicMedia(req, res, next) {
  try {
    const file = await storageService.getFile(req.params.id, 'product');
    if (!file) throw new ApiError(404, 'NOT_FOUND', 'Imagen no encontrada');
    res.setHeader('Content-Type', file.mime_type);
    res.setHeader('Cache-Control', 'public, max-age=604800, immutable');
    res.send(file.data);
  } catch (err) {
    next(err);
  }
}

module.exports = { getCategories, getZones, getPublicMedia };

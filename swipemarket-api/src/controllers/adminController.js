const db = require('../db');
const storageService = require('../services/storageService');
const { ApiError } = require('../middleware/auth');

async function getAdminSummary(_req, res, next) {
  try {
    const row = (await db.query(`
      SELECT
        (SELECT COUNT(*)::int FROM seller_profiles WHERE status = 'pending') AS pending_sellers,
        (SELECT COUNT(*)::int FROM products WHERE status = 'pending') AS pending_products,
        (SELECT COUNT(*)::int FROM reports WHERE status IN ('open', 'in_review')) AS open_reports,
        (SELECT COUNT(*)::int FROM users) AS total_users,
        (SELECT COUNT(*)::int FROM users WHERE is_suspended = TRUE) AS suspended_users
    `)).rows[0];
    res.json({ success: true, data: row });
  } catch (err) {
    next(err);
  }
}

async function listSellers(req, res, next) {
  try {
    const status = String(req.query.status || 'pending').toLowerCase();
    const params = [];
    let where = '';
    if (['pending', 'approved', 'rejected'].includes(status)) {
      params.push(status);
      where = 'WHERE sp.status = $1';
    }

    const rows = (await db.query(
      `SELECT sp.user_id, sp.display_name, sp.phone, sp.bio, sp.doc_type,
              sp.front_file_id, sp.back_file_id, sp.status, sp.rejection_reason,
              sp.reviewed_at, sp.updated_at,
              u.full_name, u.email, z.name AS zone_name, z.state AS zone_state
       FROM seller_profiles sp
       JOIN users u ON u.id = sp.user_id
       LEFT JOIN zones z ON z.id = u.zone_id
       ${where}
       ORDER BY sp.updated_at ASC`,
      params
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function getSellerDocument(req, res, next) {
  try {
    const { id, side } = req.params;
    if (!['front', 'back'].includes(side)) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Indica front o back');
    }
    const sp = (await db.query(
      'SELECT front_file_id, back_file_id FROM seller_profiles WHERE user_id = $1',
      [id]
    )).rows[0];
    if (!sp) throw new ApiError(404, 'NOT_FOUND', 'Solicitud de vendedor no encontrada');

    const fileId = side === 'front' ? sp.front_file_id : sp.back_file_id;
    if (!fileId) throw new ApiError(404, 'NOT_FOUND', 'Documento no cargado');

    const file = await storageService.getFile(fileId, 'id_doc');
    if (!file) throw new ApiError(404, 'NOT_FOUND', 'Archivo de identificación no encontrado');

    res.setHeader('Content-Type', file.mime_type);
    res.setHeader('Cache-Control', 'private, no-store');
    res.send(file.data);
  } catch (err) {
    next(err);
  }
}

async function reviewSeller(req, res, next) {
  try {
    const sellerId = req.params.id;
    const decision = String(req.body.decision || req.body.status || '').toLowerCase();
    const reason = String(req.body.rejection_reason || req.body.reason || '').trim().slice(0, 300);

    if (!['approved', 'rejected'].includes(decision)) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Decisión inválida: usa approved o rejected');
    }
    if (decision === 'rejected' && reason.length < 5) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Indica el motivo del rechazo para que el vendedor pueda corregirlo');
    }

    const updated = (await db.query(
      `UPDATE seller_profiles
       SET status = $1, rejection_reason = $2, reviewed_by = $3, reviewed_at = NOW(), updated_at = NOW()
       WHERE user_id = $4
       RETURNING user_id, display_name, status, rejection_reason, reviewed_at`,
      [decision, decision === 'rejected' ? reason : null, req.user.id, sellerId]
    )).rows[0];

    if (!updated) throw new ApiError(404, 'NOT_FOUND', 'Solicitud de vendedor no encontrada');
    res.json({ success: true, data: updated });
  } catch (err) {
    next(err);
  }
}

async function listProducts(req, res, next) {
  try {
    const status = String(req.query.status || 'pending').toLowerCase();
    const params = [];
    let where = '';
    if (['pending', 'approved', 'rejected', 'paused'].includes(status)) {
      params.push(status);
      where = 'WHERE p.status = $1';
    }

    const rows = (await db.query(
      `SELECT p.id, p.seller_id, p.title, p.description, p.price_mxn::float AS price_mxn,
              p.tags, p.status, p.rejection_reason, p.created_at,
              c.name AS category_name, c.slug AS category_slug,
              COALESCE(sp.display_name, u.full_name) AS seller_name,
              (sp.status = 'approved') AS is_seller_verified,
              z.name AS zone_name,
              COALESCE((SELECT json_agg(pi.url ORDER BY pi.sort_order) FROM product_images pi WHERE pi.product_id = p.id), '[]') AS images
       FROM products p
       JOIN categories c ON c.id = p.category_id
       JOIN users u ON u.id = p.seller_id
       LEFT JOIN seller_profiles sp ON sp.user_id = u.id
       LEFT JOIN zones z ON z.id = u.zone_id
       ${where}
       ORDER BY p.created_at ASC`,
      params
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function reviewProduct(req, res, next) {
  try {
    const productId = req.params.id;
    const decision = String(req.body.decision || req.body.status || '').toLowerCase();
    const reason = String(req.body.rejection_reason || req.body.reason || '').trim().slice(0, 300);

    if (!['approved', 'rejected'].includes(decision)) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Decisión inválida: usa approved o rejected');
    }
    if (decision === 'rejected' && reason.length < 5) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Indica el motivo del rechazo para el vendedor');
    }

    const updated = (await db.query(
      `UPDATE products
       SET status = $1, rejection_reason = $2, reviewed_by = $3, reviewed_at = NOW()
       WHERE id = $4
       RETURNING id, title, status, rejection_reason, reviewed_at`,
      [decision, decision === 'rejected' ? reason : null, req.user.id, productId]
    )).rows[0];

    if (!updated) throw new ApiError(404, 'NOT_FOUND', 'Producto no encontrado');
    res.json({ success: true, data: updated });
  } catch (err) {
    next(err);
  }
}

async function listReports(req, res, next) {
  try {
    const status = req.query.status ? String(req.query.status).toLowerCase() : null;
    const targetType = req.query.target_type ? String(req.query.target_type).toLowerCase() : null;
    const params = [];
    const where = [];
    if (status && ['open', 'in_review', 'resolved', 'dismissed'].includes(status)) {
      params.push(status);
      where.push(`r.status = $${params.length}`);
    }
    if (targetType && ['user', 'product'].includes(targetType)) {
      params.push(targetType);
      where.push(`r.target_type = $${params.length}`);
    }

    const rows = (await db.query(
      `SELECT r.id, r.target_type, r.target_id, r.reason, r.details, r.status,
              r.resolution_note, r.created_at, r.updated_at,
              ur.full_name AS reporter_name,
              CASE
                WHEN r.target_type = 'product' THEN (SELECT title FROM products WHERE id = r.target_id)
                ELSE (SELECT full_name FROM users WHERE id = r.target_id)
              END AS target_label,
              CASE
                WHEN r.target_type = 'product' THEN (SELECT seller_id FROM products WHERE id = r.target_id)
                ELSE r.target_id
              END AS target_user_id
       FROM reports r
       JOIN users ur ON ur.id = r.reporter_id
       ${where.length ? 'WHERE ' + where.join(' AND ') : ''}
       ORDER BY r.created_at DESC`,
      params
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function resolveReport(req, res, next) {
  try {
    const status = String(req.body.status || 'resolved').toLowerCase();
    const note = String(req.body.resolution_note || '').trim().slice(0, 300);
    const suspendTarget = Boolean(req.body.suspend_user);

    if (!['in_review', 'resolved', 'dismissed'].includes(status)) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Estado de reporte inválido');
    }

    const report = (await db.query(
      `UPDATE reports
       SET status = $1, resolution_note = $2, reviewed_by = $3, updated_at = NOW()
       WHERE id = $4
       RETURNING *`,
      [status, note || null, req.user.id, req.params.id]
    )).rows[0];
    if (!report) throw new ApiError(404, 'NOT_FOUND', 'Reporte no encontrado');

    if (suspendTarget) {
      let targetUserId = report.target_id;
      if (report.target_type === 'product') {
        const p = (await db.query('SELECT seller_id FROM products WHERE id = $1', [report.target_id])).rows[0];
        targetUserId = p ? p.seller_id : null;
      }
      if (targetUserId) {
        await db.query(
          `UPDATE users SET is_suspended = TRUE, suspended_reason = $1 WHERE id = $2 AND role != 'admin'`,
          [note || report.reason, targetUserId]
        );
      }
    }

    res.json({ success: true, data: report });
  } catch (err) {
    next(err);
  }
}

async function listUsers(req, res, next) {
  try {
    const q = req.query.q ? String(req.query.q).trim().toLowerCase() : null;
    const role = req.query.role ? String(req.query.role).toLowerCase() : null;
    const suspended = req.query.suspended ? String(req.query.suspended) === 'true' : null;

    const params = [];
    const where = [];
    if (q) {
      params.push(`%${q}%`);
      where.push(`(LOWER(u.full_name) LIKE $${params.length} OR LOWER(u.email) LIKE $${params.length})`);
    }
    if (role && ['client', 'seller', 'admin'].includes(role)) {
      params.push(role);
      where.push(`u.role = $${params.length}`);
    }
    if (suspended !== null) {
      params.push(suspended);
      where.push(`u.is_suspended = $${params.length}`);
    }

    const rows = (await db.query(
      `SELECT u.id, u.full_name, u.email, u.role, u.is_suspended, u.suspended_reason, u.created_at,
              z.name AS zone_name, sp.status AS seller_status,
              (SELECT COUNT(*)::int FROM reports r WHERE r.target_id = u.id) AS reports_count
       FROM users u
       LEFT JOIN zones z ON z.id = u.zone_id
       LEFT JOIN seller_profiles sp ON sp.user_id = u.id
       ${where.length ? 'WHERE ' + where.join(' AND ') : ''}
       ORDER BY u.created_at DESC LIMIT 100`,
      params
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function updateUserStatus(req, res, next) {
  try {
    const isSuspended = Boolean(req.body.is_suspended);
    const reason = String(req.body.reason || '').trim().slice(0, 250);

    const updated = (await db.query(
      `UPDATE users
       SET is_suspended = $1, suspended_reason = $2
       WHERE id = $3 AND role != 'admin'
       RETURNING id, full_name, email, role, is_suspended, suspended_reason`,
      [isSuspended, isSuspended ? (reason || 'Suspensión por moderación') : null, req.params.id]
    )).rows[0];

    if (!updated) throw new ApiError(404, 'NOT_FOUND', 'Cuenta no encontrada o protegida');
    res.json({ success: true, data: updated });
  } catch (err) {
    next(err);
  }
}

module.exports = {
  getAdminSummary,
  listSellers,
  getSellerDocument,
  reviewSeller,
  listProducts,
  reviewProduct,
  listReports,
  resolveReport,
  listUsers,
  updateUserStatus,
};

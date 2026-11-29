const db = require('../db');
const { applyPreferenceDelta } = require('../services/recommendationService');
const { ApiError } = require('../middleware/auth');

async function listDeals(req, res, next) {
  try {
    const rows = (await db.query(
      `SELECT d.id, d.conversation_id, d.product_id, d.buyer_id, d.seller_id,
              d.meeting_note, d.buyer_confirmed, d.seller_confirmed, d.status, d.created_at, d.closed_at,
              p.title AS product_title, p.price_mxn::float AS product_price, c.name AS category_name,
              COALESCE((SELECT pi.url FROM product_images pi WHERE pi.product_id = p.id ORDER BY pi.sort_order LIMIT 1), '') AS product_image,
              ub.full_name AS buyer_name,
              COALESCE(sp.display_name, us.full_name) AS seller_name,
              (sp.status = 'approved') AS seller_verified,
              EXISTS(SELECT 1 FROM reviews r WHERE r.deal_id = d.id AND r.author_id = $1) AS my_review_submitted
       FROM deals d
       JOIN products p ON p.id = d.product_id
       JOIN categories c ON c.id = p.category_id
       JOIN users ub ON ub.id = d.buyer_id
       JOIN users us ON us.id = d.seller_id
       LEFT JOIN seller_profiles sp ON sp.user_id = us.id
       WHERE d.buyer_id = $1 OR d.seller_id = $1
       ORDER BY d.created_at DESC`,
      [req.user.id]
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function getDealDetail(req, res, next) {
  try {
    const row = (await db.query(
      `SELECT d.id, d.conversation_id, d.product_id, d.buyer_id, d.seller_id,
              d.meeting_note, d.buyer_confirmed, d.seller_confirmed, d.status, d.created_at, d.closed_at,
              p.title AS product_title, p.price_mxn::float AS product_price, c.name AS category_name,
              COALESCE((SELECT pi.url FROM product_images pi WHERE pi.product_id = p.id ORDER BY pi.sort_order LIMIT 1), '') AS product_image,
              ub.full_name AS buyer_name,
              COALESCE(sp.display_name, us.full_name) AS seller_name,
              (sp.status = 'approved') AS seller_verified,
              EXISTS(SELECT 1 FROM reviews r WHERE r.deal_id = d.id AND r.author_id = $2) AS my_review_submitted
       FROM deals d
       JOIN products p ON p.id = d.product_id
       JOIN categories c ON c.id = p.category_id
       JOIN users ub ON ub.id = d.buyer_id
       JOIN users us ON us.id = d.seller_id
       LEFT JOIN seller_profiles sp ON sp.user_id = us.id
       WHERE d.id = $1`,
      [req.params.id, req.user.id]
    )).rows[0];

    if (!row) throw new ApiError(404, 'NOT_FOUND', 'Trato no encontrado');
    if (row.buyer_id !== req.user.id && row.seller_id !== req.user.id && req.user.role !== 'admin') {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'No tienes acceso a este trato');
    }
    res.json({ success: true, data: row });
  } catch (err) {
    next(err);
  }
}

async function createDeal(req, res, next) {
  try {
    const conversationId = String(req.body.conversation_id || req.body.conversationId || '').trim();
    const meetingNote = String(req.body.meeting_note || req.body.meetingNote || 'Punto de entrega acordado por chat').trim().slice(0, 200);
    if (!conversationId) throw new ApiError(400, 'VALIDATION_ERROR', 'Indica la conversación del trato');

    const conv = (await db.query('SELECT * FROM conversations WHERE id = $1', [conversationId])).rows[0];
    if (!conv) throw new ApiError(404, 'NOT_FOUND', 'Conversación no encontrada');
    if (conv.buyer_id !== req.user.id && conv.seller_id !== req.user.id) {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'No participas en esta conversación');
    }

    const existing = (await db.query('SELECT * FROM deals WHERE conversation_id = $1', [conversationId])).rows[0];
    if (existing) return res.status(200).json({ success: true, data: existing });

    const deal = (await db.query(
      `INSERT INTO deals (conversation_id, product_id, buyer_id, seller_id, meeting_note, buyer_confirmed, seller_confirmed, status)
       VALUES ($1, $2, $3, $4, $5, FALSE, FALSE, 'in_progress')
       RETURNING *`,
      [conv.id, conv.product_id, conv.buyer_id, conv.seller_id, meetingNote]
    )).rows[0];

    res.status(201).json({ success: true, data: deal });
  } catch (err) {
    next(err);
  }
}

async function confirmDeal(req, res, next) {
  try {
    const deal = (await db.query('SELECT * FROM deals WHERE id = $1', [req.params.id])).rows[0];
    if (!deal) throw new ApiError(404, 'NOT_FOUND', 'Trato no encontrado');
    if (deal.buyer_id !== req.user.id && deal.seller_id !== req.user.id) {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'No participas en este trato');
    }
    if (deal.status === 'cancelled') {
      throw new ApiError(409, 'DEAL_NOT_CONFIRMED', 'Este trato fue cancelado');
    }

    const buyerConfirmed = deal.buyer_confirmed || deal.buyer_id === req.user.id;
    const sellerConfirmed = deal.seller_confirmed || deal.seller_id === req.user.id;
    const bothConfirmed = buyerConfirmed && sellerConfirmed;
    const nextStatus = bothConfirmed ? 'confirmed' : 'in_progress';
    const closedAt = bothConfirmed ? (deal.closed_at || new Date()) : null;

    const updated = (await db.query(
      `UPDATE deals
       SET buyer_confirmed = $1, seller_confirmed = $2, status = $3, closed_at = $4
       WHERE id = $5
       RETURNING *`,
      [buyerConfirmed, sellerConfirmed, nextStatus, closedAt, deal.id]
    )).rows[0];

    // Regla 9.4: al confirmar ambos, suma +5 puntos de recomendación al comprador
    if (bothConfirmed && deal.status !== 'confirmed') {
      await applyPreferenceDelta(deal.buyer_id, deal.product_id, 5);
    }

    res.json({ success: true, data: updated });
  } catch (err) {
    next(err);
  }
}

async function cancelDeal(req, res, next) {
  try {
    const deal = (await db.query('SELECT * FROM deals WHERE id = $1', [req.params.id])).rows[0];
    if (!deal) throw new ApiError(404, 'NOT_FOUND', 'Trato no encontrado');
    if (deal.buyer_id !== req.user.id && deal.seller_id !== req.user.id) {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'No participas en este trato');
    }
    if (deal.status === 'confirmed') {
      throw new ApiError(409, 'CONFLICT', 'Un trato ya confirmado por ambas partes no puede cancelarse');
    }
    const updated = (await db.query(
      `UPDATE deals SET status = 'cancelled' WHERE id = $1 RETURNING *`,
      [deal.id]
    )).rows[0];
    res.json({ success: true, data: updated });
  } catch (err) {
    next(err);
  }
}

async function createReview(req, res, next) {
  try {
    const deal = (await db.query('SELECT * FROM deals WHERE id = $1', [req.params.id])).rows[0];
    if (!deal) throw new ApiError(404, 'NOT_FOUND', 'Trato no encontrado');
    if (deal.buyer_id !== req.user.id && deal.seller_id !== req.user.id) {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'No participas en este trato');
    }
    if (deal.status !== 'confirmed' || !deal.buyer_confirmed || !deal.seller_confirmed) {
      throw new ApiError(409, 'DEAL_NOT_CONFIRMED', 'Solo puedes calificar cuando ambas partes hayan confirmado el trato');
    }

    const userRating = Number(req.body.user_rating ?? req.body.rating ?? 0);
    const productRating = req.body.product_rating !== undefined ? Number(req.body.product_rating) : userRating;
    const comment = String(req.body.comment || '').trim().slice(0, 250);
    const tags = Array.isArray(req.body.tags) ? req.body.tags.map(String).slice(0, 5) : [];

    if (userRating < 1 || userRating > 5) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Elige una calificación entre 1 y 5 estrellas');
    }

    const targetUserId = deal.buyer_id === req.user.id ? deal.seller_id : deal.buyer_id;

    const existing = await db.query(
      'SELECT id FROM reviews WHERE deal_id = $1 AND author_id = $2',
      [deal.id, req.user.id]
    );
    if (existing.rows.length > 0) {
      throw new ApiError(409, 'CONFLICT', 'Solo puedes calificar una vez por trato');
    }

    const review = (await db.query(
      `INSERT INTO reviews (deal_id, author_id, target_user_id, product_id, user_rating, product_rating, tags, comment)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8)
       RETURNING *`,
      [deal.id, req.user.id, targetUserId, deal.product_id, userRating, productRating, tags, comment]
    )).rows[0];

    res.status(201).json({ success: true, data: review });
  } catch (err) {
    next(err);
  }
}

async function listUserReviews(req, res, next) {
  try {
    const rows = (await db.query(
      `SELECT r.id, r.deal_id, r.user_rating, r.product_rating, r.tags, r.comment, r.created_at,
              u.full_name AS author_name, p.title AS product_title
       FROM reviews r
       JOIN users u ON u.id = r.author_id
       LEFT JOIN products p ON p.id = r.product_id
       WHERE r.target_user_id = $1
       ORDER BY r.created_at DESC`,
      [req.params.id]
    )).rows;
    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function createReport(req, res, next) {
  try {
    const targetType = String(req.body.target_type || req.body.targetType || '').toLowerCase();
    const targetId = String(req.body.target_id || req.body.targetId || '').trim();
    const reason = String(req.body.reason || '').trim();
    const details = String(req.body.details || '').trim().slice(0, 300);
    const clientLocalId = req.body.client_local_id ? String(req.body.client_local_id).trim() : null;

    if (!['user', 'product'].includes(targetType) || !targetId || reason.length < 3) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Indica el objetivo y el motivo del reporte');
    }

    if (clientLocalId) {
      const existing = (await db.query('SELECT * FROM reports WHERE client_local_id = $1', [clientLocalId])).rows[0];
      if (existing) return res.status(200).json({ success: true, data: existing });
    }

    const report = (await db.query(
      `INSERT INTO reports (client_local_id, reporter_id, target_type, target_id, reason, details, status)
       VALUES ($1, $2, $3, $4, $5, $6, 'open')
       RETURNING *`,
      [clientLocalId, req.user.id, targetType, targetId, reason, details]
    )).rows[0];

    res.status(201).json({ success: true, data: report });
  } catch (err) {
    next(err);
  }
}

module.exports = {
  listDeals,
  getDealDetail,
  createDeal,
  confirmDeal,
  cancelDeal,
  createReview,
  listUserReviews,
  createReport,
};

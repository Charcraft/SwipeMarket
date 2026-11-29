const db = require('../db');
const { applyPreferenceDelta } = require('../services/recommendationService');
const { ApiError } = require('../middleware/auth');

async function listConversations(req, res, next) {
  try {
    const rows = (await db.query(
      `SELECT cv.id, cv.product_id, cv.buyer_id, cv.seller_id, cv.created_at, cv.updated_at,
              p.title AS product_title, p.price_mxn::float AS product_price,
              COALESCE((SELECT pi.url FROM product_images pi WHERE pi.product_id = p.id ORDER BY pi.sort_order LIMIT 1), '') AS product_image,
              CASE WHEN cv.buyer_id = $1 THEN COALESCE(sp.display_name, us.full_name) ELSE ub.full_name END AS other_user_name,
              CASE WHEN cv.buyer_id = $1 THEN cv.seller_id ELSE cv.buyer_id END AS other_user_id,
              CASE WHEN cv.buyer_id = $1 THEN (sp.status = 'approved') ELSE FALSE END AS other_is_verified,
              COALESCE((SELECT ROUND(AVG(r.user_rating)::numeric, 1)::float FROM reviews r WHERE r.target_user_id = CASE WHEN cv.buyer_id = $1 THEN cv.seller_id ELSE cv.buyer_id END), 5.0) AS other_rating,
              (SELECT m.body FROM messages m WHERE m.conversation_id = cv.id ORDER BY m.id DESC LIMIT 1) AS last_message,
              (SELECT m.is_auto_reply FROM messages m WHERE m.conversation_id = cv.id ORDER BY m.id DESC LIMIT 1) AS last_is_auto_reply,
              (SELECT m.created_at FROM messages m WHERE m.conversation_id = cv.id ORDER BY m.id DESC LIMIT 1) AS last_message_at,
              (SELECT d.id FROM deals d WHERE d.conversation_id = cv.id LIMIT 1) AS deal_id,
              (SELECT d.status FROM deals d WHERE d.conversation_id = cv.id LIMIT 1) AS deal_status
       FROM conversations cv
       JOIN products p ON p.id = cv.product_id
       JOIN users ub ON ub.id = cv.buyer_id
       JOIN users us ON us.id = cv.seller_id
       LEFT JOIN seller_profiles sp ON sp.user_id = us.id
       WHERE cv.buyer_id = $1 OR cv.seller_id = $1
       ORDER BY COALESCE((SELECT m.created_at FROM messages m WHERE m.conversation_id = cv.id ORDER BY m.id DESC LIMIT 1), cv.updated_at) DESC`,
      [req.user.id]
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function createOrOpenConversation(req, res, next) {
  try {
    const productId = String(req.body.product_id || req.body.productId || '').trim();
    const initialMessage = String(req.body.initial_message || req.body.message || '').trim();
    if (!productId) throw new ApiError(400, 'VALIDATION_ERROR', 'Indica el producto para iniciar la conversación');

    const prod = (await db.query('SELECT id, seller_id, title FROM products WHERE id = $1', [productId])).rows[0];
    if (!prod) throw new ApiError(404, 'NOT_FOUND', 'Producto no encontrado');
    if (prod.seller_id === req.user.id) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'No puedes iniciar una conversación sobre tu propio producto');
    }

    let conv = (await db.query(
      `SELECT * FROM conversations WHERE product_id = $1 AND buyer_id = $2 AND seller_id = $3`,
      [prod.id, req.user.id, prod.seller_id]
    )).rows[0];

    let isNew = false;
    if (!conv) {
      conv = (await db.query(
        `INSERT INTO conversations (product_id, buyer_id, seller_id)
         VALUES ($1, $2, $3) RETURNING *`,
        [prod.id, req.user.id, prod.seller_id]
      )).rows[0];
      isNew = true;

      // Regla 9.4: Iniciar chat sobre un producto suma +3 puntos de recomendación
      await applyPreferenceDelta(req.user.id, prod.id, 3);
    }

    if (initialMessage) {
      await db.query(
        `INSERT INTO messages (conversation_id, sender_id, body, is_auto_reply) VALUES ($1, $2, $3, FALSE)`,
        [conv.id, req.user.id, initialMessage]
      );
      await db.query('UPDATE conversations SET updated_at = NOW() WHERE id = $1', [conv.id]);
    }

    // Si es nueva conversación y el vendedor tiene respuesta automática activa, la enviamos automáticamente
    if (isNew) {
      const ar = (await db.query(
        `SELECT message, enabled FROM auto_replies WHERE seller_id = $1 AND enabled = TRUE`,
        [prod.seller_id]
      )).rows[0];
      if (ar && ar.message.trim()) {
        await db.query(
          `INSERT INTO messages (conversation_id, sender_id, body, is_auto_reply) VALUES ($1, $2, $3, TRUE)`,
          [conv.id, prod.seller_id, ar.message.trim()]
        );
        await db.query('UPDATE conversations SET updated_at = NOW() WHERE id = $1', [conv.id]);
      }
    }

    res.status(isNew ? 201 : 200).json({ success: true, data: conv });
  } catch (err) {
    next(err);
  }
}

async function listMessages(req, res, next) {
  try {
    const convId = req.params.id;
    const afterId = Number(req.query.after || 0);

    const conv = (await db.query('SELECT * FROM conversations WHERE id = $1', [convId])).rows[0];
    if (!conv) throw new ApiError(404, 'NOT_FOUND', 'Conversación no encontrada');
    if (conv.buyer_id !== req.user.id && conv.seller_id !== req.user.id && req.user.role !== 'admin') {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'No tienes acceso a esta conversación');
    }

    const rows = (await db.query(
      `SELECT m.id, m.conversation_id, m.sender_id, m.body, m.is_auto_reply, m.created_at,
              u.full_name AS sender_name, (m.sender_id = $2) AS is_mine
       FROM messages m
       JOIN users u ON u.id = m.sender_id
       WHERE m.conversation_id = $1 AND m.id > $3
       ORDER BY m.id ASC LIMIT 100`,
      [convId, req.user.id, afterId]
    )).rows;

    res.json({ success: true, data: rows });
  } catch (err) {
    next(err);
  }
}

async function sendMessage(req, res, next) {
  try {
    const convId = req.params.id;
    const bodyText = String(req.body.body || req.body.text || '').trim();
    const clientLocalId = req.body.client_local_id ? String(req.body.client_local_id).trim() : null;

    if (!bodyText) throw new ApiError(400, 'VALIDATION_ERROR', 'Escribe un mensaje antes de enviar');

    const conv = (await db.query('SELECT * FROM conversations WHERE id = $1', [convId])).rows[0];
    if (!conv) throw new ApiError(404, 'NOT_FOUND', 'Conversación no encontrada');
    if (conv.buyer_id !== req.user.id && conv.seller_id !== req.user.id) {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'No participas en esta conversación');
    }

    if (clientLocalId) {
      const existing = (await db.query('SELECT * FROM messages WHERE client_local_id = $1', [clientLocalId])).rows[0];
      if (existing) {
        return res.status(200).json({ success: true, data: { ...existing, is_mine: true } });
      }
    }

    const msg = (await db.query(
      `INSERT INTO messages (client_local_id, conversation_id, sender_id, body, is_auto_reply)
       VALUES ($1, $2, $3, $4, FALSE)
       RETURNING id, conversation_id, sender_id, body, is_auto_reply, created_at`,
      [clientLocalId, convId, req.user.id, bodyText]
    )).rows[0];

    await db.query('UPDATE conversations SET updated_at = NOW() WHERE id = $1', [convId]);

    res.status(201).json({ success: true, data: { ...msg, is_mine: true } });
  } catch (err) {
    next(err);
  }
}

async function getAutoReply(req, res, next) {
  try {
    const row = (await db.query(
      'SELECT seller_id, message, enabled, updated_at FROM auto_replies WHERE seller_id = $1',
      [req.user.id]
    )).rows[0];
    res.json({
      success: true,
      data: row || {
        seller_id: req.user.id,
        message: 'Hola, gracias por escribir. Te confirmo precio y disponibilidad en un momento.',
        enabled: false,
      },
    });
  } catch (err) {
    next(err);
  }
}

async function putAutoReply(req, res, next) {
  try {
    const message = String(req.body.message || '').trim().slice(0, 200);
    const enabled = Boolean(req.body.enabled);
    if (enabled && message.length < 5) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Escribe un mensaje automático de al menos 5 caracteres');
    }

    const row = (await db.query(
      `INSERT INTO auto_replies (seller_id, message, enabled, updated_at)
       VALUES ($1, $2, $3, NOW())
       ON CONFLICT (seller_id) DO UPDATE SET
         message = EXCLUDED.message,
         enabled = EXCLUDED.enabled,
         updated_at = NOW()
       RETURNING seller_id, message, enabled, updated_at`,
      [req.user.id, message, enabled]
    )).rows[0];

    res.json({ success: true, data: row });
  } catch (err) {
    next(err);
  }
}

module.exports = {
  listConversations,
  createOrOpenConversation,
  listMessages,
  sendMessage,
  getAutoReply,
  putAutoReply,
};

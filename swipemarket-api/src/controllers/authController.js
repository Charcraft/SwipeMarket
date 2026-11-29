const bcrypt = require('bcryptjs');
const db = require('../db');
const tokenService = require('../services/tokenService');
const emailService = require('../services/emailService');
const { ApiError } = require('../middleware/auth');

async function getUserWithStats(userId) {
  const row = (await db.query(
    `SELECT u.id, u.email, u.full_name, u.role, u.zone_id, u.is_suspended, u.created_at,
            z.name AS zone_name, z.state AS zone_state,
            sp.display_name AS seller_display_name,
            sp.bio AS seller_bio,
            sp.status AS seller_status,
            sp.rejection_reason AS seller_rejection_reason,
            (SELECT COUNT(*)::int FROM swipes s WHERE s.user_id = u.id AND s.direction = 'like') AS favorites_count,
            (SELECT COUNT(*)::int FROM deals d WHERE (d.buyer_id = u.id OR d.seller_id = u.id) AND d.status = 'confirmed') AS confirmed_deals_count,
            (SELECT COALESCE(ROUND(AVG(r.user_rating)::numeric, 1), 0)::float FROM reviews r WHERE r.target_user_id = u.id) AS rating_avg,
            (SELECT COUNT(*)::int FROM reviews r WHERE r.target_user_id = u.id) AS reviews_count,
            (SELECT COUNT(*)::int FROM products p WHERE p.seller_id = u.id AND p.status = 'approved') AS active_products_count
     FROM users u
     LEFT JOIN zones z ON z.id = u.zone_id
     LEFT JOIN seller_profiles sp ON sp.user_id = u.id
     WHERE u.id = $1`,
    [userId]
  )).rows[0];
  return row || null;
}

async function register(req, res, next) {
  try {
    const fullName = String(req.body.full_name || req.body.fullName || '').trim();
    const email = String(req.body.email || '').trim().toLowerCase();
    const password = String(req.body.password || '');
    const rawRole = String(req.body.role || 'client').toLowerCase();
    const zoneId = Number(req.body.zone_id || req.body.zoneId || 1);

    const fields = {};
    if (fullName.length < 2) fields.full_name = 'Ingresa tu nombre completo';
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) fields.email = 'Revisa el formato del correo';
    if (password.length < 8) fields.password = 'La contraseña debe tener al menos 8 caracteres';
    if (!['client', 'seller'].includes(rawRole)) fields.role = 'Rol inválido (solo cliente o vendedor)';
    if (Object.keys(fields).length) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Revisa los datos ingresados', fields);
    }

    const exists = await db.query('SELECT id FROM users WHERE email = $1', [email]);
    if (exists.rows.length > 0) {
      throw new ApiError(409, 'EMAIL_TAKEN', 'El correo ya está registrado', { email: 'Este correo ya tiene una cuenta' });
    }

    const zoneCheck = await db.query('SELECT id FROM zones WHERE id = $1', [zoneId]);
    const finalZoneId = zoneCheck.rows.length ? zoneId : 1;

    const passwordHash = await bcrypt.hash(password, 10);
    const created = (await db.query(
      `INSERT INTO users (full_name, email, password_hash, role, zone_id)
       VALUES ($1, $2, $3, $4, $5)
       RETURNING id, full_name, email, role, zone_id`,
      [fullName, email, passwordHash, rawRole, finalZoneId]
    )).rows[0];

    const tokens = await tokenService.issueTokens(created);
    const user = await getUserWithStats(created.id);

    res.status(201).json({
      success: true,
      data: { user, accessToken: tokens.accessToken, refreshToken: tokens.refreshToken },
    });
  } catch (err) {
    next(err);
  }
}

async function login(req, res, next) {
  try {
    const email = String(req.body.email || '').trim().toLowerCase();
    const password = String(req.body.password || '');

    if (!email || !password) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Ingresa tu correo y contraseña', {
        email: !email ? 'Ingresa tu correo' : undefined,
        password: !password ? 'Ingresa tu contraseña' : undefined,
      });
    }

    const row = (await db.query('SELECT * FROM users WHERE email = $1', [email])).rows[0];
    if (!row || !(await bcrypt.compare(password, row.password_hash))) {
      throw new ApiError(401, 'AUTH_INVALID_CREDENTIALS', 'Correo o contraseña incorrectos');
    }
    if (row.is_suspended) {
      throw new ApiError(403, 'AUTH_FORBIDDEN', 'Tu cuenta fue suspendida por moderación');
    }

    const tokens = await tokenService.issueTokens(row);
    const user = await getUserWithStats(row.id);

    res.json({
      success: true,
      data: { user, accessToken: tokens.accessToken, refreshToken: tokens.refreshToken },
    });
  } catch (err) {
    next(err);
  }
}

async function refresh(req, res, next) {
  try {
    const raw = req.body.refreshToken || req.body.refresh_token;
    const rotated = await tokenService.rotateRefreshToken(raw);
    if (!rotated) {
      throw new ApiError(401, 'AUTH_REFRESH_INVALID', 'Tu sesión expiró. Inicia sesión de nuevo.');
    }
    const user = await getUserWithStats(rotated.user.id);
    res.json({
      success: true,
      data: { user, accessToken: rotated.accessToken, refreshToken: rotated.refreshToken },
    });
  } catch (err) {
    next(err);
  }
}

async function logout(req, res, next) {
  try {
    await tokenService.revokeAllForUser(req.user.id);
    res.json({ success: true, data: { loggedOut: true } });
  } catch (err) {
    next(err);
  }
}

async function me(req, res, next) {
  try {
    const user = await getUserWithStats(req.user.id);
    if (!user) throw new ApiError(404, 'NOT_FOUND', 'Usuario no encontrado');
    res.json({ success: true, data: user });
  } catch (err) {
    next(err);
  }
}

async function updateProfile(req, res, next) {
  try {
    const fullName = req.body.full_name ? String(req.body.full_name).trim() : null;
    const zoneId = req.body.zone_id ? Number(req.body.zone_id) : null;
    const bio = req.body.bio !== undefined ? String(req.body.bio).trim().slice(0, 150) : null;

    if (fullName && fullName.length >= 2) {
      await db.query('UPDATE users SET full_name = $1 WHERE id = $2', [fullName, req.user.id]);
    }
    if (zoneId) {
      const z = await db.query('SELECT id FROM zones WHERE id = $1', [zoneId]);
      if (z.rows.length) {
        await db.query('UPDATE users SET zone_id = $1 WHERE id = $2', [zoneId, req.user.id]);
      }
    }
    if (bio !== null && req.user.role === 'seller') {
      await db.query('UPDATE seller_profiles SET bio = $1, updated_at = NOW() WHERE user_id = $2', [bio, req.user.id]);
    }

    const user = await getUserWithStats(req.user.id);
    res.json({ success: true, data: user });
  } catch (err) {
    next(err);
  }
}

async function recoverPassword(req, res, next) {
  try {
    const email = String(req.body.email || '').trim().toLowerCase();
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Ingresa un correo electrónico válido', { email: 'Formato de correo inválido' });
    }

    const user = (await db.query('SELECT id, email FROM users WHERE email = $1', [email])).rows[0];
    let demoOtp = null;
    if (user) {
      const otp = String(Math.floor(100000 + Math.random() * 900000));
      const otpHash = await bcrypt.hash(otp, 10);
      const expiresAt = new Date(Date.now() + 15 * 60000);
      await db.query('UPDATE password_resets SET used = TRUE WHERE user_id = $1 AND used = FALSE', [user.id]);
      await db.query(
        'INSERT INTO password_resets (user_id, otp_hash, expires_at) VALUES ($1, $2, $3)',
        [user.id, otpHash, expiresAt]
      );
      try {
        if (process.env.EMAIL_USER && process.env.EMAIL_PASS) {
          await emailService.sendRecoveryEmail(email, otp);
        } else {
          demoOtp = otp;
        }
      } catch (mailErr) {
        console.warn('[recover] Correo SMTP no enviado, devolviendo código demo:', mailErr.message);
        demoOtp = otp;
      }
    }

    res.json({
      success: true,
      data: {
        message: 'Si el correo coincide con una cuenta registrada, enviamos las instrucciones de recuperación.',
        ...(demoOtp ? { demo_otp: demoOtp } : {}),
      },
    });
  } catch (err) {
    next(err);
  }
}

async function resetPassword(req, res, next) {
  try {
    const email = String(req.body.email || '').trim().toLowerCase();
    const otp = String(req.body.otp || '').trim();
    const newPassword = String(req.body.newPassword || req.body.new_password || '');

    if (!email || !otp || newPassword.length < 8) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Completa el código de 6 dígitos y una contraseña de mínimo 8 caracteres');
    }

    const user = (await db.query('SELECT id FROM users WHERE email = $1', [email])).rows[0];
    if (!user) throw new ApiError(400, 'VALIDATION_ERROR', 'Código de verificación inválido o expirado');

    const reset = (await db.query(
      `SELECT id, otp_hash FROM password_resets
       WHERE user_id = $1 AND used = FALSE AND expires_at > NOW()
       ORDER BY created_at DESC LIMIT 1`,
      [user.id]
    )).rows[0];

    if (!reset || !(await bcrypt.compare(otp, reset.otp_hash))) {
      throw new ApiError(400, 'VALIDATION_ERROR', 'Código de verificación inválido o expirado');
    }

    const hash = await bcrypt.hash(newPassword, 10);
    await db.query('UPDATE users SET password_hash = $1 WHERE id = $2', [hash, user.id]);
    await db.query('UPDATE password_resets SET used = TRUE WHERE id = $1', [reset.id]);
    await tokenService.revokeAllForUser(user.id);

    res.json({ success: true, data: { message: 'Contraseña actualizada correctamente' } });
  } catch (err) {
    next(err);
  }
}

module.exports = {
  getUserWithStats,
  register,
  login,
  refresh,
  logout,
  me,
  updateProfile,
  recoverPassword,
  resetPassword,
};

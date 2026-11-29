const db = require('../db');
const tokenService = require('../services/tokenService');

class ApiError extends Error {
  constructor(status, code, message, fields = null) {
    super(message);
    this.status = status;
    this.code = code;
    this.fields = fields;
  }
}

async function extractUser(req) {
  const header = req.headers.authorization || '';
  if (!header.startsWith('Bearer ')) return null;
  const token = header.slice(7).trim();
  if (!token) return null;

  let payload;
  try {
    payload = tokenService.verifyAccessToken(token);
  } catch (err) {
    if (err.name === 'TokenExpiredError') {
      throw new ApiError(401, 'AUTH_TOKEN_EXPIRED', 'Tu sesión venció, renovando acceso');
    }
    throw new ApiError(401, 'AUTH_INVALID_CREDENTIALS', 'Token de acceso inválido');
  }

  const res = await db.query(
    `SELECT u.id, u.email, u.full_name, u.role, u.zone_id, u.is_suspended,
            z.name AS zone_name, z.lat AS zone_lat, z.lng AS zone_lng
     FROM users u
     LEFT JOIN zones z ON z.id = u.zone_id
     WHERE u.id = $1`,
    [payload.id]
  );
  const user = res.rows[0];
  if (!user) throw new ApiError(401, 'AUTH_INVALID_CREDENTIALS', 'Usuario no encontrado');
  if (user.is_suspended) throw new ApiError(403, 'AUTH_FORBIDDEN', 'Esta cuenta se encuentra suspendida');
  return user;
}

async function requireAuth(req, res, next) {
  try {
    const user = await extractUser(req);
    if (!user) throw new ApiError(401, 'AUTH_INVALID_CREDENTIALS', 'Debes iniciar sesión para continuar');
    req.user = user;
    next();
  } catch (err) {
    next(err);
  }
}

async function optionalAuth(req, res, next) {
  try {
    req.user = await extractUser(req).catch(() => null);
    next();
  } catch {
    req.user = null;
    next();
  }
}

function requireRole(...roles) {
  return (req, res, next) => {
    if (!req.user || !roles.includes(req.user.role)) {
      return next(new ApiError(403, 'AUTH_FORBIDDEN', 'No tienes permiso para realizar esta acción'));
    }
    return next();
  };
}

module.exports = { ApiError, requireAuth, optionalAuth, requireRole };

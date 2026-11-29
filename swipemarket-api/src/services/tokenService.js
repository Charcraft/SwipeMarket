const crypto = require('crypto');
const jwt = require('jsonwebtoken');
const bcrypt = require('bcryptjs');
const db = require('../db');

const JWT_SECRET = () => process.env.JWT_SECRET || 'swipemarket_dev_secret_change_in_prod';
const ACCESS_TTL = () => process.env.ACCESS_TTL || '30m';
const REFRESH_DAYS = 30;

function signAccessToken(user) {
  return jwt.sign(
    { id: user.id, role: user.role, email: user.email },
    JWT_SECRET(),
    { expiresIn: ACCESS_TTL() }
  );
}

function verifyAccessToken(token) {
  return jwt.verify(token, JWT_SECRET());
}

async function issueTokens(user) {
  const accessToken = signAccessToken(user);
  const refreshToken = crypto.randomBytes(40).toString('hex');
  const tokenHash = await bcrypt.hash(refreshToken, 10);
  const expiresAt = new Date(Date.now() + REFRESH_DAYS * 86400000);

  await db.query(
    `INSERT INTO refresh_tokens (user_id, token_hash, expires_at) VALUES ($1, $2, $3)`,
    [user.id, tokenHash, expiresAt]
  );

  return { accessToken, refreshToken };
}

async function rotateRefreshToken(rawToken) {
  if (!rawToken || typeof rawToken !== 'string') return null;

  const active = await db.query(
    `SELECT rt.id, rt.user_id, rt.token_hash, u.email, u.role, u.full_name, u.zone_id, u.is_suspended
     FROM refresh_tokens rt
     JOIN users u ON u.id = rt.user_id
     WHERE rt.revoked = FALSE AND rt.expires_at > NOW()
     ORDER BY rt.created_at DESC
     LIMIT 100`
  );

  for (const row of active.rows) {
    const match = await bcrypt.compare(rawToken, row.token_hash);
    if (match) {
      if (row.is_suspended) return null;
      await db.query(`UPDATE refresh_tokens SET revoked = TRUE WHERE id = $1`, [row.id]);
      const user = {
        id: row.user_id,
        email: row.email,
        role: row.role,
        full_name: row.full_name,
        zone_id: row.zone_id,
      };
      const tokens = await issueTokens(user);
      return { user, ...tokens };
    }
  }
  return null;
}

async function revokeAllForUser(userId) {
  await db.query(`UPDATE refresh_tokens SET revoked = TRUE WHERE user_id = $1`, [userId]);
}

module.exports = {
  signAccessToken,
  verifyAccessToken,
  issueTokens,
  rotateRefreshToken,
  revokeAllForUser,
};

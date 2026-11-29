const db = require('../db');
const { ApiError } = require('../middleware/auth');

const ALLOWED_MIMES = new Set(['image/jpeg', 'image/jpg', 'image/png', 'image/webp', 'application/pdf']);
const MAX_BYTES = 10 * 1024 * 1024; // 10 MB

/**
 * StorageService centralizado (sección 8 de las especificaciones).
 * Almacena archivos validados en PostgreSQL (stored_files) para operar sin pérdida
 * en entornos serverless (Vercel) y mantiene la abstracción lista para migrar a Cloudinary/S3.
 */
async function saveFile({ ownerId, scope, buffer, mimeType, filename }) {
  if (!buffer || !buffer.length) {
    throw new ApiError(400, 'VALIDATION_ERROR', 'Archivo vacío o inválido');
  }
  if (buffer.length > MAX_BYTES) {
    throw new ApiError(400, 'VALIDATION_ERROR', 'El archivo excede el máximo permitido de 10 MB');
  }
  const cleanMime = (mimeType || 'image/jpeg').toLowerCase();
  if (!ALLOWED_MIMES.has(cleanMime)) {
    throw new ApiError(400, 'VALIDATION_ERROR', 'Formato no permitido. Usa JPG, PNG, WebP o PDF');
  }

  const safeName = String(filename || 'archivo.jpg').replace(/[^a-zA-Z0-9._-]/g, '_').slice(0, 120);
  const res = await db.query(
    `INSERT INTO stored_files (owner_id, scope, filename, mime_type, size_bytes, data)
     VALUES ($1, $2, $3, $4, $5, $6)
     RETURNING id, filename, mime_type, size_bytes`,
    [ownerId || null, scope, safeName, cleanMime, buffer.length, buffer]
  );
  return res.rows[0];
}

async function saveBase64({ ownerId, scope, base64, mimeType, filename }) {
  const clean = String(base64 || '').replace(/^data:[^;]+;base64,/, '');
  const buffer = Buffer.from(clean, 'base64');
  return saveFile({ ownerId, scope, buffer, mimeType, filename });
}

async function getFile(fileId, expectedScope = null) {
  const res = await db.query(
    `SELECT id, owner_id, scope, filename, mime_type, size_bytes, data
     FROM stored_files WHERE id = $1`,
    [fileId]
  );
  const file = res.rows[0];
  if (!file) return null;
  if (expectedScope && file.scope !== expectedScope) return null;
  return file;
}

module.exports = { saveFile, saveBase64, getFile };

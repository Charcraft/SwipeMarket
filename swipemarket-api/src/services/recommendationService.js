const db = require('../db');

const MIN_POINTS = -5;
const MAX_POINTS = 20;

/**
 * Distancia aproximada entre dos centros de zona con la fórmula de Haversine (sin GPS).
 */
function haversineKm(lat1, lng1, lat2, lng2) {
  if ([lat1, lng1, lat2, lng2].some((v) => v === null || v === undefined || Number.isNaN(Number(v)))) {
    return null;
  }
  const toRad = (deg) => (Number(deg) * Math.PI) / 180;
  const R = 6371;
  const dLat = toRad(lat2 - lat1);
  const dLng = toRad(lng2 - lng1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  return Math.round(R * c * 10) / 10;
}

/**
 * Aplica delta de puntos a la categoría y etiquetas del producto (sección 9.4):
 * Like: +2 | Dislike: -1 | Iniciar chat: +3 | Trato confirmado: +5 | Rango [-5, 20]
 */
async function applyPreferenceDelta(userId, productId, delta) {
  if (!userId || !productId || !delta) return;
  const prod = (await db.query(
    `SELECT c.slug AS category_slug, p.tags
     FROM products p JOIN categories c ON c.id = p.category_id
     WHERE p.id = $1`,
    [productId]
  )).rows[0];
  if (!prod) return;

  const keys = [
    ['category', prod.category_slug],
    ...(prod.tags || []).slice(0, 8).map((t) => ['tag', String(t).toLowerCase().trim()]).filter(([, k]) => k),
  ];

  for (const [prefType, prefKey] of keys) {
    await db.query(
      `INSERT INTO user_preferences (user_id, pref_type, pref_key, points, updated_at)
       VALUES ($1, $2, $3, GREATEST($5::int, LEAST($6::int, $4::int)), NOW())
       ON CONFLICT (user_id, pref_type, pref_key)
       DO UPDATE SET
         points = GREATEST($5::int, LEAST($6::int, user_preferences.points + $4::int)),
         updated_at = NOW()`,
      [userId, prefType, prefKey, delta, MIN_POINTS, MAX_POINTS]
    );
  }
}

/**
 * Calcula puntaje explicable por producto y aplica regla de exploración (1 de cada 5 tarjetas).
 */
async function rankProducts(userId, userZoneId, products, { applyExploration = false } = {}) {
  const prefRows = userId
    ? (await db.query(`SELECT pref_type, pref_key, points FROM user_preferences WHERE user_id = $1`, [userId])).rows
    : [];
  const catPoints = new Map();
  const tagPoints = new Map();
  for (const r of prefRows) {
    if (r.pref_type === 'category') catPoints.set(r.pref_key, r.points);
    if (r.pref_type === 'tag') tagPoints.set(r.pref_key, r.points);
  }

  const now = Date.now();
  const scored = products.map((p) => {
    let score = catPoints.get(p.category_slug) || 0;
    for (const tag of p.tags || []) {
      score += tagPoints.get(String(tag).toLowerCase()) || 0;
    }
    if (userZoneId && p.seller_zone_id && Number(userZoneId) === Number(p.seller_zone_id)) {
      score += 2; // Bono misma zona
    }
    if (p.created_at && now - new Date(p.created_at).getTime() <= 48 * 3600000) {
      score += 1; // Bono publicado < 48 h
    }
    if (Number(p.seller_rating || 0) >= 4.5) {
      score += 1; // Bono vendedor >= 4.5 estrellas
    }
    return { ...p, recommendation_score: score };
  });

  scored.sort((a, b) => b.recommendation_score - a.recommendation_score || new Date(b.created_at) - new Date(a.created_at));

  if (!applyExploration || scored.length < 5) return scored;

  // Regla de exploración: 1 de cada 5 tarjetas proviene de la categoría con menos puntos
  const allSlugs = ['ropa', 'trastes', 'comida'];
  const lowestSlug = allSlugs.sort((a, b) => (catPoints.get(a) || 0) - (catPoints.get(b) || 0))[0];
  const explorePool = scored.filter((p) => p.category_slug === lowestSlug);
  if (!explorePool.length) return scored;

  const result = [];
  const used = new Set();
  let expIdx = 0;
  for (const item of scored) {
    if (used.has(item.id)) continue;
    if ((result.length + 1) % 5 === 0) {
      const candidate = explorePool.find((e) => !used.has(e.id));
      if (candidate) {
        result.push({ ...candidate, is_exploratory: true });
        used.add(candidate.id);
        expIdx++;
        if (used.has(item.id)) continue;
      }
    }
    result.push(item);
    used.add(item.id);
  }
  return result;
}

module.exports = { haversineKm, applyPreferenceDelta, rankProducts };

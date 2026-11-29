const fs = require('fs');
const path = require('path');
const bcrypt = require('bcryptjs');
const db = require('./index');

let bootstrapPromise = null;

async function seedIfNeeded() {
  const schemaPath = path.join(__dirname, 'schema.sql');
  const sql = fs.readFileSync(schemaPath, 'utf8');
  await db.query(sql);

  // 1) Zonas (Chiapas + Sureste + CDMX, sin GPS, centroide para Haversine)
  const zones = [
    ['Tuxtla Gutiérrez', 'Chiapas', 'Sureste', 16.7528, -93.1152],
    ['Suchiapa (UP Chiapas)', 'Chiapas', 'Sureste', 16.6152, -93.0908],
    ['Chiapa de Corzo', 'Chiapas', 'Sureste', 16.7072, -93.0161],
    ['San Cristóbal de las Casas', 'Chiapas', 'Sureste', 16.7370, -92.6376],
    ['Tapachula', 'Chiapas', 'Sureste', 14.9056, -92.2634],
    ['Comitán de Domínguez', 'Chiapas', 'Sureste', 16.2517, -92.1342],
    ['Ciudad del Carmen', 'Campeche', 'Sureste', 18.6414, -91.8295],
    ['Campeche', 'Campeche', 'Sureste', 19.8301, -90.5349],
    ['Mérida', 'Yucatán', 'Península', 20.9674, -89.5926],
    ['Villahermosa', 'Tabasco', 'Sureste', 17.9895, -92.9475],
    ['Cancún', 'Quintana Roo', 'Caribe', 21.1619, -86.8515],
    ['Coyoacán, CDMX', 'Ciudad de México', 'Centro', 19.3467, -99.1617],
  ];
  for (const [name, state, region, lat, lng] of zones) {
    await db.query(
      `INSERT INTO zones (name, state, region, lat, lng)
       VALUES ($1, $2, $3, $4, $5)
       ON CONFLICT (name) DO NOTHING`,
      [name, state, region, lat, lng]
    );
  }

  // 2) Categorías fijas según especificación (ropa, trastes, comida)
  const categories = [
    ['Ropa', 'ropa', 'Prendas locales, bordados artesanales y moda de uso cotidiano'],
    ['Trastes', 'trastes', 'Ollas de barro, vajillas, cerámica y utensilios de cocina'],
    ['Comida casera', 'comida', 'Platillos del día, antojitos tradicionales y repostería casera'],
  ];
  for (const [name, slug, description] of categories) {
    await db.query(
      `INSERT INTO categories (name, slug, description)
       VALUES ($1, $2, $3)
       ON CONFLICT (slug) DO NOTHING`,
      [name, slug, description]
    );
  }

  // Verificar si ya existen usuarios demo
  const existingUsers = await db.query('SELECT COUNT(*)::int AS cnt FROM users');
  if (existingUsers.rows[0].cnt > 0) return;

  const zoneRows = (await db.query('SELECT id, name FROM zones')).rows;
  const zTuxtla = (zoneRows.find((z) => z.name.includes('Tuxtla')) || zoneRows[0]).id;
  const zSuchiapa = (zoneRows.find((z) => z.name.includes('Suchiapa')) || zoneRows[0]).id;
  const zChiapa = (zoneRows.find((z) => z.name.includes('Chiapa de Corzo')) || zoneRows[0]).id;
  const zSanCris = (zoneRows.find((z) => z.name.includes('San Cristóbal')) || zoneRows[0]).id;

  const catRows = (await db.query('SELECT id, slug FROM categories')).rows;
  const cRopa = catRows.find((c) => c.slug === 'ropa').id;
  const cTrastes = catRows.find((c) => c.slug === 'trastes').id;
  const cComida = catRows.find((c) => c.slug === 'comida').id;

  const hashAdmin = await bcrypt.hash('Admin1234!', 10);
  const hashSeller = await bcrypt.hash('Vendedor123!', 10);
  const hashClient = await bcrypt.hash('Cliente123!', 10);

  const admin = (await db.query(
    `INSERT INTO users (email, password_hash, full_name, role, zone_id)
     VALUES ('admin@swipemarket.mx', $1, 'Administrador SwipeMarket', 'admin', $2)
     RETURNING id`,
    [hashAdmin, zTuxtla]
  )).rows[0];

  const seller1 = (await db.query(
    `INSERT INTO users (email, password_hash, full_name, role, zone_id)
     VALUES ('vendedor@swipemarket.mx', $1, 'Don Ramiro Castellanos', 'seller', $2)
     RETURNING id`,
    [hashSeller, zChiapa]
  )).rows[0];

  const seller2 = (await db.query(
    `INSERT INTO users (email, password_hash, full_name, role, zone_id)
     VALUES ('carmen@swipemarket.mx', $1, 'Doña Carmen Velasco', 'seller', $2)
     RETURNING id`,
    [hashSeller, zTuxtla]
  )).rows[0];

  const sellerPending = (await db.query(
    `INSERT INTO users (email, password_hash, full_name, role, zone_id)
     VALUES ('aspirante@swipemarket.mx', $1, 'Mariana Silva Ramos', 'seller', $2)
     RETURNING id`,
    [hashSeller, zSanCris]
  )).rows[0];

  const client = (await db.query(
    `INSERT INTO users (email, password_hash, full_name, role, zone_id)
     VALUES ('cliente@swipemarket.mx', $1, 'Mariana Hernández', 'client', $2)
     RETURNING id`,
    [hashClient, zSuchiapa]
  )).rows[0];

  // Cargar imágenes demo en stored_files (para que se sirvan en Vercel sin depender del disco)
  const imgDir = path.join(__dirname, '..', '..', 'imagenes');
  async function seedImage(ownerId, filename, scope = 'product') {
    const fp = path.join(imgDir, filename);
    if (!fs.existsSync(fp)) return null;
    const buf = fs.readFileSync(fp);
    const res = await db.query(
      `INSERT INTO stored_files (owner_id, scope, filename, mime_type, size_bytes, data)
       VALUES ($1, $2, $3, 'image/png', $4, $5) RETURNING id`,
      [ownerId, scope, filename, buf.length, buf]
    );
    return res.rows[0].id;
  }

  const fCeramica = await seedImage(seller1.id, 'img_ceramica.png', 'product');
  const fCocina = await seedImage(seller2.id, 'img_cocina.png', 'product');
  const fTextiles = await seedImage(seller1.id, 'img_textiles.png', 'product');
  const fIdFront = await seedImage(sellerPending.id, 'img_ceramica.png', 'id_doc');
  const fIdBack = await seedImage(sellerPending.id, 'img_textiles.png', 'id_doc');

  // Perfiles de vendedor
  await db.query(
    `INSERT INTO seller_profiles (user_id, display_name, phone, bio, doc_type, status, reviewed_by, reviewed_at)
     VALUES
       ($1, 'Taller Don Ramiro', '9611234501', 'Alfarería en barro curado y prendas artesanales hechas en Chiapa de Corzo.', 'INE', 'approved', $4, NOW()),
       ($2, 'Cocina Doña Carmen', '9611234502', 'Antojitos chiapanecos, pozole, enchiladas y pan casero recién hecho cada mañana.', 'INE', 'approved', $4, NOW()),
       ($3, 'Bordados Mariana Silva', '9671122334', 'Blusas bordadas a mano y textiles tradicionales de los Altos de Chiapas.', 'INE', 'pending', NULL, NULL)`,
    [seller1.id, seller2.id, sellerPending.id, admin.id]
  );
  if (fIdFront && fIdBack) {
    await db.query(
      `UPDATE seller_profiles SET front_file_id = $1, back_file_id = $2 WHERE user_id = $3`,
      [fIdFront, fIdBack, sellerPending.id]
    );
  }

  // Respuesta automática del vendedor 1
  await db.query(
    `INSERT INTO auto_replies (seller_id, message, enabled)
     VALUES ($1, 'Hola, gracias por escribir. Te confirmo disponibilidad en un momento. Entregamos en Parque Central o plaza acordada.', TRUE),
            ($2, 'Hola, gracias por tu mensaje. Preparamos los pedidos al día; dime cuántas porciones necesitas y en qué horario pasas.', TRUE)`,
    [seller1.id, seller2.id]
  );

  // Productos iniciales (9 aprobados + 2 en revisión para probar Panel Admin)
  const demoProducts = [
    {
      seller: seller1.id, cat: cTrastes, file: fCeramica, status: 'approved',
      title: 'Juego de cazuelas de barro curadas',
      desc: 'Piezas elaboradas a mano con barro rojo y curadas con cal y aceite listas para estufa o fogón. Incluye cazuela arrocera 4L y dos platos hondos.',
      price: 380, tags: ['artesanal', 'barro', 'curado', 'cocina'],
    },
    {
      seller: seller1.id, cat: cRopa, file: fTextiles, status: 'approved',
      title: 'Blusa bordada artesanal talla M',
      desc: 'Blusa de manta fresca con bordado tradicional a mano en flores de colores. Impecable, sin detalles de uso. Entrega en punto céntrico.',
      price: 260, tags: ['bordado', 'artesanal', 'talla-m', 'algodon'],
    },
    {
      seller: seller2.id, cat: cComida, file: fCocina, status: 'approved',
      title: 'Enchiladas verdes caseras (orden 4 pzas)',
      desc: 'Preparadas al momento con salsa verde martajada, pollo deshebrado, crema fresca de rancho y queso rallado. Listas para entrega hoy.',
      price: 130, tags: ['casero', 'recien-hecho', 'antojito', 'pollo'],
    },
    {
      seller: seller1.id, cat: cRopa, file: fTextiles, status: 'approved',
      title: 'Chamarra de mezclilla clásica talla G',
      desc: 'Chamarra de mezclilla gruesa en excelente estado, casi sin uso. Ideal para tardes frescas, botones metálicos completos.',
      price: 420, tags: ['mezclilla', 'casual', 'talla-g', 'seminueva'],
    },
    {
      seller: seller2.id, cat: cComida, file: fCocina, status: 'approved',
      title: 'Tamales de chipilín y elote (docena)',
      desc: 'Docena surtida de tamales chiapanecos recién salidos de la vaporera, hechos con hoja fresca y queso doble crema.',
      price: 180, tags: ['tamales', 'chiapas', 'casero', 'docena'],
    },
    {
      seller: seller1.id, cat: cTrastes, file: fCeramica, status: 'approved',
      title: 'Olla de barro tradicional 3 litros',
      desc: 'Olla perfecta para café de olla o frijoles caseros. Sin plomo ni esmaltes tóxicos, curada lista para estrenar.',
      price: 210, tags: ['barro', 'olla', 'cafe', 'artesanal'],
    },
    {
      seller: seller2.id, cat: cComida, file: fCocina, status: 'approved',
      title: 'Pastel de chocolate casero (rebanada doble)',
      desc: 'Bizcocho húmedo de cacao chiapaneco con cobertura cremosa de chocolate semiamargo, horneado hoy por la mañana.',
      price: 95, tags: ['postre', 'chocolate', 'reposteria', 'casero'],
    },
    {
      seller: seller1.id, cat: cRopa, file: fTextiles, status: 'approved',
      title: 'Guayabera de lino blanca talla M',
      desc: 'Prenda ligera de lino transpirable ideal para clima cálido. Planchada y en perfecto estado, entrega en persona.',
      price: 350, tags: ['lino', 'formal', 'talla-m', 'fresca'],
    },
    {
      seller: seller2.id, cat: cTrastes, file: fCeramica, status: 'approved',
      title: 'Juego de 4 tazas de cerámica esmaltada',
      desc: 'Cuatro tazas grandes para café o té, esmaltadas a mano en tono crema y azul marino. Sin despostilladuras.',
      price: 240, tags: ['ceramica', 'tazas', 'hogar', 'cafe'],
    },
    {
      seller: seller1.id, cat: cTrastes, file: fCeramica, status: 'pending',
      title: 'Comal de barro artesanal 38 cm',
      desc: 'Comal hecho a mano de barro resistente al fuego directo, curado y listo para tortillas hechas a mano.',
      price: 195, tags: ['barro', 'comal', 'cocina'],
    },
    {
      seller: seller2.id, cat: cComida, file: fCocina, status: 'pending',
      title: 'Pozole verde casero (porción familiar)',
      desc: 'Rinde para 4 personas, incluye maíz cacahuazintle, pollo deshebrado, rábanos, lechuga y tostadas.',
      price: 290, tags: ['pozole', 'familiar', 'casero'],
    },
  ];

  const insertedProductIds = [];
  for (const p of demoProducts) {
    const res = await db.query(
      `INSERT INTO products (seller_id, category_id, title, description, price_mxn, tags, status, reviewed_by, reviewed_at)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9) RETURNING id`,
      [
        p.seller, p.cat, p.title, p.desc, p.price, p.tags, p.status,
        p.status === 'approved' ? admin.id : null,
        p.status === 'approved' ? new Date() : null,
      ]
    );
    const pid = res.rows[0].id;
    insertedProductIds.push(pid);
    if (p.file) {
      await db.query(
        `INSERT INTO product_images (product_id, file_id, url, sort_order) VALUES ($1, $2, $3, 0)`,
        [pid, p.file, `/media/${p.file}`]
      );
    }
  }

  // Conversación + trato cerrado + reseña de ejemplo para que el perfil y reputación tengan datos reales
  const p0 = insertedProductIds[0];
  const conv = (await db.query(
    `INSERT INTO conversations (product_id, buyer_id, seller_id) VALUES ($1, $2, $3) RETURNING id`,
    [p0, client.id, seller1.id]
  )).rows[0];

  await db.query(
    `INSERT INTO messages (conversation_id, sender_id, body, is_auto_reply)
     VALUES
       ($1, $2, 'Hola Don Ramiro, ¿todavía tiene disponible el juego de cazuelas de barro?', FALSE),
       ($1, $3, 'Hola, gracias por escribir. Te confirmo disponibilidad en un momento. Entregamos en Parque Central o plaza acordada.', TRUE),
       ($1, $3, 'Sí están disponibles, podemos vernos hoy a las 5:00 pm en el parque central.', FALSE)`,
    [conv.id, client.id, seller1.id]
  );

  const deal = (await db.query(
    `INSERT INTO deals (conversation_id, product_id, buyer_id, seller_id, meeting_note, buyer_confirmed, seller_confirmed, status, closed_at)
     VALUES ($1, $2, $3, $4, 'Parque Central, 5:00 pm', TRUE, TRUE, 'confirmed', NOW()) RETURNING id`,
    [conv.id, p0, client.id, seller1.id]
  )).rows[0];

  await db.query(
    `INSERT INTO reviews (deal_id, author_id, target_user_id, product_id, user_rating, product_rating, tags, comment)
     VALUES ($1, $2, $3, $4, 5, 5, $5, 'Puntual y excelente producto curado, tal como en las fotos.')`,
    [deal.id, client.id, seller1.id, p0, ['Puntual', 'Producto como se describe', 'Trato amable']]
  );

  // Reporte de prueba abierto para que el admin tenga cola real
  await db.query(
    `INSERT INTO reports (reporter_id, target_type, target_id, reason, details, status)
     VALUES ($1, 'product', $2, 'Información falsa', 'Revisar si la foto principal corresponde al tamaño publicado.', 'open')`,
    [client.id, insertedProductIds[3]]
  );
}

async function ensureBootstrapped() {
  if (!bootstrapPromise) {
    bootstrapPromise = seedIfNeeded().catch((err) => {
      bootstrapPromise = null;
      throw err;
    });
  }
  return bootstrapPromise;
}

if (require.main === module) {
  ensureBootstrapped()
    .then(() => {
      console.log('[db] Esquema y datos semilla aplicados correctamente.');
      process.exit(0);
    })
    .catch((err) => {
      console.error('[db] Error aplicando migración:', err);
      process.exit(1);
    });
}

module.exports = { ensureBootstrapped };

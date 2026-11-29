require('dotenv').config();
const app = require('./app');
const { ensureBootstrapped } = require('./db/bootstrap');

const port = Number(process.env.PORT || 3000);

(async () => {
  try {
    await ensureBootstrapped();
    console.log('[swipemarket-api] Base de datos PostgreSQL inicializada.');
  } catch (err) {
    console.error('[swipemarket-api] Aviso en bootstrap:', err.message);
  }

  app.listen(port, '0.0.0.0', () => {
    console.log(`[swipemarket-api] Corriendo en http://0.0.0.0:${port}`);
  });
})();

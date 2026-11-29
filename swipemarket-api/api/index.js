const app = require('../src/app');
const { ensureBootstrapped } = require('../src/db/bootstrap');

module.exports = async (req, res) => {
  try {
    await ensureBootstrapped();
  } catch (err) {
    console.error('[bootstrap] Error:', err.message);
  }
  return app(req, res);
};

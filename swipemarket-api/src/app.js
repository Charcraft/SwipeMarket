require('dotenv').config();
const express = require('express');
const cors = require('cors');
const db = require('./db');
const apiRoutes = require('./routes');
const errorHandler = require('./middleware/errorHandler');

const app = express();

app.use(cors());
app.use(express.json({ limit: '12mb' }));
app.use(express.urlencoded({ extended: true, limit: '12mb' }));

app.get('/health', async (_req, res) => {
  try {
    const r = await db.query('SELECT NOW() AS server_time');
    res.json({
      success: true,
      data: {
        status: 'ok',
        service: 'swipemarket-api',
        version: '26.1.0',
        database: 'connected',
        server_time: r.rows[0].server_time,
      },
    });
  } catch (err) {
    res.status(503).json({
      success: false,
      code: 'SERVER_ERROR',
      message: 'Base de datos no disponible: ' + err.message,
    });
  }
});

app.get('/', (_req, res) => {
  res.json({
    success: true,
    data: {
      service: 'SwipeMarket API REST',
      version: '26.1.0',
      docs: '/health',
    },
  });
});

app.use('/', apiRoutes);
app.use('/api', apiRoutes);

app.use((_req, res) => {
  res.status(404).json({
    success: false,
    code: 'NOT_FOUND',
    message: 'Ruta no encontrada en la API',
  });
});

app.use(errorHandler);

module.exports = app;

function errorHandler(err, req, res, _next) {
  if (err && err.status && err.code) {
    const body = {
      success: false,
      code: err.code,
      message: err.message,
    };
    if (err.fields) body.fields = err.fields;
    return res.status(err.status).json(body);
  }

  if (err && err.code === '23505') {
    return res.status(409).json({
      success: false,
      code: 'CONFLICT',
      message: 'Ya existe un registro con esos datos',
    });
  }

  if (err && err.code === '22P02') {
    return res.status(400).json({
      success: false,
      code: 'VALIDATION_ERROR',
      message: 'Identificador o formato de datos inválido',
    });
  }

  console.error('[api-error]', req.method, req.originalUrl, err);
  return res.status(500).json({
    success: false,
    code: 'SERVER_ERROR',
    message: 'Ocurrió un error inesperado en el servidor',
  });
}

module.exports = errorHandler;

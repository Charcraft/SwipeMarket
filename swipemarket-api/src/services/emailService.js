const nodemailer = require('nodemailer');

const transporter = nodemailer.createTransport({
    host: process.env.EMAIL_HOST,
    port: process.env.EMAIL_PORT,
    secure: false,
    auth: {
        user: process.env.EMAIL_USER,
        pass: process.env.EMAIL_PASS,
    },
});

const sendRecoveryEmail = async (email, otp) => {
    const mailOptions = {
        from: '"SwipeMarket Soporte" <no-reply@swipemarket.com>',
        to: email, // <-- Corregido (antes decía toEmail)
        subject: 'Código de recuperación de contraseña',
        html: `
            <div style="font-family: Arial, sans-serif; padding: 20px; color: #141B34;">
                <h2 style="color: #3B82F6;">Recuperación de Contraseña</h2>
                <p>Has solicitado restablecer tu contraseña en SwipeMarket.</p>
                <p>Tu código de verificación de 6 dígitos es:</p>
                <h1 style="background: #F4F6FB; padding: 10px 20px; display: inline-block; letter-spacing: 5px; color: #141B34;">${otp}</h1>
                <p>Este código <b>caduca en 15 minutos</b> por seguridad de tu cuenta.</p>
            </div>
        `,
    };

    await transporter.sendMail(mailOptions);
};

// ¡ESTA LÍNEA ES LA QUE FALTABA Y CAUSABA EL TypeError!
module.exports = {
    sendRecoveryEmail,
};
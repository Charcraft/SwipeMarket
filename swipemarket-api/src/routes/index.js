const express = require('express');
const multer = require('multer');
const { requireAuth, optionalAuth, requireRole } = require('../middleware/auth');

const catalog = require('../controllers/catalogController');
const auth = require('../controllers/authController');
const seller = require('../controllers/sellerController');
const product = require('../controllers/productController');
const swipe = require('../controllers/swipeController');
const chat = require('../controllers/chatController');
const deal = require('../controllers/dealController');
const admin = require('../controllers/adminController');

const router = express.Router();
const upload = multer({
  storage: multer.memoryStorage(),
  limits: { fileSize: 10 * 1024 * 1024, files: 5 },
});

// Catálogos y media pública
router.get('/categories', catalog.getCategories);
router.get('/zones', catalog.getZones);
router.get('/media/:id', catalog.getPublicMedia);

// Autenticación (Sprint 1)
router.post('/auth/register', auth.register);
router.post('/auth/login', auth.login);
router.post('/auth/refresh', auth.refresh);
router.post('/auth/logout', requireAuth, auth.logout);
router.get('/auth/me', requireAuth, auth.me);
router.patch('/auth/me', requireAuth, auth.updateProfile);
router.post('/auth/recover-password', auth.recoverPassword);
router.post('/auth/reset-password', auth.resetPassword);

// Vendedores (Sprint 2 y 3)
router.post(
  '/sellers/apply',
  requireAuth,
  upload.fields([{ name: 'front', maxCount: 1 }, { name: 'back', maxCount: 1 }]),
  seller.applySeller
);
router.get('/sellers/status', requireAuth, seller.getSellerStatus);
router.get('/sellers/products', requireAuth, seller.getMyProducts);
router.get('/sellers/:id/public', optionalAuth, seller.getPublicSeller);

// Productos (Sprint 3, 4 y 5)
router.get('/products/swipe', requireAuth, product.listSwipeDeck);
router.get('/products', optionalAuth, product.listFeed);
router.get('/products/:id', optionalAuth, product.getProductDetail);
router.post('/products', requireAuth, upload.array('images', 5), product.createProduct);
router.patch('/products/:id', requireAuth, product.updateProduct);

// Swipes y favoritos (Sprint 5)
router.post('/swipes', requireAuth, swipe.recordSwipe);
router.post('/swipes/revisit', requireAuth, swipe.revisitDislikes);
router.get('/favorites', requireAuth, swipe.listFavorites);
router.delete('/favorites/:productId', requireAuth, swipe.removeFavorite);

// Chat y respuestas automáticas (Sprint 6)
router.get('/conversations', requireAuth, chat.listConversations);
router.post('/conversations', requireAuth, chat.createOrOpenConversation);
router.get('/conversations/:id/messages', requireAuth, chat.listMessages);
router.post('/conversations/:id/messages', requireAuth, chat.sendMessage);
router.get('/auto-reply', requireAuth, chat.getAutoReply);
router.put('/auto-reply', requireAuth, chat.putAutoReply);

// Tratos, calificaciones y reportes (Sprint 7 y 8)
router.get('/deals', requireAuth, deal.listDeals);
router.get('/deals/:id', requireAuth, deal.getDealDetail);
router.post('/deals', requireAuth, deal.createDeal);
router.patch('/deals/:id/confirm', requireAuth, deal.confirmDeal);
router.patch('/deals/:id/cancel', requireAuth, deal.cancelDeal);
router.post('/deals/:id/reviews', requireAuth, deal.createReview);
router.get('/users/:id/reviews', optionalAuth, deal.listUserReviews);
router.post('/reports', requireAuth, deal.createReport);

// Panel Administrador (Sprint 3 y 8)
router.get('/admin/summary', requireAuth, requireRole('admin'), admin.getAdminSummary);
router.get('/admin/sellers', requireAuth, requireRole('admin'), admin.listSellers);
router.get('/admin/sellers/:id/documents/:side', requireAuth, requireRole('admin'), admin.getSellerDocument);
router.patch('/admin/sellers/:id', requireAuth, requireRole('admin'), admin.reviewSeller);
router.get('/admin/products', requireAuth, requireRole('admin'), admin.listProducts);
router.patch('/admin/products/:id', requireAuth, requireRole('admin'), admin.reviewProduct);
router.get('/admin/reports', requireAuth, requireRole('admin'), admin.listReports);
router.patch('/admin/reports/:id', requireAuth, requireRole('admin'), admin.resolveReport);
router.get('/admin/users', requireAuth, requireRole('admin'), admin.listUsers);
router.patch('/admin/users/:id/status', requireAuth, requireRole('admin'), admin.updateUserStatus);

module.exports = router;

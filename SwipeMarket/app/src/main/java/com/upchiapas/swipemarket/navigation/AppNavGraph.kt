package com.upchiapas.swipemarket.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.upchiapas.swipemarket.model.auth.UserRole
import com.upchiapas.swipemarket.ui.views.admin.*
import com.upchiapas.swipemarket.ui.views.auth.splash.*
import com.upchiapas.swipemarket.ui.views.auth.welcome.*
import com.upchiapas.swipemarket.ui.views.auth.login.*
import com.upchiapas.swipemarket.ui.views.auth.register.*
import com.upchiapas.swipemarket.ui.views.auth.recover.*
import com.upchiapas.swipemarket.ui.views.chat.*
import com.upchiapas.swipemarket.ui.views.deal.*
import com.upchiapas.swipemarket.ui.views.detail.ProductDetailScreen
import com.upchiapas.swipemarket.ui.views.feed.MarketplaceScreen
import com.upchiapas.swipemarket.ui.views.profile.*
import com.upchiapas.swipemarket.ui.views.seller.*
import com.upchiapas.swipemarket.ui.views.swipe.*
import com.upchiapas.swipemarket.ui.views.common.rememberAppContainer

@Composable
fun SwipeMarketNavGraph() {
    val navController = rememberNavController()
    val container = rememberAppContainer()
    val currentUser by container.authRepository.observeCurrentUser().collectAsStateWithLifecycle(initialValue = null)
    val role = currentUser?.role ?: UserRole.CLIENT

    // Observa expiración de refresh token desde TokenAuthenticator (Vista 9.2)
    LaunchedEffect(Unit) {
        container.retrofitClient.sessionExpired.collect {
            navController.navigate("login?expired=true") {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    fun navigateHomeForRole(userRole: UserRole) {
        val home = when (userRole) {
            UserRole.ADMIN -> "admin_dashboard"
            UserRole.SELLER -> "seller_catalog"
            UserRole.CLIENT -> "marketplace"
        }
        navController.navigate(home) {
            popUpTo(0) { inclusive = true }
        }
    }

    fun navigateBottomTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    NavHost(
        navController = navController,
        startDestination = "splash",
        enterTransition = { fadeIn(animationSpec = tween(180)) },
        exitTransition = { fadeOut(animationSpec = tween(160)) },
        popEnterTransition = { fadeIn(animationSpec = tween(180)) },
        popExitTransition = { fadeOut(animationSpec = tween(160)) },
    ) {

        composable("splash") {
            SplashScreen(
                onFinished = { dest ->
                    navController.navigate(dest) { popUpTo("splash") { inclusive = true } }
                },
            )
        }

        composable("welcome") {
            WelcomeScreen(
                onRegisterClick = { navController.navigate("register") },
                onLoginClick = { navController.navigate("login?expired=false") },
            )
        }

        composable(
            route = "login?expired={expired}",
            arguments = listOf(navArgument("expired") { type = NavType.BoolType; defaultValue = false }),
        ) { entry ->
            val expired = entry.arguments?.getBoolean("expired") ?: false
            LoginScreen(
                sessionExpired = expired,
                onBack = { navController.navigate("welcome") { popUpTo("welcome") { inclusive = true } } },
                onLoginSuccess = { loggedRole -> navigateHomeForRole(loggedRole) },
                onRegisterClick = { navController.navigate("register") },
                onForgotPasswordClick = { navController.navigate("recover") },
            )
        }

        composable("register") {
            RegisterScreen(
                onBack = { navController.popBackStack() },
                onLoginClick = { navController.navigate("login?expired=false") },
                onRegistered = { newRole ->
                    if (newRole == UserRole.SELLER) {
                        navController.navigate("seller_validation") { popUpTo(0) { inclusive = true } }
                    } else {
                        navigateHomeForRole(newRole)
                    }
                },
            )
        }

        composable("recover") {
            RecoverPasswordScreen(
                onBack = { navController.popBackStack() },
                onDone = { navController.navigate("login?expired=false") { popUpTo("recover") { inclusive = true } } },
            )
        }

        // Feed / Marketplace (Sprint 4)
        composable("marketplace") {
            MarketplaceScreen(
                role = role,
                onProductClick = { pid -> navController.navigate("product_detail/$pid") },
                onFavoritesClick = { navController.navigate("favorites") },
                onPublishClick = { navController.navigate("publish_product") },
                onBottomNav = ::navigateBottomTab,
            )
        }

        // Swipe & Favoritos (Sprint 5)
        composable("swipe_categories") {
            SwipeCategoryScreen(
                role = role,
                onSelectCategory = { slug -> navController.navigate("swipe_deck/$slug") },
                onBottomNav = ::navigateBottomTab,
            )
        }

        composable(
            route = "swipe_deck/{category}",
            arguments = listOf(navArgument("category") { type = NavType.StringType }),
        ) { entry ->
            val cat = entry.arguments?.getString("category") ?: "all"
            SwipeDeckScreen(
                categorySlug = cat,
                onBack = { navController.popBackStack() },
                onProductClick = { pid -> navController.navigate("product_detail/$pid") },
                onFavoritesClick = { navController.navigate("favorites") },
            )
        }

        composable("favorites") {
            FavoritesScreen(
                onBack = { navController.popBackStack() },
                onProductClick = { pid -> navController.navigate("product_detail/$pid") },
                onGoDiscover = { navController.navigate("swipe_categories") },
            )
        }

        // Detalle y Chat (Sprint 6)
        composable(
            route = "product_detail/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.StringType }),
        ) { entry ->
            val pid = entry.arguments?.getString("productId") ?: ""
            ProductDetailScreen(
                productId = pid,
                onBack = { navController.popBackStack() },
                onSellerClick = { sid -> navController.navigate("public_seller/$sid") },
                onOpenConversation = { cid -> navController.navigate("chat/$cid") },
            )
        }

        composable("conversations") {
            ConversationsScreen(
                role = role,
                onOpenChat = { cid -> navController.navigate("chat/$cid") },
                onAutoReplyClick = { navController.navigate("auto_reply") },
                onExploreClick = { navController.navigate("marketplace") },
                onBottomNav = ::navigateBottomTab,
            )
        }

        composable(
            route = "chat/{conversationId}",
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType }),
        ) { entry ->
            val cid = entry.arguments?.getString("conversationId") ?: ""
            ChatScreen(
                conversationId = cid,
                onBack = { navController.popBackStack() },
                onOpenProduct = { pid -> navController.navigate("product_detail/$pid") },
                onOpenDeal = { did -> navController.navigate("deal_detail/$did") },
            )
        }

        composable("auto_reply") {
            AutoReplyScreen(onBack = { navController.popBackStack() })
        }

        // Tratos y Calificaciones (Sprint 7)
        composable("deals") {
            DealsScreen(
                role = role,
                onOpenDeal = { did -> navController.navigate("deal_detail/$did") },
                onReviewDeal = { did -> navController.navigate("review/$did") },
                onBottomNav = ::navigateBottomTab,
            )
        }

        composable(
            route = "deal_detail/{dealId}",
            arguments = listOf(navArgument("dealId") { type = NavType.StringType }),
        ) { entry ->
            val did = entry.arguments?.getString("dealId") ?: ""
            DealDetailScreen(
                dealId = did,
                onBack = { navController.popBackStack() },
                onReviewClick = { id -> navController.navigate("review/$id") },
            )
        }

        composable(
            route = "review/{dealId}",
            arguments = listOf(navArgument("dealId") { type = NavType.StringType }),
        ) { entry ->
            val did = entry.arguments?.getString("dealId") ?: ""
            ReviewScreen(
                dealId = did,
                onBack = { navController.popBackStack() },
                onDone = { navController.popBackStack() },
            )
        }

        // Vendedor (Sprint 2 y 3)
        composable("seller_validation") {
            SellerValidationScreen(
                onBack = {
                    if (!navController.popBackStack()) navigateHomeForRole(UserRole.SELLER)
                },
                onGoPublish = { navController.navigate("publish_product") },
                onGoCatalog = { navigateHomeForRole(UserRole.SELLER) },
            )
        }

        composable("seller_catalog") {
            SellerCatalogScreen(
                onPublishClick = { navController.navigate("publish_product") },
                onValidationClick = { navController.navigate("seller_validation") },
                onProductClick = { pid -> navController.navigate("product_detail/$pid") },
                onBottomNav = ::navigateBottomTab,
            )
        }

        composable("publish_product") {
            PublishProductScreen(
                onBack = { navController.popBackStack() },
                onGoCatalog = { navigateHomeForRole(UserRole.SELLER) },
            )
        }

        // Perfil (Sprint 8)
        composable("profile") {
            ProfileScreen(
                role = role,
                onProductClick = { pid -> navController.navigate("product_detail/$pid") },
                onDealClick = { did -> navController.navigate("deal_detail/$did") },
                onValidationClick = { navController.navigate("seller_validation") },
                onAutoReplyClick = { navController.navigate("auto_reply") },
                onLogout = { navController.navigate("welcome") { popUpTo(0) { inclusive = true } } },
                onBottomNav = ::navigateBottomTab,
            )
        }

        composable(
            route = "public_seller/{sellerId}",
            arguments = listOf(navArgument("sellerId") { type = NavType.StringType }),
        ) { entry ->
            val sid = entry.arguments?.getString("sellerId") ?: ""
            PublicSellerProfileScreen(
                sellerId = sid,
                onBack = { navController.popBackStack() },
                onProductClick = { pid -> navController.navigate("product_detail/$pid") },
            )
        }

        // Administrador (Sprint 3 y 8)
        composable("admin_dashboard") {
            AdminDashboardScreen(
                onReviewSeller = { sid -> navController.navigate("admin_seller/$sid") },
                onReviewProduct = { pid -> navController.navigate("admin_product/$pid") },
                onBottomNav = ::navigateBottomTab,
            )
        }

        composable(
            route = "admin_seller/{sellerId}",
            arguments = listOf(navArgument("sellerId") { type = NavType.StringType }),
        ) { entry ->
            val sid = entry.arguments?.getString("sellerId") ?: ""
            AdminSellerReviewScreen(sellerId = sid, onBack = { navController.popBackStack() })
        }

        composable(
            route = "admin_product/{productId}",
            arguments = listOf(navArgument("productId") { type = NavType.StringType }),
        ) { entry ->
            val pid = entry.arguments?.getString("productId") ?: ""
            AdminProductReviewScreen(productId = pid, onBack = { navController.popBackStack() })
        }

        composable("admin_reports") {
            AdminReportsScreen(onBottomNav = ::navigateBottomTab)
        }

        composable("admin_users") {
            AdminUsersScreen(onBottomNav = ::navigateBottomTab)
        }
    }
}

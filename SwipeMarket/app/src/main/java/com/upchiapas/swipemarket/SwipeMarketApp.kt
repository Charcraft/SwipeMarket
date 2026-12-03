package com.upchiapas.swipemarket

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.upchiapas.swipemarket.data.local.SwipeMarketDatabase
import com.upchiapas.swipemarket.data.remote.api.RetrofitClient
import com.upchiapas.swipemarket.data.repository.*
import com.upchiapas.swipemarket.data.sync.SyncManager
import com.upchiapas.swipemarket.util.NetworkMonitor
import com.upchiapas.swipemarket.util.TokenStorage

/**
 * Punto de entrada de la aplicación SwipeMarket.
 * Inicializa [AppContainer] (inyección manual limpia), arranca el monitor de red/sincronización
 * Offline-First y configura Coil con caché en memoria (25%) + disco (60 MB) compartiendo el
 * OkHttpClient autenticado para acelerar imágenes públicas y permitir documentos INE privados.
 */
class SwipeMarketApp : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.syncManager.startMonitoring()
    }

    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient(container.retrofitClient.okHttpClient)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("swipemarket_image_cache"))
                    .maxSizeBytes(60L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(220)
            .build()
}

class AppContainer(context: Context) {
    val tokenStorage = TokenStorage(context)
    val networkMonitor = NetworkMonitor(context)
    val database = SwipeMarketDatabase.getInstance(context)
    val retrofitClient = RetrofitClient(tokenStorage)
    val api = retrofitClient.api

    val syncManager = SyncManager(context, database, api, networkMonitor)

    val authRepository = AuthRepository(api, database, tokenStorage)
    val catalogRepository = CatalogRepository(api, database)
    val productRepository = ProductRepository(api, database, syncManager, networkMonitor)
    val swipeRepository = SwipeRepository(api, database, syncManager, networkMonitor)
    val chatRepository = ChatRepository(api, database, syncManager, networkMonitor)
    val dealRepository = DealRepository(api, database, syncManager, networkMonitor)
    val sellerRepository = SellerRepository(api, database)
    val reportRepository = ReportRepository(api, syncManager, networkMonitor)
    val adminRepository = AdminRepository(api, retrofitClient.baseUrl)
}

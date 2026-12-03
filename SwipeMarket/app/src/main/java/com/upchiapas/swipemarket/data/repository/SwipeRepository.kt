package com.upchiapas.swipemarket.data.repository

import com.upchiapas.swipemarket.data.local.*
import com.upchiapas.swipemarket.data.local.dao.*
import com.upchiapas.swipemarket.data.local.entity.*
import com.upchiapas.swipemarket.data.remote.api.*
import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
import com.upchiapas.swipemarket.data.remote.dto.deal.*
import com.upchiapas.swipemarket.data.remote.dto.admin.*
import com.upchiapas.swipemarket.data.sync.SyncManager
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.util.NetworkMonitor
import com.upchiapas.swipemarket.util.RecommendationEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SwipeRepository(
    private val api: SwipeMarketApi,
    private val db: SwipeMarketDatabase,
    private val syncManager: SyncManager,
    private val networkMonitor: NetworkMonitor,
) {
    fun observeFavorites(): Flow<List<Product>> =
        db.productDao().observeFavorites().map { list -> list.map { it.toModel() } }

    suspend fun getSwipeDeck(categorySlug: String? = null, limit: Int = 10): ApiResult<List<Product>> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.getSwipeDeck(category = categorySlug, limit = limit)
                val data = res.body()?.data?.map { it.toModel() }
                if (res.isSuccessful && data != null) {
                    if (data.isNotEmpty()) db.productDao().upsertAll(data.map { it.toEntity() })
                    ApiResult.Success(data)
                } else {
                    localSwipeDeck(categorySlug, ApiErrorMapper.fromResponse(res))
                }
            } catch (e: Exception) {
                localSwipeDeck(categorySlug, ApiErrorMapper.fromException(e))
            }
        }

    private suspend fun localSwipeDeck(categorySlug: String?, error: ApiError): ApiResult<List<Product>> {
        val swipedIds = db.swipeDao().getSwipedProductIds().toSet()
        val cached = db.productDao().getApprovedProducts()
            .map { it.toModel() }
            .filter { it.id !in swipedIds }
            .let { list ->
                if (!categorySlug.isNullOrBlank() && categorySlug != "all") {
                    list.filter { it.categorySlug.equals(categorySlug, ignoreCase = true) }
                } else list
            }

        if (cached.isEmpty() && swipedIds.isEmpty()) return ApiResult.Error(error)

        val prefs = db.swipeDao().getPreferences()
        val catPts = prefs.filter { it.prefType == "category" }.associate { it.prefKey to it.points }
        val tagPts = prefs.filter { it.prefType == "tag" }.associate { it.prefKey to it.points }
        val userZone = db.userDao().getCurrentUser()?.zoneId
        val ranked = RecommendationEngine.rankWithExploration(cached, catPts, tagPts, userZone)
        return ApiResult.Success(ranked, fromCache = true)
    }

    /**
     * Registra un swipe (like/dislike) de forma Offline-First:
     * 1) Guarda en Room + actualiza preferencias locales (+2 / -1) + marca favorito al instante.
     * 2) Si hay red lo sube inmediatamente; si no, lo encola en SyncManager para subir al volver internet.
     */
    suspend fun recordSwipe(product: Product, direction: SwipeDirection): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            val isLike = direction == SwipeDirection.LIKE
            db.swipeDao().upsert(
                SwipeEntity(
                    productId = product.id,
                    direction = direction.apiValue,
                    revisited = false,
                    syncStatus = SyncStatus.PENDING.name,
                )
            )
            db.productDao().setFavorite(product.id, isLike)
            updateLocalPreferences(product, if (isLike) RecommendationEngine.DELTA_LIKE else RecommendationEngine.DELTA_DISLIKE)

            val req = SwipeRequestDto(product.id, direction.apiValue)
            if (!networkMonitor.isConnectedNow()) {
                syncManager.enqueueAction(SyncActionType.SWIPE, req, id = "swipe:${product.id}")
                return@withContext ApiResult.Success(Unit, fromCache = true, pendingSync = true)
            }

            try {
                val res = api.recordSwipe(req)
                if (res.isSuccessful) {
                    db.swipeDao().upsert(
                        SwipeEntity(product.id, direction.apiValue, false, SyncStatus.SYNCED.name)
                    )
                    ApiResult.Success(Unit)
                } else {
                    syncManager.enqueueAction(SyncActionType.SWIPE, req, id = "swipe:${product.id}")
                    ApiResult.Success(Unit, fromCache = true, pendingSync = true)
                }
            } catch (_: Exception) {
                syncManager.enqueueAction(SyncActionType.SWIPE, req, id = "swipe:${product.id}")
                ApiResult.Success(Unit, fromCache = true, pendingSync = true)
            }
        }

    suspend fun toggleFavorite(product: Product): ApiResult<Boolean> = withContext(Dispatchers.IO) {
        val nextFav = !product.isFavorite
        db.productDao().setFavorite(product.id, nextFav)
        if (nextFav) {
            recordSwipe(product, SwipeDirection.LIKE)
            ApiResult.Success(true)
        } else {
            db.swipeDao().removeFavoriteSwipe(product.id)
            runCatching { api.removeFavorite(product.id) }
            ApiResult.Success(false)
        }
    }

    suspend fun getFavorites(categorySlug: String? = null): ApiResult<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getFavorites(categorySlug)
            val data = res.body()?.data?.map { it.toModel().copy(isFavorite = true) }
            if (res.isSuccessful && data != null) {
                if (data.isNotEmpty()) db.productDao().upsertAll(data.map { it.toEntity() })
                ApiResult.Success(data)
            } else {
                val local = db.productDao().getFavorites().map { it.toModel() }
                ApiResult.Success(local, fromCache = true)
            }
        } catch (_: Exception) {
            val local = db.productDao().getFavorites().map { it.toModel() }
            ApiResult.Success(local, fromCache = true)
        }
    }

    suspend fun revisitDislikes(categorySlug: String? = null): ApiResult<Unit> = withContext(Dispatchers.IO) {
        db.swipeDao().markAllDislikesRevisited()
        runCatching { api.revisitDislikes(RevisitRequestDto(categorySlug)) }
        ApiResult.Success(Unit)
    }

    private suspend fun updateLocalPreferences(product: Product, delta: Int) {
        val existing = db.swipeDao().getPreferences().associateBy { it.prefId }
        val keys = buildList {
            if (product.categorySlug.isNotBlank()) add("category" to product.categorySlug.lowercase())
            product.tags.forEach { t ->
                val clean = t.trim().lowercase()
                if (clean.isNotBlank()) add("tag" to clean)
            }
        }
        for ((type, key) in keys) {
            val id = "$type:$key"
            val cur = existing[id]?.points ?: 0
            db.swipeDao().upsertPreference(
                UserPreferenceEntity(id, type, key, RecommendationEngine.clampPoints(cur, delta))
            )
        }
    }
}

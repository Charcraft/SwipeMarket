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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class ProductRepository(
    private val api: SwipeMarketApi,
    private val db: SwipeMarketDatabase,
    private val syncManager: SyncManager,
    private val networkMonitor: NetworkMonitor,
) {
    fun observeCachedProducts(): Flow<List<Product>> =
        db.productDao().observeApprovedProducts().map { list -> list.map { it.toModel() } }

    suspend fun getFeed(filter: ProductFilter, page: Int = 1, limit: Int = 20): ApiResult<PagedProducts> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.getFeedProducts(
                    page = page,
                    limit = limit,
                    category = filter.categorySlug,
                    query = filter.query.takeIf { it.isNotBlank() },
                    sort = filter.sort.apiValue,
                    minPrice = filter.minPrice,
                    maxPrice = filter.maxPrice,
                    maxKm = filter.maxKm,
                    verifiedOnly = filter.verifiedOnly.takeIf { it },
                )
                val body = res.body()
                if (res.isSuccessful && body?.success == true && body.data != null) {
                    val products = body.data.map { it.toModel() }
                    if (page == 1 && filter.query.isBlank() && filter.categorySlug == null) {
                        db.productDao().upsertAll(products.map { it.toEntity() })
                    } else if (products.isNotEmpty()) {
                        db.productDao().upsertAll(products.map { it.toEntity() })
                    }
                    ApiResult.Success(
                        PagedProducts(
                            items = products,
                            page = body.meta?.page ?: page,
                            hasMore = body.meta?.hasMore ?: false,
                            total = body.meta?.total ?: products.size,
                        )
                    )
                } else {
                    fallbackFromRoom(filter, ApiErrorMapper.fromResponse(res))
                }
            } catch (e: Exception) {
                fallbackFromRoom(filter, ApiErrorMapper.fromException(e))
            }
        }

    private suspend fun fallbackFromRoom(filter: ProductFilter, error: ApiError): ApiResult<PagedProducts> {
        val local = db.productDao().getApprovedProducts().map { it.toModel() }
        if (local.isEmpty()) return ApiResult.Error(error)

        var filtered = local
        if (!filter.categorySlug.isNullOrBlank()) {
            filtered = filtered.filter { it.categorySlug.equals(filter.categorySlug, ignoreCase = true) }
        }
        if (filter.query.isNotBlank()) {
            val q = filter.query.lowercase()
            filtered = filtered.filter {
                it.title.lowercase().contains(q) ||
                    it.description.lowercase().contains(q) ||
                    it.tags.any { t -> t.lowercase().contains(q) }
            }
        }
        if (filter.minPrice != null) filtered = filtered.filter { it.priceMxn >= filter.minPrice }
        if (filter.maxPrice != null) filtered = filtered.filter { it.priceMxn <= filter.maxPrice }
        if (filter.verifiedOnly) filtered = filtered.filter { it.isSellerVerified }
        filtered = when (filter.sort) {
            ProductSort.PRICE_ASC -> filtered.sortedBy { it.priceMxn }
            ProductSort.PRICE_DESC -> filtered.sortedByDescending { it.priceMxn }
            ProductSort.RECENT -> filtered.sortedByDescending { it.createdAt }
            ProductSort.RECOMMENDED -> filtered.sortedByDescending { it.recommendationScore }
        }

        return ApiResult.Success(
            data = PagedProducts(filtered, page = 1, hasMore = false, total = filtered.size),
            fromCache = true,
        )
    }

    suspend fun getProductDetail(productId: String): ApiResult<Product> = withContext(Dispatchers.IO) {
        try {
            val res = api.getProductDetail(productId)
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                val model = dto.toModel()
                db.productDao().upsert(model.toEntity())
                ApiResult.Success(model)
            } else {
                val cached = db.productDao().getById(productId)?.toModel()
                if (cached != null) ApiResult.Success(cached, fromCache = true)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            val cached = db.productDao().getById(productId)?.toModel()
            if (cached != null) ApiResult.Success(cached, fromCache = true)
            else ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    /**
     * Publicar producto con soporte Offline-First:
     * Si hay internet lo envía directo a la nube; si no hay conexión lo guarda localmente en Room
     * con syncStatus = PENDING y lo encola en SyncManager para subir automáticamente al reconectar.
     */
    suspend fun createProduct(
        title: String,
        description: String,
        priceMxn: Double,
        categorySlug: String,
        categoryName: String,
        tags: List<String>,
        imagesBase64: List<String>,
    ): ApiResult<Product> = withContext(Dispatchers.IO) {
        val localUuid = UUID.randomUUID().toString()
        val req = CreateProductRequestDto(
            clientLocalId = localUuid,
            title = title.trim(),
            description = description.trim(),
            priceMxn = priceMxn,
            categorySlug = categorySlug,
            tags = tags,
            imagesBase64 = imagesBase64,
        )

        val currentUser = db.userDao().getCurrentUser()
        val localProduct = Product(
            id = "local:$localUuid",
            sellerId = currentUser?.id ?: "",
            categoryId = when (categorySlug) { "ropa" -> 1; "trastes" -> 2; else -> 3 },
            categoryName = categoryName,
            categorySlug = categorySlug,
            title = req.title,
            description = req.description,
            priceMxn = req.priceMxn,
            tags = tags,
            status = "pending",
            sellerName = currentUser?.sellerDisplayName ?: currentUser?.fullName ?: "Mi tienda",
            isSellerVerified = currentUser?.sellerStatus == "approved",
            zoneName = currentUser?.zoneName ?: "Tu zona",
            syncStatus = SyncStatus.PENDING,
        )

        if (!networkMonitor.isConnectedNow()) {
            db.productDao().upsert(localProduct.toEntity())
            syncManager.enqueueAction(SyncActionType.CREATE_PRODUCT, req, id = "prod:$localUuid")
            return@withContext ApiResult.Success(localProduct, fromCache = true, pendingSync = true)
        }

        try {
            val res = api.createProduct(req)
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                val created = dto.toModel()
                db.productDao().upsert(created.toEntity())
                ApiResult.Success(created)
            } else {
                val err = ApiErrorMapper.fromResponse(res)
                if (err is ApiError.SellerNotApproved || err is ApiError.Validation || err is ApiError.Forbidden) {
                    ApiResult.Error(err)
                } else {
                    db.productDao().upsert(localProduct.toEntity())
                    syncManager.enqueueAction(SyncActionType.CREATE_PRODUCT, req, id = "prod:$localUuid")
                    ApiResult.Success(localProduct, fromCache = true, pendingSync = true)
                }
            }
        } catch (_: Exception) {
            db.productDao().upsert(localProduct.toEntity())
            syncManager.enqueueAction(SyncActionType.CREATE_PRODUCT, req, id = "prod:$localUuid")
            ApiResult.Success(localProduct, fromCache = true, pendingSync = true)
        }
    }
}

package com.upchiapas.swipemarket.data.remote.dto.product

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
import com.upchiapas.swipemarket.data.remote.dto.deal.*
import com.upchiapas.swipemarket.data.remote.dto.admin.*
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.upchiapas.swipemarket.BuildConfig
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*
import com.upchiapas.swipemarket.util.Formatters
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

// --- Product & Swipe DTOs ---
data class ProductDto(
    val id: String = "",
    @SerializedName("seller_id") val sellerId: String = "",
    @SerializedName("category_id") val categoryId: Int = 1,
    @SerializedName("category_name") val categoryName: String? = "",
    @SerializedName("category_slug") val categorySlug: String? = "",
    val title: String = "",
    val description: String = "",
    @SerializedName("price_mxn") val priceMxn: Double = 0.0,
    val tags: List<String>? = emptyList(),
    val status: String = "approved",
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("seller_name") val sellerName: String? = "Vendedor local",
    @SerializedName("is_seller_verified") val isSellerVerified: Boolean? = false,
    @SerializedName("seller_rating") val sellerRating: Double? = 4.8,
    @SerializedName("seller_reviews_count") val sellerReviewsCount: Int? = 0,
    @SerializedName("seller_zone_id") val sellerZoneId: Int? = null,
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("distance_km") val distanceKm: Double? = null,
    @SerializedName("distance_label") val distanceLabel: String? = null,
    val images: List<String>? = emptyList(),
    @SerializedName("is_favorite") val isFavorite: Boolean? = false,
    @SerializedName("recommendation_score") val recommendationScore: Int? = 0,
    @SerializedName("created_at") val createdAt: String? = "",
)

fun ProductDto.toModel(baseUrl: String = BuildConfig.API_BASE_URL) = Product(
    id = id, sellerId = sellerId, categoryId = categoryId,
    categoryName = categoryName.orEmpty(), categorySlug = categorySlug.orEmpty(),
    title = title, description = description, priceMxn = priceMxn,
    tags = tags.orEmpty(), status = status, rejectionReason = rejectionReason,
    sellerName = sellerName ?: "Vendedor local",
    isSellerVerified = isSellerVerified ?: false,
    sellerRating = sellerRating ?: 4.8, sellerReviewsCount = sellerReviewsCount ?: 0,
    sellerZoneId = sellerZoneId, zoneName = zoneName.orEmpty(),
    distanceKm = distanceKm, distanceLabel = distanceLabel ?: zoneName.orEmpty().ifBlank { "En tu zona" },
    images = images.orEmpty().mapNotNull { Formatters.resolveMediaUrl(baseUrl, it) },
    isFavorite = isFavorite ?: false, recommendationScore = recommendationScore ?: 0,
    createdAt = createdAt.orEmpty(), syncStatus = SyncStatus.SYNCED,
)

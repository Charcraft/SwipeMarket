package com.upchiapas.swipemarket.data.local.entity

import com.upchiapas.swipemarket.data.local.dao.*
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val sellerId: String,
    val categoryId: Int,
    val categoryName: String,
    val categorySlug: String,
    val title: String,
    val description: String,
    val priceMxn: Double,
    val tagsCsv: String,
    val status: String,
    val rejectionReason: String?,
    val sellerName: String,
    val isSellerVerified: Boolean,
    val sellerRating: Double,
    val sellerReviewsCount: Int,
    val sellerZoneId: Int?,
    val zoneName: String,
    val distanceKm: Double?,
    val distanceLabel: String,
    val imagesCsv: String,
    val isFavorite: Boolean,
    val recommendationScore: Int,
    val createdAt: String,
    val syncStatus: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

fun ProductEntity.toModel() = Product(
    id = id, sellerId = sellerId, categoryId = categoryId,
    categoryName = categoryName, categorySlug = categorySlug,
    title = title, description = description, priceMxn = priceMxn,
    tags = tagsCsv.split("|").filter { it.isNotBlank() },
    status = status, rejectionReason = rejectionReason,
    sellerName = sellerName, isSellerVerified = isSellerVerified,
    sellerRating = sellerRating, sellerReviewsCount = sellerReviewsCount,
    sellerZoneId = sellerZoneId, zoneName = zoneName,
    distanceKm = distanceKm, distanceLabel = distanceLabel,
    images = imagesCsv.split("|").filter { it.isNotBlank() },
    isFavorite = isFavorite, recommendationScore = recommendationScore,
    createdAt = createdAt,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
)

fun Product.toEntity() = ProductEntity(
    id = id, sellerId = sellerId, categoryId = categoryId,
    categoryName = categoryName, categorySlug = categorySlug,
    title = title, description = description, priceMxn = priceMxn,
    tagsCsv = tags.joinToString("|"),
    status = status, rejectionReason = rejectionReason,
    sellerName = sellerName, isSellerVerified = isSellerVerified,
    sellerRating = sellerRating, sellerReviewsCount = sellerReviewsCount,
    sellerZoneId = sellerZoneId, zoneName = zoneName,
    distanceKm = distanceKm, distanceLabel = distanceLabel,
    imagesCsv = images.joinToString("|"),
    isFavorite = isFavorite, recommendationScore = recommendationScore,
    createdAt = createdAt, syncStatus = syncStatus.name,
)

package com.upchiapas.swipemarket.model.product

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class Product(
    val id: String,
    val sellerId: String,
    val categoryId: Int,
    val categoryName: String,
    val categorySlug: String,
    val title: String,
    val description: String,
    val priceMxn: Double,
    val tags: List<String>,
    val status: String,
    val rejectionReason: String? = null,
    val sellerName: String,
    val isSellerVerified: Boolean,
    val sellerRating: Double = 4.8,
    val sellerReviewsCount: Int = 0,
    val sellerZoneId: Int? = null,
    val zoneName: String = "",
    val distanceKm: Double? = null,
    val distanceLabel: String = "En tu zona",
    val images: List<String> = emptyList(),
    val isFavorite: Boolean = false,
    val recommendationScore: Int = 0,
    val createdAt: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
)

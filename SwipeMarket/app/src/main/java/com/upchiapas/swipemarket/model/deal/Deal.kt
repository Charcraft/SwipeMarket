package com.upchiapas.swipemarket.model.deal

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class Deal(
    val id: String,
    val conversationId: String,
    val productId: String,
    val productTitle: String,
    val productPrice: Double,
    val productImage: String = "",
    val categoryName: String = "",
    val buyerId: String,
    val buyerName: String = "",
    val sellerId: String,
    val sellerName: String = "",
    val sellerVerified: Boolean = false,
    val meetingNote: String = "",
    val buyerConfirmed: Boolean = false,
    val sellerConfirmed: Boolean = false,
    val status: String = "in_progress",
    val createdAt: String = "",
    val closedAt: String? = null,
    val myReviewSubmitted: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
)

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

@Entity(tableName = "deals")
data class DealEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val productId: String,
    val productTitle: String,
    val productPrice: Double,
    val productImage: String,
    val categoryName: String,
    val buyerId: String,
    val buyerName: String,
    val sellerId: String,
    val sellerName: String,
    val sellerVerified: Boolean,
    val meetingNote: String,
    val buyerConfirmed: Boolean,
    val sellerConfirmed: Boolean,
    val status: String,
    val createdAt: String,
    val closedAt: String?,
    val myReviewSubmitted: Boolean,
    val syncStatus: String,
)

fun DealEntity.toModel() = Deal(
    id, conversationId, productId, productTitle, productPrice, productImage, categoryName,
    buyerId, buyerName, sellerId, sellerName, sellerVerified, meetingNote,
    buyerConfirmed, sellerConfirmed, status, createdAt, closedAt, myReviewSubmitted,
    runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
)

fun Deal.toEntity() = DealEntity(
    id, conversationId, productId, productTitle, productPrice, productImage, categoryName,
    buyerId, buyerName, sellerId, sellerName, sellerVerified, meetingNote,
    buyerConfirmed, sellerConfirmed, status, createdAt, closedAt, myReviewSubmitted, syncStatus.name,
)

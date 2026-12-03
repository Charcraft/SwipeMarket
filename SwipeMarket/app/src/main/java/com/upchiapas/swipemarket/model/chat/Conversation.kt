package com.upchiapas.swipemarket.model.chat

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class Conversation(
    val id: String,
    val productId: String,
    val productTitle: String,
    val productPrice: Double,
    val productImage: String,
    val buyerId: String,
    val sellerId: String,
    val otherUserId: String,
    val otherUserName: String,
    val otherIsVerified: Boolean,
    val otherRating: Double,
    val lastMessage: String,
    val lastIsAutoReply: Boolean,
    val lastMessageAt: String,
    val dealId: String? = null,
    val dealStatus: String? = null,
)

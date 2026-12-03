package com.upchiapas.swipemarket.data.remote.dto.chat

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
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

// --- Chat DTOs ---
data class ConversationDto(
    val id: String = "",
    @SerializedName("product_id") val productId: String = "",
    @SerializedName("product_title") val productTitle: String? = "",
    @SerializedName("product_price") val productPrice: Double? = 0.0,
    @SerializedName("product_image") val productImage: String? = "",
    @SerializedName("buyer_id") val buyerId: String = "",
    @SerializedName("seller_id") val sellerId: String = "",
    @SerializedName("other_user_id") val otherUserId: String? = "",
    @SerializedName("other_user_name") val otherUserName: String? = "Usuario",
    @SerializedName("other_is_verified") val otherIsVerified: Boolean? = false,
    @SerializedName("other_rating") val otherRating: Double? = 5.0,
    @SerializedName("last_message") val lastMessage: String? = "",
    @SerializedName("last_is_auto_reply") val lastIsAutoReply: Boolean? = false,
    @SerializedName("last_message_at") val lastMessageAt: String? = "",
    @SerializedName("deal_id") val dealId: String? = null,
    @SerializedName("deal_status") val dealStatus: String? = null,
)

fun ConversationDto.toModel(baseUrl: String = BuildConfig.API_BASE_URL) = Conversation(
    id = id, productId = productId, productTitle = productTitle.orEmpty(),
    productPrice = productPrice ?: 0.0,
    productImage = Formatters.resolveMediaUrl(baseUrl, productImage).orEmpty(),
    buyerId = buyerId, sellerId = sellerId,
    otherUserId = otherUserId.orEmpty(), otherUserName = otherUserName ?: "Usuario",
    otherIsVerified = otherIsVerified ?: false, otherRating = otherRating ?: 5.0,
    lastMessage = lastMessage.orEmpty(), lastIsAutoReply = lastIsAutoReply ?: false,
    lastMessageAt = lastMessageAt.orEmpty(), dealId = dealId, dealStatus = dealStatus,
)

package com.upchiapas.swipemarket.data.remote.dto.deal

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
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

// --- Deal, Review, Report DTOs ---
data class DealDto(
    val id: String = "",
    @SerializedName("conversation_id") val conversationId: String = "",
    @SerializedName("product_id") val productId: String = "",
    @SerializedName("product_title") val productTitle: String? = "",
    @SerializedName("product_price") val productPrice: Double? = 0.0,
    @SerializedName("product_image") val productImage: String? = "",
    @SerializedName("category_name") val categoryName: String? = "",
    @SerializedName("buyer_id") val buyerId: String = "",
    @SerializedName("buyer_name") val buyerName: String? = "",
    @SerializedName("seller_id") val sellerId: String = "",
    @SerializedName("seller_name") val sellerName: String? = "",
    @SerializedName("seller_verified") val sellerVerified: Boolean? = false,
    @SerializedName("meeting_note") val meetingNote: String? = "",
    @SerializedName("buyer_confirmed") val buyerConfirmed: Boolean = false,
    @SerializedName("seller_confirmed") val sellerConfirmed: Boolean = false,
    val status: String = "in_progress",
    @SerializedName("created_at") val createdAt: String? = "",
    @SerializedName("closed_at") val closedAt: String? = null,
    @SerializedName("my_review_submitted") val myReviewSubmitted: Boolean? = false,
)

fun DealDto.toModel(baseUrl: String = BuildConfig.API_BASE_URL) = Deal(
    id, conversationId, productId, productTitle.orEmpty(), productPrice ?: 0.0,
    Formatters.resolveMediaUrl(baseUrl, productImage).orEmpty(), categoryName.orEmpty(),
    buyerId, buyerName.orEmpty(), sellerId, sellerName.orEmpty(), sellerVerified ?: false,
    meetingNote.orEmpty(), buyerConfirmed, sellerConfirmed, status,
    createdAt.orEmpty(), closedAt, myReviewSubmitted ?: false, SyncStatus.SYNCED,
)

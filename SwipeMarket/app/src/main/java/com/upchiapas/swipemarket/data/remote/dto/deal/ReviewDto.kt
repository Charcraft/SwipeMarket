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

data class ReviewDto(
    val id: String = "",
    @SerializedName("deal_id") val dealId: String? = "",
    @SerializedName("author_name") val authorName: String? = "Usuario",
    @SerializedName("product_title") val productTitle: String? = "",
    @SerializedName("user_rating") val userRating: Int = 5,
    @SerializedName("product_rating") val productRating: Int? = 5,
    val tags: List<String>? = emptyList(),
    val comment: String? = "",
    @SerializedName("created_at") val createdAt: String? = "",
)

fun ReviewDto.toModel() = Review(
    id, dealId.orEmpty(), authorName ?: "Usuario", productTitle.orEmpty(),
    userRating, productRating ?: userRating, tags.orEmpty(), comment.orEmpty(), createdAt.orEmpty(),
)

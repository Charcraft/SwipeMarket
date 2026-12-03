package com.upchiapas.swipemarket.data.remote.dto.auth

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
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

data class UserDto(
    val id: String = "",
    val email: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val role: String = "client",
    @SerializedName("zone_id") val zoneId: Int? = 1,
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("zone_state") val zoneState: String? = "",
    @SerializedName("seller_display_name") val sellerDisplayName: String? = null,
    @SerializedName("seller_bio") val sellerBio: String? = "",
    @SerializedName("seller_status") val sellerStatus: String? = null,
    @SerializedName("seller_rejection_reason") val sellerRejectionReason: String? = null,
    @SerializedName("favorites_count") val favoritesCount: Int? = 0,
    @SerializedName("confirmed_deals_count") val confirmedDealsCount: Int? = 0,
    @SerializedName("rating_avg") val ratingAvg: Double? = 0.0,
    @SerializedName("reviews_count") val reviewsCount: Int? = 0,
    @SerializedName("active_products_count") val activeProductsCount: Int? = 0,
    @SerializedName("is_suspended") val isSuspended: Boolean? = false,
)

fun UserDto.toModel() = UserProfile(
    id = id, email = email, fullName = fullName, role = UserRole.fromApi(role),
    zoneId = zoneId ?: 1, zoneName = zoneName.orEmpty(), zoneState = zoneState.orEmpty(),
    sellerDisplayName = sellerDisplayName, sellerBio = sellerBio.orEmpty(),
    sellerStatus = sellerStatus, sellerRejectionReason = sellerRejectionReason,
    favoritesCount = favoritesCount ?: 0, confirmedDealsCount = confirmedDealsCount ?: 0,
    ratingAvg = ratingAvg ?: 0.0, reviewsCount = reviewsCount ?: 0,
    activeProductsCount = activeProductsCount ?: 0, isSuspended = isSuspended ?: false,
)

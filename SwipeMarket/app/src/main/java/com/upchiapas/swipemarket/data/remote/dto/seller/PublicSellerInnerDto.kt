package com.upchiapas.swipemarket.data.remote.dto.seller

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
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

data class PublicSellerInnerDto(
    val id: String = "",
    @SerializedName("display_name") val displayName: String = "",
    val bio: String = "",
    @SerializedName("is_verified") val isVerified: Boolean = false,
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("zone_state") val zoneState: String? = "",
    @SerializedName("confirmed_deals") val confirmedDeals: Int = 0,
    @SerializedName("rating_avg") val ratingAvg: Double = 0.0,
    @SerializedName("reviews_count") val reviewsCount: Int = 0,
)

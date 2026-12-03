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

data class SellerStatusDto(
    @SerializedName("user_id") val userId: String = "",
    @SerializedName("display_name") val displayName: String? = "",
    val bio: String? = "",
    @SerializedName("doc_type") val docType: String? = "INE",
    @SerializedName("has_front") val hasFront: Boolean? = false,
    @SerializedName("has_back") val hasBack: Boolean? = false,
    val status: String = "not_submitted",
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
)

fun SellerStatusDto.toModel() = SellerProfileStatus(
    userId, displayName.orEmpty(), bio.orEmpty(), docType ?: "INE",
    hasFront ?: false, hasBack ?: false, status, rejectionReason,
)

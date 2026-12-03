package com.upchiapas.swipemarket.data.remote.dto.admin

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
import com.upchiapas.swipemarket.data.remote.dto.deal.*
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

data class PendingSellerDto(
    @SerializedName("user_id") val userId: String = "",
    @SerializedName("display_name") val displayName: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "",
    @SerializedName("doc_type") val docType: String = "INE",
    @SerializedName("front_file_id") val frontFileId: String? = null,
    @SerializedName("back_file_id") val backFileId: String? = null,
    @SerializedName("zone_name") val zoneName: String? = "",
    val status: String = "pending",
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = "",
)

fun PendingSellerDto.toModel() = PendingSellerItem(
    userId, displayName, fullName, email, phone, bio, docType,
    frontFileId != null, backFileId != null, zoneName.orEmpty(), status, rejectionReason, updatedAt.orEmpty(),
)

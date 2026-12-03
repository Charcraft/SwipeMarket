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

data class ManagedUserDto(
    val id: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val email: String = "",
    val role: String = "client",
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("seller_status") val sellerStatus: String? = null,
    @SerializedName("is_suspended") val isSuspended: Boolean = false,
    @SerializedName("suspended_reason") val suspendedReason: String? = null,
    @SerializedName("reports_count") val reportsCount: Int = 0,
)

fun ManagedUserDto.toModel() = ManagedUser(
    id, fullName, email, UserRole.fromApi(role), zoneName.orEmpty(),
    sellerStatus, isSuspended, suspendedReason, reportsCount,
)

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

// --- Admin DTOs ---
data class AdminSummaryDto(
    @SerializedName("pending_sellers") val pendingSellers: Int = 0,
    @SerializedName("pending_products") val pendingProducts: Int = 0,
    @SerializedName("open_reports") val openReports: Int = 0,
    @SerializedName("total_users") val totalUsers: Int = 0,
    @SerializedName("suspended_users") val suspendedUsers: Int = 0,
)

fun AdminSummaryDto.toModel() = AdminSummary(pendingSellers, pendingProducts, openReports, totalUsers, suspendedUsers)

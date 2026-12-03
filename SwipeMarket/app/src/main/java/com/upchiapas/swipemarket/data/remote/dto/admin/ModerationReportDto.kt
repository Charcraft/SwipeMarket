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

data class ModerationReportDto(
    val id: String = "",
    @SerializedName("target_type") val targetType: String = "product",
    @SerializedName("target_id") val targetId: String = "",
    @SerializedName("target_label") val targetLabel: String? = "",
    @SerializedName("target_user_id") val targetUserId: String? = "",
    @SerializedName("reporter_name") val reporterName: String? = "",
    val reason: String = "",
    val details: String? = "",
    val status: String = "open",
    @SerializedName("resolution_note") val resolutionNote: String? = null,
    @SerializedName("created_at") val createdAt: String? = "",
)

fun ModerationReportDto.toModel() = ModerationReport(
    id, targetType, targetId, targetLabel.orEmpty(), targetUserId.orEmpty(),
    reporterName.orEmpty(), reason, details.orEmpty(), status, resolutionNote, createdAt.orEmpty(),
)

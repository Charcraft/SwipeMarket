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

data class MessageDto(
    val id: Long = 0L,
    @SerializedName("conversation_id") val conversationId: String = "",
    @SerializedName("sender_id") val senderId: String = "",
    @SerializedName("sender_name") val senderName: String? = "",
    val body: String = "",
    @SerializedName("is_auto_reply") val isAutoReply: Boolean? = false,
    @SerializedName("is_mine") val isMine: Boolean? = false,
    @SerializedName("created_at") val createdAt: String? = "",
)

fun MessageDto.toModel() = ChatMessage(
    id = id, localId = "srv:$id", conversationId = conversationId,
    senderId = senderId, senderName = senderName.orEmpty(), body = body,
    isAutoReply = isAutoReply ?: false, isMine = isMine ?: false,
    createdAt = createdAt.orEmpty(), syncStatus = SyncStatus.SYNCED,
)

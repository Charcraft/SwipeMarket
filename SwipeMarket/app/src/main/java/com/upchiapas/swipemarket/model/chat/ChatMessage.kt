package com.upchiapas.swipemarket.model.chat

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class ChatMessage(
    val id: Long,
    val localId: String = "",
    val conversationId: String,
    val senderId: String,
    val senderName: String = "",
    val body: String,
    val isAutoReply: Boolean = false,
    val isMine: Boolean = false,
    val createdAt: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
)

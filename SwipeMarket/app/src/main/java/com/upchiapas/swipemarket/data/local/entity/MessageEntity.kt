package com.upchiapas.swipemarket.data.local.entity

import com.upchiapas.swipemarket.data.local.dao.*
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val localKey: String, // "srv:<id>" o "loc:<uuid>"
    val serverId: Long,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val isAutoReply: Boolean,
    val isMine: Boolean,
    val createdAt: String,
    val syncStatus: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

fun MessageEntity.toModel() = ChatMessage(
    id = serverId, localId = localKey, conversationId = conversationId,
    senderId = senderId, senderName = senderName, body = body,
    isAutoReply = isAutoReply, isMine = isMine, createdAt = createdAt,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
)

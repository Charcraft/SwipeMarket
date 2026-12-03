package com.upchiapas.swipemarket.data.local.dao

import com.upchiapas.swipemarket.data.local.entity.*
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    suspend fun getConversations(): List<ConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(items: List<ConversationEntity>)

    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY serverId ASC, createdAtMs ASC")
    fun observeMessages(convId: String): Flow<List<MessageEntity>>

    @Query("SELECT COALESCE(MAX(serverId), 0) FROM messages WHERE conversationId = :convId AND serverId > 0")
    suspend fun getLastServerMessageId(convId: String): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(items: List<MessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(item: MessageEntity)

    @Query("DELETE FROM messages WHERE localKey = :localKey")
    suspend fun deleteMessageByKey(localKey: String)

    @Query("SELECT * FROM auto_reply WHERE sellerId = :sellerId LIMIT 1")
    suspend fun getAutoReply(sellerId: String): AutoReplyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutoReply(item: AutoReplyEntity)

    @Query("DELETE FROM conversations")
    suspend fun clearConversations()

    @Query("DELETE FROM messages")
    suspend fun clearMessages()
}

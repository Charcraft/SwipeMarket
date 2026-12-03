package com.upchiapas.swipemarket.data.repository

import com.upchiapas.swipemarket.data.local.*
import com.upchiapas.swipemarket.data.local.dao.*
import com.upchiapas.swipemarket.data.local.entity.*
import com.upchiapas.swipemarket.data.remote.api.*
import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
import com.upchiapas.swipemarket.data.remote.dto.deal.*
import com.upchiapas.swipemarket.data.remote.dto.admin.*
import com.upchiapas.swipemarket.data.sync.QueuedMessagePayload
import com.upchiapas.swipemarket.data.sync.SyncManager
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.util.NetworkMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.UUID

class ChatRepository(
    private val api: SwipeMarketApi,
    private val db: SwipeMarketDatabase,
    private val syncManager: SyncManager,
    private val networkMonitor: NetworkMonitor,
) {
    /** Flujo reactivo con polling cada 20 s sobre conversaciones (listo para migrar a WebSockets sin tocar UI). */
    fun observeConversationsPolling(intervalMs: Long = 20_000L): Flow<List<Conversation>> = flow {
        val local = db.chatDao().getConversations().map { it.toModel() }
        emit(local)
        while (currentCoroutineContext().isActive) {
            refreshConversations()
            emit(db.chatDao().getConversations().map { it.toModel() })
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun refreshConversations(): ApiResult<List<Conversation>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getConversations()
            val list = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && list != null) {
                db.chatDao().upsertConversations(list.map { it.toEntity() })
                ApiResult.Success(list)
            } else {
                val cached = db.chatDao().getConversations().map { it.toModel() }
                if (cached.isNotEmpty()) ApiResult.Success(cached, fromCache = true)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            val cached = db.chatDao().getConversations().map { it.toModel() }
            if (cached.isNotEmpty()) ApiResult.Success(cached, fromCache = true)
            else ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun openOrCreateConversation(productId: String, initialMessage: String? = null): ApiResult<Conversation> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.createConversation(CreateConversationRequestDto(productId, initialMessage))
                val dto = res.body()?.data
                if (res.isSuccessful && dto != null) {
                    val conv = dto.toModel()
                    refreshConversations()
                    ApiResult.Success(conv)
                } else {
                    ApiResult.Error(ApiErrorMapper.fromResponse(res))
                }
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    fun observeMessagesLocal(conversationId: String): Flow<List<ChatMessage>> =
        db.chatDao().observeMessages(conversationId).map { list -> list.map { it.toModel() } }

    /** Polling cada 4 s de mensajes nuevos usando ?after=ID (sección 8 de las especificaciones). */
    fun startMessagesPolling(conversationId: String, intervalMs: Long = 4_000L): Flow<Unit> = flow {
        while (currentCoroutineContext().isActive) {
            fetchNewMessages(conversationId)
            emit(Unit)
            delay(intervalMs)
        }
    }.flowOn(Dispatchers.IO)

    suspend fun fetchNewMessages(conversationId: String): ApiResult<List<ChatMessage>> = withContext(Dispatchers.IO) {
        try {
            val lastId = db.chatDao().getLastServerMessageId(conversationId)
            val res = api.getMessages(conversationId, afterId = lastId)
            val list = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && list != null) {
                if (list.isNotEmpty()) {
                    db.chatDao().upsertMessages(
                        list.map { m ->
                            MessageEntity(
                                localKey = "srv:${m.id}",
                                serverId = m.id,
                                conversationId = m.conversationId,
                                senderId = m.senderId,
                                senderName = m.senderName,
                                body = m.body,
                                isAutoReply = m.isAutoReply,
                                isMine = m.isMine,
                                createdAt = m.createdAt,
                                syncStatus = SyncStatus.SYNCED.name,
                            )
                        }
                    )
                }
                ApiResult.Success(list)
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    /** Envío Offline-First: guarda mensaje en Room al instante y lo sube al tener conexión. */
    suspend fun sendMessage(conversationId: String, text: String): ApiResult<ChatMessage> = withContext(Dispatchers.IO) {
        val clean = text.trim()
        val localUuid = UUID.randomUUID().toString()
        val localKey = "loc:$localUuid"
        val user = db.userDao().getCurrentUser()

        val localEntity = MessageEntity(
            localKey = localKey,
            serverId = Long.MAX_VALUE / 2 + (System.currentTimeMillis() % 1_000_000L),
            conversationId = conversationId,
            senderId = user?.id ?: "",
            senderName = user?.fullName ?: "Tú",
            body = clean,
            isAutoReply = false,
            isMine = true,
            createdAt = "Ahora",
            syncStatus = SyncStatus.PENDING.name,
        )
        db.chatDao().upsertMessage(localEntity)

        val req = SendMessageRequestDto(body = clean, clientLocalId = localUuid)
        if (!networkMonitor.isConnectedNow()) {
            syncManager.enqueueAction(
                SyncActionType.SEND_MESSAGE,
                QueuedMessagePayload(conversationId, localKey, req),
                id = "msg:$localUuid",
            )
            return@withContext ApiResult.Success(localEntity.toModel(), fromCache = true, pendingSync = true)
        }

        try {
            val res = api.sendMessage(conversationId, req)
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                db.chatDao().deleteMessageByKey(localKey)
                val synced = MessageEntity(
                    localKey = "srv:${dto.id}",
                    serverId = dto.id,
                    conversationId = dto.conversationId,
                    senderId = dto.senderId,
                    senderName = dto.senderName.orEmpty(),
                    body = dto.body,
                    isAutoReply = dto.isAutoReply ?: false,
                    isMine = true,
                    createdAt = dto.createdAt.orEmpty(),
                    syncStatus = SyncStatus.SYNCED.name,
                )
                db.chatDao().upsertMessage(synced)
                ApiResult.Success(synced.toModel())
            } else {
                syncManager.enqueueAction(
                    SyncActionType.SEND_MESSAGE,
                    QueuedMessagePayload(conversationId, localKey, req),
                    id = "msg:$localUuid",
                )
                ApiResult.Success(localEntity.toModel(), fromCache = true, pendingSync = true)
            }
        } catch (_: Exception) {
            syncManager.enqueueAction(
                SyncActionType.SEND_MESSAGE,
                QueuedMessagePayload(conversationId, localKey, req),
                id = "msg:$localUuid",
            )
            ApiResult.Success(localEntity.toModel(), fromCache = true, pendingSync = true)
        }
    }

    suspend fun getAutoReply(): ApiResult<AutoReplyConfig> = withContext(Dispatchers.IO) {
        val uid = db.userDao().getCurrentUser()?.id.orEmpty()
        try {
            val res = api.getAutoReply()
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                db.chatDao().upsertAutoReply(
                    AutoReplyEntity(dto.sellerId.ifBlank { uid }, dto.message, dto.enabled, SyncStatus.SYNCED.name)
                )
                ApiResult.Success(dto.toModel())
            } else {
                val local = db.chatDao().getAutoReply(uid)
                if (local != null) ApiResult.Success(AutoReplyConfig(local.sellerId, local.message, local.enabled), fromCache = true)
                else ApiResult.Success(AutoReplyConfig(sellerId = uid), fromCache = true)
            }
        } catch (_: Exception) {
            val local = db.chatDao().getAutoReply(uid)
            ApiResult.Success(
                local?.let { AutoReplyConfig(it.sellerId, it.message, it.enabled) } ?: AutoReplyConfig(sellerId = uid),
                fromCache = true,
            )
        }
    }

    suspend fun saveAutoReply(message: String, enabled: Boolean): ApiResult<AutoReplyConfig> =
        withContext(Dispatchers.IO) {
            val uid = db.userDao().getCurrentUser()?.id.orEmpty()
            val dto = AutoReplyDto(sellerId = uid, message = message.trim(), enabled = enabled)
            db.chatDao().upsertAutoReply(AutoReplyEntity(uid, dto.message, dto.enabled, SyncStatus.PENDING.name))

            if (!networkMonitor.isConnectedNow()) {
                syncManager.enqueueAction(SyncActionType.SAVE_AUTO_REPLY, dto, id = "autoreply:$uid")
                return@withContext ApiResult.Success(dto.toModel(), fromCache = true, pendingSync = true)
            }

            try {
                val res = api.putAutoReply(dto)
                val saved = res.body()?.data
                if (res.isSuccessful && saved != null) {
                    db.chatDao().upsertAutoReply(AutoReplyEntity(uid, saved.message, saved.enabled, SyncStatus.SYNCED.name))
                    ApiResult.Success(saved.toModel())
                } else {
                    ApiResult.Error(ApiErrorMapper.fromResponse(res))
                }
            } catch (_: Exception) {
                syncManager.enqueueAction(SyncActionType.SAVE_AUTO_REPLY, dto, id = "autoreply:$uid")
                ApiResult.Success(dto.toModel(), fromCache = true, pendingSync = true)
            }
        }
}

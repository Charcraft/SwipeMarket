package com.upchiapas.swipemarket.data.sync

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import android.content.Context
import androidx.work.*
import com.google.gson.Gson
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
import com.upchiapas.swipemarket.model.sync.SyncActionType
import com.upchiapas.swipemarket.model.sync.SyncStateSummary
import com.upchiapas.swipemarket.model.sync.SyncStatus
import com.upchiapas.swipemarket.util.NetworkMonitor
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID
import java.util.concurrent.TimeUnit

data class QueuedReviewPayload(val dealId: String, val request: CreateReviewRequestDto)
data class QueuedMessagePayload(val conversationId: String, val localKey: String, val request: SendMessageRequestDto)
data class QueuedConfirmDealPayload(val dealId: String)

/**
 * Motor central de sincronización automática Offline-First (Room -> API REST PostgreSQL).
 * Observa [NetworkMonitor] en tiempo real y programa [SyncWorker] con WorkManager para
 * garantizar que todo lo guardado sin conexión suba automáticamente al recuperar internet.
 */
class SyncManager(
    private val context: Context,
    private val db: SwipeMarketDatabase,
    private val api: SwipeMarketApi,
    private val networkMonitor: NetworkMonitor,
) {
    private val gson = Gson()
    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _isSyncing = MutableStateFlow(false)
    private val _lastSyncedAt = MutableStateFlow<Long?>(null)

    val syncState: StateFlow<SyncStateSummary> = combine(
        networkMonitor.isOnline,
        db.syncQueueDao().observePendingCount(),
        _isSyncing,
        _lastSyncedAt,
    ) { online, pending, syncing, lastAt ->
        SyncStateSummary(
            isOnline = online,
            pendingCount = pending,
            isSyncing = syncing,
            lastSyncedAt = lastAt,
        )
    }.stateIn(scope, SharingStarted.Eagerly, SyncStateSummary(isOnline = networkMonitor.isConnectedNow()))

    fun startMonitoring() {
        networkMonitor.start {
            scope.launch { syncPendingNow() }
        }
        schedulePeriodicSync()
        if (networkMonitor.isConnectedNow()) {
            scope.launch { syncPendingNow() }
        }
    }

    suspend fun enqueueAction(type: SyncActionType, payloadObj: Any, id: String = UUID.randomUUID().toString()) {
        db.syncQueueDao().enqueue(
            PendingSyncEntity(
                id = id,
                actionType = type.name,
                payloadJson = gson.toJson(payloadObj),
            )
        )
        scheduleOneTimeSync()
        if (networkMonitor.isConnectedNow()) {
            scope.launch { syncPendingNow() }
        }
    }

    suspend fun syncPendingNow(): Int = mutex.withLock {
        if (!networkMonitor.isConnectedNow()) return 0
        val pending = db.syncQueueDao().getAllPending()
        if (pending.isEmpty()) return 0

        _isSyncing.value = true
        var syncedCount = 0
        try {
            for (item in pending) {
                val ok = processItem(item)
                if (ok) {
                    db.syncQueueDao().remove(item.id)
                    syncedCount++
                }
            }
            if (syncedCount > 0) {
                _lastSyncedAt.value = System.currentTimeMillis()
            }
        } finally {
            _isSyncing.value = false
        }
        syncedCount
    }

    private suspend fun processItem(item: PendingSyncEntity): Boolean {
        return try {
            val type = runCatching { SyncActionType.valueOf(item.actionType) }.getOrNull() ?: return true
            when (type) {
                SyncActionType.SWIPE -> {
                    val req = gson.fromJson(item.payloadJson, SwipeRequestDto::class.java)
                    val res = api.recordSwipe(req)
                    if (res.isSuccessful || res.code() in 400..409) {
                        db.swipeDao().upsert(
                            SwipeEntity(
                                productId = req.productId,
                                direction = req.direction,
                                revisited = false,
                                syncStatus = SyncStatus.SYNCED.name,
                            )
                        )
                        true
                    } else false
                }

                SyncActionType.SEND_MESSAGE -> {
                    val payload = gson.fromJson(item.payloadJson, QueuedMessagePayload::class.java)
                    val res = api.sendMessage(payload.conversationId, payload.request)
                    val dto = res.body()?.data
                    if (res.isSuccessful && dto != null) {
                        db.chatDao().deleteMessageByKey(payload.localKey)
                        db.chatDao().upsertMessage(
                            MessageEntity(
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
                        )
                        true
                    } else res.code() in 400..404
                }

                SyncActionType.CREATE_PRODUCT -> {
                    val req = gson.fromJson(item.payloadJson, CreateProductRequestDto::class.java)
                    val res = api.createProduct(req)
                    val dto = res.body()?.data
                    if (res.isSuccessful && dto != null) {
                        db.productDao().deleteById("local:${req.clientLocalId}")
                        db.productDao().upsert(dto.toModel().toEntity())
                        true
                    } else res.code() in 400..409
                }

                SyncActionType.CONFIRM_DEAL -> {
                    val payload = gson.fromJson(item.payloadJson, QueuedConfirmDealPayload::class.java)
                    val res = api.confirmDeal(payload.dealId)
                    val dto = res.body()?.data
                    if (res.isSuccessful && dto != null) {
                        db.dealDao().upsert(dto.toModel().toEntity())
                        true
                    } else res.code() in 400..409
                }

                SyncActionType.CREATE_REVIEW -> {
                    val payload = gson.fromJson(item.payloadJson, QueuedReviewPayload::class.java)
                    val res = api.createReview(payload.dealId, payload.request)
                    res.isSuccessful || res.code() in 400..409
                }

                SyncActionType.CREATE_REPORT -> {
                    val req = gson.fromJson(item.payloadJson, CreateReportRequestDto::class.java)
                    val res = api.createReport(req)
                    res.isSuccessful || res.code() in 400..409
                }

                SyncActionType.SAVE_AUTO_REPLY -> {
                    val req = gson.fromJson(item.payloadJson, AutoReplyDto::class.java)
                    val res = api.putAutoReply(req)
                    if (res.isSuccessful && res.body()?.data != null) {
                        val d = res.body()!!.data!!
                        db.chatDao().upsertAutoReply(
                            AutoReplyEntity(d.sellerId, d.message, d.enabled, SyncStatus.SYNCED.name)
                        )
                        true
                    } else res.code() in 400..409
                }
            }
        } catch (e: Exception) {
            db.syncQueueDao().markRetry(item.id, e.message ?: "Error de red")
            false
        }
    }

    fun scheduleOneTimeSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            "swipemarket_sync_now",
            ExistingWorkPolicy.REPLACE,
            req,
        )
    }

    private fun schedulePeriodicSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "swipemarket_sync_periodic",
            ExistingPeriodicWorkPolicy.KEEP,
            req,
        )
    }
}

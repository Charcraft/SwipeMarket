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

/**
 * Cola de operaciones pendientes de subir a la nube (Offline-First Sync Engine).
 * Cuando el usuario opera sin conexión, todo se guarda inmediatamente en Room y se
 * registra aquí; al detectar internet, SyncManager / SyncWorker lo envía automáticamente.
 */
@Entity(tableName = "pending_sync_queue")
data class PendingSyncEntity(
    @PrimaryKey val id: String,
    val actionType: String, // SyncActionType.name
    val payloadJson: String,
    val retries: Int = 0,
    val lastError: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
)

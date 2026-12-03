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
interface SyncQueueDao {
    @Query("SELECT * FROM pending_sync_queue ORDER BY createdAtMs ASC")
    suspend fun getAllPending(): List<PendingSyncEntity>

    @Query("SELECT COUNT(*) FROM pending_sync_queue")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_sync_queue")
    suspend fun getPendingCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingSyncEntity)

    @Query("UPDATE pending_sync_queue SET retries = retries + 1, lastError = :err WHERE id = :id")
    suspend fun markRetry(id: String, err: String)

    @Query("DELETE FROM pending_sync_queue WHERE id = :id")
    suspend fun remove(id: String)

    @Query("DELETE FROM pending_sync_queue")
    suspend fun clearAll()
}

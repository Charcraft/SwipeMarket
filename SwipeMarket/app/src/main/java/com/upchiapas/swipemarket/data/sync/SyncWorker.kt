package com.upchiapas.swipemarket.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.upchiapas.swipemarket.SwipeMarketApp

/**
 * Worker de WorkManager que se ejecuta automáticamente cuando el dispositivo recupera
 * conectividad a internet, subiendo todas las operaciones guardadas localmente en Room.
 */
class SyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? SwipeMarketApp ?: return Result.success()
        return try {
            app.container.syncManager.syncPendingNow()
            val remaining = app.container.database.syncQueueDao().getPendingCount()
            if (remaining == 0) Result.success() else Result.retry()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

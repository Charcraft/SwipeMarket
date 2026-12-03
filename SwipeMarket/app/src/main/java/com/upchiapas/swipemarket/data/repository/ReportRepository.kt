package com.upchiapas.swipemarket.data.repository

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
import kotlinx.coroutines.withContext
import java.util.UUID

class ReportRepository(
    private val api: SwipeMarketApi,
    private val syncManager: SyncManager,
    private val networkMonitor: NetworkMonitor,
) {
    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String,
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val localId = UUID.randomUUID().toString()
        val req = CreateReportRequestDto(localId, targetType, targetId, reason, details.trim())
        if (!networkMonitor.isConnectedNow()) {
            syncManager.enqueueAction(SyncActionType.CREATE_REPORT, req, id = "rep:$localId")
            return@withContext ApiResult.Success(Unit, fromCache = true, pendingSync = true)
        }
        try {
            val res = api.createReport(req)
            if (res.isSuccessful) ApiResult.Success(Unit)
            else ApiResult.Error(ApiErrorMapper.fromResponse(res))
        } catch (_: Exception) {
            syncManager.enqueueAction(SyncActionType.CREATE_REPORT, req, id = "rep:$localId")
            ApiResult.Success(Unit, fromCache = true, pendingSync = true)
        }
    }
}

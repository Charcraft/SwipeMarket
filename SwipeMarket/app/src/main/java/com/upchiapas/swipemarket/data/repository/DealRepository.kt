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
import com.upchiapas.swipemarket.data.sync.QueuedConfirmDealPayload
import com.upchiapas.swipemarket.data.sync.QueuedReviewPayload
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

class DealRepository(
    private val api: SwipeMarketApi,
    private val db: SwipeMarketDatabase,
    private val syncManager: SyncManager,
    private val networkMonitor: NetworkMonitor,
) {
    suspend fun getDeals(): ApiResult<List<Deal>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getDeals()
            val list = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && list != null) {
                db.dealDao().upsertAll(list.map { it.toEntity() })
                ApiResult.Success(list)
            } else {
                val local = db.dealDao().getDeals().map { it.toModel() }
                if (local.isNotEmpty()) ApiResult.Success(local, fromCache = true)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            val local = db.dealDao().getDeals().map { it.toModel() }
            if (local.isNotEmpty()) ApiResult.Success(local, fromCache = true)
            else ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun getDealDetail(dealId: String): ApiResult<Deal> = withContext(Dispatchers.IO) {
        try {
            val res = api.getDealDetail(dealId)
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                val model = dto.toModel()
                db.dealDao().upsert(model.toEntity())
                ApiResult.Success(model)
            } else {
                val cached = db.dealDao().getById(dealId)?.toModel()
                if (cached != null) ApiResult.Success(cached, fromCache = true)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            val cached = db.dealDao().getById(dealId)?.toModel()
            if (cached != null) ApiResult.Success(cached, fromCache = true)
            else ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun startDeal(conversationId: String, meetingNote: String): ApiResult<Deal> = withContext(Dispatchers.IO) {
        try {
            val res = api.createDeal(CreateDealRequestDto(conversationId, meetingNote.trim()))
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                val model = dto.toModel()
                db.dealDao().upsert(model.toEntity())
                ApiResult.Success(model)
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun confirmDeal(dealId: String): ApiResult<Deal> = withContext(Dispatchers.IO) {
        val currentUser = db.userDao().getCurrentUser()
        val cached = db.dealDao().getById(dealId)?.toModel()

        if (!networkMonitor.isConnectedNow() && cached != null) {
            val updated = cached.copy(
                buyerConfirmed = cached.buyerConfirmed || cached.buyerId == currentUser?.id,
                sellerConfirmed = cached.sellerConfirmed || cached.sellerId == currentUser?.id,
                syncStatus = SyncStatus.PENDING,
            ).let { d ->
                if (d.buyerConfirmed && d.sellerConfirmed) d.copy(status = "confirmed") else d
            }
            db.dealDao().upsert(updated.toEntity())
            syncManager.enqueueAction(SyncActionType.CONFIRM_DEAL, QueuedConfirmDealPayload(dealId), id = "confirm:$dealId")
            return@withContext ApiResult.Success(updated, fromCache = true, pendingSync = true)
        }

        try {
            val res = api.confirmDeal(dealId)
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                val detail = getDealDetail(dealId)
                if (detail is ApiResult.Success) detail else ApiResult.Success(dto.toModel())
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            if (cached != null) {
                val pending = cached.copy(syncStatus = SyncStatus.PENDING)
                db.dealDao().upsert(pending.toEntity())
                syncManager.enqueueAction(SyncActionType.CONFIRM_DEAL, QueuedConfirmDealPayload(dealId), id = "confirm:$dealId")
                ApiResult.Success(pending, fromCache = true, pendingSync = true)
            } else {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }
    }

    suspend fun cancelDeal(dealId: String): ApiResult<Deal> = withContext(Dispatchers.IO) {
        try {
            val res = api.cancelDeal(dealId)
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) {
                val model = dto.toModel()
                db.dealDao().upsert(model.toEntity())
                ApiResult.Success(model)
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun submitReview(
        dealId: String,
        userRating: Int,
        productRating: Int,
        tags: List<String>,
        comment: String,
    ): ApiResult<Unit> = withContext(Dispatchers.IO) {
        val req = CreateReviewRequestDto(userRating, productRating, tags, comment.trim())
        if (!networkMonitor.isConnectedNow()) {
            syncManager.enqueueAction(SyncActionType.CREATE_REVIEW, QueuedReviewPayload(dealId, req), id = "rev:$dealId")
            return@withContext ApiResult.Success(Unit, fromCache = true, pendingSync = true)
        }
        try {
            val res = api.createReview(dealId, req)
            if (res.isSuccessful) {
                db.dealDao().getById(dealId)?.let { db.dealDao().upsert(it.copy(myReviewSubmitted = true)) }
                ApiResult.Success(Unit)
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (_: Exception) {
            syncManager.enqueueAction(SyncActionType.CREATE_REVIEW, QueuedReviewPayload(dealId, req), id = "rev:$dealId")
            ApiResult.Success(Unit, fromCache = true, pendingSync = true)
        }
    }

    suspend fun getUserReviews(userId: String): ApiResult<List<Review>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getUserReviews(userId)
            val list = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && list != null) ApiResult.Success(list)
            else ApiResult.Error(ApiErrorMapper.fromResponse(res))
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }
}

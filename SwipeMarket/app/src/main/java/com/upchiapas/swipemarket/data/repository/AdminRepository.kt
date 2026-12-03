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

class AdminRepository(
    private val api: SwipeMarketApi,
    val baseUrl: String,
) {
    suspend fun getSummary(): ApiResult<AdminSummary> = withContext(Dispatchers.IO) {
        try {
            val res = api.getAdminSummary()
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) ApiResult.Success(dto.toModel())
            else ApiResult.Error(ApiErrorMapper.fromResponse(res))
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun getSellers(status: String = "pending"): ApiResult<List<PendingSellerItem>> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.getAdminSellers(status)
                val list = res.body()?.data?.map { it.toModel() }
                if (res.isSuccessful && list != null) ApiResult.Success(list)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun reviewSeller(sellerId: String, approve: Boolean, reason: String? = null): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val decision = if (approve) "approved" else "rejected"
                val res = api.reviewSeller(sellerId, DecisionRequestDto(decision, reason))
                if (res.isSuccessful) ApiResult.Success(Unit)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun getProducts(status: String = "pending"): ApiResult<List<Product>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getAdminProducts(status)
            val list = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && list != null) ApiResult.Success(list)
            else ApiResult.Error(ApiErrorMapper.fromResponse(res))
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun reviewProduct(productId: String, approve: Boolean, reason: String? = null): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val decision = if (approve) "approved" else "rejected"
                val res = api.reviewProduct(productId, DecisionRequestDto(decision, reason))
                if (res.isSuccessful) ApiResult.Success(Unit)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun getReports(status: String? = null, targetType: String? = null): ApiResult<List<ModerationReport>> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.getAdminReports(status, targetType)
                val list = res.body()?.data?.map { it.toModel() }
                if (res.isSuccessful && list != null) ApiResult.Success(list)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun resolveReport(reportId: String, status: String, note: String, suspendUser: Boolean): ApiResult<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.resolveReport(reportId, ResolveReportRequestDto(status, note, suspendUser))
                if (res.isSuccessful) ApiResult.Success(Unit)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun getUsers(query: String? = null, role: String? = null, suspended: Boolean? = null): ApiResult<List<ManagedUser>> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.getAdminUsers(query, role, suspended)
                val list = res.body()?.data?.map { it.toModel() }
                if (res.isSuccessful && list != null) ApiResult.Success(list)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun setUserSuspended(userId: String, suspended: Boolean, reason: String? = null): ApiResult<ManagedUser> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.updateUserStatus(userId, UserStatusRequestDto(suspended, reason))
                val dto = res.body()?.data
                if (res.isSuccessful && dto != null) ApiResult.Success(dto.toModel())
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    fun documentUrl(sellerId: String, side: String): String =
        "${baseUrl.trimEnd('/')}/admin/sellers/$sellerId/documents/$side"
}

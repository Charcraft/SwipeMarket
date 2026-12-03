package com.upchiapas.swipemarket.data.repository

import com.upchiapas.swipemarket.data.local.SwipeMarketDatabase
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
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SellerRepository(
    private val api: SwipeMarketApi,
    private val db: SwipeMarketDatabase,
) {
    suspend fun getStatus(): ApiResult<SellerProfileStatus> = withContext(Dispatchers.IO) {
        try {
            val res = api.getSellerStatus()
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) ApiResult.Success(dto.toModel())
            else ApiResult.Error(ApiErrorMapper.fromResponse(res))
        } catch (e: Exception) {
            val u = db.userDao().getCurrentUser()
            if (u != null) {
                ApiResult.Success(
                    SellerProfileStatus(
                        userId = u.id,
                        displayName = u.sellerDisplayName ?: u.fullName,
                        bio = u.sellerBio,
                        status = u.sellerStatus ?: "not_submitted",
                        rejectionReason = u.sellerRejectionReason,
                    ),
                    fromCache = true,
                )
            } else {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }
    }

    suspend fun applyVerification(
        displayName: String,
        phone: String,
        bio: String,
        docType: String,
        frontBase64: String?,
        backBase64: String?,
    ): ApiResult<SellerProfileStatus> = withContext(Dispatchers.IO) {
        try {
            val res = api.applySeller(
                SellerApplyRequestDto(
                    displayName = displayName.trim(),
                    phone = phone.trim(),
                    bio = bio.trim(),
                    docType = docType,
                    frontBase64 = frontBase64,
                    backBase64 = backBase64,
                )
            )
            val dto = res.body()?.data
            if (res.isSuccessful && dto != null) ApiResult.Success(dto.toModel())
            else ApiResult.Error(ApiErrorMapper.fromResponse(res))
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun getMyProducts(status: String? = null): ApiResult<List<Product>> = withContext(Dispatchers.IO) {
        val uid = db.userDao().getCurrentUser()?.id.orEmpty()
        try {
            val res = api.getMySellerProducts(status)
            val remote = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && remote != null) {
                if (remote.isNotEmpty()) db.productDao().upsertAll(remote.map { it.toEntity() })
                val pendingLocal = db.productDao().getSellerProducts(uid)
                    .map { it.toModel() }
                    .filter { it.syncStatus == SyncStatus.PENDING }
                ApiResult.Success(pendingLocal + remote)
            } else {
                val cached = db.productDao().getSellerProducts(uid).map { it.toModel() }
                ApiResult.Success(cached, fromCache = true)
            }
        } catch (e: Exception) {
            val cached = db.productDao().getSellerProducts(uid).map { it.toModel() }
            if (cached.isNotEmpty()) ApiResult.Success(cached, fromCache = true)
            else ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun getPublicSeller(sellerId: String): ApiResult<PublicSellerProfile> = withContext(Dispatchers.IO) {
        try {
            val res = api.getPublicSeller(sellerId)
            val w = res.body()?.data
            if (res.isSuccessful && w != null) {
                val s = w.seller
                ApiResult.Success(
                    PublicSellerProfile(
                        id = s.id,
                        displayName = s.displayName,
                        bio = s.bio,
                        isVerified = s.isVerified,
                        zoneName = s.zoneName.orEmpty(),
                        zoneState = s.zoneState.orEmpty(),
                        confirmedDeals = s.confirmedDeals,
                        ratingAvg = s.ratingAvg,
                        reviewsCount = s.reviewsCount,
                        products = w.products.map { it.toModel() },
                        reviews = w.reviews.map { it.toModel() },
                    )
                )
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }
}

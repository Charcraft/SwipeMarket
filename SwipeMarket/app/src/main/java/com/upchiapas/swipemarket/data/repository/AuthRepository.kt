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
import com.upchiapas.swipemarket.util.TokenStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AuthRepository(
    private val api: SwipeMarketApi,
    private val db: SwipeMarketDatabase,
    private val tokenStorage: TokenStorage,
) {
    fun observeCurrentUser(): Flow<UserProfile?> =
        db.userDao().observeCurrentUser().map { it?.toModel() }

    suspend fun getCachedUser(): UserProfile? = withContext(Dispatchers.IO) {
        db.userDao().getCurrentUser()?.toModel()
    }

    suspend fun hasSavedSession(): Boolean = withContext(Dispatchers.IO) {
        !tokenStorage.getAccessToken().isNullOrBlank()
    }

    suspend fun getSavedRole(): UserRole = withContext(Dispatchers.IO) {
        UserRole.fromApi(tokenStorage.getUserRole() ?: db.userDao().getCurrentUser()?.role)
    }

    suspend fun login(email: String, password: String): ApiResult<AuthSession> = withContext(Dispatchers.IO) {
        try {
            val res = api.login(LoginRequestDto(email.trim(), password))
            val body = res.body()
            if (res.isSuccessful && body?.success == true && body.data != null) {
                val user = body.data.user.toModel()
                tokenStorage.saveSession(
                    accessToken = body.data.accessToken,
                    refreshToken = body.data.refreshToken,
                    userId = user.id,
                    role = user.role.apiValue,
                    email = user.email,
                    fullName = user.fullName,
                )
                db.userDao().clear()
                db.userDao().upsert(user.toEntity())
                ApiResult.Success(AuthSession(user, body.data.accessToken, body.data.refreshToken))
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun register(
        fullName: String,
        email: String,
        password: String,
        zoneId: Int,
        role: UserRole,
    ): ApiResult<AuthSession> = withContext(Dispatchers.IO) {
        try {
            val res = api.register(
                RegisterRequestDto(
                    fullName = fullName.trim(),
                    email = email.trim(),
                    password = password,
                    zoneId = zoneId,
                    role = role.apiValue,
                )
            )
            val body = res.body()
            if (res.isSuccessful && body?.success == true && body.data != null) {
                val user = body.data.user.toModel()
                tokenStorage.saveSession(
                    accessToken = body.data.accessToken,
                    refreshToken = body.data.refreshToken,
                    userId = user.id,
                    role = user.role.apiValue,
                    email = user.email,
                    fullName = user.fullName,
                )
                db.userDao().clear()
                db.userDao().upsert(user.toEntity())
                ApiResult.Success(AuthSession(user, body.data.accessToken, body.data.refreshToken))
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun refreshProfile(): ApiResult<UserProfile> = withContext(Dispatchers.IO) {
        try {
            val res = api.getMe()
            val body = res.body()
            if (res.isSuccessful && body?.success == true && body.data != null) {
                val user = body.data.toModel()
                db.userDao().clear()
                db.userDao().upsert(user.toEntity())
                ApiResult.Success(user)
            } else {
                val cached = db.userDao().getCurrentUser()?.toModel()
                if (cached != null && res.code() >= 500) {
                    ApiResult.Success(cached, fromCache = true)
                } else {
                    ApiResult.Error(ApiErrorMapper.fromResponse(res))
                }
            }
        } catch (e: Exception) {
            val cached = db.userDao().getCurrentUser()?.toModel()
            if (cached != null) ApiResult.Success(cached, fromCache = true)
            else ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun updateProfile(fullName: String?, zoneId: Int?, bio: String?): ApiResult<UserProfile> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.updateMe(UpdateProfileRequestDto(fullName, zoneId, bio))
                val body = res.body()
                if (res.isSuccessful && body?.success == true && body.data != null) {
                    val user = body.data.toModel()
                    db.userDao().upsert(user.toEntity())
                    ApiResult.Success(user)
                } else {
                    ApiResult.Error(ApiErrorMapper.fromResponse(res))
                }
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun requestPasswordRecovery(email: String): ApiResult<RecoveryInfo> = withContext(Dispatchers.IO) {
        try {
            val res = api.recoverPassword(RecoverRequestDto(email.trim()))
            val body = res.body()
            if (res.isSuccessful && body?.success == true && body.data != null) {
                ApiResult.Success(RecoveryInfo(body.data.message, body.data.demoOtp))
            } else {
                ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (e: Exception) {
            ApiResult.Error(ApiErrorMapper.fromException(e))
        }
    }

    suspend fun resetPassword(email: String, otp: String, newPassword: String): ApiResult<String> =
        withContext(Dispatchers.IO) {
            try {
                val res = api.resetPassword(ResetPasswordRequestDto(email.trim(), otp.trim(), newPassword))
                if (res.isSuccessful && res.body()?.success == true) {
                    ApiResult.Success("Contraseña actualizada correctamente")
                } else {
                    ApiResult.Error(ApiErrorMapper.fromResponse(res))
                }
            } catch (e: Exception) {
                ApiResult.Error(ApiErrorMapper.fromException(e))
            }
        }

    suspend fun logout() = withContext(Dispatchers.IO) {
        runCatching { api.logout() }
        tokenStorage.clearSession()
        db.userDao().clear()
        db.chatDao().clearConversations()
        db.chatDao().clearMessages()
        db.dealDao().clearAll()
        db.swipeDao().clearSwipes()
        db.syncQueueDao().clearAll()
    }
}

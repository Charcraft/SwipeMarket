package com.upchiapas.swipemarket.data.remote.api

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
import com.upchiapas.swipemarket.data.remote.dto.deal.*
import com.upchiapas.swipemarket.data.remote.dto.admin.*
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.upchiapas.swipemarket.BuildConfig
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.util.Formatters
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/** Mapeador único de respuestas HTTP / excepciones a [ApiError]. */
object ApiErrorMapper {
    private val gson = Gson()

    fun fromException(e: Throwable): ApiError = when (e) {
        is ApiError -> e
        is SocketTimeoutException -> ApiError.Timeout()
        is IOException -> ApiError.Network()
        else -> ApiError.Server(e.message ?: "Error inesperado")
    }

    fun <T> fromResponse(response: Response<ApiEnvelope<T>>): ApiError {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        val parsed = raw?.let { runCatching { gson.fromJson(it, ErrorBodyDto::class.java) }.getOrNull() }
        val msg = parsed?.message ?: response.body()?.message ?: "Error del servidor (${response.code()})"
        val code = parsed?.code ?: response.body()?.code ?: ""
        val fields = parsed?.fields ?: response.body()?.fields ?: emptyMap()

        return when (code) {
            "VALIDATION_ERROR" -> ApiError.Validation(msg, fields)
            "AUTH_INVALID_CREDENTIALS" -> ApiError.InvalidCredentials(msg)
            "AUTH_TOKEN_EXPIRED" -> ApiError.TokenExpired(msg)
            "AUTH_REFRESH_INVALID" -> ApiError.RefreshInvalid(msg)
            "AUTH_FORBIDDEN" -> ApiError.Forbidden(msg)
            "SELLER_NOT_APPROVED" -> ApiError.SellerNotApproved(msg)
            "NOT_FOUND" -> ApiError.NotFound(msg)
            "EMAIL_TAKEN" -> ApiError.EmailTaken(msg, fields)
            "DEAL_NOT_CONFIRMED" -> ApiError.DealNotConfirmed(msg)
            else -> when (response.code()) {
                400 -> ApiError.Validation(msg, fields)
                401 -> ApiError.InvalidCredentials(msg)
                403 -> ApiError.Forbidden(msg)
                404 -> ApiError.NotFound(msg)
                409 -> ApiError.DealNotConfirmed(msg)
                else -> ApiError.Server(msg)
            }
        }
    }
}

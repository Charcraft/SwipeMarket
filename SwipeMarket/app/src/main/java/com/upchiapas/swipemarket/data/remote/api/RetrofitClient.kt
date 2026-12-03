package com.upchiapas.swipemarket.data.remote.api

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
import com.upchiapas.swipemarket.BuildConfig
import com.upchiapas.swipemarket.util.TokenStorage
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Cliente Retrofit + OkHttp con AuthInterceptor (Bearer JWT) y TokenAuthenticator
 * (renueva automáticamente el access token usando el refresh token cifrado en util/TokenStorage).
 */
class RetrofitClient(
    private val tokenStorage: TokenStorage,
    val baseUrl: String = BuildConfig.API_BASE_URL,
) {
    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = runBlocking { tokenStorage.getAccessToken() }
        val builder = original.newBuilder().header("Accept", "application/json")
        if (!token.isNullOrBlank() && original.header("Authorization") == null) {
            builder.header("Authorization", "Bearer $token")
        }
        chain.proceed(builder.build())
    }

    private val logging = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
    }

    // Cliente independiente sin authenticator para ejecutar POST /auth/refresh sin ciclos infinitos
    private val refreshRetrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(
                OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .build()
            )
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    private val refreshApi: SwipeMarketApi by lazy {
        refreshRetrofit.create(SwipeMarketApi::class.java)
    }

    private val tokenAuthenticator = object : Authenticator {
        override fun authenticate(route: Route?, response: Response): Request? {
            if (response.request.url.encodedPath.contains("/auth/login") ||
                response.request.url.encodedPath.contains("/auth/refresh")
            ) {
                return null
            }
            if (responseCount(response) >= 2) {
                runBlocking { tokenStorage.clearSession() }
                _sessionExpired.tryEmit(Unit)
                return null
            }

            synchronized(this) {
                val refreshToken = runBlocking { tokenStorage.getRefreshToken() }
                if (refreshToken.isNullOrBlank()) {
                    runBlocking { tokenStorage.clearSession() }
                    _sessionExpired.tryEmit(Unit)
                    return null
                }

                val call = refreshApi.refreshSync(RefreshRequestDto(refreshToken))
                val refreshResp = runCatching { call.execute() }.getOrNull()
                val body = refreshResp?.body()
                if (refreshResp != null && refreshResp.isSuccessful && body?.success == true && body.data != null) {
                    runBlocking {
                        tokenStorage.updateTokens(body.data.accessToken, body.data.refreshToken)
                    }
                    return response.request.newBuilder()
                        .header("Authorization", "Bearer ${body.data.accessToken}")
                        .build()
                } else {
                    runBlocking { tokenStorage.clearSession() }
                    _sessionExpired.tryEmit(Unit)
                    return null
                }
            }
        }

        private fun responseCount(response: Response): Int {
            var count = 1
            var prior = response.priorResponse
            while (prior != null) {
                count++
                prior = prior.priorResponse
            }
            return count
        }
    }

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(authInterceptor)
        .addInterceptor(logging)
        .authenticator(tokenAuthenticator)
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val api: SwipeMarketApi = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(SwipeMarketApi::class.java)
}

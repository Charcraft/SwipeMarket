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
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.*

/** Contrato Retrofit completo con todos los endpoints de SwipeMarket API REST v2. */
interface SwipeMarketApi {

    // Catálogos
    @GET("categories")
    suspend fun getCategories(): Response<ApiEnvelope<List<CategoryDto>>>

    @GET("zones")
    suspend fun getZones(): Response<ApiEnvelope<List<ZoneDto>>>

    // Autenticación
    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequestDto): Response<ApiEnvelope<AuthDataDto>>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequestDto): Response<ApiEnvelope<AuthDataDto>>

    @POST("auth/refresh")
    fun refreshSync(@Body body: RefreshRequestDto): Call<ApiEnvelope<AuthDataDto>>

    @POST("auth/logout")
    suspend fun logout(): Response<ApiEnvelope<Map<String, Any>>>

    @GET("auth/me")
    suspend fun getMe(): Response<ApiEnvelope<UserDto>>

    @PATCH("auth/me")
    suspend fun updateMe(@Body body: UpdateProfileRequestDto): Response<ApiEnvelope<UserDto>>

    @POST("auth/recover-password")
    suspend fun recoverPassword(@Body body: RecoverRequestDto): Response<ApiEnvelope<RecoveryDataDto>>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body body: ResetPasswordRequestDto): Response<ApiEnvelope<Map<String, Any>>>

    // Vendedores
    @POST("sellers/apply")
    suspend fun applySeller(@Body body: SellerApplyRequestDto): Response<ApiEnvelope<SellerStatusDto>>

    @GET("sellers/status")
    suspend fun getSellerStatus(): Response<ApiEnvelope<SellerStatusDto>>

    @GET("sellers/products")
    suspend fun getMySellerProducts(@Query("status") status: String? = null): Response<ApiEnvelope<List<ProductDto>>>

    @GET("sellers/{id}/public")
    suspend fun getPublicSeller(@Path("id") sellerId: String): Response<ApiEnvelope<PublicSellerWrapperDto>>

    // Productos
    @GET("products")
    suspend fun getFeedProducts(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("category") category: String? = null,
        @Query("q") query: String? = null,
        @Query("sort") sort: String? = null,
        @Query("min_price") minPrice: Double? = null,
        @Query("max_price") maxPrice: Double? = null,
        @Query("max_km") maxKm: Double? = null,
        @Query("verified_only") verifiedOnly: Boolean? = null,
    ): Response<ApiEnvelope<List<ProductDto>>>

    @GET("products/swipe")
    suspend fun getSwipeDeck(
        @Query("category") category: String? = null,
        @Query("limit") limit: Int = 10,
    ): Response<ApiEnvelope<List<ProductDto>>>

    @GET("products/{id}")
    suspend fun getProductDetail(@Path("id") productId: String): Response<ApiEnvelope<ProductDto>>

    @POST("products")
    suspend fun createProduct(@Body body: CreateProductRequestDto): Response<ApiEnvelope<ProductDto>>

    // Swipes y favoritos
    @POST("swipes")
    suspend fun recordSwipe(@Body body: SwipeRequestDto): Response<ApiEnvelope<Map<String, Any>>>

    @POST("swipes/revisit")
    suspend fun revisitDislikes(@Body body: RevisitRequestDto): Response<ApiEnvelope<Map<String, Any>>>

    @GET("favorites")
    suspend fun getFavorites(@Query("category") category: String? = null): Response<ApiEnvelope<List<ProductDto>>>

    @DELETE("favorites/{productId}")
    suspend fun removeFavorite(@Path("productId") productId: String): Response<ApiEnvelope<Map<String, Any>>>

    // Chat y respuestas automáticas
    @GET("conversations")
    suspend fun getConversations(): Response<ApiEnvelope<List<ConversationDto>>>

    @POST("conversations")
    suspend fun createConversation(@Body body: CreateConversationRequestDto): Response<ApiEnvelope<ConversationDto>>

    @GET("conversations/{id}/messages")
    suspend fun getMessages(
        @Path("id") conversationId: String,
        @Query("after") afterId: Long = 0,
    ): Response<ApiEnvelope<List<MessageDto>>>

    @POST("conversations/{id}/messages")
    suspend fun sendMessage(
        @Path("id") conversationId: String,
        @Body body: SendMessageRequestDto,
    ): Response<ApiEnvelope<MessageDto>>

    @GET("auto-reply")
    suspend fun getAutoReply(): Response<ApiEnvelope<AutoReplyDto>>

    @PUT("auto-reply")
    suspend fun putAutoReply(@Body body: AutoReplyDto): Response<ApiEnvelope<AutoReplyDto>>

    // Tratos, reseñas y reportes
    @GET("deals")
    suspend fun getDeals(): Response<ApiEnvelope<List<DealDto>>>

    @GET("deals/{id}")
    suspend fun getDealDetail(@Path("id") dealId: String): Response<ApiEnvelope<DealDto>>

    @POST("deals")
    suspend fun createDeal(@Body body: CreateDealRequestDto): Response<ApiEnvelope<DealDto>>

    @PATCH("deals/{id}/confirm")
    suspend fun confirmDeal(@Path("id") dealId: String): Response<ApiEnvelope<DealDto>>

    @PATCH("deals/{id}/cancel")
    suspend fun cancelDeal(@Path("id") dealId: String): Response<ApiEnvelope<DealDto>>

    @POST("deals/{id}/reviews")
    suspend fun createReview(
        @Path("id") dealId: String,
        @Body body: CreateReviewRequestDto,
    ): Response<ApiEnvelope<ReviewDto>>

    @GET("users/{id}/reviews")
    suspend fun getUserReviews(@Path("id") userId: String): Response<ApiEnvelope<List<ReviewDto>>>

    @POST("reports")
    suspend fun createReport(@Body body: CreateReportRequestDto): Response<ApiEnvelope<ModerationReportDto>>

    // Panel Administrador
    @GET("admin/summary")
    suspend fun getAdminSummary(): Response<ApiEnvelope<AdminSummaryDto>>

    @GET("admin/sellers")
    suspend fun getAdminSellers(@Query("status") status: String = "pending"): Response<ApiEnvelope<List<PendingSellerDto>>>

    @PATCH("admin/sellers/{id}")
    suspend fun reviewSeller(
        @Path("id") sellerId: String,
        @Body body: DecisionRequestDto,
    ): Response<ApiEnvelope<Map<String, Any>>>

    @GET("admin/products")
    suspend fun getAdminProducts(@Query("status") status: String = "pending"): Response<ApiEnvelope<List<ProductDto>>>

    @PATCH("admin/products/{id}")
    suspend fun reviewProduct(
        @Path("id") productId: String,
        @Body body: DecisionRequestDto,
    ): Response<ApiEnvelope<Map<String, Any>>>

    @GET("admin/reports")
    suspend fun getAdminReports(
        @Query("status") status: String? = null,
        @Query("target_type") targetType: String? = null,
    ): Response<ApiEnvelope<List<ModerationReportDto>>>

    @PATCH("admin/reports/{id}")
    suspend fun resolveReport(
        @Path("id") reportId: String,
        @Body body: ResolveReportRequestDto,
    ): Response<ApiEnvelope<ModerationReportDto>>

    @GET("admin/users")
    suspend fun getAdminUsers(
        @Query("q") query: String? = null,
        @Query("role") role: String? = null,
        @Query("suspended") suspended: Boolean? = null,
    ): Response<ApiEnvelope<List<ManagedUserDto>>>

    @PATCH("admin/users/{id}/status")
    suspend fun updateUserStatus(
        @Path("id") userId: String,
        @Body body: UserStatusRequestDto,
    ): Response<ApiEnvelope<ManagedUserDto>>
}

package com.upchiapas.swipemarket.data.remote

import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import com.upchiapas.swipemarket.BuildConfig
import com.upchiapas.swipemarket.model.*
import com.upchiapas.swipemarket.util.Formatters
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

data class ApiEnvelope<T>(
    val success: Boolean = false,
    val data: T? = null,
    val meta: PageMetaDto? = null,
    val code: String? = null,
    val message: String? = null,
    val fields: Map<String, String>? = null,
)

data class PageMetaDto(
    val page: Int = 1,
    val limit: Int = 20,
    val total: Int = 0,
    val hasMore: Boolean = false,
)

data class ErrorBodyDto(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    val fields: Map<String, String>? = null,
)

// --- Auth DTOs ---
data class LoginRequestDto(val email: String, val password: String)
data class RegisterRequestDto(
    @SerializedName("full_name") val fullName: String,
    val email: String,
    val password: String,
    @SerializedName("zone_id") val zoneId: Int,
    val role: String,
)
data class RefreshRequestDto(val refreshToken: String)
data class RecoverRequestDto(val email: String)
data class ResetPasswordRequestDto(val email: String, val otp: String, val newPassword: String)
data class UpdateProfileRequestDto(
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("zone_id") val zoneId: Int? = null,
    val bio: String? = null,
)

data class AuthDataDto(
    val user: UserDto,
    val accessToken: String,
    val refreshToken: String,
)

data class RecoveryDataDto(
    val message: String = "",
    @SerializedName("demo_otp") val demoOtp: String? = null,
)

data class UserDto(
    val id: String = "",
    val email: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val role: String = "client",
    @SerializedName("zone_id") val zoneId: Int? = 1,
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("zone_state") val zoneState: String? = "",
    @SerializedName("seller_display_name") val sellerDisplayName: String? = null,
    @SerializedName("seller_bio") val sellerBio: String? = "",
    @SerializedName("seller_status") val sellerStatus: String? = null,
    @SerializedName("seller_rejection_reason") val sellerRejectionReason: String? = null,
    @SerializedName("favorites_count") val favoritesCount: Int? = 0,
    @SerializedName("confirmed_deals_count") val confirmedDealsCount: Int? = 0,
    @SerializedName("rating_avg") val ratingAvg: Double? = 0.0,
    @SerializedName("reviews_count") val reviewsCount: Int? = 0,
    @SerializedName("active_products_count") val activeProductsCount: Int? = 0,
    @SerializedName("is_suspended") val isSuspended: Boolean? = false,
)

fun UserDto.toModel() = UserProfile(
    id = id, email = email, fullName = fullName, role = UserRole.fromApi(role),
    zoneId = zoneId ?: 1, zoneName = zoneName.orEmpty(), zoneState = zoneState.orEmpty(),
    sellerDisplayName = sellerDisplayName, sellerBio = sellerBio.orEmpty(),
    sellerStatus = sellerStatus, sellerRejectionReason = sellerRejectionReason,
    favoritesCount = favoritesCount ?: 0, confirmedDealsCount = confirmedDealsCount ?: 0,
    ratingAvg = ratingAvg ?: 0.0, reviewsCount = reviewsCount ?: 0,
    activeProductsCount = activeProductsCount ?: 0, isSuspended = isSuspended ?: false,
)

// --- Catalog DTOs ---
data class ZoneDto(
    val id: Int = 0,
    val name: String = "",
    val state: String = "",
    val region: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
)
fun ZoneDto.toModel() = Zone(id, name, state, region, lat, lng)

data class CategoryDto(
    val id: Int = 0,
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    @SerializedName("product_count") val productCount: Int = 0,
)
fun CategoryDto.toModel() = Category(id, name, slug, description, productCount)

// --- Product & Swipe DTOs ---
data class ProductDto(
    val id: String = "",
    @SerializedName("seller_id") val sellerId: String = "",
    @SerializedName("category_id") val categoryId: Int = 1,
    @SerializedName("category_name") val categoryName: String? = "",
    @SerializedName("category_slug") val categorySlug: String? = "",
    val title: String = "",
    val description: String = "",
    @SerializedName("price_mxn") val priceMxn: Double = 0.0,
    val tags: List<String>? = emptyList(),
    val status: String = "approved",
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("seller_name") val sellerName: String? = "Vendedor local",
    @SerializedName("is_seller_verified") val isSellerVerified: Boolean? = false,
    @SerializedName("seller_rating") val sellerRating: Double? = 4.8,
    @SerializedName("seller_reviews_count") val sellerReviewsCount: Int? = 0,
    @SerializedName("seller_zone_id") val sellerZoneId: Int? = null,
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("distance_km") val distanceKm: Double? = null,
    @SerializedName("distance_label") val distanceLabel: String? = null,
    val images: List<String>? = emptyList(),
    @SerializedName("is_favorite") val isFavorite: Boolean? = false,
    @SerializedName("recommendation_score") val recommendationScore: Int? = 0,
    @SerializedName("created_at") val createdAt: String? = "",
)

fun ProductDto.toModel(baseUrl: String = BuildConfig.API_BASE_URL) = Product(
    id = id, sellerId = sellerId, categoryId = categoryId,
    categoryName = categoryName.orEmpty(), categorySlug = categorySlug.orEmpty(),
    title = title, description = description, priceMxn = priceMxn,
    tags = tags.orEmpty(), status = status, rejectionReason = rejectionReason,
    sellerName = sellerName ?: "Vendedor local",
    isSellerVerified = isSellerVerified ?: false,
    sellerRating = sellerRating ?: 4.8, sellerReviewsCount = sellerReviewsCount ?: 0,
    sellerZoneId = sellerZoneId, zoneName = zoneName.orEmpty(),
    distanceKm = distanceKm, distanceLabel = distanceLabel ?: zoneName.orEmpty().ifBlank { "En tu zona" },
    images = images.orEmpty().mapNotNull { Formatters.resolveMediaUrl(baseUrl, it) },
    isFavorite = isFavorite ?: false, recommendationScore = recommendationScore ?: 0,
    createdAt = createdAt.orEmpty(), syncStatus = SyncStatus.SYNCED,
)

data class CreateProductRequestDto(
    @SerializedName("client_local_id") val clientLocalId: String,
    val title: String,
    val description: String,
    @SerializedName("price_mxn") val priceMxn: Double,
    @SerializedName("category_slug") val categorySlug: String,
    val tags: List<String>,
    @SerializedName("images_base64") val imagesBase64: List<String> = emptyList(),
)

data class SwipeRequestDto(
    @SerializedName("product_id") val productId: String,
    val direction: String,
)
data class RevisitRequestDto(val category: String? = null)

// --- Seller DTOs ---
data class SellerApplyRequestDto(
    @SerializedName("display_name") val displayName: String,
    val phone: String,
    val bio: String,
    @SerializedName("doc_type") val docType: String,
    @SerializedName("front_base64") val frontBase64: String? = null,
    @SerializedName("back_base64") val backBase64: String? = null,
)

data class SellerStatusDto(
    @SerializedName("user_id") val userId: String = "",
    @SerializedName("display_name") val displayName: String? = "",
    val bio: String? = "",
    @SerializedName("doc_type") val docType: String? = "INE",
    @SerializedName("has_front") val hasFront: Boolean? = false,
    @SerializedName("has_back") val hasBack: Boolean? = false,
    val status: String = "not_submitted",
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
)
fun SellerStatusDto.toModel() = SellerProfileStatus(
    userId, displayName.orEmpty(), bio.orEmpty(), docType ?: "INE",
    hasFront ?: false, hasBack ?: false, status, rejectionReason,
)

data class PublicSellerWrapperDto(
    val seller: PublicSellerInnerDto,
    val products: List<ProductDto> = emptyList(),
    val reviews: List<ReviewDto> = emptyList(),
)

data class PublicSellerInnerDto(
    val id: String = "",
    @SerializedName("display_name") val displayName: String = "",
    val bio: String = "",
    @SerializedName("is_verified") val isVerified: Boolean = false,
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("zone_state") val zoneState: String? = "",
    @SerializedName("confirmed_deals") val confirmedDeals: Int = 0,
    @SerializedName("rating_avg") val ratingAvg: Double = 0.0,
    @SerializedName("reviews_count") val reviewsCount: Int = 0,
)

// --- Chat DTOs ---
data class ConversationDto(
    val id: String = "",
    @SerializedName("product_id") val productId: String = "",
    @SerializedName("product_title") val productTitle: String? = "",
    @SerializedName("product_price") val productPrice: Double? = 0.0,
    @SerializedName("product_image") val productImage: String? = "",
    @SerializedName("buyer_id") val buyerId: String = "",
    @SerializedName("seller_id") val sellerId: String = "",
    @SerializedName("other_user_id") val otherUserId: String? = "",
    @SerializedName("other_user_name") val otherUserName: String? = "Usuario",
    @SerializedName("other_is_verified") val otherIsVerified: Boolean? = false,
    @SerializedName("other_rating") val otherRating: Double? = 5.0,
    @SerializedName("last_message") val lastMessage: String? = "",
    @SerializedName("last_is_auto_reply") val lastIsAutoReply: Boolean? = false,
    @SerializedName("last_message_at") val lastMessageAt: String? = "",
    @SerializedName("deal_id") val dealId: String? = null,
    @SerializedName("deal_status") val dealStatus: String? = null,
)
fun ConversationDto.toModel(baseUrl: String = BuildConfig.API_BASE_URL) = Conversation(
    id = id, productId = productId, productTitle = productTitle.orEmpty(),
    productPrice = productPrice ?: 0.0,
    productImage = Formatters.resolveMediaUrl(baseUrl, productImage).orEmpty(),
    buyerId = buyerId, sellerId = sellerId,
    otherUserId = otherUserId.orEmpty(), otherUserName = otherUserName ?: "Usuario",
    otherIsVerified = otherIsVerified ?: false, otherRating = otherRating ?: 5.0,
    lastMessage = lastMessage.orEmpty(), lastIsAutoReply = lastIsAutoReply ?: false,
    lastMessageAt = lastMessageAt.orEmpty(), dealId = dealId, dealStatus = dealStatus,
)

data class CreateConversationRequestDto(
    @SerializedName("product_id") val productId: String,
    @SerializedName("initial_message") val initialMessage: String? = null,
)

data class MessageDto(
    val id: Long = 0L,
    @SerializedName("conversation_id") val conversationId: String = "",
    @SerializedName("sender_id") val senderId: String = "",
    @SerializedName("sender_name") val senderName: String? = "",
    val body: String = "",
    @SerializedName("is_auto_reply") val isAutoReply: Boolean? = false,
    @SerializedName("is_mine") val isMine: Boolean? = false,
    @SerializedName("created_at") val createdAt: String? = "",
)
fun MessageDto.toModel() = ChatMessage(
    id = id, localId = "srv:$id", conversationId = conversationId,
    senderId = senderId, senderName = senderName.orEmpty(), body = body,
    isAutoReply = isAutoReply ?: false, isMine = isMine ?: false,
    createdAt = createdAt.orEmpty(), syncStatus = SyncStatus.SYNCED,
)

data class SendMessageRequestDto(
    val body: String,
    @SerializedName("client_local_id") val clientLocalId: String,
)

data class AutoReplyDto(
    @SerializedName("seller_id") val sellerId: String = "",
    val message: String = "",
    val enabled: Boolean = false,
)
fun AutoReplyDto.toModel() = AutoReplyConfig(sellerId, message, enabled)

// --- Deal, Review, Report DTOs ---
data class DealDto(
    val id: String = "",
    @SerializedName("conversation_id") val conversationId: String = "",
    @SerializedName("product_id") val productId: String = "",
    @SerializedName("product_title") val productTitle: String? = "",
    @SerializedName("product_price") val productPrice: Double? = 0.0,
    @SerializedName("product_image") val productImage: String? = "",
    @SerializedName("category_name") val categoryName: String? = "",
    @SerializedName("buyer_id") val buyerId: String = "",
    @SerializedName("buyer_name") val buyerName: String? = "",
    @SerializedName("seller_id") val sellerId: String = "",
    @SerializedName("seller_name") val sellerName: String? = "",
    @SerializedName("seller_verified") val sellerVerified: Boolean? = false,
    @SerializedName("meeting_note") val meetingNote: String? = "",
    @SerializedName("buyer_confirmed") val buyerConfirmed: Boolean = false,
    @SerializedName("seller_confirmed") val sellerConfirmed: Boolean = false,
    val status: String = "in_progress",
    @SerializedName("created_at") val createdAt: String? = "",
    @SerializedName("closed_at") val closedAt: String? = null,
    @SerializedName("my_review_submitted") val myReviewSubmitted: Boolean? = false,
)
fun DealDto.toModel(baseUrl: String = BuildConfig.API_BASE_URL) = Deal(
    id, conversationId, productId, productTitle.orEmpty(), productPrice ?: 0.0,
    Formatters.resolveMediaUrl(baseUrl, productImage).orEmpty(), categoryName.orEmpty(),
    buyerId, buyerName.orEmpty(), sellerId, sellerName.orEmpty(), sellerVerified ?: false,
    meetingNote.orEmpty(), buyerConfirmed, sellerConfirmed, status,
    createdAt.orEmpty(), closedAt, myReviewSubmitted ?: false, SyncStatus.SYNCED,
)

data class CreateDealRequestDto(
    @SerializedName("conversation_id") val conversationId: String,
    @SerializedName("meeting_note") val meetingNote: String,
)

data class CreateReviewRequestDto(
    @SerializedName("user_rating") val userRating: Int,
    @SerializedName("product_rating") val productRating: Int,
    val tags: List<String>,
    val comment: String,
)

data class ReviewDto(
    val id: String = "",
    @SerializedName("deal_id") val dealId: String? = "",
    @SerializedName("author_name") val authorName: String? = "Usuario",
    @SerializedName("product_title") val productTitle: String? = "",
    @SerializedName("user_rating") val userRating: Int = 5,
    @SerializedName("product_rating") val productRating: Int? = 5,
    val tags: List<String>? = emptyList(),
    val comment: String? = "",
    @SerializedName("created_at") val createdAt: String? = "",
)
fun ReviewDto.toModel() = Review(
    id, dealId.orEmpty(), authorName ?: "Usuario", productTitle.orEmpty(),
    userRating, productRating ?: userRating, tags.orEmpty(), comment.orEmpty(), createdAt.orEmpty(),
)

data class CreateReportRequestDto(
    @SerializedName("client_local_id") val clientLocalId: String,
    @SerializedName("target_type") val targetType: String,
    @SerializedName("target_id") val targetId: String,
    val reason: String,
    val details: String,
)

// --- Admin DTOs ---
data class AdminSummaryDto(
    @SerializedName("pending_sellers") val pendingSellers: Int = 0,
    @SerializedName("pending_products") val pendingProducts: Int = 0,
    @SerializedName("open_reports") val openReports: Int = 0,
    @SerializedName("total_users") val totalUsers: Int = 0,
    @SerializedName("suspended_users") val suspendedUsers: Int = 0,
)
fun AdminSummaryDto.toModel() = AdminSummary(pendingSellers, pendingProducts, openReports, totalUsers, suspendedUsers)

data class PendingSellerDto(
    @SerializedName("user_id") val userId: String = "",
    @SerializedName("display_name") val displayName: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "",
    @SerializedName("doc_type") val docType: String = "INE",
    @SerializedName("front_file_id") val frontFileId: String? = null,
    @SerializedName("back_file_id") val backFileId: String? = null,
    @SerializedName("zone_name") val zoneName: String? = "",
    val status: String = "pending",
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = "",
)
fun PendingSellerDto.toModel() = PendingSellerItem(
    userId, displayName, fullName, email, phone, bio, docType,
    frontFileId != null, backFileId != null, zoneName.orEmpty(), status, rejectionReason, updatedAt.orEmpty(),
)

data class DecisionRequestDto(
    val decision: String,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
)

data class ModerationReportDto(
    val id: String = "",
    @SerializedName("target_type") val targetType: String = "product",
    @SerializedName("target_id") val targetId: String = "",
    @SerializedName("target_label") val targetLabel: String? = "",
    @SerializedName("target_user_id") val targetUserId: String? = "",
    @SerializedName("reporter_name") val reporterName: String? = "",
    val reason: String = "",
    val details: String? = "",
    val status: String = "open",
    @SerializedName("resolution_note") val resolutionNote: String? = null,
    @SerializedName("created_at") val createdAt: String? = "",
)
fun ModerationReportDto.toModel() = ModerationReport(
    id, targetType, targetId, targetLabel.orEmpty(), targetUserId.orEmpty(),
    reporterName.orEmpty(), reason, details.orEmpty(), status, resolutionNote, createdAt.orEmpty(),
)

data class ResolveReportRequestDto(
    val status: String,
    @SerializedName("resolution_note") val resolutionNote: String,
    @SerializedName("suspend_user") val suspendUser: Boolean = false,
)

data class ManagedUserDto(
    val id: String = "",
    @SerializedName("full_name") val fullName: String = "",
    val email: String = "",
    val role: String = "client",
    @SerializedName("zone_name") val zoneName: String? = "",
    @SerializedName("seller_status") val sellerStatus: String? = null,
    @SerializedName("is_suspended") val isSuspended: Boolean = false,
    @SerializedName("suspended_reason") val suspendedReason: String? = null,
    @SerializedName("reports_count") val reportsCount: Int = 0,
)
fun ManagedUserDto.toModel() = ManagedUser(
    id, fullName, email, UserRole.fromApi(role), zoneName.orEmpty(),
    sellerStatus, isSuspended, suspendedReason, reportsCount,
)

data class UserStatusRequestDto(
    @SerializedName("is_suspended") val isSuspended: Boolean,
    val reason: String? = null,
)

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

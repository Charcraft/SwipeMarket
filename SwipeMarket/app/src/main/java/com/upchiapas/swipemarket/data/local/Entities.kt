package com.upchiapas.swipemarket.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.upchiapas.swipemarket.model.*

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val email: String,
    val fullName: String,
    val role: String,
    val zoneId: Int,
    val zoneName: String,
    val zoneState: String,
    val sellerDisplayName: String?,
    val sellerBio: String,
    val sellerStatus: String?,
    val sellerRejectionReason: String?,
    val favoritesCount: Int,
    val confirmedDealsCount: Int,
    val ratingAvg: Double,
    val reviewsCount: Int,
    val activeProductsCount: Int,
    val isSuspended: Boolean,
)

@Entity(tableName = "zones")
data class ZoneEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val state: String,
    val region: String,
    val lat: Double,
    val lng: Double,
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val slug: String,
    val description: String,
    val productCount: Int,
)

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val sellerId: String,
    val categoryId: Int,
    val categoryName: String,
    val categorySlug: String,
    val title: String,
    val description: String,
    val priceMxn: Double,
    val tagsCsv: String,
    val status: String,
    val rejectionReason: String?,
    val sellerName: String,
    val isSellerVerified: Boolean,
    val sellerRating: Double,
    val sellerReviewsCount: Int,
    val sellerZoneId: Int?,
    val zoneName: String,
    val distanceKm: Double?,
    val distanceLabel: String,
    val imagesCsv: String,
    val isFavorite: Boolean,
    val recommendationScore: Int,
    val createdAt: String,
    val syncStatus: String,
    val updatedAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "swipes")
data class SwipeEntity(
    @PrimaryKey val productId: String,
    val direction: String, // like | dislike
    val revisited: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING.name,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_preferences")
data class UserPreferenceEntity(
    @PrimaryKey val prefId: String, // "category:ropa" o "tag:barro"
    val prefType: String,
    val prefKey: String,
    val points: Int,
)

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val productId: String,
    val productTitle: String,
    val productPrice: Double,
    val productImage: String,
    val buyerId: String,
    val sellerId: String,
    val otherUserId: String,
    val otherUserName: String,
    val otherIsVerified: Boolean,
    val otherRating: Double,
    val lastMessage: String,
    val lastIsAutoReply: Boolean,
    val lastMessageAt: String,
    val dealId: String?,
    val dealStatus: String?,
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val localKey: String, // "srv:<id>" o "loc:<uuid>"
    val serverId: Long,
    val conversationId: String,
    val senderId: String,
    val senderName: String,
    val body: String,
    val isAutoReply: Boolean,
    val isMine: Boolean,
    val createdAt: String,
    val syncStatus: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

@Entity(tableName = "deals")
data class DealEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val productId: String,
    val productTitle: String,
    val productPrice: Double,
    val productImage: String,
    val categoryName: String,
    val buyerId: String,
    val buyerName: String,
    val sellerId: String,
    val sellerName: String,
    val sellerVerified: Boolean,
    val meetingNote: String,
    val buyerConfirmed: Boolean,
    val sellerConfirmed: Boolean,
    val status: String,
    val createdAt: String,
    val closedAt: String?,
    val myReviewSubmitted: Boolean,
    val syncStatus: String,
)

@Entity(tableName = "auto_reply")
data class AutoReplyEntity(
    @PrimaryKey val sellerId: String,
    val message: String,
    val enabled: Boolean,
    val syncStatus: String,
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAtMs: Long = System.currentTimeMillis(),
)

/**
 * Cola de operaciones pendientes de subir a la nube (Offline-First Sync Engine).
 * Cuando el usuario opera sin conexión, todo se guarda inmediatamente en Room y se
 * registra aquí; al detectar internet, SyncManager / SyncWorker lo envía automáticamente.
 */
@Entity(tableName = "pending_sync_queue")
data class PendingSyncEntity(
    @PrimaryKey val id: String,
    val actionType: String, // SyncActionType.name
    val payloadJson: String,
    val retries: Int = 0,
    val lastError: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
)

// --- Mappers Entity <-> Model ---

fun UserProfileEntity.toModel() = UserProfile(
    id = id, email = email, fullName = fullName, role = UserRole.fromApi(role),
    zoneId = zoneId, zoneName = zoneName, zoneState = zoneState,
    sellerDisplayName = sellerDisplayName, sellerBio = sellerBio,
    sellerStatus = sellerStatus, sellerRejectionReason = sellerRejectionReason,
    favoritesCount = favoritesCount, confirmedDealsCount = confirmedDealsCount,
    ratingAvg = ratingAvg, reviewsCount = reviewsCount,
    activeProductsCount = activeProductsCount, isSuspended = isSuspended,
)

fun UserProfile.toEntity() = UserProfileEntity(
    id = id, email = email, fullName = fullName, role = role.apiValue,
    zoneId = zoneId, zoneName = zoneName, zoneState = zoneState,
    sellerDisplayName = sellerDisplayName, sellerBio = sellerBio,
    sellerStatus = sellerStatus, sellerRejectionReason = sellerRejectionReason,
    favoritesCount = favoritesCount, confirmedDealsCount = confirmedDealsCount,
    ratingAvg = ratingAvg, reviewsCount = reviewsCount,
    activeProductsCount = activeProductsCount, isSuspended = isSuspended,
)

fun ZoneEntity.toModel() = Zone(id, name, state, region, lat, lng)
fun Zone.toEntity() = ZoneEntity(id, name, state, region, lat, lng)

fun CategoryEntity.toModel() = Category(id, name, slug, description, productCount)
fun Category.toEntity() = CategoryEntity(id, name, slug, description, productCount)

fun ProductEntity.toModel() = Product(
    id = id, sellerId = sellerId, categoryId = categoryId,
    categoryName = categoryName, categorySlug = categorySlug,
    title = title, description = description, priceMxn = priceMxn,
    tags = tagsCsv.split("|").filter { it.isNotBlank() },
    status = status, rejectionReason = rejectionReason,
    sellerName = sellerName, isSellerVerified = isSellerVerified,
    sellerRating = sellerRating, sellerReviewsCount = sellerReviewsCount,
    sellerZoneId = sellerZoneId, zoneName = zoneName,
    distanceKm = distanceKm, distanceLabel = distanceLabel,
    images = imagesCsv.split("|").filter { it.isNotBlank() },
    isFavorite = isFavorite, recommendationScore = recommendationScore,
    createdAt = createdAt,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
)

fun Product.toEntity() = ProductEntity(
    id = id, sellerId = sellerId, categoryId = categoryId,
    categoryName = categoryName, categorySlug = categorySlug,
    title = title, description = description, priceMxn = priceMxn,
    tagsCsv = tags.joinToString("|"),
    status = status, rejectionReason = rejectionReason,
    sellerName = sellerName, isSellerVerified = isSellerVerified,
    sellerRating = sellerRating, sellerReviewsCount = sellerReviewsCount,
    sellerZoneId = sellerZoneId, zoneName = zoneName,
    distanceKm = distanceKm, distanceLabel = distanceLabel,
    imagesCsv = images.joinToString("|"),
    isFavorite = isFavorite, recommendationScore = recommendationScore,
    createdAt = createdAt, syncStatus = syncStatus.name,
)

fun ConversationEntity.toModel() = Conversation(
    id, productId, productTitle, productPrice, productImage, buyerId, sellerId,
    otherUserId, otherUserName, otherIsVerified, otherRating, lastMessage,
    lastIsAutoReply, lastMessageAt, dealId, dealStatus,
)

fun Conversation.toEntity() = ConversationEntity(
    id, productId, productTitle, productPrice, productImage, buyerId, sellerId,
    otherUserId, otherUserName, otherIsVerified, otherRating, lastMessage,
    lastIsAutoReply, lastMessageAt, dealId, dealStatus,
)

fun MessageEntity.toModel() = ChatMessage(
    id = serverId, localId = localKey, conversationId = conversationId,
    senderId = senderId, senderName = senderName, body = body,
    isAutoReply = isAutoReply, isMine = isMine, createdAt = createdAt,
    syncStatus = runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
)

fun DealEntity.toModel() = Deal(
    id, conversationId, productId, productTitle, productPrice, productImage, categoryName,
    buyerId, buyerName, sellerId, sellerName, sellerVerified, meetingNote,
    buyerConfirmed, sellerConfirmed, status, createdAt, closedAt, myReviewSubmitted,
    runCatching { SyncStatus.valueOf(syncStatus) }.getOrDefault(SyncStatus.SYNCED),
)

fun Deal.toEntity() = DealEntity(
    id, conversationId, productId, productTitle, productPrice, productImage, categoryName,
    buyerId, buyerName, sellerId, sellerName, sellerVerified, meetingNote,
    buyerConfirmed, sellerConfirmed, status, createdAt, closedAt, myReviewSubmitted, syncStatus.name,
)

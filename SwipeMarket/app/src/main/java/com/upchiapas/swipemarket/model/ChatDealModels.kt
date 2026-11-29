package com.upchiapas.swipemarket.model

data class Conversation(
    val id: String,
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
    val dealId: String? = null,
    val dealStatus: String? = null,
)

data class ChatMessage(
    val id: Long,
    val localId: String = "",
    val conversationId: String,
    val senderId: String,
    val senderName: String = "",
    val body: String,
    val isAutoReply: Boolean = false,
    val isMine: Boolean = false,
    val createdAt: String = "",
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
)

data class AutoReplyConfig(
    val sellerId: String = "",
    val message: String = "Hola, gracias por escribir. Te confirmo precio y disponibilidad en un momento.",
    val enabled: Boolean = false,
)

data class Deal(
    val id: String,
    val conversationId: String,
    val productId: String,
    val productTitle: String,
    val productPrice: Double,
    val productImage: String = "",
    val categoryName: String = "",
    val buyerId: String,
    val buyerName: String = "",
    val sellerId: String,
    val sellerName: String = "",
    val sellerVerified: Boolean = false,
    val meetingNote: String = "",
    val buyerConfirmed: Boolean = false,
    val sellerConfirmed: Boolean = false,
    val status: String = "in_progress",
    val createdAt: String = "",
    val closedAt: String? = null,
    val myReviewSubmitted: Boolean = false,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
)

data class Review(
    val id: String,
    val dealId: String,
    val authorName: String,
    val productTitle: String = "",
    val userRating: Int,
    val productRating: Int,
    val tags: List<String> = emptyList(),
    val comment: String = "",
    val createdAt: String = "",
)

data class SellerProfileStatus(
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val docType: String = "INE",
    val hasFront: Boolean = false,
    val hasBack: Boolean = false,
    val status: String = "not_submitted", // not_submitted | pending | approved | rejected
    val rejectionReason: String? = null,
)

data class PublicSellerProfile(
    val id: String,
    val displayName: String,
    val bio: String,
    val isVerified: Boolean,
    val zoneName: String,
    val zoneState: String,
    val confirmedDeals: Int,
    val ratingAvg: Double,
    val reviewsCount: Int,
    val products: List<Product>,
    val reviews: List<Review>,
)

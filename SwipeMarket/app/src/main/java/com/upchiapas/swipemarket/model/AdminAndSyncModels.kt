package com.upchiapas.swipemarket.model

data class AdminSummary(
    val pendingSellers: Int = 0,
    val pendingProducts: Int = 0,
    val openReports: Int = 0,
    val totalUsers: Int = 0,
    val suspendedUsers: Int = 0,
)

data class PendingSellerItem(
    val userId: String,
    val displayName: String,
    val fullName: String,
    val email: String,
    val phone: String,
    val bio: String,
    val docType: String,
    val hasFront: Boolean,
    val hasBack: Boolean,
    val zoneName: String,
    val status: String,
    val rejectionReason: String? = null,
    val updatedAt: String = "",
)

data class ModerationReport(
    val id: String,
    val targetType: String,
    val targetId: String,
    val targetLabel: String,
    val targetUserId: String = "",
    val reporterName: String,
    val reason: String,
    val details: String,
    val status: String,
    val resolutionNote: String? = null,
    val createdAt: String = "",
)

data class ManagedUser(
    val id: String,
    val fullName: String,
    val email: String,
    val role: UserRole,
    val zoneName: String,
    val sellerStatus: String? = null,
    val isSuspended: Boolean = false,
    val suspendedReason: String? = null,
    val reportsCount: Int = 0,
)

enum class SyncStatus {
    SYNCED,
    PENDING,
    FAILED,
}

enum class SyncActionType {
    SWIPE,
    SEND_MESSAGE,
    CREATE_PRODUCT,
    CONFIRM_DEAL,
    CREATE_REVIEW,
    CREATE_REPORT,
    SAVE_AUTO_REPLY,
}

data class SyncStateSummary(
    val isOnline: Boolean = true,
    val pendingCount: Int = 0,
    val isSyncing: Boolean = false,
    val lastSyncedAt: Long? = null,
)

package com.upchiapas.swipemarket.model

enum class UserRole(val apiValue: String, val displayLabel: String) {
    CLIENT("client", "Cliente"),
    SELLER("seller", "Vendedor"),
    ADMIN("admin", "Administrador");

    companion object {
        fun fromApi(raw: String?): UserRole = when (raw?.lowercase()) {
            "seller" -> SELLER
            "admin" -> ADMIN
            else -> CLIENT
        }
    }
}

data class Zone(
    val id: Int,
    val name: String,
    val state: String,
    val region: String,
    val lat: Double,
    val lng: Double,
)

data class UserProfile(
    val id: String,
    val email: String,
    val fullName: String,
    val role: UserRole,
    val zoneId: Int,
    val zoneName: String,
    val zoneState: String = "",
    val sellerDisplayName: String? = null,
    val sellerBio: String = "",
    val sellerStatus: String? = null,
    val sellerRejectionReason: String? = null,
    val favoritesCount: Int = 0,
    val confirmedDealsCount: Int = 0,
    val ratingAvg: Double = 0.0,
    val reviewsCount: Int = 0,
    val activeProductsCount: Int = 0,
    val isSuspended: Boolean = false,
)

data class AuthSession(
    val user: UserProfile,
    val accessToken: String,
    val refreshToken: String,
)

data class RecoveryInfo(
    val message: String,
    val demoOtp: String? = null,
)

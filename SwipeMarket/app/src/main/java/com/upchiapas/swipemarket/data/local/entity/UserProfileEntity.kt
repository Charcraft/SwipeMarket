package com.upchiapas.swipemarket.data.local.entity

import com.upchiapas.swipemarket.data.local.dao.*
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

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

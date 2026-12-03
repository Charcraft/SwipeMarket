package com.upchiapas.swipemarket.model.auth

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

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

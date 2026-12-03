package com.upchiapas.swipemarket.model.seller

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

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

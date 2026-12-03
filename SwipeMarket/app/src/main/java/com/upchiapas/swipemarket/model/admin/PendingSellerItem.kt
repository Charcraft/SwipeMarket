package com.upchiapas.swipemarket.model.admin

import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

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

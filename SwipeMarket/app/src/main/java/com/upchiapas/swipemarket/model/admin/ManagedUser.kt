package com.upchiapas.swipemarket.model.admin

import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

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

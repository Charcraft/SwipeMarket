package com.upchiapas.swipemarket.model.admin

import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class AdminSummary(
    val pendingSellers: Int = 0,
    val pendingProducts: Int = 0,
    val openReports: Int = 0,
    val totalUsers: Int = 0,
    val suspendedUsers: Int = 0,
)

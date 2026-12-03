package com.upchiapas.swipemarket.model.admin

import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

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

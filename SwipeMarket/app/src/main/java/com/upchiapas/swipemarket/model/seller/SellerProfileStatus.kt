package com.upchiapas.swipemarket.model.seller

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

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

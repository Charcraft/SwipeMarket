package com.upchiapas.swipemarket.model.deal

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class Review(
    val id: String,
    val dealId: String,
    val authorName: String,
    val productTitle: String = "",
    val userRating: Int,
    val productRating: Int,
    val tags: List<String> = emptyList(),
    val comment: String = "",
    val createdAt: String = "",
)

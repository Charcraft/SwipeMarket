package com.upchiapas.swipemarket.model.product

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class PagedProducts(
    val items: List<Product>,
    val page: Int,
    val hasMore: Boolean,
    val total: Int,
)

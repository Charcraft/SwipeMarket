package com.upchiapas.swipemarket.model.product

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class ProductFilter(
    val categorySlug: String? = null,
    val query: String = "",
    val sort: ProductSort = ProductSort.RECOMMENDED,
    val minPrice: Double? = null,
    val maxPrice: Double? = null,
    val maxKm: Double? = null,
    val verifiedOnly: Boolean = false,
)

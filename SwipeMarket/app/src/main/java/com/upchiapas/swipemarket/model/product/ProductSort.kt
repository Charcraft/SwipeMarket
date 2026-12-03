package com.upchiapas.swipemarket.model.product

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

enum class ProductSort(val apiValue: String, val label: String) {
    RECOMMENDED("recommended", "Recomendado"),
    RECENT("recent", "Más recientes"),
    PRICE_ASC("price_asc", "Precio menor"),
    PRICE_DESC("price_desc", "Precio mayor"),
}

package com.upchiapas.swipemarket.model.chat

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class AutoReplyConfig(
    val sellerId: String = "",
    val message: String = "Hola, gracias por escribir. Te confirmo precio y disponibilidad en un momento.",
    val enabled: Boolean = false,
)

package com.upchiapas.swipemarket.model.auth

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

data class Zone(
    val id: Int,
    val name: String,
    val state: String,
    val region: String,
    val lat: Double,
    val lng: Double,
)

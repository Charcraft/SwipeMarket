package com.upchiapas.swipemarket.data.local.entity

import com.upchiapas.swipemarket.data.local.dao.*
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

@Entity(tableName = "zones")
data class ZoneEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val state: String,
    val region: String,
    val lat: Double,
    val lng: Double,
)

fun ZoneEntity.toModel() = Zone(id, name, state, region, lat, lng)

fun Zone.toEntity() = ZoneEntity(id, name, state, region, lat, lng)

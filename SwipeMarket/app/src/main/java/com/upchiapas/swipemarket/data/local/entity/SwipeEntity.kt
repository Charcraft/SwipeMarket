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

@Entity(tableName = "swipes")
data class SwipeEntity(
    @PrimaryKey val productId: String,
    val direction: String, // like | dislike
    val revisited: Boolean = false,
    val syncStatus: String = SyncStatus.PENDING.name,
    val createdAtMs: Long = System.currentTimeMillis(),
)

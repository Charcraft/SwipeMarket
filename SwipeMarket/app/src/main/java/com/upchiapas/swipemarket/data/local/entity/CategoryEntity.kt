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

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val slug: String,
    val description: String,
    val productCount: Int,
)

fun CategoryEntity.toModel() = Category(id, name, slug, description, productCount)

fun Category.toEntity() = CategoryEntity(id, name, slug, description, productCount)

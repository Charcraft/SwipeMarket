package com.upchiapas.swipemarket.model.auth

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*

enum class UserRole(val apiValue: String, val displayLabel: String) {
    CLIENT("client", "Cliente"),
    SELLER("seller", "Vendedor"),
    ADMIN("admin", "Administrador");

    companion object {
        fun fromApi(raw: String?): UserRole = when (raw?.lowercase()) {
            "seller" -> SELLER
            "admin" -> ADMIN
            else -> CLIENT
        }
    }
}

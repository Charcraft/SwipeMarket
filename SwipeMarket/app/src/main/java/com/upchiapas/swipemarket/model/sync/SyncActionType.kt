package com.upchiapas.swipemarket.model.sync

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.data.remote.api.*

enum class SyncActionType {
    SWIPE,
    SEND_MESSAGE,
    CREATE_PRODUCT,
    CONFIRM_DEAL,
    CREATE_REVIEW,
    CREATE_REPORT,
    SAVE_AUTO_REPLY,
}

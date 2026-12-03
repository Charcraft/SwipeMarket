package com.upchiapas.swipemarket.data.remote.api

import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
import com.upchiapas.swipemarket.data.remote.dto.deal.*
import com.upchiapas.swipemarket.data.remote.dto.admin.*
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*

/**
 * Resultado estándar devuelto por los repositorios hacia los ViewModels.
 * Los ViewModels nunca conocen Retrofit, Room ni excepciones HTTP crudas.
 */
sealed class ApiResult<out T> {
    data class Success<T>(
        val data: T,
        val fromCache: Boolean = false,
        val pendingSync: Boolean = false,
    ) : ApiResult<T>()

    data class Error(val error: ApiError) : ApiResult<Nothing>()
}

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
 * Códigos de error unificados según la sección 9.1 de las especificaciones.
 */
sealed class ApiError(
    override val message: String,
    val code: String,
    val fields: Map<String, String> = emptyMap(),
) : Exception(message) {
    class Validation(message: String, fields: Map<String, String> = emptyMap()) :
        ApiError(message, "VALIDATION_ERROR", fields)

    class InvalidCredentials(message: String = "Correo o contraseña incorrectos") :
        ApiError(message, "AUTH_INVALID_CREDENTIALS")

    class TokenExpired(message: String = "Sesión vencida") :
        ApiError(message, "AUTH_TOKEN_EXPIRED")

    class RefreshInvalid(message: String = "Tu sesión expiró. Inicia sesión de nuevo.") :
        ApiError(message, "AUTH_REFRESH_INVALID")

    class Forbidden(message: String = "No tienes permiso para esta acción") :
        ApiError(message, "AUTH_FORBIDDEN")

    class SellerNotApproved(message: String = "Tu cuenta de vendedor aún debe ser aprobada") :
        ApiError(message, "SELLER_NOT_APPROVED")

    class NotFound(message: String = "No se encontró el recurso solicitado") :
        ApiError(message, "NOT_FOUND")

    class EmailTaken(message: String = "El correo ya está registrado", fields: Map<String, String> = emptyMap()) :
        ApiError(message, "EMAIL_TAKEN", fields)

    class DealNotConfirmed(message: String = "Solo puedes calificar cuando ambas partes confirmen el trato") :
        ApiError(message, "DEAL_NOT_CONFIRMED")

    class Network(message: String = "Sin conexión a internet. Se guardará localmente.") :
        ApiError(message, "NETWORK_ERROR")

    class Timeout(message: String = "El servidor tardó demasiado en responder") :
        ApiError(message, "TIMEOUT")

    class Server(message: String = "Error inesperado del servidor") :
        ApiError(message, "SERVER_ERROR")
}

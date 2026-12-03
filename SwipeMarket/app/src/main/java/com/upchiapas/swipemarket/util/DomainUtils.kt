package com.upchiapas.swipemarket.util

import com.upchiapas.swipemarket.model.product.Product
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Fórmula de Haversine entre centroides de zonas (sin GPS). */
object HaversineUtil {
    private const val EARTH_RADIUS_KM = 6371.0

    fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return ((EARTH_RADIUS_KM * c) * 10.0).roundToInt() / 10.0
    }

    fun formatDistance(km: Double?, zoneFallback: String = "Tu zona"): String = when {
        km == null -> zoneFallback
        km < 1.0 -> "En tu zona (< 1 km)"
        else -> "A ${"%.1f".format(Locale.US, km)} km"
    }
}

/**
 * Motor explicable de recomendación por puntos (sección 9.4 de las especificaciones).
 * Mantiene la lógica pura testable con JUnit y replicable sin conexión en Room.
 */
object RecommendationEngine {
    const val MIN_POINTS = -5
    const val MAX_POINTS = 20
    const val DELTA_LIKE = 2
    const val DELTA_DISLIKE = -1
    const val DELTA_START_CHAT = 3
    const val DELTA_DEAL_CONFIRMED = 5

    fun clampPoints(current: Int, delta: Int): Int =
        (current + delta).coerceIn(MIN_POINTS, MAX_POINTS)

    fun scoreProduct(
        product: Product,
        categoryPoints: Map<String, Int>,
        tagPoints: Map<String, Int>,
        userZoneId: Int?,
        isRecent48h: Boolean = false,
    ): Int {
        var score = categoryPoints[product.categorySlug.lowercase()] ?: 0
        for (tag in product.tags) {
            score += tagPoints[tag.lowercase()] ?: 0
        }
        if (userZoneId != null && product.sellerZoneId == userZoneId) score += 2
        if (isRecent48h) score += 1
        if (product.sellerRating >= 4.5) score += 1
        return score
    }

    fun rankWithExploration(
        products: List<Product>,
        categoryPoints: Map<String, Int>,
        tagPoints: Map<String, Int>,
        userZoneId: Int?,
        applyExploration: Boolean = true,
    ): List<Product> {
        val scored = products.map { p ->
            p.copy(recommendationScore = scoreProduct(p, categoryPoints, tagPoints, userZoneId))
        }.sortedByDescending { it.recommendationScore }

        if (!applyExploration || scored.size < 5) return scored

        val lowestCategory = listOf("ropa", "trastes", "comida")
            .minByOrNull { categoryPoints[it] ?: 0 } ?: "ropa"
        val explorePool = scored.filter { it.categorySlug.equals(lowestCategory, ignoreCase = true) }
        if (explorePool.isEmpty()) return scored

        val result = mutableListOf<Product>()
        val used = mutableSetOf<String>()
        for (item in scored) {
            if (item.id in used) continue
            if ((result.size + 1) % 5 == 0) {
                val candidate = explorePool.firstOrNull { it.id !in used }
                if (candidate != null) {
                    result.add(candidate)
                    used.add(candidate.id)
                    if (item.id in used) continue
                }
            }
            result.add(item)
            used.add(item.id)
        }
        return result
    }
}

/** Validadores puros para formularios (con pruebas unitarias JUnit). */
object Validators {
    private val EMAIL_REGEX = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")

    fun isValidEmail(email: String): Boolean = EMAIL_REGEX.matches(email.trim())
    fun isValidPassword(password: String): Boolean = password.length >= 8
    fun isValidFullName(name: String): Boolean = name.trim().length >= 2
    fun isValidPhone(phone: String): Boolean = phone.filter { it.isDigit() }.length >= 8
    fun isValidPrice(raw: String): Boolean {
        val v = raw.trim().replace(",", ".").toDoubleOrNull() ?: return false
        return v > 0.0
    }
}

/** Formateadores compartidos de moneda MXN, iniciales y URLs de imágenes. */
object Formatters {
    private val mxFormat = NumberFormat.getNumberInstance(
        Locale.Builder().setLanguage("es").setRegion("MX").build()
    ).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }

    fun formatMxn(amount: Double): String = "$${mxFormat.format(amount)} MXN"

    fun dealStatusLabel(status: String?): String = when (status?.lowercase()) {
        "confirmed" -> "Confirmado"
        "in_progress" -> "En proceso"
        "cancelled" -> "Cancelado"
        else -> status.orEmpty()
    }

    fun initials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "SM"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "${parts[0].first()}${parts[1].first()}".uppercase()
        }
    }

    fun resolveMediaUrl(baseUrl: String, relativeOrFull: String?): String? {
        if (relativeOrFull.isNullOrBlank()) return null
        if (relativeOrFull.startsWith("http://") || relativeOrFull.startsWith("https://")) return relativeOrFull
        val cleanBase = baseUrl.trimEnd('/')
        val cleanRel = relativeOrFull.trimStart('/')
        return "$cleanBase/$cleanRel"
    }
}

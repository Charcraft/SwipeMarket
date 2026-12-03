package com.upchiapas.swipemarket

import com.upchiapas.swipemarket.data.remote.api.ApiErrorMapper
import com.upchiapas.swipemarket.data.remote.api.ApiError
import com.upchiapas.swipemarket.model.product.Product
import com.upchiapas.swipemarket.util.Formatters
import com.upchiapas.swipemarket.util.HaversineUtil
import com.upchiapas.swipemarket.util.RecommendationEngine
import com.upchiapas.swipemarket.util.Validators
import org.junit.Assert.*
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Pruebas unitarias de lógica crítica (Sección 11.3 de las especificaciones):
 * - Validaciones de formularios
 * - Algoritmo de recomendación por puntos (rango [-5, 20], bonos y exploración 1/5)
 * - Distancia Haversine entre zonas (sin GPS)
 * - Formateadores MXN / iniciales / URLs
 * - Mapeo de errores a sealed class ApiError
 */
class SwipeMarketUnitTest {

    @Test
    fun validators_emailAndPasswordRules() {
        assertTrue(Validators.isValidEmail("cliente@swipemarket.mx"))
        assertFalse(Validators.isValidEmail("correo-invalido"))
        assertFalse(Validators.isValidEmail("sin@dominio"))
        assertTrue(Validators.isValidPassword("Segura123"))
        assertFalse(Validators.isValidPassword("1234567"))
        assertTrue(Validators.isValidPhone("961 123 4567"))
        assertFalse(Validators.isValidPhone("12345"))
        assertTrue(Validators.isValidPrice("210.50"))
        assertFalse(Validators.isValidPrice("0"))
        assertFalse(Validators.isValidPrice("-10"))
    }

    @Test
    fun recommendation_clampsPointsBetweenMinus5And20() {
        assertEquals(20, RecommendationEngine.clampPoints(19, RecommendationEngine.DELTA_DEAL_CONFIRMED))
        assertEquals(-5, RecommendationEngine.clampPoints(-5, RecommendationEngine.DELTA_DISLIKE))
        assertEquals(2, RecommendationEngine.clampPoints(0, RecommendationEngine.DELTA_LIKE))
        assertEquals(3, RecommendationEngine.clampPoints(0, RecommendationEngine.DELTA_START_CHAT))
    }

    @Test
    fun recommendation_scoresBonusesAndExploration() {
        fun sample(id: String, slug: String, zone: Int, rating: Double, tags: List<String> = emptyList()) = Product(
            id = id, sellerId = "s1", categoryId = 1, categoryName = slug, categorySlug = slug,
            title = "Prod $id", description = "Desc", priceMxn = 100.0, tags = tags, status = "approved",
            sellerName = "Vendedor", isSellerVerified = true, sellerRating = rating, sellerZoneId = zone,
        )

        val p = sample("1", "trastes", zone = 2, rating = 4.8, tags = listOf("barro"))
        val score = RecommendationEngine.scoreProduct(
            product = p,
            categoryPoints = mapOf("trastes" to 4),
            tagPoints = mapOf("barro" to 2),
            userZoneId = 2,
            isRecent48h = true,
        )
        // 4 (cat) + 2 (tag) + 2 (misma zona) + 1 (<48h) + 1 (rating >= 4.5) = 10
        assertEquals(10, score)

        // Regla de exploración: 1 de cada 5 tarjetas proviene de la categoría con menos puntos
        val items = listOf(
            sample("t1", "trastes", 2, 4.9),
            sample("t2", "trastes", 2, 4.8),
            sample("t3", "trastes", 2, 4.7),
            sample("t4", "trastes", 2, 4.6),
            sample("t5", "trastes", 2, 4.5),
            sample("c1", "comida", 3, 4.0),
        )
        val ranked = RecommendationEngine.rankWithExploration(
            products = items,
            categoryPoints = mapOf("trastes" to 10, "ropa" to 2, "comida" to -2),
            tagPoints = emptyMap(),
            userZoneId = 2,
            applyExploration = true,
        )
        assertEquals("comida", ranked[4].categorySlug)
    }

    @Test
    fun haversine_tuxtlaToSuchiapaDistanceIsRealistic() {
        val km = HaversineUtil.distanceKm(16.7528, -93.1152, 16.6152, -93.0908)
        assertTrue("Distancia esperada ~15.5 km, obtenida $km", km in 13.0..18.0)
        assertEquals("En tu zona (< 1 km)", HaversineUtil.formatDistance(0.4))
    }

    @Test
    fun formatters_mxnAndInitialsAndMediaUrl() {
        assertEquals("$1,250 MXN", Formatters.formatMxn(1250.0))
        assertEquals("DR", Formatters.initials("Don Ramiro"))
        assertEquals("Confirmado", Formatters.dealStatusLabel("confirmed"))
        assertEquals("En proceso", Formatters.dealStatusLabel("in_progress"))
        assertEquals(
            "https://swipemarket-api.vercel.app/media/abc",
            Formatters.resolveMediaUrl("https://swipemarket-api.vercel.app/", "/media/abc"),
        )
    }

    @Test
    fun apiErrorMapper_mapsNetworkAndTimeoutCleanly() {
        val net = ApiErrorMapper.fromException(IOException("sin red"))
        assertTrue(net is ApiError.Network)
        assertEquals("NETWORK_ERROR", net.code)

        val timeout = ApiErrorMapper.fromException(SocketTimeoutException("timeout"))
        assertTrue(timeout is ApiError.Timeout)
        assertEquals("TIMEOUT", timeout.code)
    }
}

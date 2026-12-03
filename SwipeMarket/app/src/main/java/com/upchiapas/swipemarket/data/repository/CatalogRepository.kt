package com.upchiapas.swipemarket.data.repository

import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.local.*
import com.upchiapas.swipemarket.data.local.dao.*
import com.upchiapas.swipemarket.data.local.entity.*
import com.upchiapas.swipemarket.data.remote.api.ApiErrorMapper
import com.upchiapas.swipemarket.data.remote.api.SwipeMarketApi
import com.upchiapas.swipemarket.data.remote.api.*
import com.upchiapas.swipemarket.data.remote.dto.common.*
import com.upchiapas.swipemarket.data.remote.dto.auth.*
import com.upchiapas.swipemarket.data.remote.dto.product.*
import com.upchiapas.swipemarket.data.remote.dto.seller.*
import com.upchiapas.swipemarket.data.remote.dto.chat.*
import com.upchiapas.swipemarket.data.remote.dto.deal.*
import com.upchiapas.swipemarket.data.remote.dto.admin.*
import com.upchiapas.swipemarket.data.remote.api.ApiResult
import com.upchiapas.swipemarket.model.product.Category
import com.upchiapas.swipemarket.model.auth.Zone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CatalogRepository(
    private val api: SwipeMarketApi,
    private val db: SwipeMarketDatabase,
) {
    private val fallbackZones = listOf(
        Zone(1, "Tuxtla Gutiérrez", "Chiapas", "Sureste", 16.7528, -93.1152),
        Zone(2, "Suchiapa (UP Chiapas)", "Chiapas", "Sureste", 16.6152, -93.0908),
        Zone(3, "Chiapa de Corzo", "Chiapas", "Sureste", 16.7072, -93.0161),
        Zone(4, "San Cristóbal de las Casas", "Chiapas", "Sureste", 16.7370, -92.6376),
        Zone(5, "Tapachula", "Chiapas", "Sureste", 14.9056, -92.2634),
        Zone(6, "Comitán de Domínguez", "Chiapas", "Sureste", 16.2517, -92.1342),
        Zone(7, "Ciudad del Carmen", "Campeche", "Sureste", 18.6414, -91.8295),
        Zone(8, "Campeche", "Campeche", "Sureste", 19.8301, -90.5349),
        Zone(9, "Mérida", "Yucatán", "Península", 20.9674, -89.5926),
        Zone(10, "Villahermosa", "Tabasco", "Sureste", 17.9895, -92.9475),
    )

    private val fallbackCategories = listOf(
        Category(1, "Ropa", "ropa", "Prendas locales y bordados artesanales", 0),
        Category(2, "Trastes", "trastes", "Ollas de barro, vajillas y cerámica", 0),
        Category(3, "Comida casera", "comida", "Platillos del día, antojitos y repostería", 0),
    )

    fun observeSearchHistory(): Flow<List<String>> =
        db.catalogDao().observeSearchHistory().map { list -> list.map { it.query } }

    suspend fun saveSearchQuery(query: String) = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length >= 2) {
            db.catalogDao().saveSearchQuery(SearchHistoryEntity(clean))
        }
    }

    suspend fun clearSearchHistory() = withContext(Dispatchers.IO) {
        db.catalogDao().clearSearchHistory()
    }

    suspend fun getZones(): ApiResult<List<Zone>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getZones()
            val list = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && !list.isNullOrEmpty()) {
                db.catalogDao().upsertZones(list.map { it.toEntity() })
                ApiResult.Success(list)
            } else {
                val cached = db.catalogDao().getZones().map { it.toModel() }
                ApiResult.Success(cached.ifEmpty { fallbackZones }, fromCache = true)
            }
        } catch (_: Exception) {
            val cached = db.catalogDao().getZones().map { it.toModel() }
            if (cached.isEmpty()) db.catalogDao().upsertZones(fallbackZones.map { it.toEntity() })
            ApiResult.Success(cached.ifEmpty { fallbackZones }, fromCache = true)
        }
    }

    suspend fun getCategories(): ApiResult<List<Category>> = withContext(Dispatchers.IO) {
        try {
            val res = api.getCategories()
            val list = res.body()?.data?.map { it.toModel() }
            if (res.isSuccessful && !list.isNullOrEmpty()) {
                db.catalogDao().upsertCategories(list.map { it.toEntity() })
                ApiResult.Success(list)
            } else {
                val cached = db.catalogDao().getCategories().map { it.toModel() }
                if (cached.isNotEmpty()) ApiResult.Success(cached, fromCache = true)
                else ApiResult.Error(ApiErrorMapper.fromResponse(res))
            }
        } catch (_: Exception) {
            val cached = db.catalogDao().getCategories().map { it.toModel() }
            if (cached.isEmpty()) db.catalogDao().upsertCategories(fallbackCategories.map { it.toEntity() })
            ApiResult.Success(cached.ifEmpty { fallbackCategories }, fromCache = true)
        }
    }
}

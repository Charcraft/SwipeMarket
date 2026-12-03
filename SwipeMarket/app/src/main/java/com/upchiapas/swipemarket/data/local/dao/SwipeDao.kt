package com.upchiapas.swipemarket.data.local.dao

import com.upchiapas.swipemarket.data.local.entity.*
import com.upchiapas.swipemarket.model.admin.*
import com.upchiapas.swipemarket.model.auth.*
import com.upchiapas.swipemarket.model.chat.*
import com.upchiapas.swipemarket.model.deal.*
import com.upchiapas.swipemarket.model.product.*
import com.upchiapas.swipemarket.model.seller.*
import com.upchiapas.swipemarket.model.sync.*
import com.upchiapas.swipemarket.data.remote.api.*
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SwipeDao {
    @Query("SELECT * FROM swipes")
    suspend fun getAll(): List<SwipeEntity>

    @Query("SELECT productId FROM swipes WHERE revisited = 0")
    suspend fun getSwipedProductIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SwipeEntity)

    @Query("UPDATE swipes SET revisited = 1 WHERE direction = 'dislike'")
    suspend fun markAllDislikesRevisited()

    @Query("DELETE FROM swipes WHERE productId = :productId AND direction = 'like'")
    suspend fun removeFavoriteSwipe(productId: String)

    @Query("SELECT * FROM user_preferences")
    suspend fun getPreferences(): List<UserPreferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPreference(pref: UserPreferenceEntity)

    @Query("DELETE FROM swipes")
    suspend fun clearSwipes()
}

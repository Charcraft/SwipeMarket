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
interface DealDao {
    @Query("SELECT * FROM deals ORDER BY createdAt DESC")
    fun observeDeals(): Flow<List<DealEntity>>

    @Query("SELECT * FROM deals ORDER BY createdAt DESC")
    suspend fun getDeals(): List<DealEntity>

    @Query("SELECT * FROM deals WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DealEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DealEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DealEntity)

    @Query("DELETE FROM deals")
    suspend fun clearAll()
}

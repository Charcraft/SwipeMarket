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
interface ProductDao {
    @Query("SELECT * FROM products WHERE status = 'approved' ORDER BY recommendationScore DESC, updatedAtMs DESC")
    fun observeApprovedProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE status = 'approved' ORDER BY recommendationScore DESC, updatedAtMs DESC")
    suspend fun getApprovedProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE sellerId = :sellerId ORDER BY updatedAtMs DESC")
    fun observeSellerProducts(sellerId: String): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE sellerId = :sellerId ORDER BY updatedAtMs DESC")
    suspend fun getSellerProducts(sellerId: String): List<ProductEntity>

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ProductEntity?

    @Query("SELECT * FROM products WHERE isFavorite = 1 AND status = 'approved' ORDER BY updatedAtMs DESC")
    fun observeFavorites(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE isFavorite = 1 AND status = 'approved' ORDER BY updatedAtMs DESC")
    suspend fun getFavorites(): List<ProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ProductEntity)

    @Query("UPDATE products SET isFavorite = :fav WHERE id = :productId")
    suspend fun setFavorite(productId: String, fav: Boolean)

    @Query("DELETE FROM products WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM products")
    suspend fun clearAll()
}

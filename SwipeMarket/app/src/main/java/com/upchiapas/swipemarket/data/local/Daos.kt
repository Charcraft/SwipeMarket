package com.upchiapas.swipemarket.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM user_profile LIMIT 1")
    fun observeCurrentUser(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile LIMIT 1")
    suspend fun getCurrentUser(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(user: UserProfileEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clear()
}

@Dao
interface CatalogDao {
    @Query("SELECT * FROM zones ORDER BY id ASC")
    fun observeZones(): Flow<List<ZoneEntity>>

    @Query("SELECT * FROM zones ORDER BY id ASC")
    suspend fun getZones(): List<ZoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertZones(items: List<ZoneEntity>)

    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY id ASC")
    suspend fun getCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCategories(items: List<CategoryEntity>)

    @Query("SELECT * FROM search_history ORDER BY searchedAtMs DESC LIMIT 8")
    fun observeSearchHistory(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSearchQuery(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearSearchHistory()
}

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

@Dao
interface ChatDao {
    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    fun observeConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations ORDER BY lastMessageAt DESC")
    suspend fun getConversations(): List<ConversationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(items: List<ConversationEntity>)

    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY serverId ASC, createdAtMs ASC")
    fun observeMessages(convId: String): Flow<List<MessageEntity>>

    @Query("SELECT COALESCE(MAX(serverId), 0) FROM messages WHERE conversationId = :convId AND serverId > 0")
    suspend fun getLastServerMessageId(convId: String): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(items: List<MessageEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(item: MessageEntity)

    @Query("DELETE FROM messages WHERE localKey = :localKey")
    suspend fun deleteMessageByKey(localKey: String)

    @Query("SELECT * FROM auto_reply WHERE sellerId = :sellerId LIMIT 1")
    suspend fun getAutoReply(sellerId: String): AutoReplyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAutoReply(item: AutoReplyEntity)

    @Query("DELETE FROM conversations")
    suspend fun clearConversations()

    @Query("DELETE FROM messages")
    suspend fun clearMessages()
}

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

@Dao
interface SyncQueueDao {
    @Query("SELECT * FROM pending_sync_queue ORDER BY createdAtMs ASC")
    suspend fun getAllPending(): List<PendingSyncEntity>

    @Query("SELECT COUNT(*) FROM pending_sync_queue")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM pending_sync_queue")
    suspend fun getPendingCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingSyncEntity)

    @Query("UPDATE pending_sync_queue SET retries = retries + 1, lastError = :err WHERE id = :id")
    suspend fun markRetry(id: String, err: String)

    @Query("DELETE FROM pending_sync_queue WHERE id = :id")
    suspend fun remove(id: String)

    @Query("DELETE FROM pending_sync_queue")
    suspend fun clearAll()
}

package com.upchiapas.swipemarket.data.local

import com.upchiapas.swipemarket.data.local.dao.*
import com.upchiapas.swipemarket.data.local.entity.*
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserProfileEntity::class,
        ZoneEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        SwipeEntity::class,
        UserPreferenceEntity::class,
        ConversationEntity::class,
        MessageEntity::class,
        DealEntity::class,
        AutoReplyEntity::class,
        SearchHistoryEntity::class,
        PendingSyncEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SwipeMarketDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun catalogDao(): CatalogDao
    abstract fun productDao(): ProductDao
    abstract fun swipeDao(): SwipeDao
    abstract fun chatDao(): ChatDao
    abstract fun dealDao(): DealDao
    abstract fun syncQueueDao(): SyncQueueDao

    companion object {
        @Volatile
        private var instance: SwipeMarketDatabase? = null

        fun getInstance(context: Context): SwipeMarketDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SwipeMarketDatabase::class.java,
                    "swipemarket_local.db",
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                    .also { instance = it }
            }
    }
}

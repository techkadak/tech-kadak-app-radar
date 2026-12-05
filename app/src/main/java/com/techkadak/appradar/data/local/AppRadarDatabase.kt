package com.techkadak.appradar.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.techkadak.appradar.data.model.*

@Database(
    entities = [
        AppEntry::class,
        DailyCollectionEntity::class,
        DownloadRecord::class,
        ReviewEntity::class,
        SearchHistoryEntity::class,
        SavedAppEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppRadarDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun dailyCollectionDao(): DailyCollectionDao
    abstract fun downloadDao(): DownloadDao
    abstract fun reviewDao(): ReviewDao
    abstract fun searchHistoryDao(): SearchHistoryDao
    abstract fun savedAppDao(): SavedAppDao

    companion object {
        @Volatile
        private var INSTANCE: AppRadarDatabase? = null

        fun getInstance(context: Context): AppRadarDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppRadarDatabase::class.java,
                    "techkadak_appradar.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}

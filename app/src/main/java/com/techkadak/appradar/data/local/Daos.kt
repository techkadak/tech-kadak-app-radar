package com.techkadak.appradar.data.local

import androidx.room.*
import com.techkadak.appradar.data.model.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM apps ORDER BY githubStars DESC")
    fun observeAll(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps ORDER BY githubStars DESC")
    suspend fun getAll(): List<AppEntry>

    @Query("SELECT * FROM apps WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AppEntry?

    @Query("SELECT * FROM apps WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<AppEntry?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<AppEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: AppEntry)

    @Query("DELETE FROM apps WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT COUNT(*) FROM apps")
    suspend fun count(): Int
}

@Dao
interface DailyCollectionDao {
    @Query("SELECT * FROM daily_collections ORDER BY date DESC")
    fun observeAll(): Flow<List<DailyCollectionEntity>>

    @Query("SELECT * FROM daily_collections ORDER BY date DESC LIMIT 1")
    suspend fun getLatest(): DailyCollectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DailyCollectionEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DailyCollectionEntity)
}

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY updatedAtEpochMs DESC")
    fun observeAll(): Flow<List<DownloadRecord>>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: DownloadRecord)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads")
    suspend fun clearAll()
}

@Dao
interface ReviewDao {
    @Query("SELECT * FROM reviews WHERE appId = :appId ORDER BY updatedAt DESC")
    fun observeForApp(appId: String): Flow<List<ReviewEntity>>

    @Query("SELECT * FROM reviews WHERE appId = :appId AND authorId = :authorId LIMIT 1")
    suspend fun getByAppAndAuthor(appId: String, authorId: String): ReviewEntity?

    @Query("SELECT * FROM reviews WHERE appId = :appId")
    suspend fun getForApp(appId: String): List<ReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(review: ReviewEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reviews: List<ReviewEntity>)

    @Query("UPDATE reviews SET helpfulCount = helpfulCount + 1 WHERE id = :id")
    suspend fun incrementHelpful(id: String)

    @Query("UPDATE reviews SET reported = 1 WHERE id = :id")
    suspend fun markReported(id: String)

    @Query("DELETE FROM reviews WHERE authorId = :authorId")
    suspend fun deleteByAuthor(authorId: String)
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY timestampMs DESC LIMIT 20")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}

@Dao
interface SavedAppDao {
    @Query("SELECT appId FROM saved_apps ORDER BY savedAtMs DESC")
    fun observeSavedIds(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(item: SavedAppEntity)

    @Query("DELETE FROM saved_apps WHERE appId = :appId")
    suspend fun remove(appId: String)

    @Query("DELETE FROM saved_apps")
    suspend fun clearAll()
}

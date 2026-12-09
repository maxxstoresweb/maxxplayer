package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.mplayer.pro.database.entities.DownloadEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {

    @Query("SELECT * FROM downloads WHERE platformId = :platformId ORDER BY createdAt DESC")
    fun observeForPlatform(platformId: String): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE itemId = :itemId LIMIT 1")
    suspend fun byItem(itemId: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(download: DownloadEntity)

    @Query("UPDATE downloads SET state = :state, downloadedBytes = :downloadedBytes, totalBytes = :totalBytes, updatedAt = :ts WHERE itemId = :itemId")
    suspend fun updateProgress(itemId: String, state: String, downloadedBytes: Long, totalBytes: Long, ts: Long = System.currentTimeMillis())

    @Query("DELETE FROM downloads WHERE itemId = :itemId")
    suspend fun delete(itemId: String)
}

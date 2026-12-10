package com.mplayer.pro.database.dao

import androidx.room.*
import com.mplayer.pro.database.entities.HistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entity: HistoryEntity)

    @Query("SELECT * FROM playback_history ORDER BY lastPlayed DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE id = :id LIMIT 1")
    suspend fun getHistoryById(id: String): HistoryEntity?

    @Query("""
        SELECT * FROM playback_history 
        WHERE id = :id 
           OR id = 'vod_' || :numericSuffix 
           OR id LIKE '%_' || :numericSuffix 
           OR id LIKE 'vod_s%_' || :numericSuffix
        ORDER BY lastPlayed DESC 
        LIMIT 1
    """)
    suspend fun findPlaybackHistory(id: String, numericSuffix: String): HistoryEntity?

    @Query("""
        SELECT * FROM playback_history 
        WHERE id IN (:ids) 
        ORDER BY lastPlayed DESC 
        LIMIT 1
    """)
    suspend fun findPlaybackHistoryByAnyId(ids: List<String>): HistoryEntity?

    @Query("""
        SELECT * FROM playback_history 
        WHERE LOWER(title) = LOWER(:title) 
           OR LOWER(title) LIKE '%' || LOWER(:title) || '%'
           OR LOWER(:title) LIKE '%' || LOWER(title) || '%'
        ORDER BY lastPlayed DESC 
        LIMIT 1
    """)
    suspend fun findPlaybackHistoryByTitle(title: String): HistoryEntity?

    @Query("DELETE FROM playback_history WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM playback_history WHERE id = :workId OR id LIKE :seriesPrefix")
    suspend fun deleteByWorkOrSeriesPrefix(workId: String, seriesPrefix: String)

    @Query("SELECT * FROM playback_history ORDER BY lastPlayed DESC")
    suspend fun getAllHistoryList(): List<HistoryEntity>

    @Query("UPDATE playback_history SET lastPlayed = :lastPlayed WHERE id = :id")
    suspend fun updateLastPlayed(id: String, lastPlayed: Long)
}

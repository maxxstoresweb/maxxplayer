package com.tvmaxx.pro.database.dao

import androidx.room.*
import com.tvmaxx.pro.database.entities.HistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHistory(entity: HistoryEntity)

    @Query("SELECT * FROM playback_history ORDER BY lastPlayed DESC")
    fun getAllHistory(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM playback_history WHERE id = :id LIMIT 1")
    suspend fun getHistoryById(id: String): HistoryEntity?

    @Query("DELETE FROM playback_history WHERE id = :id")
    suspend fun deleteById(id: String)
}

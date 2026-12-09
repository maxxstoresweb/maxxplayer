package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.mplayer.pro.database.entities.PerformanceReportEntity

@Dao
interface PerformanceReportDao {
    @Query("SELECT * FROM performance_reports WHERE synced = 0 ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getPendingReports(limit: Int): List<PerformanceReportEntity>
    
    @Query("SELECT COUNT(*) FROM performance_reports WHERE synced = 0")
    suspend fun getPendingCount(): Int
    
    @Insert
    suspend fun insert(report: PerformanceReportEntity): Long
    
    @Query("UPDATE performance_reports SET synced = 1 WHERE id IN (:ids)")
    suspend fun markAsSynced(ids: List<Long>)
    
    @Query("UPDATE performance_reports SET retry_count = retry_count + 1 WHERE id = :id")
    suspend fun incrementRetryCount(id: Long)
    
    @Query("DELETE FROM performance_reports WHERE timestamp < :olderThan")
    suspend fun deleteOldReports(olderThan: Long)
    
    @Query("DELETE FROM performance_reports WHERE id = :id")
    suspend fun deleteRaw(id: Long)

    @Query("DELETE FROM performance_reports WHERE id IN (SELECT id FROM performance_reports ORDER BY timestamp ASC LIMIT :count)")
    suspend fun deleteOldest(count: Int)
}

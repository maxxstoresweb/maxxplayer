package com.mplayer.pro.database.dao

import androidx.room.*
import com.mplayer.pro.database.entities.ErrorReportEntity

/**
 * Data Access Object for error reports.
 * Provides methods to insert, query, update, and delete error reports from local storage.
 */
@Dao
interface ErrorReportDao {
    
    /**
     * Insert an error report asynchronously.
     * @return The ID of the inserted error report
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(errorReport: ErrorReportEntity): Long
    
    /**
     * Insert an error report synchronously (blocking).
     * Used when the app is crashing and we need to save immediately.
     * @return The ID of the inserted error report
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insertSync(errorReport: ErrorReportEntity): Long
    
    /**
     * Get unsynced error reports ordered by timestamp (oldest first).
     * @param limit Maximum number of reports to retrieve
     * @return List of unsynced error reports
     */
    @Query("SELECT * FROM error_reports WHERE synced = 0 ORDER BY timestamp ASC LIMIT :limit")
    suspend fun getUnsyncedReports(limit: Int = 50): List<ErrorReportEntity>
    
    /**
     * Mark an error report as synced.
     * @param id The ID of the error report to mark as synced
     */
    @Query("UPDATE error_reports SET synced = 1 WHERE id = :id")
    suspend fun markAsSynced(id: Long)
    
    /**
     * Update the retry count for an error report.
     * @param id The ID of the error report
     * @param retryCount The new retry count
     */
    @Query("UPDATE error_reports SET retryCount = :retryCount WHERE id = :id")
    suspend fun updateRetryCount(id: Long, retryCount: Int)
    
    /**
     * Delete old synced error reports.
     * @param olderThan Timestamp threshold - reports older than this will be deleted
     */
    @Query("DELETE FROM error_reports WHERE synced = 1 AND timestamp < :olderThan")
    suspend fun deleteOldSyncedReports(olderThan: Long)
    
    /**
     * Get the count of unsynced error reports.
     * @return Number of unsynced reports
     */
    @Query("SELECT COUNT(*) FROM error_reports WHERE synced = 0")
    suspend fun getUnsyncedCount(): Int
    
    /**
     * Get an error report by ID (for testing).
     * @param id The ID of the error report
     * @return The error report or null if not found
     */
    @Query("SELECT * FROM error_reports WHERE id = :id")
    suspend fun getById(id: Long): ErrorReportEntity?
    
    @Query("DELETE FROM error_reports WHERE id = :id")
    suspend fun deleteById(id: Long)

    /**
     * Delete the oldest unsynced report to make room in the queue.
     */
    @Query("DELETE FROM error_reports WHERE id IN (SELECT id FROM error_reports WHERE synced = 0 ORDER BY timestamp ASC LIMIT 1)")
    suspend fun deleteOldestUnsynced()
}

package com.mplayer.pro.core.performance

import android.content.Context
import android.util.Log
import com.mplayer.pro.core.performance.models.PerformanceEvent
import com.mplayer.pro.core.performance.models.PerformanceReport
import com.mplayer.pro.core.performance.models.SessionStatistics
import com.mplayer.pro.database.dao.PerformanceReportDao
import com.mplayer.pro.database.entities.PerformanceReportEntity
import kotlinx.coroutines.*
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance

/**
 * Manages local storage and batching of performance reports.
 */
class PerformanceReportQueue(
    private val context: Context,
    override val di: DI
) : DIAware {
    
    private val dao: PerformanceReportDao by di.instance()
    private val serializer = PerformanceReportSerializer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    companion object {
        private const val TAG = "PerformanceReportQueue"
    }
    
    // Queue management
    fun enqueue(event: PerformanceEvent) {
        scope.launch {
            try {
                // Check storage limits before inserting
                enforceStorageLimit()
                
                // Serialize event
                val eventsJson = serializer.serializeEvents(listOf(event))
                val statsJson = serializer.serializeStatistics(SessionStatistics())
                
                // Create entity
                val entity = PerformanceReportEntity(
                    eventsJson = eventsJson,
                    sessionStatsJson = statsJson,
                    modelo = android.os.Build.MODEL,
                    appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown",
                    deviceId = null,
                    timestamp = System.currentTimeMillis(),
                    sessionDurationMs = 0
                )
                
                // Store in database
                dao.insert(entity)
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enqueue event", e)
            }
        }
    }
    
    fun enqueueBatch(events: List<PerformanceEvent>) {
        scope.launch {
            try {
                enforceStorageLimit()
                
                val eventsJson = serializer.serializeEvents(events)
                val statsJson = serializer.serializeStatistics(SessionStatistics())
                
                val entity = PerformanceReportEntity(
                    eventsJson = eventsJson,
                    sessionStatsJson = statsJson,
                    modelo = android.os.Build.MODEL,
                    appVersion = context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "unknown",
                    deviceId = null,
                    timestamp = System.currentTimeMillis(),
                    sessionDurationMs = 0
                )
                
                dao.insert(entity)
                
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enqueue batch", e)
            }
        }
    }
    
    // Retrieval
    suspend fun getPendingReports(limit: Int = 100): List<PerformanceReportEntity> {
        return try {
            dao.getPendingReports(limit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get pending reports", e)
            emptyList()
        }
    }
    
    suspend fun getReportCount(): Int {
        return try {
            dao.getPendingCount()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to get report count", e)
            0
        }
    }
    
    // Sync management
    suspend fun markAsSynced(reportIds: List<Long>) {
        try {
            dao.markAsSynced(reportIds)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to mark as synced", e)
        }
    }
    
    suspend fun incrementRetryCount(reportId: Long) {
        try {
            dao.incrementRetryCount(reportId)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to increment retry count", e)
        }
    }
    
    suspend fun deleteOldReports(olderThanMs: Long) {
        try {
            dao.deleteOldReports(olderThanMs)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete old reports", e)
        }
    }
    
    // Storage limits
    suspend fun enforceStorageLimit(maxReports: Int = 1000) {
        try {
            val count = dao.getPendingCount()
            if (count > maxReports) {
                val toDelete = count - maxReports
                dao.deleteOldest(toDelete)
                Log.w(TAG, "Deleted $toDelete old reports to enforce storage limit")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enforce storage limit", e)
        }
    }
}

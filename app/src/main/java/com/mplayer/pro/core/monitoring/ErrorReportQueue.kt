package com.mplayer.pro.core.monitoring

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.mplayer.pro.core.monitoring.models.ErrorReport
import com.mplayer.pro.database.dao.ErrorReportDao
import com.mplayer.pro.database.entities.ErrorReportEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance
import java.io.File

/**
 * Queue for storing error reports locally before they are synced to the backend.
 * Handles both async and sync storage, with fallback to file cache if database fails.
 */
class ErrorReportQueue(
    private val context: Context,
    override val di: DI
) : DIAware {
    
    private val errorDao: ErrorReportDao by instance()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val gson = Gson()
    
    /**
     * Enqueue an error report asynchronously.
     * This is the preferred method for non-critical errors.
     * 
     * @param errorReport The error report to store
     */
    fun enqueue(errorReport: ErrorReport) {
        scope.launch {
            try {
                // Check queue size and remove oldest if necessary
                val queueSize = errorDao.getUnsyncedCount()
                if (queueSize >= MAX_QUEUE_SIZE) {
                    Log.w(TAG, "Queue size limit reached ($MAX_QUEUE_SIZE), removing oldest error")
                    errorDao.deleteOldestUnsynced()
                }
                
                // Insert error report
                val entity = errorReport.toEntity()
                errorDao.insert(entity)
                Log.d(TAG, "Error report enqueued successfully (async)")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to enqueue error report to database", e)
                // Fallback to cache file
                saveToCacheFile(errorReport)
            }
        }
    }
    
    /**
     * Enqueue an error report synchronously (blocking).
     * Used when the app is crashing and we need to save immediately.
     * 
     * @param errorReport The error report to store
     */
    fun enqueueSync(errorReport: ErrorReport) {
        try {
            // Check queue size (synchronous using runBlocking for sync crash reporting)
            val queueSize = kotlinx.coroutines.runBlocking { errorDao.getUnsyncedCount() }
            if (queueSize >= MAX_QUEUE_SIZE) {
                Log.w(TAG, "Queue size limit reached ($MAX_QUEUE_SIZE), removing oldest error")
                kotlinx.coroutines.runBlocking { errorDao.deleteOldestUnsynced() }
            }
            
            // Insert error report synchronously
            val entity = errorReport.toEntity()
            errorDao.insertSync(entity)
            Log.d(TAG, "Error report enqueued successfully (sync)")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to enqueue error report to database (sync)", e)
            // Fallback to cache file
            saveToCacheFile(errorReport)
        }
    }
    
    /**
     * Save error report to cache file as fallback when database fails.
     * This ensures we don't lose error reports even in extreme conditions.
     */
    private fun saveToCacheFile(errorReport: ErrorReport) {
        try {
            val cacheDir = context.cacheDir
            val errorFile = File(cacheDir, "error_${System.currentTimeMillis()}.json")
            
            val json = gson.toJson(errorReport)
            errorFile.writeText(json)
            
            Log.d(TAG, "Error report saved to cache file: ${errorFile.name}")
        } catch (e: Exception) {
            // Silent failure - we can't do anything more
            Log.e(TAG, "Failed to save error report to cache file", e)
        }
    }
    
    /**
     * Convert ErrorReport domain model to ErrorReportEntity for database storage.
     */
    private fun ErrorReport.toEntity(): ErrorReportEntity {
        val contextJson = gson.toJson(mapOf(
            "screenName" to context.screenName,
            "userAction" to context.userAction,
            "timestamp" to context.timestamp,
            "memoryUsage" to context.memoryUsage,
            "cpuUsage" to context.cpuUsage,
            "threadName" to context.threadName,
            "coroutineContext" to context.coroutineContext
        ))
        
        return ErrorReportEntity(
            id = id,
            severity = severity.name,
            type = type.name,
            stackTrace = stackTrace,
            modelo = modelo,
            appVersion = appVersion,
            deviceId = deviceId,
            context = contextJson,
            timestamp = timestamp,
            synced = synced,
            retryCount = retryCount
        )
    }
    
    companion object {
        private const val TAG = "ErrorReportQueue"
        private const val MAX_QUEUE_SIZE = 1000
    }
}

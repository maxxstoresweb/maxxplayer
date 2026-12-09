package com.mplayer.pro.services

import android.content.Context
import android.util.Log
import androidx.work.*
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.database.dao.ErrorReportDao
import com.mplayer.pro.network.api.toApiModel
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance
import java.util.concurrent.TimeUnit

/**
 * WorkManager worker that syncs error reports from local database to backend.
 * 
 * This worker:
 * - Fetches unsynced errors from the local database (limit 50 per batch)
 * - Attempts to send each error to the backend API
 * - Marks errors as synced on success
 * - Increments retry count on failure
 * - Resets retry count after MAX_RETRIES for next periodic sync
 * - Cleans up old synced errors (older than 7 days)
 * 
 * The worker is scheduled to run periodically every 15 minutes with network constraints.
 * It uses exponential backoff for retries on failure.
 */
class ErrorReportSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), DIAware {
    
    override val di: DI by lazy { (applicationContext as MaxxApplication).di }
    private val repository: MaxxControlRepository by instance()
    private val errorDao: ErrorReportDao by instance()
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting error report sync...")

            // --- MAXX PRO SECURITY CHECK ---
            val token = com.mplayer.pro.core.utils.SessionManager.getToken()
            if (token.isNullOrEmpty()) {
                Log.w(TAG, "⚠️ Sincronização cancelada: mc_token ausente ou expirado.")
                return@withContext Result.failure()
            }
            
            // Fetch unsynced reports (limit 50 per batch)
            val unsyncedReports = errorDao.getUnsyncedReports(limit = 50)
            
            if (unsyncedReports.isEmpty()) {
                Log.d(TAG, "No unsynced reports found")
                return@withContext Result.success()
            }
            
            Log.d(TAG, "Found ${unsyncedReports.size} unsynced reports")
            
            var successCount = 0
            var failCount = 0
            var stopBatch = false
            
            // Attempt to sync each report
            for (report in unsyncedReports) {
                if (stopBatch) break
                
                try {
                    Log.d(TAG, "Syncing report ${report.id}...")
                    
                    val response = repository.reportBug(report.toApiModel())
                    
                    if (response.isSuccessful) {
                        errorDao.markAsSynced(report.id)
                        successCount++
                        Log.d(TAG, "Report ${report.id} synced successfully")
                    } else {
                        val code = response.code()
                        Log.w(TAG, "Failed to sync report ${report.id}: $code")
                        
                        when (code) {
                            401 -> {
                                Log.e(TAG, "⛔ Erro 401: Token inválido. Abortando batch.")
                                stopBatch = true
                            }
                            429 -> {
                                Log.e(TAG, "⏳ Erro 429: Rate limit atingido. Abortando batch para backoff.")
                                stopBatch = true
                            }
                            else -> handleFailure(report)
                        }
                        failCount++
                    }
                } catch (e: Exception) {
                    handleFailure(report)
                    failCount++
                    Log.e(TAG, "Exception syncing report ${report.id}", e)
                }
            }
            
            Log.i(TAG, "Sync completed: $successCount succeeded, $failCount failed")
            
            // Clean up old synced reports (older than 7 days)
            val sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
            errorDao.deleteOldSyncedReports(sevenDaysAgo)
            
            return@withContext if (!stopBatch && failCount == 0) {
                Result.success()
            } else {
                Result.retry()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "Error during sync", e)
            return@withContext Result.retry()
        }
    }
    
    /**
     * Handle sync failure by incrementing retry count.
     * After MAX_RETRIES (3), DELETE the report to prevent blocking.
     */
    private suspend fun handleFailure(report: com.mplayer.pro.database.entities.ErrorReportEntity) {
        val newRetryCount = report.retryCount + 1
        
        if (newRetryCount >= 3) { // Reduzido para 3 tentativas
            errorDao.deleteById(report.id)
            Log.w(TAG, "🗑️ Report ${report.id} atingiu limite de erros e foi excluído.")
        } else {
            errorDao.updateRetryCount(report.id, newRetryCount)
            Log.d(TAG, "Report ${report.id} retry count: $newRetryCount")
        }
    }
    
    companion object {
        private const val TAG = "ErrorReportSyncWorker"
        private const val MAX_RETRIES = 5
        private const val WORK_NAME = "error_report_sync"
        
        /**
         * Schedule periodic sync of error reports.
         * 
         * This method sets up a periodic work request that runs every 15 minutes
         * with the following constraints:
         * - Network must be connected
         * - Exponential backoff on retry
         * 
         * The work is scheduled with KEEP policy, meaning if it's already scheduled,
         * it won't be rescheduled.
         * 
         * @param context Android context
         */
        fun schedulePeriodicSync(context: Context) {
            Log.d(TAG, "Scheduling periodic error report sync...")
            
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val syncRequest = PeriodicWorkRequestBuilder<ErrorReportSyncWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS
                )
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                syncRequest
            )
            
            Log.i(TAG, "Periodic error report sync scheduled (every 15 minutes)")
        }
    }
}

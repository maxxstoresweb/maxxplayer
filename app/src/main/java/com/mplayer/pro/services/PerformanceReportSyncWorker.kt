package com.mplayer.pro.services

import android.content.Context
import android.util.Log
import androidx.work.*
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.performance.PerformanceReportParser
import com.mplayer.pro.core.performance.models.toErrorReportRequest
import com.mplayer.pro.database.dao.PerformanceReportDao
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.instance
import java.util.concurrent.TimeUnit

/**
 * Worker que sincroniza relatórios de performance com o backend.
 * Converte PerformanceReport para ErrorReportRequest e envia via API.
 */
class PerformanceReportSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params), DIAware {
    
    override val di: DI by lazy { (applicationContext as MaxxApplication).di }
    
    private val dao: PerformanceReportDao by instance()
    private val repository: MaxxControlRepository by instance()
    private val parser = PerformanceReportParser()
    
    companion object {
        private const val TAG = "PerformanceReportSyncWorker"
        private const val MAX_REPORTS_PER_BATCH = 100
        private const val MAX_RETRIES = 5
        private const val WORK_NAME = "performance_report_sync"
        
        /**
         * Schedule periodic sync of performance reports.
         * Runs every 5 minutes with network constraints.
         */
        fun schedulePeriodicSync(context: Context, intervalMinutes: Long = 5) {
            Log.d(TAG, "Scheduling periodic performance report sync...")
            
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val syncRequest = PeriodicWorkRequestBuilder<PerformanceReportSyncWorker>(
                intervalMinutes, TimeUnit.MINUTES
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
            
            Log.i(TAG, "Periodic performance report sync scheduled (every $intervalMinutes minutes)")
        }
    }
    
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Starting performance report sync...")
            
            // --- MAXX PRO SECURITY CHECK ---
            val token = com.mplayer.pro.core.utils.SessionManager.getToken()
            if (token.isNullOrEmpty()) {
                Log.w(TAG, "⚠️ Sincronização cancelada: mc_token ausente ou expirado.")
                return@withContext Result.failure() // Para de tentar até o próximo login/boot
            }
            
            val reports = dao.getPendingReports(MAX_REPORTS_PER_BATCH)
            if (reports.isEmpty()) {
                Log.d(TAG, "No pending reports")
                return@withContext Result.success()
            }
            
            Log.d(TAG, "Found ${reports.size} pending reports")
            
            var successCount = 0
            var failCount = 0
            var stopBatch = false
            
            // Attempt to sync each report
            for (entity in reports) {
                if (stopBatch) break
                
                try {
                    Log.d(TAG, "Syncing report ${entity.id}...")
                    
                    val report = parser.parseFromEntity(entity)
                    val apiRequest = report.toErrorReportRequest()
                    val response = repository.reportBug(apiRequest)
                    
                    if (response.isSuccessful) {
                        dao.markAsSynced(listOf(entity.id))
                        successCount++
                        Log.d(TAG, "✅ Report ${entity.id} synced successfully")
                    } else {
                        val code = response.code()
                        Log.w(TAG, "❌ Failed to sync report ${entity.id}: $code")
                        
                        when (code) {
                            401 -> {
                                Log.e(TAG, "⛔ Erro 401: Token inválido. Abortando batch.")
                                stopBatch = true
                            }
                            429 -> {
                                Log.e(TAG, "⏳ Erro 429: Rate limit atingido. Abortando batch para backoff.")
                                stopBatch = true
                            }
                            else -> handleFailure(entity)
                        }
                        failCount++
                    }
                } catch (e: Exception) {
                    handleFailure(entity)
                    failCount++
                    Log.e(TAG, "❌ Exception syncing report ${entity.id}", e)
                }
            }
            
            Log.i(TAG, "Sync completed: $successCount succeeded, $failCount failed")
            
            // Clean up old synced reports (older than 7 days)
            val sevenDaysAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000)
            dao.deleteOldReports(sevenDaysAgo)
            
            return@withContext if (stopBatch && failCount > 0) {
                // Se parou por 401 ou 429, não faz sentido tentar de novo imediatamente
                Result.failure()
            } else if (failCount == 0) {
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
    private suspend fun handleFailure(entity: com.mplayer.pro.database.entities.PerformanceReportEntity) {
        val newRetryCount = entity.retryCount + 1
        
        if (newRetryCount >= 3) { // Reduzido para 3 tentativas
            dao.deleteRaw(entity.id)
            Log.w(TAG, "🗑️ Report ${entity.id} atingiu limite de erros e foi excluído.")
        } else {
            dao.incrementRetryCount(entity.id)
            Log.d(TAG, "Report ${entity.id} retry count: $newRetryCount")
        }
    }
}

package com.mplayer.pro.services

import android.content.Context
import android.util.Log
import androidx.work.*
import com.mplayer.pro.network.repository.MaxxControlRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Worker para sincronização periódica e sob demanda de apps instalados
 * Usa WorkManager para garantir execução confiável em background
 */
class AppSyncWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        private const val TAG = "AppSyncWorker"
        private const val WORK_NAME = "app_sync_periodic"
        private const val WORK_NAME_IMMEDIATE = "app_sync_immediate"

        /**
         * Agenda sincronização periódica (1 hora)
         */
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<AppSyncWorker>(
                repeatInterval = 1,
                repeatIntervalTimeUnit = TimeUnit.HOURS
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
                workRequest
            )

            Log.d(TAG, "Sincronização periódica agendada (1 hora)")
        }

        /**
         * Agenda sincronização imediata com delay configurável
         */
        fun scheduleImmediate(context: Context, delaySeconds: Long = 5) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val workRequest = OneTimeWorkRequestBuilder<AppSyncWorker>()
                .setConstraints(constraints)
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)

            Log.d(TAG, "Sincronização imediata agendada (delay: ${delaySeconds}s)")
        }
    }

    /**
     * Executa sincronização de apps (DESATIVADO por solicitação do usuário)
     */
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        Log.d(TAG, "Sincronização de apps desativada por política do usuário.")
        Result.success()
    }
}

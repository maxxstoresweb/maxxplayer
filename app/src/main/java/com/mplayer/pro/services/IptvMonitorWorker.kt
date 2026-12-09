package com.mplayer.pro.services

import android.content.Context
import android.util.Log
import androidx.work.*
import com.mplayer.pro.core.utils.DeviceUtils
import com.mplayer.pro.network.repository.IptvRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kodein.di.DI
import org.kodein.di.DIAware
import org.kodein.di.android.closestDI
import org.kodein.di.instance
import java.util.concurrent.TimeUnit

/**
 * Worker para monitoramento periódico de streaming IPTV
 * 
 * Executa a cada 30 segundos durante reprodução de stream
 * Coleta e envia métricas:
 * - Servidor atual
 * - Ping
 * - Qualidade da conexão
 * - Status do stream
 * 
 * Usa WorkManager para execução em background confiável
 */
class IptvMonitorWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams), DIAware {

    override val di: DI by closestDI(appContext)
    
    private val iptvRepository: IptvRepository by instance()
    private val serverTestService: ServerTestService by instance()

    companion object {
        private const val TAG = "IptvMonitorWorker"
        const val WORK_NAME = "iptv_monitor_work"
        
        // Input data keys
        const val KEY_SERVER_URL = "server_url"
        const val KEY_BUFFER_HEALTH = "buffer_health"
        const val KEY_STREAM_STATUS = "stream_status"
        
        /**
         * Inicia monitoramento periódico
         * Deve ser chamado quando player inicia reprodução
         * 
         * @param context Context da aplicação
         * @param serverUrl URL do servidor atual
         */
        fun startMonitoring(context: Context, serverUrl: String) {
            Log.d(TAG, "Iniciando monitoramento IPTV para servidor: $serverUrl")
            
            val inputData = Data.Builder()
                .putString(KEY_SERVER_URL, serverUrl)
                .putInt(KEY_BUFFER_HEALTH, 100) // Inicial
                .putString(KEY_STREAM_STATUS, "playing")
                .build()
            
            val monitorRequest = PeriodicWorkRequestBuilder<IptvMonitorWorker>(
                30, TimeUnit.SECONDS // A cada 30 segundos
            )
                .setInputData(inputData)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(
                    BackoffPolicy.LINEAR,
                    10, TimeUnit.SECONDS
                )
                .build()
            
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP, // Não duplicar se já existe
                monitorRequest
            )
            
            Log.d(TAG, "✅ Monitoramento IPTV iniciado")
        }
        
        /**
         * Para monitoramento periódico
         * Deve ser chamado quando player para reprodução
         * 
         * @param context Context da aplicação
         */
        fun stopMonitoring(context: Context) {
            Log.d(TAG, "Parando monitoramento IPTV")
            
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            
            Log.d(TAG, "✅ Monitoramento IPTV parado")
        }
        
        /**
         * Atualiza dados do monitoramento
         * Usado para atualizar buffer health e stream status
         * 
         * @param context Context da aplicação
         * @param bufferHealth Saúde do buffer (0-100)
         * @param streamStatus Status do stream ("playing", "buffering", "error", "stopped")
         */
        fun updateMetrics(
            context: Context,
            bufferHealth: Int,
            streamStatus: String
        ) {
            val inputData = Data.Builder()
                .putInt(KEY_BUFFER_HEALTH, bufferHealth)
                .putString(KEY_STREAM_STATUS, streamStatus)
                .build()
            
            // Atualizar work existente com novos dados
            val updateRequest = OneTimeWorkRequestBuilder<IptvMonitorWorker>()
                .setInputData(inputData)
                .build()
            
            WorkManager.getInstance(context).enqueue(updateRequest)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            Log.d(TAG, "Executando monitoramento IPTV...")
            
            // Obter dados de entrada
            val serverUrl = inputData.getString(KEY_SERVER_URL)
            val bufferHealth = inputData.getInt(KEY_BUFFER_HEALTH, 100)
            val streamStatus = inputData.getString(KEY_STREAM_STATUS) ?: "playing"
            
            if (serverUrl.isNullOrEmpty()) {
                Log.e(TAG, "❌ URL do servidor não fornecida")
                return@withContext Result.failure()
            }
            
            // Obter MAC address do dispositivo
            val macAddress = DeviceUtils.getMacAddress(applicationContext)
            
            if (macAddress.isEmpty()) {
                Log.e(TAG, "❌ MAC address não disponível")
                return@withContext Result.failure()
            }
            
            // Testar ping do servidor atual
            val testResult = serverTestService.testServer(serverUrl)
            
            if (!testResult.success) {
                Log.w(TAG, "⚠️ Servidor não respondeu ao teste: ${testResult.error}")
                // Continuar mesmo assim para reportar o problema
            }
            
            val ping = testResult.ping
            
            // Calcular qualidade baseado em ping e buffer health
            val quality = serverTestService.calculateQuality(ping, bufferHealth)
            
            Log.d(TAG, "Métricas coletadas:")
            Log.d(TAG, "  - Servidor: $serverUrl")
            Log.d(TAG, "  - Ping: ${ping}ms")
            Log.d(TAG, "  - Buffer Health: $bufferHealth%")
            Log.d(TAG, "  - Qualidade: $quality")
            Log.d(TAG, "  - Status: $streamStatus")
            
            // Enviar métricas para o backend
            val success = iptvRepository.sendMetrics(
                macAddress = macAddress,
                server = serverUrl,
                ping = ping,
                quality = quality,
                streamStatus = streamStatus
            )
            
            if (success) {
                Log.d(TAG, "✅ Métricas enviadas com sucesso")
                Result.success()
            } else {
                Log.e(TAG, "❌ Falha ao enviar métricas")
                Result.retry()
            }
            
        } catch (e: Exception) {
            Log.e(TAG, "❌ Erro ao executar monitoramento", e)
            Result.retry()
        }
    }
}

/**
 * Extension functions para facilitar uso do IptvMonitorWorker
 */

/**
 * Inicia monitoramento IPTV
 * Deve ser chamado quando player inicia
 */
fun Context.startIptvMonitoring(serverUrl: String) {
    IptvMonitorWorker.startMonitoring(this, serverUrl)
}

/**
 * Para monitoramento IPTV
 * Deve ser chamado quando player para
 */
fun Context.stopIptvMonitoring() {
    IptvMonitorWorker.stopMonitoring(this)
}

/**
 * Atualiza métricas do monitoramento IPTV
 * Deve ser chamado quando buffer health ou stream status mudam
 */
fun Context.updateIptvMetrics(bufferHealth: Int, streamStatus: String) {
    IptvMonitorWorker.updateMetrics(this, bufferHealth, streamStatus)
}

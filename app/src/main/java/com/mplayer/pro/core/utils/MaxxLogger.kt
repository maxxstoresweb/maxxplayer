package com.mplayer.pro.core.utils

import android.content.Context
import android.os.Build
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.network.api.MaxxBugRequest
import com.mplayer.pro.network.api.MaxxLogRequest
import com.mplayer.pro.core.utils.DeviceUtils
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Inteligência de Telemetria do Maxx PRO.
 * Grava e envia logs para o Painel de forma eficiente:
 * - Ações comuns (Navegação/Cliques) são emalotadas (batch) para não usar banda.
 * - Erros graves (Crashes/404/NullPointers) são notificados quase na hora.
 */
object MaxxLogger {
    private const val TAG = "MaxxLogger"
    private const val LOGS_FILE_NAME = "maxx_smart_logs.json"
    private const val MAX_LOGS_BATCH_SIZE = 30 // Quantidade limite antes de disparar o pacote

    private val logQueue = mutableListOf<MaxxLogRequest>()
    private val scope = CoroutineScope(Dispatchers.IO)
    private val gson = Gson()
    
    // Configs do Aparelho
    private val deviceModel = "${Build.BRAND} ${Build.MODEL}"

    /**
     * Registra ações do usuário (Linha por linha). Guardado em memória até o lote fechar.
     */
    fun logEvent(tag: String, message: String, type: String = "sistema") {
        Log.d("MAXX_$tag", message)
        
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        val logRequest = MaxxLogRequest(
            tipo = type,
            descricao = "[$tag] $message | MAC: ${DeviceUtils.getMacAddress()}",
            data = timestamp
        )
        
        synchronized(logQueue) {
            logQueue.add(logRequest)
        }
        
        if (logQueue.size >= MAX_LOGS_BATCH_SIZE) {
            flushLogs()
        }
    }

    /**
     * Erros críticos - Tratam a Exception e enviam imediatamente pro painel (Bug Reporter)
     */
    fun logError(tag: String, message: String, error: Throwable? = null) {
        val errorMsg = error?.message ?: "Unknown Error"
        Log.e("MAXX_$tag", "$message -> $errorMsg", error)
        
        // Dispara de forma assíncrona o log Imediato!
        scope.launch {
            try {
                val token = SessionManager.getToken()
                if (!token.isNullOrEmpty()) {
                    val fallbackMac = DeviceUtils.getMacAddress()
                    
                    val stackTraceString = if (error != null) {
                        cleanStackTrace(error)
                    } else {
                        "No StackTrace"
                    }
                    
                    val bugReq = MaxxBugRequest(
                        stack_trace = stackTraceString,
                        descricao = "[$tag] $message | MAC: $fallbackMac",
                        modelo = deviceModel,
                        app_version = com.mplayer.pro.BuildConfig.VERSION_NAME
                    )
                    
                    val response = RetrofitClient.maxxControlApi.reportBug("Bearer $token", bugReq)
                    if (response.isSuccessful) {
                        Log.d(TAG, "🔥 Smart Error Report enviado com sucesso: [$tag]")
                    } else {
                        Log.e(TAG, "❌ Falha ao enviar Error Report: ${response.code()}")
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "❌ Exceção ao tentar enviar Bug Report: ${e.message}")
            }
        }
        
        // Também registra no fluxo contínuo
        logEvent(tag, "ERRO CRÍTICO: $message -> $errorMsg", "erro")
    }

    /**
     * Limpa a "sujeira" do Android/Java no StackTrace, deixando apenas as linhas do `com.mplayer.pro`
     * Ajuda o painel a ficar muito mais limpo e legível.
     */
    private fun cleanStackTrace(error: Throwable): String {
        val rawStack = Log.getStackTraceString(error)
        val splitLines = rawStack.split("\n")
        
        val importantLines = splitLines.filter { it.contains("com.mplayer.pro") || it.contains("Exception") }
        
        return if (importantLines.isNotEmpty()) {
            importantLines.joinToString("\n")
        } else {
            rawStack.take(1000) // Se for erro profundo do Android nativo, pega o começo
        }
    }

    /**
     * Despeja e envia o lote de eventos normais salvos no cache.
     */
    fun flushLogs() {
        val logsToSend = mutableListOf<MaxxLogRequest>()
        synchronized(logQueue) {
            if (logQueue.isEmpty()) return
            logsToSend.addAll(logQueue)
            logQueue.clear()
        }

        scope.launch {
            val token = SessionManager.getToken()
            if (!token.isNullOrEmpty()) {
                // A API original de sendLog pega 1 body (MaxxLogRequest).
                // Para mandar agrupado, precisaríamos que o painel aceitasse um List<MaxxLogRequest>.
                // Se a API for única por objeto, faremos loop. No longo prazo, o painel deveria receber a lista massiva.
                
                logsToSend.forEach { request ->
                    try {
                        RetrofitClient.maxxControlApi.sendLog("Bearer $token", request)
                    } catch (e: Exception) {
                        Log.w(TAG, "Falha temporária ao enviar log em lote. (MAC off ou painel lento)")
                    }
                }
                Log.d(TAG, "📡 Enviado lote de ${logsToSend.size} rastros (Eventos normais).")
            }
        }
    }
}

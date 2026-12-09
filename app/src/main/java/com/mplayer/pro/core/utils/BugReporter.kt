package com.mplayer.pro.core.utils

import android.content.Context
import org.kodein.di.direct
import org.kodein.di.instance
import com.mplayer.pro.MaxxApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Sentinela Global de Erros — MAXX PLAYERS
 * 
 * Captura crashes automaticamente e envia para o MaxxControl X.
 * Também permite envio manual de erros de rede/lógica.
 */
object BugReporter {
    private var isInitialized = false
    private lateinit var appContext: Context

    fun init(context: Context) {
        if (isInitialized) return
        appContext = context
        isInitialized = true

        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            reportCrash(throwable)
            Thread.sleep(2000) // Aguarda envio antes de crashar
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    private fun reportCrash(throwable: Throwable) {
        val sw = StringWriter()
        throwable.printStackTrace(PrintWriter(sw))
        val stackTrace = sw.toString()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = (MaxxApplication.instance).di.direct.instance<com.mplayer.pro.network.repository.MaxxControlRepository>()
                // Enviar para MaxxControl X (backend real)
                repository.reportBug(
                    stackTrace = stackTrace,
                    descricao = "CRASH FATAL: ${throwable.message ?: "Erro desconhecido"}"
                )
                // Log do crash
                repository.sendLog("erro", "App crashou: ${throwable.message}")
            } catch (e: Exception) {
                // Fallback silencioso - não pode crashar dentro do crash handler
            }
        }
    }

    /**
     * Enviar erros manuais sem crashar o app.
     * Usar em catch blocks de chamadas de API, player, etc.
     */
    fun logError(tag: String, message: String, throwable: Throwable? = null) {
        val errorDetail = if (throwable != null) {
            val sw = StringWriter()
            throwable.printStackTrace(PrintWriter(sw))
            "$tag: $message\nStacktrace:\n$sw"
        } else {
            "$tag: $message"
        }

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = (MaxxApplication.instance).di.direct.instance<com.mplayer.pro.network.repository.MaxxControlRepository>()
                repository.reportBug(
                    stackTrace = errorDetail,
                    descricao = "$tag: $message"
                )
                repository.sendLog("erro", "$tag: $message")
            } catch (e: Exception) {
                // Silencioso
            }
        }
    }

    /**
     * Enviar log genérico para o painel (login, player, api, sistema).
     */
    fun logEvent(tipo: String, descricao: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = (MaxxApplication.instance).di.direct.instance<com.mplayer.pro.network.repository.MaxxControlRepository>()
                repository.sendLog(tipo, descricao)
            } catch (e: Exception) {
                // Silencioso
            }
        }
    }
}

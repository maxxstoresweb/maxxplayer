package com.mplayer.pro.core.utils

import android.util.Log
import kotlin.system.exitProcess

/**
 * Global Crash Reporter (Smart Telemetry)
 * Captura qualquer fechamento abrupto (Crash) do aplicativo na JVM,
 * filtra o rastreio do erro e envia via MaxxLogger (Painel MaxxControl)
 * antes que o sistema operacional derrube o processo final.
 */
class GlobalExceptionHandler(
    private val defaultHandler: Thread.UncaughtExceptionHandler?
) : Thread.UncaughtExceptionHandler {

    override fun uncaughtException(thread: Thread, exception: Throwable) {
        Log.e("MaxxCrash", "FATAL CRASH na Thread: ${thread.name}", exception)

        try {
            // Disparar o logger de emergência para Notificar o Painel
            MaxxLogger.logError(
                tag = "CRITICAL_CRASH",
                message = "O aplicativo fechou inesperadamente na Thread ${thread.name}",
                error = exception
            )
            
            // Dá um tempo mínimo (1 segundo) para o Coroutine em background tentar despachar para a API
            Thread.sleep(1000)
            
        } catch (e: Exception) {
            Log.e("MaxxCrash", "Falha ao enviar reporte de Crash: ${e.message}")
        } finally {
            // Entrega o fechamento real de volta ao Android (mostrar "App Parou" e matar processo)
            defaultHandler?.uncaughtException(thread, exception)
                ?: exitProcess(1) // Fallback se não houver um handler padrão (muito raro)
        }
    }
}

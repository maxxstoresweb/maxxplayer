package com.mplayer.pro.core.monitoring

import android.util.Log
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Utilitário responsável por coletar logs do Logcat no momento de uma falha.
 */
object LogcatCollector {
    private const val TAG = "LogcatCollector"
    private const val MAX_LOG_LINES = 200

    /**
     * Coleta as últimas linhas de log do Logcat associadas ao processo atual (app).
     */
    fun collect(): String? {
        return try {
            val pid = android.os.Process.myPid()
            // Filtra os logs pelo PID do app para não vazar informações do sistema, limitando a 200 linhas
            val command = "logcat -d -v time -t $MAX_LOG_LINES *:* | grep $pid"
            
            // Usamos um array para os argumentos do exec para ser mais seguro
            val process = Runtime.getRuntime().exec(arrayOf("sh", "-c", command))
            
            val bufferedReader = BufferedReader(InputStreamReader(process.inputStream))
            val logBuilder = java.lang.StringBuilder()
            
            var line: String?
            while (bufferedReader.readLine().also { line = it } != null) {
                logBuilder.append(line).append("\n")
            }
            
            val logOutput = logBuilder.toString()
            if (logOutput.isEmpty()) {
                "Nenhum log encontrado para o processo $pid."
            } else {
                logOutput
            }
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao coletar logcat", e)
            "Falha ao coletar logcat: ${e.message}"
        }
    }
}

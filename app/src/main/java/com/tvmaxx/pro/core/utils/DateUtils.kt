package com.tvmaxx.pro.core.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    
    /**
     * Calcula os dias restantes a partir de um timestamp Unix (String)
     * @param expDate Timestamp Unix da Xtream API
     * @return Número de dias restantes. -1 se for ilimitado ou erro.
     */
    fun calculateDaysRemaining(expDate: String?): Long {
        if (expDate == null || expDate == "null" || expDate.isEmpty() || expDate == "0") return -1
        
        return try {
            val timestampSec = expDate.toLong()
            // Se o timestamp for muito pequeno (ex: 0), é ilimitado
            if (timestampSec <= 0) return -1
            
            val expTimeMs = timestampSec * 1000
            val nowMs = System.currentTimeMillis()
            
            val diffMs = expTimeMs - nowMs
            if (diffMs <= 0) return 0
            
            // Converter ms em dias
            diffMs / (1000 * 60 * 60 * 24)
        } catch (e: Exception) {
            -1
        }
    }

    /**
     * Calcula o tempo restante preciso em milissegundos
     */
    fun calculateTimeRemainingMs(expDate: String?): Long {
        if (expDate == null || expDate == "null" || expDate.isEmpty() || expDate == "0") return -1
        
        return try {
            val timestampSec = expDate.toLong()
            if (timestampSec <= 0) return -1
            
            val expTimeMs = timestampSec * 1000
            val nowMs = System.currentTimeMillis()
            
            val diffMs = expTimeMs - nowMs
            if (diffMs <= 0) return 0
            
            diffMs
        } catch (e: Exception) {
            -1
        }
    }

    /**
     * Formata o tempo restante em HH:mm:ss
     */
    fun formatTimeRemaining(diffMs: Long): String {
        if (diffMs <= 0) return "Expirado"
        
        val hours = diffMs / (1000 * 60 * 60)
        val minutes = (diffMs % (1000 * 60 * 60)) / (1000 * 60)
        val seconds = (diffMs % (1000 * 60)) / 1000
        
        return String.format("%02d:%02d:%02d", hours, minutes, seconds)
    }

    /**
     * Formata o timestamp Unix para apenas o HORÁRIO (HH:mm)
     */
    fun formatExpirationTime(expDate: String?): String {
        if (expDate == null || expDate == "null" || expDate.isEmpty() || expDate == "0") return "--:--"
        
        return try {
            val timestampMs = expDate.toLong() * 1000
            val date = Date(timestampMs)
            val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
            sdf.format(date)
        } catch (e: Exception) {
            "--:--"
        }
    }

    /**
     * Formata o timestamp Unix para Data e Hora (dd/MM/yyyy HH:mm)
     */
    fun formatExpirationDateTime(expDate: String?): String {
        if (expDate == null || expDate == "null" || expDate.isEmpty() || expDate == "0") return "Ilimitado"
        
        return try {
            val timestampMs = expDate.toLong() * 1000
            val date = Date(timestampMs)
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            sdf.format(date)
        } catch (e: Exception) {
            "N/D"
        }
    }
}

package com.mplayer.pro.core.utils

import java.text.SimpleDateFormat
import java.util.*

object DateUtils {
    private fun parseExpiryDate(expDate: String?): Date? {
        val raw = expDate?.trim()
        if (raw.isNullOrEmpty() || raw == "null" || raw == "0") return null
        // [002 · Parte B · TIME] semântica canônica única (EntitlementTime):
        // data-only = fim do dia comercial SP; epoch/ISO = instante absoluto.
        return EntitlementTime.parse(raw)
    }
    
    /**
     * Calcula os dias restantes a partir de um timestamp Unix (String)
     * @param expDate Timestamp Unix da Xtream API
     * @return Número de dias restantes. -1 se for ilimitado ou erro.
     */
    fun calculateDaysRemaining(expDate: String?): Long {
        val expTimeMs = parseExpiryDate(expDate)?.time ?: return -1
        val diffMs = expTimeMs - System.currentTimeMillis()
        if (diffMs <= 0) return 0
        return diffMs / (1000 * 60 * 60 * 24)
    }

    /**
     * Calcula o tempo restante preciso em milissegundos
     */
    fun calculateTimeRemainingMs(expDate: String?): Long {
        val expTimeMs = parseExpiryDate(expDate)?.time ?: return -1
        val diffMs = expTimeMs - System.currentTimeMillis()
        return if (diffMs <= 0) 0 else diffMs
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
        return try {
            val date = parseExpiryDate(expDate) ?: return "--:--"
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
        return try {
            val date = parseExpiryDate(expDate) ?: return "Ilimitado"
            val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
            sdf.format(date)
        } catch (e: Exception) {
            "N/D"
        }
    }
}

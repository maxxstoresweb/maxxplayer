package com.mplayer.pro.core.performance

import com.google.gson.*
import com.google.gson.reflect.TypeToken
import com.mplayer.pro.core.performance.models.PerformanceEvent
import com.mplayer.pro.core.performance.models.PerformanceReport
import com.mplayer.pro.core.performance.models.SessionStatistics
import com.mplayer.pro.database.entities.PerformanceReportEntity

/**
 * Parses JSON back to performance report objects.
 */
class PerformanceReportParser {
    
    private val gson = GsonBuilder()
        .registerTypeAdapter(PerformanceEvent::class.java, PerformanceEventAdapter())
        .create()
    
    fun parse(json: String): Result<PerformanceReport> {
        return try {
            if (!isValidJson(json)) {
                return Result.failure(Exception("Invalid JSON structure"))
            }
            val report = gson.fromJson(json, PerformanceReport::class.java)
            Result.success(report)
        } catch (e: JsonSyntaxException) {
            Result.failure(Exception("JSON syntax error: ${e.message}"))
        } catch (e: Exception) {
            Result.failure(Exception("Parsing error: ${e.message}"))
        }
    }
    
    fun parseEvents(json: String): Result<List<PerformanceEvent>> {
        return try {
            if (!isValidJson(json)) {
                return Result.failure(Exception("Invalid JSON structure"))
            }
            val type = object : TypeToken<List<PerformanceEvent>>() {}.type
            val events = gson.fromJson<List<PerformanceEvent>>(json, type)
            Result.success(events)
        } catch (e: Exception) {
            Result.failure(Exception("Parsing error: ${e.message}"))
        }
    }
    
    /**
     * Parse PerformanceReport from database entity.
     */
    fun parseFromEntity(entity: PerformanceReportEntity): PerformanceReport {
        val eventsType = object : TypeToken<List<PerformanceEvent>>() {}.type
        val events = try {
            gson.fromJson<List<PerformanceEvent>>(entity.eventsJson, eventsType) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
        
        val sessionStats = try {
            gson.fromJson(entity.sessionStatsJson, SessionStatistics::class.java) ?: SessionStatistics()
        } catch (e: Exception) {
            SessionStatistics()
        }
        
        return PerformanceReport(
            id = entity.id,
            events = events,
            sessionStatistics = sessionStats,
            modelo = entity.modelo,
            appVersion = entity.appVersion,
            deviceId = entity.deviceId,
            timestamp = entity.timestamp,
            sessionDurationMs = entity.sessionDurationMs,
            synced = entity.synced,
            retryCount = entity.retryCount
        )
    }
    
    fun isValidJson(json: String): Boolean {
        return try {
            // Usa Gson para validar o JSON sem depender de JsonParser estático
            gson.fromJson(json, JsonElement::class.java)
            true
        } catch (e: JsonSyntaxException) {
            false
        } catch (e: Exception) {
            false
        }
    }
}

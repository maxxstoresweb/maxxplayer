package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName
import com.mplayer.pro.core.monitoring.models.ErrorContext
import com.mplayer.pro.core.monitoring.models.ErrorReport
import com.mplayer.pro.database.entities.ErrorReportEntity

/**
 * API request model for reporting errors to the backend.
 */
data class ErrorReportRequest(
    @SerializedName("severity")
    val severity: String,
    
    @SerializedName("type")
    val type: String,
    
    @SerializedName("stack_trace")
    val stackTrace: String,
    
    @SerializedName("modelo")
    val modelo: String,
    
    @SerializedName("app_version")
    val appVersion: String,
    
    @SerializedName("device_id")
    val deviceId: Int?,
    
    @SerializedName("context")
    val context: ErrorContextApi
)

/**
 * API model for error context.
 */
data class ErrorContextApi(
    @SerializedName("screenName")
    val screenName: String,
    
    @SerializedName("userAction")
    val userAction: String?,
    
    @SerializedName("timestamp")
    val timestamp: Long,
    
    @SerializedName("memoryUsage")
    val memoryUsage: Long,
    
    @SerializedName("cpuUsage")
    val cpuUsage: Float?,
    
    @SerializedName("threadName")
    val threadName: String?,
    
    @SerializedName("coroutineContext")
    val coroutineContext: String?
)

/**
 * API response model for bug reporting.
 */
data class BugResponse(
    @SerializedName("bug")
    val bug: BugData?,
    
    @SerializedName("message")
    val message: String
)

data class BugData(
    @SerializedName("id")
    val id: Int,
    
    @SerializedName("user_id")
    val userId: Int,
    
    @SerializedName("device_id")
    val deviceId: Int?,
    
    @SerializedName("stack_trace")
    val stackTrace: String,
    
    @SerializedName("modelo")
    val modelo: String,
    
    @SerializedName("app_version")
    val appVersion: String,
    
    @SerializedName("severity")
    val severity: String,
    
    @SerializedName("type")
    val type: String,
    
    @SerializedName("resolvido")
    val resolvido: Boolean,
    
    @SerializedName("data")
    val data: String
)

/**
 * Extension functions for converting between domain models and API models.
 */

/**
 * Convert ErrorReportEntity to ErrorReportRequest for API submission.
 */
fun ErrorReportEntity.toApiModel(): ErrorReportRequest {
    // Parse context JSON string to map
    val contextMap = try {
        com.google.gson.Gson().fromJson(context, Map::class.java) as? Map<String, Any?> ?: emptyMap()
    } catch (e: Exception) {
        emptyMap()
    }
    
    return ErrorReportRequest(
        severity = severity.lowercase(),
        type = type.lowercase(),
        stackTrace = stackTrace,
        modelo = modelo,
        appVersion = appVersion,
        deviceId = deviceId,
        context = ErrorContextApi(
            screenName = contextMap["screenName"] as? String ?: "Unknown",
            userAction = contextMap["userAction"] as? String,
            timestamp = (contextMap["timestamp"] as? Double)?.toLong() ?: timestamp,
            memoryUsage = (contextMap["memoryUsage"] as? Double)?.toLong() ?: 0L,
            cpuUsage = (contextMap["cpuUsage"] as? Double)?.toFloat(),
            threadName = contextMap["threadName"] as? String,
            coroutineContext = contextMap["coroutineContext"] as? String
        )
    )
}

/**
 * Convert ErrorReport domain model to ErrorReportRequest for API submission.
 */
fun ErrorReport.toApiModel(): ErrorReportRequest {
    return ErrorReportRequest(
        severity = severity.name.lowercase(),
        type = type.name.lowercase(),
        stackTrace = stackTrace,
        modelo = modelo,
        appVersion = appVersion,
        deviceId = deviceId,
        context = context.toApiModel()
    )
}

/**
 * Convert ErrorContext to ErrorContextApi.
 */
fun ErrorContext.toApiModel(): ErrorContextApi {
    return ErrorContextApi(
        screenName = screenName,
        userAction = userAction,
        timestamp = timestamp,
        memoryUsage = memoryUsage,
        cpuUsage = cpuUsage,
        threadName = threadName,
        coroutineContext = coroutineContext
    )
}

package com.mplayer.pro.core.performance.models

import com.mplayer.pro.network.api.ErrorContextApi
import com.mplayer.pro.network.api.ErrorReportRequest
import com.google.gson.Gson

/**
 * Base performance event captured by the monitoring system.
 */
sealed class PerformanceEvent {
    abstract val timestamp: Long
    abstract val screenName: String
    abstract val userAction: String?
    abstract val eventType: PerformanceEventType
    
    data class ImageLoadEvent(
        override val timestamp: Long,
        override val screenName: String,
        override val userAction: String?,
        val imageUrl: String,
        val imageType: ImageType,
        val loadTimeMs: Long,
        val success: Boolean,
        val errorMessage: String? = null,
        val httpErrorCode: Int? = null
    ) : PerformanceEvent() {
        override val eventType = PerformanceEventType.IMAGE_LOAD
    }
    
    data class CategorySyncEvent(
        override val timestamp: Long,
        override val screenName: String,
        override val userAction: String?,
        val categoryName: String,
        val categoryType: CategoryType,
        val syncTimeMs: Long,
        val itemCount: Int,
        val success: Boolean,
        val errorMessage: String? = null,
        val apiErrorCode: Int? = null
    ) : PerformanceEvent() {
        override val eventType = PerformanceEventType.CATEGORY_SYNC
    }
    
    data class PlayerEvent(
        override val timestamp: Long,
        override val screenName: String,
        override val userAction: String?,
        val streamUrl: String,
        val eventSubType: PlayerEventSubType,
        val timeToFirstFrameMs: Long? = null,
        val bufferingDurationMs: Long? = null,
        val errorMessage: String? = null,
        val errorCode: Int? = null,
        val resolutionFrom: VideoResolution? = null,
        val resolutionTo: VideoResolution? = null
    ) : PerformanceEvent() {
        override val eventType = PerformanceEventType.PLAYER
    }
    
    data class ScreenLoadEvent(
        override val timestamp: Long,
        override val screenName: String,
        override val userAction: String?,
        val loadTimeMs: Long
    ) : PerformanceEvent() {
        override val eventType = PerformanceEventType.SCREEN_LOAD
    }
    
    data class ApiCallEvent(
        override val timestamp: Long,
        override val screenName: String,
        override val userAction: String?,
        val endpoint: String,
        val responseTimeMs: Long,
        val responseCode: Int,
        val success: Boolean,
        val errorMessage: String? = null
    ) : PerformanceEvent() {
        override val eventType = PerformanceEventType.API_CALL
    }
    
    data class MemoryWarningEvent(
        override val timestamp: Long,
        override val screenName: String,
        override val userAction: String?,
        val memoryUsageMb: Long,
        val memoryAvailableMb: Long,
        val memoryPercentage: Float
    ) : PerformanceEvent() {
        override val eventType = PerformanceEventType.MEMORY_WARNING
    }
    
    data class FrameDropEvent(
        override val timestamp: Long,
        override val screenName: String,
        override val userAction: String?,
        val currentFps: Float,
        val expectedFps: Float
    ) : PerformanceEvent() {
        override val eventType = PerformanceEventType.FRAME_DROP
    }
}

enum class PerformanceEventType {
    IMAGE_LOAD,
    CATEGORY_SYNC,
    PLAYER,
    SCREEN_LOAD,
    API_CALL,
    MEMORY_WARNING,
    FRAME_DROP
}

enum class PlayerEventSubType {
    FIRST_FRAME,
    BUFFERING_EXCESSIVE,
    ERROR,
    STALLED,
    QUALITY_CHANGE
}

enum class ImageType {
    POSTER,
    BACKGROUND,
    CARD,
    THUMBNAIL,
    LOGO,
    UNKNOWN
}

enum class CategoryType {
    LIVE_TV,
    VOD,
    SERIES,
    UNKNOWN
}

data class VideoResolution(
    val width: Int,
    val height: Int
)

/**
 * Configuration for performance monitoring thresholds and behavior.
 */
data class PerformanceConfig(
    val enabled: Boolean = true,
    val slowImageThresholdMs: Long = 3000,
    val excessiveBufferingThresholdMs: Long = 5000,
    val memoryWarningThresholdPercent: Float = 80f,
    val minFpsThreshold: Float = 30f,
    val reportIntervalMinutes: Int = 5,
    val maxReportsPerBatch: Int = 100,
    val maxLocalStorageMb: Int = 10,
    val maxReportSizeKb: Int = 50
) {
    companion object {
        fun default() = PerformanceConfig()
    }
}

/**
 * Image load statistics.
 */
data class ImageLoadStatistics(
    var totalLoaded: Int = 0,
    var totalFailed: Int = 0,
    var slowImages: Int = 0,
    val loadTimesByType: MutableMap<ImageType, MutableList<Long>> = mutableMapOf()
) {
    fun getSuccessRate(): Float = 
        if (totalLoaded + totalFailed == 0) 100f 
        else (totalLoaded.toFloat() / (totalLoaded + totalFailed)) * 100f
    
    fun getAverageLoadTime(type: ImageType): Long =
        loadTimesByType[type]?.average()?.toLong() ?: 0L
}

/**
 * Category sync statistics.
 */
data class CategorySyncStatistics(
    var totalSyncsTV: Int = 0,
    var totalSyncsVOD: Int = 0,
    var totalSyncsSeries: Int = 0,
    var failedSyncs: Int = 0,
    var emptyCategoriesDetected: Int = 0,
    val syncTimesByType: MutableMap<CategoryType, MutableList<Long>> = mutableMapOf(),
    val itemCountsByCategory: MutableMap<String, Int> = mutableMapOf()
) {
    fun getSuccessRate(): Float {
        val total = totalSyncsTV + totalSyncsVOD + totalSyncsSeries
        return if (total == 0) 100f else ((total - failedSyncs).toFloat() / total) * 100f
    }
    
    fun getAverageSyncTime(type: CategoryType): Long =
        syncTimesByType[type]?.average()?.toLong() ?: 0L
}

/**
 * Player statistics.
 */
data class PlayerStatistics(
    var totalPlaybacks: Int = 0,
    var totalBufferingEvents: Int = 0,
    var totalBufferingTimeMs: Long = 0,
    var totalErrors: Int = 0,
    val timeToFirstFrameList: MutableList<Long> = mutableListOf()
) {
    fun getAverageTimeToFirstFrame(): Long =
        if (timeToFirstFrameList.isEmpty()) 0L
        else timeToFirstFrameList.average().toLong()
    
    fun getAverageBufferingTime(): Long =
        if (totalBufferingEvents == 0) 0L
        else totalBufferingTimeMs / totalBufferingEvents
}

/**
 * App performance statistics.
 */
data class AppPerformanceStatistics(
    val screenLoadTimes: MutableMap<String, MutableList<Long>> = mutableMapOf(),
    val apiResponseTimes: MutableMap<String, MutableList<Long>> = mutableMapOf(),
    var memoryWarnings: Int = 0,
    var frameDropEvents: Int = 0,
    var appInitTimeMs: Long = 0
) {
    fun getAverageScreenLoadTime(screenName: String): Long =
        screenLoadTimes[screenName]?.average()?.toLong() ?: 0L
    
    fun getAverageApiResponseTime(endpoint: String): Long =
        apiResponseTimes[endpoint]?.average()?.toLong() ?: 0L
}

/**
 * Session-wide aggregated statistics.
 */
data class SessionStatistics(
    val imageStats: ImageLoadStatistics = ImageLoadStatistics(),
    val categoryStats: CategorySyncStatistics = CategorySyncStatistics(),
    val playerStats: PlayerStatistics = PlayerStatistics(),
    val appStats: AppPerformanceStatistics = AppPerformanceStatistics(),
    val sessionStartTime: Long = System.currentTimeMillis(),
    var sessionEndTime: Long? = null
) {
    fun getSessionDuration(): Long =
        (sessionEndTime ?: System.currentTimeMillis()) - sessionStartTime
}

/**
 * Aggregated performance report sent to backend.
 * Compatible with ErrorReport structure for reuse of existing infrastructure.
 */
data class PerformanceReport(
    val id: Long = 0,
    val events: List<PerformanceEvent>,
    val sessionStatistics: SessionStatistics,
    val modelo: String,
    val appVersion: String,
    val deviceId: Int?,
    val timestamp: Long = System.currentTimeMillis(),
    val sessionDurationMs: Long,
    val synced: Boolean = false,
    val retryCount: Int = 0
)

/**
 * Convert PerformanceReport to ErrorReportRequest for API submission.
 * Reuses existing API infrastructure.
 */
fun PerformanceReport.toErrorReportRequest(): ErrorReportRequest {
    // Serialize events and statistics to JSON for stack trace field
    val reportData = mapOf(
        "events" to events,
        "sessionStatistics" to sessionStatistics,
        "sessionDurationMs" to sessionDurationMs
    )
    
    val stackTrace = Gson().toJson(reportData)
    
    return ErrorReportRequest(
        severity = "warning", // Performance reports are warnings
        type = "performance",
        stackTrace = stackTrace,
        modelo = modelo,
        appVersion = appVersion,
        deviceId = deviceId,
        context = ErrorContextApi(
            screenName = "PerformanceMonitoring",
            userAction = "AutomaticReport",
            timestamp = timestamp,
            memoryUsage = sessionStatistics.appStats.memoryWarnings.toLong(),
            cpuUsage = null,
            threadName = "PerformanceMonitorThread",
            coroutineContext = null
        )
    )
}

package com.mplayer.pro.core.performance

import com.mplayer.pro.core.performance.models.*
import java.text.SimpleDateFormat
import java.util.*

/**
 * Formats performance reports for human-readable display.
 */
class PerformanceReportPrettyPrinter {
    
    fun format(report: PerformanceReport): String {
        return buildString {
            appendLine("=== Performance Report ===")
            appendLine("Timestamp: ${formatTimestamp(report.timestamp)}")
            appendLine("Device: ${report.modelo}")
            appendLine("App Version: ${report.appVersion}")
            appendLine("Session Duration: ${formatDuration(report.sessionDurationMs)}")
            appendLine()
            
            appendLine("--- Session Statistics ---")
            appendLine(formatImageStats(report.sessionStatistics.imageStats))
            appendLine(formatCategoryStats(report.sessionStatistics.categoryStats))
            appendLine(formatPlayerStats(report.sessionStatistics.playerStats))
            appendLine(formatAppStats(report.sessionStatistics.appStats))
            appendLine()
            
            appendLine("--- Events (${report.events.size}) ---")
            report.events.forEach { event ->
                appendLine(formatEvent(event))
            }
        }
    }
    
    fun formatImageStats(stats: ImageLoadStatistics): String {
        return buildString {
            appendLine("Image Loading:")
            appendLine("  Total Loaded: ${stats.totalLoaded}")
            appendLine("  Total Failed: ${stats.totalFailed}")
            appendLine("  Slow Images: ${stats.slowImages}")
            appendLine("  Success Rate: ${"%.2f".format(stats.getSuccessRate())}%")
        }
    }
    
    fun formatCategoryStats(stats: CategorySyncStatistics): String {
        return buildString {
            appendLine("Category Sync:")
            appendLine("  TV Categories: ${stats.totalSyncsTV}")
            appendLine("  VOD Categories: ${stats.totalSyncsVOD}")
            appendLine("  Failed Syncs: ${stats.failedSyncs}")
            appendLine("  Success Rate: ${"%.2f".format(stats.getSuccessRate())}%")
        }
    }
    
    fun formatPlayerStats(stats: PlayerStatistics): String {
        return buildString {
            appendLine("Player Performance:")
            appendLine("  Total Playbacks: ${stats.totalPlaybacks}")
            appendLine("  Buffering Events: ${stats.totalBufferingEvents}")
            appendLine("  Avg Time to First Frame: ${stats.getAverageTimeToFirstFrame()}ms")
            appendLine("  Total Errors: ${stats.totalErrors}")
        }
    }
    
    fun formatAppStats(stats: AppPerformanceStatistics): String {
        return buildString {
            appendLine("App Performance:")
            appendLine("  Memory Warnings: ${stats.memoryWarnings}")
            appendLine("  Frame Drops: ${stats.frameDropEvents}")
            appendLine("  Init Time: ${stats.appInitTimeMs}ms")
        }
    }
    
    fun formatEvent(event: PerformanceEvent): String {
        return when (event) {
            is PerformanceEvent.ImageLoadEvent -> 
                "[${formatTimestamp(event.timestamp)}] Image ${if (event.success) "loaded" else "failed"}: ${event.imageUrl} (${event.loadTimeMs}ms)"
            is PerformanceEvent.CategorySyncEvent -> 
                "[${formatTimestamp(event.timestamp)}] Category ${event.categoryName}: ${event.itemCount} items (${event.syncTimeMs}ms)"
            is PerformanceEvent.PlayerEvent -> 
                "[${formatTimestamp(event.timestamp)}] Player ${event.eventSubType}: ${event.streamUrl}"
            is PerformanceEvent.ScreenLoadEvent -> 
                "[${formatTimestamp(event.timestamp)}] Screen ${event.screenName} loaded in ${event.loadTimeMs}ms"
            is PerformanceEvent.ApiCallEvent -> 
                "[${formatTimestamp(event.timestamp)}] API ${event.endpoint}: ${event.responseCode} (${event.responseTimeMs}ms)"
            is PerformanceEvent.MemoryWarningEvent -> 
                "[${formatTimestamp(event.timestamp)}] Memory warning: ${event.memoryPercentage}%"
            is PerformanceEvent.FrameDropEvent -> 
                "[${formatTimestamp(event.timestamp)}] Frame drop: ${event.currentFps} FPS"
        }
    }
    
    fun formatTimestamp(timestamp: Long): String {
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(timestamp))
    }
    
    fun formatDuration(durationMs: Long): String {
        val seconds = durationMs / 1000
        val minutes = seconds / 60
        val hours = minutes / 60
        return String.format("%02d:%02d:%02d", hours, minutes % 60, seconds % 60)
    }
}

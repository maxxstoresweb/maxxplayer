package com.mplayer.pro.core.monitoring.models

/**
 * Domain model representing an error report captured by the crash monitoring system.
 * This model contains all information about an error including severity, type, context, and sync status.
 */
data class ErrorReport(
    val id: Long = 0,
    val severity: ErrorSeverity,
    val type: ErrorType,
    val stackTrace: String,
    val modelo: String,
    val appVersion: String,
    val deviceId: Int?,
    val context: ErrorContext,
    val timestamp: Long = System.currentTimeMillis(),
    val synced: Boolean = false,
    val retryCount: Int = 0
)

/**
 * Severity levels for error reports.
 * - CRITICAL: App crash, data loss, or fatal errors
 * - ERROR: Functional error but app continues
 * - WARNING: Unexpected behavior, non-critical
 */
enum class ErrorSeverity {
    CRITICAL,
    ERROR,
    WARNING
}

/**
 * Types of errors that can be captured.
 * - CRASH: Unhandled exception
 * - NAVIGATION: Navigation errors between screens
 * - PLAYER: Video player errors
 * - API: API call failures
 * - UI: UI rendering errors
 * - NETWORK: Network connectivity issues
 * - PERFORMANCE: Performance monitoring reports
 */
enum class ErrorType {
    CRASH,
    NAVIGATION,
    PLAYER,
    API,
    UI,
    NETWORK,
    PERFORMANCE
}

/**
 * Context information captured when an error occurs.
 * Provides detailed information about the app state at the time of the error.
 */
data class ErrorContext(
    val screenName: String,
    val userAction: String?,
    val timestamp: Long,
    val memoryUsage: Long,
    val cpuUsage: Float?,
    val threadName: String? = null,
    val coroutineContext: String? = null,
    val logcat: String? = null,
    val screenshotBase64: String? = null
)

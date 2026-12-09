package com.mplayer.pro.core.monitoring

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.util.Log
import com.mplayer.pro.core.monitoring.models.ErrorContext

/**
 * Collects system and app context information when an error occurs.
 * This information helps diagnose issues by providing details about the app state.
 * 
 * All collection methods are designed to never throw exceptions to avoid
 * interfering with error reporting.
 */
object ErrorContextCollector {
    
    private const val TAG = "ErrorContextCollector"
    
    /**
     * Collect complete error context including screen name, memory usage, CPU usage, etc.
     * 
     * @param context Android context
     * @param screenName Name of the current screen/activity
     * @param userAction Optional description of the user action that triggered the error
     * @param screenshotBase64 Optional base64 screenshot image
     * @return ErrorContext with all collected information
     */
    fun collect(
        context: Context,
        screenName: String = "Unknown",
        userAction: String? = null,
        screenshotBase64: String? = null
    ): ErrorContext {
        return ErrorContext(
            screenName = screenName,
            userAction = userAction,
            timestamp = System.currentTimeMillis(),
            memoryUsage = getMemoryUsage(context),
            cpuUsage = getCpuUsage(),
            threadName = Thread.currentThread().name,
            coroutineContext = null,
            logcat = LogcatCollector.collect(),
            screenshotBase64 = screenshotBase64
        )
    }
    
    /**
     * Get current memory usage in bytes.
     * Returns 0 if unable to collect.
     */
    private fun getMemoryUsage(context: Context): Long {
        return try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager?.getMemoryInfo(memoryInfo)
            
            // Return used memory (total - available)
            memoryInfo.totalMem - memoryInfo.availMem
        } catch (e: Exception) {
            Log.w(TAG, "Failed to collect memory usage", e)
            0L
        }
    }
    
    /**
     * Get current CPU usage percentage.
     * Returns null if unable to collect.
     * 
     * Note: CPU usage collection is approximate and may not be available on all devices.
     */
    private fun getCpuUsage(): Float? {
        return try {
            // Read /proc/stat for CPU usage
            // This is a simplified approach - more accurate methods require more complex calculations
            val reader = java.io.BufferedReader(java.io.FileReader("/proc/stat"))
            val line = reader.readLine()
            reader.close()
            
            if (line != null && line.startsWith("cpu ")) {
                val parts = line.split("\\s+".toRegex())
                if (parts.size >= 5) {
                    val user = parts[1].toLongOrNull() ?: 0L
                    val nice = parts[2].toLongOrNull() ?: 0L
                    val system = parts[3].toLongOrNull() ?: 0L
                    val idle = parts[4].toLongOrNull() ?: 0L
                    
                    val total = user + nice + system + idle
                    val used = user + nice + system
                    
                    if (total > 0) {
                        (used.toFloat() / total.toFloat()) * 100f
                    } else {
                        null
                    }
                } else {
                    null
                }
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to collect CPU usage", e)
            null
        }
    }
    
    /**
     * Get device model information.
     */
    fun getDeviceModel(): String {
        return try {
            "${Build.MANUFACTURER} ${Build.MODEL}"
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get device model", e)
            "Unknown Device"
        }
    }
    
    /**
     * Get app version from package info.
     */
    fun getAppVersion(context: Context): String {
        return try {
            val packageInfo = context.packageManager.getPackageInfo(context.packageName, 0)
            packageInfo.versionName ?: "Unknown"
        } catch (e: Exception) {
            Log.w(TAG, "Failed to get app version", e)
            "Unknown"
        }
    }
}

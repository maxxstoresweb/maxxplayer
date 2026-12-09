package com.mplayer.pro.core.performance

import android.app.ActivityManager
import android.content.Context
import android.view.Choreographer
import com.mplayer.pro.core.performance.models.*
import kotlinx.coroutines.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Monitors general app performance metrics.
 */
class AppPerformanceTracker(
    private val context: Context,
    private val config: PerformanceConfig,
    private val eventCallback: (PerformanceEvent) -> Unit
) {
    
    private val screenLoadTimes = ConcurrentHashMap<String, ScreenLoadStart>()
    private val apiCalls = ConcurrentHashMap<String, ApiCallStart>()
    private val stats = AppPerformanceStatistics()
    
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var memoryMonitorJob: Job? = null
    private var fpsMonitorJob: Job? = null
    private var currentScreenName: String = "Unknown"
    
    data class ScreenLoadStart(
        val screenName: String,
        val startTime: Long
    )
    
    data class ApiCallStart(
        val endpoint: String,
        val startTime: Long
    )
    
    // Screen tracking
    fun onScreenLoadStart(screenName: String) {
        currentScreenName = screenName
        screenLoadTimes[screenName] = ScreenLoadStart(
            screenName = screenName,
            startTime = System.currentTimeMillis()
        )
    }
    
    fun onScreenLoadComplete(screenName: String) {
        val start = screenLoadTimes.remove(screenName) ?: return
        val loadTime = System.currentTimeMillis() - start.startTime
        
        // Track load time
        stats.screenLoadTimes.getOrPut(screenName) { mutableListOf() }.add(loadTime)
        
        // Create event
        val event = PerformanceEvent.ScreenLoadEvent(
            timestamp = System.currentTimeMillis(),
            screenName = screenName,
            userAction = null,
            loadTimeMs = loadTime
        )
        eventCallback(event)
    }
    
    // API tracking
    fun onApiCallStart(endpoint: String, requestId: String) {
        apiCalls[requestId] = ApiCallStart(
            endpoint = endpoint,
            startTime = System.currentTimeMillis()
        )
    }
    
    fun onApiCallComplete(requestId: String, responseCode: Int) {
        val start = apiCalls.remove(requestId) ?: return
        val responseTime = System.currentTimeMillis() - start.startTime
        
        // Track response time
        stats.apiResponseTimes.getOrPut(start.endpoint) { mutableListOf() }.add(responseTime)
        
        // Create event
        val event = PerformanceEvent.ApiCallEvent(
            timestamp = System.currentTimeMillis(),
            screenName = currentScreenName,
            userAction = null,
            endpoint = start.endpoint,
            responseTimeMs = responseTime,
            responseCode = responseCode,
            success = responseCode in 200..299
        )
        eventCallback(event)
    }
    
    fun onApiCallFailure(requestId: String, error: Throwable) {
        val start = apiCalls.remove(requestId) ?: return
        val responseTime = System.currentTimeMillis() - start.startTime
        
        val event = PerformanceEvent.ApiCallEvent(
            timestamp = System.currentTimeMillis(),
            screenName = currentScreenName,
            userAction = null,
            endpoint = start.endpoint,
            responseTimeMs = responseTime,
            responseCode = 0,
            success = false,
            errorMessage = error.message
        )
        eventCallback(event)
    }
    
    // Memory monitoring (automatic, every 30s)
    fun startMemoryMonitoring() {
        memoryMonitorJob?.cancel()
        memoryMonitorJob = scope.launch {
            while (isActive) {
                checkMemoryUsage()
                delay(30_000) // 30 seconds
            }
        }
    }
    
    private fun checkMemoryUsage() {
        try {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)
            
            val totalMb = memoryInfo.totalMem / (1024 * 1024)
            val availableMb = memoryInfo.availMem / (1024 * 1024)
            val usedMb = totalMb - availableMb
            val percentage = (usedMb.toFloat() / totalMb) * 100f
            
            if (percentage > config.memoryWarningThresholdPercent) {
                stats.memoryWarnings++
                
                val event = PerformanceEvent.MemoryWarningEvent(
                    timestamp = System.currentTimeMillis(),
                    screenName = currentScreenName,
                    userAction = null,
                    memoryUsageMb = usedMb,
                    memoryAvailableMb = availableMb,
                    memoryPercentage = percentage
                )
                eventCallback(event)
            }
        } catch (e: Exception) {
            // Silent failure
        }
    }
    
    // FPS monitoring (automatic, on critical screens)
    fun startFpsMonitoring(screenName: String) {
        currentScreenName = screenName
        stopFpsMonitoring()
        
        fpsMonitorJob = scope.launch(Dispatchers.Main) {
            var frameCount = 0
            var lastFrameTime = System.nanoTime()
            
            val frameCallback = object : Choreographer.FrameCallback {
                override fun doFrame(frameTimeNanos: Long) {
                    frameCount++
                    
                    val elapsedNanos = frameTimeNanos - lastFrameTime
                    if (elapsedNanos >= 1_000_000_000L) { // 1 second
                        val fps = frameCount.toFloat() / (elapsedNanos / 1_000_000_000f)
                        
                        if (fps < config.minFpsThreshold) {
                            stats.frameDropEvents++
                            
                            val event = PerformanceEvent.FrameDropEvent(
                                timestamp = System.currentTimeMillis(),
                                screenName = currentScreenName,
                                userAction = null,
                                currentFps = fps,
                                expectedFps = 60f
                            )
                            eventCallback(event)
                        }
                        
                        frameCount = 0
                        lastFrameTime = frameTimeNanos
                    }
                    
                    if (isActive) {
                        Choreographer.getInstance().postFrameCallback(this)
                    }
                }
            }
            
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }
    
    fun stopFpsMonitoring() {
        fpsMonitorJob?.cancel()
        fpsMonitorJob = null
    }
    
    // App lifecycle
    fun onAppStarted() {
        startMemoryMonitoring()
    }
    
    fun onAppInitialized(initTimeMs: Long) {
        stats.appInitTimeMs = initTimeMs
    }
    
    fun getStatistics(): AppPerformanceStatistics = stats
    
    fun resetStatistics() {
        stats.screenLoadTimes.clear()
        stats.apiResponseTimes.clear()
        stats.memoryWarnings = 0
        stats.frameDropEvents = 0
        stats.appInitTimeMs = 0
    }
    
    fun cleanup() {
        memoryMonitorJob?.cancel()
        fpsMonitorJob?.cancel()
        scope.cancel()
    }
}

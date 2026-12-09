package com.mplayer.pro.core.performance

import android.content.Context
import android.util.Log
import androidx.work.*
import com.mplayer.pro.core.performance.models.*
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.services.PerformanceReportSyncWorker
import kotlinx.coroutines.*
import org.kodein.di.DI
import org.kodein.di.DIAware
import java.util.concurrent.TimeUnit

/**
 * Singleton coordinator for the entire performance monitoring system.
 */
class PerformanceMonitorManager private constructor(
    private val context: Context,
    override val di: DI
) : DIAware {
    
    // Configuration
    private var config: PerformanceConfig = PerformanceConfig.default()
    private var isEnabled: Boolean = true
    
    // Trackers
    private lateinit var imageTracker: ImageTracker
    private lateinit var playerMonitor: PlayerMonitor
    private lateinit var categorySyncTracker: CategorySyncTracker
    private lateinit var appPerformanceTracker: AppPerformanceTracker
    
    // Storage
    private lateinit var reportQueue: PerformanceReportQueue
    
    // Statistics
    private val sessionStats = SessionStatistics()
    private val sessionStartTime = System.currentTimeMillis()
    
    companion object {
        private const val TAG = "PerformanceMonitorManager"
        
        @Volatile
        private var instance: PerformanceMonitorManager? = null
        
        fun getInstance(context: Context, di: DI): PerformanceMonitorManager {
            return instance ?: synchronized(this) {
                instance ?: PerformanceMonitorManager(context.applicationContext, di).also {
                    instance = it
                }
            }
        }
    }
    
    fun initialize() {
        try {
            // Initialize storage
            reportQueue = PerformanceReportQueue(context, di)
            
            // Initialize trackers
            imageTracker = ImageTracker(context, config) { event ->
                capturePerformanceEvent(event)
            }
            
            playerMonitor = PlayerMonitor(context, config) { event ->
                capturePerformanceEvent(event)
            }
            
            categorySyncTracker = CategorySyncTracker(context, config) { event ->
                capturePerformanceEvent(event)
            }
            
            appPerformanceTracker = AppPerformanceTracker(context, config) { event ->
                capturePerformanceEvent(event)
            }
            
            // Start app performance tracking
            appPerformanceTracker.onAppStarted()
            
            // Schedule periodic sync
            schedulePeriodicSync()
            
            Log.i(TAG, "Performance monitoring initialized")
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize performance monitoring", e)
            isEnabled = false
        }
    }
    
    fun updateConfig(newConfig: PerformanceConfig) {
        config = newConfig
        isEnabled = newConfig.enabled
        
        // Reschedule sync if interval changed
        schedulePeriodicSync()
    }
    
    fun enable() {
        isEnabled = true
    }
    
    fun disable() {
        isEnabled = false
    }
    
    // Tracker access
    fun getImageTracker(): ImageTracker = imageTracker
    
    fun getPlayerMonitor(): PlayerMonitor = playerMonitor
    
    fun getCategorySyncTracker(): CategorySyncTracker = categorySyncTracker
    
    fun getAppPerformanceTracker(): AppPerformanceTracker = appPerformanceTracker
    
    // Manual event capture
    fun capturePerformanceEvent(event: PerformanceEvent) {
        try {
            if (!isEnabled) return
            
            // Update session statistics based on event type
            when (event) {
                is PerformanceEvent.ImageLoadEvent -> {
                    if (event.success) {
                        sessionStats.imageStats.totalLoaded++
                    } else {
                        sessionStats.imageStats.totalFailed++
                    }
                    if (event.loadTimeMs > config.slowImageThresholdMs) {
                        sessionStats.imageStats.slowImages++
                    }
                }
                is PerformanceEvent.CategorySyncEvent -> {
                    when (event.categoryType) {
                        CategoryType.LIVE_TV -> sessionStats.categoryStats.totalSyncsTV++
                        CategoryType.VOD -> sessionStats.categoryStats.totalSyncsVOD++
                        CategoryType.SERIES -> sessionStats.categoryStats.totalSyncsSeries++
                        CategoryType.UNKNOWN -> {}
                    }
                    if (!event.success) {
                        sessionStats.categoryStats.failedSyncs++
                    }
                }
                is PerformanceEvent.PlayerEvent -> {
                    when (event.eventSubType) {
                        PlayerEventSubType.FIRST_FRAME -> {
                            sessionStats.playerStats.totalPlaybacks++
                            event.timeToFirstFrameMs?.let {
                                sessionStats.playerStats.timeToFirstFrameList.add(it)
                            }
                        }
                        PlayerEventSubType.BUFFERING_EXCESSIVE -> {
                            sessionStats.playerStats.totalBufferingEvents++
                            event.bufferingDurationMs?.let {
                                sessionStats.playerStats.totalBufferingTimeMs += it
                            }
                        }
                        PlayerEventSubType.ERROR -> sessionStats.playerStats.totalErrors++
                        else -> {}
                    }
                }
                is PerformanceEvent.ScreenLoadEvent -> {
                    sessionStats.appStats.screenLoadTimes
                        .getOrPut(event.screenName) { mutableListOf() }
                        .add(event.loadTimeMs)
                }
                is PerformanceEvent.ApiCallEvent -> {
                    sessionStats.appStats.apiResponseTimes
                        .getOrPut(event.endpoint) { mutableListOf() }
                        .add(event.responseTimeMs)
                }
                is PerformanceEvent.MemoryWarningEvent -> {
                    sessionStats.appStats.memoryWarnings++
                }
                is PerformanceEvent.FrameDropEvent -> {
                    sessionStats.appStats.frameDropEvents++
                }
            }
            
            // Enqueue event
            reportQueue.enqueue(event)
            
        } catch (e: Exception) {
            Log.e(TAG, "Failed to capture performance event", e)
        }
    }
    
    // Session management
    fun onAppForeground() {
        if (::appPerformanceTracker.isInitialized) {
            appPerformanceTracker.onAppStarted()
        }
    }
    
    fun onAppBackground() {
        // Update session end time
        sessionStats.sessionEndTime = System.currentTimeMillis()
    }
    
    fun onAppTerminate() {
        if (::appPerformanceTracker.isInitialized) {
            appPerformanceTracker.cleanup()
        }
    }
    
    private fun schedulePeriodicSync() {
        try {
            // Schedule periodic sync using WorkManager
            PerformanceReportSyncWorker.schedulePeriodicSync(
                context = context,
                intervalMinutes = config.reportIntervalMinutes.toLong()
            )
            Log.d(TAG, "✅ Periodic sync scheduled (every ${config.reportIntervalMinutes} minutes)")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Failed to schedule periodic sync", e)
        }
    }
}

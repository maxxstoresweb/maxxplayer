package com.mplayer.pro.core.performance

import android.content.Context
import com.mplayer.pro.core.performance.models.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Monitors category synchronization performance.
 */
class CategorySyncTracker(
    private val context: Context,
    private val config: PerformanceConfig,
    private val eventCallback: (PerformanceEvent) -> Unit
) {
    
    private val activeSyncs = ConcurrentHashMap<String, CategorySyncStart>()
    private val stats = CategorySyncStatistics()
    
    data class CategorySyncStart(
        val categoryName: String,
        val categoryType: CategoryType,
        val startTime: Long
    )
    
    fun onSyncStart(categoryName: String, categoryType: CategoryType) {
        activeSyncs[categoryName] = CategorySyncStart(
            categoryName = categoryName,
            categoryType = categoryType,
            startTime = System.currentTimeMillis()
        )
    }
    
    fun onSyncComplete(categoryName: String, itemCount: Int, durationMs: Long) {
        val start = activeSyncs.remove(categoryName) ?: return
        
        // Update counters
        when (start.categoryType) {
            CategoryType.LIVE_TV -> stats.totalSyncsTV++
            CategoryType.VOD -> stats.totalSyncsVOD++
            CategoryType.SERIES -> stats.totalSyncsSeries++
            CategoryType.UNKNOWN -> {}
        }
        
        // Track sync time by type
        stats.syncTimesByType.getOrPut(start.categoryType) { mutableListOf() }.add(durationMs)
        
        // Track item count
        stats.itemCountsByCategory[categoryName] = itemCount
        
        // Check if empty
        if (itemCount == 0) {
            onEmptyCategory(categoryName)
        }
        
        // Create event
        val event = PerformanceEvent.CategorySyncEvent(
            timestamp = System.currentTimeMillis(),
            screenName = "CategorySync",
            userAction = null,
            categoryName = categoryName,
            categoryType = start.categoryType,
            syncTimeMs = durationMs,
            itemCount = itemCount,
            success = true
        )
        eventCallback(event)
    }
    
    fun onSyncFailure(categoryName: String, error: Throwable, errorCode: Int?) {
        val start = activeSyncs.remove(categoryName) ?: return
        
        stats.failedSyncs++
        
        val event = PerformanceEvent.CategorySyncEvent(
            timestamp = System.currentTimeMillis(),
            screenName = "CategorySync",
            userAction = null,
            categoryName = categoryName,
            categoryType = start.categoryType,
            syncTimeMs = System.currentTimeMillis() - start.startTime,
            itemCount = 0,
            success = false,
            errorMessage = error.message,
            apiErrorCode = errorCode
        )
        eventCallback(event)
    }
    
    fun onEmptyCategory(categoryName: String) {
        stats.emptyCategoriesDetected++
    }
    
    fun getStatistics(): CategorySyncStatistics = stats
    
    fun resetStatistics() {
        stats.totalSyncsTV = 0
        stats.totalSyncsVOD = 0
        stats.totalSyncsSeries = 0
        stats.failedSyncs = 0
        stats.emptyCategoriesDetected = 0
        stats.syncTimesByType.clear()
        stats.itemCountsByCategory.clear()
    }
}

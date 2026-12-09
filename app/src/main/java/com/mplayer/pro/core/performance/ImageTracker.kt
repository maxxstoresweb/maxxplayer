package com.mplayer.pro.core.performance

import android.content.Context
import coil.EventListener
import coil.request.ImageRequest
import coil.request.ImageResult
import com.mplayer.pro.core.performance.models.*
import java.util.concurrent.ConcurrentHashMap

/**
 * Monitors image loading performance via Coil integration.
 */
class ImageTracker(
    private val context: Context,
    private val config: PerformanceConfig,
    private val eventCallback: (PerformanceEvent) -> Unit
) {
    
    private val loadingImages = ConcurrentHashMap<String, ImageLoadStart>()
    private val stats = ImageLoadStatistics()
    
    data class ImageLoadStart(
        val url: String,
        val imageType: ImageType,
        val startTime: Long
    )
    
    /**
     * Coil EventListener integration
     */
    fun createCoilEventListener(): EventListener {
        return object : EventListener {
            override fun onStart(request: ImageRequest) {
                val url = request.data.toString()
                val imageType = determineImageType(url)
                onImageLoadStart(url, imageType)
            }
            
            override fun onSuccess(request: ImageRequest, result: coil.request.SuccessResult) {
                val url = request.data.toString()
                val start = loadingImages[url]
                if (start != null) {
                    val duration = System.currentTimeMillis() - start.startTime
                    onImageLoadSuccess(url, duration)
                }
            }
            
            override fun onError(request: ImageRequest, result: coil.request.ErrorResult) {
                val url = request.data.toString()
                onImageLoadFailure(url, Exception("Image load failed"))
            }
        }
    }
    
    fun onImageLoadStart(url: String, imageType: ImageType) {
        loadingImages[url] = ImageLoadStart(
            url = url,
            imageType = imageType,
            startTime = System.currentTimeMillis()
        )
    }
    
    fun onImageLoadSuccess(url: String, durationMs: Long) {
        val start = loadingImages.remove(url) ?: return
        
        stats.totalLoaded++
        
        // Track load time by type
        stats.loadTimesByType.getOrPut(start.imageType) { mutableListOf() }.add(durationMs)
        
        // Check if slow
        if (durationMs > config.slowImageThresholdMs) {
            stats.slowImages++
            
            // Create performance event for slow image
            val event = PerformanceEvent.ImageLoadEvent(
                timestamp = System.currentTimeMillis(),
                screenName = "Unknown", // Will be enriched by manager
                userAction = null,
                imageUrl = url,
                imageType = start.imageType,
                loadTimeMs = durationMs,
                success = true,
                errorMessage = "Slow image load"
            )
            eventCallback(event)
        }
    }
    
    fun onImageLoadFailure(url: String, error: Throwable) {
        val start = loadingImages.remove(url) ?: return
        
        stats.totalFailed++
        
        // Create performance event for failed image
        val event = PerformanceEvent.ImageLoadEvent(
            timestamp = System.currentTimeMillis(),
            screenName = "Unknown", // Will be enriched by manager
            userAction = null,
            imageUrl = url,
            imageType = start.imageType,
            loadTimeMs = System.currentTimeMillis() - start.startTime,
            success = false,
            errorMessage = error.message
        )
        eventCallback(event)
    }
    
    private fun determineImageType(url: String): ImageType {
        return when {
            url.contains("/poster/", ignoreCase = true) -> ImageType.POSTER
            url.contains("/backdrop/", ignoreCase = true) -> ImageType.BACKGROUND
            url.contains("/logo/", ignoreCase = true) -> ImageType.LOGO
            url.contains("/thumb/", ignoreCase = true) -> ImageType.THUMBNAIL
            else -> ImageType.CARD
        }
    }
    
    fun getStatistics(): ImageLoadStatistics = stats
    
    fun resetStatistics() {
        stats.totalLoaded = 0
        stats.totalFailed = 0
        stats.slowImages = 0
        stats.loadTimesByType.clear()
    }
}

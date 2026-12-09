package com.mplayer.pro.core.performance

import coil.EventListener
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult

/**
 * Custom Coil EventListener for tracking image loads.
 */
class PerformanceImageEventListener(
    private val imageTracker: ImageTracker
) : EventListener {
    
    override fun onStart(request: ImageRequest) {
        val url = request.data.toString()
        val imageType = determineImageType(url)
        imageTracker.onImageLoadStart(url, imageType)
    }
    
    override fun onSuccess(request: ImageRequest, result: SuccessResult) {
        val url = request.data.toString()
        imageTracker.onImageLoadSuccess(url, 0L) // Duração calculada internamente no tracker
    }
    
    override fun onError(request: ImageRequest, result: ErrorResult) {
        val url = request.data.toString()
        imageTracker.onImageLoadFailure(url, result.throwable)
    }
    
    private fun determineImageType(url: String): com.mplayer.pro.core.performance.models.ImageType {
        return when {
            url.contains("/poster/", ignoreCase = true) -> com.mplayer.pro.core.performance.models.ImageType.POSTER
            url.contains("/backdrop/", ignoreCase = true) -> com.mplayer.pro.core.performance.models.ImageType.BACKGROUND
            url.contains("/logo/", ignoreCase = true) -> com.mplayer.pro.core.performance.models.ImageType.LOGO
            url.contains("/thumb/", ignoreCase = true) -> com.mplayer.pro.core.performance.models.ImageType.THUMBNAIL
            else -> com.mplayer.pro.core.performance.models.ImageType.CARD
        }
    }
}

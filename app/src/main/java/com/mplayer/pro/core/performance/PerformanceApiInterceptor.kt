package com.mplayer.pro.core.performance

import okhttp3.Interceptor
import okhttp3.Response
import java.util.UUID

/**
 * Retrofit interceptor for tracking API performance.
 */
class PerformanceApiInterceptor(
    private val appPerformanceTracker: AppPerformanceTracker
) : Interceptor {
    
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val requestId = UUID.randomUUID().toString()
        val endpoint = request.url.encodedPath
        
        appPerformanceTracker.onApiCallStart(endpoint, requestId)
        
        return try {
            val response = chain.proceed(request)
            appPerformanceTracker.onApiCallComplete(requestId, response.code)
            response
        } catch (e: Exception) {
            appPerformanceTracker.onApiCallFailure(requestId, e)
            throw e
        }
    }
}

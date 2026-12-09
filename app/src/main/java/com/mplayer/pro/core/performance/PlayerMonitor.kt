package com.mplayer.pro.core.performance

import android.content.Context
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.analytics.AnalyticsListener
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.performance.models.*

/**
 * Monitors ExoPlayer performance and behavior.
 */
class PlayerMonitor(
    private val context: Context,
    private val config: PerformanceConfig,
    private val eventCallback: (PerformanceEvent) -> Unit
) {
    
    private var currentPlayback: PlaybackSession? = null
    private val stats = PlayerStatistics()
    private var bufferingStartTime: Long? = null
    
    data class PlaybackSession(
        val streamUrl: String,
        val startTime: Long,
        var firstFrameTime: Long? = null,
        val bufferingEvents: MutableList<BufferingEvent> = mutableListOf(),
        var currentResolution: VideoResolution? = null,
        val resolutionChanges: MutableList<ResolutionChange> = mutableListOf()
    )
    
    data class BufferingEvent(
        val startTime: Long,
        val endTime: Long,
        val durationMs: Long
    )
    
    data class ResolutionChange(
        val timestamp: Long,
        val from: VideoResolution,
        val to: VideoResolution
    )
    
    /**
     * ExoPlayer AnalyticsListener integration
     */
    fun createAnalyticsListener(): AnalyticsListener {
        return object : AnalyticsListener {
            override fun onPlaybackStateChanged(
                eventTime: AnalyticsListener.EventTime,
                state: Int
            ) {
                when (state) {
                    Player.STATE_READY -> {
                        if (currentPlayback == null) {
                            val uri = eventTime.timeline.getWindow(0, androidx.media3.common.Timeline.Window())
                                .mediaItem.localConfiguration?.uri.toString()
                            onPlaybackStart(uri)
                        }
                    }
                    Player.STATE_BUFFERING -> onBufferingStart()
                    Player.STATE_ENDED -> onPlaybackEnd()
                }
            }
            
            override fun onRenderedFirstFrame(
                eventTime: AnalyticsListener.EventTime,
                output: Any,
                renderTimeMs: Long
            ) {
                onFirstFrameRendered(renderTimeMs)
            }
            
            override fun onPlayerError(
                eventTime: AnalyticsListener.EventTime,
                error: PlaybackException
            ) {
                onPlaybackError(error)
            }
            
            override fun onVideoSizeChanged(
                eventTime: AnalyticsListener.EventTime,
                videoSize: VideoSize
            ) {
                onVideoSizeChanged(videoSize.width, videoSize.height)
            }
        }
    }
    
    fun onPlaybackStart(streamUrl: String) {
        currentPlayback = PlaybackSession(
            streamUrl = streamUrl,
            startTime = System.currentTimeMillis()
        )
        stats.totalPlaybacks++
    }
    
    fun onFirstFrameRendered(timeToFirstFrameMs: Long) {
        val playback = currentPlayback ?: return
        playback.firstFrameTime = System.currentTimeMillis()
        
        stats.timeToFirstFrameList.add(timeToFirstFrameMs)
        
        // Create event
        val event = PerformanceEvent.PlayerEvent(
            timestamp = System.currentTimeMillis(),
            screenName = "Player",
            userAction = null,
            streamUrl = playback.streamUrl,
            eventSubType = PlayerEventSubType.FIRST_FRAME,
            timeToFirstFrameMs = timeToFirstFrameMs
        )
        eventCallback(event)
    }
    
    fun onBufferingStart() {
        bufferingStartTime = System.currentTimeMillis()
    }
    
    fun onBufferingEnd(durationMs: Long) {
        val startTime = bufferingStartTime ?: return
        val endTime = System.currentTimeMillis()
        val duration = endTime - startTime
        
        bufferingStartTime = null
        
        val playback = currentPlayback ?: return
        playback.bufferingEvents.add(
            BufferingEvent(startTime, endTime, duration)
        )
        
        stats.totalBufferingEvents++
        stats.totalBufferingTimeMs += duration
        
        // Check if excessive
        if (duration > config.excessiveBufferingThresholdMs) {
            val event = PerformanceEvent.PlayerEvent(
                timestamp = System.currentTimeMillis(),
                screenName = "Player",
                userAction = null,
                streamUrl = playback.streamUrl,
                eventSubType = PlayerEventSubType.BUFFERING_EXCESSIVE,
                bufferingDurationMs = duration
            )
            eventCallback(event)
        }
    }
    
    fun onPlaybackError(error: PlaybackException) {
        val playback = currentPlayback ?: return
        
        stats.totalErrors++
        
        // [009 T062] PlaybackException real → incidente PLAYER dedicado (canal de erros),
        // além do evento de performance existente. type='player' é aceite pela constraint
        // check_type (BUG-007-A só bloqueia 'performance'). Dedupe: este é o ÚNICO canal
        // de incidente para o erro; o evento performance abaixo permanece estatística de
        // sessão (não incidente). Sem streamUrl/credenciais: apenas errorCode+message+context.
        try {
            val app = context.applicationContext as? MaxxApplication
            if (app != null) {
                com.mplayer.pro.core.monitoring.CrashMonitoringManager
                    .getInstance(context, app.di)
                    .captureException(
                        throwable = error,
                        severity = com.mplayer.pro.core.monitoring.models.ErrorSeverity.ERROR,
                        type = com.mplayer.pro.core.monitoring.models.ErrorType.PLAYER
                    )
            }
        } catch (_: Exception) {
            // Silent: incidente de player nunca pode quebrar a reprodução
        }
        
        val event = PerformanceEvent.PlayerEvent(
            timestamp = System.currentTimeMillis(),
            screenName = "Player",
            userAction = null,
            streamUrl = playback.streamUrl,
            eventSubType = PlayerEventSubType.ERROR,
            errorMessage = error.message,
            errorCode = error.errorCode
        )
        eventCallback(event)
    }
    
    fun onVideoSizeChanged(width: Int, height: Int) {
        val playback = currentPlayback ?: return
        val newResolution = VideoResolution(width, height)
        
        val oldResolution = playback.currentResolution
        if (oldResolution != null && oldResolution != newResolution) {
            playback.resolutionChanges.add(
                ResolutionChange(
                    timestamp = System.currentTimeMillis(),
                    from = oldResolution,
                    to = newResolution
                )
            )
            
            val event = PerformanceEvent.PlayerEvent(
                timestamp = System.currentTimeMillis(),
                screenName = "Player",
                userAction = null,
                streamUrl = playback.streamUrl,
                eventSubType = PlayerEventSubType.QUALITY_CHANGE,
                resolutionFrom = oldResolution,
                resolutionTo = newResolution
            )
            eventCallback(event)
        }
        
        playback.currentResolution = newResolution
    }
    
    fun onPlaybackStalled() {
        val playback = currentPlayback ?: return
        
        val event = PerformanceEvent.PlayerEvent(
            timestamp = System.currentTimeMillis(),
            screenName = "Player",
            userAction = null,
            streamUrl = playback.streamUrl,
            eventSubType = PlayerEventSubType.STALLED
        )
        eventCallback(event)
    }
    
    fun onPlaybackEnd() {
        currentPlayback = null
        bufferingStartTime = null
    }
    
    fun getStatistics(): PlayerStatistics = stats
    
    fun resetStatistics() {
        stats.totalPlaybacks = 0
        stats.totalBufferingEvents = 0
        stats.totalBufferingTimeMs = 0
        stats.totalErrors = 0
        stats.timeToFirstFrameList.clear()
    }
}

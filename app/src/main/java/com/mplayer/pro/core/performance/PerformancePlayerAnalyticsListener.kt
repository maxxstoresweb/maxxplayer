package com.mplayer.pro.core.performance

import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.exoplayer.analytics.AnalyticsListener

/**
 * Custom ExoPlayer AnalyticsListener for tracking player performance.
 */
class PerformancePlayerAnalyticsListener(
    private val playerMonitor: PlayerMonitor
) : AnalyticsListener {
    
    override fun onPlaybackStateChanged(
        eventTime: AnalyticsListener.EventTime,
        state: Int
    ) {
        when (state) {
            Player.STATE_READY -> {
                // Check if this is a new playback (position is 0)
                if (eventTime.currentPlaybackPositionMs == 0L) {
                    val uri = try {
                        eventTime.timeline.getWindow(0, androidx.media3.common.Timeline.Window())
                            .mediaItem.localConfiguration?.uri.toString()
                    } catch (e: Exception) {
                        "Unknown"
                    }
                    playerMonitor.onPlaybackStart(uri)
                }
            }
            Player.STATE_BUFFERING -> playerMonitor.onBufferingStart()
            Player.STATE_ENDED -> playerMonitor.onPlaybackEnd()
        }
    }
    
    override fun onRenderedFirstFrame(
        eventTime: AnalyticsListener.EventTime,
        output: Any,
        renderTimeMs: Long
    ) {
        playerMonitor.onFirstFrameRendered(renderTimeMs)
    }
    
    override fun onPlayerError(
        eventTime: AnalyticsListener.EventTime,
        error: PlaybackException
    ) {
        playerMonitor.onPlaybackError(error)
    }
    
    override fun onVideoSizeChanged(
        eventTime: AnalyticsListener.EventTime,
        videoSize: VideoSize
    ) {
        playerMonitor.onVideoSizeChanged(videoSize.width, videoSize.height)
    }
}

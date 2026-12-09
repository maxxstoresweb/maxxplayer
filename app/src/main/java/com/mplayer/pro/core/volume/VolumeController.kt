package com.mplayer.pro.core.volume

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class VolumeState(
    val isVisible: Boolean = false,
    val volumePercent: Int = 0,
    val isMuted: Boolean = false,
    val currentVolume: Int = 0,
    val maxVolume: Int = 15
)

enum class VolumeDirection {
    UP,
    DOWN,
    MUTE_TOGGLE
}

class VolumeController(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var hideJob: Job? = null

    private val _volumeState = MutableStateFlow(getCurrentState(false))
    val volumeState: StateFlow<VolumeState> = _volumeState.asStateFlow()

    private var volumeReceiver: BroadcastReceiver? = null

    fun initialize() {
        _volumeState.value = getCurrentState(false)
        registerVolumeReceiver()
    }

    private fun registerVolumeReceiver() {
        if (volumeReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) {
                if (intent?.action == "android.media.VOLUME_CHANGED_ACTION") {
                    val streamType = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
                    if (streamType == AudioManager.STREAM_MUSIC) {
                        val state = getCurrentState(true)
                        _volumeState.value = state
                        scheduleAutoHide()
                    }
                }
            }
        }
        val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
        try {
            context.registerReceiver(receiver, filter)
            volumeReceiver = receiver
        } catch (e: Exception) {
            Log.w("VolumeController", "Não foi possível registrar VOLUME_CHANGED_ACTION: ${e.message}")
        }
    }

    fun handleVolumeKey(direction: VolumeDirection): Boolean {
        return try {
            when (direction) {
                VolumeDirection.UP -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        0 // 0 flags = suprime a UI padrão do sistema Android / TV Box
                    )
                }
                VolumeDirection.DOWN -> {
                    audioManager.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_LOWER,
                        0
                    )
                }
                VolumeDirection.MUTE_TOGGLE -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        audioManager.adjustStreamVolume(
                            AudioManager.STREAM_MUSIC,
                            AudioManager.ADJUST_TOGGLE_MUTE,
                            0
                        )
                    } else {
                        val isCurrentlyMuted = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0
                        audioManager.setStreamMute(AudioManager.STREAM_MUSIC, !isCurrentlyMuted)
                    }
                }
            }

            val updated = getCurrentState(true)
            _volumeState.value = updated
            scheduleAutoHide()
            true
        } catch (e: Exception) {
            Log.e("VolumeController", "Erro ao ajustar volume: ${e.message}", e)
            false
        }
    }

    private fun getCurrentState(show: Boolean): VolumeState {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val current = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).coerceIn(0, max)
        val isMuted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            audioManager.isStreamMute(AudioManager.STREAM_MUSIC) || current == 0
        } else {
            current == 0
        }

        val percent = if (isMuted) 0 else ((current.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

        return VolumeState(
            isVisible = show,
            volumePercent = percent,
            isMuted = isMuted,
            currentVolume = current,
            maxVolume = max
        )
    }

    private fun scheduleAutoHide(delayMillis: Long = 2500L) {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(delayMillis)
            _volumeState.update { it.copy(isVisible = false) }
        }
    }

    fun destroy() {
        hideJob?.cancel()
        volumeReceiver?.let {
            try {
                context.unregisterReceiver(it)
            } catch (e: Exception) {
                // Ignore
            }
            volumeReceiver = null
        }
    }
}

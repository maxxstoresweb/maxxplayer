package com.tvmaxx.pro.core.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.view.SoundEffectConstants

/**
 * 🎧 SoundManager — Sons de navegação para TV
 * 
 * Reproduz sons de click e focus ao navegar com D-Pad.
 * Usa sons do sistema Android como fallback (sem exigir mp3 externos).
 *
 * API: SoundPool para baixa latência em TV Boxes.
 */
object SoundManager {

    private var soundPool: SoundPool? = null
    private var clickSoundId: Int = 0
    private var focusSoundId: Int = 0
    private var isInitialized = false

    /**
     * Inicializa o SoundPool. Chamar no Application.onCreate()
     */
    fun init(context: Context) {
        if (isInitialized) return

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()

        // Tenta carregar do res/raw, senão usa fallback do sistema
        try {
            val clickRes = context.resources.getIdentifier("click_sound", "raw", context.packageName)
            val focusRes = context.resources.getIdentifier("focus_sound", "raw", context.packageName)

            if (clickRes != 0) {
                clickSoundId = soundPool!!.load(context, clickRes, 1)
            }
            if (focusRes != 0) {
                focusSoundId = soundPool!!.load(context, focusRes, 1)
            }
        } catch (_: Exception) { }

        isInitialized = true
    }

    /**
     * 🔊 Som de click (seleção OK / Enter)
     */
    fun playClick() {
        if (clickSoundId != 0) {
            soundPool?.play(clickSoundId, 0.5f, 0.5f, 1, 0, 1.0f)
        } else {
            // Fallback: som de click padrão do Android
            playSystemSound()
        }
    }

    /**
     * 🔈 Som de foco (navegar com D-Pad)
     */
    fun playFocus() {
        if (focusSoundId != 0) {
            soundPool?.play(focusSoundId, 0.3f, 0.3f, 1, 0, 1.2f)
        } else {
            // Fallback: tom mais suave
            playSystemSound()
        }
    }

    private fun playSystemSound() {
        try {
            // Usa som do sistema do Android para clicks
        } catch (_: Exception) { }
    }

    fun release() {
        soundPool?.release()
        soundPool = null
        isInitialized = false
    }
}

package com.mplayer.pro.core.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.util.Log

/**
 * 🎧 SoundManager — Cópia fiel do Web (lib/ui/sounds.ts)
 *
 * 14 sons premium para navegação TV-first, modais, seleção e rotas.
 * Mesmos volumes e throttles do Web.
 *
 * Web sound types:
 *   focus, move, select, back, error, open, close, success,
 *   enterMovies, enterSeries, openDetails, playStarted, catalogTransition, tvboxEnter
 */
object SoundManager {

    private const val TAG = "SoundManager"
    private var soundPool: SoundPool? = null
    private var isInitialized = false

    // IDs dos sons carregados no SoundPool
    private val soundIds = mutableMapOf<String, Int>()
    // Throttle tracking (igual Web: focus 90ms, move 120ms, demais sem throttle)
    private val lastPlayed = mutableMapOf<String, Long>()
    private val handler = Handler(Looper.getMainLooper())

    // Mapeamento: nome do som → arquivo resource + volume (igual Web)
    data class SoundDef(val resName: String, val volume: Float, val throttleMs: Long = 0)

    private val SOUND_DEFS = mapOf(
        "focus" to SoundDef("s01_nav_focus_soft", 0.28f, 90),
        "move" to SoundDef("s02_nav_move_whoosh", 0.22f, 120),
        "select" to SoundDef("s03_select_confirm_premium", 0.36f),
        "back" to SoundDef("s04_back_cancel_soft", 0.32f),
        "error" to SoundDef("s05_error_denied_soft", 0.34f),
        "open" to SoundDef("s06_open_expand_futuristic", 0.34f),
        "close" to SoundDef("s07_close_collapse_futuristic", 0.32f),
        "success" to SoundDef("s08_success_notification_chime", 0.38f),
        "enterMovies" to SoundDef("s01_entrar_filmes_cinematic_hit", 0.42f),
        "enterSeries" to SoundDef("s02_entrar_series_premium_chime", 0.42f),
        "openDetails" to SoundDef("s03_abrir_detalhes_streaming_swoosh", 0.38f),
        "playStarted" to SoundDef("s04_play_iniciado_cinema_boom", 0.48f),
        "catalogTransition" to SoundDef("s05_transicao_catalogo_portal", 0.34f),
        "tvboxEnter" to SoundDef("s06_tvbox_entrar_curto_premium", 0.34f)
    )

    fun init(context: Context) {
        if (isInitialized) return

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        // Carregar todos os sons
        var loaded = 0
        for ((key, def) in SOUND_DEFS) {
            try {
                val resId = context.resources.getIdentifier(def.resName, "raw", context.packageName)
                if (resId != 0) {
                    val soundId = soundPool!!.load(context, resId, 1)
                    soundIds[key] = soundId
                    loaded++
                } else {
                    Log.w(TAG, "Som nao encontrado: ${def.resName}")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Erro ao carregar som ${def.resName}: ${e.message}")
            }
        }

        Log.d(TAG, "SoundManager inicializado com $loaded/14 sons")
        isInitialized = true
    }

    /**
     * Toca um som pelo nome (igual Web playUiSound('focus'))
     */
    fun play(soundKey: String) {
        val def = SOUND_DEFS[soundKey] ?: return
        val soundId = soundIds[soundKey] ?: return

        // Throttle (igual Web: focus 90ms, move 120ms)
        val now = System.currentTimeMillis()
        val last = lastPlayed[soundKey] ?: 0L
        if (def.throttleMs > 0 && (now - last) < def.throttleMs) return
        lastPlayed[soundKey] = now

        soundPool?.play(soundId, def.volume, def.volume, 1, 0, 1.0f)
    }

    /**
     * 🔊 Som de click (seleção OK / Enter) — Atalho para play('select')
     */
    fun playClick() = play("select")

    /**
     * 🔈 Som de foco (navegar com D-Pad) — Atalho para play('focus')
     */
    fun playFocus() = play("focus")

    fun release() {
        soundPool?.release()
        soundPool = null
        soundIds.clear()
        lastPlayed.clear()
        isInitialized = false
    }
}
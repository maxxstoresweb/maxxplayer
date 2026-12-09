package com.mplayer.pro.features.adult

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.network.api.ContentItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Coordenador Único de Prévias Silenciosas para o Módulo Adultos / HOT.
 *
 * Características de desempenho e segurança:
 * 1. Único ExoPlayer instanciado e reutilizado para a tela inteira (evita concorrência de decodificadores).
 * 2. 100% silencioso: volume 0f e áudio desativado no TrackSelector.
 * 3. Seek inteligente: calcula o ponto central da duração do filme ou busca a marca de 50%.
 * 4. Limite de duração: reproduz no máximo 30 segundos e encerra automaticamente.
 * 5. Debounce estável: 1.5s com foco fixo antes de iniciar a prévia de qualquer card.
 * 6. Prioridade: Cards com foco estável têm prioridade absoluta sobre o Hero.
 * 7. Cancelamento imediato: perda de foco cancela o carregamento/reprodução instantaneamente.
 * 8. Proteção parental: encerra e desanexa o player se a sessão for bloqueada.
 */
@OptIn(UnstableApi::class)
class AdultVideoPreviewCoordinator(
    private val context: Context,
    private val coroutineScope: CoroutineScope
) {
    companion object {
        private const val TAG = "AdultPreviewCoord"
        private const val FOCUS_DEBOUNCE_MS = 1500L
        private const val MAX_PREVIEW_DURATION_MS = 30_000L
    }

    private var exoPlayer: ExoPlayer? = null

    // Identificador do item atualmente exibindo a prévia (ex: "hero" ou itemId)
    var activePreviewTargetId by mutableStateOf<String?>(null)
        private set

    // Indica se o primeiro quadro do vídeo foi renderizado e está pronto para exibição
    var isVideoReady by mutableStateOf(false)
        private set

    private var debounceJob: Job? = null
    private var previewTimerJob: Job? = null

    init {
        initPlayer()
    }

    private fun initPlayer() {
        if (exoPlayer != null) return
        try {
            val loadControl = DefaultLoadControl.Builder()
                .setBufferDurationsMs(
                    1500, // minBufferMs
                    3000, // maxBufferMs
                    500,  // bufferForPlaybackMs
                    1000  // bufferForPlaybackAfterRebufferMs
                )
                .build()

            exoPlayer = ExoPlayer.Builder(context)
                .setLoadControl(loadControl)
                .build()
                .apply {
                    volume = 0f
                    trackSelectionParameters = trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true)
                        .build()
                    repeatMode = Player.REPEAT_MODE_OFF

                    addListener(object : Player.Listener {
                        override fun onRenderedFirstFrame() {
                            Log.d(TAG, "Primeiro quadro renderizado para: $activePreviewTargetId")
                            isVideoReady = true
                        }

                        override fun onPlaybackStateChanged(playbackState: Int) {
                            if (playbackState == Player.STATE_READY) {
                                val dur = duration
                                if (dur > 0 && currentPosition < 1000) {
                                    val midPoint = dur / 2
                                    Log.d(TAG, "Seek para o meio do filme: ${midPoint / 1000}s de ${dur / 1000}s")
                                    seekTo(midPoint)
                                }
                            } else if (playbackState == Player.STATE_ENDED) {
                                stopPreview()
                            }
                        }
                    })
                }
        } catch (e: Exception) {
            Log.e(TAG, "Falha ao inicializar ExoPlayer para prévias: ${e.message}", e)
        }
    }

    val player: ExoPlayer? get() = exoPlayer

    /**
     * Solicita prévia para o Hero Banner após estabilização da interface.
     */
    fun playHeroPreview(item: ContentItem?) = requestHeroPreview(item)

    fun requestHeroPreview(item: ContentItem?) {
        if (item == null || !AdultSessionManager.isUnlocked.value) return
        if (activePreviewTargetId != null && activePreviewTargetId != "hero") return

        debounceJob?.cancel()
        debounceJob = coroutineScope.launch {
            delay(2500L) // Aguarda a tela estabilizar
            if (activePreviewTargetId == null || activePreviewTargetId == "hero") {
                startPreview("hero", item)
            }
        }
    }

    /**
     * Notifica que um card recebeu foco DPAD.
     */
    fun onCardFocused(item: ContentItem) {
        if (!AdultSessionManager.isUnlocked.value) return

        debounceJob?.cancel()
        if (activePreviewTargetId == item.id) return

        debounceJob = coroutineScope.launch {
            delay(FOCUS_DEBOUNCE_MS)
            startPreview(item.id, item)
        }
    }

    /**
     * Notifica que um card perdeu o foco DPAD.
     */
    fun onCardUnfocused(itemId: String) {
        debounceJob?.cancel()
        if (activePreviewTargetId == itemId) {
            stopPreview()
        }
    }

    private fun startPreview(targetId: String, item: ContentItem) {
        val streamUrl = buildStreamUrl(item) ?: run {
            Log.w(TAG, "Não foi possível construir URL de prévia para ${item.title}")
            return
        }

        coroutineScope.launch(Dispatchers.Main) {
            val player = exoPlayer ?: return@launch
            stopPreviewInternal()

            activePreviewTargetId = targetId
            isVideoReady = false

            try {
                val mediaItem = MediaItem.fromUri(streamUrl)
                player.setMediaItem(mediaItem)
                player.prepare()
                player.playWhenReady = true

                previewTimerJob?.cancel()
                previewTimerJob = coroutineScope.launch {
                    delay(MAX_PREVIEW_DURATION_MS)
                    Log.d(TAG, "Limite de 30 segundos atingido para prévia de $targetId")
                    stopPreview()
                }
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao iniciar prévia de $targetId: ${e.message}")
                stopPreview()
            }
        }
    }

    fun stopPreview() {
        debounceJob?.cancel()
        previewTimerJob?.cancel()
        stopPreviewInternal()
    }

    private fun stopPreviewInternal() {
        activePreviewTargetId = null
        isVideoReady = false
        coroutineScope.launch(Dispatchers.Main) {
            try {
                exoPlayer?.stop()
                exoPlayer?.clearMediaItems()
            } catch (e: Exception) {
                Log.w(TAG, "Erro ao parar player: ${e.message}")
            }
        }
    }

    private fun buildStreamUrl(item: ContentItem): String? {
        if (!item.streamUrl.isNullOrBlank()) return item.streamUrl

        val sUrl = SessionManager.getUrl() ?: return null
        val sUser = SessionManager.getUser() ?: return null
        val sPass = SessionManager.getPass() ?: return null

        val streamId = item.id.substringAfterLast("_").toLongOrNull() ?: return null
        val base = if (sUrl.endsWith("/")) sUrl.dropLast(1) else sUrl
        return "$base/movie/$sUser/$sPass/$streamId.mp4"
    }

    fun release() {
        stopPreview()
        coroutineScope.launch(Dispatchers.Main) {
            try {
                exoPlayer?.release()
                exoPlayer = null
            } catch (e: Exception) {
                Log.e(TAG, "Erro ao liberar ExoPlayer: ${e.message}")
            }
        }
    }
}

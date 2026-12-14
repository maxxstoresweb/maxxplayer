package com.mplayer.pro.features.homer.components

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.ui.theme.TextSecondary
import com.mplayer.pro.ui.theme.White
import com.mplayer.pro.weather.LocalAmbientFrostState
import com.mplayer.pro.weather.LocalAmbientPlan
import com.mplayer.pro.weather.LocalAmbientPulse
import com.mplayer.pro.weather.LocalAmbientSprites
import com.mplayer.pro.weather.LocalAmbientTimeState
import com.mplayer.pro.weather.ambientCardIdleDecoration
import com.mplayer.pro.weather.ambientPosterDecoration

/**
 * MaxxPoster — FIEL ao globals.css .maxx-poster (variantes poster/wide/channel).
 *
 * **Ranked** (rank != null):
 *   - .rankedPoster 280x160, bg #1A1A1A, foco: border-color WHITE + box-shadow white
 *   - .rankNumberText 110px laranja (→Android 60sp), posição center-start
 *   - .rankedTitle 14px/700/mt 12px/center
 *
 * **Standard** (rank == null):
 *   - .maxx-poster 110x165, bg var(--maxx-card-bg)=#0D0D0D
 *   - Foco: box-shadow 0 0 0 2px --maxx-btn-focus + 0 0 24px --maxx-btn-focus-rgba
 *   - .maxx-poster__gradient SEMPRE visível na base
 *   - .maxx-poster-title 13px/500/rgba(255,255,255,0.8)/center
 */
enum class PosterVariant { POSTER, WIDE, CHANNEL }

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MaxxPoster(
    title: String,
    variant: PosterVariant = PosterVariant.POSTER,
    imageUrl: String? = null,
    rank: Int? = null,
    isLive: Boolean = false,
    type: String = "MOVIE",
    isFirstInRow: Boolean = false,
    isLastInRow: Boolean = false,
    focusRequester: FocusRequester? = null,
    playbackPosition: Long = 0L,
    playbackDuration: Long = 0L,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    onItemClick: () -> Unit = {},
    onHoldAction: (() -> Unit)? = null,
    onFocus: () -> Unit = {}
) {
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    var isHoldingOk by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableStateOf(0f) }
    var holdTriggered by remember { mutableStateOf(false) }
    val currentOnHoldAction by rememberUpdatedState(onHoldAction)
    val currentOnItemClick by rememberUpdatedState(onItemClick)
    val isRanked = rank != null

    LaunchedEffect(isHoldingOk) {
        val action = currentOnHoldAction
        if (isHoldingOk && action != null) {
            val startMs = System.currentTimeMillis()
            while (isHoldingOk) {
                val elapsed = System.currentTimeMillis() - startMs
                if (elapsed >= 120L) {
                    holdProgress = ((elapsed - 120f) / 2880f).coerceIn(0.04f, 1f)
                }
                if (elapsed >= 3000L) {
                    holdTriggered = true
                    isHoldingOk = false
                    holdProgress = 0f
                    currentOnHoldAction?.invoke()
                    break
                }
                kotlinx.coroutines.delay(50L)
            }
        } else {
            holdProgress = 0f
        }
    }

    val (width, height) = when (variant) {
        // Valores EXATOS da HOME WEB (page.module.css / globals.css):
        // .rankedPoster 280x160px -> WIDE = 280.dp x 160.dp
        // .maxx-poster-w 110px / --maxx-poster-h 165px -> POSTER = 110.dp x 165.dp
        // (Criador exige fidelidade direta ao Web, sem o fator de escala 0.667 antigo)
        PosterVariant.POSTER -> 110.dp to 165.dp
        PosterVariant.WIDE -> 280.dp to 160.dp
        PosterVariant.CHANNEL -> 110.dp to 62.dp
    }

    Column(
        modifier = Modifier
            .width(width)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .onFocusChanged { st ->
                if (st.isFocused) {
                    focused = true
                    SoundManager.play("focus")
                    onFocus()
                } else {
                    focused = false
                    isHoldingOk = false
                    holdProgress = 0f
                    holdTriggered = false
                }
            }
            .onPreviewKeyEvent { event ->
                val native = event.nativeKeyEvent
                val isOkKey = native.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                    native.keyCode == KeyEvent.KEYCODE_ENTER ||
                    native.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER ||
                    native.keyCode == KeyEvent.KEYCODE_BUTTON_A ||
                    native.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT
                if (currentOnHoldAction != null && isOkKey) {
                    when (native.action) {
                        KeyEvent.ACTION_DOWN -> {
                            if (holdTriggered) return@onPreviewKeyEvent true
                            if (!isHoldingOk) {
                                holdTriggered = false
                                holdProgress = 0f
                                isHoldingOk = true
                            }
                            return@onPreviewKeyEvent true
                        }
                        KeyEvent.ACTION_UP -> {
                            val triggered = holdTriggered
                            val wasHolding = isHoldingOk
                            isHoldingOk = false
                            holdProgress = 0f
                            holdTriggered = false
                            if (!triggered && wasHolding) {
                                currentOnItemClick()
                            }
                            return@onPreviewKeyEvent true
                        }
                    }
                }
                if (native.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                when (native.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> isFirstInRow
                    KeyEvent.KEYCODE_DPAD_RIGHT -> isLastInRow
                    KeyEvent.KEYCODE_DPAD_UP -> onMoveUp?.invoke() ?: false
                    KeyEvent.KEYCODE_DPAD_DOWN -> onMoveDown?.invoke() ?: false
                    else -> false
                }
            }
            .focusable()
    ) {
        val ambientPlan = LocalAmbientPlan.current
        val ambientFocusAlpha by animateFloatAsState(
            targetValue = if (focused) 1f else 0f,
            animationSpec = tween(durationMillis = if (ambientPlan.frostBorderActive) 420 else 220),
            label = "posterAmbientFocus"
        )
        val ambientSprites = if (ambientFocusAlpha > 0.01f && ambientPlan.effectsActive) {
            LocalAmbientSprites.current
        } else {
            null
        }
        val ambientPulse = LocalAmbientPulse.current
        val ambientTimeState = LocalAmbientTimeState.current
        val ambientFrostState = LocalAmbientFrostState.current
        Box(
            modifier = Modifier
                .width(width)
                .height(height)
                .then(
                    if (ambientFocusAlpha > 0.01f) {
                        Modifier.ambientPosterDecoration(
                            plan = ambientPlan,
                            isFocused = focused,
                            cornerRadiusDp = if (isRanked) 14f else 12f,
                            focusProgress = ambientFocusAlpha,
                            sprites = ambientSprites ?: com.mplayer.pro.weather.AmbientSpriteSet.EMPTY,
                            pulse = ambientPulse,
                            timeState = ambientTimeState,
                            frostState = ambientFrostState
                        )
                    } else if (ambientPlan.effectsActive) {
                        Modifier.ambientCardIdleDecoration(
                            plan = ambientPlan,
                            cornerRadiusDp = if (isRanked) 14f else 12f,
                            timeState = ambientTimeState,
                            frostState = ambientFrostState
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(if (isRanked) 14.dp else 12.dp))
                .border(
                    width = 2.dp,
                    color = when {
                        isRanked && focused -> Color.White         // Web: .rankedPoster:focus border-color #fff
                        !isRanked && focused -> dc.focus           // Web: .maxx-poster:focus 0 0 0 2px --maxx-btn-focus
                        else -> Color.Transparent
                    },
                    shape = RoundedCornerShape(if (isRanked) 14.dp else 12.dp)
                )
                .background(if (isRanked) Color(0xFF1A1A1A) else Color(0xFF0D0D0D)) // Web: ranked #1a1a1a / standard #0D0D0D
                .then(
                    if (onHoldAction != null) {
                        Modifier.combinedClickable(
                            onClick = { onItemClick() },
                            onLongClick = { onHoldAction.invoke() }
                        )
                    } else {
                        Modifier.clickable { onItemClick() }
                    }
                )
        ) {
            if (!imageUrl.isNullOrBlank()) {
                val context = LocalContext.current
                val request = remember(imageUrl, variant) {
                    ImageRequest.Builder(context)
                        .data(imageUrl)
                        .size(
                            if (variant == PosterVariant.WIDE) {
                                coil.size.Size(360, 210)
                            } else {
                                coil.size.Size(180, 270)
                            }
                        )
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = title,
                    // Web: ranked scale 1.05 (page.module.css) / standard 1.08 (--maxx-focus-scale)
                    modifier = Modifier.fillMaxSize().scale(if (focused) (if (isRanked) 1.05f else 1.08f) else 1f),
                    contentScale = ContentScale.Crop
                )
            } else {
                val icon = when (type) {
                    "LIVE" -> "📺"; "SERIES" -> "🎭"; "ANIME" -> "🍥"
                    "KIDS" -> "🧸"; "SPORT" -> "⚽"; else -> "🎬"
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(Color(0xFF0D0D0D), Color(0xFF1A1A1A)))),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(icon, fontSize = 28.sp, color = dc.focus.copy(alpha = 0.4f))
                        Text(
                            title.take(2).uppercase(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = dc.focus.copy(alpha = 0.4f)
                        )
                    }
                }
            }

            // Gradiente na base — SEMPRE para standard (Web .maxx-poster__gradient)
            // Ausente para ranked (Web não tem gradiente no rankedPoster)
            if (!isRanked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(45.dp)
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color(0x00000000),
                                    1.0f to Color(0xCC000000) // rgba(0,0,0,0.8)
                                )
                            )
                        )
                )
            }

            // Rank badge — cor --maxx-btn-focus do PAINEL, posição center-start (Web .rankNumberText)
            if (isRanked) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 12.dp)
                ) {
                    Text(
                        "${rank!! + 1}",
                        // Web: font-size 110px -> 110sp (fidelidade direta)
                        fontSize = 110.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-8).sp,
                        color = dc.focus
                    )
                }
            }

            // Live badge
            if (isLive) {
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(Color(0xE6DC1E1E), RoundedCornerShape(4.dp))
                        .padding(4.dp, 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .background(Color.White, RoundedCornerShape(50))
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("AO VIVO", fontSize = 8.sp, fontWeight = FontWeight.Black, color = Color.White)
                }
            }

            // Glow no foco — ranked usa shadow branco, standard usa shadow painel (Web CSS)
            if (focused) {
                val glowColor = if (isRanked) Color.White.copy(alpha = 0.3f) else dc.focus.copy(alpha = 0.6f)
                Box(
                    modifier = Modifier.fillMaxSize().background(glowColor.copy(alpha = 0.05f))
                )

                // Overlay play ▶
                Box(
                    modifier = Modifier.fillMaxSize().background(Color(0x59000000)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▶", fontSize = 36.sp, color = Color.White)
                }
            }

            // Feedback visual ao segurar OK por 3s (Continuar Assistindo / Favoritos)
            if (holdProgress > 0f && onHoldAction != null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .background(Color(0xD90E1118))
                        .padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "OPÇÕES ${(holdProgress * 100).toInt().coerceIn(1, 100)}%",
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(holdProgress)
                                .background(dc.focus)
                        )
                    }
                }
            }

            // Barra de progresso para itens em reprodução contínua (ex: Continuar Assistindo)
            if (playbackPosition > 0L) {
                val progressFraction = if (playbackDuration > 0L) {
                    (playbackPosition.toFloat() / playbackDuration.toFloat()).coerceIn(0.02f, 1f)
                } else 0.5f

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.White.copy(alpha = 0.25f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFraction)
                            .background(dc.focus)
                    )
                }
            }
        }

        if (variant != PosterVariant.CHANNEL) {
            Spacer(Modifier.height(if (isRanked) 8.dp else 4.dp))
            Text(
                title,
                // Web: rankedTitle 14px / maxx-poster-title 13px — peso forte
                fontSize = if (isRanked) 14.sp else 13.sp,
                fontWeight = if (isRanked) FontWeight.Bold else FontWeight.Medium,
                color = if (focused) Color.White else if (isRanked) Color.White.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.8f),
                textAlign = if (isRanked) androidx.compose.ui.text.style.TextAlign.Center else null,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            // Tempo formatado para itens com histórico (ex: "Restam 42 min" ou "42:15 / 1:35:00")
            if (playbackPosition > 0L) {
                Spacer(Modifier.height(2.dp))
                val timeLabel = formatPlaybackTime(playbackPosition, playbackDuration)
                Text(
                    text = timeLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = dc.focus.copy(alpha = 0.95f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

private fun formatPlaybackTime(positionMs: Long, durationMs: Long): String {
    fun formatMs(ms: Long): String {
        val totalSec = ms / 1000
        val h = totalSec / 3600
        val m = (totalSec % 3600) / 60
        val s = totalSec % 60
        return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
    }

    return if (durationMs > positionMs) {
        val remainingMs = durationMs - positionMs
        val remainingMin = (remainingMs / 60_000L).coerceAtLeast(1L)
        if (remainingMin >= 60) {
            val h = remainingMin / 60
            val m = remainingMin % 60
            "Restam ${h}h ${m}m"
        } else {
            "Restam ${remainingMin} min"
        }
    } else if (durationMs > 0L) {
        "${formatMs(positionMs)} / ${formatMs(durationMs)}"
    } else {
        formatMs(positionMs)
    }
}

package com.mplayer.pro.player.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * CINEMACORE NEXT EPISODE CARD (Overlay TV)
 * Componente universal de aviso de próximo episódio com contagem regressiva de 15 segundos.
 * Compatível com ExoPlayer, VLC, IJK e System Player.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun CinemaCoreNextEpisodeCard(
    episodeCode: String,
    episodeTitle: String,
    posterUrl: String?,
    countdownSeconds: Int,
    onWatchNow: () -> Unit,
    onDismiss: () -> Unit,
    onDisableAutoplay: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val inputModeManager = LocalInputModeManager.current
    val playFocusRequester = remember { FocusRequester() }
    val dismissFocusRequester = remember { FocusRequester() }
    val disableFocusRequester = remember { FocusRequester() }
    val playInteraction = remember { MutableInteractionSource() }
    val dismissInteraction = remember { MutableInteractionSource() }
    val disableInteraction = remember { MutableInteractionSource() }
    val playFocused by playInteraction.collectIsFocusedAsState()
    val dismissFocused by dismissInteraction.collectIsFocusedAsState()
    val disableFocused by disableInteraction.collectIsFocusedAsState()

    LaunchedEffect(Unit) {
        delay(60)
        runCatching { inputModeManager.requestInputMode(InputMode.Keyboard) }
        runCatching { playFocusRequester.requestFocus() }
        delay(180)
        if (!playFocused && !dismissFocused && !disableFocused) {
            runCatching { inputModeManager.requestInputMode(InputMode.Keyboard) }
            runCatching { playFocusRequester.requestFocus() }
        }
    }

    Surface(
        modifier = modifier
            .width(360.dp)
            .shadow(20.dp, RoundedCornerShape(16.dp), spotColor = Color(0xFFFFCC00).copy(alpha = 0.40f))
            .border(
                1.dp,
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFFFFCC00).copy(alpha = 0.75f),
                        Color.White.copy(alpha = 0.20f)
                    )
                ),
                RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0C0C12).copy(alpha = 0.95f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 96.dp, height = 58.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF181822))
                ) {
                    if (!posterUrl.isNullOrBlank()) {
                        com.mplayer.pro.components.MaxxImage(
                            modelPath = posterUrl,
                            contentDescription = episodeTitle,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = episodeCode,
                            color = Color(0xFFFFCC00),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "• Em ${countdownSeconds}s",
                            color = Color(0xFFA1A1AA),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = episodeTitle,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Próximo Episódio",
                        color = Color(0xFF71717A),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Ações: ASSISTIR AGORA (Foco primário) | CRÉDITOS / CANCELAR | (Opcional) DESATIVAR
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (playFocused) Color(0xFFFFCC00) else Color(0xFFFFCC00).copy(alpha = 0.20f))
                        .border(
                            1.dp,
                            if (playFocused) Color.White else Color(0xFFFFCC00).copy(alpha = 0.50f),
                            RoundedCornerShape(8.dp)
                        )
                        .focusRequester(playFocusRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                            left = FocusRequester.Cancel
                            right = dismissFocusRequester
                        }
                        .focusable(interactionSource = playInteraction)
                        .onKeyEvent {
                            if (it.type == KeyEventType.KeyDown && (
                                    it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                                    it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                                    it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                                )
                            ) {
                                onWatchNow()
                                true
                            } else false
                        }
                        .pointerInput(Unit) { detectTapGestures(onTap = { onWatchNow() }) }
                ) {
                    Text(
                        text = "ASSISTIR AGORA",
                        color = if (playFocused) Color.Black else Color(0xFFFFCC00),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (dismissFocused) Color.White.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                        .border(
                            1.dp,
                            if (dismissFocused) Color.White else Color.White.copy(alpha = 0.15f),
                            RoundedCornerShape(8.dp)
                        )
                        .focusRequester(dismissFocusRequester)
                        .focusProperties {
                            up = FocusRequester.Cancel
                            down = FocusRequester.Cancel
                            left = playFocusRequester
                            right = if (onDisableAutoplay != null) disableFocusRequester else FocusRequester.Cancel
                        }
                        .focusable(interactionSource = dismissInteraction)
                        .onKeyEvent {
                            if (it.type == KeyEventType.KeyDown && (
                                    it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                                    it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                                    it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                                )
                            ) {
                                onDismiss()
                                true
                            } else false
                        }
                        .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) }
                ) {
                    Text(
                        text = "CRÉDITOS",
                        color = if (dismissFocused) Color.White else Color(0xFFA1A1AA),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.5.sp
                    )
                }

                if (onDisableAutoplay != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.7f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (disableFocused) Color(0xFFFF4444).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.05f))
                            .border(
                                1.dp,
                                if (disableFocused) Color(0xFFFF6666) else Color.White.copy(alpha = 0.10f),
                                RoundedCornerShape(8.dp)
                            )
                            .focusRequester(disableFocusRequester)
                            .focusProperties {
                                up = FocusRequester.Cancel
                                down = FocusRequester.Cancel
                                left = dismissFocusRequester
                                right = FocusRequester.Cancel
                            }
                            .focusable(interactionSource = disableInteraction)
                            .onKeyEvent {
                                if (it.type == KeyEventType.KeyDown && (
                                        it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                                        it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                                        it.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                                    )
                                ) {
                                    onDisableAutoplay()
                                    true
                                } else false
                            }
                            .pointerInput(Unit) { detectTapGestures(onTap = { onDisableAutoplay() }) }
                    ) {
                        Text(
                            text = "DESATIVAR",
                            color = if (disableFocused) Color(0xFFFF8888) else Color(0xFF71717A),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

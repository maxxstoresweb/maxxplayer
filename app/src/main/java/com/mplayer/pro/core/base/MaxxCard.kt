package com.mplayer.pro.core.base

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mplayer.pro.core.constants.Dimens
import com.mplayer.pro.ui.theme.CardBg
import com.mplayer.pro.ui.theme.NeonMaxxOrange
import com.mplayer.pro.ui.theme.NeonFocusGlow
import com.mplayer.pro.ui.theme.White
import com.mplayer.pro.ui.theme.SecondaryBackground
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.BoxScope
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.core.utils.focusRing

/**
 * Card focável para TV — D-Pad ready.
 * ✅ PADRÃO WEB: border laranja + glow laranja #FC5F16 no focus (não branco)
 *
 * Ordem dos modifiers é CRÍTICA para TV:
 * 1. onFocusChanged (detectar foco)
 * 2. onKeyEvent (capturar ENTER/DPAD_CENTER)
 * 3. focusable (habilitar recebimento de foco)
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MaxxCard(
    modifier: Modifier = Modifier,
    width: Dp = Dimens.CardWidth,
    height: Dp = Dimens.CardHeight,
    onClick: () -> Unit,
    onFocus: () -> Unit = {},
    focusColor: Color = NeonMaxxOrange,
    focusGlowColor: Color = NeonMaxxOrange.copy(alpha = 0.5f),
    content: @Composable BoxScope.() -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) Dimens.FocusScale else 1f, label = "scale")

    Box(
        modifier = modifier
            .size(width, height)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged {
                if (it.isFocused && !wasFocused) {
                    SoundManager.playFocus()
                }
                isFocused = it.isFocused
                wasFocused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .onKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            SoundManager.playClick()
                            onClick()
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable()
            .padding(4.dp)
    ) {
            Card(
                modifier = Modifier
                    .fillMaxSize()
                    .focusRing(
                        isFocused = isFocused,
                        color = NeonMaxxOrange,
                        cornerRadius = Dimens.CornerRadius,
                        strokeWidth = 2.5.dp
                    )
                    .shadow(
                    elevation = if (isFocused) 16.dp else 3.dp,
                    shape = RoundedCornerShape(Dimens.CornerRadius),
                    ambientColor = if (isFocused) NeonMaxxOrange.copy(alpha = 0.5f) else Color.Transparent, // ✅ Glow laranja (igual Web .glowActive)
                    spotColor = if (isFocused) NeonMaxxOrange.copy(alpha = 0.5f) else Color.Transparent
                ),
            shape = RoundedCornerShape(Dimens.CornerRadius),
            colors = CardDefaults.cardColors(containerColor = CardBg)
        ) {
            Box(Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}
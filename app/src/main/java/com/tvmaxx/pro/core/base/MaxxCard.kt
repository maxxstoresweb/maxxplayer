package com.tvmaxx.pro.core.base

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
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
import com.tvmaxx.pro.core.constants.Dimens
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.NeonMaxxOrange
import com.tvmaxx.pro.ui.theme.NeonFocusGlow
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.ui.theme.SecondaryBackground
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.BoxScope
import com.tvmaxx.pro.core.utils.SoundManager

/**
 * Card focável para TV — D-Pad ready.
 * 
 * Ordem dos modifiers é CRÍTICA para TV:
 * 1. onFocusChanged (detectar foco)
 * 2. onKeyEvent (capturar ENTER/DPAD_CENTER)
 * 3. focusable (habilitar recebimento de foco)
 * 
 * NUNCA usar .clickable() como principal em TV — ele captura
 * o foco e impede a navegação D-Pad vertical.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MaxxCard(
    modifier: Modifier = Modifier,
    width: Dp = Dimens.CardWidth,
    height: Dp = Dimens.CardHeight,
    onClick: () -> Unit,
    onFocus: () -> Unit = {},
    focusColor: Color = MaterialTheme.colorScheme.primary,
    focusGlowColor: Color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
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
            // 1. Detectar mudança de foco (glow, scale, background)
            .onFocusChanged { focusState ->
                if (focusState.isFocused && !wasFocused) {
                    SoundManager.playFocus()
                }
                isFocused = focusState.isFocused
                wasFocused = focusState.isFocused
                if (focusState.isFocused) onFocus()
            }
            // 2. Capturar ENTER / DPAD_CENTER para selecionar
            .onKeyEvent { keyEvent ->
                if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            SoundManager.playClick()
                            onClick()
                            true // Consumir o evento
                        }
                        else -> false // Deixar D-Pad UP/DOWN/LEFT/RIGHT passar
                    }
                } else {
                    false
                }
            }
            // 3. TORNAR FOCÁVEL — sem isso o D-Pad ignora o card
            .focusable()
            .padding(4.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    width = if (isFocused) 3.dp else 0.dp,
                    color = if (isFocused) focusColor else Color.Transparent,
                    shape = RoundedCornerShape(8.dp)
                )
                .graphicsLayer {
                    if (isFocused) {
                        shadowElevation = 20f
                    }
                },
            shape = RoundedCornerShape(Dimens.CornerRadius),
            colors = CardDefaults.cardColors(
                containerColor = SecondaryBackground
            )
        ) {
            Box(Modifier.fillMaxSize()) {
                content()
            }
        }
    }
}

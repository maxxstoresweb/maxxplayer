package com.mplayer.pro.features.adult.components

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/**
 * Teclado numerico visual 3x4 nativo para Android TV (DPAD).
 * Reproduz fielmente a interface do MAXX Web:
 * - 4 slots indicadores (dots) com efeito neon/glow magenta/rosa.
 * - Grade 3x4: [1,2,3], [4,5,6], [7,8,9], [LIMPAR, 0, VOLTAR].
 * - Foco inicial centralizado na tecla 5 para navegacao ergonomica via controle remoto.
 */
@Composable
fun AdultPinPad(
    pin: String,
    isError: Boolean,
    onDigitClick: (String) -> Unit,
    onClearClick: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val key5FocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(150)
        try {
            key5FocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Indicadores dos 4 Digitos (Dots)
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(bottom = 24.dp)
        ) {
            for (i in 0 until 4) {
                val isFilled = pin.length > i
                val dotBorderColor = when {
                    isError -> Color(0xFFFF2A6D)
                    isFilled -> Color(0xFFFF007F)
                    else -> Color.White.copy(alpha = 0.25f)
                }
                val dotBgColor = when {
                    isError -> Color(0x33FF2A6D)
                    isFilled -> Color(0x22FF007F)
                    else -> Color(0x11FFFFFF)
                }

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(dotBgColor)
                        .border(2.dp, dotBorderColor, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (isFilled) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(Color.White, Color(0xFFFF007F))
                                    )
                                )
                        )
                    }
                }
            }
        }

        // Mensagem de Erro
        if (isError) {
            Text(
                text = "PIN INCORRETO. TENTE NOVAMENTE.",
                color = Color(0xFFFF2A6D),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        } else {
            Spacer(modifier = Modifier.height(30.dp))
        }

        // Teclado Numerico 3x4
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("LIMPAR", "0", "VOLTAR")
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            for (row in rows) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (key in row) {
                        val isSpecial = key == "LIMPAR" || key == "VOLTAR"
                        val isKey5 = key == "5"

                        PinKeyButton(
                            text = key,
                            isSpecial = isSpecial,
                            focusRequester = if (isKey5) key5FocusRequester else null,
                            onClick = {
                                when (key) {
                                    "LIMPAR" -> onClearClick()
                                    "VOLTAR" -> onBackClick()
                                    else -> onDigitClick(key)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    text: String,
    isSpecial: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    var buttonModifier = Modifier
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .width(if (isSpecial) 100.dp else 78.dp)
        .height(58.dp)
        .scale(if (isFocused) 1.08f else 1.0f)
        .clip(RoundedCornerShape(12.dp))
        .background(
            when {
                isFocused -> Brush.horizontalGradient(listOf(Color(0xFFFF007F), Color(0xFFFF5252)))
                isSpecial -> Brush.horizontalGradient(listOf(Color(0x33333333), Color(0x22222222)))
                else -> Brush.horizontalGradient(listOf(Color(0x25FFFFFF), Color(0x15FFFFFF)))
            }
        )
        .border(
            width = if (isFocused) 2.dp else 1.dp,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.15f),
            shape = RoundedCornerShape(12.dp)
        )
        .focusable(interactionSource = interactionSource)
        .onKeyEvent { keyEvent ->
            if (keyEvent.type == KeyEventType.KeyDown &&
                (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                 keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER ||
                 keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
            ) {
                onClick()
                true
            } else false
        }

    Box(
        modifier = buttonModifier,
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isFocused) Color.White else if (isSpecial) Color(0xFFFF80AB) else Color.White.copy(alpha = 0.9f),
            fontSize = if (isSpecial) 12.sp else 22.sp,
            fontWeight = if (isFocused || isSpecial) FontWeight.Black else FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

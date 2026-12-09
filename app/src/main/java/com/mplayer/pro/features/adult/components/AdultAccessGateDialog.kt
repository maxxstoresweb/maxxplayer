package com.mplayer.pro.features.adult.components

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mplayer.pro.features.adult.AdultSessionManager
import kotlinx.coroutines.delay

/**
 * Dialog Modal em Compose TV para autenticacao do Modulo Adultos / HOT.
 * Segue o fluxo oficial do MAXX Web:
 * 1. PASSO 1 (Aviso Previo 18+): 3 cards informativos em neon rosa/magenta,
 *    com foco no botao "CONTINUAR PARA PIN" e opcao "VOLTAR".
 * 2. PASSO 2 (Teclado Numerico 3x4): Numpad visual com foco inicial no digito 5,
 *    validando contra o PIN parental oficial do SessionManager.
 */
@Composable
fun AdultAccessGateDialog(
    onDismiss: () -> Unit,
    onUnlocked: () -> Unit
) {
    var step by remember { mutableStateOf("warning") } // "warning" | "pin"
    var pin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    val continueFocusRequester = remember { FocusRequester() }

    LaunchedEffect(step) {
        if (step == "warning") {
            delay(150)
            try {
                continueFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .onKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown) {
                        when (event.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                                if (step == "pin") {
                                    step = "warning"
                                    pin = ""
                                    isError = false
                                } else {
                                    onDismiss()
                                }
                                true
                            }
                            // Suporte a teclado fisico ou controle numerico
                            KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_2,
                            KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_5,
                            KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_8,
                            KeyEvent.KEYCODE_9 -> {
                                if (step == "pin" && pin.length < 4) {
                                    isError = false
                                    pin += (event.nativeKeyEvent.keyCode - KeyEvent.KEYCODE_0).toString()
                                    if (pin.length == 4) {
                                        if (AdultSessionManager.verifyPin(pin)) {
                                            onUnlocked()
                                        } else {
                                            isError = true
                                            pin = ""
                                        }
                                    }
                                }
                                true
                            }
                            KeyEvent.KEYCODE_DEL -> {
                                if (step == "pin" && pin.isNotEmpty()) {
                                    pin = pin.dropLast(1)
                                    isError = false
                                }
                                true
                            }
                            else -> false
                        }
                    } else false
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(620.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF0D0D14))
                    .border(
                        width = 2.dp,
                        brush = Brush.verticalGradient(
                            listOf(Color(0xFFFF007F), Color(0x33FF007F))
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(32.dp)
            ) {
                if (step == "warning") {
                    // PASSO 1: AVISO PREVIO 18+
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Badge 18+
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.horizontalGradient(listOf(Color(0xFFFF007F), Color(0xFFFF5252))))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "18+ EXCLUSIVO",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "AVISO DE CONTEÚDO ADULTO",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Esta seção é destinada exclusivamente ao público adulto. O acesso requer a senha de controle parental.",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        // 3 Warning Cards Neon (Fidelidade ao Web)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            WarningCard(
                                title = "Explícito",
                                desc = "Contém material sensível",
                                modifier = Modifier.weight(1f)
                            )
                            WarningCard(
                                title = "Protegido",
                                desc = "PIN parental obrigatório",
                                modifier = Modifier.weight(1f)
                            )
                            WarningCard(
                                title = "Temporário",
                                desc = "Bloqueio automático",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(32.dp))

                        // Acoes: Continuar para PIN e Voltar
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            GateActionButton(
                                text = "CONTINUAR PARA PIN",
                                isPrimary = true,
                                focusRequester = continueFocusRequester,
                                onClick = { step = "pin" },
                                modifier = Modifier.weight(1.5f)
                            )

                            GateActionButton(
                                text = "VOLTAR",
                                isPrimary = false,
                                focusRequester = null,
                                onClick = onDismiss,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    // PASSO 2: TECLADO NUMERICO 3x4
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "CONTROLE PARENTAL",
                            color = Color(0xFFFF80AB),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = "DIGITE O PIN DE ACESSO",
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(24.dp))

                        AdultPinPad(
                            pin = pin,
                            isError = isError,
                            onDigitClick = { digit ->
                                if (pin.length < 4) {
                                    isError = false
                                    pin += digit
                                    if (pin.length == 4) {
                                        if (AdultSessionManager.verifyPin(pin)) {
                                            onUnlocked()
                                        } else {
                                            isError = true
                                            pin = ""
                                        }
                                    }
                                }
                            },
                            onClearClick = {
                                pin = ""
                                isError = false
                            },
                            onBackClick = {
                                step = "warning"
                                pin = ""
                                isError = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WarningCard(
    title: String,
    desc: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x18FFFFFF))
            .border(1.dp, Color(0x33FF007F), RoundedCornerShape(12.dp))
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = Color(0xFFFF80AB),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = desc,
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                lineHeight = 12.sp
            )
        }
    }
}

@Composable
private fun GateActionButton(
    text: String,
    isPrimary: Boolean,
    focusRequester: FocusRequester?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val buttonModifier = modifier
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .height(52.dp)
        .scale(if (isFocused) 1.05f else 1.0f)
        .clip(RoundedCornerShape(12.dp))
        .background(
            when {
                isFocused -> Brush.horizontalGradient(listOf(Color(0xFFFF007F), Color(0xFFFF5252)))
                isPrimary -> Brush.horizontalGradient(listOf(Color(0xCCFF007F), Color(0xCCFF2A6D)))
                else -> Brush.horizontalGradient(listOf(Color(0x22FFFFFF), Color(0x11FFFFFF)))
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
                 keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER)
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
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
    }
}

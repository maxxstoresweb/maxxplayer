package com.tvmaxx.pro.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.*
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.tvmaxx.pro.core.utils.DateUtils
import com.tvmaxx.pro.core.utils.DeviceUtils
import kotlinx.coroutines.delay

@Composable
fun MaxxTestStartedDialog(
    expDate: String?,
    username: String? = null,
    password: String? = null,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    var timeRemainingMs by remember { mutableStateOf(DateUtils.calculateTimeRemainingMs(expDate)) }
    val macAddress = DeviceUtils.getMacAddress()
    
    val focusRequester = remember { FocusRequester() }

    // Garante o foco automático no botão principal ao abrir com segurança
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100) // Pequeno delay para garantir que o Dialog esteja montado
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            android.util.Log.e("MaxxTestStartedDialog", "Erro ao solicitar foco: ${e.message}")
        }
    }

    // Atualiza o cronômetro a cada segundo
    LaunchedEffect(key1 = expDate) {
        while (timeRemainingMs > 0) {
            delay(1000)
            timeRemainingMs = DateUtils.calculateTimeRemainingMs(expDate)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .background(Color(0xFF111111), RoundedCornerShape(16.dp))
                .border(2.dp, com.tvmaxx.pro.ui.theme.NeonMaxxOrange, RoundedCornerShape(16.dp))
                .padding(24.dp)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.Timer,
                    contentDescription = "Relógio",
                    tint = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "SEU TESTE INICIOU",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Aproveite todo o conteúdo liberado.\nTempo restante de acesso:",
                    color = Color.LightGray,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Cronômetro de Horas
                Surface(
                    color = Color.Black,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = DateUtils.formatTimeRemaining(timeRemainingMs),
                            color = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        
                        expDate?.let { date ->
                            Text(
                                text = "Termina às ${DateUtils.formatExpirationTime(date)}",
                                color = Color.White.copy(alpha = 0.5f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Exibição de Credenciais e MAC ID
                Surface(
                    color = Color.White.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (!username.isNullOrEmpty()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "USUÁRIO: ",
                                    color = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = username,
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (!password.isNullOrEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "SENHA: ",
                                        color = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = password,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Divider(color = Color.White.copy(alpha = 0.1f))
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        Text(
                            text = "PARA RENOVAR, SEU ID É:",
                            color = Color.Gray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = macAddress,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Botão Logar em Outra Conta
                    var isLogoutFocused by remember { mutableStateOf(false) }
                    val logoutScale by animateFloatAsState(if (isLogoutFocused) 1.05f else 1f)
                    
                    OutlinedButton(
                        onClick = onLogout,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .scale(logoutScale)
                            .onFocusChanged { isLogoutFocused = it.isFocused }
                            .shadow(
                                elevation = if (isLogoutFocused) 15.dp else 0.dp,
                                shape = RoundedCornerShape(8.dp),
                                spotColor = com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.6f)
                            ),
                        border = BorderStroke(
                            width = if (isLogoutFocused) 2.dp else 1.dp,
                            color = if (isLogoutFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color.White.copy(alpha = 0.3f)
                        ),
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                    ) {
                        Text("OUTRA CONTA", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    // Botão OK / Continuar (Botão Principal com Foco Automático)
                    var isConfirmFocused by remember { mutableStateOf(false) }
                    val confirmScale by animateFloatAsState(if (isConfirmFocused) 1.05f else 1f)

                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .focusRequester(focusRequester)
                            .scale(confirmScale)
                            .onFocusChanged { isConfirmFocused = it.isFocused }
                            .shadow(
                                elevation = if (isConfirmFocused) 20.dp else 0.dp,
                                shape = RoundedCornerShape(8.dp),
                                spotColor = com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.6f)
                            ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isConfirmFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color(0xFF333333),
                            contentColor = if (isConfirmFocused) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "VAMOS COMEÇAR ▶",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

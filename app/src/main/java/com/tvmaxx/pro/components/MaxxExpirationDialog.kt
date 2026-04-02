package com.tvmaxx.pro.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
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

@Composable
fun MaxxExpirationDialog(
    expDate: String?,
    username: String? = null,
    password: String? = null,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val daysRemaining = DateUtils.calculateDaysRemaining(expDate)
    val formattedDate = DateUtils.formatExpirationDateTime(expDate)
    val macAddress = DeviceUtils.getMacAddress()
    
    val focusRequester = remember { FocusRequester() }

    // Garante o foco automático no botão principal ao abrir com segurança
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100) // Pequeno delay para garantir que o Dialog esteja montado
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            android.util.Log.e("MaxxExpirationDialog", "Erro ao solicitar foco: ${e.message}")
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
                    imageVector = Icons.Default.Warning,
                    contentDescription = "Aviso",
                    tint = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
                    modifier = Modifier.size(48.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "ATENÇÃO",
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (daysRemaining > 0) "Sua assinatura expira em:" else "ACESSO EXPIRADO",
                    color = if (daysRemaining > 0) Color.LightGray else Color.Red,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = if (daysRemaining > 0) FontWeight.Normal else FontWeight.Bold
                )

                Text(
                    text = when {
                        daysRemaining > 0 -> "$daysRemaining dias"
                        daysRemaining == 0L -> "Hoje é o último dia!"
                        else -> "Tempo Esgotado"
                    },
                    color = if (daysRemaining <= 5) Color.Red else Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                Text(
                    text = if (daysRemaining >= 0) "Data de validade: $formattedDate" else "Acesso bloqueado. Por favor, renove.",
                    color = Color.Gray,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Divider(color = Color.White.copy(alpha = 0.1f))

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = if (daysRemaining >= 0) 
                        "Renove agora para não perder o acesso ao seu conteúdo premium." 
                    else 
                        "Sua assinatura venceu. Entre em contato com seu revendedor para renovar e liberar o acesso.",
                    color = Color.White,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(16.dp))
                
                // Exibição de Credenciais e MAC ID (estilo Mesh TV)
                Surface(
                    color = Color.Black,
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
                            text = "SEU ID (MAC):",
                            color = com.tvmaxx.pro.ui.theme.NeonMaxxOrange,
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
                            .height(48.dp)
                            .scale(logoutScale)
                            .onFocusChanged { isLogoutFocused = it.isFocused }
                            .shadow(
                                elevation = if (isLogoutFocused) 15.dp else 0.dp,
                                shape = RoundedCornerShape(8.dp),
                                spotColor = Color(0xFFFF8C00).copy(alpha = 0.6f)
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
                            .height(48.dp)
                            .focusRequester(focusRequester)
                            .scale(confirmScale)
                            .onFocusChanged { isConfirmFocused = it.isFocused }
                            .shadow(
                                elevation = if (isConfirmFocused) 20.dp else 0.dp,
                                shape = RoundedCornerShape(8.dp),
                                spotColor = Color(0xFFFF8C00).copy(alpha = 0.6f)
                            ),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isConfirmFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color(0xFF333333),
                            contentColor = if (isConfirmFocused) Color.Black else Color.White
                        ),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (daysRemaining >= 0) "CONTINUAR" else "OK",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

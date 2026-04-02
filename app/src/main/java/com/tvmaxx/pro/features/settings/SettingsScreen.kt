package com.tvmaxx.pro.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.KeyEventType
import com.tvmaxx.pro.ui.theme.SecondaryBackground
import com.tvmaxx.pro.ui.theme.White

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = viewModel(),
    onLogout: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val userInfo by viewModel.userInfo.collectAsState()
    val wifiStatus by viewModel.wifiStatus.collectAsState()
    val wifiSsid by viewModel.wifiSsid.collectAsState()
    
    val theme by viewModel.theme.collectAsState()
    val playerEngine by viewModel.playerEngine.collectAsState()
    val dns by viewModel.dns.collectAsState()
    val animationsEnabled by viewModel.animationsEnabled.collectAsState()
    val startupScreen by viewModel.startupScreen.collectAsState()
    
    var showChangePinDialog by remember { mutableStateOf(false) }

    if (showChangePinDialog) {
        ChangePinDialog(
            onDismiss = { showChangePinDialog = false },
            onSuccess = { 
                showChangePinDialog = false 
                // Futuro: Toast alertando sucesso
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(48.dp)
    ) {
        // LADO ESQUERDO: TÍTULO E RESUMO
        Column(modifier = Modifier.weight(0.3f)) {
            Text(
                text = "AJUSTES",
                color = MaterialTheme.colorScheme.primary,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "TV MAXX PRO • CONFIGURAÇÃO GLOBAL",
                color = White.copy(alpha = 0.3f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            
            Spacer(modifier = Modifier.height(40.dp))
            
            // Perfil Ativo (Focado em Personalização)
            val profileName = com.tvmaxx.pro.core.utils.SessionManager.getActiveProfileName() ?: userInfo?.username ?: "CONVIDADO"
            val profileAvatar = com.tvmaxx.pro.core.utils.SessionManager.getActiveAvatar()

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (profileAvatar != null) {
                        coil.compose.AsyncImage(
                            model = profileAvatar,
                            contentDescription = "Avatar",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Color.Black)
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(text = profileName, color = White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                    Text(text = "PERFIL ATIVO", color = MaterialTheme.colorScheme.primary, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            ActionButton(
                icon = Icons.Default.SwitchAccount,
                text = "TROCAR PERFIL",
                onClick = { onNavigate(com.tvmaxx.pro.core.navigation.Screen.Profiles.route) },
                containerColor = White.copy(alpha = 0.05f),
                contentColor = White
            )

            Spacer(modifier = Modifier.weight(1f))

            ActionButton(
                icon = Icons.Default.Logout,
                text = "SAIR DA CONTA",
                onClick = onLogout,
                containerColor = Color.Red.copy(alpha = 0.1f),
                contentColor = Color.Red
            )
        }

        Spacer(modifier = Modifier.width(48.dp))

        // LADO DIREITO: LISTA DE CONFIGURAÇÕES SCROLLABLE
        LazyColumn(
            modifier = Modifier.weight(0.7f),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            contentPadding = PaddingValues(bottom = 48.dp)
        ) {
            // SEÇÃO: CONTA
            item {
                SettingSectionTitle("MINHA CONTA")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    InfoCard(Modifier.weight(1f), Icons.Default.Event, "VENCIMENTO", userInfo?.exp_date?.let { 
                        val sdf = java.text.SimpleDateFormat("dd/MM/yyyy", java.util.Locale.getDefault())
                        try { sdf.format(java.util.Date(it.toLong() * 1000)) } catch (e: Exception) { "ILIMITADO" }
                    } ?: "ILIMITADO")
                    InfoCard(Modifier.weight(1f), Icons.Default.CheckCircle, "STATUS", userInfo?.status?.uppercase() ?: "ACTIVE", valueColor = Color.Green)
                }
            }

            // SEÇÃO: INTERFACE E PLAYER
            item {
                SettingSectionTitle("INTERFACE E PLAYER")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingToggleRow(
                        icon = Icons.Default.Layers,
                        label = "TEMA DO SISTEMA",
                        value = theme.uppercase(),
                        onClick = { 
                            val nextTheme = when(theme) {
                                "Neon" -> "Clássico"
                                "Clássico" -> "Azul"
                                else -> "Neon"
                            }
                            viewModel.setTheme(nextTheme) 
                        }
                    )
                    SettingToggleRow(
                        icon = Icons.Default.PlayCircle,
                        label = "MOTOR DE VÍDEO",
                        value = playerEngine,
                        onClick = { 
                            val nextEngine = when(playerEngine) {
                                "ExoPlayer" -> "VLC Player"
                                "VLC Player" -> "IJK Player"
                                "IJK Player" -> "System Player"
                                else -> "ExoPlayer"
                            }
                            viewModel.setPlayerEngine(nextEngine) 
                        }
                    )
                    SettingToggleRow(
                        icon = Icons.Default.Animation,
                        label = "ANIMAÇÕES",
                        value = if (animationsEnabled) "HABILITADO" else "DESABILITADO",
                        onClick = { viewModel.toggleAnimations() }
                    )
                    SettingToggleRow(
                        icon = Icons.Default.Launch,
                        label = "TELA DE INICIALIZAÇÃO",
                        value = startupScreen.uppercase(),
                        onClick = { 
                            val nextScreen = if (startupScreen == "Home") "Live TV" else "Home"
                            viewModel.setStartupScreen(nextScreen)
                        }
                    )
                    SettingToggleRow(
                        icon = Icons.Default.Lock,
                        label = "SENHA DE ADULTOS",
                        value = "MUDAR SENHA",
                        onClick = { showChangePinDialog = true }
                    )
                }
            }

            // SEÇÃO: REDE E AVANÇADO
            item {
                SettingSectionTitle("REDE E AVANÇADO")
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingToggleRow(
                        icon = Icons.Default.Wifi,
                        label = "CONEXÃO",
                        value = "$wifiSsid ($wifiStatus)",
                        onClick = {}
                    )
                    SettingToggleRow(
                        icon = Icons.Default.Public,
                        label = "DNS SEGURO",
                        value = dns,
                        onClick = {
                            val nextDns = when(dns) {
                                "Sistema" -> "Google"
                                "Google" -> "Cloudflare"
                                else -> "Sistema"
                            }
                            viewModel.setDns(nextDns)
                        }
                    )
                    SettingToggleRow(
                        icon = Icons.Default.Bolt,
                        label = "TESTE DE VELOCIDADE",
                        value = "EXECUTAR AGORA",
                        onClick = { onNavigate(com.tvmaxx.pro.core.navigation.Screen.SpeedTest.route) }
                    )
                    SettingToggleRow(
                        icon = Icons.Default.Sync,
                        label = "SINCRONIZAR EPG",
                        value = "EXECUTAR AGORA",
                        onClick = { viewModel.syncEPG() }
                    )
                    SettingToggleRow(
                        icon = Icons.Default.DeleteSweep,
                        label = "LIMPAR CACHE",
                        value = "LIBERAR ESPAÇO",
                        onClick = { viewModel.clearCache() }
                    )
                }
            }

            // SEÇÃO: INFORMAÇÕES TÉCNICAS
            item {
                SettingSectionTitle("INFORMAÇÕES REAIS")
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    InfoCard(Modifier.weight(1f), Icons.Default.Memory, "ARQUITETURA", viewModel.getArchitecture())
                    InfoCard(Modifier.weight(1f), Icons.Default.Info, "VERSÃO", viewModel.getAppVersion())
                }
            }
        }
    }
}

@Composable
fun SettingSectionTitle(title: String) {
    Column(modifier = Modifier.padding(bottom = 12.dp)) {
        Text(text = title, color = White.copy(alpha = 0.5f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Spacer(modifier = Modifier.height(4.dp))
        Divider(color = MaterialTheme.colorScheme.primary, thickness = 2.dp, modifier = Modifier.width(30.dp))
    }
}

@Composable
fun SettingToggleRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) White.copy(alpha = 0.1f) else SecondaryBackground)
            .border(1.dp, if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else Color.Transparent, RoundedCornerShape(12.dp))
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = if (isFocused) MaterialTheme.colorScheme.primary else White.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Text(text = label, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(text = value, color = if (isFocused) MaterialTheme.colorScheme.primary else White.copy(alpha = 0.4f), fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = White
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SecondaryBackground)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(text = label, color = White.copy(alpha = 0.4f), fontSize = 9.sp, fontWeight = FontWeight.Bold)
            Text(text = value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
fun ActionButton(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
    containerColor: Color,
    contentColor: Color
) {
    var isFocused by remember { mutableStateOf(false) }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isFocused) MaterialTheme.colorScheme.primary else containerColor)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon, 
                contentDescription = null, 
                tint = if (isFocused) Color.Black else contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = text, 
                color = if (isFocused) Color.Black else contentColor, 
                fontSize = 13.sp, 
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun ChangePinDialog(
    onDismiss: () -> Unit,
    onSuccess: () -> Unit
) {
    var step by remember { mutableStateOf(1) } // 1=Current, 2=New, 3=Confirm
    var pin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val focusRequester = remember { androidx.compose.ui.focus.FocusRequester() }

    LaunchedEffect(step) {
        kotlinx.coroutines.delay(100)
        focusRequester.requestFocus()
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .width(420.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF111111))
                    .border(2.dp, if (isError) Color.Red else MaterialTheme.colorScheme.primary, RoundedCornerShape(16.dp))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "Lock",
                    tint = White,
                    modifier = Modifier.size(48.dp)
                )
                
                Spacer(modifier = Modifier.height(16.dp))
                
                val title = when(step) {
                    1 -> "SENHA ATUAL"
                    2 -> "NOVA SENHA"
                    else -> "CONFIRMAR SENHA"
                }
                
                Text(
                    text = title,
                    color = White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = if (isError) "Senha incorreta ou não confere!" else "Digite 4 dígitos numéricos",
                    color = if (isError) Color.Red else White.copy(alpha = 0.7f),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                
                // PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .focusRequester(focusRequester)
                        .focusable()
                        .onKeyEvent { keyEvent ->
                            if (keyEvent.type == androidx.compose.ui.input.key.KeyEventType.KeyDown) {
                                when (keyEvent.nativeKeyEvent.keyCode) {
                                    android.view.KeyEvent.KEYCODE_0, android.view.KeyEvent.KEYCODE_1, android.view.KeyEvent.KEYCODE_2,
                                    android.view.KeyEvent.KEYCODE_3, android.view.KeyEvent.KEYCODE_4, android.view.KeyEvent.KEYCODE_5,
                                    android.view.KeyEvent.KEYCODE_6, android.view.KeyEvent.KEYCODE_7, android.view.KeyEvent.KEYCODE_8,
                                    android.view.KeyEvent.KEYCODE_9 -> {
                                        if (pin.length < 4) {
                                            isError = false
                                            pin += (keyEvent.nativeKeyEvent.keyCode - android.view.KeyEvent.KEYCODE_0).toString()
                                            
                                            if (pin.length == 4) {
                                                when(step) {
                                                    1 -> {
                                                        if (pin == com.tvmaxx.pro.core.utils.SessionManager.getAdultPin()) {
                                                            step = 2
                                                            pin = ""
                                                        } else {
                                                            isError = true
                                                            pin = ""
                                                        }
                                                    }
                                                    2 -> {
                                                        newPin = pin
                                                        step = 3
                                                        pin = ""
                                                    }
                                                    3 -> {
                                                        if (pin == newPin) {
                                                            com.tvmaxx.pro.core.utils.SessionManager.saveAdultPin(newPin)
                                                            onSuccess()
                                                        } else {
                                                            isError = true
                                                            pin = ""
                                                            step = 2 // Volta pra tentar nova senha
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        true
                                    }
                                    android.view.KeyEvent.KEYCODE_DEL, android.view.KeyEvent.KEYCODE_FORWARD_DEL -> {
                                        if (pin.isNotEmpty()) {
                                            pin = pin.dropLast(1)
                                            isError = false
                                        }
                                        true
                                    }
                                    android.view.KeyEvent.KEYCODE_BACK, android.view.KeyEvent.KEYCODE_ESCAPE -> {
                                        onDismiss()
                                        true
                                    }
                                    else -> false
                                }
                            } else false
                        }
                ) {
                    for (i in 0 until 4) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.DarkGray)
                                .border(1.dp, if (pin.length > i) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (pin.length > i) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(White)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

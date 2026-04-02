package com.tvmaxx.pro.features.auth

import coil.compose.AsyncImage
import com.tvmaxx.pro.components.MaxxImage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.layout.ContentScale
import com.tvmaxx.pro.core.constants.ImageUrls
import com.tvmaxx.pro.ui.theme.DarkBackground
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.ui.theme.NeonMaxxOrange
import com.tvmaxx.pro.ui.theme.NeonFocusGlow
import com.tvmaxx.pro.ui.theme.White
import androidx.compose.ui.draw.shadow
import com.tvmaxx.pro.core.utils.SoundManager

@Composable
fun ScrollingPostersBackground(posters: List<String>) {
    // Posters fallback com caminhos REAIS e válidos do TMDB
    val fallbackPosters = listOf(
        "https://image.tmdb.org/t/p/w500/d5NXSklXo0qyIYkgV94XAgMIckC.jpg",
        "https://image.tmdb.org/t/p/w500/gKkl37BQuKTanygYQG1pyYgLVgf.jpg",
        "https://image.tmdb.org/t/p/w500/1E5baAaEse26fej7uHcjCbG3fX.jpg",
        "https://image.tmdb.org/t/p/w500/9cqNxx0GxF0bflZmeSMuL5tnGzr.jpg",
        "https://image.tmdb.org/t/p/w500/4m1Au3YkjqsxF8iwQy0fPYSxE0h.jpg",
        "https://image.tmdb.org/t/p/w500/b33nnKl1GSFbao4l3fZDDqsMx0F.jpg",
        "https://image.tmdb.org/t/p/w500/xYduFGuch84r3DXBDeCBFaFmSbn.jpg",
        "https://image.tmdb.org/t/p/w500/euYIwmwkmz95mnXvufEJxKrmfTG.jpg",
        "https://image.tmdb.org/t/p/w500/ztkUQFLlC19CCMYHW9o1zWhJvXT.jpg",
        "https://image.tmdb.org/t/p/w500/mBaXZ95R2OxueZhvQbcEWy2DqyO.jpg"
    )
    val displayPosters = if (posters.isEmpty()) fallbackPosters else posters

    val infiniteTransition = rememberInfiniteTransition(label = "scrolling_bg")
    val scrollOffset by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1000f,
        animationSpec = infiniteRepeatable(
            animation = tween(60000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scroll"
    )

    Row(modifier = Modifier.fillMaxSize().alpha(0.3f)) {
        repeat(5) { columnIndex ->
            val speed = 1f + (columnIndex * 0.2f)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .offset(y = ((scrollOffset * speed) % 1000f - 500f).dp)
            ) {
                repeat(10) { index ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        // AsyncImage direta = muito mais rápida para 50 imagens simultâneas
                        AsyncImage(
                            model = displayPosters[(index + columnIndex * 3) % displayPosters.size],
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
            }
        }
    }
}

private val CardBackground = Color(0xFF050505) // #050505 como solicitado
private val CardBorder = Color(0xFF111111) // #111111 como solicitado
private val OrangeVivid = Color(0xFFFC5F16) // Neon Maxx Orange Oficial
private val FieldBackground = Color(0xFF111111)
private val FieldBorder = Color(0xFF222222)
private val SubtitleGray = Color(0xFFAAAAAA)
private val VersionGray = Color(0xFF666666)

@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit
) {
    val viewModel: LoginViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val backgroundPosters by viewModel.backgroundPosters.collectAsState()
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf(LoginViewModel.DEFAULT_SERVER) }
    var showServerDialog by remember { mutableStateOf(false) }

    val uiState by viewModel.uiState.collectAsState()
    val testCredentials by viewModel.testCredentials.collectAsState()
    val expirationWarning by viewModel.expirationWarning.collectAsState()
    val testStartedWarning by viewModel.testStartedWarning.collectAsState()

    // Diálogo de Expiração (Aviso Premium para renovação)
    if (expirationWarning != null) {
        com.tvmaxx.pro.components.MaxxExpirationDialog(
            expDate = expirationWarning,
            username = com.tvmaxx.pro.core.utils.SessionManager.getUser(),
            password = com.tvmaxx.pro.core.utils.SessionManager.getPass(),
            onLogout = {
                viewModel.clearExpirationWarning()
                viewModel.logout() // Nova função para limpar sessão
            },
            onDismiss = {
                viewModel.clearExpirationWarning()
                onLoginSuccess()
            }
        )
    }

    // Diálogo de Teste Iniciado (Aviso de Boas-vindas com Horas)
    if (testStartedWarning != null) {
        com.tvmaxx.pro.components.MaxxTestStartedDialog(
            expDate = testStartedWarning,
            username = com.tvmaxx.pro.core.utils.SessionManager.getUser(),
            password = com.tvmaxx.pro.core.utils.SessionManager.getPass(),
            onLogout = {
                viewModel.clearTestStartedWarning()
                viewModel.logout() // Nova função para limpar sessão
            },
            onDismiss = {
                viewModel.clearTestStartedWarning()
                onLoginSuccess()
            }
        )
    }

    // Observe test credentials and update local state when they arrive
    LaunchedEffect(testCredentials) {
        testCredentials?.let { credentials ->
            serverUrl = credentials.server
            username = credentials.user
            password = credentials.pass
            // Clear the credentials after consuming them
            viewModel.clearTestCredentials()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        // 1. FUNDO ANIMADO DE POSTERS (REAIS)
        ScrollingPostersBackground(backgroundPosters)

        // 2. OVERLAY ESCURO (DISSIPADO PARA TESTE)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground.copy(alpha = 0.3f)) 
        )

        // 3. CAIXA DE LOGIN CENTRALIZADA
        Row(
            modifier = Modifier
                .fillMaxWidth(0.7f)  // Responsivo: 70% da tela em qualquer TV
                .height(440.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(CardBackground)
                .border(1.dp, CardBorder, RoundedCornerShape(24.dp))
        ) {
            // LADO ESQUERDO (BRANDING)
            Column(
                modifier = Modifier
                    .weight(0.45f)
                    .fillMaxHeight()
                    .background(Brush.verticalGradient(listOf(CardBackground, com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.05f))))
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // LOGO COM EFEITO NEON E PULSO
                val infiniteTransition = rememberInfiniteTransition(label = "logo_pulse")
                val logoScale by infiniteTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 1.05f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1500, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "scale"
                )
                val glowAlpha by infiniteTransition.animateFloat(
                    initialValue = 0.3f,
                    targetValue = 0.7f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(1500, easing = LinearEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "glow"
                )

                Box(contentAlignment = Alignment.Center) {
                    // Brilho Neon atrás da logo
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(OrangeVivid.copy(alpha = glowAlpha), Color.Transparent)
                                )
                            )
                    )
                    
                    MaxxImage(
                        modelPath = ImageUrls.LOGO,
                        contentDescription = "Logo",
                        modifier = Modifier
                            .size(120.dp)
                            .scale(logoScale)
                            .padding(bottom = 12.dp),
                        isLogo = true
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "A MELHOR EXPERIÊNCIA DE STREAMING\nAGORA COM PERFORMANCE MAXX PRO.",
                    color = SubtitleGray,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                FeatureBadge(icon = "⚡", text = "CONEXÃO ULTRA RÁPIDA")
                Spacer(modifier = Modifier.height(8.dp))
                FeatureBadge(icon = "📺", text = "OTIMIZADO PARA TV BOX")
                Spacer(modifier = Modifier.height(8.dp))
                FeatureBadge(icon = "🔒", text = "XTREAM API INTEGRADA")
            }

            // LADO DIREITO (FORMULÁRIO)
            Column(
                modifier = Modifier
                    .weight(0.55f)
                    .fillMaxHeight()
                    .padding(32.dp),
                verticalArrangement = Arrangement.Center
            ) {
                // USUÁRIO
                Text(text = "USUÁRIO", color = SubtitleGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LoginTextField(value = username, onValueChange = { username = it }, placeholder = "Seu usuário")

                Spacer(modifier = Modifier.height(16.dp))

                // SENHA
                Text(text = "SENHA", color = SubtitleGray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                LoginTextField(value = password, onValueChange = { password = it }, placeholder = "Sua senha", isPassword = true)

                if (uiState is LoginUiState.Error) {
                    Text(text = "⚠ " + (uiState as LoginUiState.Error).message, color = Color(0xFFFF6B6B), fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
                }

                Spacer(modifier = Modifier.height(24.dp))

                // ENTRAR
                if (uiState is LoginUiState.Loading) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = OrangeVivid)
                    }
                } else {
                    var enterFocused by remember { mutableStateOf(false) }
                    var wasFocused by remember { mutableStateOf(false) }
                    val scale by animateFloatAsState(if (enterFocused) 1.05f else 1.0f)
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(55.dp)
                            .scale(scale)
                            .clip(RoundedCornerShape(12.dp))
                            .run {
                                if (enterFocused) {
                                    this.shadow(
                                        elevation = 15.dp,
                                        shape = RoundedCornerShape(12.dp),
                                        ambientColor = NeonFocusGlow,
                                        spotColor = NeonFocusGlow
                                    )
                                } else this
                            }
                            .background(if (enterFocused) NeonMaxxOrange else OrangeVivid.copy(alpha = 0.8f))
                            .border(
                                width = if (enterFocused) 2.dp else 0.dp,
                                color = NeonMaxxOrange,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .onFocusChanged { 
                                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                                enterFocused = it.isFocused 
                                wasFocused = it.isFocused
                            }
                            .focusable()
                            .clickable {
                                SoundManager.playClick()
                                viewModel.login(serverUrl, username, password, onLoginSuccess)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "ENTRAR ▶", 
                            color = if (enterFocused) Color.Black else Color.White, 
                            fontSize = 18.sp, 
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // BOTÕES SECUNDÁRIOS
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton(
                        text = "⚙ SERVIDOR",
                        modifier = Modifier.weight(1f),
                        onClick = { showServerDialog = true }
                    )
                    SecondaryButton(
                        text = "💎 TESTE GRÁTIS",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            viewModel.generateTest()
                        }
                    )
                }
            }
        }

        // RODAPÉ
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "V${com.tvmaxx.pro.BuildConfig.VERSION_NAME} • MAXX STORES",
                color = VersionGray,
                fontSize = 10.sp
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "MAC: ${com.tvmaxx.pro.core.utils.DeviceUtils.getMacAddress()}",
                color = VersionGray.copy(alpha = 0.8f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showServerDialog) {
        ServerConfigDialog(
            viewModel = viewModel,
            initialServer = serverUrl,
            onServerSaved = { serverUrl = it },
            onDismiss = { showServerDialog = false },
            onLoginSuccess = onLoginSuccess
        )
    }
}

@Composable
fun ServerConfigDialog(
    viewModel: LoginViewModel,
    initialServer: String,
    onServerSaved: (String) -> Unit,
    onDismiss: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    var server by remember { mutableStateOf(initialServer) }
    var user by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configurar Servidor", color = White) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = server,
                    onValueChange = { server = it },
                    label = { Text("Servidor URL") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White)
                )
                OutlinedTextField(
                    value = user,
                    onValueChange = { user = it },
                    label = { Text("Usuário") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White)
                )
                OutlinedTextField(
                    value = pass,
                    onValueChange = { pass = it },
                    label = { Text("Senha") },
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(focusedTextColor = White, unfocusedTextColor = White)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { 
                    SoundManager.playClick()
                    onServerSaved(server)
                    viewModel.login(server, user, pass, onLoginSuccess) 
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("ACESSAR", color = Color.Black)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    SoundManager.playClick()
                    onDismiss()
                }
            ) { Text("CANCELAR", color = White) }
        },
        containerColor = CardBackground
    )
}

@Composable
private fun FeatureBadge(icon: String, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = icon, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, color = White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.03f else 1.0f)
    
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, color = White.copy(alpha = 0.3f), fontSize = 14.sp) },
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .scale(scale)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            },
        visualTransformation = if (isPassword) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = FieldBackground,
            unfocusedContainerColor = FieldBackground,
            focusedBorderColor = OrangeVivid,
            unfocusedBorderColor = if (isFocused) OrangeVivid else FieldBorder,
            focusedTextColor = White,
            unfocusedTextColor = White,
            cursorColor = OrangeVivid
        ),
        shape = RoundedCornerShape(10.dp)
    )
}

@Composable
private fun SecondaryButton(
    text: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f)
    
    Box(
        modifier = modifier
            .height(42.dp)
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(10.dp),
                        ambientColor = NeonFocusGlow,
                        spotColor = NeonFocusGlow
                    )
                } else this
            }
            .background(if (isFocused) NeonMaxxOrange.copy(alpha = 0.2f) else White.copy(alpha = 0.05f))
            .border(
                width = if (isFocused) 2.dp else 1.dp, 
                color = if (isFocused) NeonMaxxOrange else White.copy(alpha = 0.15f), 
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onClick() 
            },
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = if (isFocused) White else White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}


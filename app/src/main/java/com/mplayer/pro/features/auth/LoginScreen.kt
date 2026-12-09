package com.mplayer.pro.features.auth

import com.mplayer.pro.components.plans.*

import android.net.Uri
import androidx.activity.compose.BackHandler
import coil.compose.AsyncImage
import coil.compose.SubcomposeAsyncImage
import com.mplayer.pro.components.MaxxImage
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import com.mplayer.pro.core.utils.focusRingShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.animation.core.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mplayer.pro.core.components.LocalResponsiveDimensions
import com.mplayer.pro.core.components.ResponsiveDimensions
import com.mplayer.pro.core.constants.Dimens
import com.mplayer.pro.core.constants.ImageUrls
import com.mplayer.pro.core.utils.RequestInitialFocus
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.core.utils.focusRingShape
import com.mplayer.pro.core.branding.DynamicColorScope
import com.mplayer.pro.core.branding.LoginColorScope
import com.mplayer.pro.ui.theme.DarkBackground
import com.mplayer.pro.ui.theme.NeonMaxxOrange
import com.mplayer.pro.ui.theme.FocusGlow
import com.mplayer.pro.ui.theme.SecondaryBackground
import com.mplayer.pro.ui.theme.White
import com.mplayer.pro.components.plans.PlansAccountDialog

// ═══════════════════════════════════════════════════════════════════
// COREES — fiel ao Web page.module.css
// Cores dinâmicas vêm de LocalDynamicColors (definido em TVMaxxTheme)
// ═══════════════════════════════════════════════════════════════════

private val WebCardBg        = Color(0xFF050505)           // #050505 = DarkBackground
private val WebCardBgAlpha   = Color(0xBF050505)           // rgba(5,5,5,0.75) — semi-transparente p/ posters aparecerem atras do card
private val WebOverlay       = Color(0x1F050505)           // rgba(5,5,5,0.12) — leve p/ posters brilharem por toda a tela
private val WebCardBorder    = Color(0x0FFFFFFF)            // rgba(255,255,255,0.06)
private val WebMethodBg      = Color(0xD2111111)           // rgba(17,17,17,0.8) ≈ #D2111111
private val WebMethodBorder  = Color(0x0FFFFFFF)           // rgba(255,255,255,0.06)
private val WebBtnTestBg      = Color(0x0AFFFFFF)          // rgba(255,255,255,0.04)
private val WebBtnTestBorder  = Color(0x1AFFFFFF)          // rgba(255,255,255,0.1)
private val WebFieldBg        = Color(0xFF111111)           // #111111
private val WebFieldBorder    = Color(0xFF222222)           // #222222
private val SubtitleGray      = Color(0xFFAAAAAA)           // rgba(255,255,255,0.4) ≈ #66AAAAAA
private val VersionGray      = Color(0xFF666666)           // rgba(255,255,255,0.4)

// Adapta literais legados à escala já fornecida pela régua global.
// Não cria uma segunda régua: usa o token Type B existente como referência.
private fun ResponsiveDimensions.loginScaled(base: Dp): Dp =
    base * (loginCTAHeight.value / Dimens.LoginCTAHeight.value)

private fun ResponsiveDimensions.loginScaled(base: TextUnit): TextUnit =
    base * (loginCTAHeight.value / Dimens.LoginCTAHeight.value)

// ═══════════════════════════════════════════════════════════════════
// SPINNING BORDER EFFECT — Efeito de borda girando (cobrinha)
// Útil para modais de loading
// ═══════════════════════════════════════════════════════════════════

@Composable
fun SpinningBorderEffect(
    modifier: Modifier = Modifier,
    color: Color = NeonMaxxOrange,
    borderWidth: Float = 3f,
    animationDuration: Int = 2000
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spinningBorder")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(animationDuration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )
    
    Box(
        modifier = modifier
    ) {
        // Barra de luz superior
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(borderWidth.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            color,
                            color.copy(alpha = 0.8f),
                            color,
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// BORDER BEAM EFFECT — fiel ao Web .borderBeam
// Barra de luz laranja que percorre a borda do card
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun BorderBeamEffect() {
    // Borda completa = animation 8s Web (linear infinite). Box usa cantos arredondados do card.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(24.dp))
    ) {
        // 4 barras (topo, direita, base, esquerda) percorrem em loop
        // fiel ao Web @keyframes borderBeamTravel
        // Cada barra atravessa o lado com offset -300dp → 1000dp em 8s.
        val dc = LoginColorScope

        // TOPO — vai da esquerda para a direita
        BorderBeamSegment(vertical = true, sign = 1f, color = dc.accent)
        // BASE — vai da direita para a esquerda
        BorderBeamSegment(vertical = true, sign = -1f, color = dc.accent.copy(alpha = 0.6f))
        // ESQUERDA — vai de cima para baixo
        BorderBeamSegment(vertical = false, sign = 1f, color = dc.accent.copy(alpha = 0.6f))
        // DIREITA — vai de baixo para cima
        BorderBeamSegment(vertical = false, sign = -1f, color = dc.accent)
    }
}

@Composable
private fun BoxScope.BorderBeamSegment(
    vertical: Boolean,
    sign: Float,
    color: Color,
    duration: Int = 8000
) {
    val infiniteTransition = rememberInfiniteTransition(label = "borderBeam_${vertical}_${sign}")
    val from = if (sign > 0f) -300f else 1000f
    val to = if (sign > 0f) 1000f else -300f
    val offset by infiniteTransition.animateFloat(
        initialValue = from,
        targetValue = to,
        animationSpec = infiniteRepeatable(
            animation = tween(duration, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "offset_${vertical}_${sign}"
    )

    if (vertical) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = offset.dp)
                .width(300.dp)
                .height(3.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            color,
                            color.copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    )
                )
        )
    } else {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(y = offset.dp)
                .width(3.dp)
                .height(300.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            color,
                            color.copy(alpha = 0.4f),
                            Color.Transparent
                        )
                    )
                )
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// SCROLLING POSTERS BACKGROUND — fiel ao Web .postersBg
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun ScrollingPostersBackground(posters: List<String>) {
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
        "https://image.tmdb.org/t/p/w500/mBaXZ95R2OxueZhvQbcEWy2DqyO.jpg",
        "https://image.tmdb.org/t/p/w500/feyiIOpR0GYkGmj6cxhzKbuBL5J.jpg",
        "https://image.tmdb.org/t/p/w500/i3omzdNEaBSGOJZnCZsDgwcZNmS.jpg",
        "https://image.tmdb.org/t/p/w500/9ghTSDRXDYZagU9hOf285EjOmgD.jpg",
        "https://image.tmdb.org/t/p/w500/5TENs623Fq7LiJ1hYcDTbuMljSS.jpg",
        "https://image.tmdb.org/t/p/w500/aXlrdH1I0zO6Pi993Amy3OoiJZi.jpg",
        "https://image.tmdb.org/t/p/w500/dlZR5AE2NfKeZYxCKAvLGKSjncS.jpg",
        "https://image.tmdb.org/t/p/w500/pmff1wjKrgJi92PPr346lAifzlg.jpg",
        "https://image.tmdb.org/t/p/w500/3bhtJXf2dUqi8mkh9c9J8JQ9a1.jpg",
        "https://image.tmdb.org/t/p/w500/vZloFAK7NmvmgiiubKvTQpeB7Fg.jpg",
        "https://image.tmdb.org/t/p/w500/qJ2tW6WMUDux911r6m7haRef0WH.jpg",
        "https://image.tmdb.org/t/p/w500/8Gxv8S7eeG0s1Sqv6ccO0XvLZPB.jpg",
        "https://image.tmdb.org/t/p/w500/iuFNm91HovDCH3YIuP0SslS3a3u.jpg",
        "https://image.tmdb.org/t/p/w500/9yCVXEC4mO1zW4K0YkU0xszSOPY.jpg",
        "https://image.tmdb.org/t/p/w500/rM5YpT967pBy36p89mC2Yp00Xv.jpg",
        "https://image.tmdb.org/t/p/w500/ctM8G2o4o3fvwsBhS9IwoqQvlg6.jpg",
        "https://image.tmdb.org/t/p/w500/5OeI0zcsoux6VNNQzGjvDO11gHA.jpg",
        "https://image.tmdb.org/t/p/w500/urBcgV5Oa8jnIVPph22zairERVK.jpg",
        "https://image.tmdb.org/t/p/w500/4uuHvSqtAqbFFl0ZgOMx3xbGw1J.jpg",
        "https://image.tmdb.org/t/p/w500/wUc6IDf5ChjM1UyQye21qFBeJY0.jpg",
        "https://image.tmdb.org/t/p/w500/x0nvYzQpyJc5pdT9lMnkMuYAg0O.jpg"
    )
    // Valida e filtra apenas URLs válidas e bem-formadas de pôsteres
    val validPosters = remember(posters) {
        posters.filter { it.isNotBlank() && (it.startsWith("http://") || it.startsWith("https://")) }
    }
    // Se não houver pelo menos 8 pôsteres dinâmicos válidos, usa o fallback canônico de 30 pôsteres
    val displayPosters = remember(validPosters) {
        if (validPosters.size >= 8) validPosters else fallbackPosters
    }

    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    // Pôster padrão WEB: 150x220dp, gap real 12dp entre cada pôster
    val posterW = 150.dp
    val posterH = 220.dp
    val posterGap = 12.dp
    val colW = posterW.value + posterGap.value  // 162dp por coluna (poster + gap)

    // Quantidade de pôsteres por bloco (8 pôsteres por bloco, 100% fiel ao Web perCol = 8)
    val postersPerColumn = 8

    // Altura REAL do deslocamento exato do 2º bloco (8 pôsteres + 8 gaps = 1856dp)
    // Alinha o Item 9 (topo da 2ª cópia) a 0px no reset, eliminando qualquer salto visual
    val copyRealH = postersPerColumn * (posterH.value + posterGap.value) // 1856.dp exatos

    // Colunas no Android: mínimo 6 colunas (100% fiel ao Web Math.max(6, ...))
    val colCount = maxOf(6, kotlin.math.ceil(screenWidthDp.toFloat() / colW.toFloat()).toInt())

    val shuffled = displayPosters

    Box(modifier = Modifier.fillMaxSize()) {
        // Fundo sólido padrão (igual Web .postersBgPlaceholder: background: #050505)
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050505)))
        // Grid de pôsteres — 100% FIEL AO WEB page.module.css (.postersBg { display: flex; flex-direction: row; gap: 12px; opacity: 0.3 })
        Row(
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.3f), // igual WEB .postersBg { opacity: 0.3 } — Capa global nos pôsteres
            horizontalArrangement = Arrangement.spacedBy(posterGap) // Gap horizontal de 12dp entre colunas (igual Web gap: 12px)
        ) {
            repeat(colCount) { colIndex ->
                // Velocidade por coluna ciclando a cada 5 colunas — 100% FIEL AO WEB: 1 + (col % 5) * 0.2
                val speed = 1f + ((colIndex % 5) * 0.2f)
                // Período de animação base de 60s (igual WEB animationDuration: 60/speed)
                val periodMs = (60000f / speed).toInt()

                // Pôsteres sequenciais desta coluna — passo 3 (igual WEB: col*3+i)
                val colPosters = remember(shuffled, colIndex, postersPerColumn) {
                    (0 until postersPerColumn).map { i ->
                        shuffled[(colIndex * 3 + i) % shuffled.size]
                    }
                }
                // DUPLICA para loop contínuo (igual WEB: [...col, ...col] -> 16 itens por coluna)
                val loopPosters = remember(colPosters) { colPosters + colPosters }

                // Animação contínua e linear por coluna — igual WEB: translateY(-50%) da lista duplicada
                val infiniteTransition = rememberInfiniteTransition(label = "scroll_bg_$colIndex")
                val scrollOffset by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = copyRealH, // Exatamente 1856dp = topo do 2º bloco alinhado com pixel 0
                    animationSpec = infiniteRepeatable(
                        animation = tween(periodMs, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "scroll_$colIndex"
                )

                Column(
                    modifier = Modifier
                        .width(posterW)
                        .offset(y = (-scrollOffset).dp),
                    verticalArrangement = Arrangement.spacedBy(posterGap) // Gap vertical de 12dp entre pôsteres
                ) {
                    loopPosters.forEach { posterUrl ->
                        Box(
                            modifier = Modifier
                                .width(posterW)
                                .height(posterH) // 150x220dp — Padrão de Pôster WEB sem compressão/padding lateral
                                .clip(RoundedCornerShape(10.dp)) // border-radius: 10px
                        ) {
                            SubcomposeAsyncImage(
                                model = posterUrl,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                loading = {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(Color(0x33444444), Color(0x33222222))
                                                )
                                            )
                                    )
                                },
                                error = {
                                    // Se falhar o carregamento de uma URL remota, exibe um pôster válido de fallback.
                                    // Utiliza 'and 0x7FFFFFFF' para evitar estritamente índices negativos se hashCode == Int.MIN_VALUE.
                                    val fallbackIndex = (posterUrl.hashCode() and 0x7FFFFFFF) % fallbackPosters.size
                                    val safeFallbackUrl = fallbackPosters[fallbackIndex]
                                    SubcomposeAsyncImage(
                                        model = safeFallbackUrl,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
        // Overlay sobre os pôsteres — 100% FIEL AO WEB page.module.css (.overlay { background: rgba(5, 5, 5, 0.3) })
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x4D050505)) // 0x4D = 30% alpha (rgba(5, 5, 5, 0.3))
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// LOGIN SCREEN — FIEL AO WEB page.tsx + page.module.css
// ═══════════════════════════════════════════════════════════════════

enum class LoginMethod { PASSWORD, CODE, XTREAM }

@Composable
fun LoginScreen(onLoginSuccess: () -> Unit) {
    val viewModel: LoginViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val backgroundPosters by viewModel.backgroundPosters.collectAsState()
    var username by remember { mutableStateOf(com.mplayer.pro.core.utils.SessionManager.getUser().orEmpty()) }
    var password by remember { mutableStateOf(com.mplayer.pro.core.utils.SessionManager.getPass().orEmpty()) }
    var serverUrl by remember {
        mutableStateOf(
            com.mplayer.pro.core.utils.SessionManager.getUrl()
                ?.takeIf { it.isNotBlank() }
                ?: "" // [Escopo] SEM fallback oculto de host
        )
    }
    var resaleCode by remember { mutableStateOf("") }
    var selectedMethod by remember { mutableStateOf<LoginMethod?>(null) }
    var showServerDialog by remember { mutableStateOf(false) }
    var showResaleDialog by remember { mutableStateOf(false) }
    val deviceMac = remember { com.mplayer.pro.core.utils.DeviceUtils.getMacAddress() }
    val deviceKey = remember(deviceMac) { deviceMac.replace(":", "").take(8).ifBlank { "..." } }
    val uiState by viewModel.uiState.collectAsState()
    val testCredentials by viewModel.testCredentials.collectAsState()
    val expirationWarning by viewModel.expirationWarning.collectAsState()
    val testStartedWarning by viewModel.testStartedWarning.collectAsState()
    val financePlans by viewModel.financePlans.collectAsState()
    val financePlansLoading by viewModel.financePlansLoading.collectAsState()
    val financePlansError by viewModel.financePlansError.collectAsState()
    val loadingText by viewModel.loadingText.collectAsState()

    // [002 · Bloco E] quando o modal de expiração precisa abrir, resolve planos
    // para o contexto ATUAL (nunca depende de lista residual do login).
    LaunchedEffect(expirationWarning) {
        if (expirationWarning != null && financePlans.isEmpty() && !financePlansLoading && financePlansError == null) {
            viewModel.resolvePlansForCurrentContext()
        }
    }

    LaunchedEffect(testCredentials) {
        testCredentials?.let { credentials ->
            serverUrl = credentials.server
            username = credentials.user
            password = credentials.pass
            viewModel.clearTestCredentials()
            
            // Auto-login após preencher credenciais (paridade Web)
            when (selectedMethod) {
                LoginMethod.PASSWORD -> viewModel?.login(
                    url = credentials.server,
                    user = credentials.user,
                    pass = credentials.pass,
                    onLoginSuccess = onLoginSuccess,
                    planFlow = "password"
                )
                LoginMethod.CODE -> {
                    val normalizedResaleCode = resaleCode.trim()
                    if (normalizedResaleCode.isBlank()) {
                        viewModel?.login(
                            url = credentials.server,
                            user = credentials.user,
                            pass = credentials.pass,
                            onLoginSuccess = onLoginSuccess,
                            planFlow = "password"
                        )
                    } else {
                        viewModel?.login(
                            url = credentials.server,
                            user = credentials.user,
                            pass = credentials.pass,
                            onLoginSuccess = onLoginSuccess,
                            planFlow = "code",
                            resellerCode = normalizedResaleCode
                        )
                    }
                }
                LoginMethod.XTREAM -> viewModel?.login(
                    url = credentials.server,
                    user = credentials.user,
                    pass = credentials.pass,
                    onLoginSuccess = onLoginSuccess,
                    planFlow = "xtream"
                )
                else -> {}
            }
        }
    }

    LoginScreenContent(
        backgroundPosters = backgroundPosters,
        username = username,
        onUsernameChange = { username = it },
        password = password,
        onPasswordChange = { password = it },
        serverUrl = serverUrl,
        onServerUrlChange = { serverUrl = it },
        resaleCode = resaleCode,
        onResaleCodeChange = { resaleCode = it },
        selectedMethod = selectedMethod,
        onMethodChange = { selectedMethod = it },
        showServerDialog = showServerDialog,
        onShowServerDialogChange = { showServerDialog = it },
        showResaleDialog = showResaleDialog,
        onShowResaleDialogChange = { showResaleDialog = it },
        deviceMac = deviceMac,
        deviceKey = deviceKey,
        uiState = uiState,
        loadingText = loadingText,
        expirationWarning = expirationWarning,
        testStartedWarning = testStartedWarning,
        financePlans = financePlans,
        financePlansLoading = financePlansLoading,
        financePlansError = financePlansError,
        onLoginSuccess = onLoginSuccess,
        viewModel = viewModel
    )
}

@Composable
fun LoginScreenContent(
    backgroundPosters: List<String>,
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    serverUrl: String,
    onServerUrlChange: (String) -> Unit,
    resaleCode: String,
    onResaleCodeChange: (String) -> Unit,
    selectedMethod: LoginMethod?,
    onMethodChange: (LoginMethod?) -> Unit,
    showServerDialog: Boolean,
    onShowServerDialogChange: (Boolean) -> Unit,
    showResaleDialog: Boolean,
    onShowResaleDialogChange: (Boolean) -> Unit,
    deviceMac: String,
    deviceKey: String,
    uiState: LoginUiState,
    loadingText: String,
    expirationWarning: String?,
    testStartedWarning: String?,
    financePlans: List<com.mplayer.pro.network.repository.FinancePlan> = emptyList(),
    financePlansLoading: Boolean = false,
    financePlansError: String? = null,
    onLoginSuccess: () -> Unit,
    viewModel: LoginViewModel? = null // Nullable for Preview
) {
    val rd = LocalResponsiveDimensions.current

    BackHandler(enabled = selectedMethod != null) {
        onMethodChange(null)
    }

    // === PARIDADE WEB: Popup de Loading ===
    if (uiState is LoginUiState.Loading) {
        com.mplayer.pro.components.MaxxLoadingDialog(text = loadingText)
    }

    if (uiState is LoginUiState.Error) {
        LoginErrorDialog(
            message = uiState.message,
            onDismiss = { viewModel?.clearError() }
        )
    }

    if (expirationWarning != null) {
        // [007 · T011 · DEV bypass temporário] guard central: nesta rodada de DEV o
        // warning comercial nunca é force-block (state permanece para observação).
        val forceBlock = !com.mplayer.pro.core.utils.SessionManager.isGlobalEntitlementGateDevBypassed() &&
            com.mplayer.pro.core.utils.SessionManager.isPanelAccessBlocked()
        PlansAccountDialog(
            onLogout = {
                viewModel?.clearExpirationWarning()
                viewModel?.logout()
            },
            onDismiss = {
                if (!forceBlock) {
                    viewModel?.clearExpirationWarning()
                    onLoginSuccess()
                }
            },
            plans = financePlans,
            isLoading = financePlansLoading,
            errorMessage = financePlansError,
            onRetryPlans = { viewModel?.resolvePlansForCurrentContext() },
            isForceBlock = forceBlock,
            onPlanSelected = {
                viewModel?.clearExpirationWarning()
                onLoginSuccess()
            }
        )
    }

    if (testStartedWarning != null) {
        com.mplayer.pro.components.MaxxTestStartedDialog(
            expDate = testStartedWarning,
            username = com.mplayer.pro.core.utils.SessionManager.getUser(),
            password = com.mplayer.pro.core.utils.SessionManager.getPass(),
            onLogout = {
                viewModel?.clearTestStartedWarning()
                viewModel?.logout()
            },
            onDismiss = {
                viewModel?.clearTestStartedWarning()
                onLoginSuccess()
            },
            onExpired = {
                viewModel?.markTrialExpiredFromCountdown()
                onLoginSuccess()
            }
        )
    }

    // ── ROOT — fiel ao Web .root ──────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground), // background: #050505
        contentAlignment = Alignment.Center
    ) {
        // 1. FUNDO ANIMADO DE POSTERS — fiel ao Web .postersBg
        ScrollingPostersBackground(backgroundPosters)

        // 2. OVERLAY ESCURO — fiel ao Web .overlay (rgba(5,5,5,0.3))
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(WebOverlay)
        )

        // 3. CARD PRINCIPAL — fiel ao Web .card (min(75vw, 180vh))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth(0.75f) // Web: 75vw
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(24.dp))
                .then(
                    // Glow laranja atrás do card — igual Web visual
                    Modifier.shadow(
                        elevation = 24.dp,
                        shape = RoundedCornerShape(24.dp),
                        ambientColor = NeonMaxxOrange.copy(alpha = 0.5f),
                        spotColor = NeonMaxxOrange.copy(alpha = 0.7f)
                    )
                )
                .border(1.dp, NeonMaxxOrange.copy(alpha = 0.25f), RoundedCornerShape(24.dp))
                .background(WebCardBgAlpha),
            contentAlignment = Alignment.Center
        ) {
            // BORDER BEAM ANIMADO — fiel ao Web .borderBeam (offset-path 0% → 100% em 10s)
            // Antes: BorderBeamEffect() estava definida mas NUNCA era chamada.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(24.dp))
                    .border(2.dp, Color.Transparent, RoundedCornerShape(24.dp))
            ) {
                BorderBeamEffect()
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = rd.loginCardPaddingHorizontal,
                        vertical = rd.loginCardPaddingVertical
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (selectedMethod == null) {
                    CardHeaderCenter(
                        onPassword = { onMethodChange(LoginMethod.PASSWORD) },
                        onCode = { onMethodChange(LoginMethod.CODE) },
                        onXtream = { onMethodChange(LoginMethod.XTREAM) }
                    )
                } else {
                    CardHeaderForm()

                    Spacer(modifier = Modifier.height(rd.loginScaled(14.dp)))

                    AuthFormPanel(
                        method = selectedMethod,
                        username = username,
                        onUsernameChange = onUsernameChange,
                        password = password,
                        onPasswordChange = onPasswordChange,
                        serverUrl = serverUrl,
                        onServerUrlChange = onServerUrlChange,
                        resaleCode = resaleCode,
                        onResaleCodeChange = onResaleCodeChange,
                        deviceMac = deviceMac,
                        deviceKey = deviceKey,
                        uiState = uiState,
                        onBack = { onMethodChange(null) },
                        onFreeTest = {
                            if (selectedMethod == LoginMethod.PASSWORD) {
                                viewModel?.generateTest("")
                            } else {
                                onShowResaleDialogChange(true)
                            }
                        },
                        onSubmit = {
                            when (selectedMethod) {
                                LoginMethod.PASSWORD -> viewModel?.login("", username, password, onLoginSuccess, planFlow = "password")
                                LoginMethod.CODE -> viewModel?.loginWithResellerCode(resaleCode, username, password, onLoginSuccess)
                                LoginMethod.XTREAM -> viewModel?.login(serverUrl, username, password, onLoginSuccess, planFlow = "xtream")
                            }
                        }
                    )
                }
            }
        }

        // ── RODAPÉ — fiel ao Web .footer ──────────────────────────────────
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "v${com.mplayer.pro.BuildConfig.VERSION_NAME} AND • MAXX PLAYERS",
                color = VersionGray,
                fontSize = rd.loginFooterFontSize,
                fontWeight = FontWeight.Medium
            )
            if (deviceMac.isNotBlank()) {
                Text(
                    text = "MAC: $deviceMac",
                    color = VersionGray.copy(alpha = 0.8f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }
    }

    if (showServerDialog) {
        ServerConfigDialog(
            viewModel = viewModel,
            initialServer = serverUrl,
            onServerSaved = onServerUrlChange,
            onDismiss = { onShowServerDialogChange(false) },
            onLoginSuccess = onLoginSuccess
        )
    }

    if (showResaleDialog) {
        com.mplayer.pro.components.MaxxResaleCodeDialog(
            initialCode = resaleCode,
            onConfirm = { code ->
                val normalizedCode = code.trim()
                onResaleCodeChange(normalizedCode)
                onShowResaleDialogChange(false)
                viewModel?.generateTest(normalizedCode)
            },
            onSkip = {
                onResaleCodeChange("")
                onShowResaleDialogChange(false)
                viewModel?.generateTest("")
            },
            onDismiss = { onShowResaleDialogChange(false) }
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// CARD HEADER CENTER — fiel ao Web .cardHeaderCenter
// Logo centralizado + Título "Bem-vindo ao MAXX PLAYERS"
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun CardHeaderCenter(
    onPassword: () -> Unit,
    onCode: () -> Unit,
    onXtream: () -> Unit
) {
    val firstFocusRequester = remember { FocusRequester() }
    val dc = LoginColorScope
    RequestInitialFocus(firstFocusRequester) // Foco inicial no primeiro botão para navegação D-Pad
    // Foco inicial no primeiro botão — necessário para navegação por D-Pad em TV

    // Animações da logo — fiel ao Web .logoWrapBig
    val infiniteTransition = rememberInfiniteTransition(label = "logoAnimations")
    
    // Scale pulsante do container: [1 → 1.06 → 1] em 2s
    val logoScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2000
                1.06f at 1000 // Pico no meio
            },
            repeatMode = RepeatMode.Reverse
        ),
        label = "logoScale"
    )
    
    // Opacidade do glow: [0.3 → 0.8 → 0.3] em 2s
    val glowOpacity by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2000
                0.8f at 1000 // Pico no meio
            },
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowOpacity"
    )
    
    // Scale do glow: [1 → 1.2 → 1] em 2s
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 2000
                1.2f at 1000 // Pico no meio
            },
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowScale"
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
    val bw = maxWidth
    val screenW = LocalConfiguration.current.screenWidthDp.dp
    val baseH = maxHeight  // altura disponivel para responsividade vertical
    val rd = LocalResponsiveDimensions.current
    Column(
        modifier = Modifier.fillMaxWidth(0.75f), // Web: width: min(75vw, 180vh)
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Logo com brilho circular ao redor — glow limpo (igual Web position: absolute)
        Box(
            modifier = Modifier
                .width(screenW * 0.14f) // Web: 14vw
                .aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            // ÚNICO glow que pulsa atrás da logo — limpo, sem poluição
            Box(
                modifier = Modifier
                    .fillMaxSize()  // NÃO expande o layout
                    .scale(glowScale) // Pulsa junto com a logo
                    .alpha(glowOpacity) // Pulsa
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                dc.accent.copy(alpha = 0.55f),
                                dc.accent.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
            // Logo image original — fiel ao Web .logoWrapBig (14vw)
            AsyncImage(
                model = "android.resource://com.mplayer.pro/${com.mplayer.pro.R.drawable.ic_maxx_player}",
                contentDescription = "MAXX PLAYERS",
                modifier = Modifier
                    .width(rd.loginLogoWidth) // Web: width: 14vw; height: auto
                    .scale(logoScale),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(modifier = Modifier.height(baseH * 0.035f)) // Web proporcional: ~3.5% da altura disponivel

        // Título — fiel ao Web .welcomeTitleBig (2.4vw equiv)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bem-vindo ao ",
                color = Color(0xE6FFFFFF), // rgba(255,255,255,0.9)
                fontSize = rd.loginTitleFontSize,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "MAXX PLAYERS",
                color = dc.accent,
                fontSize = rd.loginTitleFontSize,
                fontWeight = FontWeight.Black // 900
            )
        }

        Text(
            text = "Escolha seu tipo de login para aproveitar o melhor do streaming",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = rd.loginSubtitleFontSize,
            modifier = Modifier.padding(top = rd.loginSubtitleTopPadding)
        )

        Spacer(modifier = Modifier.height(baseH * 0.028f)) // ~2.8% da altura disponivel

        // Grid de métodos — FIEL AO WEB: 3 cards lado a lado com MARGENS LATERAIS (não ocupam toda a largura)
        val methodCardW = bw * 0.30f
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = screenW * 0.025f), // Web: padding 2.5vw (clamp(24px,2.5vw,40px))
            horizontalArrangement = Arrangement.spacedBy(screenW * 0.0125f) // Web: gap 1.25vw
        ) {
            MethodCard(
                icon = "🔑",
                title = "Entrar com a senha",
                description = "Faça login com seu nome de usuário e senha",
                cardW = methodCardW,
                screenW = screenW,
                baseH = baseH,
                modifier = Modifier.weight(1f),
                focusRequester = firstFocusRequester,
                onClick = onPassword
            )
            MethodCard(
                icon = "🌐",
                title = "Entrar com o código",
                description = "Faça login com seu código do servidor",
                cardW = methodCardW,
                screenW = screenW,
                baseH = baseH,
                modifier = Modifier.weight(1f),
                onClick = onCode
            )
            MethodCard(
                icon = "📡",
                title = "Entrar com Xtream",
                description = "Faça login com seu código DNS",
                cardW = methodCardW,
                screenW = screenW,
                baseH = baseH,
                modifier = Modifier.weight(1f),
                onClick = onXtream
            )
        }
    }
    }
}


@Composable
private fun CardHeaderForm() {
    val dc = LoginColorScope
    val rd = LocalResponsiveDimensions.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        // Logo pequena com glow — fiel ao Web .logoWrap
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(rd.loginScaled(75.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                dc.accent.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        )
                    )
                    .blur(rd.loginScaled(15.dp))
            )
            AsyncImage(
                model = "android.resource://com.mplayer.pro/${com.mplayer.pro.R.drawable.ic_maxx_player}",
                contentDescription = "MAXX PLAYERS",
                modifier = Modifier
                    .height(rd.loginScaled(50.dp))
                    .shadow(rd.loginScaled(8.dp), ambientColor = dc.accent, spotColor = dc.accent),
                contentScale = ContentScale.Fit
            )
        }

        Column(modifier = Modifier.padding(start = rd.loginScaled(14.dp))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Bem-vindo ao ",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = rd.loginScaled(18.sp),
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "MAXX PLAYERS",
                    color = dc.accent,
                    fontSize = rd.loginScaled(18.sp),
                    fontWeight = FontWeight.Black
                )
            }
            Text(
                text = "Escolha seu tipo de login para aproveitar o melhor do streaming",
                color = Color.White.copy(alpha = 0.4f),
                fontSize = rd.loginScaled(12.sp)
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// METHOD CARD — fiel ao Web .methodCard
// NEUTRO (sem destaque fixo) até foco — fiel ao Web
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun MethodCard(
    icon: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    cardW: androidx.compose.ui.unit.Dp = 200.dp,
    screenW: androidx.compose.ui.unit.Dp = 1920.dp,
    baseH: androidx.compose.ui.unit.Dp = 720.dp, // altura disponivel para responsividade vertical
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dc = LoginColorScope
    val glow = dc.accent.copy(alpha = 0.35f)
    val rd = LocalResponsiveDimensions.current
    val methodDescriptionFontSize = if (rd.loginCTAHeight < Dimens.LoginCTAHeight) {
        rd.loginMethodDescFontSize * 0.92f
    } else {
        rd.loginMethodDescFontSize
    }

    Column(
            modifier = modifier  // USA o modifier recebido (com weight(1f) do chamador)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                .clip(RoundedCornerShape(cardW * 0.04f))
                .background(if (isFocused) dc.accent.copy(alpha = 0.15f) else WebMethodBg)
                .border(
                    width = 2.dp,
                    color = if (isFocused) dc.accent else Color.White.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(cardW * 0.04f)
                )
                .then(
                    if (isFocused) Modifier.shadow(
                        elevation = 20.dp,
                        shape = RoundedCornerShape(cardW * 0.04f),
                        ambientColor = glow,
                        spotColor = glow
                    ) else Modifier
                )
                .onFocusChanged { state ->
                    if (state.isFocused && !wasFocused) SoundManager.playFocus()
                    isFocused = state.isFocused
                    wasFocused = state.isFocused
                }
                .focusable()
                .clickable {
                    SoundManager.playClick()
                    onClick()
                }
                .padding(vertical = baseH * 0.042f, horizontal = rd.loginMethodCardPaddingHorizontal), // Web: padding 2.19vw 1.25vw, vertical responsivo a altura
                verticalArrangement = Arrangement.spacedBy(rd.loginMethodCardGap), // Web: gap 0.78vw, responsivo a altura
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = icon,
                fontSize = rd.loginMethodIconFontSize,
                modifier = Modifier
                    .alpha(if (isFocused) 1f else 0.8f)
            )

            Text(
                text = title,
                color = White,
                fontSize = rd.loginMethodTitleFontSize,
                fontWeight = FontWeight.ExtraBold, // 800
                textAlign = TextAlign.Center
            )

            Text(
                text = description,
                color = SubtitleGray,
                fontSize = methodDescriptionFontSize,
                textAlign = TextAlign.Center,
                lineHeight = rd.loginMethodDescLineHeight
            )
        }
    }

// ═══════════════════════════════════════════════════════════════════
// AUTH FORM PANEL — fiel ao Web .formArea
// Layout 2 colunas: Form | QR Panel
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun AuthFormPanel(
    method: LoginMethod,
    username: String,
    onUsernameChange: (String) -> Unit,
    password: String,
    onPasswordChange: (String) -> Unit,
    serverUrl: String,
    onServerUrlChange: (String) -> Unit,
    resaleCode: String,
    onResaleCodeChange: (String) -> Unit,
    deviceMac: String,
    deviceKey: String,
    uiState: LoginUiState,
    onBack: () -> Unit,
    onFreeTest: () -> Unit,
    onSubmit: () -> Unit
) {
    val backFocusRequester = remember { FocusRequester() }
    val dc = LoginColorScope
    val rd = LocalResponsiveDimensions.current
    RequestInitialFocus(backFocusRequester)

    val title = when (method) {
        LoginMethod.PASSWORD -> "Entrar com a senha"
        LoginMethod.CODE -> "Entrar com o código"
        LoginMethod.XTREAM -> "Entrar com Xtream"
    }
    val subtitle = when (method) {
        LoginMethod.PASSWORD -> "Antes de continuar, faça login com seu nome de usuário e senha"
        LoginMethod.CODE -> "Faça login com seu código do revendedor, usuário e senha"
        LoginMethod.XTREAM -> "Faça login com seu código DNS"
    }
    val fieldGap = if (method == LoginMethod.CODE) rd.loginScaled(8.dp) else rd.loginScaled(10.dp)
    val submitTopGap = if (method == LoginMethod.CODE) rd.loginScaled(10.dp) else rd.loginScaled(18.dp)

    // Layout 2 colunas — fiel ao Web .formTwoCol (gap: 32px)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(rd.loginFormGap),
        verticalAlignment = Alignment.Top
    ) {
        // ── COLUNA ESQUERDA — fiel ao Web .formLeft + .formContent
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.Start
        ) {
            // Botão voltar — fiel ao Web .backBtn
            var backFocused by remember { mutableStateOf(false) }
            val backScale by animateFloatAsState(if (backFocused) 1.05f else 1f, label = "back")
            Row(
                modifier = Modifier
                    .focusRequester(backFocusRequester) // Associado ao FocusRequester para navegação D-Pad
                    .scale(backScale)
                    .clip(RoundedCornerShape(8.dp))
                    .onFocusChanged { backFocused = it.isFocused }
                    .focusable()
                    .clickable {
                        SoundManager.playClick()
                        onBack()
                    }
                    .padding(vertical = rd.loginScaled(4.dp)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "←",
                    color = SubtitleGray,
                    fontSize = rd.loginScaled(18.sp),
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(rd.loginScaled(6.dp)))
                Text(
                    text = "VOLTAR",
                    color = SubtitleGray,
                    fontSize = rd.loginScaled(12.sp),
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(rd.loginScaled(16.dp)))

            // Título do método — fiel ao Web .formTitle (14px, 800)
            Text(
                text = title,
                color = White,
                fontSize = rd.loginScaled(14.sp),
                fontWeight = FontWeight.ExtraBold // 800
            )
            Spacer(modifier = Modifier.height(rd.loginScaled(4.dp)))

            // Subtítulo — fiel ao Web .formSubtitle (11px)
            Text(
                text = subtitle,
                color = SubtitleGray,
                fontSize = rd.loginScaled(11.sp),
                modifier = Modifier.padding(bottom = rd.loginScaled(10.dp))
            )

            // Campos específicos por método
            if (method == LoginMethod.XTREAM) {
                FieldLabel("XTREAM OU DNS")
                LoginTextField(
                    value = serverUrl,
                    onValueChange = onServerUrlChange,
                    placeholder = "dns.exemplo.com",
                    keyboardType = KeyboardType.Uri
                )
                Spacer(modifier = Modifier.height(fieldGap))
            }

            if (method == LoginMethod.CODE) {
                FieldLabel("CÓDIGO DO REVENDEDOR")
                LoginTextField(
                    value = resaleCode,
                    onValueChange = onResaleCodeChange,
                    placeholder = "Ex: 885522"
                )
                Spacer(modifier = Modifier.height(fieldGap))
            }

    // Campos usuário e senha
    FieldLabel(if (method == LoginMethod.PASSWORD) "USUÁRIO" else "NOME DE USUÁRIO")
    LoginTextField(
        value = username,
        onValueChange = onUsernameChange,
        placeholder = if (method == LoginMethod.PASSWORD) "Nome de usuário" else "Usuário"
    )
    Spacer(modifier = Modifier.height(fieldGap))

    FieldLabel("SENHA")
    LoginTextField(
        value = password,
        onValueChange = onPasswordChange,
        placeholder = if (method == LoginMethod.PASSWORD) "Sua senha" else "Senha",
        isPassword = false, // PARIDADE WEB: senha visível como no Web
        onSubmit = onSubmit
    )

            // Erro — fiel ao Web .errorMsg
            if (uiState is LoginUiState.Error) {
                Spacer(modifier = Modifier.height(rd.loginScaled(8.dp)))
                Text(
                    text = "⚠ ${uiState.message}",
                    color = Color(0xFFFF6B6B),
                    fontSize = rd.loginScaled(12.sp)
                )
            }

            Spacer(modifier = Modifier.height(submitTopGap))

            // Botão entrar — fiel ao Web .btnEntrar
            PrimaryLoginButton(
                text = if (method == LoginMethod.XTREAM) "CONECTAR ▶" else "ENTRAR ▶",
                onClick = onSubmit
            )

            Spacer(modifier = Modifier.height(rd.loginScaled(8.dp)))

            // Botão secundário — fiel ao Web
            if (method == LoginMethod.PASSWORD || method == LoginMethod.CODE) {
                FreeTestButton(onClick = onFreeTest)
            }
        }

        // ── COLUNA DIREITA — fiel ao Web .qrPanel (260px)
        DeviceAccessPanel(
            deviceMac = deviceMac,
            deviceKey = deviceKey,
            modifier = Modifier.width(rd.loginQRWidth)
        )
    }
}

@Composable
private fun FreeTestButton(onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1f, label = "freeTest")
    val dc = LoginColorScope
    val rd = LocalResponsiveDimensions.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(rd.loginScaled(Dimens.LoginFreeTestHeight))
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) dc.accent.copy(alpha = 0.15f) else WebBtnTestBg)
            .border(
                width = 1.dp,
                color = if (isFocused) Color.White.copy(alpha = 0.2f) else WebBtnTestBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "💎 TESTE GRÁTIS",
            color = if (isFocused) White else White.copy(alpha = 0.5f),
            fontSize = rd.loginScaled(11.sp),
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    val rd = LocalResponsiveDimensions.current
    Text(
        text = text,
        color = SubtitleGray,
        fontSize = rd.loginScaled(10.sp),
        fontWeight = FontWeight.Bold, // 700
        letterSpacing = rd.loginScaled(0.3.sp),
        modifier = Modifier.padding(bottom = rd.loginScaled(4.dp))
    )
}

// ═══════════════════════════════════════════════════════════════════
// DEVICE ACCESS PANEL — fiel ao Web .qrPanel
// Coluna direita do formulário com QR code + device info
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun DeviceAccessPanel(
    deviceMac: String,
    deviceKey: String,
    modifier: Modifier = Modifier
) {
    val dc = LoginColorScope
    val rd = LocalResponsiveDimensions.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF111111).copy(alpha = 0.6f)) // Web rgba(17,17,17,0.6)
            .border(1.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(16.dp))
            .padding(horizontal = rd.loginScaled(20.dp), vertical = rd.loginScaled(24.dp)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Para adicionar uma lista de reprodução do nosso site, visite:",
            color = SubtitleGray.copy(alpha = 0.5f),
            fontSize = rd.loginScaled(11.sp),
            textAlign = TextAlign.Center,
            lineHeight = rd.loginScaled(17.sp)
        )
        Spacer(modifier = Modifier.height(rd.loginScaled(6.dp)))
        Text(
            text = ImageUrls.APP_URL,
            color = dc.accent,
            fontSize = rd.loginScaled(12.sp),
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(rd.loginScaled(10.dp)))
        Text(
            text = "Ou",
            color = White.copy(alpha = 0.3f),
            fontSize = rd.loginScaled(11.sp),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(rd.loginScaled(10.dp)))

        // QR Code
        AsyncImage(
            model = "https://api.qrserver.com/v1/create-qr-code/?data=${Uri.encode(ImageUrls.APP_URL)}&size=150x150&bgcolor=111111&color=FFFFFF",
            contentDescription = "QR Code",
            modifier = Modifier
                .size(rd.loginScaled(130.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF111111))
                .border(1.dp, White.copy(alpha = 0.1f), RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.height(rd.loginScaled(16.dp)))

        // Device info
        DeviceInfoRow(label = "Endereço Mac:", value = deviceMac)
        Spacer(modifier = Modifier.height(rd.loginScaled(8.dp)))
        DeviceInfoRow(label = "Chave do dispositivo:", value = deviceKey)
    }
}

@Composable
private fun DeviceInfoRow(label: String, value: String) {
    val dc = LoginColorScope
    val rd = LocalResponsiveDimensions.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = SubtitleGray.copy(alpha = 0.8f), // rgba(255,255,255,0.35) ≈ #59FFFFFF
            fontSize = rd.loginScaled(10.sp),
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(rd.loginScaled(3.dp)))
        Text(
            text = value,
            color = dc.accent,
            fontSize = rd.loginScaled(12.sp),
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = rd.loginScaled(1.sp)
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// PRIMARY LOGIN BUTTON — fiel ao Web .btnEntrar
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun PrimaryLoginButton(text: String, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dc = LoginColorScope
    val accent = dc.accent // #FC5F16
    val glow = accent.copy(alpha = 0.55f)
    val scale by animateFloatAsState(if (isFocused) 1.03f else 1f, label = "enter")
    val rd = LocalResponsiveDimensions.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(rd.loginCTAHeight) // Web 40px
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isFocused) accent else accent.copy(alpha = 0.9f))
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = accent,
                shape = RoundedCornerShape(10.dp)
            )
            .then(
                if (isFocused) Modifier.shadow(
                    elevation = 20.dp,
                    shape = RoundedCornerShape(10.dp),
                    ambientColor = glow,
                    spotColor = glow
                ) else Modifier
            )
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = rd.loginScaled(14.sp),
            fontWeight = FontWeight.ExtraBold // 800
        )
    }
}

// ═══════════════════════════════════════════════════════════════════
// LOGIN TEXT FIELD — fiel ao Web .field
// ═══════════════════════════════════════════════════════════════════

@Composable
private fun LoginTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    onSubmit: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dc = LoginColorScope
    val focus = dc.accent
    val scale by animateFloatAsState(if (isFocused) 1.01f else 1f, label = "field")
    val rd = LocalResponsiveDimensions.current

    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .height(rd.loginFieldHeight)
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .background(WebFieldBg)
            .border(
                width = 1.dp,
                color = if (isFocused) focus else WebFieldBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
            },
        visualTransformation = VisualTransformation.None,
        textStyle = LocalTextStyle.current.copy(
            color = White,
            fontSize = rd.loginScaled(13.sp)
        ),
        cursorBrush = SolidColor(focus),
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = if (onSubmit != null) ImeAction.Done else ImeAction.Default
        ),
        keyboardActions = KeyboardActions(
            onDone = { onSubmit?.invoke() }
        ),
        singleLine = true,
        decorationBox = { innerTextField ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = rd.loginScaled(12.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = White.copy(alpha = 0.3f),
                        fontSize = rd.loginScaled(13.sp)
                    )
                }
                innerTextField()
            }
        }
    )
}

// ═══════════════════════════════════════════════════════════════════
// SERVER CONFIG DIALOG — fiel ao Web
// ═══════════════════════════════════════════════════════════════════

@Composable
fun ServerConfigDialog(
    viewModel: LoginViewModel?,
    initialServer: String,
    onServerSaved: (String) -> Unit,
    onDismiss: () -> Unit,
    onLoginSuccess: () -> Unit
) {
    var server by remember {
        mutableStateOf(
            initialServer.takeIf { it.isNotBlank() }
                ?: com.mplayer.pro.core.utils.SessionManager.getUrl().orEmpty()
        )
    }
    var user by remember { mutableStateOf(com.mplayer.pro.core.utils.SessionManager.getUser().orEmpty()) }
    var pass by remember { mutableStateOf(com.mplayer.pro.core.utils.SessionManager.getPass().orEmpty()) }
    val dc = LoginColorScope

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .width(520.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(WebCardBgAlpha)
                .border(1.5.dp, dc.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "📡 Entrar com Xtream",
                color = dc.accent,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Configure DNS, usuário e senha.",
                color = SubtitleGray,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(18.dp))

            FieldLabel("XTREAM OU DNS")
            LoginTextField(
                value = server,
                onValueChange = { server = it },
                placeholder = "dns.exemplo.com",
                keyboardType = KeyboardType.Uri
            )
            Spacer(modifier = Modifier.height(10.dp))
            FieldLabel("NOME DE USUÁRIO")
            LoginTextField(value = user, onValueChange = { user = it }, placeholder = "Usuário")
            Spacer(modifier = Modifier.height(10.dp))
            FieldLabel("SENHA")
            LoginTextField(value = pass, onValueChange = { pass = it }, placeholder = "Senha", isPassword = false) // PARIDADE WEB: senha visível como no Web

            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Botão cancelar
                val cancelFocused = remember { mutableStateOf(false) }
                val cancelScale by animateFloatAsState(if (cancelFocused.value) 1.02f else 1f, label = "cancel")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .scale(cancelScale)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x0AFFFFFF))
                        .border(1.dp, WebBtnTestBorder, RoundedCornerShape(10.dp))
                        .onFocusChanged { cancelFocused.value = it.isFocused }
                        .focusable()
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("CANCELAR", color = White.copy(alpha = 0.6f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                // Botão conectar
                Box(modifier = Modifier.weight(1.5f)) {
                    PrimaryLoginButton(
                        text = "CONECTAR ▶",
                        onClick = {
                            onServerSaved(server)
                            viewModel?.login(server, user, pass, onLoginSuccess, planFlow = "xtream")
                        }
                    )
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════════════
// LOGIN ERROR DIALOG — fiel ao Web
// ═══════════════════════════════════════════════════════════════════

@Composable
internal fun LoginErrorDialog(message: String, onDismiss: () -> Unit) {
    val dc = LoginColorScope
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(WebCardBgAlpha)
                .border(1.5.dp, dc.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "⚠",
                color = dc.accent,
                fontSize = 42.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Atenção",
                color = dc.accent,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = message,
                color = SubtitleGray,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            PrimaryLoginButton(text = "ENTENDI", onClick = onDismiss)
        }
    }
}

// ── MODAL DE PLANOS DO PAINEL (igual Web PlansModal) ──
@Composable
fun FinancePlansDialog(
    plans: List<com.mplayer.pro.network.repository.FinancePlan>,
    onDismiss: () -> Unit,
    onSelectPlan: (com.mplayer.pro.network.repository.FinancePlan) -> Unit
) {
    val dc = com.mplayer.pro.core.branding.LocalDynamicColors.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Escolha seu plano", fontWeight = FontWeight.Black, fontSize = 20.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                plans.forEach { plan ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF111111))
                            .clickable { onSelectPlan(plan) }
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(plan.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                                Spacer(Modifier.height(4.dp))
                                Text("R$ %.2f".format(plan.price), fontSize = 14.sp, color = dc.accent)
                            }
                            Text("${plan.durationDays} dias", fontSize = 13.sp, color = com.mplayer.pro.ui.theme.TextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Fechar", color = dc.accent)
            }
        }
    )
}

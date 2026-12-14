package com.mplayer.pro.features.settings

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.WbSunny
import com.mplayer.pro.weather.AtmosphericCondition
import com.mplayer.pro.weather.CommemorativeEvent
import com.mplayer.pro.weather.EffectIntensity
import com.mplayer.pro.weather.PerformanceProfile
import com.mplayer.pro.weather.WeatherEffectMode
import com.mplayer.pro.weather.WeatherManager
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.DynamicColorPalette
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.constants.ImageUrls
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.core.utils.focusRingShape
import kotlinx.coroutines.delay

// ============================================================
// MAXX PLAYER ANDROID — Settings Drawer
// FIEL ao Web `SettingsDrawer.tsx` + CSS:
//   overlay  padding 60px 44px + radial glow dc.focus (calc real) + fade
//   drawer   min(680px, 100vw-88px) x min(610px, 100vh-120px)
//   header   só borda INFERIOR (border-bottom), logo/divisor/avatar
//   body     2 colunas (rail 165px | conteúdo), separadores entre rows
//   foco     preso no modal (D-Pad não escapa) + Back/ESC fecha
//   cores    dinâmicas do painel (LocalDynamicColors) — SEM cor fixa
// ============================================================

private enum class DrawerSection(val label: String) {
    Conta("Conta"),
    Player("Player"),
    Aparencia("Aparência"),
    Rede("Rede"),
    Sistema("Sistema")
}

@Composable
fun SettingsScreen(
    onLogout: () -> Unit = {},
    onNavigate: (String) -> Unit = {},
    onBack: () -> Unit = {}
) {
    val dc = LocalDynamicColors.current
    var activeTab by remember { mutableStateOf(DrawerSection.Conta) }
    var visible by remember { mutableStateOf(false) }
    val firstTabFocusRequester = remember { FocusRequester() }

    // Animação de entrada: fade do overlay + slide/scale do drawer.
    LaunchedEffect(Unit) {
        delay(20)
        visible = true
        delay(160)
        runCatching { firstTabFocusRequester.requestFocus() }
    }

    // Fade do overlay (fiel Web .overlay::fadeIn).
    val overlayAlpha by animateFloatAsState(if (visible) 1f else 0f, tween(180), label = "overlayAlpha")

    // Slide+scale do drawer (fiel Web .drawer::slideIn).
    val drawerSlide by animateFloatAsState(if (visible) 1f else 0f, tween(220), label = "drawerSlide")

    Dialog(
        onDismissRequest = onBack,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = true)
    ) {
        // OVERLAY tela cheia: radial glow dc.focus calculado com o tamanho REAL (x=largura*0.7, y=altura*0.2).
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = overlayAlpha }
                        .drawWithCache {
                            val glowW = this.size.width
                            val glowH = this.size.height
                            val glowCenter = Offset(glowW * 0.70f, glowH * 0.20f)
                            val brush = Brush.radialGradient(
                                colors = listOf(dc.focus.copy(alpha = 0.08f), Color.Transparent),
                                center = glowCenter,
                                radius = glowH * 0.45f
                            )
                            onDrawBehind {
                                drawRect(brush)
                                // Fundo preto translúcido por cima do glow (fiel Web .overlay bg)
                                drawRect(Color.Black.copy(alpha = 0.72f * overlayAlpha))
                            }
                        },
                    contentAlignment = Alignment.CenterEnd
                ) {
            // Padding EXTERNO no overlay (Web .overlay padding 60px 44px). Drawer interno fica com
            // largura real 680dp e altura máx 610dp. Em telas menores encolhe (fillMaxHeight - margens).
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(max = 680.dp + 88.dp)
                    .padding(horizontal = 44.dp, vertical = 60.dp)
                    .graphicsLayer {
                        alpha = drawerSlide
                        scaleX = 0.98f + 0.02f * drawerSlide
                        scaleY = 0.98f + 0.02f * drawerSlide
                        translationX = (1f - drawerSlide) * 24f
                    }
            ) {
                // DRAWER: largura real 680dp, altura máx 610dp (fiel Web min(680px,100vw-88) x min(610,100vh-120)).
                DrawerPanel(
                    dc = dc,
                    activeTab = activeTab,
                    onTabChange = { activeTab = it },
                    firstTabFocusRequester = firstTabFocusRequester,
                    onNavigate = onNavigate,
                    onLogout = onLogout,
                    onBack = onBack
                )
            }
        }
    }
}

@Composable
private fun DrawerPanel(
    dc: DynamicColorPalette,
    activeTab: DrawerSection,
    onTabChange: (DrawerSection) -> Unit,
    firstTabFocusRequester: FocusRequester,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 680.dp)
            .fillMaxHeight()
            .heightIn(max = 610.dp)
            // Prende o foco NO MODAL: intercepta DPAD/Back/ESC para nunca escapar p/ Home/TopNav.
            .onPreviewKeyEvent { keyEvent ->
                            if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_UP) return@onPreviewKeyEvent false
                            val code = keyEvent.nativeKeyEvent.keyCode
                when (code) {
                    KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_ESCAPE -> {
                        onBack()
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_UP,
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT ->
                        // Deixa o focus system navegar DENTRO do drawer (Dialog já isola o foco externo).
                        false
                    else -> false
                }
            }
            .shadow(24.dp, RoundedCornerShape(20.dp), ambientColor = dc.focus.copy(alpha = 0.10f), spotColor = dc.focus.copy(alpha = 0.10f))
            .graphicsLayer { shadowElevation = 24f; spotShadowColor = dc.focus.copy(alpha = 0.10f) }
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xF2141714),
                        Color(0xF20B0D0B)
                    )
                )
            )
            .border(1.dp, dc.focus.copy(alpha = 0.32f), RoundedCornerShape(20.dp))
    ) {
        SettingsHeader(dc)
        SettingsBody(
            dc = dc,
            activeTab = activeTab,
            onTabChange = onTabChange,
            firstTabFocusRequester = firstTabFocusRequester,
            onNavigate = onNavigate,
            onLogout = onLogout
        )
    }
}

// ────────────────────────────────────────────────────────────
// HEADER (fiel Web .header)
// ────────────────────────────────────────────────────────────
@Composable
private fun SettingsHeader(dc: DynamicColorPalette) {
    val logoUrl = runCatching { ImageUrls.LOGO }
        .getOrDefault("android.resource://com.mplayer.pro/com.mplayer.pro:drawable/ic_maxx_player")

    // Header em Column: conteúdo (Row) + linha inferior (border-bottom) — fiel Web .header::border-bottom.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        dc.focus.copy(alpha = 0.075f),
                        Color.Black.copy(alpha = 0.08f),
                        Color.Transparent
                    )
                )
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Logo MAXX PLAYERS (fiel Web .headerBrand)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AsyncImage(
                    model = logoUrl,
                    contentDescription = "MAXX PLAYERS",
                    modifier = Modifier.size(32.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("MAXX", color = dc.focus, fontSize = 16.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp, lineHeight = 14.sp)
                    Text("PLAYERS", color = dc.text.copy(alpha = 0.76f), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.2.sp, lineHeight = 8.sp)
                }
            }

            // Divisor vertical (fiel Web .headerDivider) — com espaçamento correto
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(36.dp)
                    .background(dc.text.copy(alpha = 0.08f))
            )
            Spacer(Modifier.width(14.dp))

            // Avatar + "Configurações" (fiel Web .headerProfile)
            AvatarCircle(dc)
            Spacer(Modifier.width(10.dp))
            Column {
                Text("Configurações", color = dc.text, fontSize = 19.sp, fontWeight = FontWeight.Black, lineHeight = 21.sp)
                Text("Personalize sua experiência", color = dc.text.copy(alpha = 0.58f), fontSize = 12.sp)
            }
        }
        // Linha inferior do header (fiel Web .header::border-bottom: rgba(255,255,255,0.06))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(dc.text.copy(alpha = 0.06f))
        )
    }
}

@Composable
private fun AvatarCircle(dc: DynamicColorPalette) {
    val avatar = SessionManager.getActiveAvatar()
    val defaultLogoUrl = ImageUrls.DEFAULT_LOGO

    Box(
        modifier = Modifier
            .size(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(
                Brush.radialGradient(
                    listOf(dc.focus.copy(alpha = 0.38f), Color.Black.copy(alpha = 0.45f))
                )
            )
            .border(1.dp, dc.focus.copy(alpha = 0.85f), RoundedCornerShape(25.dp))
            .shadow(6.dp, RoundedCornerShape(25.dp), ambientColor = dc.focus.copy(alpha = 0.45f), spotColor = dc.focus.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center
    ) {
        if (!avatar.isNullOrBlank()) {
            AsyncImage(
                model = avatar,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(25.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            AsyncImage(
                model = defaultLogoUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().padding(6.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

// ────────────────────────────────────────────────────────────
// BODY — 2 colunas (fiel Web .body: 165px | 1fr, border-right)
// ────────────────────────────────────────────────────────────
@Composable
private fun SettingsBody(
    dc: DynamicColorPalette,
    activeTab: DrawerSection,
    onTabChange: (DrawerSection) -> Unit,
    firstTabFocusRequester: FocusRequester,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.Top
    ) {
        // RAIL ESQUERDO — categorias (fiel Web .leftRail 165px + border-right)
        Column(
            modifier = Modifier
                .width(165.dp)
                .fillMaxHeight()
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.26f), Color.Black.copy(alpha = 0.42f))))
                .border(
                    width = 0.dp,
                    color = Color.Transparent,
                    shape = RoundedCornerShape(0.dp)
                )
                .padding(top = 10.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DrawerSection.entries.forEach { section ->
                DrawerTabButton(
                    section = section,
                    active = activeTab == section,
                    accent = dc.focus,
                    focusRequester = if (section == DrawerSection.Conta) firstTabFocusRequester else null,
                    onPress = { onTabChange(section) },
                    onFocus = { onTabChange(section) }
                )
            }
        }

        // Divisor vertical do rail (fiel Web .leftRail::border-right)
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(dc.text.copy(alpha = 0.07f))
        )

        // CONTEÚDO DIREITO — categoria ativa (fiel Web .content, scroll)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(top = 10.dp, bottom = 12.dp, end = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                when (activeTab) {
                    DrawerSection.Conta -> SectionConta(dc, onNavigate)
                    DrawerSection.Player -> SectionPlayer(dc, onNavigate)
                    DrawerSection.Aparencia -> SectionAparencia(dc)
                    DrawerSection.Rede -> SectionRede(dc, onNavigate)
                    DrawerSection.Sistema -> SectionSistema(dc, onNavigate, onLogout)
                }
            }
        }
    }
}

// ────────────────────────────────────────────────────────────
// TAB BUTTON (categoria) — fiel Web .tabBtn
// ────────────────────────────────────────────────────────────
@Composable
private fun DrawerTabButton(
    section: DrawerSection,
    active: Boolean,
    accent: Color,
    focusRequester: FocusRequester?,
    onPress: () -> Unit,
    onFocus: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.02f else 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 9.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused || active) accent.copy(alpha = 0.08f) else Color.Transparent)
            .border(1.dp, if (focused || active) accent.copy(alpha = 0.75f) else Color.Transparent, RoundedCornerShape(10.dp))
            .focusRingShape(isFocused = focused, color = accent, shape = RoundedCornerShape(10.dp))
            .onFocusChanged {
                if (it.isFocused) {
                    SoundManager.playFocus()
                    onFocus()
                }
                focused = it.isFocused
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onPress()
            }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(
                imageVector = sectionIcon(section),
                contentDescription = null,
                tint = if (focused || active) accent else Color.White.copy(alpha = 0.72f),
                modifier = Modifier.size(16.dp)
            )
            Text(
                section.label,
                color = if (focused || active) Color.White else Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

private fun sectionIcon(section: DrawerSection): ImageVector = when (section) {
    DrawerSection.Conta -> Icons.Default.Person   // ícone de conta/pessoa (não engrenagem)
    DrawerSection.Player -> Icons.Default.PlayArrow
    DrawerSection.Aparencia -> Icons.Default.Palette
    DrawerSection.Rede -> Icons.Default.Wifi
    DrawerSection.Sistema -> Icons.Default.Tune
}

// ────────────────────────────────────────────────────────────
// SEÇÕES
// ────────────────────────────────────────────────────────────
@Composable
private fun SectionConta(dc: DynamicColorPalette, onNavigate: (String) -> Unit) {
    SettingSectionTitle("Conta", dc.focus) {
        DrawerItem(
            label = "Meus Planos",
            detail = "Plano Premium",
            icon = Icons.Default.CreditCard,
            accent = dc.focus,
            showTopBorder = false,
            onClick = { onNavigate("/settings/plans") }
        )
        DrawerItem(
            label = "Perfis de Usuário",
            detail = "1 perfil",
            icon = Icons.Default.Groups,
            accent = dc.focus,
            onClick = { onNavigate("/profiles") }
        )
    }
}

@Composable
private fun SectionPlayer(dc: DynamicColorPalette, onNavigate: (String) -> Unit) {
    var motorState by remember { mutableStateOf(SessionManager.getVideoPlayer()) }
    var autoplayEnabled by remember { mutableStateOf(SessionManager.isAutoplayNextEpisodeEnabled()) }
    SettingSectionTitle("Player", dc.focus) {
        DrawerItem(
            label = "Configurações do Player",
            detail = "Personalizado",
            icon = Icons.Default.Tune,
            accent = dc.focus,
            showTopBorder = false,
            onClick = { onNavigate("/settings/player") }
        )
        DrawerItem(
            label = "Motor",
            detail = motorLabel(motorState),
            icon = Icons.Default.Memory,
            accent = dc.focus,
            onClick = { motorState = cycleMotor(motorState) }
        )
        DrawerItem(
            label = "Autoplay próximo episódio",
            detail = if (autoplayEnabled) "ON" else "OFF",
            icon = Icons.Default.PlayArrow,
            accent = dc.focus,
            toggle = true,
            onClick = {
                val next = !autoplayEnabled
                autoplayEnabled = next
                SessionManager.setAutoplayNextEpisode(next)
            }
        )
        DrawerItem(
            label = "Buffer",
            detail = bufferLabel(),
            icon = Icons.Default.Storage,
            accent = dc.focus,
            onClick = { cycleBuffer() }
        )
    }
}

@Composable
private fun SectionAparencia(dc: DynamicColorPalette) {
    var animationsOn by remember { mutableStateOf(true) }
    val weatherState by WeatherManager.uiState.collectAsState()
    val s = weatherState.settings
    val masterOn = s.masterEnabled

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SettingSectionTitle("Aparência", dc.focus) {
            DrawerItem(
                label = "Tema",
                detail = SessionManager.getTheme(),
                icon = Icons.Default.Palette,
                accent = dc.focus,
                showTopBorder = false,
                onClick = { cycleTheme() }
            )
            DrawerItem(
                label = "Animações",
                detail = if (animationsOn) "ON" else "OFF",
                icon = Icons.Default.AutoAwesome,
                accent = dc.focus,
                toggle = true,
                toggleChecked = animationsOn,
                onClick = { animationsOn = !animationsOn }
            )
        }

        SettingSectionTitle("Clima e Efeitos Ambientais", dc.focus) {
            // Interruptor principal
            DrawerItem(
                label = "Efeitos Ambientais",
                detail = if (masterOn) "ATIVADO" else "DESATIVADO",
                icon = Icons.Default.AutoAwesome,
                accent = dc.focus,
                toggle = true,
                toggleChecked = masterOn,
                showTopBorder = false,
                onClick = { WeatherManager.setMasterEffectsEnabled(!masterOn) }
            )

            // Efeitos climáticos (Automático / Manual / Desativado)
            DrawerItem(
                label = "Efeitos climáticos",
                detail = if (masterOn) s.weatherMode.label else "Desativado (Geral OFF)",
                icon = Icons.Default.Cloud,
                accent = dc.focus,
                enabled = masterOn,
                onClick = {
                    val modes = WeatherEffectMode.entries
                    val next = modes[(modes.indexOf(s.weatherMode) + 1) % modes.size]
                    WeatherManager.setWeatherEffectMode(next)
                }
            )

            // Simulação manual de clima (visível quando em modo Manual)
            if (s.weatherMode == WeatherEffectMode.MANUAL) {
                val curManual = s.manualCondition ?: AtmosphericCondition.RAIN
                DrawerItem(
                    label = "Simulação climática",
                    detail = curManual.label,
                    icon = Icons.Default.WbSunny,
                    accent = dc.focus,
                    enabled = masterOn,
                    onClick = {
                        val list = AtmosphericCondition.entries
                        val next = list[(list.indexOf(curManual) + 1) % list.size]
                        WeatherManager.setManualWeatherCondition(next)
                    }
                )
            }

            // Estações do ano
            DrawerItem(
                label = "Estações do ano",
                detail = when {
                    !masterOn -> "Desativado"
                    s.seasonsEnabled -> "Auto (${weatherState.detectedSeason.label})"
                    else -> "Desativado"
                },
                icon = Icons.Default.AcUnit,
                accent = dc.focus,
                toggle = true,
                toggleChecked = masterOn && s.seasonsEnabled,
                enabled = masterOn,
                onClick = { WeatherManager.setSeasonsEnabled(!s.seasonsEnabled) }
            )

            // Datas comemorativas
            DrawerItem(
                label = "Datas comemorativas",
                detail = when {
                    !masterOn -> "Desativado"
                    !s.holidaysEnabled -> "Desativado"
                    s.manualHolidayOverride != null -> "Simulação: ${s.manualHolidayOverride.label}"
                    weatherState.detectedHoliday != CommemorativeEvent.NONE -> "Auto (${weatherState.detectedHoliday.label})"
                    else -> "Automático"
                },
                icon = Icons.Default.Celebration,
                accent = dc.focus,
                toggle = true,
                toggleChecked = masterOn && s.holidaysEnabled,
                enabled = masterOn,
                onClick = { WeatherManager.setHolidaysEnabled(!s.holidaysEnabled) }
            )

            // Partículas atmosféricas independentes (permite manter apenas bordas/molduras)
            DrawerItem(
                label = "Partículas atmosféricas",
                detail = if (masterOn && s.particlesEnabled) "Ativado (Bokeh / Gotas / Neve)" else "Somente molduras",
                icon = Icons.Default.AutoAwesome,
                accent = dc.focus,
                toggle = true,
                toggleChecked = masterOn && s.particlesEnabled,
                enabled = masterOn,
                onClick = { WeatherManager.setParticlesEnabled(!s.particlesEnabled) }
            )

            // Objetos decorativos 2.5D (Presentes, lanterna, taças, 2027, cristais)
            DrawerItem(
                label = "Objetos decorativos (Cenografia)",
                detail = if (masterOn && s.scenographyEnabled) "Ativado (2.5D Global)" else "Desativado",
                icon = Icons.Default.Celebration,
                accent = dc.focus,
                toggle = true,
                toggleChecked = masterOn && s.scenographyEnabled,
                enabled = masterOn,
                onClick = { WeatherManager.setScenographyEnabled(!s.scenographyEnabled) }
            )

            // Ano configurável para o tema de Réveillon
            DrawerItem(
                label = "Ano da virada (Réveillon)",
                detail = if (s.newYearTargetYear <= 0) "Auto (${weatherState.ambientPlan.newYearTargetYear})" else "${s.newYearTargetYear}",
                icon = Icons.Default.Tune,
                accent = dc.focus,
                enabled = masterOn && s.scenographyEnabled,
                onClick = {
                    val options = listOf(2027, 2028, 2029, 0)
                    val idx = options.indexOf(s.newYearTargetYear)
                    val next = options[(idx + 1) % options.size]
                    WeatherManager.setNewYearTargetYear(next)
                }
            )

            // Prévia / Teste determinístico de data comemorativa (quando datas comemorativas ativas)
            if (masterOn && s.holidaysEnabled) {
                val holidayOptions = listOf<CommemorativeEvent?>(
                    null,
                    CommemorativeEvent.CHRISTMAS,
                    CommemorativeEvent.NEW_YEAR,
                    CommemorativeEvent.EASTER,
                    CommemorativeEvent.CARNIVAL,
                    CommemorativeEvent.FESTA_JUNINA
                )
                val holidayDetail = s.manualHolidayOverride?.label ?: "Calendário real"
                DrawerItem(
                    label = "Tema comemorativo",
                    detail = holidayDetail,
                    icon = Icons.Default.CalendarMonth,
                    accent = dc.focus,
                    enabled = masterOn,
                    onClick = {
                        val idx = holidayOptions.indexOf(s.manualHolidayOverride)
                        val next = holidayOptions[(idx + 1) % holidayOptions.size]
                        WeatherManager.setManualHolidayOverride(next)
                    }
                )
            }

            // Intensidade (Suave padrão; Intenso apenas quando hardware permitir; Auto ajusta ao aparelho)
            val allowedIntensities = if (WeatherManager.isLowRamDevice && s.performanceProfile != PerformanceProfile.FULL) {
                listOf(EffectIntensity.OFF, EffectIntensity.SUBTLE, EffectIntensity.NORMAL, EffectIntensity.AUTO)
            } else {
                EffectIntensity.entries
            }
            DrawerItem(
                label = "Intensidade",
                detail = if (masterOn) s.intensity.label else "Desligado",
                icon = Icons.Default.Tune,
                accent = dc.focus,
                enabled = masterOn,
                onClick = {
                    val idx = allowedIntensities.indexOf(s.intensity).coerceAtLeast(0)
                    val next = allowedIntensities[(idx + 1) % allowedIntensities.size]
                    WeatherManager.setIntensity(next)
                }
            )

            // Desempenho (ajuste automático para TV Box)
            DrawerItem(
                label = "Desempenho",
                detail = if (s.performanceProfile == PerformanceProfile.AUTO) {
                    if (WeatherManager.isLowRamDevice) "Auto (TV Box Eco)" else "Auto (Completo)"
                } else {
                    s.performanceProfile.label
                },
                icon = Icons.Default.Memory,
                accent = dc.focus,
                enabled = masterOn,
                onClick = {
                    val profiles = PerformanceProfile.entries
                    val next = profiles[(profiles.indexOf(s.performanceProfile) + 1) % profiles.size]
                    WeatherManager.setPerformanceProfile(next)
                }
            )

            // Reduzir animações (mantém decorações visuais e reduz partículas em movimento)
            DrawerItem(
                label = "Reduzir animações",
                detail = if (masterOn && s.reduceAnimations) "ON" else "OFF",
                icon = Icons.Default.Speed,
                accent = dc.focus,
                toggle = true,
                toggleChecked = masterOn && s.reduceAnimations,
                enabled = masterOn,
                onClick = { WeatherManager.setReduceAnimations(!s.reduceAnimations) }
            )

            // Restaurar padrões ambientais
            DrawerItem(
                label = "Restaurar padrões ambientais",
                detail = "Padrão (Suave / Auto)",
                icon = Icons.Default.Refresh,
                accent = dc.focus,
                onClick = { WeatherManager.restoreDefaultSettings() }
            )
        }

        // Testador Visual DEV (Fase 8): exclusivo para variante DEBUG, nunca exposto em produção
        if (com.mplayer.pro.BuildConfig.DEBUG) {
            val devPresets = remember {
                listOf(
                    "CLEAR" to "Automático (Limpar teste)",
                    "FROST" to "Geada / Gelo (Logo + TopNav + Pôster)",
                    "RAIN" to "Chuva (Home + TopNav + Pôster)",
                    "STORM" to "Temporal com Raios",
                    "SNOW" to "Neve (Inverno Manual)",
                    "SUNNY" to "Sol / Verão",
                    "WIND" to "Vento / Outono (Folhas)",
                    "SPRING" to "Primavera (Pétalas)",
                    "CHRISTMAS" to "Natal (Microiluminação + Logo)",
                    "NEW_YEAR" to "Ano-Novo (Ouro e Platina)",
                    "GOLD" to "Partículas Douradas / Bokeh",
                    "EASTER" to "Páscoa (Pastel e Florais)",
                    "CARNIVAL" to "Carnaval (Prisma e Fitas)",
                    "FESTA_JUNINA" to "Festa Junina (Mini-Bandeirinhas)",
                    "COMBO_RAIN_XMAS" to "Combo: Chuva + Natal (Sem Poluição)",
                    "COMBO_FROST_XMAS" to "Combo: Geada + Natal",
                    "COMBO_SUMMER_NY" to "Combo: Verão + Ano-Novo"
                )
            }
            var devIdx by remember { mutableIntStateOf(0) }
            SettingSectionTitle("Testador Visual (DEV • Simulação)", dc.focus) {
                DrawerItem(
                    label = "Ciclar preset visual (DEV)",
                    detail = weatherState.ambientPlan.simulationLabel ?: "Automático",
                    icon = Icons.Default.Tune,
                    accent = dc.focus,
                    showTopBorder = false,
                    onClick = {
                        devIdx = (devIdx + 1) % devPresets.size
                        WeatherManager.applyDevVisualTestPreset(devPresets[devIdx].first)
                    }
                )
                devPresets.drop(1).forEach { (key, title) ->
                    DrawerItem(
                        label = title,
                        detail = "Testar",
                        icon = Icons.Default.AutoAwesome,
                        accent = dc.focus,
                        onClick = { WeatherManager.applyDevVisualTestPreset(key) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionRede(dc: DynamicColorPalette, onNavigate: (String) -> Unit) {
    SettingSectionTitle("Rede", dc.focus) {
        DrawerItem(
            label = "Configurações de Rede",
            detail = "Conectado",
            icon = Icons.Default.Wifi,
            accent = dc.focus,
            showTopBorder = false,
            onClick = { onNavigate("/settings/server") }
        )
    }
}

@Composable
private fun SectionSistema(
    dc: DynamicColorPalette,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit
) {
    var epgOn by remember { mutableStateOf(true) }
    var cacheCleared by remember { mutableStateOf(false) }
    SettingSectionTitle("Sistema", dc.focus) {
        DrawerItem(
            label = "Sobre o app",
            detail = "v1.0.0-android",
            icon = Icons.Default.Info,
            accent = dc.focus,
            showTopBorder = false,
            onClick = { onNavigate("/settings/about") }
        )
        DrawerItem(
            label = "Atualização do app",
            detail = "MAXX Control",
            icon = Icons.Default.Refresh,
            accent = dc.focus,
            onClick = { onNavigate("/settings/update") }
        )
        DrawerItem(
            label = "Senha de Adultos",
            detail = "Protegida",
            icon = Icons.Default.Lock,
            accent = dc.focus,
            onClick = { onNavigate("/settings/parental") }
        )
        DrawerItem(
            label = "Limpar Cache",
            detail = if (cacheCleared) "Limpo" else "Local",
            icon = Icons.Default.Delete,
            accent = dc.focus,
            onClick = { cacheCleared = true }
        )
        DrawerItem(
            label = "Sincronizar EPG",
            detail = if (epgOn) "Ativo" else "Desativado",
            icon = Icons.Default.CalendarMonth,
            accent = dc.focus,
            toggle = true,
            onClick = { epgOn = !epgOn }
        )
        // Separador antes de Sair (grupo destrutivo)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.06f))
        )
        DrawerItem(
            label = "Sair da Conta",
            detail = "Logout",
            icon = Icons.Default.Logout,
            accent = dc.focus,
            destructive = true,
            showTopBorder = false, // o separador manual acima já divide o grupo destrutivo
            onClick = onLogout
        )
    }
}

// ────────────────────────────────────────────────────────────
// TÍTULO + CARD DA SEÇÃO (fiel Web .sectionCard)
// ────────────────────────────────────────────────────────────
@Composable
private fun SettingSectionTitle(
    title: String,
    accent: Color,
    rows: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            title.uppercase(),
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.2.sp,
            modifier = Modifier.padding(start = 10.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(11.dp))
                .background(com.mplayer.pro.ui.theme.DarkBackground.copy(alpha = 0.92f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(11.dp))
                .shadow(8.dp, RoundedCornerShape(11.dp), spotColor = Color.Black.copy(alpha = 0.2f))
        ) {
            rows()
        }
    }
}

// ────────────────────────────────────────────────────────────
// DRAWER ITEM (linha) — fiel Web .rowBtn + border-top separadores
// ────────────────────────────────────────────────────────────
@Composable
private fun DrawerItem(
    label: String,
    detail: String?,
    icon: ImageVector,
    accent: Color,
    destructive: Boolean = false,
    toggle: Boolean = false,
    toggleChecked: Boolean = true,
    enabled: Boolean = true,
    showTopBorder: Boolean = true,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.01f else 1f)
    val rowAlpha = if (enabled) 1f else 0.45f

    Column {
        // Separador superior (fiel Web .rowBtn::border-top: rgba(255,255,255,0.06)), exceto na 1ª linha
        if (showTopBorder) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color.White.copy(alpha = 0.06f))
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer { scaleX = scale; scaleY = scale; alpha = rowAlpha }
                .clip(RoundedCornerShape(8.dp))
                .background(if (focused) accent.copy(alpha = 0.08f) else Color.Transparent)
                .focusRingShape(isFocused = focused, color = accent, shape = RoundedCornerShape(8.dp), glowWidth = 0.dp)
                .onFocusChanged { focused = it.isFocused }
                .onKeyEvent { keyEvent ->
                    if (enabled && keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_DOWN &&
                        (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                            keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER ||
                            keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)
                    ) {
                        SoundManager.playClick()
                        onClick()
                        true
                    } else false
                }
                .focusable()
                .clickable(enabled = enabled) {
                    SoundManager.playClick()
                    onClick()
                }
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        // Ícone (fiel Web .rowIcon)
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (focused) accent.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.02f))
                .border(1.dp, if (focused) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (destructive) Color(0xFFFF6B6B) else if (focused) accent else Color.White.copy(alpha = 0.82f),
                modifier = Modifier.size(15.dp)
            )
        }

        Spacer(Modifier.width(9.dp))

        Text(
            label,
            color = if (destructive) Color(0xFFFFD8D8) else if (focused) Color.White else Color.White.copy(alpha = 0.84f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        // Lado direito
        if (toggle) {
            val pillColor = if (toggleChecked) accent else Color.White.copy(alpha = 0.35f)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(pillColor.copy(alpha = if (toggleChecked) 0.14f else 0.08f))
                    .border(1.dp, pillColor.copy(alpha = 0.45f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!toggleChecked) {
                        Box(modifier = Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White.copy(alpha = 0.45f)))
                    }
                    Text(detail ?: if (toggleChecked) "ON" else "OFF", color = pillColor, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.2.sp)
                    if (toggleChecked) {
                        Box(modifier = Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(Color.White).shadow(8.dp, RoundedCornerShape(7.dp), spotColor = Color.White.copy(alpha = 0.3f)))
                    }
                }
            }
        } else {
            if (!detail.isNullOrBlank()) {
                Text(
                    detail,
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 180.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            // Chevron (fiel Web .rowChevron)
            Text(
                if (destructive) "×" else "›",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 21.sp,
                lineHeight = 21.sp
            )
        }
        }
    }
}

// ────────────────────────────────────────────────────────────
// HELPERS de estado (leem/escrevem no SessionManager)
// ────────────────────────────────────────────────────────────
private val PLAYER_ENGINES = listOf("ExoPlayer", "VLC", "IJK", "System")

private fun motorLabel(engine: String = SessionManager.getVideoPlayer()): String = when (engine.lowercase()) {
    "vlc", "libvlc" -> "VLC Player"
    "ijk", "ijkplayer" -> "IJK Player"
    "system", "system player" -> "System Player"
    else -> "ExoPlayer"
}

private fun cycleMotor(current: String): String {
    val idx = PLAYER_ENGINES.indexOfFirst { it.equals(current, ignoreCase = true) }
    val next = PLAYER_ENGINES[(if (idx >= 0) idx + 1 else 1) % PLAYER_ENGINES.size]
    SessionManager.saveVideoPlayer(next)
    return next
}

private fun bufferLabel(): String = SessionManager.bufferLabel()

private fun cycleBuffer() {
    SessionManager.cycleBufferSize()
}

private val THEMES = listOf("Neon", "Clássico", "Azul")

private fun cycleTheme() {
    val current = SessionManager.getTheme()
    val next = THEMES[(THEMES.indexOf(current) + 1) % THEMES.size]
    SessionManager.saveTheme(next)
}

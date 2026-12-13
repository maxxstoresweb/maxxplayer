package com.mplayer.pro.features.weather

import android.view.KeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.weather.CityPreset
import com.mplayer.pro.weather.DailyForecastItem
import com.mplayer.pro.weather.HourlyForecastItem
import com.mplayer.pro.weather.WeatherManager
import com.mplayer.pro.weather.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class WeatherPopupTab(val label: String) {
    NOW("AGORA"),
    HOURLY("POR HORA"),
    DAYS_7("7 DIAS"),
    DAYS_15("15 DIAS"),
    TREND_30("30 DIAS — TENDÊNCIA")
}

/**
 * POPUP PREMIUM V2 DE CLIMA PARA ANDROID TV (70–75% da tela).
 * Permanece como popup centralizado sobre a tela atual (Home, TV, Filmes, Séries, etc.)
 * com 4 regiões, 5 abas navegáveis via D-Pad, gráficos reais, ambiente climático interno,
 * troca/busca de cidade sem recarregar a Home e restauração de foco ao fechar.
 */
@Composable
fun WeatherPopupDialog(
    onDismiss: () -> Unit
) {
    val state by WeatherManager.uiState.collectAsState()
    val dc = LocalDynamicColors.current
    var showCitySelector by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(WeatherPopupTab.NOW) }

    LaunchedEffect(Unit) {
        WeatherManager.ensureInitialized()
        WeatherManager.refresh(force = false)
    }

    Dialog(
        onDismissRequest = {
            if (showCitySelector) showCitySelector = false else onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_UP) return@onPreviewKeyEvent false
                    val code = keyEvent.nativeKeyEvent.keyCode
                    if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE) {
                        SoundManager.playClick()
                        if (showCitySelector) showCitySelector = false else onDismiss()
                        true
                    } else false
                },
            contentAlignment = Alignment.Center
        ) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val popupWidth = (maxWidth * 0.74f).coerceIn(660.dp, 960.dp)
                val popupMaxHeight = (maxHeight * 0.78f).coerceIn(430.dp, 580.dp)

                Box(
                    modifier = Modifier
                        .width(popupWidth)
                        .heightIn(min = 430.dp, max = popupMaxHeight)
                        .shadow(32.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black, spotColor = Color.Black)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xF0151822), Color(0xF50E1118))
                            )
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
                ) {
                    // Ambiente visual vivo dentro do próprio popup (Fase 5.2)
                    PopupAmbientBackdrop(
                        condition = state.realCondition,
                        animate = !state.settings.reduceAnimations && !WeatherManager.isLowRamDevice,
                        modifier = Modifier.matchParentSize()
                    )

                    AnimatedContent(
                        targetState = showCitySelector,
                        label = "weatherPopupV2Mode",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 18.dp)
                    ) { inCitySelector ->
                        if (!inCitySelector) {
                            WeatherPremiumPanelContent(
                                state = state,
                                activeTab = activeTab,
                                accent = dc.focus,
                                onSelectTab = { activeTab = it },
                                onOpenCitySelector = { showCitySelector = true },
                                onRefresh = { WeatherManager.refresh(force = true) },
                                onClose = onDismiss
                            )
                        } else {
                            WeatherCompactCitySelector(
                                currentCity = state.city,
                                recentCities = state.recentCities,
                                accent = dc.focus,
                                onSelectCity = { selected ->
                                    WeatherManager.selectCity(selected)
                                    showCitySelector = false
                                },
                                onBackToMain = { showCitySelector = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeatherPremiumPanelContent(
    state: WeatherUiState,
    activeTab: WeatherPopupTab,
    accent: Color,
    onSelectTab: (WeatherPopupTab) -> Unit,
    onOpenCitySelector: () -> Unit,
    onRefresh: () -> Unit,
    onClose: () -> Unit
) {
    val firstTabFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(60)
        runCatching { firstTabFocus.requestFocus() }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ── REGIÃO 1: CLIMA ATUAL ────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                WeatherVectorIcon(
                    condition = state.realCondition,
                    size = 60.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = state.city.name,
                            color = Color.White,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "• ${state.city.subtitle}",
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (state.hasRealData) state.realCondition.label else if (state.isLoading) "Atualizando..." else "Indisponível",
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.minTempC != null && state.maxTempC != null) {
                            Text(
                                text = "Mín ${state.minTempC}° • Máx ${state.maxTempC}°",
                                color = Color.White.copy(alpha = 0.72f),
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = "Atualizado ${state.lastUpdatedLabel}",
                            color = Color.White.copy(alpha = 0.50f),
                            fontSize = 11.sp
                        )
                    }

                    if (state.isOfflineCache || state.ambientPlan.isManualSimulation) {
                        val badge = when {
                            state.isOfflineCache && state.hasRealData -> "Offline • Cache real de ${state.lastUpdatedLabel}"
                            state.isOfflineCache -> "Sem conexão"
                            else -> "Simulação visual ativa (${state.ambientPlan.simulationLabel ?: "Manual"}) — dados abaixo são reais"
                        }
                        Text(
                            text = badge,
                            color = Color(0xFFFFB74D),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = state.displayTempText,
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 42.sp
                )
                if (state.feltTemperatureC != null) {
                    Text(
                        text = "Sensação ${state.feltTemperatureC}°C",
                        color = Color.White.copy(alpha = 0.66f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // ── REGIÃO 2: INDICADORES COMPACTOS ──────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IndicatorMiniCard(
                icon = Icons.Default.WaterDrop,
                label = "UMIDADE",
                value = state.humidity?.let { "$it%" } ?: "--",
                tint = Color(0xFF4FC3F7),
                modifier = Modifier.weight(1f)
            )
            IndicatorMiniCard(
                icon = Icons.Default.Air,
                label = if (state.windGustKmh != null) "VENTO / RAJ." else "VENTO",
                value = when {
                    state.windSpeedKmh != null && state.windGustKmh != null -> "${state.windSpeedKmh}/${state.windGustKmh} km/h"
                    state.windSpeedKmh != null -> "${state.windSpeedKmh} km/h"
                    else -> "--"
                },
                tint = Color(0xFF80CBC4),
                modifier = Modifier.weight(1.15f)
            )
            IndicatorMiniCard(
                icon = Icons.Default.Umbrella,
                label = "CHUVA",
                value = state.precipProb?.let { "$it%" } ?: "--",
                tint = Color(0xFF64B5F6),
                modifier = Modifier.weight(0.95f)
            )
            IndicatorMiniCard(
                icon = Icons.Default.WbSunny,
                label = "ÍNDICE UV",
                value = state.uvIndex?.let { uvLabel(it) } ?: "--",
                tint = Color(0xFFFFCA28),
                modifier = Modifier.weight(1.05f)
            )
            IndicatorMiniCard(
                icon = Icons.Default.WbTwilight,
                label = "SOL",
                value = if (state.sunrise != null && state.sunset != null) "${state.sunrise}–${state.sunset}" else "--",
                tint = Color(0xFFFFAB40),
                modifier = Modifier.weight(1.2f)
            )
        }

        // ── REGIÃO 3A: NAVEGAÇÃO POR ABAS D-PAD ──────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WeatherPopupTab.entries.forEachIndexed { idx, tab ->
                PopupTabPill(
                    label = tab.label,
                    selected = activeTab == tab,
                    accent = accent,
                    modifier = Modifier
                        .weight(if (tab == WeatherPopupTab.TREND_30) 1.45f else 1f)
                        .then(if (idx == 0) Modifier.focusRequester(firstTabFocus) else Modifier),
                    onClick = {
                        SoundManager.playClick()
                        onSelectTab(tab)
                    }
                )
            }
        }

        // ── REGIÃO 3B: CONTEÚDO DINÂMICO DA ABA SELECIONADA ──────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.Black.copy(alpha = 0.28f))
                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(14.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            when (activeTab) {
                WeatherPopupTab.NOW -> TabNowContent(state = state, accent = accent)
                WeatherPopupTab.HOURLY -> TabHourlyContent(state = state, accent = accent)
                WeatherPopupTab.DAYS_7 -> TabDailyContent(
                    days = state.dailyForecast.take(7),
                    title = "Previsão dos próximos 7 dias",
                    accent = accent,
                    isLoading = state.isLoading
                )
                WeatherPopupTab.DAYS_15 -> TabDailyContent(
                    days = state.dailyForecast.take(15),
                    title = "Previsão estendida (${state.dailyForecast.size.coerceAtMost(15)} dias disponíveis)",
                    accent = accent,
                    isLoading = state.isLoading
                )
                WeatherPopupTab.TREND_30 -> TabTrend30Content(state = state, accent = accent)
            }
        }

        // ── REGIÃO 4: AÇÕES INFERIORES ───────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PopupFooterButton(
                text = "Trocar cidade",
                icon = Icons.Default.LocationOn,
                accent = accent,
                primary = true,
                modifier = Modifier.weight(1.4f),
                onClick = {
                    SoundManager.playClick()
                    onOpenCitySelector()
                }
            )
            PopupFooterButton(
                text = if (state.isLoading) "Atualizando..." else "Atualizar",
                icon = Icons.Default.Refresh,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(1f),
                onClick = {
                    SoundManager.playClick()
                    onRefresh()
                }
            )
            PopupFooterButton(
                text = "Fechar",
                icon = Icons.Default.Close,
                accent = accent,
                primary = false,
                modifier = Modifier.weight(0.85f),
                onClick = {
                    SoundManager.playClick()
                    onClose()
                }
            )
        }
    }
}

// ── ABA 1: AGORA (Curva térmica 12h + Arco Solar + Resumo) ───────────────────

@Composable
private fun TabNowContent(state: WeatherUiState, accent: Color) {
    if (!state.hasRealData && state.hourlyForecast.isEmpty()) {
        EmptyWeatherMessage(if (state.isLoading) "Consultando dados meteorológicos reais..." else (state.errorMessage ?: "Dados indisponíveis no momento"))
        return
    }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Esquerda: Curva de temperatura + 6 horários rápidos
        Column(
            modifier = Modifier.weight(1.55f).fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionBarTitle("Curva de temperatura (12h)", accent)
                Text(
                    text = "Fonte: ${state.providerLabel}",
                    color = Color.White.copy(alpha = 0.45f),
                    fontSize = 10.sp
                )
            }

            HourlyTemperatureSparkline(
                items = state.hourlyForecast.take(12),
                accent = accent
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                state.hourlyForecast.take(6).forEach { h ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(h.shortHourLabel, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                        WeatherVectorIcon(h.condition, size = 22.dp)
                        Text("${h.temperatureC}°", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Direita: Arco Solar + Indicador UV visual
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("CICLO SOLAR", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                DaylightSunArc(sunrise = state.sunrise, sunset = state.sunset, accent = accent)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Nascer ${state.sunrise ?: "--"}", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                    Text("Pôr ${state.sunset ?: "--"}", color = Color.White.copy(alpha = 0.72f), fontSize = 11.sp)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                val uv = state.uvIndex ?: 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("RADIAÇÃO UV", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(state.uvIndex?.let { uvLabel(it) } ?: "--", color = Color(0xFFFFCA28), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF66BB6A), Color(0xFFFFCA28), Color(0xFFFF7043), Color(0xFFAB47BC))
                            )
                        )
                ) {
                    val frac = (uv / 11.0).toFloat().coerceIn(0f, 0.96f)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(frac.coerceAtLeast(0.04f))
                            .align(Alignment.CenterStart)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(6.dp)
                                .background(Color.White, RoundedCornerShape(3.dp))
                        )
                    }
                }
            }
        }
    }
}

// ── ABA 2: POR HORA (até 72h navegáveis via D-Pad + detalhes dinâmicos) ──────

@Composable
private fun TabHourlyContent(state: WeatherUiState, accent: Color) {
    val hours = state.hourlyForecast
    if (hours.isEmpty()) {
        EmptyWeatherMessage(if (state.isLoading) "Carregando previsão horária..." else "Previsão horária indisponível")
        return
    }
    var selectedIdx by remember(hours.size) { mutableIntStateOf(0) }
    val selected = hours.getOrNull(selectedIdx) ?: hours.first()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionBarTitle("Previsão hora a hora (${hours.size}h disponíveis)", accent)
            Text(
                text = "Use ◀ ▶ no controle para navegar nas próximas horas",
                color = Color.White.copy(alpha = 0.50f),
                fontSize = 10.sp
            )
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(hours) { idx, item ->
                HourlyTileCard(
                    item = item,
                    selected = idx == selectedIdx,
                    accent = accent,
                    onFocus = { selectedIdx = idx },
                    onClick = { selectedIdx = idx }
                )
            }
        }

        // Área de detalhes dinâmicos do horário selecionado (sem abrir outra tela)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.05f))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selected.dayLabel} ${selected.timeLabel} • ${selected.condition.label}",
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                DetailInlineStat("Sensação", selected.feltTemperatureC?.let { "${it}°C" } ?: "--")
                DetailInlineStat("Chuva", selected.precipProb?.let { "$it%" } ?: "--")
                DetailInlineStat("Volume", selected.precipMm?.let { String.format("%.1f mm", it) } ?: "--")
                DetailInlineStat("Vento", selected.windSpeedKmh?.let { "$it km/h" } ?: "--")
                DetailInlineStat("Umidade", selected.humidity?.let { "$it%" } ?: "--")
            }
        }
    }
}

@Composable
private fun HourlyTileCard(
    item: HourlyForecastItem,
    selected: Boolean,
    accent: Color,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    focused -> accent.copy(alpha = 0.22f)
                    selected -> Color.White.copy(alpha = 0.10f)
                    else -> Color.White.copy(alpha = 0.04f)
                }
            )
            .border(
                width = if (focused || selected) 1.5.dp else 1.dp,
                color = if (focused) accent else if (selected) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged {
                if (it.isFocused) {
                    SoundManager.playFocus()
                    onFocus()
                }
                focused = it.isFocused
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = if (item.dayLabel == "Hoje") item.shortHourLabel else "${item.dayLabel} ${item.shortHourLabel}",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 10.sp,
            maxLines = 1
        )
        WeatherVectorIcon(condition = item.condition, size = 26.dp)
        Text("${item.temperatureC}°C", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        val rainText = item.precipProb?.let { "💧$it%" } ?: if (item.isDaylight) "Dia" else "Noite"
        Text(
            text = rainText,
            color = if ((item.precipProb ?: 0) >= 30) Color(0xFF4FC3F7) else Color.White.copy(alpha = 0.48f),
            fontSize = 10.sp,
            maxLines = 1
        )
    }
}

// ── ABAS 3 & 4: PREVISÃO DE 7 DIAS E 15 DIAS (com barra de faixa térmica) ────

@Composable
private fun TabDailyContent(
    days: List<DailyForecastItem>,
    title: String,
    accent: Color,
    isLoading: Boolean
) {
    if (days.isEmpty()) {
        EmptyWeatherMessage(if (isLoading) "Carregando previsão diária real..." else "Previsão diária indisponível no momento")
        return
    }
    var selectedIdx by remember(days.size) { mutableIntStateOf(0) }
    val selected = days.getOrNull(selectedIdx) ?: days.first()
    val globalMin = remember(days) { days.minOf { it.minTempC } }
    val globalMax = remember(days) { days.maxOf { it.maxTempC } }

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Lista navegável de dias (esquerda)
        Column(
            modifier = Modifier.weight(1.45f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SectionBarTitle(title, accent)
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                itemsIndexed(days) { idx, day ->
                    DailyRowTile(
                        day = day,
                        globalMin = globalMin,
                        globalMax = globalMax,
                        selected = idx == selectedIdx,
                        accent = accent,
                        onFocus = { selectedIdx = idx },
                        onClick = { selectedIdx = idx }
                    )
                }
            }
        }

        // Painel de detalhes do dia selecionado (direita)
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.04f))
                .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                WeatherVectorIcon(selected.condition, size = 38.dp)
                Column {
                    Text("${selected.dayName} (${selected.shortDate})", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(selected.condition.label, color = accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DetailKeyValueRow("Faixa térmica", "${selected.minTempC}°C — ${selected.maxTempC}°C")
                DetailKeyValueRow("Prob. de chuva", selected.precipProb?.let { "$it%" } ?: "--")
                DetailKeyValueRow("Precipitação", selected.precipMm?.let { String.format("%.1f mm", it) } ?: "--")
                DetailKeyValueRow("Vento / Rajadas", selected.windMaxKmh?.let { w ->
                    val g = selected.windGustMaxKmh?.let { "/$it" } ?: ""
                    "$w$g km/h"
                } ?: "--")
                DetailKeyValueRow("UV Máximo", selected.uvMax?.let { uvLabel(it) } ?: "--")
                if (selected.sunrise != null && selected.sunset != null) {
                    DetailKeyValueRow("Nascer / Pôr", "${selected.sunrise} • ${selected.sunset}")
                }
            }
        }
    }
}

@Composable
private fun DailyRowTile(
    day: DailyForecastItem,
    globalMin: Int,
    globalMax: Int,
    selected: Boolean,
    accent: Color,
    onFocus: () -> Unit,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    focused -> accent.copy(alpha = 0.20f)
                    selected -> Color.White.copy(alpha = 0.09f)
                    else -> Color.White.copy(alpha = 0.03f)
                }
            )
            .border(
                width = if (focused || selected) 1.5.dp else 0.5.dp,
                color = if (focused) accent else if (selected) accent.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.06f),
                shape = RoundedCornerShape(9.dp)
            )
            .onFocusChanged {
                if (it.isFocused) {
                    SoundManager.playFocus()
                    onFocus()
                }
                focused = it.isFocused
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "${day.dayName.take(7)} ${day.shortDate}",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(98.dp),
            maxLines = 1
        )
        WeatherVectorIcon(day.condition, size = 22.dp)
        Text(
            text = day.precipProb?.let { "${it}%" } ?: "--",
            color = if ((day.precipProb ?: 0) >= 35) Color(0xFF4FC3F7) else Color.White.copy(alpha = 0.48f),
            fontSize = 11.sp,
            modifier = Modifier.width(34.dp)
        )
        Text("${day.minTempC}°", color = Color(0xFF81D4FA), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
        TemperatureRangeBar(
            dayMin = day.minTempC,
            dayMax = day.maxTempC,
            globalMin = globalMin,
            globalMax = globalMax,
            modifier = Modifier.weight(1f)
        )
        Text("${day.maxTempC}°", color = Color(0xFFFFB74D), fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
    }
}

// ── ABA 5: 30 DIAS — TENDÊNCIA (Modelo Sazonal Real ECMWF SEAS5) ─────────────

@Composable
private fun TabTrend30Content(state: WeatherUiState, accent: Color) {
    val weeks = state.weeklyTrend30d
    if (weeks.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Default.Info, contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
            Spacer(Modifier.height(8.dp))
            Text("30 DIAS — TENDÊNCIA INDISPONÍVEL NO MOMENTO", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                text = state.trend30dUnavailableReason
                    ?: "O modelo sazonal de 30 dias não retornou dados para esta consulta. Nenhum valor simulado foi exibido.",
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 12.sp
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionBarTitle("30 DIAS — TENDÊNCIA CLIMATOLÓGICA (ECMWF SEAS5)", accent)
            Text(
                text = "Tendência semanal • maior incerteza a longo prazo",
                color = Color(0xFFFFB74D),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        MonthlyTrendChart(weeks = weeks, accent = accent)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            weeks.forEach { wk ->
                var focused by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (focused) accent.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.04f))
                        .border(1.dp, if (focused) accent else Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
                        .onFocusChanged {
                            if (it.isFocused) SoundManager.playFocus()
                            focused = it.isFocused
                        }
                        .focusable()
                        .padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(wk.weekLabel, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        WeatherVectorIcon(wk.condition, size = 20.dp)
                    }
                    Text(wk.dateRange, color = Color.White.copy(alpha = 0.56f), fontSize = 10.sp)
                    Text(
                        text = "Méd ${wk.avgMinC}° / ${wk.avgMaxC}°",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = wk.trendSummary,
                        color = Color(0xFF81D4FA),
                        fontSize = 10.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// ── COMPONENTES AUXILIARES DO POPUP V2 ───────────────────────────────────────

@Composable
private fun IndicatorMiniCard(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(16.dp))
        Column {
            Text(label, color = Color.White.copy(alpha = 0.52f), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun PopupTabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    focused -> accent.copy(alpha = 0.28f)
                    selected -> accent.copy(alpha = 0.18f)
                    else -> Color.Transparent
                }
            )
            .border(
                width = if (focused) 2.dp else if (selected) 1.dp else 0.dp,
                color = if (focused) accent else if (selected) accent.copy(alpha = 0.65f) else Color.Transparent,
                shape = RoundedCornerShape(9.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .focusable()
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (focused || selected) Color.White else Color.White.copy(alpha = 0.66f),
            fontSize = 11.sp,
            fontWeight = if (selected || focused) FontWeight.Black else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PopupFooterButton(
    text: String,
    icon: ImageVector,
    accent: Color,
    primary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.025f else 1f, label = "footerScale")
    Row(
        modifier = modifier
            .height(42.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .drawBehind {
                if (focused) {
                    for (i in 3 downTo 1) {
                        val sp = (i * 2.2f).dp.toPx()
                        drawRoundRect(
                            color = accent.copy(alpha = 0.20f / i),
                            topLeft = Offset(-sp, -sp),
                            size = Size(size.width + sp * 2, size.height + sp * 2),
                            cornerRadius = CornerRadius(12.dp.toPx())
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(11.dp))
            .background(
                when {
                    focused -> Color(0xFF221A14)
                    primary -> Color(0xFF1C1E28)
                    else -> Color(0xFF151821)
                }
            )
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accent else if (primary) accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(11.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .focusable()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (focused || primary) accent else Color.White.copy(alpha = 0.78f), modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(7.dp))
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
private fun SectionBarTitle(text: String, accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(modifier = Modifier.width(3.dp).height(15.dp).clip(RoundedCornerShape(2.dp)).background(accent))
        Text(text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DetailInlineStat(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("$label:", color = Color.White.copy(alpha = 0.52f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun DetailKeyValueRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color.White.copy(alpha = 0.60f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyWeatherMessage(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = Color.White.copy(alpha = 0.65f), fontSize = 13.sp)
    }
}

private fun uvLabel(uv: Double): String {
    val v = uv.roundToInt()
    val cat = when {
        uv < 3.0 -> "Baixo"
        uv < 6.0 -> "Moderado"
        uv < 8.0 -> "Alto"
        uv < 11.0 -> "Muito Alto"
        else -> "Extremo"
    }
    return "$v ($cat)"
}

// ── SELETOR COMPACTO DE CIDADES EMBUTIDO NO POPUP ────────────────────────────

@Composable
private fun WeatherCompactCitySelector(
    currentCity: CityPreset,
    recentCities: List<CityPreset>,
    accent: Color,
    onSelectCity: (CityPreset) -> Unit,
    onBackToMain: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<CityPreset>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }
    val firstItemFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(60)
        runCatching { firstItemFocus.requestFocus() }
    }

    fun triggerSearch() {
        val q = searchQuery.trim()
        if (q.length < 2) {
            searchResults = emptyList()
            searchError = null
            return
        }
        isSearching = true
        searchError = null
        scope.launch {
            WeatherManager.searchCities(q)
                .onSuccess { list ->
                    searchResults = list
                    isSearching = false
                    if (list.isEmpty()) searchError = "Nenhuma cidade encontrada para \"$q\""
                }
                .onFailure {
                    isSearching = false
                    searchError = "Sem conexão para busca online"
                }
        }
    }

    val displayList = remember(searchQuery, searchResults, recentCities) {
        if (searchQuery.trim().length >= 2) {
            val localMatches = WeatherManager.DEFAULT_CITIES.filter {
                it.name.contains(searchQuery.trim(), ignoreCase = true) ||
                    it.state.contains(searchQuery.trim(), ignoreCase = true)
            }
            (searchResults + localMatches).distinctBy { it.cacheKey }
        } else {
            (recentCities + WeatherManager.DEFAULT_CITIES).distinctBy { it.cacheKey }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionBarTitle("Trocar cidade", accent)
            CompactChipButton(
                label = "Voltar ao Clima",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                accent = accent,
                onClick = {
                    SoundManager.playClick()
                    onBackToMain()
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            var inputFocused by remember { mutableStateOf(false) }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E1016))
                    .border(if (inputFocused) 2.dp else 1.dp, if (inputFocused) accent else Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text("Digite o nome da cidade...", color = Color.White.copy(alpha = 0.40f), fontSize = 13.sp)
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { inputFocused = it.isFocused }
                )
            }
            CompactChipButton(
                label = if (isSearching) "..." else "Buscar",
                icon = Icons.Default.Search,
                accent = accent,
                onClick = {
                    SoundManager.playClick()
                    triggerSearch()
                }
            )
        }

        if (searchError != null) {
            Text(searchError!!, color = Color(0xFFFFB74D), fontSize = 12.sp)
        }

        Text(
            text = if (searchQuery.trim().length >= 2) "Resultados da busca" else if (recentCities.isNotEmpty()) "Recentes e cidades do Brasil" else "Cidades do Brasil",
            color = Color.White.copy(alpha = 0.58f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val rows = displayList.chunked(3)
            itemsIndexed(rows) { rowIdx, triple ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    triple.forEachIndexed { colIdx, city ->
                        CitySelectorTile(
                            city = city,
                            isSelected = city.cacheKey == currentCity.cacheKey,
                            accent = accent,
                            modifier = Modifier
                                .weight(1f)
                                .then(if (rowIdx == 0 && colIdx == 0) Modifier.focusRequester(firstItemFocus) else Modifier),
                            onClick = {
                                SoundManager.playClick()
                                onSelectCity(city)
                            }
                        )
                    }
                    repeat(3 - triple.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun CompactChipButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) accent.copy(alpha = 0.24f) else Color(0xFF1E212B))
            .border(if (focused) 2.dp else 1.dp, if (focused) accent else Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(16.dp))
        Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun CitySelectorTile(
    city: CityPreset,
    isSelected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    focused -> accent.copy(alpha = 0.24f)
                    isSelected -> Color.White.copy(alpha = 0.12f)
                    else -> Color(0xFF191C24)
                }
            )
            .border(
                width = if (focused || isSelected) 2.dp else 1.dp,
                color = if (focused) accent else if (isSelected) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.10f),
                shape = RoundedCornerShape(10.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = if (focused || isSelected) accent else Color.White.copy(alpha = 0.55f),
            modifier = Modifier.size(16.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(city.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(city.subtitle, color = Color.White.copy(alpha = 0.60f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

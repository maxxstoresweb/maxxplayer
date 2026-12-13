package com.mplayer.pro.features.weather

import android.view.KeyEvent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.weather.AtmosphericCondition
import com.mplayer.pro.weather.CityPreset
import com.mplayer.pro.weather.WeatherManager
import com.mplayer.pro.weather.WeatherUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * POPUP CENTRALIZADO DE CLIMA — Fiel à referência visual MAXX Player.
 * Abre sobre a tela atual (Home, Filmes, Séries, TV, Esportes, etc.) sem sair dela.
 * Ao fechar, restaura o foco na pílula de clima do TopNav.
 */
@Composable
fun WeatherPopupDialog(
    onDismiss: () -> Unit
) {
    val state by WeatherManager.uiState.collectAsState()
    val dc = LocalDynamicColors.current
    var showCitySelector by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        WeatherManager.ensureInitialized()
        WeatherManager.refresh(force = false)
    }

    Dialog(
        onDismissRequest = {
            if (showCitySelector) {
                showCitySelector = false
            } else {
                onDismiss()
            }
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
                .background(Color.Black.copy(alpha = 0.56f))
                .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.nativeKeyEvent.action == KeyEvent.ACTION_UP) return@onPreviewKeyEvent false
                    val code = keyEvent.nativeKeyEvent.keyCode
                    if (code == KeyEvent.KEYCODE_BACK || code == KeyEvent.KEYCODE_ESCAPE) {
                        SoundManager.playClick()
                        if (showCitySelector) {
                            showCitySelector = false
                        } else {
                            onDismiss()
                        }
                        true
                    } else {
                        false
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(min = 430.dp, max = 560.dp)
                    .fillMaxWidth(0.56f)
                    .shadow(
                        elevation = 28.dp,
                        shape = RoundedCornerShape(22.dp),
                        ambientColor = Color.Black,
                        spotColor = Color.Black
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xEE181A22),
                                Color(0xF212141B)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                    .padding(horizontal = 28.dp, vertical = 24.dp)
            ) {
                AnimatedContent(
                    targetState = showCitySelector,
                    label = "weatherPopupMode"
                ) { inCitySelector ->
                    if (!inCitySelector) {
                        WeatherMainPopupContent(
                            state = state,
                            accent = dc.focus,
                            onOpenCitySelector = { showCitySelector = true }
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

@Composable
private fun WeatherMainPopupContent(
    state: WeatherUiState,
    accent: Color,
    onOpenCitySelector: () -> Unit
) {
    val changeCityFocus = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(60)
        runCatching { changeCityFocus.requestFocus() }
    }

    val realCondition = state.realCondition

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // ── 1. TOPO: Ícone grande + Cidade/Estado + Temperatura/Condição ────
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                WeatherVectorIcon(
                    condition = realCondition,
                    size = 54.dp
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = state.city.name,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.city.subtitle,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (state.isOfflineCache || state.ambientPlan.isManualSimulation) {
                        val badgeText = when {
                            state.isOfflineCache && state.hasRealData -> "Offline • Cache ${state.lastUpdatedLabel}"
                            state.isOfflineCache -> "Sem conexão"
                            else -> "Simulação visual ativa"
                        }
                        Text(
                            text = badgeText,
                            color = accent.copy(alpha = 0.90f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = state.displayTempText,
                    color = Color.White,
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 44.sp
                )
                Text(
                    text = if (state.hasRealData) realCondition.label else if (state.isLoading) "Atualizando..." else "Indisponível",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
                if (state.hasRealData && state.feltTemperatureC != null) {
                    Text(
                        text = "Sensação ${state.feltTemperatureC}°C",
                        color = Color.White.copy(alpha = 0.56f),
                        fontSize = 11.sp
                    )
                }
            }
        }

        // Divisória sutil
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.08f))
        )

        // ── 2. MEIO: Previsão por hora (6 horários compactos) ───────────────
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(accent)
                    )
                    Text(
                        text = "Previsão por hora",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.hasRealData && (state.humidity != null || state.windSpeedKmh != null)) {
                    val extra = buildList {
                        state.humidity?.let { add("Umidade ${it}%") }
                        state.windSpeedKmh?.let { add("Vento ${it} km/h") }
                    }.joinToString(" • ")
                    Text(
                        text = extra,
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                }
            }

            val sixHours = state.hourlyForecast.take(6)
            if (sixHours.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    sixHours.forEach { item ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = item.shortHourLabel,
                                color = Color.White.copy(alpha = 0.74f),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                            WeatherVectorIcon(
                                condition = item.condition,
                                size = 28.dp
                            )
                            Text(
                                text = "${item.temperatureC}°C",
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (state.isLoading) "Consultando previsão real..." else (state.errorMessage ?: "Previsão horária indisponível no momento"),
                        color = Color.White.copy(alpha = 0.60f),
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Divisória sutil
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.08f))
        )

        // ── 3. BASE: Botão Trocar cidade (destaque laranja MAXX no foco) ────
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            PopupPrimaryOrangeButton(
                text = "Trocar cidade",
                accent = accent,
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .focusRequester(changeCityFocus),
                onClick = {
                    SoundManager.playClick()
                    onOpenCitySelector()
                }
            )
        }
    }
}

@Composable
private fun PopupPrimaryOrangeButton(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.03f else 1.0f, label = "btnScale")

    Row(
        modifier = modifier
            .height(48.dp)
            .graphicsLayer(scaleX = scale, scaleY = scale)
            .drawBehind {
                if (isFocused) {
                    for (i in 4 downTo 1) {
                        val spread = (i * 2.5f).dp.toPx()
                        drawRoundRect(
                            color = accent.copy(alpha = 0.18f / i),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2, size.height + spread * 2),
                            cornerRadius = CornerRadius(14.dp.toPx())
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isFocused) Color(0xFF1F1915) else Color(0xFF1B1E26)
            )
            .border(
                width = if (isFocused) 2.dp else 1.dp,
                color = if (isFocused) accent else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(12.dp)
            )
            .onFocusChanged {
                if (it.isFocused) SoundManager.playFocus()
                isFocused = it.isFocused
            }
            .focusable()
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = if (isFocused) Color.White else accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Seletor compacto de cidade dentro do próprio popup:
 * - Busca real de cidades (Open-Meteo Geocoding)
 * - Cidades recentes
 * - Cidades rápidas do Brasil
 * - Totalmente navegável via D-Pad, sem recarregar a Home.
 */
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Cabeçalho compacto com Voltar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(accent)
                )
                Text(
                    text = "Trocar cidade",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            CompactChipButton(
                label = "Voltar",
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                accent = accent,
                onClick = {
                    SoundManager.playClick()
                    onBackToMain()
                }
            )
        }

        // Campo de busca + botão Buscar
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
                    .border(
                        width = if (inputFocused) 2.dp else 1.dp,
                        color = if (inputFocused) accent else Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (searchQuery.isEmpty()) {
                    Text(
                        text = "Digite o nome da cidade...",
                        color = Color.White.copy(alpha = 0.40f),
                        fontSize = 13.sp
                    )
                }
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { triggerSearch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { inputFocused = it.isFocused }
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
            Text(
                text = searchError!!,
                color = Color(0xFFFFB74D),
                fontSize = 12.sp
            )
        }

        val sectionCaption = when {
            searchQuery.trim().length >= 2 -> "Resultados"
            recentCities.isNotEmpty() -> "Recentes e cidades do Brasil"
            else -> "Cidades do Brasil"
        }
        Text(
            text = sectionCaption,
            color = Color.White.copy(alpha = 0.58f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val rows = displayList.chunked(2)
            itemsIndexed(rows) { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEachIndexed { colIdx, city ->
                        val isSelected = city.cacheKey == currentCity.cacheKey
                        CitySelectorTile(
                            city = city,
                            isSelected = isSelected,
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
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun CompactChipButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) accent.copy(alpha = 0.24f) else Color(0xFF1E212B))
            .border(
                width = if (focused) 2.dp else 1.dp,
                color = if (focused) accent else Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp)
            )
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
                color = when {
                    focused -> accent
                    isSelected -> accent.copy(alpha = 0.65f)
                    else -> Color.White.copy(alpha = 0.10f)
                },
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
            Text(
                text = city.name,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = city.subtitle,
                color = Color.White.copy(alpha = 0.60f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Ícone meteorológico vetorial fiel à referência visual (nuvem com contorno branco nítido +
 * gotas azul-ciano na chuva, raios no temporal, sol dourado no ensolarado, cristais na neve/geada).
 * Reutilizado tanto no Popup quanto na pílula do TopNav.
 */
@Composable
fun WeatherVectorIcon(
    condition: AtmosphericCondition,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = (w * 0.065f).coerceAtLeast(1.8f)

        fun drawCloud(topY: Float, cloudHeight: Float, color: Color = Color.White) {
            val baseY = topY + cloudHeight
            val path = Path().apply {
                moveTo(w * 0.24f, baseY)
                lineTo(w * 0.78f, baseY)
                cubicTo(w * 0.92f, baseY, w * 0.94f, baseY - cloudHeight * 0.58f, w * 0.78f, baseY - cloudHeight * 0.60f)
                cubicTo(w * 0.76f, topY - cloudHeight * 0.05f, w * 0.44f, topY - cloudHeight * 0.05f, w * 0.40f, baseY - cloudHeight * 0.72f)
                cubicTo(w * 0.14f, baseY - cloudHeight * 0.72f, w * 0.08f, baseY, w * 0.24f, baseY)
                close()
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        when (condition) {
            AtmosphericCondition.RAIN -> {
                drawCloud(h * 0.14f, h * 0.48f)
                val dropColor = Color(0xFF29B6F6)
                val xs = listOf(0.28f, 0.44f, 0.60f, 0.74f)
                xs.forEachIndexed { i, fx ->
                    val yStart = if (i % 2 == 0) h * 0.70f else h * 0.74f
                    val yEnd = yStart + h * 0.14f
                    drawLine(
                        color = dropColor,
                        start = Offset(w * fx, yStart),
                        end = Offset(w * (fx - 0.05f), yEnd),
                        strokeWidth = stroke * 0.95f,
                        cap = StrokeCap.Round
                    )
                }
            }
            AtmosphericCondition.STORM -> {
                drawCloud(h * 0.12f, h * 0.46f)
                // Raio amarelo + 2 gotas azuis
                val bolt = Path().apply {
                    moveTo(w * 0.53f, h * 0.60f)
                    lineTo(w * 0.42f, h * 0.77f)
                    lineTo(w * 0.52f, h * 0.77f)
                    lineTo(w * 0.45f, h * 0.94f)
                }
                drawPath(
                    path = bolt,
                    color = Color(0xFFFFD54F),
                    style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawLine(Color(0xFF29B6F6), Offset(w * 0.28f, h * 0.70f), Offset(w * 0.23f, h * 0.84f), stroke * 0.9f, StrokeCap.Round)
                drawLine(Color(0xFF29B6F6), Offset(w * 0.72f, h * 0.70f), Offset(w * 0.67f, h * 0.84f), stroke * 0.9f, StrokeCap.Round)
            }
            AtmosphericCondition.SUNNY -> {
                val sunColor = Color(0xFFFFCA28)
                val center = Offset(w * 0.5f, h * 0.5f)
                val r = w * 0.22f
                drawCircle(color = sunColor, radius = r, center = center, style = Stroke(width = stroke))
                for (i in 0 until 8) {
                    val angle = i * (PI / 4.0)
                    val sx = center.x + (r * 1.45f * cos(angle)).toFloat()
                    val sy = center.y + (r * 1.45f * sin(angle)).toFloat()
                    val ex = center.x + (r * 1.95f * cos(angle)).toFloat()
                    val ey = center.y + (r * 1.95f * sin(angle)).toFloat()
                    drawLine(sunColor, Offset(sx, sy), Offset(ex, ey), stroke * 0.9f, StrokeCap.Round)
                }
            }
            AtmosphericCondition.SNOW, AtmosphericCondition.FROST -> {
                drawCloud(h * 0.14f, h * 0.48f, color = Color(0xFFE1F5FE))
                val flakeColor = Color(0xFF81D4FA)
                val pts = listOf(Offset(w * 0.30f, h * 0.77f), Offset(w * 0.50f, h * 0.82f), Offset(w * 0.70f, h * 0.77f))
                pts.forEach { p ->
                    drawCircle(color = flakeColor, radius = stroke * 0.85f, center = p)
                }
            }
            AtmosphericCondition.WIND -> {
                val c = Color(0xFFFFB74D)
                drawLine(c, Offset(w * 0.14f, h * 0.36f), Offset(w * 0.76f, h * 0.36f), stroke, StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.18f, h * 0.54f), Offset(w * 0.86f, h * 0.54f), stroke, StrokeCap.Round)
                drawLine(c, Offset(w * 0.24f, h * 0.72f), Offset(w * 0.68f, h * 0.72f), stroke, StrokeCap.Round)
            }
            AtmosphericCondition.SPRING -> {
                val center = Offset(w * 0.5f, h * 0.5f)
                val petalColor = Color(0xFFF48FB1)
                for (i in 0 until 5) {
                    val angle = i * (2 * PI / 5.0)
                    val px = center.x + (w * 0.22f * cos(angle)).toFloat()
                    val py = center.y + (h * 0.22f * sin(angle)).toFloat()
                    drawCircle(petalColor, radius = w * 0.13f, center = Offset(px, py))
                }
                drawCircle(Color(0xFFFFE082), radius = w * 0.11f, center = center)
            }
            AtmosphericCondition.NIGHT -> {
                val moonColor = Color(0xFFD1C4E9)
                val moon = Path().apply {
                    moveTo(w * 0.60f, h * 0.20f)
                    cubicTo(w * 0.28f, h * 0.22f, w * 0.26f, h * 0.78f, w * 0.66f, h * 0.78f)
                    cubicTo(w * 0.44f, h * 0.68f, w * 0.44f, h * 0.32f, w * 0.60f, h * 0.20f)
                    close()
                }
                drawPath(moon, color = moonColor, style = Stroke(width = stroke, join = StrokeJoin.Round))
                drawCircle(Color(0xFFFFF59D), radius = stroke * 0.7f, center = Offset(w * 0.74f, h * 0.30f))
                drawCircle(Color(0xFFFFF59D), radius = stroke * 0.5f, center = Offset(w * 0.80f, h * 0.48f))
            }
            AtmosphericCondition.CLOUDY -> {
                drawCloud(h * 0.26f, h * 0.48f, color = Color(0xFFE0E6ED))
            }
        }
    }
}

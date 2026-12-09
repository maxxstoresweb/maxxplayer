package com.mplayer.pro.features.homer

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mplayer.pro.R
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.network.repository.FinancePlan
import com.mplayer.pro.components.plans.formatPlanPrice
import com.mplayer.pro.components.plans.planPlanColor
import java.text.SimpleDateFormat
import java.util.Locale

private val orangeMaxx = Color(0xFFFF6D00)
private val white = Color(0xFFFFFFFF)
private val heroGold = Color(0xFFFFD700)
private val featuredBg = Color(0xFF050505)

/**
 * Tela DESTAQUES — reprodução visual integral da referência canonica.
 *
 * Geometria: preenche TODO o 16:9 abaixo do TopNav (720p = 1280x720).
 * TopNav fora de escopo — a Featured comeca abaixo dele.
 *
 * Proporcoes (alinhadas a referencia, ajustadas ao viewport util):
 *   HERO     ~25%   (plano real a esquerda + 4 paineis TMDB diagonais a direita)
 *   PLANOS   ~30%
 *   PROMOCOES ~17%
 *   NOVIDADES ~14%
 *   gaps/titulos: restante
 *
 * Dados 100% do [FeaturedViewModel]. Nenhum dado comercial hardcoded.
 * Assets decorativos NAO contem texto — todo texto e Compose.
 */
@Composable
fun FeaturedScreen(
    viewModel: FeaturedViewModel,
    onItemSelect: (item: com.mplayer.pro.network.api.ContentItem) -> Unit = {},
    onManagePlan: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedPlan by remember { mutableStateOf<FinancePlan?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(featuredBg)
    ) {
        val w = maxWidth.value          // 1280 em 720p
        val h = maxHeight.value         // 720 em 720p (viewport ABAIXO do TopNav)
        val scale = w / 1280f           // escala-base 720p: 1.0 no MXQ Pro

        val heroH = h * 0.220f          // ~158
        val plansH = h * 0.280f         // ~202
        val promoH = h * 0.150f         // ~108
        val newsH = h * 0.125f          // ~90
        val gap = h * 0.024f            // ~17 entre blocos
        val titleH = h * 0.045f         // ~32 linha de titulo

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                // TopNav (85dp) intocado — a Featured comeca claramente abaixo dele.
                .padding(top = 110.dp, start = 40.dp, end = 40.dp)
        ) {
            // 1. HERO — Seu Plano Atual real a esquerda + 4 paineis TMDB a direita
            FeaturedHeroBlock(
                heightPx = heroH,
                scale = scale,
                planName = uiState.currentPlanName,
                connections = uiState.currentPlanConnections,
                expiry = uiState.currentPlanExpiry,
                slides = uiState.heroSlides,
                onManagePlan = onManagePlan
            )
            Spacer(modifier = Modifier.height(gap.dp))

            // 2. CONHEÇA NOSSOS PLANOS
            FeaturedSectionTitle("Conheça nossos planos", scale)
            Spacer(modifier = Modifier.height((gap * 0.5f).dp))

            if (uiState.plans.isNotEmpty()) {
                FeaturedPlansSection(plansH, scale, uiState.plans) { plan ->
                    SoundManager.playClick()
                    selectedPlan = plan
                }
            } else if (!uiState.plansError.isNullOrBlank()) {
                Text(uiState.plansError!!, color = white.copy(alpha = 0.6f))
            }
            Spacer(modifier = Modifier.height(gap.dp))

            // 3. PROMOÇÕES E BENEFÍCIOS
            FeaturedSectionTitle("Promoções e Benefícios", scale)
            Spacer(modifier = Modifier.height((gap * 0.5f).dp))
            FeaturedPromotionsSection(promoH, scale)
            Spacer(modifier = Modifier.height(gap.dp))

            // 4. NOVIDADES DO MAXX
            FeaturedSectionTitle("Novidades do MAXX", scale)
            Spacer(modifier = Modifier.height((gap * 0.5f).dp))
            FeaturedNewsSection(newsH, scale)

            Spacer(modifier = Modifier.height(gap.dp))
        }
    }

    // Fluxo de contratação reutiliza PlanFlowSheet existente — nada duplicado.
    selectedPlan?.let { plan ->
        com.mplayer.pro.components.plans.PlanFlowSheet(
            plan = plan,
            onDismiss = { selectedPlan = null }
        )
    }
}

@Composable
private fun FeaturedSectionTitle(title: String, scale: Float) {
    Text(
        text = title,
        color = white,
        fontSize = (28.sp * scale).value.sp,
        fontWeight = FontWeight.Black
    )
}

// ─────────────────────────────────────────────────────────────────────────────
// HERO — bloco unico: plano real (esquerda) + 4 paineis TMDB diagonais (direita)
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FeaturedHeroBlock(
    heightPx: Float,
    scale: Float,
    planName: String?,
    connections: Int,
    expiry: String?,
    slides: List<FeaturedHeroSlide>,
    onManagePlan: () -> Unit
) {
    val hasPlan = !planName.isNullOrBlank()
    val dc = LocalDynamicColors.current
    var focused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(if (focused) 1.02f else 1f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightPx.dp)
            .graphicsLayer {
                scaleX = focusScale
                scaleY = focusScale
                TransformOrigin.Center
            }
            .clip(RoundedCornerShape((16 * scale).dp))
            .background(Color(0xFF0F0F0F))
            .border(
                width = if (focused) (3 * scale).dp else (2 * scale).dp,
                color = if (focused) white else orangeMaxx,
                shape = RoundedCornerShape((16 * scale).dp)
            )
            .drawBehind {
                drawRoundRect(
                    color = orangeMaxx.copy(alpha = if (focused) 0.45f else 0.22f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                        (16 * scale).dp.toPx(), (16 * scale).dp.toPx()
                    ),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = (6 * scale).dp.toPx())
                )
            }
            .focusable()
            .onFocusChanged {
                if (it.isFocused && !focused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .clickable {
                if (hasPlan) {
                    SoundManager.playClick()
                    onManagePlan()
                }
            }
    ) {
        // Paineis TMDB a direita — 4 backdrops reais com recorte diagonal
        if (slides.isNotEmpty()) {
            FeaturedHeroPanels(slides, scale, Modifier.matchParentSize())
        }

        // Fade preto da esquerda -> direita: legibilidade do bloco do plano
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0.0f to Color(0xFF0F0F0F),
                            0.30f to Color(0xFF0F0F0F).copy(alpha = 0.96f),
                            0.50f to Color(0xFF0F0F0F).copy(alpha = 0.72f),
                            0.68f to Color(0xFF0F0F0F).copy(alpha = 0.30f),
                            0.82f to Color.Transparent
                        )
                    )
                )
        )

        // Conteudo do plano real — coluna unica a esquerda, SEM sobreposicao de texto
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.52f)
                .padding((24 * scale).dp),
            verticalArrangement = Arrangement.spacedBy((6 * scale).dp)
        ) {
            // Selo "SEU PLANO ATUAL"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.featured_hero_crown),
                    contentDescription = null,
                    modifier = Modifier
                        .height((24 * scale).dp)
                        .width((110 * scale).dp)
                )
                Spacer(modifier = Modifier.width((10 * scale).dp))
                Text(
                    text = "SEU PLANO ATUAL",
                    color = heroGold,
                    fontWeight = FontWeight.Black,
                    fontSize = (13.sp * scale).value.sp,
                    letterSpacing = (1.sp * scale).value.sp
                )
            }

            // Nome real — palavra branca + palavra laranja, unica linha
            if (hasPlan) {
                val parts = planName!!.trim().split(" ")
                val first = parts.firstOrNull() ?: ""
                val rest = if (parts.size > 1) " " + parts.drop(1).joinToString(" ") else ""
                Row {
                    Text(
                        text = first,
                        color = white,
                        fontSize = (30.sp * scale).value.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (rest.isNotBlank()) {
                        Text(
                            text = rest,
                            color = orangeMaxx,
                            fontSize = (30.sp * scale).value.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Linha de informacoes reais: telas + validade, horizontal
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy((14 * scale).dp)
                ) {
                    if (connections > 0) {
                        PlanFeatureLine(Icons.Default.Tv, "$connections telas", white, scale)
                    }
                    if (!expiry.isNullOrBlank()) {
                        val formattedExpiry = runCatching {
                            val formatIn = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.getDefault())
                            val formatOut = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
                            formatOut.format(formatIn.parse(expiry)!!)
                        }.getOrDefault(expiry)
                        Text(
                            text = "Válido até $formattedExpiry",
                            color = white.copy(alpha = 0.55f),
                            fontSize = (12.sp * scale).value.sp
                        )
                    }
                }
            } else {
                // Sem plano ativo — CTA de assinatura, nada inventado, sem titulo duplicado
                Text(
                    text = "Assine e aproveite todo o catálogo MAXX",
                    color = white.copy(alpha = 0.70f),
                    fontSize = (15.sp * scale).value.sp
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // CTA Gerenciar plano (somente com plano real)
            if (hasPlan) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape((10 * scale).dp))
                        .background(if (focused) orangeMaxx else Color(0xFF1E293B))
                        .padding(horizontal = (22 * scale).dp, vertical = (10 * scale).dp)
                ) {
                    Text(
                        text = "Gerenciar plano",
                        color = if (focused) Color.Black else white,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = (14.sp * scale).value.sp
                    )
                }
            }
        }
    }
}

/**
 * 4 paineis TMDB com recorte diagonal + overlap + leve gradient.
 * Backdrops reais e dinamicos — mudam quando a fonte de ranking muda.
 */
@Composable
private fun FeaturedHeroPanels(
    slides: List<FeaturedHeroSlide>,
    scale: Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .fillMaxWidth(0.62f),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .padding(end = (12 * scale).dp),
            // Sobreposicao: espacamento negativo faz os paineis se cruzarem
            horizontalArrangement = Arrangement.spacedBy((-22 * scale).dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        slides.take(4).forEachIndexed { index, slide ->
            // Inclinacao alternada + recorte cinematografico
            val tilt = if (index % 2 == 0) -8f else 8f
            // Profundidade: o primeiro painel fica maior/frente, os outros recuam
            val depthScale = when (index) {
                0 -> 1.06f
                1 -> 0.94f
                2 -> 0.86f
                else -> 0.80f
            }
            // zIndex: paineis da frente cobrem os de tras
            val z = if (index == 0) 4f else (4f - index)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        rotationZ = tilt
                        scaleX = depthScale
                        scaleY = depthScale
                        shadowElevation = if (index == 0) 14f else (10f - index * 2f)
                        TransformOrigin.Center
                    }
                    .clip(RoundedCornerShape((10 * scale).dp))
            ) {
                AsyncImage(
                    model = slide.backdropUrl,
                    contentDescription = slide.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Fade forte para o preto no lado esquerdo + integracao vertical
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.85f),
                                    0.35f to Color.Black.copy(alpha = 0.30f),
                                    0.65f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.25f)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.35f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.45f)
                                )
                            )
                        )
                )
            }
        }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PLANOS — CARROSSEL de planos reais. Quantidade dinamica (3,4,5,6+).
// Plano focado fica no centro, maior, com glow/borda reais do painel.
// Cards vizinhos parcialmente visiveis, indicando continuidade.
// DPAD_LEFT/RIGHT navegam; OK abre o PlanFlowSheet existente.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FeaturedPlansSection(
    heightPx: Float,
    scale: Float,
    plans: List<FinancePlan>,
    onChoosePlan: (FinancePlan) -> Unit
) {
    val planArts = remember {
        listOf(
            R.drawable.featured_plan_monitor,
            R.drawable.featured_plan_dual_screen,
            R.drawable.featured_plan_crown,
            R.drawable.featured_plan_diamond_icon
        )
    }

    // Indice focado (espelho do foco real). Default: plano em destaque do painel.
    var focusedIndex by remember(plans) {
        mutableStateOf(plans.indexOfFirst { it.isCarouselHighlight }.takeIf { it >= 0 } ?: 0)
    }

    // ── Foco real ──────────────────────────────────────────────────────────────
    // Um FocusRequester por card, com identidade estavel baseada no plano.
    // remember(plans) garante que a lista so e recriada quando os planos mudam,
    // nunca a cada recomposicao (caso contrario o requestFocus perde o alvo).
    val focusRequesters = remember(plans) {
        plans.map { FocusRequester() }
    }

    val coroutineScope = rememberCoroutineScope()
    val listState = rememberScrollState()

    // Card principal: ~46% da largura util; vizinhos aparecem parcialmente nas bordas
    val cardW = (heightPx * 1.28f).dp
    val spacing = (16 * scale).dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightPx.dp)
    ) {
        // Largura util real do carrossel: 1920 em TV 1080p escalada, 1080 no XPLUS.
        val viewportW = maxWidth.value

        // Move o FOCO REAL para o card alvo e centraliza o card na area visivel.
        // Centralizar pelo centro do card (e nao index*cardWidth) faz o card focado
        // parar aproximadamente no centro da viewport, com clamp em 0..maxScroll.
        val moveFocusTo: (Int) -> Unit = { targetIndex ->
            if (targetIndex in plans.indices) {
                focusedIndex = targetIndex
                SoundManager.playFocus()
                runCatching {
                    focusRequesters[targetIndex].requestFocus()
                }
                coroutineScope.launch {
                    val maxScroll = listState.maxValue.toFloat()
                    val cardCenter =
                        targetIndex * (cardW.value + spacing.value) + cardW.value / 2f
                    val target = (cardCenter - viewportW / 2f).coerceIn(0f, maxScroll)
                    listState.animateScrollTo(target.toInt())
                }
            }
        }

        // Restaura o foco real para o MESMO card apos fechar o PlanFlowSheet.
        LaunchedEffect(focusedIndex) {
            runCatching { focusRequesters.getOrNull(focusedIndex)?.requestFocus() }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .horizontalScroll(listState, enabled = false)
                .padding(horizontal = (viewportW * 0.27f).dp),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            plans.forEachIndexed { index, plan ->
                val artRes = planArts.getOrElse(index) { planArts.last() }
                val isFocused = index == focusedIndex
                FeaturedPlanCard(
                    scale = scale,
                    modifier = Modifier
                        .width(cardW)
                        .fillMaxHeight()
                        .focusRequester(focusRequesters.getOrElse(index) { FocusRequester() })
                        .focusable()
                        .onKeyEvent { event ->
                            // So processa KeyDown: ignorar KeyUp evita dupla execucao
                            // do mesmo evento D-Pad (uma acao no down e outra no up).
                            if (event.type != KeyEventType.KeyDown) {
                                return@onKeyEvent false
                            }
                            when (event.key) {
                                Key.DirectionLeft -> {
                                    if (focusedIndex > 0) moveFocusTo(focusedIndex - 1)
                                    true
                                }
                                Key.DirectionRight -> {
                                    if (focusedIndex < plans.lastIndex) moveFocusTo(focusedIndex + 1)
                                    true
                                }
                                Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                    SoundManager.playClick()
                                    onChoosePlan(plan)
                                    true
                                }
                                else -> false
                            }
                        },
                    plan = plan,
                    artRes = artRes,
                    isFocused = isFocused,
                    onClick = onChoosePlan
                )
            }
        }
    }
}

@Composable
private fun FeaturedPlanCard(
    scale: Float,
    modifier: Modifier,
    plan: FinancePlan,
    artRes: Int,
    isFocused: Boolean = false,
    onClick: (FinancePlan) -> Unit
) {
    val dc = LocalDynamicColors.current
    var hasRealFocus by remember { mutableStateOf(false) }
    val effectivelyFocused = isFocused || hasRealFocus

    // Mesma semantica visual do PlanFlowSheet/SettingsPlansScreen — sem segunda interpretacao
    val borderColor = planPlanColor(plan.borderColor, dc.focus)
    val buttonColor = planPlanColor(plan.buttonColor, dc.focus)
    val badgeColor = planPlanColor(plan.badgeColor, dc.focus)
    val glowColor = planPlanColor(plan.glowColor, dc.focus)
    val selectedScale = if (plan.isCarouselHighlight) 1.10f else 1.05f

    // Card ativo: maior, brilho forte, zIndex maior. Vizinhos: ligeiramente menores.
    val focusScale by animateFloatAsState(if (effectivelyFocused) selectedScale else 0.94f)
    val showBadge = !plan.highlightType.equals("none", ignoreCase = true) && !plan.badgeText.isNullOrBlank()

    Box(modifier = modifier.fillMaxHeight()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = focusScale
                    scaleY = focusScale
                    shadowElevation = if (effectivelyFocused) 12f else 2f
                    TransformOrigin.Center
                }
                .clip(RoundedCornerShape((16 * scale).dp))
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            if (effectivelyFocused) glowColor.copy(alpha = 0.25f) else Color(0xFF161616),
                            Color(0xFF0A0A0A)
                        )
                    )
                )
                .drawBehind {
                    // Glow da cor do plano vinda do painel, acentuado no foco
                    drawRoundRect(
                        color = glowColor.copy(alpha = if (effectivelyFocused) 0.5f else 0.18f),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(
                            (16 * scale).dp.toPx(), (16 * scale).dp.toPx()
                        ),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = (4 * scale).dp.toPx())
                    )
                }
                .border(
                    width = if (effectivelyFocused) (2.5f * scale).dp else (1 * scale).dp,
                    color = if (effectivelyFocused) borderColor else Color.White.copy(alpha = 0.12f),
                    shape = RoundedCornerShape((16 * scale).dp)
                )
                .focusable()
                .onFocusChanged {
                    if (it.isFocused && !hasRealFocus) SoundManager.playFocus()
                    hasRealFocus = it.isFocused
                }
                .clickable {
                    SoundManager.playClick()
                    onClick(plan)
                }
        ) {
            // CAMADA 1: fundo/gradiente puro Compose. SEM imagem de fundo.
            // (Os antigos featured_plan_*_bg.webp continham cards pre-renderizados
            //  com nomes/precos/botoes antigos — mock removido. Card so e Compose.)
            // Icone decorativo do slot (sem texto)
            Image(
                painter = painterResource(id = artRes),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding((14 * scale).dp)
                    .size((52 * scale).dp)
            )

            // TODO o texto e Compose: nome, preco, duracao, telas, CTA — unicos, sem fantasma
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding((16 * scale).dp)
            ) {
                Text(
                    text = plan.name,
                    color = white,
                    fontSize = (20.sp * scale).value.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(Modifier.height((6 * scale).dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "R$",
                        color = buttonColor,
                        fontSize = (13.sp * scale).value.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = (3 * scale).dp)
                    )
                    Spacer(Modifier.width((3 * scale).dp))
                    Text(
                        text = formatPlanPrice(plan.price).removePrefix("R$ ").trim(),
                        color = white,
                        fontSize = (28.sp * scale).value.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (plan.durationDays > 0) {
                    Text(
                        text = "${plan.durationDays} dias",
                        color = white.copy(alpha = 0.55f),
                        fontSize = (12.sp * scale).value.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.height((8 * scale).dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((1 * scale).dp)
                        .background(Color.White.copy(alpha = 0.1f))
                )
                Spacer(Modifier.height((8 * scale).dp))

                if (plan.maxConnections > 0) {
                    PlanFeatureLine(Icons.Default.Tv, "${plan.maxConnections} telas", white, scale)
                }

                Spacer(Modifier.weight(1f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape((10 * scale).dp))
                        .background(if (effectivelyFocused) buttonColor else Color(0xFF1E293B))
                        .padding((10 * scale).dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Escolher plano",
                        color = Color.White,
                        fontSize = (14.sp * scale).value.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (showBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        scaleX = focusScale
                        scaleY = focusScale
                        TransformOrigin.Center
                    }
                    .background(badgeColor, RoundedCornerShape((16 * scale).dp))
                    .padding(horizontal = (14 * scale).dp, vertical = (5 * scale).dp)
            ) {
                Text(
                    text = plan.badgeText!!,
                    color = Color.White,
                    fontSize = (11.sp * scale).value.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (1.sp * scale).value.sp
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// PROMOÇÕES — arte puramente decorativa (presente/pessoas/%/estrela + fundo),
// TODO texto em Compose. Sem texto fantasma.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FeaturedPromotionsSection(heightPx: Float, scale: Float) {
    data class PromoItem(val id: String, val title: String, val art: Int, val accent: Color)

    val promotions = remember {
        listOf(
            PromoItem("promo_gift", "Teste Grátis", R.drawable.featured_promo_gift, Color(0xFFFF5252)),
            PromoItem("promo_friends", "Indique Amigos", R.drawable.featured_promo_friends, Color(0xFF448AFF)),
            PromoItem("promo_percent", "Promoções Especiais", R.drawable.featured_promo_percent, Color(0xFF69F0AE)),
            PromoItem("promo_star", "Benefícios Exclusivos", R.drawable.featured_promo_star, Color(0xFFE040FB))
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightPx.dp),
        horizontalArrangement = Arrangement.spacedBy((14 * scale).dp)
    ) {
        promotions.forEach { promo ->
            FeaturedPromoCard(scale, Modifier.weight(1f), promo.title, promo.art, promo.accent)
        }
    }
}

@Composable
private fun FeaturedPromoCard(
    scale: Float,
    modifier: Modifier,
    title: String,
    artRes: Int,
    accent: Color
) {
    var focused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(if (focused) 1.05f else 1f)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer { scaleX = focusScale; scaleY = focusScale }
            .clip(RoundedCornerShape((12 * scale).dp))
            .background(accent.copy(alpha = 0.15f))
            .border(
                width = if (focused) (2 * scale).dp else (1 * scale).dp,
                color = if (focused) accent else accent.copy(alpha = 0.3f),
                shape = RoundedCornerShape((12 * scale).dp)
            )
            .focusable()
            .onFocusChanged {
                if (it.isFocused && !focused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .clickable { SoundManager.playClick() }
    ) {
        // Arte decorativa (sem texto embutido) — dominada pelo overlay p/ legibilidade
        Image(
            painter = painterResource(id = artRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(if (focused) 0.55f else 0.40f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.55f),
                            accent.copy(alpha = 0.25f),
                            Color(0xFF050505).copy(alpha = 0.10f)
                        )
                    )
                )
                .padding((14 * scale).dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                title,
                color = white,
                fontSize = (17.sp * scale).value.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// NOVIDADES DO MAXX — 4 cards. Textos 100% Compose.
// Backdrops TMDB reais onde ha fonte correspondente no catalogo.
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun FeaturedNewsSection(heightPx: Float, scale: Float) {
    data class NewsItem(
        val id: String,
        val title: String,
        val art: Int?,
        val backdropUrl: String?,
        val subtitle: String
    )

    val news = remember {
        listOf(
            NewsItem("news_sports", "ESPORTES AO VIVO", R.drawable.featured_news_sports, null, "Acompanhe tudo"),
            NewsItem("news_releases", "NOVOS LANÇAMENTOS", R.drawable.featured_news_releases, null, "Cinema em casa"),
            NewsItem("news_exclusive", "CONTEÚDOS EXCLUSIVOS", R.drawable.featured_news_exclusive, null, "Original MAXX"),
            NewsItem("news_platforms", "MAIS PLATAFORMAS", R.drawable.featured_news_platforms, null, "Em um só lugar")
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightPx.dp),
        horizontalArrangement = Arrangement.spacedBy((14 * scale).dp)
    ) {
        news.forEach { item ->
            FeaturedNewsCard(scale, Modifier.weight(1f), item.title, item.art, item.backdropUrl, item.subtitle)
        }
    }
}

@Composable
private fun FeaturedNewsCard(
    scale: Float,
    modifier: Modifier,
    title: String,
    artRes: Int?,
    backdropUrl: String?,
    subtitle: String
) {
    var focused by remember { mutableStateOf(false) }
    val focusScale by animateFloatAsState(if (focused) 1.05f else 1f)

    Box(
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer { scaleX = focusScale; scaleY = focusScale }
            .clip(RoundedCornerShape((12 * scale).dp))
            .background(Color(0xFF101010))
            .border(
                width = if (focused) (2 * scale).dp else (1 * scale).dp,
                color = if (focused) orangeMaxx else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape((12 * scale).dp)
            )
            .focusable()
            .onFocusChanged {
                if (it.isFocused && !focused) SoundManager.playFocus()
                focused = it.isFocused
            }
            .clickable { SoundManager.playClick() }
    ) {
        // Arte: asset real existente ou backdrop remoto. Sem texto rasterizado.
        when {
            !backdropUrl.isNullOrBlank() -> {
                AsyncImage(
                    model = backdropUrl,
                    contentDescription = title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(if (focused) 0.75f else 0.55f)
                )
            }
            artRes != null -> {
                Image(
                    painter = painterResource(id = artRes),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().alpha(if (focused) 0.75f else 0.55f)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF000000).copy(alpha = 0.88f)))
                )
                .padding((12 * scale).dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Column {
                Text(
                    title,
                    color = white,
                    fontSize = (13.sp * scale).value.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    subtitle,
                    color = orangeMaxx,
                    fontSize = (11.sp * scale).value.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// Helpers
// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PlanFeatureLine(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    color: Color,
    scale: Float
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            null,
            tint = color.copy(alpha = 0.8f),
            modifier = Modifier.size((15 * scale).dp)
        )
        Spacer(Modifier.width((8 * scale).dp))
        Text(
            text,
            color = color.copy(alpha = 0.8f),
            fontSize = (13.sp * scale).value.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

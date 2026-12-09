package com.mplayer.pro.features.platform.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.foundation.lazy.rememberLazyListState
import com.mplayer.pro.features.platform.PlatformRowRegistry
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import com.mplayer.pro.network.api.Category
import com.mplayer.pro.network.api.TmdbData
import com.mplayer.pro.ui.theme.White
import kotlin.random.Random

/**
 * isContentArtwork — fiel ao WEB PlatformContentRow.tsx isContentArtwork()
 * Filtra URLs que são placeholders ou assets default:
 *   - /assets/banner_
 *   - /assets/ic_launcher
 *   - poster-not-found
 *   - glyphicons-basic-38-picture
 *   - image.tmdb.org/t/p/.../ (placeholder sem nome)
 */
fun isContentArtwork(url: String?): Boolean {
    if (url.isNullOrBlank()) return false
    val value = url
    return !value.contains("/assets/banner_") &&
        !value.contains("/assets/ic_launcher") &&
        !value.contains("poster-not-found") &&
        !value.contains("glyphicons-basic-38-picture") &&
        !Regex("image\\.tmdb\\.org/t/p/[^/]+/?$").containsMatchIn(value)
}

/**
 * PlatformContentRow — FIEL à WEB PlatformContentRow.tsx + PlatformContentRow.module.css
 */

@Composable
fun PlatformContentRow(
    title: String,
    category: Category? = null,
    items: List<ContentItem>,
    platformId: String,
    isLandscape: Boolean = false,
    showProgressBar: Boolean = false,
    enrichedData: Map<String, TmdbData> = emptyMap(),
    rowKey: String = title,
    rowRegistry: PlatformRowRegistry? = null,
    onItemClick: (ContentItem) -> Unit = {},
    onItemFocused: (ContentItem) -> Unit = {},
    focusRequester: FocusRequester? = null,
    onNavigateLeft: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val primary = PlatformColors.primaryForPlatform(platformId)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 60.dp, bottom = 10.dp)
            .zIndex(110f),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // WEB .rowTitle: texto puro, SEM barra colorida
        Text(
            text = title.uppercase(),
            color = White,
            fontSize = 22.4.sp,
            fontWeight = FontWeight.Black
        )
    }

    Spacer(Modifier.height(4.dp))

    // ── WEB focusAdjacentPlatformRow: a row expõe seu LazyListState ao registry ──
    val rowListState = rememberLazyListState()
    if (rowRegistry != null) {
        androidx.compose.runtime.LaunchedEffect(rowRegistry, rowKey) {
            rowRegistry.registerRow(rowKey, rowListState)
        }
        androidx.compose.runtime.DisposableEffect(rowRegistry, rowKey) {
            onDispose { rowRegistry.unregisterRow(rowKey) }
        }
    }

    LazyRow(
        state = rowListState,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 60.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // WEB .scrollSpacer: UM spacer de 500px no FIM da fila (PlatformContentRow.tsx:204,
        // css:28 flex 0 0 500px). Nunca no início — no início empurra todos os cards para a
        // direita criando um vazio preto de 500dp (bug capturado 2026-08-31 14:0x).

        itemsIndexed(items) { cardIndex, item ->
            val enriched = enrichedData[item.id]
            val rawPoster = enriched?.posterUrl ?: item.posterUrl
            val rawBackdrop = enriched?.backdropUrl ?: item.backdropUrl
            val rawLogo = enriched?.logoUrl ?: item.logoUrl
            val rawOverview = enriched?.overview ?: item.overview

            // Aplica filtro isContentArtwork (fiel ao WEB) — descarta placeholders
            val tmdbPoster = if (isContentArtwork(rawPoster)) rawPoster else null
            val tmdbBackdrop = if (isContentArtwork(rawBackdrop)) rawBackdrop else null
            val tmdbLogo = if (isContentArtwork(rawLogo)) rawLogo else null
            val tmdbOverview = rawOverview

            // WEB: landscape 280x157.5 (16/9), portrait 160x240 (2/3); billboard focado 450x253
            // WEB .adultCard (HOT): landscape 200x115, radius 12, bg #111, shadow 0 14 30
            val isAdultCard = platformId.lowercase() == "hot"
            val isLandscapeItem = isLandscape || isAdultCard

            val cardWidth = when {
                isAdultCard -> 200.dp
                isLandscapeItem -> 280.dp
                else -> 160.dp
            }
            val cardHeight = when {
                isAdultCard -> 115.dp
                isLandscapeItem -> 157.5.dp
                else -> 240.dp
            }

            // WEB .adultCard radius 12; landscape 4; portrait 2
            val cardRadius = when {
                isAdultCard -> 12.dp
                isLandscapeItem -> 4.dp
                else -> 2.dp
            }

            var isFocused by remember { mutableStateOf(false) }
            // WEB: billboard usa artwork RESOLVIDO (enrichedItem > localArtwork > item) filtrado por
            // isContentArtwork — PlatformContentRow.tsx:224-236. Nunca o item.backdropUrl cru.
            // Expansão: css .itemBtn[data-focused] (FocusableComponents.tsx:118 aplica a TODOS,
            // inclusive landscape) → 450px/16:9. Logo overlay: tsx:320 sem gate de landscape.
            val showBillboard = isFocused
            val showBackdrop = isFocused && !isLandscapeItem && tmdbBackdrop != null
            val showLogoOverlay = isFocused && tmdbLogo != null
            val showItemGradient = isFocused
            val showItemTitle = !isFocused

            val isBillboardFocused = isFocused

            // ── WEB focusAdjacentPlatformRow: card registra FocusRequester + centerX ──
            val cardFocusRequester = remember { FocusRequester() }
            val lazyCardIndex = cardIndex // spacer do WEB fica no FIM da fila, não desloca índices
            var cardCenterX by remember { mutableStateOf(0f) }
            if (rowRegistry != null) {
                androidx.compose.runtime.LaunchedEffect(rowRegistry, rowKey, lazyCardIndex, cardCenterX) {
                    if (cardCenterX > 0f) rowRegistry.registerCard(rowKey, lazyCardIndex, cardFocusRequester, cardCenterX)
                }
                androidx.compose.runtime.DisposableEffect(rowRegistry, rowKey, lazyCardIndex) {
                    onDispose { rowRegistry.unregisterCard(rowKey, lazyCardIndex) }
                }
            }

            Box(
                modifier = Modifier
                    .width(if (isBillboardFocused) 450.dp else cardWidth)
                    .height(if (isBillboardFocused) 253.dp else cardHeight)
                    .aspectRatio(
                        if (isBillboardFocused) 16f / 9f
                        else if (isLandscapeItem) 16f / 9f
                        else 2f / 3f
                    )
                    .clip(
                        RoundedCornerShape(
                            if (isBillboardFocused) 3.dp
                            else cardRadius
                        )
                    )
                    .zIndex(if (isBillboardFocused) 100f else 1f)
                    .graphicsLayer {
                        scaleX = if (isBillboardFocused) 1.05f else 1f
                        scaleY = if (isBillboardFocused) 1.05f else 1f
                        shadowElevation = if (isBillboardFocused) 50f else 5f
                    }
                    .border(
                        width = if (isBillboardFocused) 3.dp else 0.dp,
                        color = if (isBillboardFocused) primary else Color.Transparent,
                        shape = RoundedCornerShape(
                            if (isBillboardFocused) 3.dp
                            else cardRadius
                        )
                    )
                    .shadow(
                        elevation = if (isBillboardFocused) 50.dp else 5.dp,
                        shape = RoundedCornerShape(
                            if (isBillboardFocused) 3.dp
                            else cardRadius
                        ),
                        ambientColor = Color.Black.copy(alpha = if (isBillboardFocused) 0.9f else 0.7f),
                        spotColor = if (isBillboardFocused) primary.copy(alpha = 0.55f) else Color.Transparent
                    )
                    .let { base ->
                        if (cardIndex == 0 && focusRequester != null) {
                            base.focusRequester(focusRequester).focusRequester(cardFocusRequester)
                        } else {
                            base.focusRequester(cardFocusRequester)
                        }
                    }
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInWindow()
                        cardCenterX = pos.x + coords.size.width / 2f
                        if (rowRegistry != null && isFocused) {
                            rowRegistry.updateCardCenter(rowKey, lazyCardIndex, cardCenterX)
                        }
                    }
                    // WEB onArrowPress (tsx:271-283): UP/DOWN → focusAdjacentPlatformRow;
                    // se o registry consumir (false no WEB / true aqui), a tecla não propaga.
                    .onPreviewKeyEvent { event ->
                        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                        val raw = event.key
                        val kc = event.nativeKeyEvent.keyCode
                        when {
                            raw == Key.DirectionUp || kc == 19 ->
                                rowRegistry?.moveVertical(rowKey, cardCenterX, directionUp = true) ?: false
                            raw == Key.DirectionDown || kc == 20 ->
                                rowRegistry?.moveVertical(rowKey, cardCenterX, directionUp = false) ?: false
                            raw == Key.DirectionLeft || kc == 21 -> {
                                val handled = rowRegistry?.moveHorizontal(rowKey, lazyCardIndex, directionRight = false) ?: false
                                if (!handled && cardIndex == 0 && onNavigateLeft != null) {
                                    onNavigateLeft()
                                    true
                                } else handled
                            }
                            raw == Key.DirectionRight || kc == 22 ->
                                rowRegistry?.moveHorizontal(rowKey, lazyCardIndex, directionRight = true) ?: false
                            raw == Key.Enter || raw == Key.DirectionCenter || kc == 66 || kc == 23 -> {
                                onItemClick(item)
                                true
                            }
                            else -> false
                        }
                    }
                    .onFocusChanged { focus ->
                        android.util.Log.d("MAXX_PLAT", "card onFocus row=$rowKey idx=$lazyCardIndex focused=${focus.isFocused} hasFocus=${focus.hasFocus}")
                        isFocused = focus.isFocused
                        if (focus.isFocused) {
                            onItemFocused(item)
                        }
                        // BUG FIX 2026-08-31: chamava focusRequester.requestFocus() num
                        // FocusRequester nunca anexado (parâmetro legado) -> FATAL
                        // "FocusRequester is not initialized" ao focar card (provado no
                        // RankedRow:211). O registry (cardFocusRequester) já é o caminho real.
                    }
                    .focusable()
                    .clickable { onItemClick(item) }
            ) {
                // WEB mainImageUrl (PlatformContentRow.tsx:229-230):
                //   landscape: backdropImageUrl || posterImageUrl || logoImageUrl
                //   portrait:  posterImageUrl || backdropImageUrl || logoImageUrl
                val mainImageUrl = if (isLandscapeItem)
                    tmdbBackdrop ?: tmdbPoster ?: tmdbLogo
                else
                    tmdbPoster ?: tmdbBackdrop ?: tmdbLogo
                // WEB classes da IMG principal (tsx:290-295):
                //  usesPosterInLandscape -> .posterFallbackImg (contain, pad 8, gradiente azul)
                //  usesLogoAsImage       -> .logoFallbackImg   (contain, pad 24, gradiente azul)
                //  senao                 -> .itemImg           (cover)
                // Sem isso o poster vertical era Crop-esticado dentro do card landscape
                // (problema apontado pelo Criador na captura de hoje).
                val usesPosterInLandscape = isLandscapeItem && tmdbPoster != null &&
                    tmdbBackdrop == null && mainImageUrl == tmdbPoster
                val usesLogoAsImage = tmdbLogo != null && mainImageUrl == tmdbLogo &&
                    tmdbPoster == null && tmdbBackdrop == null
                if (!mainImageUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (usesLogoAsImage) Modifier.background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF031226).copy(alpha = 0.98f), Color.Black.copy(alpha = 0.98f)),
                                        start = Offset.Zero,
                                        end = Offset.Infinite
                                    )
                                ) else if (usesPosterInLandscape) Modifier.background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF050F1C).copy(alpha = 0.96f), Color.Black.copy(alpha = 0.98f)),
                                        start = Offset.Zero,
                                        end = Offset.Infinite
                                    )
                                ) else Modifier
                            )
                    ) {
                        AsyncImage(
                            model = mainImageUrl,
                            contentDescription = item.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (usesLogoAsImage) 24.dp else if (usesPosterInLandscape) 8.dp else 0.dp),
                            contentScale = if (usesPosterInLandscape || usesLogoAsImage) ContentScale.Fit else ContentScale.Crop
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        // WEB .pendingArtwork: gradiente 135deg azul-escuro->preto,
                        // padding 12, texto branco 12.5px w900, 2 linhas, alinhado embaixo-esquerda
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 14.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(
                                            Color(0xFF001224).copy(alpha = 0.98f),
                                            Color.Black.copy(alpha = 0.98f)
                                        ),
                                        start = Offset.Zero,
                                        end = Offset.Infinite
                                    )
                                )
                                .padding(12.dp)
                                .align(Alignment.BottomStart)
                                .graphicsLayer { shadowElevation = 6f }
                        )
                    }
                }

                if (showBackdrop && !tmdbBackdrop.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(5f)
                            .graphicsLayer { alpha = if (showBackdrop) 1f else 0f }
                    ) {
                        AsyncImage(
                            model = tmdbBackdrop,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                if (showLogoOverlay && !tmdbLogo.isNullOrBlank()) {
                    // WEB .itemLogoOverlay: absolute top 12 left 12, width 42%, height 34%
                    // SEM caixa de fundo preta; apenas drop-shadow no logo.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(top = 12.dp, start = 12.dp)
                            .fillMaxWidth(0.42f)
                            .fillMaxHeight(0.34f)
                            .zIndex(10f)
                            // WEB: filter drop-shadow. Em TV Box antigo (rk322x)
                            // shadowElevation sobre PNG transparente pinta a caixa
                            // inteira (retangulo cinza). Sem sombra aqui.
                    ) {
                        AsyncImage(
                            model = tmdbLogo,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                }

                if (showItemGradient) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .fillMaxHeight(0.6f)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.95f),
                                        Color.Transparent
                                    )
                                ),
                                RoundedCornerShape(
                                    topStart = 2.dp,
                                    topEnd = 2.dp,
                                    bottomStart = if (isBillboardFocused) 3.dp else 2.dp,
                                    bottomEnd = if (isBillboardFocused) 3.dp else 2.dp
                                )
                            )
                            .zIndex(6f)
                            .graphicsLayer { alpha = if (showItemGradient) 1f else 0f }
                    )
                }

                if (showItemTitle && !showBillboard) {
                    Text(
                        text = item.title,
                        color = White,
                        fontSize = 13.6.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        overflow = TextOverflow.Ellipsis,
                        maxLines = 1,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
                            .fillMaxWidth()
                            .zIndex(3f)
                            .graphicsLayer { alpha = if (isBillboardFocused) 0f else 1f }
                    )
                }

                // WEB tsx:355: focusInfoCard aparece em TODO card focado (localFocused),
                // sem exigir backdrop resolvido. Antes o Android gateava por showBillboard
                // (tmdbBackdrop != null) e o painel sumia quando o TMDB não respondia.
                if (isFocused) {
                    // Animação focusCardIn (fiel ao WEB .focusCardIn)
                    // opacity: 0→1, transform: translateY(8px) scale(0.985) → translateY(0) scale(1)
                    // duration: 160ms; ease-out
                    val animAlpha by animateFloatAsState(
                        targetValue = if (isFocused) 1f else 0f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        label = "billboard_alpha"
                    )
                    val animOffsetY by animateFloatAsState(
                        targetValue = if (isFocused) 0f else 8f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        label = "billboard_translateY"
                    )
                    val animScale by animateFloatAsState(
                        targetValue = if (isFocused) 1f else 0.985f,
                        animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                        label = "billboard_scale"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(15f)
                            .graphicsLayer {
                                alpha = animAlpha
                                translationY = animOffsetY
                                scaleX = animScale
                                scaleY = animScale
                            }
                            .background(
                                // WEB: linear-gradient(90deg, ...) = horizontal esquerda->direita.
                                // Pedido do Criador 2026-09-02: alfa reduzido no centro/direita
                                // para o BACKDROP aparecer como fundo do card expandido,
                                // sem alterar tamanho/posicao.
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.90f),
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Black.copy(alpha = 0.12f)
                                    )
                                ),
                                RoundedCornerShape(
                                    if (isBillboardFocused) 3.dp else 2.dp
                                )
                            )
                            // Pedido do Criador: borda na COR DA PLATAFORMA plena
                            // (primary = PlatformColors.primaryForPlatform ja existente).
                            .border(
                                width = 1.dp,
                                color = primary,
                                shape = RoundedCornerShape(
                                    if (isBillboardFocused) 3.dp else 2.dp
                                )
                            )
                            .graphicsLayer { shadowElevation = 22f }
                            .padding(18.dp, 20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = if (item.type == ContentType.MOVIE) "Filme" else "Série",
                                    color = primary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(Modifier.height(2.dp))
                                // Pedido do Criador 2026-09-02 (imagem anotada): no local
                                // do titulo do billboard usar a LOGOURL real do conteudo;
                                // sem logo, mantem o titulo em texto (fallback).
                                if (!tmdbLogo.isNullOrBlank()) {
                                    AsyncImage(
                                        model = tmdbLogo,
                                        contentDescription = item.title,
                                        modifier = Modifier
                                            .fillMaxWidth(0.9f)
                                            .height(36.dp)
                                            .offset(x = (-6).dp),
                                        alignment = Alignment.CenterStart,
                                        contentScale = ContentScale.Fit
                                    )
                                } else {
                                    Text(
                                        text = item.title,
                                        color = White,
                                        fontSize = 21.4.sp,
                                        fontWeight = FontWeight.Black,
                                        lineHeight = 22.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (!item.releaseYear.isNullOrBlank()) {
                                        Text(
                                            text = item.releaseYear,
                                            color = White.copy(alpha = 0.76f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    if (!item.quality.isNullOrBlank()) {
                                        Text(
                                            text = item.quality,
                                            color = White.copy(alpha = 0.76f),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = tmdbOverview ?: "",
                                    color = White.copy(alpha = 0.76f),
                                    fontSize = 12.2.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 16.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                // Tags do billboard (fiel ao WEB .focusInfoTags)
                                // .focusInfoTags: 3 tags (tipo, 4K UHD, MAXX/MAXX PLAY)
                                // font-size: 0.64rem; padding: 0 10px; border-radius: 6px;
                                // border: 1px color-mix(primary 55%, transparent);
                                // background: color-mix(primary 14%, rgba(0,0,0,0.62));
                                // color: #fff; gap: 5px; margin-top: 6px
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    // Tag 1: tipo (Filme/Série/Conteúdo)
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.62f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = 1.dp,
                                            brush = androidx.compose.ui.graphics.SolidColor(primary.copy(alpha = 0.55f))
                                        )
                                    ) {
                                        Text(
                                            text = if (item.type == ContentType.MOVIE) "Filme" else "Série",
                                            color = White,
                                            fontSize = 10.2.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 0.dp)
                                        )
                                    }

                                    // Tag 2: 4K UHD
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.62f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = 1.dp,
                                            brush = androidx.compose.ui.graphics.SolidColor(primary.copy(alpha = 0.55f))
                                        )
                                    ) {
                                        Text(
                                            text = "4K UHD",
                                            color = White,
                                            fontSize = 10.2.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 0.dp)
                                        )
                                    }

                                    // Tag 3: MAXX PLAY (para maxx) ou MAXX (outras)
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.62f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = 1.dp,
                                            brush = androidx.compose.ui.graphics.SolidColor(primary.copy(alpha = 0.55f))
                                        )
                                    ) {
                                        Text(
                                            text = if (platformId == "maxx") "MAXX PLAY" else "MAXX",
                                            color = White,
                                            fontSize = 10.2.sp,
                                            fontWeight = FontWeight.Black,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 0.dp)
                                        )
                                    }
                                }
                            }
                            // Quadrado da direita do card expandido = POSTER vertical do
                            // proprio item (pedido do Criador 2026-09-02: "aqui poster").
                            // O BACKDROP ja e o fundo do card (tmdbBackdrop, zIndex base).
                            // Fallback so quando nao houver poster: backdrop -> imagem principal.
                            val billboardPosterImage = tmdbPoster ?: tmdbBackdrop ?: mainImageUrl
                            if (!billboardPosterImage.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.34f)
                                        .fillMaxHeight(0.82f)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Color.Black)
                                        // Pedido do Criador: detalhe/borda na cor da plataforma
                                        .border(
                                            1.dp,
                                            primary.copy(alpha = 0.8f),
                                            RoundedCornerShape(5.dp)
                                        )
                                        .graphicsLayer { shadowElevation = 24f }
                                ) {
                                    AsyncImage(
                                        model = billboardPosterImage,
                                        contentDescription = null,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            }
                        }
                    }
                }

                if (platformId != "hot") {
                    // WEB .platformBadge + onError (tsx:343-349): maxx cai p/
                    // /assets/maxxplay.png; demais plataformas ESCONDEM o badge
                    // inteiro (display:none). Cloudinary plataformas/<id>.png esta
                    // 404 p/ hbo/nfx/dis/prm (verificado 2026-09-02). Em TV Box
                    // antigo (rk322x) ate a caixa vazia com shadowElevation pinta
                    // um quadrado cinza — entao o gate esconde a CAIXA toda.
                    var badgeFailed by remember(platformId) { mutableStateOf(false) }
                    val badgeVisible = platformId == "maxx" || !badgeFailed
                    if (badgeVisible) {
                    // WEB .platformBadge: top/right 8px, 32x32; .maxxPlatformBadge 58x26 radius 7
                    // pad 3/5, border rgba(0,140,255,.38), bg rgba(0,0,0,.48), glow 14
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(
                                width = if (platformId == "maxx") 58.dp else 32.dp,
                                height = if (platformId == "maxx") 26.dp else 32.dp
                            )
                            .clip(
                                RoundedCornerShape(
                                    if (platformId == "maxx") 7.dp
                                    else 4.dp
                                )
                            )
                            .background(
                                if (platformId == "maxx")
                                    Color.Black.copy(alpha = 0.48f)
                                else
                                    Color.Transparent
                            )
                            .border(
                                width = if (platformId == "maxx") 1.dp else 0.dp,
                                color = if (platformId == "maxx")
                                    Color(0xFF008CFF).copy(alpha = 0.38f)
                                else
                                    Color.Transparent,
                                shape = RoundedCornerShape(
                                    if (platformId == "maxx") 7.dp
                                    else 4.dp
                                )
                            )
                            .zIndex(22f)
                            .graphicsLayer {
                                shadowElevation = if (platformId == "maxx") 14f else 5f
                            }
                    ) {
                        if (true) {
                            AsyncImage(
                                model = when (platformId.lowercase()) {
                                    "maxx" -> "https://res.cloudinary.com/l63b6h8x/image/upload/plataformas/maxxplay.png"
                                    else -> "https://res.cloudinary.com/l63b6h8x/image/upload/plataformas/${platformId}.png"
                                },
                                contentDescription = platformId,
                                onError = { badgeFailed = true },
                                modifier = Modifier
                                    .fillMaxSize()
                                    .then(
                                        if (platformId == "maxx")
                                            Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                                        else Modifier
                                    ),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                    }
                }

                if (showProgressBar) {
                    // WEB .progressTrack: altura 4px, rgba(255,255,255,.3); fill primary radius 0 2 2 0
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(White.copy(alpha = 0.3f))
                            .zIndex(4f)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = Random.nextFloat() * 0.79f + 0.10f)
                                .height(4.dp)
                                .background(primary)
                                .border(
                                    width = 1.dp,
                                    color = White.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(0.dp, 2.dp, 2.dp, 0.dp)
                                )
                                .zIndex(5f)
                        )
                    }
                }

                if (platformId.lowercase() == "hot") {
                    // WEB .adultAgeBadge: top/right 8, pad 2/7, radius 4,
                    // bg rgba(17,17,17,.86), border rgba(255,0,0,.55), #ff2b2b, 0.62rem w1000 ls .08em
                    Surface(
                        color = Color(0xFF111111).copy(alpha = 0.86f),
                        shape = RoundedCornerShape(4.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = Color(0xFFFF0000).copy(alpha = 0.55f)
                        ),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .zIndex(9f)
                    ) {
                        Text(
                            text = "18+",
                            color = Color(0xFFFF2B2B),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.3.sp,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }

                if (isNew(item)) {
                    // WEB .newBadge: top/left 8, bg #E50914, 0.65rem=10.4px w900,
                    // pad 2/6, radius 3, ls 1px, shadow 0 2 5 rgba(0,0,0,.5)
                    Surface(
                        color = Color(0xFFE50914),
                        shape = RoundedCornerShape(3.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .zIndex(5f)
                            .graphicsLayer { shadowElevation = 5f }
                    ) {
                        Text(
                            text = "NOVO",
                            color = White,
                            fontSize = 10.4.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // WEB .scrollSpacer: item { } NO FIM da fila (PlatformContentRow.tsx:204)
        item { Spacer(modifier = Modifier.width(500.dp).height(1.dp)) }
    }
}

// WEB: item.added ? (Date.now() - new Date(item.added).getTime()) < 7 dias : false
// SimpleDateFormat (API 1+) — java.time exigiria desugaring (minSdk 21).
private fun isNew(item: ContentItem): Boolean {
    val added = item.added?.takeIf { it.isNotBlank() } ?: return false
    val formats = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
        "yyyy-MM-dd'T'HH:mm:ssZ",
        "yyyy-MM-dd'T'HH:mm:ss",
        "yyyy-MM-dd"
    )
    for (pattern in formats) {
        val parsed = runCatching {
            java.text.SimpleDateFormat(pattern, java.util.Locale.US)
                .parse(added.replace("Z", "+0000"))
        }.getOrNull()
        if (parsed != null) {
            return System.currentTimeMillis() - parsed.time < 7L * 24 * 60 * 60 * 1000
        }
    }
    return false
}

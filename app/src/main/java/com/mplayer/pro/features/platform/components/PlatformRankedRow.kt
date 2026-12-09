package com.mplayer.pro.features.platform.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.focus.focusRequester
import com.mplayer.pro.features.platform.PlatformRowRegistry
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

/**
 * PlatformRankedRow — FIEL à WEB PlatformRankedRow.tsx + PlatformRankedRow.module.css
 */

@Composable
fun PlatformRankedRow(
    title: String,
    category: Category? = null,
    items: List<ContentItem>,
    platformId: String,
    enrichedData: Map<String, TmdbData> = emptyMap(),
    rowKey: String = title,
    rowRegistry: PlatformRowRegistry? = null,
    onItemClick: (ContentItem) -> Unit = {},
    onItemFocused: (ContentItem) -> Unit = {},
    focusRequester: FocusRequester? = null,
    modifier: Modifier = Modifier
) {
    val primary = PlatformColors.primaryForPlatform(platformId)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 60.dp, bottom = 15.dp)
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
        horizontalArrangement = Arrangement.spacedBy(30.dp)
    ) {
        // WEB .scrollSpacer fica no FIM da fila (PlatformRankedRow.tsx:202), nunca no início.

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

            val index = items.indexOf(item)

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

            var isFocused by remember { mutableStateOf(false) }
            // WEB .posterBtn: 160px portrait (2/3 = 240); foco billboard 450x253 (16/9) z100
            val cardWidth = if (isFocused) 450.dp else 160.dp
            val cardHeight = if (isFocused) 253.dp else 240.dp

            // WEB PlatformRankedRow.tsx:140: billboard backdrop = backdropImageUrl || posterImageUrl
            // (artwork RESOLVIDO + filtrado por isContentArtwork, tsx:133-135). Nunca item cru.
            val showBackdrop = isFocused && tmdbBackdrop != null
            // WEB tsx:147: logo overlay = logoImageUrl resolvida
            val showLogoOverlay = isFocused && tmdbLogo != null
            val showItemGradient = isFocused
            val showItemTitle = !isFocused
            val showBillboard = isFocused

            // WEB .rankedItem: position relative, padding-left 50px (espaco p/ numero)
            Box(
                modifier = Modifier
                    .padding(start = 50.dp)
                    .zIndex(if (isFocused) 100f else 1f)
            ) {
                // .rankNumber (WEB PlatformRankedRow.module.css:47-59):
                // NO WEB o numero NAO E PREENCHIDO: color #000 (some no
                // fundo preto) + -webkit-text-stroke 6px rgba(255,255,255,0.4)
                // = numero OCO, so o contorno. Ordem do Criador 2026-09-02:
                // contorno na COR DA PLATAFORMA (primary) atras do poster
                // E miolo ESCURO por CIMA do poster (aprovação 2026-09-02:
                // "o numero por cima do card tambem ficar escuro").
                // Compose 1.5 nao tem drawStyle: contorno colorido = Text
                // primary (zIndex 1, atras do poster zIndex 2); miolo escuro
                // = Text preto menor (zIndex 3, por CIMA do poster).
                // Posicao: .rankedItem padding-left 50px + absolute left:-20px
                // = offset(-70).dp (poster cobre parte, como Web).
                val rankOffsetX = (-70).dp
                val rankOffsetY = (-20).dp
                val rankLayerFocus = Modifier.graphicsLayer {
                    alpha = if (isFocused) 0f else 1f
                    scaleX = if (isFocused) 0.5f else 1f
                    scaleY = if (isFocused) 0.5f else 1f
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = rankOffsetX, y = rankOffsetY)
                        .zIndex(1f)
                        .then(rankLayerFocus)
                ) {
                    Text(
                        text = "${index + 1}",
                        fontSize = 160.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 128.sp,
                        color = primary
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = rankOffsetX, y = rankOffsetY)
                        .zIndex(3f)
                        .then(rankLayerFocus)
                ) {
                    Text(
                        text = "${index + 1}",
                        fontSize = 152.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 128.sp,
                        color = Color.Black
                    )
                }

                Box(
                    modifier = Modifier
                        .width(cardWidth)
                        .height(cardHeight)
                        .clip(RoundedCornerShape(if (isFocused) 6.dp else 4.dp))
                        .zIndex(2f)
                        .focusRequester(cardFocusRequester)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            cardCenterX = pos.x + coords.size.width / 2f
                            if (rowRegistry != null && isFocused) {
                                rowRegistry.updateCardCenter(rowKey, lazyCardIndex, cardCenterX)
                            }
                        }
                        // WEB onArrowPress (RankedRow tsx:265-277): UP/DOWN → focusAdjacentPlatformRow
                        .onPreviewKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            when (event.key) {
                                Key.DirectionUp ->
                                    rowRegistry?.moveVertical(rowKey, cardCenterX, directionUp = true) ?: false
                                Key.DirectionDown ->
                                    rowRegistry?.moveVertical(rowKey, cardCenterX, directionUp = false) ?: false
                                // RIGHT/LEFT escapavam para o header; registry anda por
                                // indice do card vizinho (ver ContentRow / moveHorizontal).
                                Key.DirectionLeft ->
                                    rowRegistry?.moveHorizontal(rowKey, lazyCardIndex, directionRight = false) ?: false
                                Key.DirectionRight ->
                                    rowRegistry?.moveHorizontal(rowKey, lazyCardIndex, directionRight = true) ?: false
                                else -> false
                            }
                        }
                        .onFocusChanged { focus ->
                            isFocused = focus.isFocused
                            if (focus.isFocused) {
                                onItemFocused(item)
                            }
                            // BUG FIX 2026-08-31: chamava focusRequester.requestFocus() num
                            // FocusRequester nunca anexado (parâmetro legado) -> FATAL
                            // "FocusRequester is not initialized" ao focar card ranked.
                            // O registry (cardFocusRequester, linha 186) já é o caminho real.
                        }
                        .focusable()
                        .clickable { onItemClick(item) }
                ) {
                // WEB mainPosterUrl (PlatformRankedRow.tsx:225): cleanPoster || cleanBackdrop || cleanLogo
                val mainPosterUrl = tmdbPoster ?: tmdbBackdrop ?: tmdbLogo
                // WEB tsx:226 usesLogoAsImage -> .logoFallbackImg (contain, pad 24, gradiente azul);
                // poster/backdrop normais ficam .posterImg/.backdropPosterImg (cover).
                val usesLogoAsImage = tmdbLogo != null && mainPosterUrl == tmdbLogo &&
                    tmdbPoster == null && tmdbBackdrop == null
                if (!mainPosterUrl.isNullOrBlank()) {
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
                                ) else Modifier
                            )
                    ) {
                        AsyncImage(
                            model = mainPosterUrl,
                            contentDescription = item.title,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(if (usesLogoAsImage) 24.dp else 0.dp),
                            contentScale = if (usesLogoAsImage) ContentScale.Fit else ContentScale.Crop
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        // WEB .pendingArtwork: gradiente 135deg azul-escuro->preto,
                        // padding 12, texto branco 12.5px w900, 2 linhas, embaixo-esquerda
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
                    // WEB .itemLogoOverlay: top 12 left 12, 42%x34%, SEM caixa preta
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
                                RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp, bottomStart = 2.dp, bottomEnd = 2.dp)
                            )
                            .graphicsLayer { alpha = if (showItemGradient) 1f else 0f }
                            .zIndex(6f)
                    )
                }

                if (showItemTitle) {
                    Text(
                        text = item.title,
                        color = White,
                        fontSize = 13.6.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 4.dp, start = 4.dp, end = 4.dp)
                            .fillMaxWidth()
                            .zIndex(3f)
                            .graphicsLayer { alpha = if (showBillboard) 0f else 1f }
                    )
                }

                if (showBillboard) {
                    // .itemRankIndicator (fiel ao WEB) — position absolute bottom 10px left 15px,
                    // z-index 10, font-size 3rem (48sp), font-weight 900 (Black),
                    // color #fff, font-style italic, opacity 0.9
                    Text(
                        text = "${index + 1}",
                        color = White.copy(alpha = 0.9f),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 48.sp,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(bottom = 10.dp, start = 15.dp)
                            .zIndex(10f)
                    )
                }

                if (showBillboard) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(15f)
                            .background(
                                // WEB .billboardInfo: linear-gradient(90deg, ...) horizontal.
                                // Pedido do Criador 2026-09-02: alfa reduzido no centro/direita
                                // para o BACKDROP (Box zIndex 5 por baixo) aparecer como fundo
                                // do TOP 1, sem alterar tamanho/posicao do card.
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Black.copy(alpha = 0.90f),
                                        Color.Black.copy(alpha = 0.55f),
                                        Color.Black.copy(alpha = 0.12f)
                                    )
                                ),
                                RoundedCornerShape(2.dp)
                            )
                            // Pedido do Criador: borda na COR DA PLATAFORMA plena
                            // (primary = PlatformColors.primaryForPlatform ja existente).
                            .border(
                                width = 1.dp,
                                color = primary,
                                shape = RoundedCornerShape(2.dp)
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
                                    text = "Top ${index + 1}",
                                    color = primary,
                                    fontSize = 10.9.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.3.sp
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
                            }
                            // Quadrado da direita do billboard = POSTER vertical do proprio
                            // item (pedido do Criador 2026-09-02: "aqui poster").
                            // O BACKDROP ja e o fundo do billboard (tmdbBackdrop, zIndex base).
                            // Fallback so quando nao houver poster: backdrop -> imagem principal.
                            val billboardPosterImage = tmdbPoster ?: mainPosterUrl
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
                    // WEB .platformBadge + onError: maxx mostra /assets/maxxplay.png;
                    // demais ESCONDEM o badge inteiro. Cloudinary 404 p/ hbo/nfx/dis/prm.
                    // No rk322x ate a caixa vazia com shadowElevation pinta quadrado
                    // cinza -> o gate esconde a CAIXA toda, nao so a imagem.
                    var badgeFailed by remember(platformId) { mutableStateOf(false) }
                    val badgeVisible = platformId == "maxx" || !badgeFailed
                    if (badgeVisible) {
                        // WEB .platformBadge: top/right 8px, 32x32; maxx 58x26 radius 7 pad 3/5 glow 14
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
                                    ambientShadowColor = Color.Black.copy(alpha = 0.8f)
                                }
                        ) {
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
        }
    }
}
}

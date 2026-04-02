package com.tvmaxx.pro.features.details

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.tvmaxx.pro.core.base.MaxxPoster
import com.tvmaxx.pro.components.MaxxImage
import com.tvmaxx.pro.network.api.*
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import com.tvmaxx.pro.features.details.components.AutoPreviewPlayer
import com.tvmaxx.pro.features.homer.components.StandardCategoryRow
import com.tvmaxx.pro.network.repository.*
import com.tvmaxx.pro.network.api.TmdbCast
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.ui.theme.White
import kotlinx.coroutines.launch
import org.kodein.di.direct
import org.kodein.di.instance
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.core.utils.SoundManager

@Composable
fun DetailsScreen(
    item: ContentItem,
    castList: List<TmdbCast> = emptyList(),
    similarItems: List<ContentItem> = emptyList(),
    onPlayClick: (ContentItem, Long, String?) -> Unit,
    onTrailerClick: (videoId: String, title: String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit,
    onSimilarSelect: (ContentItem) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentItem by remember { mutableStateOf(item) }
    var titleLogoUrl by remember { mutableStateOf<String?>(null) }
    var dynamicCastList by remember { mutableStateOf(castList) }
    var seasons by remember { mutableStateOf<List<XtreamSeason>>(emptyList()) }
    var episodesMap by remember { mutableStateOf<Map<String, List<XtreamEpisode>>>(emptyMap()) }
    var selectedSeasonIndex by remember { mutableStateOf(0) }
    
    val mainButtonFocusRequester = remember { androidx.compose.ui.focus.FocusRequester() }
    
    val historyRepository = remember { (com.tvmaxx.pro.MaxxApplication.instance).di.direct.instance<com.tvmaxx.pro.network.repository.HistoryRepository>() }
    val tmdbRepository = remember { (com.tvmaxx.pro.MaxxApplication.instance).di.direct.instance<com.tvmaxx.pro.network.repository.TmdbRepository>() }
    val xtreamRepository = remember { (com.tvmaxx.pro.MaxxApplication.instance).di.direct.instance<com.tvmaxx.pro.network.repository.XtreamRepository>() }
    var savedHistory by remember { mutableStateOf<com.tvmaxx.pro.database.entities.HistoryEntity?>(null) }

    // 1. Carregamento Principal (IPTV ou TMDB por ID)
    LaunchedEffect(currentItem.id) {
        if (currentItem.id.isNotBlank()) {
            savedHistory = historyRepository.getHistoryById(currentItem.id)
            
            val isMovie = currentItem.type == ContentType.MOVIE
            val isTmdb = currentItem.id.startsWith("tmdb_")
            val numericIdStr = currentItem.id.substringAfterLast("_")
            val numericId = numericIdStr.toIntOrNull() ?: 0
            
            if (isTmdb) {
                // Caso A: Busca Direta no TMDB (Home/Busca)
                val fullDetails = tmdbRepository.getFullDetails(numericIdStr, isMovie)
                fullDetails?.let { details ->
                    val logos = details.images?.logos ?: emptyList()
                    titleLogoUrl = logos.firstOrNull { it.file_path.contains("pt-BR", ignoreCase = true) }?.let { "https://image.tmdb.org/t/p/w500${it.file_path}" }
                        ?: logos.firstOrNull { it.file_path.contains("en", ignoreCase = true) }?.let { "https://image.tmdb.org/t/p/w500${it.file_path}" }
                        ?: logos.sortedByDescending { it.aspect_ratio }.firstOrNull()?.let { "https://image.tmdb.org/t/p/w500${it.file_path}" }

                    if (dynamicCastList.isEmpty()) dynamicCastList = details.credits?.cast ?: emptyList()

                    if (currentItem.title == "Carregando...") {
                        currentItem = currentItem.copy(
                            title = details.title,
                            description = details.overview,
                            posterUrl = tmdbRepository.getPosterUrl(details.poster_path) ?: currentItem.posterUrl,
                            backdropUrl = tmdbRepository.getBackdropUrl(details.backdrop_path) ?: currentItem.backdropUrl,
                            rating = details.vote_average.toString(),
                            year = details.release_date?.take(4) ?: currentItem.year
                        )
                    }
                }
            } else {
                // Caso B: Busca no IPTV
                if (isMovie) {
                    val vodInfo = xtreamRepository.getVodInfo(numericId)
                    vodInfo?.let { info ->
                        currentItem = currentItem.copy(
                            title = if (currentItem.title == "Carregando...") info.info?.name ?: currentItem.title else currentItem.title,
                            description = if (currentItem.description.isNullOrBlank()) info.info?.plot ?: info.info?.description else currentItem.description,
                            posterUrl = if (currentItem.posterUrl == null) info.info?.cover_big ?: info.info?.movie_image else currentItem.posterUrl,
                            streamUrl = xtreamRepository.buildStreamUrl(numericId, "movie", info.movie_data?.container_extension ?: "mp4")
                        )
                    }
                } else {
                    val seriesInfo = xtreamRepository.getSeriesInfo(numericId)
                    seriesInfo?.let { info ->
                        seasons = info.seasons ?: emptyList()
                        episodesMap = info.episodes ?: emptyMap()
                        if (currentItem.title == "Carregando...") {
                            currentItem = currentItem.copy(
                                title = info.info?.name ?: currentItem.title,
                                description = info.info?.plot ?: currentItem.description,
                                posterUrl = info.info?.cover ?: currentItem.posterUrl,
                                backdropUrl = info.info?.backdrop_path?.firstOrNull() ?: currentItem.backdropUrl,
                                rating = info.info?.rating ?: currentItem.rating,
                                year = info.info?.releaseDate ?: currentItem.year
                            )
                        }
                    }
                }
            }
        }
    }

    // 2. Busca de Visual Premium TMDB (Logo/Backdrop) por TÍTULO para itens IPTV
    LaunchedEffect(currentItem.title) {
        val isAdult = currentItem.id.startsWith("adult_")
        if (!currentItem.id.startsWith("tmdb_") && currentItem.title != "Carregando..." && !isAdult) {
            val isMovie = currentItem.type == ContentType.MOVIE
            val resultId = if (isMovie) tmdbRepository.searchMovie(currentItem.title)?.id else tmdbRepository.searchTv(currentItem.title)?.id
            
            resultId?.let { id ->
                val details = tmdbRepository.getFullDetails(id.toString(), isMovie)
                details?.let { d ->
                    // Extrair Logo
                    val logos = d.images?.logos ?: emptyList()
                    titleLogoUrl = logos.firstOrNull { it.file_path.contains("pt-BR", ignoreCase = true) }?.let { "https://image.tmdb.org/t/p/w500${it.file_path}" }
                        ?: logos.firstOrNull { it.file_path.contains("en", ignoreCase = true) }?.let { "https://image.tmdb.org/t/p/w500${it.file_path}" }
                        ?: logos.sortedByDescending { it.aspect_ratio }.firstOrNull()?.let { "https://image.tmdb.org/t/p/w500${it.file_path}" }

                    if (dynamicCastList.isEmpty()) dynamicCastList = d.credits?.cast ?: emptyList()
                    
                    // Melhora Backdrop se estiver ruim
                    if (currentItem.backdropUrl.isNullOrBlank() || currentItem.backdropUrl!!.contains("placeholder")) {
                        currentItem = currentItem.copy(
                            backdropUrl = tmdbRepository.getBackdropUrl(d.backdrop_path) ?: currentItem.backdropUrl
                        )
                    }
                }
            }
        }
    }
    
    LaunchedEffect(Unit) {
        // MAXX PRO: Força o foco inicial no botão Assistir após carregar
        kotlinx.coroutines.delay(600)
        try { mainButtonFocusRequester.requestFocus() } catch (e: Exception) {}
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF050505))) {
        // ✅ NOVO: Camada 0 - Auto-Preview Imersivo no Fundo (Next TV Style)
        // O preview automático agora roda em tela cheia atrás de tudo
        if (!currentItem.streamUrl.isNullOrEmpty() && !currentItem.id.startsWith("adult_")) {
            AutoPreviewPlayer(
                url = currentItem.streamUrl ?: "",
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 0.6f } // Opacidade controlada para leitura
            )
        }

        // Camada 1 - Gradiente Protetor (Garante leitura da sinopse)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xFF050505).copy(alpha = 0.95f),
                        0.3f to Color(0xFF050505).copy(alpha = 0.7f),
                        1.0f to Color(0xFF050505).copy(alpha = 0.98f)
                    )
                )
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 60.dp, vertical = 48.dp) // Alinhado com o TopNav (60dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 40.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Coluna de Informações (Esquerda)
                    Column(modifier = Modifier.weight(1.2f)) {
                        // Título ou Logo (Sempre prioriza o Logo PNG 4K)
                        if (titleLogoUrl != null) {
                            MaxxImage(
                                modelPath = titleLogoUrl!!,
                                modifier = Modifier
                                    .padding(top = 20.dp)
                                    .height(130.dp) // Logo maior e mais impactante
                                    .widthIn(max = 500.dp),
                                contentScale = ContentScale.Fit,
                                isLogo = true
                            )
                        } else {
                            Text(
                                text = (currentItem.title ?: "").uppercase(),
                                color = White,
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Black,
                                lineHeight = 54.sp,
                                modifier = Modifier.padding(top = 20.dp)
                            )
                        }

                        // Info Bar (Rating, Ano, Genre)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 24.dp)
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "★ ${currentItem.rating ?: "8.5"}",
                                    color = Color.Black,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Text(currentItem.year ?: "2024", color = White.copy(alpha = 0.7f), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.width(16.dp))
                            Surface(
                                color = Color.White.copy(alpha = 0.1f),
                                shape = RoundedCornerShape(4.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                            ) {
                                Text(
                                    text = "4K UHD",
                                    color = White.copy(alpha = 0.8f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // Sinopse (Next Style - Maior e mais legível)
                        Text(
                            text = currentItem.description ?: "Nenhuma sinopse disponível.",
                            color = White.copy(alpha = 0.8f),
                            fontSize = 19.sp,
                            lineHeight = 28.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 24.dp).fillMaxWidth(0.9f)
                        )

                        // --- SELETOR DE VARIANTES (DUB, LEG, 4K) ---
                        if (currentItem.variants.size > 1) {
                            var selectedVariantIndex by remember { mutableStateOf(0) }
                            
                            Column(modifier = Modifier.padding(top = 28.dp)) {
                                Text(
                                    text = "OUTRAS VERSÕES",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.sp
                                )
                                Row(
                                    modifier = Modifier.padding(top = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    currentItem.variants.forEachIndexed { index, variant ->
                                        var isFocused by remember { mutableStateOf(false) }
                                        val isSelected = index == selectedVariantIndex
                                        
                                        Surface(
                                            onClick = { 
                                                selectedVariantIndex = index
                                                if (currentItem.type == ContentType.SERIES) {
                                                    val newId = if (currentItem.id.startsWith("iptv_")) {
                                                        "iptv_series_${variant.id}"
                                                    } else currentItem.id
                                                    
                                                    currentItem = currentItem.copy(
                                                        id = newId,
                                                        streamUrl = variant.streamUrl
                                                    )
                                                } else {
                                                    currentItem = currentItem.copy(streamUrl = variant.streamUrl)
                                                }
                                            },
                                            color = if (isFocused) White else if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(1.dp, if (isFocused) Color.Transparent else Color.White.copy(alpha = 0.3f)),
                                            modifier = Modifier
                                                .onFocusChanged { isFocused = it.isFocused }
                                                .scaleOnFocus(isFocused)
                                                .focusable()
                                        ) {
                                            Text(
                                                text = variant.title,
                                                color = if (isFocused) Color.Black else White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Botões de Ação
                        Row(modifier = Modifier.padding(top = 36.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            DetailActionButton(
                                text = if (savedHistory != null && savedHistory!!.position > 0) "RETOMAR FILME" else "ASSISTIR AGORA",
                                icon = Icons.Filled.PlayArrow,
                                isPrimary = true,
                                modifier = Modifier.focusRequester(mainButtonFocusRequester),
                                onClick = { onPlayClick(currentItem, savedHistory?.position ?: 0L, null) }
                            )
                            
                            DetailActionButton(
                                text = "TRAILER",
                                painter = painterResource(id = com.tvmaxx.pro.R.drawable.ic_youtube),
                                isPrimary = false,
                                onClick = { /* trailer via onTrailerClick */ }
                            )

                            var showPlayerSelector by remember { mutableStateOf(false) }
                            DetailActionButton(
                                text = "MUDAR PLAYER",
                                icon = Icons.Filled.Settings,
                                isPrimary = false,
                                onClick = { showPlayerSelector = true }
                            )

                            if (showPlayerSelector) {
                                PlayerSelectorDialog(
                                    currentEngine = com.tvmaxx.pro.core.utils.SessionManager.getVideoPlayer(),
                                    onDismiss = { showPlayerSelector = false },
                                    onSelect = { selectedEngine ->
                                        showPlayerSelector = false
                                        onPlayClick(currentItem, savedHistory?.position ?: 0L, selectedEngine)
                                    }
                                )
                            }
                        }
                    }

                    // Espaço à direita para equilíbrio visual (O preview agora está no fundo)
                    Spacer(modifier = Modifier.weight(0.4f))
                }
            }

            // Seção de Séries (Se aplicável)
            if (seasons.isNotEmpty()) {
                item {
                    Text(
                        text = "TEMPORADAS",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 40.dp, bottom = 12.dp)
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(seasons) { season ->
                            val isSelected = seasons.indexOf(season) == selectedSeasonIndex
                            var isFocused by remember { mutableStateOf(false) }
                            
                            Surface(
                                onClick = { selectedSeasonIndex = seasons.indexOf(season) },
                                color = if (isFocused) MaterialTheme.colorScheme.primary else if (isSelected) Color(0xFF333333) else Color.Transparent,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, if (isFocused) Color.Transparent else Color.White.copy(alpha = 0.1f)),
                                modifier = Modifier
                                    .onFocusChanged { isFocused = it.isFocused }
                                    .focusable()
                            ) {
                                Text(
                                    text = (season.name ?: "TEMP. ${season.season_number}").uppercase(),
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                                    color = if (isFocused) Color.Black else White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item {
                    val currentEpisodes = episodesMap[seasons.getOrNull(selectedSeasonIndex)?.season_number?.toString() ?: "1"] ?: emptyList()
                    LazyRow(
                        modifier = Modifier.padding(top = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(currentEpisodes) { episode ->
                            EpisodeCard(episode = episode, onClick = { /* play episode */ })
                        }
                    }
                }
            }

            // Seção de Elenco (Next Style - Avatares Melhores)
            if (dynamicCastList.isNotEmpty()) {
                item {
                    Text(
                        text = "ELENCO PRINCIPAL",
                        color = MaterialTheme.colorScheme.primary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        modifier = Modifier.padding(top = 40.dp, bottom = 16.dp)
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        items(dynamicCastList.take(12)) { actor ->
                            ActorAvatar(
                                actor = actor,
                                onClick = {
                                    // Futura integração: Biografia do Ator
                                    android.widget.Toast.makeText(context, "Ver filmes com ${actor.name}", android.widget.Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }

            // Recomendações (Unified Style)
            if (similarItems.isNotEmpty()) {
                item {
                    StandardCategoryRow(
                        category = Category("similar", "VOCÊ TAMBÉM PODE GOSTAR", similarItems),
                        onItemSelect = onSimilarSelect,
                        onFocusItem = {}
                    )
                }
            }
        }
    }
}

@Composable
fun DetailActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    painter: Painter? = null,
    isPrimary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val bgColor = if (isFocused) MaterialTheme.colorScheme.primary else if (isPrimary) Color.White.copy(alpha = 0.15f) else Color.Transparent
    val contentColor = if (isFocused) Color.Black else White
    
    Surface(
        onClick = { 
            SoundManager.playClick()
            onClick() 
        },
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        border = if (isFocused) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)),
        modifier = Modifier
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .scaleOnFocus(isFocused)
            .graphicsLayer {
                if (isFocused) {
                    shadowElevation = 15f
                    // Cor de sombra Neon filtrada (Laranja)
                }
            }
            .then(modifier)
            .focusable()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (painter != null) {
                Icon(painter, contentDescription = null, tint = if (isFocused) Color.Black else Color.Unspecified, modifier = Modifier.size(20.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = text, color = contentColor, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun EpisodeCard(episode: XtreamEpisode, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .width(220.dp)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .scaleOnFocus(isFocused)
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onClick() 
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF111111))
                .border(if (isFocused) 3.dp else 0.dp, if (isFocused) MaterialTheme.colorScheme.primary else Color.Transparent, RoundedCornerShape(8.dp))
        ) {
            MaxxImage(
                modelPath = episode.info?.movie_image ?: "",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            // Overlay de número do episódio
            Surface(
                color = Color.Black.copy(alpha = 0.7f),
                shape = RoundedCornerShape(bottomEnd = 8.dp),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Text(
                    text = "E${episode.episode_num}",
                    color = White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = episode.title ?: "Episódio ${episode.episode_num}",
            color = if (isFocused) MaterialTheme.colorScheme.primary else White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun ActorAvatar(actor: TmdbCast, onClick: () -> Unit = {}) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(100.dp)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .then(if (isFocused) Modifier.zIndex(10f) else Modifier)
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onClick()
            }
    ) {
        val size = if (isFocused) 100.dp else 84.dp
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(0xFF111111))
                .border(
                    width = if (isFocused) 3.dp else 1.dp,
                    color = if (isFocused) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.1f),
                    shape = CircleShape
                )
        ) {
            MaxxImage(
                modelPath = "https://image.tmdb.org/t/p/w200${actor.profile_path}",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = actor.name,
            color = if (isFocused) MaterialTheme.colorScheme.primary else White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

// Utility extension for scaling
@Composable
fun Modifier.scaleOnFocus(isFocused: Boolean): Modifier {
    val scale by androidx.compose.animation.core.animateFloatAsState(if (isFocused) 1.05f else 1f, label = "scale")
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun PlayerSelectorDialog(
    currentEngine: String,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    val options = listOf("ExoPlayer", "VLC Player", "IJK Player", "System Player")
    
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF111111),
            modifier = Modifier.width(320.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = "SELECIONAR PLAYER",
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                Text(
                    text = "Escolha outro motor se o filme estiver sem áudio ou travando.",
                    color = White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )

                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(options) { option ->
                        var isFocused by remember { mutableStateOf(false) }
                        var wasFocused by remember { mutableStateOf(false) }
                        val isSelected = option == currentEngine
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isFocused) MaterialTheme.colorScheme.primary else if (isSelected) White.copy(alpha = 0.1f) else Color.Transparent)
                                .onFocusChanged { 
                                    if (it.isFocused && !wasFocused) SoundManager.playFocus()
                                    isFocused = it.isFocused 
                                    wasFocused = it.isFocused
                                }
                                .focusable()
                                .clickable { 
                                    SoundManager.playClick()
                                    onSelect(option) 
                                }
                                .padding(12.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.Circle,
                                contentDescription = null,
                                tint = if (isFocused) Color.Black else if (isSelected) MaterialTheme.colorScheme.primary else White.copy(alpha = 0.3f),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = option,
                                color = if (isFocused) Color.Black else White,
                                fontSize = 14.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                    }
                }
            }
        }
    }
}
}


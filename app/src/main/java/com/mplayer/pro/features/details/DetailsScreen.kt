// ============================================================
// MAXX PLAYER ANDROID — DetailsScreen.kt
// FIEL ao DetailsPage.tsx do Web (page.tsx) + page.module.css
// Estrutura: infoRow (título/logo à esquerda + preview à direita)
// → infoBar → sinopse → botões de ação → seções horizontais
// (EPISÓDIOS/TEMPORADAS, RECOMENDADOS, ELENCO PRINCIPAL).
//
// CORREÇÃO CRÍTICA: FocusInfoPanel agora é overlay flutuante
// no nível raiz (equiv. ao createPortal do Web), NÃO dentro
// dos cards. Posição calculada dinamicamente baseada no card
// focado (onGloballyPositioned), com decisão de abrir à
// direita ou à esquerda conforme espaço disponível.
// zIndex 2200f equivalente ao Web z-index: 2200.
// ============================================================

package com.mplayer.pro.features.details

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.*
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import org.kodein.di.direct
import org.kodein.di.instance
import com.mplayer.pro.features.details.components.ResumePlaybackDialog
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearOutSlowInEasing
import com.mplayer.pro.components.MaxxImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.network.api.*
import com.mplayer.pro.features.details.components.AutoPreviewPlayer
import com.mplayer.pro.network.api.TmdbCast
import com.mplayer.pro.network.api.TmdbEpisodeDetail
import com.mplayer.pro.database.entities.HistoryEntity
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient

// MS-IDENTITY séries (fix multisservidor 2026-10-17, frente 221427): servidor da
// FONTE para ids "series_s{server}_{stream}". Transportado por holder estático
// simples (zero Compose no caminho): o wrapper DetailsScreen seta antes de compor
// e o builder de episódio lê. Nulo => fluxo legado (servidor ativo).
// Não usado CompositionLocal/parâmetro novo: o verificador do ART 7.1 rejeita
// DetailsScreenContent quando o layout de registradores do método gigante muda.
internal object MsSeriesSourceHolder {
    @Volatile var sourceServer: com.mplayer.pro.database.entities.ServerEntity? = null
}

/**
 * MS-IDENTITY séries: monta o ContentItem de playback do episódio FORA do composable
 * gigante (o verificador do ART 7.1 rejeita o corpo alterado de DetailsScreenContent
 * com muitos registradores). A URL do episódio usa o servidor da FONTE quando
 * presente (holder setado pelo wrapper a partir do id series_s{server}_{stream});
 * legado usa o ativo da sessão (SessionManager) — comportamento preservado.
 */
private fun buildEpisodePlaybackItemMs(
    ep: XtreamEpisode,
    fallbackIndex: Int,
    item: ContentItem,
    currentSeasonKey: String,
    selectedSeasonIndex: Int
): ContentItem {
    val sourceServer = MsSeriesSourceHolder.sourceServer
    val episodeNumber = ep.episode_num ?: (fallbackIndex + 1)
    val seasonNumber = ep.season ?: currentSeasonKey.toIntOrNull() ?: (selectedSeasonIndex + 1)
    val episodeTitle = ep.title?.takeIf { it.isNotBlank() } ?: "Episódio $episodeNumber"
    val playerEpisodeId = "${item.id}-ep-$seasonNumber-$episodeNumber"
    val episodeStreamIdInt = ep.id?.toIntOrNull() ?: 0
    val extension = ep.container_extension?.takeIf { it.isNotBlank() } ?: "mp4"
    val baseUrl = sourceServer?.baseUrl?.takeIf { it.isNotBlank() }
        ?: com.mplayer.pro.core.utils.SessionManager.getUrl() ?: ""
    val user = sourceServer?.username?.takeIf { it.isNotBlank() }
        ?: com.mplayer.pro.core.utils.SessionManager.getUser() ?: ""
    val pass = sourceServer?.password?.takeIf { it.isNotBlank() }
        ?: com.mplayer.pro.core.utils.SessionManager.getPass() ?: ""
    val builtUrl = if (episodeStreamIdInt > 0 && baseUrl.isNotBlank()) {
        "$baseUrl/series/$user/$pass/$episodeStreamIdInt.$extension"
    } else null

    val resolvedStreamUrl = ep.direct_source?.takeIf { it.isNotBlank() } ?: builtUrl

    return item.copy(
        id = if (ep.id != null) "${playerEpisodeId}_${ep.id}" else playerEpisodeId,
        title = "S$seasonNumber:E$episodeNumber $episodeTitle",
        posterUrl = ep.info?.movie_image ?: item.posterUrl,
        backdropUrl = item.backdropUrl ?: ep.info?.movie_image,
        description = ep.info?.plot ?: item.description,
        rating = ep.info?.rating ?: item.rating,
        streamUrl = resolvedStreamUrl
    )
}

// ============================================================
// WRAPPER — DetailsScreen (chamado pela navegação MainActivity)
// ============================================================
@Composable
fun DetailsScreen(
    item: ContentItem,
    onPlayClick: (ContentItem, Long, String?) -> Unit,
    onTrailerClick: (String, String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit = {},
    onSourceSelect: (String, ContentType) -> Unit = { _, _ -> },
    onSimilarSelect: (ContentItem) -> Unit = {}
) {
    val viewModel: DetailsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()

    val realItem by viewModel.item.collectAsState()
    val cast by viewModel.cast.collectAsState()
    val similar by viewModel.similar.collectAsState()
    val categoryRecs by viewModel.categoryRecommendations.collectAsState()
    val seasons by viewModel.seasons.collectAsState()
    val episodesMap by viewModel.episodesMap.collectAsState()
    val tmdbEpisodesBySeason by viewModel.tmdbEpisodesBySeason.collectAsState()
    val selectedSeasonIndex by viewModel.selectedSeasonIndex.collectAsState()
    val titleLogoUrl by viewModel.titleLogoUrl.collectAsState()
    val trailerVideoId by viewModel.trailerVideoId.collectAsState()
    val platformBadge by viewModel.platformBadge.collectAsState()
    val savedHistory by viewModel.savedHistory.collectAsState()
    val episodesHistory by viewModel.episodesHistory.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val sourceServer by viewModel.sourceServer.collectAsState()
    val isFavorite by viewModel.isFavorite.collectAsState()
    val availableServers by viewModel.availableServers.collectAsState()
    val userFeedback by viewModel.userFeedback.collectAsState()
    val richMetadata by viewModel.richMetadata.collectAsState()
    val collectionName by viewModel.collectionName.collectAsState()
    val collectionItems by viewModel.collectionItems.collectAsState()
    val selectedActor by viewModel.selectedActor.collectAsState()
    val selectedActorDetail by viewModel.selectedActorDetail.collectAsState()
    val selectedActorWorks by viewModel.selectedActorWorks.collectAsState()
    val isLoadingActorWorks by viewModel.isLoadingActorWorks.collectAsState()
    val selectedGenre by viewModel.selectedGenre.collectAsState()
    val genreCatalogItems by viewModel.genreCatalogItems.collectAsState()
    val isLoadingGenreItems by viewModel.isLoadingGenreItems.collectAsState()
    val extraVideos by viewModel.extraVideos.collectAsState()
    val isWatchlist by viewModel.isWatchlist.collectAsState()

    // MS-IDENTITY séries: wrapper (método pequeno) seta o holder antes de compor o
    // Content — mantém o corpo de DetailsScreenContent no layout do baseline.
    LaunchedEffect(item.id) {
        viewModel.load(item.id, item.type.name)
    }
    LaunchedEffect(sourceServer) {
        MsSeriesSourceHolder.sourceServer = sourceServer
    }

    BackHandler { onBackClick() }

    val displayItem = realItem ?: item

    if (isLoading && realItem == null) {
        Box(Modifier.fillMaxSize().background(Color(0xFF050505)), contentAlignment = Alignment.Center) {
            Text("Carregando detalhes...", color = Color.White.copy(alpha = 0.6f), fontSize = 16.sp)
        }
        return
    }

    DetailsScreenContent(
        item = displayItem,
        castList = cast,
        similarItems = similar,
        categoryRecs = categoryRecs,
        seasons = seasons,
        episodesMap = episodesMap,
        tmdbEpisodesBySeason = tmdbEpisodesBySeason,
        selectedSeasonIndex = selectedSeasonIndex,
        onSeasonSelect = viewModel::selectSeason,
        trailerVideoId = trailerVideoId,
        platformLogoUrl = platformBadge?.second ?: displayItem.platformLogo,
        platformName = platformBadge?.first,
        savedHistory = savedHistory,
        episodesHistory = episodesHistory,
        titleLogoUrl = titleLogoUrl,
        isFavorite = isFavorite,
        onFavoriteToggle = viewModel::toggleFavorite,
        error = error,
        onPlayClick = onPlayClick,
        onTrailerClick = onTrailerClick,
        onBackClick = onBackClick,
        onSourceSelect = onSourceSelect,
        onSimilarSelect = onSimilarSelect,
        availableServers = availableServers,
        onServerSelect = viewModel::selectServer,
        userFeedback = userFeedback,
        onSaveFeedback = viewModel::saveUserFeedback,
        richMetadata = richMetadata,
        collectionName = collectionName,
        collectionItems = collectionItems,
        selectedActor = selectedActor,
        selectedActorDetail = selectedActorDetail,
        selectedActorWorks = selectedActorWorks,
        isLoadingActorWorks = isLoadingActorWorks,
        onActorClick = viewModel::openActorModal,
        onDismissActor = viewModel::closeActorModal,
        selectedGenre = selectedGenre,
        genreCatalogItems = genreCatalogItems,
        isLoadingGenreItems = isLoadingGenreItems,
        onGenreClick = viewModel::openGenreModal,
        onDismissGenre = viewModel::closeGenreModal,
        onClearPlaybackHistory = viewModel::clearPlaybackHistory,
        onToggleEpisodeWatched = viewModel::toggleEpisodeWatched,
        onMarkSeasonWatched = viewModel::markSeasonWatched,
        extraVideos = extraVideos,
        isWatchlist = isWatchlist,
        onWatchlistToggle = viewModel::toggleWatchlist,
    )
}

// ============================================================
// FOCUS STATE — para overlay flutuante (equiv. createPortal Web)
// Guarda posição e tamanho do card focado para cálculo dinâmico.
// ============================================================
private data class FocusState(
    val type: FocusType,
    val imageUrl: String?,
    val title: String,
    val kicker: String?,
    val meta: String,
    val description: String?,
    val tags: List<String>,
    val itemIndex: Int = 0,
    val cardPosition: IntOffset = IntOffset.Zero,
    val cardSize: IntOffset = IntOffset.Zero,
    val progress: ProgressView? = null
)

private enum class FocusType { EPISODE, RECOMMENDATION, CAST }

private data class SourceOption(
    val id: String,
    val label: String,
    val description: String,
    val current: Boolean,
    val type: ContentType
)

private data class ProgressView(
    val progress: Int,
    val stoppedAt: String,
    val remaining: String
)

// ============================================================
// DETAILS SCREEN CONTENT — Layout fiel ao Web
// ============================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DetailsScreenContent(
    item: ContentItem,
    castList: List<TmdbCast> = emptyList(),
    similarItems: List<ContentItem> = emptyList(),
    categoryRecs: List<ContentItem> = emptyList(),
    seasons: List<XtreamSeason> = emptyList(),
    episodesMap: Map<String, List<XtreamEpisode>> = emptyMap(),
    tmdbEpisodesBySeason: Map<String, Map<Int, TmdbEpisodeDetail>> = emptyMap(),
    selectedSeasonIndex: Int = 0,
    onSeasonSelect: (Int) -> Unit = {},
    trailerVideoId: String? = null,
    platformLogoUrl: String? = null,
    platformName: String? = null,
    savedHistory: HistoryEntity? = null,
    episodesHistory: Map<String, HistoryEntity> = emptyMap(),
    titleLogoUrl: String? = null,
    isFavorite: Boolean = false,
    onFavoriteToggle: () -> Unit = {},
    error: String? = null,
    onPlayClick: (ContentItem, Long, String?) -> Unit,
    onTrailerClick: (String, String) -> Unit = { _, _ -> },
    onBackClick: () -> Unit = {},
    onSourceSelect: (String, ContentType) -> Unit = { _, _ -> },
    onSimilarSelect: (ContentItem) -> Unit = {},
    onPlayEnginesClick: () -> Unit = {},
    onSourcesClick: () -> Unit = {},
    availableServers: List<DetailsViewModel.ServerOptionItem> = emptyList(),
    onServerSelect: (Int) -> Unit = {},
    userFeedback: DetailsViewModel.UserFeedbackState = DetailsViewModel.UserFeedbackState(),
    onSaveFeedback: (String, List<String>, String) -> Unit = { _, _, _ -> },
    richMetadata: com.mplayer.pro.network.repository.TmdbRichMetadata? = null,
    collectionName: String? = null,
    collectionItems: List<ContentItem> = emptyList(),
    selectedActor: TmdbCast? = null,
    selectedActorDetail: TmdbPersonDetail? = null,
    selectedActorWorks: List<DetailsViewModel.ActorCreditItem> = emptyList(),
    isLoadingActorWorks: Boolean = false,
    onActorClick: (TmdbCast) -> Unit = {},
    onDismissActor: () -> Unit = {},
    selectedGenre: String? = null,
    genreCatalogItems: List<ContentItem> = emptyList(),
    isLoadingGenreItems: Boolean = false,
    onGenreClick: (String) -> Unit = {},
    onDismissGenre: () -> Unit = {},
    onClearPlaybackHistory: (String) -> Unit = {},
    onToggleEpisodeWatched: (String, String, String?, Boolean) -> Unit = { _, _, _, _ -> },
    onMarkSeasonWatched: (List<Triple<String, String, String?>>, Boolean) -> Unit = { _, _ -> },
    extraVideos: List<com.mplayer.pro.network.api.TmdbVideo> = emptyList(),
    isWatchlist: Boolean = false,
    onWatchlistToggle: () -> Unit = {}
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.roundToPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.roundToPx() }

    val isSeries = item.type == ContentType.SERIES
    // Prateleira ativa (fiel ao Web activeShelf)
    var currentShelf by remember(isSeries) { mutableStateOf(if (isSeries) ShelfKind.Episodes else ShelfKind.Recommendations) }

    var showPlayerSelector by remember { mutableStateOf(false) }
    var showSourcesSelector by remember { mutableStateOf(false) }
    var showFeedbackDialog by remember { mutableStateOf(false) }
    var showTechnicalSheet by remember { mutableStateOf(false) }
    var showExtrasDialog by remember { mutableStateOf(false) }
    var isPreviewMuted by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val actionScrollState = rememberScrollState()

    val sourceOptions = remember(item) {
        buildList {
            add(
                SourceOption(
                    id = item.id,
                    label = if (item.type == ContentType.SERIES) "Servidor atual da série" else "Fonte atual do filme",
                    description = item.title ?: "Conteúdo atual",
                    current = true,
                    type = item.type
                )
            )
            item.variants
                .filter { it.id.isNotBlank() && it.id != item.id }
                .forEachIndexed { index, source ->
                    add(
                        SourceOption(
                            id = source.id,
                            label = source.title.takeIf { it.isNotBlank() } ?: "Fonte ${index + 2}",
                            description = source.title.takeIf { it.isNotBlank() } ?: "Fonte disponível no painel",
                            current = false,
                            type = item.type
                        )
                    )
                }
        }
    }

    // Fiel ao Web: temporadas podem vir de `seasons` OU das chaves de `episodesMap`.
    // Se a API não trouxer a lista de temporadas, montamos abas a partir das chaves reais.
    val episodeSeasonKeys = episodesMap.keys.sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
    val availableSeasonTabs = if (seasons.isNotEmpty()) {
        seasons
    } else {
        episodeSeasonKeys.map { seasonKey ->
            XtreamSeason(
                air_date = null,
                episode_count = episodesMap[seasonKey]?.size,
                id = seasonKey.toIntOrNull(),
                name = "Temporada $seasonKey",
                overview = null,
                season_number = seasonKey.toIntOrNull(),
                vote_average = null,
                cover = null,
                cover_big = null
            )
        }
    }
    val currentSeasonKey = availableSeasonTabs.getOrNull(selectedSeasonIndex)?.season_number?.toString()
        ?: episodeSeasonKeys.getOrNull(selectedSeasonIndex)
        ?: episodeSeasonKeys.firstOrNull()
        ?: "1"
    val selectedEpisodes = episodesMap[currentSeasonKey] ?: emptyList()

    val activeEpisodeResume = remember(episodesHistory, item.id, selectedEpisodes) {
        if (episodesHistory.isEmpty() || item.type != ContentType.SERIES) null
        else {
            val numStreamId = item.id.substringAfterLast("_")
            val match = episodesHistory.values
                .filter { hist ->
                    hist.id.startsWith("${item.id}-ep-") ||
                    (numStreamId.isNotBlank() && (hist.id.contains("_${numStreamId}-ep-") || hist.id.startsWith("series_${numStreamId}-ep-")))
                }
                .maxByOrNull { it.lastPlayed }
            if (match == null) null
            else {
                val suffix = match.id.substringAfter("-ep-").substringBefore("_")
                val parts = suffix.split("-")
                val season = parts.getOrNull(0)?.toIntOrNull() ?: 1
                val episode = parts.getOrNull(1)?.toIntOrNull() ?: 1
                val ep = selectedEpisodes.find { (it.episode_num ?: 0) == episode && (it.season ?: 0) == season }
                Triple(match, season, ep)
            }
        }
    }

    val epHelper = remember(tmdbEpisodesBySeason, currentSeasonKey, selectedSeasonIndex, item, episodesHistory) {
        EpisodeUiHelper(tmdbEpisodesBySeason, currentSeasonKey, selectedSeasonIndex, item, episodesHistory)
    }

    val hasEpisodes = isSeries && selectedEpisodes.isNotEmpty()
    val hasSeasons = isSeries && availableSeasonTabs.isNotEmpty()
    val recommendations = if (categoryRecs.isNotEmpty()) categoryRecs else similarItems
    val hasRecs = recommendations.isNotEmpty()
    val hasCast = castList.isNotEmpty()

    val isTmdbOnly = when {
        isSeries -> !hasEpisodes
        else -> item.streamUrl.isNullOrBlank()
    }

    val defaultShelf = when {
        hasEpisodes -> ShelfKind.Episodes
        collectionItems.size > 1 -> ShelfKind.Collection
        hasRecs -> ShelfKind.Recommendations
        else -> ShelfKind.Cast
    }
    val activeShelf = when (currentShelf) {
        ShelfKind.Episodes -> if (hasEpisodes) ShelfKind.Episodes else defaultShelf
        ShelfKind.Collection -> if (collectionItems.size > 1) ShelfKind.Collection else defaultShelf
        ShelfKind.Recommendations -> if (hasRecs) ShelfKind.Recommendations else defaultShelf
        ShelfKind.Cast -> if (hasCast) ShelfKind.Cast else defaultShelf
    }

    // Prateleiras visíveis de forma contínua no LazyColumn para navegação D-Pad natural
    val showEpisodes = hasEpisodes
    val showCollection = collectionItems.size > 1
    val showRecs = hasRecs
    val showCast = hasCast

    val primaryActionFocusRequester = remember { FocusRequester() }
    val restartActionFocusRequester = remember { FocusRequester() }
    val trailerActionFocusRequester = remember { FocusRequester() }
    val playerActionFocusRequester = remember { FocusRequester() }
    val sourcesActionFocusRequester = remember { FocusRequester() }
    val favoriteActionFocusRequester = remember { FocusRequester() }
    val watchlistActionFocusRequester = remember { FocusRequester() }
    val rateActionFocusRequester = remember { FocusRequester() }
    val sheetActionFocusRequester = remember { FocusRequester() }
    val extrasActionFocusRequester = remember { FocusRequester() }
    val previewMuteFocusRequester = remember { FocusRequester() }
    val seasonRowFocus = remember { FocusRequester() }
    val episodeRowFocus = remember { FocusRequester() }
    val collectionRowFocus = remember { FocusRequester() }
    val recRowFocus = remember { FocusRequester() }
    val castRowFocus = remember { FocusRequester() }

    val currentTargetEpisode = remember(isSeries, activeEpisodeResume, selectedEpisodes) {
        if (isSeries) activeEpisodeResume?.third ?: selectedEpisodes.firstOrNull() else null
    }
    val currentTargetItem = remember(item, currentTargetEpisode) {
        if (isSeries && currentTargetEpisode != null) epHelper.buildEpisodePlaybackItem(currentTargetEpisode, 0) else item
    }

    val qualityOptions = remember(item.id, currentTargetEpisode?.id, currentTargetItem.streamUrl, item.variants) {
        resolveQualityOptions(currentTargetItem)
    }
    val defaultQualityIndex = remember(qualityOptions) { calculateDefaultQualityIndex(qualityOptions) }
    var userSelectedVariantId by remember(item.id, currentTargetEpisode?.id) { mutableStateOf<String?>(null) }
    val selectedQualityIndex = remember(qualityOptions, userSelectedVariantId, defaultQualityIndex) {
        if (userSelectedVariantId != null) {
            val found = qualityOptions.indexOfFirst { it.id == userSelectedVariantId }
            if (found >= 0) found else defaultQualityIndex
        } else {
            defaultQualityIndex
        }
    }
    val activeVariant = qualityOptions.getOrNull(selectedQualityIndex)
    val qualityFocusRequesters = remember(qualityOptions.size) { List(qualityOptions.size) { FocusRequester() } }
    var isPrimaryFocused by remember { mutableStateOf(false) }
    var isSelectorFocused by remember { mutableStateOf(false) }

    val initialFocusRequester = remember(isTmdbOnly, trailerVideoId) {
        when {
            !isTmdbOnly -> primaryActionFocusRequester
            !trailerVideoId.isNullOrBlank() -> trailerActionFocusRequester
            else -> favoriteActionFocusRequester
        }
    }
    var lastFocusedActionRequester by remember { mutableStateOf(initialFocusRequester) }
    val actionRowFocusTarget = lastFocusedActionRequester

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(200)
        runCatching { initialFocusRequester.requestFocus() }
    }

    LaunchedEffect(item.id) {
        kotlinx.coroutines.delay(250)
        runCatching { initialFocusRequester.requestFocus() }
    }

    fun requestShelf(kind: ShelfKind): Boolean {
        val canOpen = when (kind) {
            ShelfKind.Episodes -> hasEpisodes
            ShelfKind.Collection -> showCollection
            ShelfKind.Recommendations -> hasRecs
            ShelfKind.Cast -> hasCast
        }
        if (!canOpen) return false
        currentShelf = kind
        return true
    }

    val firstPreviewEpisode = currentTargetEpisode ?: selectedEpisodes.firstOrNull()
    val contentPreviewUrl = when {
        item.type == ContentType.MOVIE && !item.streamUrl.isNullOrBlank() -> item.streamUrl
        isSeries && firstPreviewEpisode != null -> epHelper.buildEpisodePlaybackItem(firstPreviewEpisode, 0).streamUrl
        else -> null
    }
    val initialPreviewSeekMs = if (isSeries) activeEpisodeResume?.first?.position ?: 0L else savedHistory?.position ?: 0L

    val finalPreviewVideoUrl = contentPreviewUrl?.takeIf { it.isNotBlank() }
    val finalTrailerVideoId = if (finalPreviewVideoUrl == null) trailerVideoId else null

    val sharedExoPlayer = remember(finalPreviewVideoUrl) {
        if (!finalPreviewVideoUrl.isNullOrBlank()) {
            val userAgent = "IPTVSmarters/1.0.0"
            val dataSourceFactory = androidx.media3.datasource.DefaultHttpDataSource.Factory()
                .setUserAgent(userAgent)
                .setConnectTimeoutMs(15_000)
                .setReadTimeoutMs(30_000)
                .setAllowCrossProtocolRedirects(true)
            val loadControl = androidx.media3.exoplayer.DefaultLoadControl.Builder()
                .setBufferDurationsMs(2_500, 8_000, 1_000, 2_000)
                .setPrioritizeTimeOverSizeThresholds(true)
                .build()
            androidx.media3.exoplayer.ExoPlayer.Builder(context)
                .setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(context).setDataSourceFactory(dataSourceFactory))
                .setLoadControl(loadControl)
                .build().apply {
                    repeatMode = androidx.media3.common.Player.REPEAT_MODE_OFF
                    volume = 1f
                    playWhenReady = true
                    setMediaItem(androidx.media3.common.MediaItem.fromUri(finalPreviewVideoUrl))
                    if (initialPreviewSeekMs > 0L) {
                        seekTo(initialPreviewSeekMs)
                    }
                    prepare()
                }
        } else null
    }

    DisposableEffect(sharedExoPlayer) {
        onDispose {
            sharedExoPlayer?.release()
        }
    }

    var livePreviewPosMs by remember(sharedExoPlayer) {
        mutableLongStateOf(initialPreviewSeekMs)
    }

    LaunchedEffect(sharedExoPlayer) {
        if (sharedExoPlayer != null) {
            while (true) {
                val pos = sharedExoPlayer.currentPosition
                if (pos > 0L) {
                    livePreviewPosMs = pos
                }
                kotlinx.coroutines.delay(500L)
            }
        }
    }

    // Sincroniza suavemente a mídia do sharedExoPlayer apenas quando o usuário trocar explicitamente a qualidade (não sobrescreve episódio retomado)
    LaunchedEffect(userSelectedVariantId) {
        val newUrl = activeVariant?.streamUrl
        if (userSelectedVariantId != null && !isSeries && sharedExoPlayer != null && !newUrl.isNullOrBlank()) {
            val currentMediaUri = sharedExoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
            if (currentMediaUri != newUrl) {
                val currentPos = sharedExoPlayer.currentPosition
                sharedExoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(newUrl))
                if (currentPos > 0) {
                    sharedExoPlayer.seekTo(currentPos)
                }
                sharedExoPlayer.playWhenReady = true
                sharedExoPlayer.prepare()
                sharedExoPlayer.play()
            }
        }
    }

    var isFullscreenVideo by remember { mutableStateOf(false) }

    // RESTAURAÇÃO DE FOCO GARANTIDA AO SAIR DE TELA CHEIA:
    LaunchedEffect(isFullscreenVideo) {
        if (!isFullscreenVideo) {
            // Quando a camada FullscreenVideoLayer for descartada, restaura o foco no botão primário de ação (TELA CHEIA)
            kotlinx.coroutines.delay(50)
            runCatching { primaryActionFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = isFullscreenVideo) {
        sharedExoPlayer?.volume = 1f
        isFullscreenVideo = false
        runCatching { primaryActionFocusRequester.requestFocus() }
    }

    // ══════════════════════════════════════════════════════════
    // FOCUS OVERLAY STATE — gerenciado no nível raiz (equiv. createPortal Web)
    // ══════════════════════════════════════════════════════════
    var focusState by remember { mutableStateOf<FocusState?>(null) }

    // ══════════════════════════════════════════════════════════
    // POP-UP INTELIGENTE DE RETOMADA (CONTINUAR ASSISTINDO)
    // ══════════════════════════════════════════════════════════
    val contentKey = remember(item.id, item.title) {
        val cleanTitle = item.title?.trim()
        if (!cleanTitle.isNullOrBlank() && cleanTitle != "Carregando...") cleanTitle else item.id
    }
    var showResumeDialog by remember { mutableStateOf(false) }
    var resumeDialogShownOnce by remember(contentKey) { mutableStateOf(false) }

    // Identifica se há histórico válido (posição > 15s e menos de 95% do total concluído)
    val hasValidHistory = remember(savedHistory, activeEpisodeResume) {
        val targetHist = if (isSeries) activeEpisodeResume?.first ?: savedHistory else savedHistory
        if (targetHist != null && targetHist.position > 15_000L) {
            if (targetHist.duration > 0L) {
                (targetHist.position.toFloat() / targetHist.duration.toFloat()) < 0.99f
            } else true
        } else false
    }

    LaunchedEffect(hasValidHistory, resumeDialogShownOnce) {
        if (hasValidHistory && !resumeDialogShownOnce && !isFullscreenVideo) {
            resumeDialogShownOnce = true
            showResumeDialog = true
        }
    }

    val playArgs = remember { mutableStateOf<Triple<ContentItem, Long, String?>?>(null) }
    var triggerTransition by remember { mutableStateOf(false) }
    var transitionStartRect by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }

    fun triggerPlayWithTransition(targetItem: ContentItem, position: Long, engine: String?) {
        playArgs.value = Triple(targetItem, position, engine)
        val activeCardPos = focusState?.cardPosition
        val activeCardSize = focusState?.cardSize
        if (activeCardPos != null && activeCardSize != null) {
            transitionStartRect = androidx.compose.ui.geometry.Rect(
                activeCardPos.x.toFloat(),
                activeCardPos.y.toFloat(),
                (activeCardPos.x + activeCardSize.x).toFloat(),
                (activeCardPos.y + activeCardSize.y).toFloat()
            )
        } else {
            transitionStartRect = androidx.compose.ui.geometry.Rect(
                (screenWidthPx / 2 - 100).toFloat(),
                (screenHeightPx / 2 - 100).toFloat(),
                (screenWidthPx / 2 + 100).toFloat(),
                (screenHeightPx / 2 + 100).toFloat()
            )
        }
        triggerTransition = true
    }

    LaunchedEffect(triggerTransition) {
        if (triggerTransition) {
            kotlinx.coroutines.delay(400)
            playArgs.value?.let { (item, pos, engine) ->
                onPlayClick(item, pos, engine)
            }
            triggerTransition = false
            playArgs.value = null
        }
    }

    // ── BACKDROP + GRADIENTE CINEMATOGRÁFICO (Etapa 8) ──
    Box(Modifier.fillMaxSize().background(Color(0xFF07090E))) {

        if (item.backdropUrl?.isNotBlank() == true) {
            MaxxImage(
                modelPath = item.backdropUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize().alpha(0.72f),
                contentScale = ContentScale.Crop,
                isBackdrop = true
            )
        }

        // 1. Gradiente horizontal: contraste garantido na coluna esquerda de texto
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFF07090E).copy(alpha = 0.94f),
                            Color(0xFF07090E).copy(alpha = 0.82f),
                            Color(0xFF07090E).copy(alpha = 0.40f),
                            Color(0xFF07090E).copy(alpha = 0.15f)
                        ),
                        startX = 0f, endX = 1400f
                    )
                )
        )

        // 2. Gradiente vertical suave
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF07090E).copy(alpha = 0.50f),
                            Color.Transparent,
                            Color(0xFF07090E).copy(alpha = 0.85f),
                            Color(0xFF07090E)
                        ),
                        startY = 0f, endY = 2200f
                    )
                )
        )

        // ── ESTRUTURA GERAL: REGIÃO SUPERIOR FIXA + REGIÃO INFERIOR ROLÁVEL ──
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 40.dp, end = 40.dp, top = 32.dp, bottom = 16.dp)
        ) {
            // ══════════════════════════════════════════════════════════
            // REGIÃO SUPERIOR — FIXA E ORGANIZADA (NÃO ROLA)
            // ══════════════════════════════════════════════════════════
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // ── HERO ROW: Informações à esquerda + Janela de Prévia à direita ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    // INFO LEFT (flex 1.15)
                    Column(
                        modifier = Modifier
                            .weight(1.15f)
                            .padding(end = 24.dp)
                    ) {
                        // Logo TMDB ou título em texto
                        if (!titleLogoUrl.isNullOrBlank()) {
                            MaxxImage(
                                modelPath = titleLogoUrl,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .height(115.dp)
                                    .fillMaxWidth(0.75f),
                                contentScale = ContentScale.Fit,
                                isLogo = true
                            )
                        } else {
                            val titleText = item.title?.uppercase().orEmpty()
                            if (titleText.isNotBlank()) {
                                Text(
                                    text = titleText,
                                    color = Color.White,
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 44.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // InfoBar (ratingBadge azul + ano + classificação + duração + logo plataforma + pílulas técnicas)
                        DetailsMetadataInfoBar(
                            item = item,
                            ratingText = ratingFor(item),
                            platformLogoUrl = platformLogoUrl,
                            platformName = platformName,
                            ageRating = richMetadata?.ageRating,
                            runtimeText = richMetadata?.runtimeText
                        )

                        Spacer(Modifier.height(12.dp))

                        // Sinopse (3 linhas com excelente contraste)
                        Text(
                            text = item.description?.takeIf { it.isNotBlank() } ?: "Nenhuma sinopse disponível.",
                            color = Color.White.copy(alpha = 0.82f),
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth(0.92f)
                        )
                    }

                    // INFO RIGHT (flex 0.85) → PREVIEW fixo à direita (16:9)
                    if (!isFullscreenVideo) {
                        Box(
                            modifier = Modifier
                                .weight(0.85f)
                                .clickable {
                                    if (sharedExoPlayer != null) {
                                        sharedExoPlayer.volume = 1f
                                        if (!sharedExoPlayer.isPlaying) sharedExoPlayer.play()
                                        isFullscreenVideo = true
                                    }
                                },
                            contentAlignment = Alignment.TopCenter
                        ) {
                            PreviewPanel(
                                trailerVideoId = finalTrailerVideoId,
                                contentPreviewUrl = finalPreviewVideoUrl,
                                backdropUrl = item.backdropUrl,
                                posterUrl = item.posterUrl,
                                playerOverride = sharedExoPlayer,
                                isDetached = isFullscreenVideo,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(0.85f))
                    }
                }

                Spacer(Modifier.height(14.dp))

                // ── Action Row e Seletor Flutuante (Largura Plena, 100% visível, sem corte) ──
                val downShelfTarget: Triple<ShelfKind, FocusRequester, Int>? = when {
                    showEpisodes && hasSeasons -> Triple(ShelfKind.Episodes, seasonRowFocus, 0)
                    showEpisodes -> Triple(ShelfKind.Episodes, episodeRowFocus, 1)
                    showCollection -> Triple(ShelfKind.Collection, collectionRowFocus, 0)
                    showRecs -> Triple(ShelfKind.Recommendations, recRowFocus, 0)
                    showCast -> Triple(ShelfKind.Cast, castRowFocus, 0)
                    else -> null
                }

                Box(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Seletor Flutuante de Qualidade e Idioma como SOBREPOSIÇÃO REAL
                    val isSelectorVisible = (isPrimaryFocused || isSelectorFocused) && qualityOptions.isNotEmpty()
                    if (isSelectorVisible) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    // Retorna dimensão ZERO para o pai, não empurrando os elementos adjacentes
                                    layout(0, 0) {
                                        placeable.placeRelative(0, (-114).dp.roundToPx())
                                    }
                                }
                                .zIndex(30f)
                        ) {
                            FloatingQualityLanguageSelector(
                                options = qualityOptions,
                                selectedIndex = selectedQualityIndex,
                                onSelectIndex = { idx ->
                                    val chosen = qualityOptions.getOrNull(idx)
                                    if (chosen != null) {
                                        userSelectedVariantId = chosen.id
                                        val newUrl = chosen.streamUrl
                                        if (sharedExoPlayer != null && !newUrl.isNullOrBlank()) {
                                            val currentMediaUri = sharedExoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
                                            if (currentMediaUri != newUrl) {
                                                val currentPos = sharedExoPlayer.currentPosition
                                                sharedExoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(newUrl))
                                                if (currentPos > 0) {
                                                    sharedExoPlayer.seekTo(currentPos)
                                                }
                                                sharedExoPlayer.prepare()
                                            }
                                            sharedExoPlayer.volume = 1f
                                            if (!sharedExoPlayer.isPlaying) {
                                                sharedExoPlayer.play()
                                            }
                                            isFullscreenVideo = true
                                        } else {
                                            val resumePos = if (isSeries) activeEpisodeResume?.first?.position ?: 0L else savedHistory?.position ?: 0L
                                            val effectiveItem = currentTargetItem.copy(streamUrl = chosen.streamUrl)
                                            triggerPlayWithTransition(effectiveItem, resumePos, null)
                                        }
                                    }
                                },
                                variantFocusRequesters = qualityFocusRequesters,
                                primaryActionFocusRequester = primaryActionFocusRequester,
                                onFocusChanged = { isSelectorFocused = it }
                            )
                        }
                    }

                    val primaryButtonFocusModifier = Modifier
                        .focusRequester(primaryActionFocusRequester)
                        .onFocusChanged {
                            isPrimaryFocused = it.isFocused
                            if (it.isFocused) {
                                lastFocusedActionRequester = primaryActionFocusRequester
                                focusState = null
                            }
                        }
                        .focusProperties {
                            if (isSelectorVisible) {
                                up = qualityFocusRequesters.getOrNull(selectedQualityIndex)
                                    ?: qualityFocusRequesters.firstOrNull()
                                    ?: FocusRequester.Default
                            }
                        }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onPreviewKeyEvent { event ->
                                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                    val target = downShelfTarget
                                    if (target != null) {
                                        requestShelf(target.first)
                                        coroutineScope.launch {
                                            if (listState.firstVisibleItemIndex != target.third) {
                                                runCatching { listState.animateScrollToItem(target.third) }
                                                kotlinx.coroutines.delay(70)
                                            }
                                            if (runCatching { target.second.requestFocus() }.isFailure) {
                                                runCatching { listState.animateScrollToItem(target.third) }
                                                kotlinx.coroutines.delay(80)
                                                runCatching { target.second.requestFocus() }
                                            }
                                        }
                                        true
                                    } else false
                                } else false
                            },
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val isResumeMode = !isTmdbOnly && (savedHistory != null || activeEpisodeResume != null)
                        val resumePos = if (isSeries) activeEpisodeResume?.first?.position ?: 0L else savedHistory?.position ?: 0L
                        val currentTargetUrl = if (isSeries) {
                            currentTargetItem.streamUrl ?: activeVariant?.streamUrl
                        } else {
                            activeVariant?.streamUrl ?: currentTargetItem.streamUrl
                        }
                        val currentEffectiveItem = if (!currentTargetUrl.isNullOrBlank()) {
                            currentTargetItem.copy(streamUrl = currentTargetUrl)
                        } else currentTargetItem

                        // 1. BOTÃO PRINCIPAL FIXO À ESQUERDA (CONTINUAR / TELA CHEIA / INDISPONÍVEL)
                        if (isTmdbOnly) {
                            DetailActionButton(
                                text = "INDISPONÍVEL",
                                icon = Icons.Default.PlayArrow,
                                isContinue = false,
                                isDisabled = true,
                                onClick = {},
                                modifier = primaryButtonFocusModifier
                            )
                        } else {
                            val primaryBadges = remember(activeVariant) {
                                if (activeVariant != null) {
                                    val list = mutableListOf<String>()
                                    if (activeVariant.mainLabel.isNotBlank()) {
                                        list.add(activeVariant.mainLabel.uppercase())
                                    }
                                    if (activeVariant.audioLabel.isNotBlank()) {
                                        val audioFormatted = when (activeVariant.audioLabel.uppercase()) {
                                            "DUB" -> "DUBLADO"
                                            "LEG" -> "LEGENDADO"
                                            "DUAL" -> "DUAL"
                                            else -> activeVariant.audioLabel.uppercase()
                                        }
                                        list.add(audioFormatted)
                                    }
                                    list
                                } else emptyList()
                            }

                            val displayResumePos = if (sharedExoPlayer != null && livePreviewPosMs > 0L) {
                                livePreviewPosMs
                            } else {
                                resumePos
                            }
                            val resumeSubtitle = if (isResumeMode && displayResumePos > 0L) {
                                val secs = (displayResumePos / 1000).toInt()
                                val m = (secs % 3600) / 60
                                val s = secs % 60
                                val h = secs / 3600
                                val timeFmt = if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
                                else "$m:${s.toString().padStart(2, '0')}"
                                "Continuar de $timeFmt"
                            } else null

                            val buttonText = if (isResumeMode) "CONTINUAR" else "TELA CHEIA"

                            DetailActionButton(
                                text = buttonText,
                                subtitle = resumeSubtitle,
                                icon = Icons.Default.PlayArrow,
                                isContinue = isResumeMode,
                                isDisabled = false,
                                badges = primaryBadges,
                                onClick = {
                                    if (sharedExoPlayer != null) {
                                        val currentMediaUri = sharedExoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
                                        if (!currentTargetUrl.isNullOrBlank() && currentMediaUri != currentTargetUrl) {
                                            sharedExoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(currentTargetUrl))
                                            if (resumePos > 0L) {
                                                sharedExoPlayer.seekTo(resumePos)
                                            }
                                            sharedExoPlayer.prepare()
                                        } else if (resumePos > 0L && kotlin.math.abs(sharedExoPlayer.currentPosition - resumePos) > 5_000L && sharedExoPlayer.currentPosition < resumePos) {
                                            sharedExoPlayer.seekTo(resumePos)
                                        }
                                        sharedExoPlayer.volume = 1f
                                        sharedExoPlayer.playWhenReady = true
                                        if (sharedExoPlayer.playbackState == androidx.media3.common.Player.STATE_IDLE) {
                                            sharedExoPlayer.prepare()
                                        }
                                        if (!sharedExoPlayer.isPlaying) {
                                            sharedExoPlayer.play()
                                        }
                                        isFullscreenVideo = true
                                    } else {
                                        triggerPlayWithTransition(currentEffectiveItem, resumePos, null)
                                    }
                                },
                                modifier = primaryButtonFocusModifier
                            )
                        }

                        // 2. CARROSSEL ROLÁVEL COM OS DEMAIS BOTÕES À DIREITA
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .horizontalScroll(actionScrollState),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isResumeMode) {
                                DetailActionButton(
                                    text = "REINICIAR",
                                    icon = Icons.Default.Refresh,
                                    isContinue = false,
                                    isDisabled = false,
                                    onClick = {
                                        if (isSeries && activeEpisodeResume != null) {
                                            onToggleEpisodeWatched(
                                                activeEpisodeResume.first.id,
                                                currentEffectiveItem.title ?: item.title,
                                                currentEffectiveItem.posterUrl,
                                                false
                                            )
                                        } else {
                                            onClearPlaybackHistory(item.id)
                                        }

                                        if (sharedExoPlayer != null) {
                                            if (!currentTargetUrl.isNullOrBlank()) {
                                                val currentMediaUri = sharedExoPlayer.currentMediaItem?.localConfiguration?.uri?.toString()
                                                if (currentMediaUri != currentTargetUrl) {
                                                    sharedExoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(currentTargetUrl))
                                                    sharedExoPlayer.prepare()
                                                }
                                            }
                                            sharedExoPlayer.seekTo(0L)
                                            sharedExoPlayer.volume = 1f
                                            sharedExoPlayer.playWhenReady = true
                                            sharedExoPlayer.play()
                                            isFullscreenVideo = true
                                        } else {
                                            triggerPlayWithTransition(currentEffectiveItem, 0L, null)
                                        }
                                    },
                                    modifier = Modifier
                                        .focusRequester(restartActionFocusRequester)
                                        .onFocusChanged {
                                            if (it.isFocused) {
                                                lastFocusedActionRequester = restartActionFocusRequester
                                                focusState = null
                                            }
                                        }
                                )
                            }

                        if (!trailerVideoId.isNullOrBlank()) {
                            DetailActionButton(
                                text = "TRAILER",
                                icon = Icons.Default.PlayCircle,
                                isContinue = false,
                                isDisabled = false,
                                onClick = { onTrailerClick(trailerVideoId, item.title ?: "") },
                                modifier = Modifier
                                    .focusRequester(trailerActionFocusRequester)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            lastFocusedActionRequester = trailerActionFocusRequester
                                            focusState = null
                                        }
                                    }
                            )
                        }

                        if (extraVideos.size > 1) {
                            DetailActionButton(
                                text = "EXTRAS",
                                pillText = extraVideos.size.toString(),
                                icon = Icons.Default.PlayCircle,
                                isContinue = false,
                                isDisabled = false,
                                onClick = { showExtrasDialog = true },
                                modifier = Modifier
                                    .focusRequester(extrasActionFocusRequester)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            lastFocusedActionRequester = extrasActionFocusRequester
                                            focusState = null
                                        }
                                    }
                            )
                        }

                        if (sharedExoPlayer != null) {
                            DetailActionButton(
                                text = if (isPreviewMuted) "MUDO" else "SOM",
                                icon = if (isPreviewMuted) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                                isContinue = !isPreviewMuted,
                                isDisabled = false,
                                onClick = {
                                    val nextMuted = !isPreviewMuted
                                    isPreviewMuted = nextMuted
                                    sharedExoPlayer.volume = if (nextMuted) 0f else 1f
                                },
                                modifier = Modifier
                                    .focusRequester(previewMuteFocusRequester)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            lastFocusedActionRequester = previewMuteFocusRequester
                                            focusState = null
                                        }
                                    }
                            )
                        }

                        DetailActionButton(
                            text = "MUDAR PLAYER",
                            icon = Icons.Default.Settings,
                            isContinue = false,
                            isDisabled = false,
                            onClick = { showPlayerSelector = true },
                            modifier = Modifier
                                .focusRequester(playerActionFocusRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        lastFocusedActionRequester = playerActionFocusRequester
                                        focusState = null
                                    }
                                }
                        )

                        if (availableServers.isNotEmpty()) {
                            DetailActionButton(
                                text = "+ FONTES",
                                icon = Icons.Default.Cloud,
                                isContinue = false,
                                isDisabled = false,
                                pillText = if (availableServers.size > 1) "${availableServers.size}" else null,
                                onClick = { showSourcesSelector = true },
                                modifier = Modifier
                                    .focusRequester(sourcesActionFocusRequester)
                                    .onFocusChanged {
                                        if (it.isFocused) {
                                            lastFocusedActionRequester = sourcesActionFocusRequester
                                            focusState = null
                                        }
                                    }
                            )
                        }

                        DetailActionButton(
                            text = if (isFavorite) "FAVORITADO" else "FAVORITAR",
                            icon = if (isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            isContinue = isFavorite,
                            isDisabled = false,
                            onClick = onFavoriteToggle,
                            modifier = Modifier
                                .focusRequester(favoriteActionFocusRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        lastFocusedActionRequester = favoriteActionFocusRequester
                                        focusState = null
                                    }
                                }
                        )

                        DetailActionButton(
                            text = if (isWatchlist) "NA LISTA" else "QUERO VER",
                            icon = if (isWatchlist) Icons.Default.Check else Icons.Default.Add,
                            isContinue = isWatchlist,
                            isDisabled = false,
                            onClick = onWatchlistToggle,
                            modifier = Modifier
                                .focusRequester(watchlistActionFocusRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        lastFocusedActionRequester = watchlistActionFocusRequester
                                        focusState = null
                                    }
                                }
                        )

                        val hasFeedback = userFeedback.reaction.isNotBlank() ||
                            userFeedback.tags.isNotEmpty() ||
                            userFeedback.comment.isNotBlank()
                        val rateLabel = when (userFeedback.reaction) {
                            "LIKE" -> "GOSTEI"
                            "DISLIKE" -> "NÃO GOSTEI"
                            else -> "AVALIAR"
                        }
                        val rateIcon = when (userFeedback.reaction) {
                            "DISLIKE" -> Icons.Default.ThumbDown
                            else -> Icons.Default.ThumbUp
                        }
                        DetailActionButton(
                            text = rateLabel,
                            icon = rateIcon,
                            isContinue = hasFeedback,
                            isDisabled = false,
                            pillText = if (userFeedback.comment.isNotBlank() || userFeedback.tags.isNotEmpty()) "1" else null,
                            onClick = { showFeedbackDialog = true },
                            modifier = Modifier
                                .focusRequester(rateActionFocusRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        lastFocusedActionRequester = rateActionFocusRequester
                                        focusState = null
                                    }
                                }
                        )

                        DetailActionButton(
                            text = "FICHA",
                            icon = Icons.Default.Info,
                            isContinue = false,
                            isDisabled = false,
                            onClick = { showTechnicalSheet = true },
                            modifier = Modifier
                                .focusRequester(sheetActionFocusRequester)
                                .onFocusChanged {
                                    if (it.isFocused) {
                                        lastFocusedActionRequester = sheetActionFocusRequester
                                        focusState = null
                                    }
                                }
                        )
                        } // fim do carrossel de ações
                    }
                }

                ResumeSummary(savedHistory = savedHistory)
            }

            Spacer(Modifier.height(16.dp))

            // ══════════════════════════════════════════════════════════
            // REGIÃO INFERIOR — NAVEGAÇÃO ENTRE CATEGORIAS (ROLAGEM PRÓPRIA)
            // ══════════════════════════════════════════════════════════
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 60.dp)
            ) {

            // ── EPISÓDIOS + TEMPORADAS ──
            if (showEpisodes) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("EPISÓDIOS", color = accentColor(), fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                        if (hasSeasons) {
                            Spacer(Modifier.width(20.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(availableSeasonTabs) { i, s ->
                                    val active = i == selectedSeasonIndex
                                    var seasonFocused by remember { mutableStateOf(false) }
                                    val isAnchorSeason = i == selectedSeasonIndex || (selectedSeasonIndex !in availableSeasonTabs.indices && i == 0)
                                    Surface(
                                        onClick = { onSeasonSelect(i) },
                                        color = when {
                                            seasonFocused -> accentColor()
                                            active -> accentColor().copy(alpha = 0.28f)
                                            else -> Color.White.copy(alpha = 0.06f)
                                        },
                                        shape = RoundedCornerShape(20.dp),
                                        border = BorderStroke(
                                            if (seasonFocused) 2.dp else 1.dp,
                                            when {
                                                seasonFocused -> Color.White
                                                active -> accentColor()
                                                else -> Color.White.copy(alpha = 0.22f)
                                            }
                                        ),
                                        modifier = Modifier
                                            .then(if (isAnchorSeason) Modifier.focusRequester(seasonRowFocus) else Modifier)
                                            .onFocusChanged { seasonFocused = it.isFocused || it.hasFocus }
                                            .onPreviewKeyEvent { event ->
                                                if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                                    coroutineScope.launch { runCatching { actionRowFocusTarget.requestFocus() } }
                                                    true
                                                } else if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                                    coroutineScope.launch {
                                                        if (runCatching { episodeRowFocus.requestFocus() }.isFailure) {
                                                            runCatching { listState.animateScrollToItem(1) }
                                                            kotlinx.coroutines.delay(70)
                                                            runCatching { episodeRowFocus.requestFocus() }
                                                        }
                                                    }
                                                    true
                                                } else false
                                            }
                                    ) {
                                        val seasonNumStr = (s.season_number ?: (i + 1)).toString()
                                        val seasonEps = episodesMap[seasonNumStr].orEmpty()
                                        val seasonWatchedCount = remember(seasonEps, episodesHistory) {
                                            if (seasonEps.isEmpty()) 0
                                            else seasonEps.indices.count { idx ->
                                                (epHelper.getEpisodeProgressView(seasonEps[idx], idx)?.progress ?: 0) >= 95
                                            }
                                        }
                                        val seasonTitle = if (seasonEps.isNotEmpty() && seasonWatchedCount > 0) {
                                            "Temporada ${s.season_number ?: i + 1} · $seasonWatchedCount/${seasonEps.size}"
                                        } else {
                                            "Temporada ${s.season_number ?: i + 1}"
                                        }
                                        Text(
                                            seasonTitle,
                                            color = when {
                                                seasonFocused -> Color.Black
                                                active -> accentColor()
                                                else -> Color.White
                                            },
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (selectedEpisodes.isNotEmpty()) {
                            val seasonEntries = remember(selectedEpisodes, currentSeasonKey, item.id) {
                                selectedEpisodes.mapIndexed { idx, ep ->
                                    val epItem = epHelper.buildEpisodePlaybackItem(ep, idx)
                                    Triple(epItem.id, epHelper.getEpisodeTitle(ep), epHelper.getEpisodePoster(ep))
                                }
                            }
                            val allSeasonWatched = remember(selectedEpisodes, episodesHistory) {
                                selectedEpisodes.indices.all { idx ->
                                    (epHelper.getEpisodeProgressView(selectedEpisodes[idx], idx)?.progress ?: 0) >= 95
                                }
                            }
                            Spacer(Modifier.width(16.dp))
                            DetailActionButton(
                                text = if (allSeasonWatched) "DESMARCAR TEMPORADA" else "MARCAR ASSISTIDA",
                                icon = Icons.Default.Check,
                                isContinue = allSeasonWatched,
                                isDisabled = false,
                                onClick = {
                                    onMarkSeasonWatched(seasonEntries, !allSeasonWatched)
                                },
                                modifier = Modifier.onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                        coroutineScope.launch { runCatching { actionRowFocusTarget.requestFocus() } }
                                        true
                                    } else if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                        coroutineScope.launch {
                                            if (runCatching { episodeRowFocus.requestFocus() }.isFailure) {
                                                runCatching { listState.animateScrollToItem(1) }
                                                kotlinx.coroutines.delay(70)
                                                runCatching { episodeRowFocus.requestFocus() }
                                            }
                                        }
                                        true
                                    } else false
                                }
                            )
                        }
                    }
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    val firstUnwatchedIndex = remember(selectedEpisodes, episodesHistory) {
                        selectedEpisodes.indexOfFirst { ep ->
                            val idx = selectedEpisodes.indexOf(ep)
                            (epHelper.getEpisodeProgressView(ep, idx)?.progress ?: 0) < 95
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        itemsIndexed(selectedEpisodes) { index, ep ->
                            val episodeItem = epHelper.buildEpisodePlaybackItem(ep, index)
                            val progressView = epHelper.getEpisodeProgressView(ep, index)
                            val progressPercent = progressView?.progress ?: 0
                            val isWatched = progressPercent >= 95
                            val isResumeEpisode = !isWatched && activeEpisodeResume?.third?.id == ep.id
                            val isNextUp = !isWatched && !isResumeEpisode && index == firstUnwatchedIndex
                            EpisodeLandscapeCard(
                                episode = ep,
                                focused = false,
                                title = epHelper.getEpisodeTitle(ep),
                                poster = epHelper.getEpisodePoster(ep),
                                meta = epHelper.getEpisodeMeta(ep),
                                description = epHelper.getEpisodeDescription(ep),
                                codeText = epHelper.getEpisodeCode(ep),
                                progressPercent = progressPercent,
                                isResume = isResumeEpisode,
                                isNextUp = isNextUp,
                                onClick = {
                                    val resumePos = if (isResumeEpisode) activeEpisodeResume?.first?.position ?: 0L else 0L
                                    onPlayClick(episodeItem, resumePos, null)
                                },
                                onLongClick = {
                                    onToggleEpisodeWatched(
                                        episodeItem.id,
                                        epHelper.getEpisodeTitle(ep),
                                        epHelper.getEpisodePoster(ep),
                                        !isWatched
                                    )
                                },
                                onFocusedChanged = { isFocused, offset, size ->
                                    if (isFocused) {
                                        focusState = FocusState(
                                            type = FocusType.EPISODE,
                                            imageUrl = epHelper.getEpisodePoster(ep),
                                            title = epHelper.getEpisodeTitle(ep),
                                            kicker = when {
                                                isWatched -> "ASSISTIDO"
                                                progressView != null -> "CONTINUAR ASSISTINDO"
                                                else -> "Episódio ${ep.episode_num} • Temporada ${ep.season ?: currentSeasonKey}"
                                            },
                                            meta = epHelper.getEpisodeMeta(ep),
                                            description = epHelper.getEpisodeDescription(ep),
                                            tags = listOfNotNull(epHelper.getEpisodeCode(ep), "4K UHD", "Legendado"),
                                            itemIndex = index,
                                            cardPosition = offset,
                                            cardSize = size,
                                            progress = progressView
                                        )
                                    } else if (focusState?.type == FocusType.EPISODE && focusState?.itemIndex == index) {
                                        focusState = null
                                    }
                                },
                                modifier = Modifier
                                    .then(if (index == 0) Modifier.focusRequester(episodeRowFocus) else Modifier)
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                            coroutineScope.launch {
                                                val targetUp = if (hasSeasons) seasonRowFocus else actionRowFocusTarget
                                                if (runCatching { targetUp.requestFocus() }.isFailure) {
                                                    runCatching { listState.animateScrollToItem(0) }
                                                    kotlinx.coroutines.delay(70)
                                                    runCatching { targetUp.requestFocus() }
                                                }
                                            }
                                            true
                                        } else if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                            val colIdx = if (showEpisodes) 3 else 0
                                            val recIdx = colIdx + if (showCollection) 3 else 0
                                            val castIdx = recIdx + if (hasRecs) 3 else 0
                                            val targetShelf = when {
                                                showCollection -> Triple(ShelfKind.Collection, collectionRowFocus, colIdx)
                                                hasRecs -> Triple(ShelfKind.Recommendations, recRowFocus, recIdx)
                                                hasCast -> Triple(ShelfKind.Cast, castRowFocus, castIdx)
                                                else -> null
                                            }
                                            if (targetShelf != null) {
                                                requestShelf(targetShelf.first)
                                                coroutineScope.launch {
                                                    runCatching { listState.animateScrollToItem(targetShelf.third) }
                                                    kotlinx.coroutines.delay(70)
                                                    runCatching { targetShelf.second.requestFocus() }
                                                }
                                                true
                                            } else false
                                        } else {
                                            false
                                        }
                                    }
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(32.dp)) }
            }

            // ── DA MESMA SAGA / COLEÇÃO ──
            if (showCollection) {
                item {
                    Text(
                        text = collectionName?.takeIf { it.isNotBlank() }?.let { "DA MESMA SAGA • ${it.uppercase()}" } ?: "DA MESMA SAGA",
                        color = accentColor(),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        itemsIndexed(collectionItems) { index, colItem ->
                            RecommendationPosterCard(
                                item = colItem,
                                onClick = { onSimilarSelect(colItem) },
                                onFocusedChanged = { isFocused, offset, size ->
                                    if (isFocused) {
                                        focusState = FocusState(
                                            type = FocusType.RECOMMENDATION,
                                            imageUrl = colItem.backdropUrl ?: colItem.posterUrl,
                                            title = colItem.title,
                                            kicker = collectionName ?: "Da mesma Saga",
                                            meta = listOfNotNull("Filme", colItem.year?.takeIf { it.isNotBlank() }).joinToString(" • "),
                                            description = colItem.description?.takeIf { it.isNotBlank() } ?: "Parte da mesma franquia.",
                                            tags = listOfNotNull("Saga", colItem.quality),
                                            itemIndex = index,
                                            cardPosition = offset,
                                            cardSize = size
                                        )
                                    } else if (focusState?.type == FocusType.RECOMMENDATION && focusState?.itemIndex == index) {
                                        focusState = null
                                    }
                                },
                                modifier = Modifier
                                    .then(if (index == 0) Modifier.focusRequester(collectionRowFocus) else Modifier)
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                            if (hasEpisodes) {
                                                requestShelf(ShelfKind.Episodes)
                                                coroutineScope.launch {
                                                    runCatching { listState.animateScrollToItem(0) }
                                                    kotlinx.coroutines.delay(70)
                                                    runCatching { episodeRowFocus.requestFocus() }
                                                }
                                            } else {
                                                coroutineScope.launch {
                                                    runCatching { actionRowFocusTarget.requestFocus() }
                                                }
                                            }
                                            true
                                        } else if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                            val recIdx = (if (showEpisodes) 3 else 0) + 3
                                            val castIdx = recIdx + if (hasRecs) 3 else 0
                                            when {
                                                hasRecs -> {
                                                    requestShelf(ShelfKind.Recommendations)
                                                    coroutineScope.launch {
                                                        runCatching { listState.animateScrollToItem(recIdx) }
                                                        kotlinx.coroutines.delay(70)
                                                        runCatching { recRowFocus.requestFocus() }
                                                    }
                                                    true
                                                }
                                                hasCast -> {
                                                    requestShelf(ShelfKind.Cast)
                                                    coroutineScope.launch {
                                                        runCatching { listState.animateScrollToItem(castIdx) }
                                                        kotlinx.coroutines.delay(70)
                                                        runCatching { castRowFocus.requestFocus() }
                                                    }
                                                    true
                                                }
                                                else -> false
                                            }
                                        } else false
                                    }
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(32.dp)) }
            }

            // ── RECOMENDAÇÕES ──
            if (showRecs) {
                item {
                    Text("RECOMENDADOS", color = accentColor(), fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        itemsIndexed(recommendations) { index, rec ->
                            RecommendationPosterCard(
                                item = rec,
                                onClick = { onSimilarSelect(rec) },
                                onFocusedChanged = { isFocused, offset, size ->
                                    if (isFocused) {
                                        val year = rec.year?.takeIf { it.isNotBlank() }
                                        val typeLabel = if (rec.type == ContentType.SERIES) "Série" else "Filme"
                                        focusState = FocusState(
                                            type = FocusType.RECOMMENDATION,
                                            imageUrl = rec.backdropUrl ?: rec.posterUrl,
                                            title = rec.title ?: "Sem título",
                                            kicker = "Recomendado",
                                            meta = listOfNotNull(typeLabel, year).joinToString(" • "),
                                            description = rec.description?.takeIf { it.isNotBlank() } ?: "Conteúdo recomendado desta mesma categoria.",
                                            tags = listOf("Categoria", "4K UHD", "MAXX"),
                                            itemIndex = index,
                                            cardPosition = offset,
                                            cardSize = size
                                        )
                                    } else if (focusState?.type == FocusType.RECOMMENDATION && focusState?.itemIndex == index) {
                                        focusState = null
                                    }
                                },
                                modifier = Modifier
                                    .then(if (index == 0) Modifier.focusRequester(recRowFocus) else Modifier)
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                            val colIdx = if (hasEpisodes) 3 else 0
                                            when {
                                                showCollection -> {
                                                    requestShelf(ShelfKind.Collection)
                                                    coroutineScope.launch {
                                                        runCatching { listState.animateScrollToItem(colIdx) }
                                                        kotlinx.coroutines.delay(70)
                                                        runCatching { collectionRowFocus.requestFocus() }
                                                    }
                                                }
                                                hasEpisodes -> {
                                                    requestShelf(ShelfKind.Episodes)
                                                    coroutineScope.launch {
                                                        runCatching { listState.animateScrollToItem(0) }
                                                        kotlinx.coroutines.delay(70)
                                                        runCatching { episodeRowFocus.requestFocus() }
                                                    }
                                                }
                                                else -> {
                                                    coroutineScope.launch {
                                                        runCatching { actionRowFocusTarget.requestFocus() }
                                                    }
                                                }
                                            }
                                            true
                                        } else if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                            if (hasCast) {
                                                requestShelf(ShelfKind.Cast)
                                                coroutineScope.launch {
                                                    val castIdx = (if (hasEpisodes) 3 else 0) + (if (showCollection) 3 else 0) + 3
                                                    runCatching { listState.animateScrollToItem(castIdx) }
                                                    kotlinx.coroutines.delay(70)
                                                    runCatching { castRowFocus.requestFocus() }
                                                }
                                                true
                                            } else {
                                                false
                                            }
                                        } else {
                                            false
                                        }
                                    }
                                    .padding(top = 8.dp)
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(32.dp)) }
            }

            // ── ELENCO PRINCIPAL ──
            if (showCast) {
                item {
                    Text("ELENCO PRINCIPAL", color = accentColor(), fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                }
                item {
                    Spacer(Modifier.height(12.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        itemsIndexed(castList) { index, actor ->
                            ActorCard(
                                actor = actor,
                                onClick = { onActorClick(actor) },
                                onFocusedChanged = { isFocused, offset, size ->
                                    if (isFocused) {
                                        focusState = FocusState(
                                            type = FocusType.CAST,
                                            imageUrl = if (!actor.profile_path.isNullOrBlank()) "https://image.tmdb.org/t/p/w200${actor.profile_path}" else null,
                                            title = actor.name ?: "Ator",
                                            kicker = "Elenco Principal",
                                            meta = actor.character ?: "",
                                            description = if (!actor.character.isNullOrBlank()) "Interpreta ${actor.character} neste conteúdo." else "Ator/Atriz do conteúdo.",
                                            tags = listOf("Elenco"),
                                            itemIndex = index,
                                            cardPosition = offset,
                                            cardSize = size
                                        )
                                    } else if (focusState?.type == FocusType.CAST && focusState?.itemIndex == index) {
                                        focusState = null
                                    }
                                },
                                modifier = Modifier
                                    .then(if (index == 0) Modifier.focusRequester(castRowFocus) else Modifier)
                                    .onPreviewKeyEvent { event ->
                                        if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionUp) {
                                            val colIdx = if (hasEpisodes) 3 else 0
                                            val recIdx = colIdx + if (showCollection) 3 else 0
                                            when {
                                                hasRecs -> {
                                                    requestShelf(ShelfKind.Recommendations)
                                                    coroutineScope.launch {
                                                        runCatching { listState.animateScrollToItem(recIdx) }
                                                        kotlinx.coroutines.delay(70)
                                                        runCatching { recRowFocus.requestFocus() }
                                                    }
                                                }
                                                showCollection -> {
                                                    requestShelf(ShelfKind.Collection)
                                                    coroutineScope.launch {
                                                        runCatching { listState.animateScrollToItem(colIdx) }
                                                        kotlinx.coroutines.delay(70)
                                                        runCatching { collectionRowFocus.requestFocus() }
                                                    }
                                                }
                                                hasEpisodes -> {
                                                    requestShelf(ShelfKind.Episodes)
                                                    coroutineScope.launch {
                                                        runCatching { listState.animateScrollToItem(0) }
                                                        kotlinx.coroutines.delay(70)
                                                        runCatching { episodeRowFocus.requestFocus() }
                                                    }
                                                }
                                                else -> {
                                                    coroutineScope.launch {
                                                        runCatching { actionRowFocusTarget.requestFocus() }
                                                    }
                                                }
                                            }
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .padding(8.dp)
                            )
                        }
                    }
                }
                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }

        // ══════════════════════════════════════════════════════════
        // FOCUS INFO PANEL — OVERLAY FLUTUANTE (equiv. createPortal Web)
        // Renderizado FORA dos cards/LazyRow, no nível raiz do Box.
        // Web: position: fixed, z-index: 2200, width min(570px, calc(100vw - 420px)), height 206px
        // Posição calculada dinamicamente: abre à direita do card se couber, senão à esquerda.
        // ══════════════════════════════════════════════════════════
        if (!isFullscreenVideo) {
            focusState?.let { fs ->
            val isRecommendation = fs.type == FocusType.RECOMMENDATION
            val panelWidth = if (isRecommendation) 520.dp else 570.dp
            val panelHeight = if (isRecommendation) 194.dp else 206.dp
            val imageWidth = if (isRecommendation) 138.dp else 164.dp

            val panelWidthPx = with(density) { panelWidth.roundToPx() }
            val panelHeightPx = with(density) { panelHeight.roundToPx() }

            val cardX = fs.cardPosition.x
            val cardY = fs.cardPosition.y
            val cardWidth = fs.cardSize.x
            val cardHeight = fs.cardSize.y

            // Web: margem 24px, gap 18px entre card e painel
            val margin = with(density) { 24.dp.roundToPx() }
            val gap = with(density) { 18.dp.roundToPx() }

            val spaceToRight = screenWidthPx - (cardX + cardWidth)
            val spaceToLeft = cardX

            val opensRight = spaceToRight >= panelWidthPx + margin + gap || spaceToRight >= spaceToLeft

            val panelX = if (opensRight) {
                cardX + cardWidth + gap
            } else {
                cardX - panelWidthPx - gap
            }

            // Web: top = cardY + 10px
            val panelY = cardY + with(density) { 10.dp.roundToPx() }

            val clampedX = panelX.coerceIn(margin, screenWidthPx - panelWidthPx - margin)
            val clampedY = panelY.coerceIn(margin, screenHeightPx - panelHeightPx - margin)

            Box(
                modifier = Modifier
                    .zIndex(2200f)
                    .offset { IntOffset(clampedX, clampedY) }
                    .width(panelWidth)
                    .height(panelHeight)
                    .shadow(elevation = 18.dp, shape = RoundedCornerShape(18.dp))
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                Color(0xFF12081C).copy(alpha = 0.94f),
                                Color(0xFF070709).copy(alpha = 0.92f),
                                Color(0xFF050505).copy(alpha = 0.74f)
                            )
                        )
                    )
                    .border(1.dp, accentColor().copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                // Badge MAXX (Web .focusInfoBrandBadge)
                Image(
                    painter = painterResource(id = com.mplayer.pro.R.drawable.maxxplay),
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(width = 58.dp, height = 26.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color.Black.copy(alpha = 0.48f))
                )

                // Coluna de texto (flex)
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(0.68f)
                        .padding(end = 16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        if (!fs.kicker.isNullOrBlank()) {
                            Text(
                                fs.kicker, color = accentColor(), fontSize = 12.sp, fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(7.dp))
                        }
                        Text(
                            fs.title.uppercase(), color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Black,
                            lineHeight = 24.sp, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                        if (fs.meta.isNotBlank()) {
                            Spacer(Modifier.height(7.dp))
                            Text(fs.meta, color = Color.White.copy(alpha = 0.78f), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (fs.progress != null) {
                            Spacer(Modifier.height(7.dp))
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "${fs.progress.progress}% concluído",
                                        color = Color.White.copy(alpha = 0.7f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color.White.copy(alpha = 0.15f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fs.progress.progress / 100f)
                                            .fillMaxHeight()
                                            .background(accentColor())
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(fs.progress.stoppedAt, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                                    Text(fs.progress.remaining, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                                }
                            }
                        }
                        if (!fs.description.isNullOrBlank()) {
                            Spacer(Modifier.height(7.dp))
                            Text(fs.description, color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp, lineHeight = 17.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    // Tags (Web .focusInfoTags)
                    if (fs.tags.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            fs.tags.take(3).forEach { tag ->
                                Text(
                                    tag, color = Color.White.copy(alpha = 0.86f), fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .border(1.dp, accentColor().copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.045f))
                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Imagem à direita (Web .focusInfoImage)
                if (!fs.imageUrl.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(imageWidth)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                    ) {
                        MaxxImage(modelPath = fs.imageUrl, contentDescription = fs.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                    }
                }
            }
        }
        }

        if (showPlayerSelector) {
            PlayerSelectorDialog(
                onDismiss = { showPlayerSelector = false },
                onSelect = { engine ->
                    showPlayerSelector = false
                    val firstEpisode = selectedEpisodes.firstOrNull()
                    if (isSeries && firstEpisode != null) {
                        triggerPlayWithTransition(epHelper.buildEpisodePlaybackItem(firstEpisode, 0), savedHistory?.position ?: 0L, engine)
                    } else {
                        triggerPlayWithTransition(item, savedHistory?.position ?: 0L, engine)
                    }
                }
            )
        }

        if (showFeedbackDialog) {
            ContentFeedbackDialog(
                title = item.title,
                initialState = userFeedback,
                onDismiss = {
                    showFeedbackDialog = false
                    runCatching { rateActionFocusRequester.requestFocus() }
                },
                onSave = { reaction, tags, comment ->
                    onSaveFeedback(reaction, tags, comment)
                    showFeedbackDialog = false
                    runCatching { rateActionFocusRequester.requestFocus() }
                }
            )
        }

        if (showTechnicalSheet) {
            TechnicalSheetDialog(
                item = item,
                ratingText = ratingFor(item),
                richMetadata = richMetadata,
                onGenreClick = { genre ->
                    showTechnicalSheet = false
                    onGenreClick(genre)
                },
                onDismiss = {
                    showTechnicalSheet = false
                    runCatching { sheetActionFocusRequester.requestFocus() }
                }
            )
        }

        if (selectedActor != null) {
            ActorFilmographyDialog(
                actor = selectedActor,
                detail = selectedActorDetail,
                works = selectedActorWorks,
                isLoading = isLoadingActorWorks,
                onWorkClick = { workItem ->
                    onDismissActor()
                    onSimilarSelect(workItem)
                },
                onDismiss = onDismissActor
            )
        }

        if (selectedGenre != null) {
            GenreCatalogDialog(
                genre = selectedGenre,
                items = genreCatalogItems,
                isLoading = isLoadingGenreItems,
                onItemClick = { catalogItem ->
                    onDismissGenre()
                    onSimilarSelect(catalogItem)
                },
                onDismiss = onDismissGenre
            )
        }

        if (showExtrasDialog) {
            ExtraVideosDialog(
                title = item.title,
                videos = extraVideos,
                onVideoClick = { video ->
                    showExtrasDialog = false
                    onTrailerClick(video.key, "${item.title} • ${video.name}")
                },
                onDismiss = {
                    showExtrasDialog = false
                    runCatching { extrasActionFocusRequester.requestFocus() }
                }
            )
        }

        if (showSourcesSelector) {
            SourcesSelectorDialog(
                servers = availableServers,
                onDismiss = { showSourcesSelector = false },
                onSelectServer = { serverId ->
                    showSourcesSelector = false
                    onServerSelect(serverId)
                }
            )
        }

        // ══════════════════════════════════════════════════════════
        // POP-UP INTELIGENTE DE RETOMADA (CONTINUAR DE ONDE PAROU)
        // ══════════════════════════════════════════════════════════
        if (showResumeDialog) {
            val seriesResume = activeEpisodeResume
            val epHist = seriesResume?.first ?: savedHistory
            val epSeason = seriesResume?.second
            val epObj = seriesResume?.third
            val pos = if (isSeries) epHist?.position ?: 0L else savedHistory?.position ?: 0L
            val dur = if (isSeries) epHist?.duration ?: 0L else savedHistory?.duration ?: 0L
            val epTitle = if (epObj != null) epHelper.getEpisodeTitle(epObj) else null

            ResumePlaybackDialog(
                title = item.title ?: "Conteúdo",
                posterUrl = if (isSeries) epObj?.info?.movie_image ?: item.posterUrl else item.posterUrl,
                backdropUrl = item.backdropUrl,
                isSeries = isSeries,
                seasonNumber = epSeason,
                episodeNumber = epObj?.episode_num,
                episodeTitle = epTitle,
                savedPositionMs = pos,
                durationMs = dur,
                year = item.year,
                onDismiss = {
                    showResumeDialog = false
                    runCatching { primaryActionFocusRequester.requestFocus() }
                },
                onResume = {
                    showResumeDialog = false
                    if (sharedExoPlayer != null) {
                        sharedExoPlayer.seekTo(pos)
                        sharedExoPlayer.volume = 1f
                        if (!sharedExoPlayer.isPlaying) sharedExoPlayer.play()
                        isFullscreenVideo = true
                    } else {
                        if (isSeries && epObj != null) {
                            triggerPlayWithTransition(epHelper.buildEpisodePlaybackItem(epObj, 0), pos, null)
                        } else {
                            triggerPlayWithTransition(item, pos, null)
                        }
                    }
                },
                onRestart = {
                    showResumeDialog = false
                    val historyRepo = (com.mplayer.pro.MaxxApplication.instance).di.direct.instance<com.mplayer.pro.network.repository.HistoryRepository>()
                    val targetId = if (isSeries) seriesResume?.first?.id ?: item.id else item.id
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        runCatching {
                            historyRepo.saveProgress(
                                com.mplayer.pro.database.entities.HistoryEntity(
                                    id = targetId,
                                    title = item.title ?: "",
                                    posterUrl = item.posterUrl ?: "",
                                    position = 0L,
                                    duration = dur,
                                    lastPlayed = System.currentTimeMillis(),
                                    type = if (isSeries) "series" else "movie"
                                )
                            )
                        }
                    }
                    if (sharedExoPlayer != null) {
                        sharedExoPlayer.seekTo(0L)
                        sharedExoPlayer.volume = 1f
                        if (!sharedExoPlayer.isPlaying) sharedExoPlayer.play()
                        isFullscreenVideo = true
                    } else {
                        if (isSeries && epObj != null) {
                            triggerPlayWithTransition(epHelper.buildEpisodePlaybackItem(epObj, 0), 0L, null)
                        } else {
                            triggerPlayWithTransition(item, 0L, null)
                        }
                    }
                }
            )
        }

        if (triggerTransition && transitionStartRect != null && !isFullscreenVideo) {
            val density = LocalDensity.current
            val screenWidthDp = configuration.screenWidthDp.dp
            val screenHeightDp = configuration.screenHeightDp.dp
            
            val animatedProgress by animateFloatAsState(
                targetValue = if (triggerTransition) 1f else 0f,
                animationSpec = tween(durationMillis = 380, easing = LinearOutSlowInEasing)
            )
            
            val startX = with(density) { transitionStartRect!!.left.toDp() }
            val startY = with(density) { transitionStartRect!!.top.toDp() }
            val startWidth = with(density) { transitionStartRect!!.width.toDp() }
            val startHeight = with(density) { transitionStartRect!!.height.toDp() }
            
            val currentX = lerp(startX, 0.dp, animatedProgress)
            val currentY = lerp(startY, 0.dp, animatedProgress)
            val currentWidth = lerp(startWidth, screenWidthDp, animatedProgress)
            val currentHeight = lerp(startHeight, screenHeightDp, animatedProgress)
            
            Box(
                modifier = Modifier
                    .zIndex(3000f)
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = animatedProgress * 0.95f))
            ) {
                Box(
                    modifier = Modifier
                        .offset(x = currentX, y = currentY)
                        .size(width = currentWidth, height = currentHeight)
                        .clip(RoundedCornerShape(lerp(14.dp, 0.dp, animatedProgress)))
                        .background(Color(0xFF101010))
                        .border(
                            width = lerp(3.dp, 0.dp, animatedProgress),
                            color = accentColor().copy(alpha = 1f - animatedProgress),
                            shape = RoundedCornerShape(lerp(14.dp, 0.dp, animatedProgress))
                        )
                ) {
                    val imageUrl = item.backdropUrl ?: item.posterUrl
                    if (!imageUrl.isNullOrBlank()) {
                        MaxxImage(
                            modelPath = imageUrl,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                    Image(
                        painter = painterResource(id = com.mplayer.pro.R.drawable.maxxplay),
                        contentDescription = null,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(width = 70.dp, height = 30.dp)
                    )
                }
            }
        }

        // ══════════════════════════════════════════════════════════
        // CAMADA TELA CHEIA CONTÍNUA (Single ExoPlayer Session)
        // ══════════════════════════════════════════════════════════
        if (isFullscreenVideo && sharedExoPlayer != null) {
            FullscreenVideoLayer(
                sharedExoPlayer = sharedExoPlayer,
                item = item,
                isSeries = isSeries,
                hasEpisodes = selectedEpisodes.isNotEmpty(),
                seasons = seasons,
                episodesMap = episodesMap,
                episodesHistory = episodesHistory,
                epHelper = epHelper,
                initialEpisodeId = currentTargetEpisode?.let { epHelper.buildEpisodePlaybackItem(it, 0).id },
                onCloseFullscreen = {
                    sharedExoPlayer.volume = 1f
                    isFullscreenVideo = false
                    runCatching { primaryActionFocusRequester.requestFocus() }
                }
            )
        }
    }
}

private fun formatProgressTime(ms: Long): String {
    val totalSecs = ms / 1000
    val hours = totalSecs / 3600
    val minutes = (totalSecs % 3600) / 60
    val seconds = totalSecs % 60
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

private class EpisodeUiHelper(
    val tmdbEpisodesBySeason: Map<String, Map<Int, TmdbEpisodeDetail>>,
    val currentSeasonKey: String,
    val selectedSeasonIndex: Int,
    val item: ContentItem,
    val episodesHistory: Map<String, HistoryEntity>
) {
    fun buildEpisodePlaybackItem(ep: XtreamEpisode, fallbackIndex: Int): ContentItem =
        buildEpisodePlaybackItemMs(
            ep = ep, fallbackIndex = fallbackIndex,
            item = item, currentSeasonKey = currentSeasonKey,
            selectedSeasonIndex = selectedSeasonIndex
        )

    fun findEpisodeHistory(ep: XtreamEpisode, index: Int): HistoryEntity? {
        val epItem = buildEpisodePlaybackItem(ep, index)
        episodesHistory[epItem.id]?.let { return it }
        val seasonNumber = ep.season ?: currentSeasonKey.toIntOrNull() ?: (selectedSeasonIndex + 1)
        val episodeNumber = ep.episode_num ?: (index + 1)
        val suffix = "-ep-$seasonNumber-$episodeNumber"
        val numStreamId = item.id.substringAfterLast("_")
        return episodesHistory.values.firstOrNull { hist ->
            val afterEp = hist.id.substringAfter("-ep-", "")
            val cleanId = if (afterEp.contains("_")) hist.id.substringBeforeLast("_") else hist.id
            (cleanId.endsWith(suffix) || hist.id.endsWith(suffix)) && (
                hist.id.startsWith("${item.id}-ep-") ||
                (numStreamId.isNotBlank() && (hist.id.contains("_${numStreamId}-ep-") || hist.id.startsWith("series_${numStreamId}-ep-")))
            )
        }
    }

    fun getEpisodeProgressView(ep: XtreamEpisode, index: Int): ProgressView? {
        val history = findEpisodeHistory(ep, index) ?: return null
        val duration = history.duration
        val position = history.position
        if (duration <= 0 || position <= 0) return null
        val progress = (position.toFloat() / duration.toFloat() * 100f).coerceIn(0f, 100f)
        if (progress >= 95f) {
            return ProgressView(
                progress = 100,
                stoppedAt = "Assistido",
                remaining = "Concluído"
            )
        }
        
        val remainingMs = duration - position
        val remainingMin = remainingMs / 1000 / 60
        val remainingLabel = if (remainingMin > 0) "Faltam $remainingMin min" else "Falta menos de 1 min"
        
        return ProgressView(
            progress = progress.toInt(),
            stoppedAt = "Parou em ${formatProgressTime(position)}",
            remaining = remainingLabel
        )
    }

    fun getTmdbEpisode(ep: XtreamEpisode): TmdbEpisodeDetail? {
        val seasonNumber = ep.season?.toString() ?: currentSeasonKey
        val episodeNumber = ep.episode_num ?: 0
        return tmdbEpisodesBySeason[seasonNumber]?.get(episodeNumber)
    }
    fun getEpisodeTitle(ep: XtreamEpisode): String {
        val t = getTmdbEpisode(ep)?.name?.takeIf { it.isNotBlank() }
        return t ?: ep.title?.takeIf { it.isNotBlank() } ?: "Episódio ${ep.episode_num}"
    }
    fun getEpisodePoster(ep: XtreamEpisode): String? {
        val tmdbStill = getTmdbEpisode(ep)?.still_path
        if (!tmdbStill.isNullOrBlank()) return "https://image.tmdb.org/t/p/w780$tmdbStill"
        return ep.info?.movie_image?.takeIf { it.isNotBlank() } ?: item.posterUrl ?: item.backdropUrl
    }
    fun getEpisodeDescription(ep: XtreamEpisode): String {
        return getTmdbEpisode(ep)?.overview?.takeIf { it.isNotBlank() }
            ?: ep.info?.plot?.takeIf { it.isNotBlank() }
            ?: "A descrição deste episódio não está disponível no TMDB."
    }
    fun getEpisodeDuration(ep: XtreamEpisode): String {
        val runtime = getTmdbEpisode(ep)?.runtime
        if (runtime != null && runtime > 0) return "$runtime min"
        return ep.info?.duration?.takeIf { it.isNotBlank() } ?: "Duração não informada"
    }
    fun getEpisodeMeta(ep: XtreamEpisode): String {
        val tmdbEp = getTmdbEpisode(ep)
        val parts = mutableListOf("◷ ${getEpisodeDuration(ep)}")
        if (!tmdbEp?.air_date.isNullOrBlank()) parts.add(tmdbEp!!.air_date!!)
        val vote = tmdbEp?.vote_average
        if (vote != null && vote > 0) parts.add("★ ${"%.1f".format(vote)}")
        return parts.joinToString(" • ")
    }
    fun getEpisodeCode(ep: XtreamEpisode): String {
        val s = (ep.season ?: currentSeasonKey.toIntOrNull() ?: 1).toString().padStart(2, '0')
        val e = (ep.episode_num ?: 1).toString().padStart(2, '0')
        return "S$s E$e"
    }
}

@Composable
private fun FullscreenVideoLayer(
    sharedExoPlayer: androidx.media3.exoplayer.ExoPlayer,
    item: com.mplayer.pro.network.api.ContentItem,
    isSeries: Boolean,
    hasEpisodes: Boolean,
    seasons: List<com.mplayer.pro.network.api.XtreamSeason> = emptyList(),
    episodesMap: Map<String, List<com.mplayer.pro.network.api.XtreamEpisode>> = emptyMap(),
    episodesHistory: Map<String, com.mplayer.pro.database.entities.HistoryEntity> = emptyMap(),
    epHelper: EpisodeUiHelper? = null,
    initialEpisodeId: String? = null,
    onCloseFullscreen: () -> Unit
) {
    var showFullscreenControls by remember { mutableStateOf(false) }
    var showFullscreenEpisodes by remember { mutableStateOf(false) }
    var showFullscreenTracks by remember { mutableStateOf(false) }
    var fullscreenOsdText by remember { mutableStateOf("") }
    var fullscreenOsdIcon by remember { mutableStateOf<androidx.compose.ui.graphics.vector.ImageVector?>(null) }
    var showFullscreenOsd by remember { mutableStateOf(false) }
    val allEpisodes = remember(episodesMap) { episodesMap.values.flatten() }
    var currentPlayingEpisodeId by remember {
        mutableStateOf(
            initialEpisodeId
                ?: if (isSeries && epHelper != null) {
                    allEpisodes.firstOrNull()?.let { epHelper.buildEpisodePlaybackItem(it, 0).id }
                } else null
        )
    }

    val currentEpIndex = remember(currentPlayingEpisodeId, allEpisodes) {
        if (epHelper == null) -1
        else allEpisodes.indexOfFirst { epHelper.buildEpisodePlaybackItem(it, 0).id == currentPlayingEpisodeId }
    }
    val nextEp = remember(currentEpIndex, allEpisodes) {
        val idx = if (currentEpIndex >= 0) currentEpIndex else 0
        if (idx + 1 < allEpisodes.size) allEpisodes[idx + 1] else null
    }

    var showNextEpisodePrompt by remember { mutableStateOf(false) }
    var nextEpisodeCountdown by remember { mutableIntStateOf(15) }
    var userDismissedNextPrompt by remember(currentPlayingEpisodeId) { mutableStateOf(false) }
    var isAutoPlayEnabled by remember { mutableStateOf(com.mplayer.pro.core.utils.SessionManager.isAutoplayNextEpisodeEnabled()) }
    val latestNextEp by rememberUpdatedState(nextEp)
    val latestUserDismissed by rememberUpdatedState(userDismissedNextPrompt)
    val latestAutoPlayEnabled by rememberUpdatedState(isAutoPlayEnabled)

    fun playNextEpisode(): Boolean {
        if (!isSeries || epHelper == null) return false
        val effectiveIdx = if (currentEpIndex >= 0) currentEpIndex else 0
        if (effectiveIdx + 1 < allEpisodes.size) {
            val targetEp = allEpisodes[effectiveIdx + 1]
            val nextItem = epHelper.buildEpisodePlaybackItem(targetEp, effectiveIdx + 1)
            val nextUrl = nextItem.streamUrl
            if (!nextUrl.isNullOrBlank()) {
                userDismissedNextPrompt = false
                showNextEpisodePrompt = false
                currentPlayingEpisodeId = nextItem.id
                sharedExoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(nextUrl))
                sharedExoPlayer.seekTo(0L)
                sharedExoPlayer.prepare()
                sharedExoPlayer.play()
                fullscreenOsdText = epHelper.getEpisodeTitle(targetEp)
                fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.SkipNext
                showFullscreenOsd = true
                return true
            }
        }
        return false
    }

    // Auto-Play no encerramento natural do episódio (ExoPlayer STATE_ENDED)
    DisposableEffect(sharedExoPlayer) {
        val listener = object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == androidx.media3.common.Player.STATE_ENDED) {
                    if (isSeries && latestNextEp != null && !latestUserDismissed && latestAutoPlayEnabled) {
                        playNextEpisode()
                    }
                }
            }
        }
        sharedExoPlayer.addListener(listener)
        onDispose {
            sharedExoPlayer.removeListener(listener)
        }
    }

    // Monitor de contagem regressiva nos últimos 15 segundos do episódio
    LaunchedEffect(sharedExoPlayer, currentPlayingEpisodeId, nextEp, userDismissedNextPrompt, isAutoPlayEnabled) {
        if (!isSeries || nextEp == null || userDismissedNextPrompt || !isAutoPlayEnabled) {
            showNextEpisodePrompt = false
            return@LaunchedEffect
        }
        while (true) {
            kotlinx.coroutines.delay(1000)
            val pos = sharedExoPlayer.currentPosition
            val dur = sharedExoPlayer.duration
            if (dur > 20_000L && pos > 0L) {
                val remainingMs = dur - pos
                if (remainingMs in 1..15_000L) {
                    showNextEpisodePrompt = true
                    nextEpisodeCountdown = maxOf(1, (remainingMs / 1000).toInt())
                } else if (remainingMs <= 0L) {
                    showNextEpisodePrompt = false
                    if (!userDismissedNextPrompt && isAutoPlayEnabled) {
                        playNextEpisode()
                        break
                    }
                } else {
                    showNextEpisodePrompt = false
                }
            }
        }
    }

    var fullscreenResizeMode by remember { mutableIntStateOf(androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    val fullscreenAspectRatioLabel = remember(fullscreenResizeMode) {
        when (fullscreenResizeMode) {
            androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT -> "16:9"
            androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL -> "PREENCHER"
            androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> "ZOOM"
            else -> "AJUSTE"
        }
    }

    val fullscreenFocusRequester = remember { FocusRequester() }
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        (context as? android.app.Activity)?.volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        kotlinx.coroutines.delay(100)
        try {
            fullscreenFocusRequester.requestFocus()
        } catch (_: Exception) {}
    }

    // Garante que ao ocultar os controles o foco retorne imediatamente à camada raiz para capturar eventos de controle
    LaunchedEffect(showFullscreenControls, showNextEpisodePrompt) {
        if (!showFullscreenControls && !showNextEpisodePrompt) {
            kotlinx.coroutines.delay(50)
            try {
                fullscreenFocusRequester.requestFocus()
            } catch (_: Exception) {}
        }
    }

    LaunchedEffect(showFullscreenOsd, fullscreenOsdText, fullscreenOsdIcon) {
        if (showFullscreenOsd) {
            kotlinx.coroutines.delay(1200)
            showFullscreenOsd = false
        }
    }

    LaunchedEffect(sharedExoPlayer) {
        val historyRepo = (com.mplayer.pro.MaxxApplication.instance).di.direct.instance<com.mplayer.pro.network.repository.HistoryRepository>()
        while (true) {
            kotlinx.coroutines.delay(10000)
            val currentPos = sharedExoPlayer.currentPosition
            val duration = sharedExoPlayer.duration
            if (currentPos > 0) {
                try {
                    historyRepo.saveProgress(
                        com.mplayer.pro.database.entities.HistoryEntity(
                            id = currentPlayingEpisodeId ?: item.id,
                            title = item.title ?: "",
                            posterUrl = item.posterUrl ?: "",
                            position = currentPos,
                            duration = if (duration > 0) duration else 0L,
                            lastPlayed = System.currentTimeMillis(),
                            type = if (isSeries) "series" else "movie"
                        )
                    )
                } catch (_: Exception) {}
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(9999f)
            .background(Color.Black)
            .focusRequester(fullscreenFocusRequester)
            .onKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                    val isAnyMenuOpen = showFullscreenTracks || showFullscreenEpisodes
                    val keyCode = keyEvent.nativeKeyEvent.keyCode
                    if (showNextEpisodePrompt && !showFullscreenControls && !isAnyMenuOpen && (
                            keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT ||
                            keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT ||
                            keyCode == android.view.KeyEvent.KEYCODE_DPAD_CENTER ||
                            keyCode == android.view.KeyEvent.KEYCODE_ENTER ||
                            keyCode == android.view.KeyEvent.KEYCODE_NUMPAD_ENTER
                        )
                    ) {
                        return@onKeyEvent false
                    }
                    if (!showFullscreenControls && !isAnyMenuOpen) {
                        when (keyCode) {
                            android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                            android.view.KeyEvent.KEYCODE_ENTER,
                            android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                // Chamada DIRETA e EXCLUSIVA do HUD MAXX CINEMACORE (sem OSD duplicado de reproduzindo/pausado)
                                showFullscreenControls = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                if (!sharedExoPlayer.isPlaying) sharedExoPlayer.play()
                                showFullscreenControls = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                if (sharedExoPlayer.isPlaying) sharedExoPlayer.pause()
                                showFullscreenControls = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                if (sharedExoPlayer.isPlaying) sharedExoPlayer.pause() else sharedExoPlayer.play()
                                showFullscreenControls = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_DPAD_RIGHT,
                            android.view.KeyEvent.KEYCODE_MEDIA_FAST_FORWARD,
                            android.view.KeyEvent.KEYCODE_MEDIA_STEP_FORWARD -> {
                                val target = minOf(sharedExoPlayer.duration.coerceAtLeast(0L), sharedExoPlayer.currentPosition + 10_000)
                                sharedExoPlayer.seekTo(target)
                                showFullscreenControls = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_DPAD_LEFT,
                            android.view.KeyEvent.KEYCODE_MEDIA_REWIND,
                            android.view.KeyEvent.KEYCODE_MEDIA_STEP_BACKWARD -> {
                                val target = maxOf(0L, sharedExoPlayer.currentPosition - 10_000)
                                sharedExoPlayer.seekTo(target)
                                showFullscreenControls = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_VOLUME_MUTE,
                            android.view.KeyEvent.KEYCODE_MUTE -> {
                                if (sharedExoPlayer.volume > 0f) {
                                    sharedExoPlayer.volume = 0f
                                    fullscreenOsdText = "MUDO"
                                    fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.VolumeOff
                                } else {
                                    sharedExoPlayer.volume = 1f
                                    fullscreenOsdText = "SOM RESTAURADO"
                                    fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.VolumeUp
                                }
                                showFullscreenOsd = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MENU,
                            android.view.KeyEvent.KEYCODE_SETTINGS -> {
                                showFullscreenTracks = true
                                showFullscreenControls = false
                                true
                            }
                            android.view.KeyEvent.KEYCODE_INFO -> {
                                showFullscreenControls = !showFullscreenControls
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_STOP -> {
                                sharedExoPlayer.pause()
                                onCloseFullscreen()
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> {
                                if (isSeries && epHelper != null) {
                                    playNextEpisode()
                                }
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                                if (sharedExoPlayer.currentPosition > 5000L) {
                                    sharedExoPlayer.seekTo(0L)
                                    fullscreenOsdText = "INÍCIO"
                                    fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.SkipPrevious
                                    showFullscreenOsd = true
                                } else if (isSeries && epHelper != null) {
                                    val allEps = episodesMap.values.flatten()
                                    val currentIdx = allEps.indexOfFirst { epHelper.buildEpisodePlaybackItem(it, 0).id == currentPlayingEpisodeId }
                                    if (currentIdx > 0) {
                                        val prevEp = allEps[currentIdx - 1]
                                        val prevItem = epHelper.buildEpisodePlaybackItem(prevEp, currentIdx - 1)
                                        val prevUrl = prevItem.streamUrl
                                        if (!prevUrl.isNullOrBlank()) {
                                            currentPlayingEpisodeId = prevItem.id
                                            sharedExoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(prevUrl))
                                            sharedExoPlayer.prepare()
                                            sharedExoPlayer.play()
                                            fullscreenOsdText = epHelper.getEpisodeTitle(prevEp)
                                            fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.SkipPrevious
                                            showFullscreenOsd = true
                                        }
                                    }
                                }
                                true
                            }
                            android.view.KeyEvent.KEYCODE_DPAD_UP,
                            android.view.KeyEvent.KEYCODE_DPAD_DOWN -> {
                                showFullscreenControls = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BACK -> {
                                if (showNextEpisodePrompt) {
                                    showNextEpisodePrompt = false
                                    userDismissedNextPrompt = true
                                    try { fullscreenFocusRequester.requestFocus() } catch (_: Exception) {}
                                    true
                                } else {
                                    onCloseFullscreen()
                                    true
                                }
                            }
                            else -> false
                        }
                    } else {
                        when (keyCode) {
                            android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> {
                                if (!sharedExoPlayer.isPlaying) sharedExoPlayer.play()
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> {
                                if (sharedExoPlayer.isPlaying) sharedExoPlayer.pause()
                                true
                            }
                            android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                                if (sharedExoPlayer.isPlaying) sharedExoPlayer.pause() else sharedExoPlayer.play()
                                true
                            }
                            android.view.KeyEvent.KEYCODE_VOLUME_MUTE,
                            android.view.KeyEvent.KEYCODE_MUTE -> {
                                if (sharedExoPlayer.volume > 0f) {
                                    sharedExoPlayer.volume = 0f
                                    fullscreenOsdText = "MUDO"
                                    fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.VolumeOff
                                } else {
                                    sharedExoPlayer.volume = 1f
                                    fullscreenOsdText = "SOM RESTAURADO"
                                    fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.VolumeUp
                                }
                                showFullscreenOsd = true
                                true
                            }
                            android.view.KeyEvent.KEYCODE_BACK -> {
                                if (showFullscreenTracks) {
                                    showFullscreenTracks = false
                                    true
                                } else if (showFullscreenEpisodes) {
                                    showFullscreenEpisodes = false
                                    showFullscreenControls = true
                                    true
                                } else if (showFullscreenControls) {
                                    showFullscreenControls = false
                                    try { fullscreenFocusRequester.requestFocus() } catch (_: Exception) {}
                                    true
                                } else {
                                    onCloseFullscreen()
                                    true
                                }
                            }
                            else -> false
                        }
                    }
                } else false
            }
            .focusable()
    ) {
        AndroidView(
            factory = { ctx ->
                androidx.media3.ui.PlayerView(ctx).apply {
                    player = sharedExoPlayer
                    useController = false
                    resizeMode = fullscreenResizeMode
                    isFocusable = false
                    isFocusableInTouchMode = false
                }
            },
            update = { view ->
                view.player = sharedExoPlayer
                view.resizeMode = fullscreenResizeMode
            },
            modifier = Modifier.fillMaxSize()
        )

        // Controles completos do Player
        com.mplayer.pro.player.components.PlayerControlsOverlay(
            exoPlayer = sharedExoPlayer,
            isVisible = showFullscreenControls,
            title = item.title ?: "",
            posterUrl = item.posterUrl ?: "",
            contentKind = if (isSeries) "series" else "movie",
            hasEpisodes = hasEpisodes,
            hasNextEpisode = nextEp != null,
            onNextEpisodeClick = if (nextEp != null) { { playNextEpisode() } } else null,
            aspectRatioText = fullscreenAspectRatioLabel,
            onAspectRatioClick = {
                fullscreenResizeMode = when (fullscreenResizeMode) {
                    androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
                    androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                    else -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
                }
            },
            onVisibilityChange = { showFullscreenControls = it },
            onBackClick = onCloseFullscreen,
            onEpisodesClick = {
                showFullscreenEpisodes = true
                showFullscreenControls = false
            },
            onSettingsClick = {
                showFullscreenTracks = true
                showFullscreenControls = false
            }
        )

        if (showFullscreenTracks) {
            com.mplayer.pro.player.components.TrackSelectorDialog(
                exoPlayer = sharedExoPlayer,
                onDismiss = { showFullscreenTracks = false }
            )
        }

        if (showFullscreenEpisodes && epHelper != null) {
            val allEpisodes = episodesMap.values.flatten()
            val initialEpId = currentPlayingEpisodeId
                ?: allEpisodes.firstOrNull()?.let { epHelper.buildEpisodePlaybackItem(it, 0).id }
                ?: item.id
            com.mplayer.pro.player.components.PlayerEpisodeSelectorOverlay(
                title = item.title ?: "",
                backdropUrl = item.backdropUrl ?: item.posterUrl ?: "",
                seasons = seasons,
                episodesMap = episodesMap,
                currentEpisodeId = initialEpId,
                historyByEpisodeId = episodesHistory,
                getEpisodePlayerId = { ep -> epHelper.buildEpisodePlaybackItem(ep, 0).id },
                onDismiss = {
                    showFullscreenEpisodes = false
                    showFullscreenControls = true
                },
                onPlayEpisode = { ep, startPos ->
                    showFullscreenEpisodes = false
                    showNextEpisodePrompt = false
                    userDismissedNextPrompt = false
                    val epItem = epHelper.buildEpisodePlaybackItem(ep, 0)
                    val stream = epItem.streamUrl
                    if (!stream.isNullOrBlank()) {
                        currentPlayingEpisodeId = epItem.id
                        sharedExoPlayer.setMediaItem(androidx.media3.common.MediaItem.fromUri(stream))
                        if (startPos > 0) {
                            sharedExoPlayer.seekTo(startPos)
                        } else {
                            sharedExoPlayer.seekTo(0L)
                        }
                        sharedExoPlayer.prepare()
                        sharedExoPlayer.play()
                        fullscreenOsdText = epHelper.getEpisodeTitle(ep)
                        fullscreenOsdIcon = androidx.compose.material.icons.Icons.Default.PlayArrow
                        showFullscreenOsd = true
                    }
                }
            )
        }

        if (showFullscreenOsd && !showFullscreenControls) {
            com.mplayer.pro.player.components.TransientPlaybackOsd(
                text = fullscreenOsdText,
                icon = fullscreenOsdIcon,
                modifier = Modifier.align(Alignment.Center)
            )
        }

        // Card Flutuante CinemaCore de Próximo Episódio (Aviso nos últimos 15 segundos)
        if (showNextEpisodePrompt && nextEp != null && epHelper != null) {
            com.mplayer.pro.player.components.CinemaCoreNextEpisodeCard(
                episodeCode = epHelper.getEpisodeCode(nextEp),
                episodeTitle = epHelper.getEpisodeTitle(nextEp),
                posterUrl = epHelper.getEpisodePoster(nextEp),
                countdownSeconds = nextEpisodeCountdown,
                onWatchNow = {
                    showNextEpisodePrompt = false
                    playNextEpisode()
                },
                onDismiss = {
                    showNextEpisodePrompt = false
                    userDismissedNextPrompt = true
                    try { fullscreenFocusRequester.requestFocus() } catch (_: Exception) {}
                },
                onDisableAutoplay = {
                    showNextEpisodePrompt = false
                    userDismissedNextPrompt = true
                    com.mplayer.pro.core.utils.SessionManager.setAutoplayNextEpisode(false)
                    isAutoPlayEnabled = false
                    try { fullscreenFocusRequester.requestFocus() } catch (_: Exception) {}
                },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 40.dp, bottom = if (showFullscreenControls) 130.dp else 40.dp)
            )
        }
    }
}

// ============================================================
// SHELF KIND
// ============================================================
private enum class ShelfKind { Episodes, Collection, Recommendations, Cast }

// ============================================================
// RESUME SUMMARY — fiel ao Web .resumeSummary (Parou em X • Faltam Y min)
// ============================================================
@Composable
private fun ResumeSummary(savedHistory: HistoryEntity?) {
    val pos = savedHistory?.position ?: 0L
    val dur = savedHistory?.duration ?: 0L
    if (dur <= 0) return
    val percent = if (dur > 0) ((pos.toFloat() / dur.toFloat()) * 100f) else 0f
    if (percent <= 0f || percent >= 95f) return

    val stoppedAt = "Parou em ${formatProgressTime((pos / 1000).toInt())}"
    val remainingMin = maxOf(1, Math.ceil(((dur - pos).toDouble() / 1000.0) / 60.0).toInt())
    val remaining = "Faltam $remainingMin min"

    Row(
        modifier = Modifier
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(9.dp))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(9.dp))
            .background(
                Brush.linearGradient(
                    listOf(accentColor().copy(alpha = 0.13f), Color(0xFF0C0C0C).copy(alpha = 0.78f))
                )
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "↺", color = accentColor(), fontSize = 16.sp, fontWeight = FontWeight.Black,
            modifier = Modifier
                .size(25.dp)
                .clip(CircleShape)
                .border(1.dp, accentColor().copy(alpha = 0.55f), CircleShape),
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.width(14.dp))
        Text(stoppedAt, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(14.dp))
        Text("•", color = Color.White.copy(alpha = 0.16f), fontSize = 15.sp)
        Spacer(Modifier.width(14.dp))
        Text(remaining, color = Color.White.copy(alpha = 0.78f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

private fun formatProgressTime(seconds: Int): String {
    val safe = maxOf(0, seconds)
    val h = safe / 3600
    val m = (safe % 3600) / 60
    val s = safe % 60
    return if (h > 0) "$h:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    else "$m:${s.toString().padStart(2, '0')}"
}

// ============================================================
// PREVIEW PANEL — fiel ao Web .autoPreviewWrapper (16:9) + badge
// CORREÇÃO: Preview robusto para Android TV - fallback visual melhorado
// ============================================================
@Composable
private fun PreviewPanel(
    trailerVideoId: String?,
    contentPreviewUrl: String?,
    backdropUrl: String?,
    posterUrl: String?,
    playerOverride: androidx.media3.exoplayer.ExoPlayer? = null,
    isDetached: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black)
            .border(1.5.dp, accentColor().copy(alpha = 0.5f), RoundedCornerShape(12.dp))
    ) {
        // CAMADA 1: Imagem de fundo (backdrop ou poster) - sempre mostra se disponível
        val backgroundImage = backdropUrl?.takeIf { it.isNotBlank() } ?: posterUrl?.takeIf { it.isNotBlank() }
        if (backgroundImage != null) {
            MaxxImage(
                modelPath = backgroundImage,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                isBackdrop = true
            )
        }

        // CAMADA 2: Vídeo de trailer ou preview (sobrepostos à imagem)
        var previewHasError by remember(contentPreviewUrl) { mutableStateOf(false) }

        if (!trailerVideoId.isNullOrBlank() && (contentPreviewUrl.isNullOrBlank() || previewHasError)) {
            YouTubePreviewPlayer(
                videoId = trailerVideoId,
                modifier = Modifier.fillMaxSize()
            )
        } else if (!contentPreviewUrl.isNullOrBlank() && !previewHasError) {
            AutoPreviewPlayer(
                url = contentPreviewUrl,
                modifier = Modifier.fillMaxSize(),
                playerOverride = playerOverride,
                isDetached = isDetached,
                onError = { previewHasError = true }
            )
        } else if (backgroundImage == null) {
            // Fallback visual quando não tem imagem nem vídeo
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF1A1A1A), Color(0xFF050505))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text("🎬", fontSize = 48.sp, color = Color.White.copy(alpha = 0.3f))
            }
        }

        // CAMADA 3: Gradiente sobre tudo (Web .previewGradient)
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(Color.Transparent, Color(0xFF050505).copy(alpha = 0.4f))
                    )
                )
        )

        // CAMADA 4: Badges
        // Selo PREVIEW (Web .previewSourceBadge) — SÓ aparece sem trailer
        if (trailerVideoId.isNullOrBlank()) {
            Text(
                text = "PREVIEW",
                color = Color.White.copy(alpha = 0.88f),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = 12.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.Black.copy(alpha = 0.62f))
                    .border(1.dp, accentColor().copy(alpha = 0.48f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // Badge MAXX (Web .cardBrandBadge / .previewBrandBadge)
        Image(
            painter = painterResource(id = com.mplayer.pro.R.drawable.maxxplay),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 12.dp, end = 12.dp)
                .size(width = 58.dp, height = 26.dp)
                .clip(RoundedCornerShape(7.dp))
                .background(Color.Black.copy(alpha = 0.52f))
                .border(1.dp, accentColor().copy(alpha = 0.42f), RoundedCornerShape(7.dp))
        )
    }
}

// ============================================================
// YOUTUBE PREVIEW PLAYER — WebView otimizado para Android TV
// CORREÇÃO: Configurações melhoradas para autoplay em TV Box
// ============================================================
@Composable
private fun YouTubePreviewPlayer(
    videoId: String,
    modifier: Modifier = Modifier
) {
    val previewHtml = remember(videoId) {
        """
        <!DOCTYPE html>
        <html>
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                html, body { width: 100%; height: 100%; overflow: hidden; background: #000; }
                iframe { width: 100%; height: 100%; border: none; position: absolute; top: 0; left: 0; }
            </style>
        </head>
        <body>
            <iframe 
                src="https://www.youtube.com/embed/$videoId?autoplay=1&mute=1&controls=0&modestbranding=1&rel=0&loop=1&playlist=$videoId&playsinline=1" 
                allow="autoplay; encrypted-media" 
                frameborder="0">
            </iframe>
        </body>
        </html>
        """.trimIndent()
    }
    
    val context = LocalContext.current
    val webView = remember(videoId) {
        WebView(context).apply {
            setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
            isFocusable = false
            isFocusableInTouchMode = false
            
            webChromeClient = object : WebChromeClient() {
                override fun onShowCustomView(view: android.view.View?, callback: CustomViewCallback?) {
                    super.onShowCustomView(view, callback)
                }
            }
            
            webViewClient = WebViewClient()
            
            settings.apply {
                javaScriptEnabled = true
                mediaPlaybackRequiresUserGesture = false
                domStorageEnabled = true
                loadWithOverviewMode = true
                useWideViewPort = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
            }
            
            val wv = this
            CookieManager.getInstance().apply {
                setAcceptCookie(true)
                setAcceptThirdPartyCookies(wv, true)
            }
            
            loadDataWithBaseURL(
                "https://www.youtube.com",
                previewHtml,
                "text/html",
                "UTF-8",
                null
            )
        }
    }
    
    DisposableEffect(videoId) {
        onDispose {
            webView.destroy()
        }
    }
    
    AndroidView(
        modifier = modifier,
        factory = { webView },
        update = {}
    )
}

// ============================================================
// DETAIL ACTION BUTTON — fiel ao Web .btnPrimary/.btnContinue/.btnSecondary
// Web .btnPill: badge circular com quantidade (min-width 22px, height 22px, radius 999px)
// ============================================================
@Composable
fun DetailActionButton(
    text: String,
    subtitle: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    isContinue: Boolean = false,
    isDisabled: Boolean = false,
    pillText: String? = null,
    badges: List<String> = emptyList(),
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val focusGlowColor = accentColor()

    // Acabamento premium: grafite translúcido com leve efeito de vidro
    val containerColor = when {
        isDisabled -> Brush.linearGradient(listOf(Color(0x1F222834), Color(0x1F1A202A)))
        isFocused -> Brush.linearGradient(
            listOf(
                accentColor().copy(alpha = 0.28f),
                Color(0x40252D3C)
            )
        )
        isContinue -> Brush.linearGradient(
            listOf(
                accentColor().copy(alpha = 0.22f),
                Color(0x2EFFFFFF)
            )
        )
        else -> Brush.linearGradient(
            listOf(
                Color(0x2E2C3342),
                Color(0x1C1C222E)
            )
        )
    }

    val borderColor = when {
        isDisabled -> Color.White.copy(alpha = 0.08f)
        isFocused -> accentColor()
        isContinue -> accentColor().copy(alpha = 0.65f)
        else -> Color.White.copy(alpha = 0.16f)
    }

    val contentAlpha = if (isDisabled) 0.45f else 1.0f

    Box(
        modifier = modifier
            .onFocusChanged { isFocused = it.isFocused }
            .drawBehind {
                if (isFocused && !isDisabled) {
                    val focusColor = focusGlowColor
                    val outSteps = 5
                    for (i in outSteps downTo 1) {
                        val spread = 2.dp.toPx() * i
                        val alpha = (1f - (i.toFloat() / (outSteps + 1))) * 0.45f
                        drawRoundRect(
                            color = focusColor.copy(alpha = alpha),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx() + spread, 8.dp.toPx() + spread),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(containerColor)
            .border(
                width = if (isFocused && !isDisabled) 2.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(enabled = !isDisabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.alpha(contentAlpha)
        ) {
            if (icon != null) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (isFocused && !isDisabled) accentColor() else Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            Column {
                Text(
                    text,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        subtitle,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (badges.isNotEmpty()) {
                badges.forEach { badgeText ->
                    Spacer(Modifier.width(6.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .border(
                                0.8.dp,
                                if (isFocused) accentColor().copy(alpha = 0.7f) else Color.White.copy(alpha = 0.35f),
                                RoundedCornerShape(4.dp)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
            // Web .btnPill — badge com quantidade (equiv. a .btnPill do Web)
            if (pillText != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    pillText,
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 22.dp, minHeight = 22.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(accentColor().copy(alpha = 0.28f))
                        .border(1.dp, accentColor().copy(alpha = 0.7f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
    }
}

// ============================================================
// EPISODE LANDSCAPE CARD — fiel ao Web .episodeLandscapeCard
// ============================================================
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EpisodeLandscapeCard(
    episode: XtreamEpisode,
    focused: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    onFocusedChanged: (Boolean, IntOffset, IntOffset) -> Unit = { _, _, _ -> },
    progressPercent: Int = 0,
    isResume: Boolean = false,
    isNextUp: Boolean = false,
    title: String? = null,
    poster: String? = null,
    meta: String? = null,
    description: String? = null,
    codeText: String? = null
) {
    var isLocalFocused by remember { mutableStateOf(false) }
    val isFocusedNow = isLocalFocused || focused
    val thumbUrl = poster?.takeIf { it.isNotBlank() }
    val epTitle = title ?: episode.title?.takeIf { it.isNotBlank() } ?: "Episódio ${episode.episode_num}"

    Box(
        modifier = modifier
            .width(280.dp)
            .onFocusChanged {
                isLocalFocused = it.isFocused
                if (!it.isFocused) {
                    onFocusedChanged(false, IntOffset.Zero, IntOffset.Zero)
                }
            }
            .onGloballyPositioned { coordinates ->
                if (isLocalFocused) {
                    onFocusedChanged(
                        true,
                        IntOffset(coordinates.positionInRoot().x.toInt(), coordinates.positionInRoot().y.toInt()),
                        IntOffset(coordinates.size.width, coordinates.size.height)
                    )
                }
            }
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .focusable()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(158.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF101010))
                    .border(if (isFocusedNow) 3.dp else 1.dp, if (isFocusedNow) accentColor() else Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
            ) {
                if (thumbUrl != null) {
                    MaxxImage(modelPath = thumbUrl, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                } else {
                    Box(Modifier.fillMaxSize().background(Color(0xFF202020)), contentAlignment = Alignment.Center) {
                        Text("▶", color = Color.White, fontSize = 28.sp)
                    }
                }
                Box(Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(alpha = 0.55f)))
                ))
                Text(
                    "E${episode.episode_num}",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                )
                Image(
                    painter = painterResource(id = com.mplayer.pro.R.drawable.maxxplay),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp)
                )
                val isWatched = progressPercent >= 95
                if (isWatched) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 8.dp, end = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF16A34A).copy(alpha = 0.90f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "ASSISTIDO",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else if (isResume) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 8.dp, end = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(accentColor().copy(alpha = 0.85f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "CONTINUAR ASSISTINDO",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                } else if (isNextUp) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(bottom = 8.dp, end = 8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF0D6EFD).copy(alpha = 0.90f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "PRÓXIMO",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                if (progressPercent > 0) {
                    Box(Modifier.fillMaxWidth().height(3.dp).align(Alignment.TopCenter).background(Color.White.copy(alpha = 0.2f))) {
                        Box(
                            Modifier
                                .fillMaxWidth(progressPercent.coerceIn(0, 100) / 100f)
                                .fillMaxHeight()
                                .background(if (isWatched) Color(0xFF22C55E) else accentColor())
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                epTitle,
                color = Color.White.copy(alpha = 0.9f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            if (!meta.isNullOrBlank()) {
                Text(
                    meta,
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
            }
        }
    }
}

// ============================================================
// RECOMMENDATION POSTER CARD — fiel ao Web .similarCard
// CORREÇÃO: Fallback visual melhorado para pôsteres sem imagem
// ============================================================
@Composable
fun RecommendationPosterCard(
    item: ContentItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onFocusedChanged: (Boolean, IntOffset, IntOffset) -> Unit = { _, _, _ -> }
) {
    var isFocused by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .width(128.dp)
            .onFocusChanged {
                isFocused = it.isFocused
                if (!it.isFocused) {
                    onFocusedChanged(false, IntOffset.Zero, IntOffset.Zero)
                }
            }
            .onGloballyPositioned { coordinates ->
                if (isFocused) {
                    onFocusedChanged(
                        true,
                        IntOffset(coordinates.positionInRoot().x.toInt(), coordinates.positionInRoot().y.toInt()),
                        IntOffset(coordinates.size.width, coordinates.size.height)
                    )
                }
            }
            .clickable(onClick = onClick)
            .focusable()
    ) {
        Box(
            modifier = Modifier
                .width(128.dp)
                .height(184.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF101010))
                .border(if (isFocused) 3.dp else 1.dp, if (isFocused) accentColor() else Color.White.copy(alpha = 0.1f), RoundedCornerShape(8.dp))
        ) {
            // CORREÇÃO: Tenta posterUrl, depois backdropUrl, depois fallback
            val imageUrl = item.posterUrl?.takeIf { it.isNotBlank() } ?: item.backdropUrl?.takeIf { it.isNotBlank() }
            if (imageUrl != null) {
                MaxxImage(modelPath = imageUrl, contentDescription = item.title, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                // Fallback visual: gradiente com ícone e título
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF1A1A1A), Color(0xFF0A0A0A))
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🎬", fontSize = 32.sp)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            item.title ?: "Título",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
            Image(
                painter = painterResource(id = com.mplayer.pro.R.drawable.maxxplay),
                contentDescription = null,
                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp)
            )
        }
        Spacer(Modifier.height(7.dp))
        Text(item.title ?: "Título", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
    }
}

// ============================================================
// ACTOR CARD — fiel ao Web .actorCard (avatar redondo)
// ============================================================
@Composable
fun ActorCard(
    actor: TmdbCast,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onFocusedChanged: (Boolean, IntOffset, IntOffset) -> Unit = { _, _, _ -> }
) {
    var isFocused by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .width(136.dp)
            .onFocusChanged {
                isFocused = it.isFocused
                if (!it.isFocused) {
                    onFocusedChanged(false, IntOffset.Zero, IntOffset.Zero)
                }
            }
            .onGloballyPositioned { coordinates ->
                if (isFocused) {
                    onFocusedChanged(
                        true,
                        IntOffset(coordinates.positionInRoot().x.toInt(), coordinates.positionInRoot().y.toInt()),
                        IntOffset(coordinates.size.width, coordinates.size.height)
                    )
                }
            }
            .clickable(onClick = onClick)
            .focusable()
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(Color(0xFF202020))
                .border(if (isFocused) 3.dp else 0.dp, accentColor(), CircleShape)
        ) {
            if (!actor.profile_path.isNullOrBlank()) {
                MaxxImage(
                    modelPath = "https://image.tmdb.org/t/p/w200${actor.profile_path}",
                    contentDescription = actor.name,
                    modifier = Modifier.size(100.dp),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("👤", fontSize = 28.sp) }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(actor.name ?: "Ator", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (!actor.character.isNullOrBlank()) {
            Text(actor.character, color = Color.Gray, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ============================================================
// Dialogs (PlayerSelector / Sources) — fiel ao Web
// ============================================================
@Composable
private fun PlayerSelectorDialog(onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80)
        runCatching { firstFocus.requestFocus() }
    }

    val engines = listOf(
        "ExoPlayer" to "Padrão Android TV • Mais rápido e estável",
        "LibVLC" to "Alta compatibilidade • Áudio AC3/DTS/MKV",
        "IjkPlayer" to "Alternativo FFmpeg • Streams pesados",
        "System Player" to "Motor nativo da TV Box"
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0E1118),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .widthIn(min = 460.dp, max = 620.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "MUDAR PLAYER • MOTOR DE REPRODUÇÃO",
                    color = accentColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = "Escolha outro motor se o conteúdo estiver sem áudio ou travando:",
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp
                )

                engines.forEachIndexed { idx, (engine, desc) ->
                    DetailActionButton(
                        text = engine.uppercase(),
                        subtitle = desc,
                        icon = Icons.Default.PlayCircle,
                        isContinue = idx == 0,
                        onClick = { onSelect(engine) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    DetailActionButton(
                        text = "FECHAR",
                        isContinue = false,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun SourcesSelectorDialog(
    servers: List<DetailsViewModel.ServerOptionItem>,
    onDismiss: () -> Unit,
    onSelectServer: (Int) -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(servers.size) {
        kotlinx.coroutines.delay(80)
        runCatching {
            if (servers.isNotEmpty()) firstFocus.requestFocus() else closeFocus.requestFocus()
        }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0E1118),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .widthIn(min = 460.dp, max = 620.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "+ FONTES • SERVIDORES DE ORIGEM",
                    color = accentColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = if (servers.size <= 1) {
                        "Nenhum outro servidor físico disponível para esta obra."
                    } else {
                        "Escolha o servidor físico de origem para esta mídia:"
                    },
                    color = Color.White.copy(alpha = 0.78f),
                    fontSize = 14.sp
                )

                servers.forEachIndexed { idx, s ->
                    DetailActionButton(
                        text = s.label.ifBlank { "Servidor ${s.serverId}" }.uppercase(),
                        subtitle = "${s.streamCount} variante(s) de qualidade",
                        pillText = if (s.isCurrent) "ATIVO" else null,
                        icon = if (s.isCurrent) Icons.Default.Check else Icons.Default.CloudQueue,
                        isContinue = s.isCurrent,
                        onClick = { if (!s.isCurrent) onSelectServer(s.serverId) else onDismiss() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    DetailActionButton(
                        text = "FECHAR",
                        isContinue = false,
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocus)
                    )
                }
            }
        }
    }
}

// ============================================================
// HELPERS
// ============================================================
@Composable
private fun accentColor(): Color {
    return LocalDynamicColors.current.focus
}

private fun ratingFor(item: ContentItem): String {
    val r = item.rating
    val n = r?.toDoubleOrNull()
    return if (n != null) "★ ${"%.1f".format(n)}" else "★ 8.5"
}

private fun lerp(start: androidx.compose.ui.unit.Dp, stop: androidx.compose.ui.unit.Dp, fraction: Float): androidx.compose.ui.unit.Dp {
    return androidx.compose.ui.unit.Dp(start.value + (stop.value - start.value) * fraction)
}

// ============================================================
// METADATA BADGES & FLOATING QUALITY / LANGUAGE SELECTOR
// ============================================================

internal data class SpecBadgeItem(
    val text: String,
    val textColor: Color,
    val borderColor: Color,
    val bgColor: Color
)

internal data class QualityOptionItem(
    val id: String,
    val mainLabel: String,     // "4K", "Full HD", "HD", "SD"
    val subLabel: String,      // "UHD", "1080p", "720p", "480p"
    val audioLabel: String,    // "DUB", "LEG", "DUAL"
    val isAvailable: Boolean = true,
    val streamUrl: String? = null
)

private fun extractMetadataSpecBadges(item: ContentItem): List<SpecBadgeItem> {
    val titleUpper = (item.title ?: "").uppercase()
    val descUpper = (item.description ?: item.overview ?: "").uppercase()
    val qualityUpper = (item.quality ?: "").uppercase()
    val variantsUpper = item.variants.joinToString(" ") { "${it.title.uppercase()} ${it.streamUrl.uppercase()}" }
    val combined = "$titleUpper $descUpper $qualityUpper $variantsUpper"

    val badges = mutableListOf<SpecBadgeItem>()

    // Resolução estritamente comprovada por metadados reais ou variantes
    if (combined.contains("4K") || combined.contains("2160") || combined.contains("UHD")) {
        badges.add(SpecBadgeItem("4K", Color(0xFFFFB300), Color(0xFFFFB300).copy(alpha = 0.6f), Color(0x22FFB300)))
        badges.add(SpecBadgeItem("UHD", Color(0xFFE2E8F0), Color(0xFF94A3B8).copy(alpha = 0.5f), Color(0x1AFFFFFF)))
    }
    if (combined.contains("1080") || combined.contains("FHD") || combined.contains("FULL HD")) {
        badges.add(SpecBadgeItem("FHD", Color(0xFFE2E8F0), Color(0xFF94A3B8).copy(alpha = 0.5f), Color(0x1AFFFFFF)))
        badges.add(SpecBadgeItem("1080p", Color(0xFFCBD5E1), Color(0xFF64748B).copy(alpha = 0.4f), Color(0x1AFFFFFF)))
    } else if (combined.contains("720") || combined.contains("HD")) {
        badges.add(SpecBadgeItem("HD", Color(0xFFE2E8F0), Color(0xFF94A3B8).copy(alpha = 0.5f), Color(0x1AFFFFFF)))
    }

    // HDR estritamente comprovado
    if (combined.contains("HDR") || combined.contains("HDR10") || combined.contains("DOLBY VISION") || combined.contains("DV")) {
        badges.add(SpecBadgeItem("HDR", Color(0xFFF59E0B), Color(0xFFF59E0B).copy(alpha = 0.6f), Color(0x22F59E0B)))
    }

    // Áudio / Legenda estritamente comprovados
    if (combined.contains("DUAL")) {
        badges.add(SpecBadgeItem("DUAL", Color(0xFFA855F7), Color(0xFFA855F7).copy(alpha = 0.6f), Color(0x229333EA)))
        badges.add(SpecBadgeItem("DUB", Color(0xFFE2E8F0), Color(0xFF94A3B8).copy(alpha = 0.5f), Color(0x1AFFFFFF)))
        badges.add(SpecBadgeItem("LEG", Color(0xFF38BDF8), Color(0xFF38BDF8).copy(alpha = 0.6f), Color(0x220284C7)))
    } else {
        if (combined.contains("DUB") || combined.contains("DUBLADO")) {
            badges.add(SpecBadgeItem("DUB", Color(0xFFE2E8F0), Color(0xFF94A3B8).copy(alpha = 0.5f), Color(0x1AFFFFFF)))
        }
        if (combined.contains("LEG") || combined.contains("LEGENDADO")) {
            badges.add(SpecBadgeItem("LEG", Color(0xFF38BDF8), Color(0xFF38BDF8).copy(alpha = 0.6f), Color(0x220284C7)))
        }
    }

    return badges
}

@Composable
private fun DetailsMetadataInfoBar(
    item: ContentItem,
    ratingText: String,
    platformLogoUrl: String? = null,
    platformName: String? = null,
    ageRating: String? = null,
    runtimeText: String? = null,
    modifier: Modifier = Modifier
) {
    val yearText = item.year?.takeIf { it.isNotBlank() }
        ?: item.releaseYear?.takeIf { it.isNotBlank() }
        ?: "2026"
    val badges = remember(item.id, item.title, item.quality, item.variants) { extractMetadataSpecBadges(item) }
    val effectivePlatformLogo = platformLogoUrl?.takeIf { it.isNotBlank() } ?: item.platformLogo?.takeIf { it.isNotBlank() }

    val logoInfinite = androidx.compose.animation.core.rememberInfiniteTransition(label = "platform_logo_fx")
    val glowAlpha by logoInfinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1600),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val logoScale by logoInfinite.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.05f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1600),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "logo_scale"
    )

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Rating Badge (Pílula Azul com texto em destaque, fiel à imagem de referência)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF0D6EFD))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = ratingText,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.width(6.dp))

        // Ano de Lançamento
        Text(
            text = yearText,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )

        // Classificação indicativa oficial (TMDB)
        if (!ageRating.isNullOrBlank()) {
            val certColor = when (ageRating.uppercase()) {
                "L", "0", "G", "TV-G", "TV-Y" -> Color(0xFF16A34A)
                "10", "PG", "TV-Y7" -> Color(0xFF0284C7)
                "12", "PG-13", "TV-PG" -> Color(0xFFEAB308)
                "14", "TV-14" -> Color(0xFFEA580C)
                "16", "R" -> Color(0xFFDC2626)
                "18", "NC-17", "TV-MA" -> Color(0xFF18181B)
                else -> Color(0xFF334155)
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(certColor)
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(
                    text = ageRating.uppercase(),
                    color = if (ageRating == "12") Color.Black else Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Duração / Temporadas
        if (!runtimeText.isNullOrBlank()) {
            Text(
                text = runtimeText,
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Logo da Plataforma / Network (TMDB) ao lado do ano com efeito visual luminoso
        if (effectivePlatformLogo != null) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    }
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                Color(0xFFE2E8F0).copy(alpha = 0.86f)
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        color = accentColor().copy(alpha = glowAlpha),
                        shape = RoundedCornerShape(7.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                MaxxImage(
                    modelPath = effectivePlatformLogo,
                    contentDescription = platformName ?: "Plataforma",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .height(16.dp)
                        .widthIn(min = 24.dp, max = 72.dp)
                )
            }
        }

        // Badges técnicos reais estilizados
        if (badges.isNotEmpty()) {
            Spacer(Modifier.width(6.dp))
            badges.forEach { badge ->
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.dp))
                        .border(1.dp, badge.borderColor, RoundedCornerShape(5.dp))
                        .background(badge.bgColor)
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badge.text,
                        color = badge.textColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        // Informações complementares reais (duração, classificação indicativa, gêneros)
        val durationText = item.duration?.takeIf { it.isNotBlank() }
        if (durationText != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = durationText,
                color = Color.White.copy(alpha = 0.75f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )
        }

        val certText = item.certification?.takeIf { it.isNotBlank() }
        if (certText != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = certText,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (item.genres.isNotEmpty()) {
            val genreSummary = item.genres.take(2).joinToString(", ")
            Spacer(Modifier.width(6.dp))
            Text(
                text = genreSummary,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal
            )
        }
    }
}

private fun resolveQualityOptions(item: ContentItem): List<QualityOptionItem> {
    val result = mutableListOf<QualityOptionItem>()
    val seenCombos = mutableSetOf<String>()
    val seenStreams = mutableSetOf<String>()

    fun parseVariant(id: String, title: String, streamUrl: String): QualityOptionItem {
        val titleUpper = title.uppercase()
        val (main, sub) = when {
            titleUpper.contains("4K") || titleUpper.contains("2160") || titleUpper.contains("UHD") -> "4K" to "UHD"
            titleUpper.contains("1080") || titleUpper.contains("FHD") || titleUpper.contains("FULL HD") -> "Full HD" to "1080p"
            titleUpper.contains("720") || titleUpper.contains("HD") -> "HD" to "720p"
            titleUpper.contains("480") || titleUpper.contains("SD") -> "SD" to "480p"
            else -> "Full HD" to "1080p"
        }
        val audio = when {
            titleUpper.contains("DUAL") || (titleUpper.contains("DUB") && titleUpper.contains("LEG")) -> "DUAL"
            titleUpper.contains("[L]") || titleUpper.contains("(LEG)") || titleUpper.contains("- LEG") || titleUpper.contains("LEG") || titleUpper.contains("LEGENDADO") -> "LEG"
            titleUpper.contains("DUB") || titleUpper.contains("DUBLADO") -> "DUB"
            else -> "DUB"
        }
        return QualityOptionItem(
            id = id,
            mainLabel = main,
            subLabel = sub,
            audioLabel = audio,
            isAvailable = true,
            streamUrl = streamUrl
        )
    }

    // 1. Variantes reais registradas em item.variants (todas as fontes canônicas da obra)
    for ((idx, v) in item.variants.withIndex()) {
        val url = v.streamUrl
        if (!url.isNullOrBlank() && seenStreams.add(url)) {
            val variantId = v.id.takeIf { it.isNotBlank() } ?: "variant_$idx"
            val parsed = parseVariant(variantId, v.title, url)
            val comboKey = "${parsed.mainLabel}_${parsed.subLabel}_${parsed.audioLabel}"
            if (seenCombos.add(comboKey)) {
                result.add(parsed)
            }
        }
    }

    // 2. Se a fonte do item atual ainda não foi incluída, adiciona-a para garantir a presença da fonte de abertura
    val currentUrl = item.streamUrl
    if (!currentUrl.isNullOrBlank() && seenStreams.add(currentUrl)) {
        val qualityUpper = (item.quality ?: "").uppercase()
        val titleUpper = (item.title ?: "").uppercase()
        val combined = "$titleUpper $qualityUpper"
        val parsed = parseVariant(item.id, combined, currentUrl)
        val comboKey = "${parsed.mainLabel}_${parsed.subLabel}_${parsed.audioLabel}"
        if (seenCombos.add(comboKey)) {
            result.add(0, parsed)
        }
    }

    return result
}

/**
 * REGRA DEFINITIVA DE SELEÇÃO:
 * Full HD 1080p DUBLADO (ou DUAL) é o padrão prioritário.
 * Fallback hierárquico determinístico para outra opção real quando 1080p DUB não existir.
 */
private fun calculateDefaultQualityIndex(options: List<QualityOptionItem>): Int {
    if (options.isEmpty()) return 0

    // 1. Full HD 1080p DUB (ou DUAL)
    val fhdDubIndex = options.indexOfFirst { opt ->
        (opt.subLabel == "1080p" || opt.mainLabel == "Full HD") &&
        (opt.audioLabel == "DUB" || opt.audioLabel == "DUAL")
    }
    if (fhdDubIndex >= 0) return fhdDubIndex

    // 2. Full HD 1080p (qualquer áudio)
    val fhdIndex = options.indexOfFirst { opt ->
        opt.subLabel == "1080p" || opt.mainLabel == "Full HD"
    }
    if (fhdIndex >= 0) return fhdIndex

    // 3. Qualquer resolução DUB (ou DUAL)
    val anyDubIndex = options.indexOfFirst { opt ->
        opt.audioLabel == "DUB" || opt.audioLabel == "DUAL"
    }
    if (anyDubIndex >= 0) return anyDubIndex

    // 4. Maior resolução disponível (4K UHD)
    val uhdIndex = options.indexOfFirst { opt ->
        opt.mainLabel == "4K" || opt.subLabel == "UHD" || opt.subLabel == "2160p"
    }
    if (uhdIndex >= 0) return uhdIndex

    // 5. Fallback final: índice 0
    return 0
}

@Composable
private fun FloatingQualityLanguageSelector(
    options: List<QualityOptionItem>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    variantFocusRequesters: List<FocusRequester>,
    primaryActionFocusRequester: FocusRequester,
    onFocusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var focusedIndex by remember { mutableStateOf<Int?>(null) }
    val selectorAccentColor = accentColor()

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
            .background(Color(0xE60E1117))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Text(
            text = "Escolha a qualidade e o idioma",
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal
        )

        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            options.forEachIndexed { index, opt ->
                val isSelected = (index == selectedIndex)
                val isFocused = (focusedIndex == index)

                val requester = variantFocusRequesters.getOrNull(index) ?: remember { FocusRequester() }

                // Diferenciação nítida entre FOCUS (posição do cursor) e SELEÇÃO (versão ativa)
                val cardBorder = when {
                    isFocused -> 2.5.dp to Color.White
                    isSelected -> 1.5.dp to accentColor()
                    else -> 1.dp to Color.White.copy(alpha = 0.12f)
                }

                val cardBg = when {
                    isFocused && isSelected -> accentColor().copy(alpha = 0.35f)
                    isFocused -> Color(0x33FFFFFF)
                    isSelected -> accentColor().copy(alpha = 0.20f)
                    else -> Color(0xFF1B202B).copy(alpha = 0.65f)
                }

                val mainTextColor = when {
                    isSelected -> accentColor()
                    isFocused -> Color.White
                    else -> Color.White.copy(alpha = 0.92f)
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(76.dp)
                        .height(64.dp)
                        .focusRequester(requester)
                        .onFocusChanged { state ->
                            if (state.isFocused) {
                                focusedIndex = index
                                onFocusChanged(true)
                            } else if (focusedIndex == index) {
                                focusedIndex = null
                                onFocusChanged(false)
                            }
                        }
                        .focusProperties {
                            down = primaryActionFocusRequester
                        }
                        .onKeyEvent { keyEvent ->
                            if (keyEvent.type == KeyEventType.KeyUp &&
                                (keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                                 keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_ENTER ||
                                 keyEvent.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER)) {
                                onSelectIndex(index)
                                true
                            } else false
                        }
                        .clickable {
                            // Confirmação explícita da versão ativa (SELEÇÃO e EXECUÇÃO)
                            onSelectIndex(index)
                        }
                        .drawBehind {
                            if (isFocused) {
                                val glowCol = if (isSelected) selectorAccentColor else Color.White
                                val outSteps = 4
                                for (i in outSteps downTo 1) {
                                    val spread = 1.5.dp.toPx() * i
                                    val alpha = (1f - (i.toFloat() / (outSteps + 1))) * 0.40f
                                    drawRoundRect(
                                        color = glowCol.copy(alpha = alpha),
                                        topLeft = Offset(-spread, -spread),
                                        size = Size(size.width + spread * 2f, size.height + spread * 2f),
                                        cornerRadius = CornerRadius(8.dp.toPx() + spread, 8.dp.toPx() + spread),
                                        style = Stroke(width = 1.5.dp.toPx())
                                    )
                                }
                            }
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(cardBg)
                        .border(cardBorder.first, cardBorder.second, RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = opt.mainLabel,
                            color = mainTextColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = opt.subLabel,
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                            if (opt.audioLabel.isNotBlank()) {
                                Text(
                                    text = " • ",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 10.sp
                                )
                                val audioBadgeColor = when (opt.audioLabel) {
                                    "LEG" -> Color(0xFFFFCC00)
                                    "DUAL" -> Color(0xFF4CAF50)
                                    else -> accentColor()
                                }
                                Text(
                                    text = opt.audioLabel,
                                    color = audioBadgeColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun ContentFeedbackDialog(
    title: String,
    initialState: DetailsViewModel.UserFeedbackState,
    onDismiss: () -> Unit,
    onSave: (reaction: String, tags: List<String>, comment: String) -> Unit
) {
    var selectedReaction by remember(initialState) { mutableStateOf(initialState.reaction) }
    var selectedTags by remember(initialState) { mutableStateOf(initialState.tags) }
    var commentText by remember(initialState) { mutableStateOf(initialState.comment) }
    val likeFocusRequester = remember { FocusRequester() }
    val saveFocusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80)
        runCatching { likeFocusRequester.requestFocus() }
    }

    val quickTags = listOf(
        "Excelente!",
        "Ótima dublagem",
        "Recomendo",
        "Áudio/vídeo ruim",
        "Não curti"
    )

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0E1118),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .widthIn(min = 460.dp, max = 600.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "AVALIAR CONTEÚDO",
                    color = accentColor(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Reação no estilo oficial DetailActionButton
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val likeSelected = selectedReaction == "LIKE"
                    val dislikeSelected = selectedReaction == "DISLIKE"

                    DetailActionButton(
                        text = "GOSTEI",
                        icon = Icons.Default.ThumbUp,
                        isContinue = likeSelected,
                        onClick = { selectedReaction = if (likeSelected) "" else "LIKE" },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(likeFocusRequester)
                    )

                    DetailActionButton(
                        text = "NÃO GOSTEI",
                        icon = Icons.Default.ThumbDown,
                        isContinue = dislikeSelected,
                        onClick = { selectedReaction = if (dislikeSelected) "" else "DISLIKE" },
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Comentário rápido (opcional):",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickTags.forEach { tag ->
                        val active = tag in selectedTags
                        DetailActionButton(
                            text = tag.uppercase(),
                            isContinue = active,
                            onClick = {
                                selectedTags = if (active) selectedTags - tag else selectedTags + tag
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = {
                        Text("Escreva sua opinião (opcional)...", color = Color.White.copy(alpha = 0.45f), fontSize = 13.sp)
                    },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = accentColor(),
                        unfocusedBorderColor = Color.White.copy(alpha = 0.22f),
                        cursorColor = accentColor()
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && event.key == Key.DirectionDown) {
                                runCatching { saveFocusRequester.requestFocus() }
                                true
                            } else {
                                false
                            }
                        }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DetailActionButton(
                        text = "FECHAR",
                        isContinue = false,
                        onClick = onDismiss
                    )
                    Spacer(Modifier.width(10.dp))
                    DetailActionButton(
                        text = "SALVAR",
                        icon = Icons.Default.Check,
                        isContinue = true,
                        onClick = { onSave(selectedReaction, selectedTags, commentText) },
                        modifier = Modifier.focusRequester(saveFocusRequester)
                    )
                }
            }
        }
    }
}

@Composable
private fun TechnicalSheetDialog(
    item: ContentItem,
    ratingText: String,
    richMetadata: com.mplayer.pro.network.repository.TmdbRichMetadata?,
    onGenreClick: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80)
        runCatching { closeFocus.requestFocus() }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0E1118),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .widthIn(min = 520.dp, max = 720.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "FICHA TÉCNICA E SINOPSE COMPLETA",
                    color = accentColor(),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                richMetadata?.tagline?.takeIf { it.isNotBlank() }?.let { tag ->
                    Text(
                        text = "\"$tag\"",
                        color = accentColor().copy(alpha = 0.92f),
                        fontSize = 13.sp,
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }
                Text(
                    text = item.description?.takeIf { it.isNotBlank() } ?: "Nenhuma sinopse disponível.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    lineHeight = 21.sp
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val infoRows = buildList {
                        add("Nota TMDB" to ratingText)
                        item.year?.takeIf { it.isNotBlank() }?.let { add("Ano" to it) }
                        richMetadata?.statusText?.takeIf { it.isNotBlank() }?.let { add("Status" to it) }
                        richMetadata?.ageRating?.takeIf { it.isNotBlank() }?.let { add("Classificação" to it) }
                        richMetadata?.runtimeText?.takeIf { it.isNotBlank() }?.let { add("Duração" to it) }
                        richMetadata?.totalEpisodes?.let { add("Episódios" to "$it episódios") }
                        richMetadata?.budgetText?.takeIf { it.isNotBlank() }?.let { add("Orçamento" to it) }
                        richMetadata?.revenueText?.takeIf { it.isNotBlank() }?.let { add("Bilheteria" to it) }
                        if (!richMetadata?.directors.isNullOrEmpty()) {
                            add((if (item.type == ContentType.SERIES) "Criadores" else "Direção") to richMetadata!!.directors.joinToString(", "))
                        }
                        if (!richMetadata?.studios.isNullOrEmpty()) {
                            add("Estúdio / Rede" to richMetadata!!.studios.joinToString(", "))
                        }
                        if (!richMetadata?.countries.isNullOrEmpty()) {
                            add("País" to richMetadata!!.countries.joinToString(", "))
                        }
                    }
                    infoRows.forEach { (k, v) ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("$k:", color = Color.White.copy(alpha = 0.55f), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            Text(v, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                val genres = richMetadata?.genres ?: emptyList()
                if (genres.isNotEmpty()) {
                    Text(
                        text = "Gêneros (clique para ver títulos no catálogo):",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        genres.forEach { genre ->
                            DetailActionButton(
                                text = genre.uppercase(),
                                isContinue = false,
                                onClick = { onGenreClick(genre) }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    DetailActionButton(
                        text = "FECHAR",
                        isContinue = true,
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocus)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActorFilmographyDialog(
    actor: TmdbCast,
    detail: TmdbPersonDetail?,
    works: List<DetailsViewModel.ActorCreditItem>,
    isLoading: Boolean,
    onWorkClick: (ContentItem) -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80)
        runCatching { closeFocus.requestFocus() }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0E1118),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .widthIn(min = 560.dp, max = 780.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1F2430))
                            .border(1.5.dp, accentColor(), CircleShape)
                    ) {
                        if (!actor.profile_path.isNullOrBlank()) {
                            MaxxImage(
                                modelPath = "https://image.tmdb.org/t/p/w200${actor.profile_path}",
                                contentDescription = actor.name,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "OUTROS TÍTULOS COM ESTE ATOR",
                            color = accentColor(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = actor.name,
                            color = Color.White,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (actor.character.isNotBlank()) {
                            Text(
                                text = "Personagem: ${actor.character}",
                                color = Color.White.copy(alpha = 0.68f),
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                detail?.biography?.takeIf { it.isNotBlank() }?.let { bio ->
                    Text(
                        text = bio,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when {
                    isLoading -> {
                        Text("Buscando títulos no catálogo...", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    works.isEmpty() -> {
                        Text("Nenhum outro título deste ator encontrado no catálogo local.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    else -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(works) { _, work ->
                                val item = work.catalogItem ?: return@itemsIndexed
                                RecommendationPosterCard(
                                    item = item,
                                    onClick = { onWorkClick(item) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    DetailActionButton(
                        text = "FECHAR",
                        isContinue = true,
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocus)
                    )
                }
            }
        }
    }
}

@Composable
private fun GenreCatalogDialog(
    genre: String,
    items: List<ContentItem>,
    isLoading: Boolean,
    onItemClick: (ContentItem) -> Unit,
    onDismiss: () -> Unit
) {
    val closeFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80)
        runCatching { closeFocus.requestFocus() }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0E1118),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .widthIn(min = 560.dp, max = 780.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "GÊNERO NO CATÁLOGO",
                    color = accentColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = genre,
                    color = Color.White,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )

                when {
                    isLoading -> {
                        Text("Buscando títulos de $genre...", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    items.isEmpty() -> {
                        Text("Nenhum outro título encontrado para este gênero.", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    }
                    else -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            itemsIndexed(items) { _, item ->
                                RecommendationPosterCard(
                                    item = item,
                                    onClick = { onItemClick(item) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    DetailActionButton(
                        text = "FECHAR",
                        isContinue = true,
                        onClick = onDismiss,
                        modifier = Modifier.focusRequester(closeFocus)
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtraVideosDialog(
    title: String,
    videos: List<com.mplayer.pro.network.api.TmdbVideo>,
    onVideoClick: (com.mplayer.pro.network.api.TmdbVideo) -> Unit,
    onDismiss: () -> Unit
) {
    val firstFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(80)
        runCatching { firstFocus.requestFocus() }
    }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = Color(0xFF0E1118),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
            modifier = Modifier
                .widthIn(min = 480.dp, max = 660.dp)
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "EXTRAS & TRAILERS",
                    color = accentColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                videos.take(8).forEachIndexed { idx, video ->
                    val typeLabel = when (video.type) {
                        "Trailer" -> "TRAILER"
                        "Teaser" -> "TEASER"
                        "Behind the Scenes" -> "BASTIDORES"
                        "Clip" -> "CENA"
                        else -> video.type.uppercase()
                    }
                    DetailActionButton(
                        text = video.name,
                        subtitle = typeLabel,
                        icon = Icons.Default.PlayCircle,
                        isContinue = idx == 0,
                        onClick = { onVideoClick(video) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (idx == 0) Modifier.focusRequester(firstFocus) else Modifier)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    DetailActionButton(
                        text = "FECHAR",
                        isContinue = false,
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

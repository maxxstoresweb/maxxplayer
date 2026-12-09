package com.mplayer.pro.features.details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.database.entities.HistoryEntity
import com.mplayer.pro.features.homer.XtreamCatalogManager
import android.util.Log
import com.mplayer.pro.network.api.ContentItem
import com.mplayer.pro.network.api.ContentType
import com.mplayer.pro.network.api.TmdbCast
import com.mplayer.pro.network.api.TmdbEpisodeDetail
import com.mplayer.pro.network.api.TmdbSeasonInfo
import com.mplayer.pro.network.api.TmdbTvResponse
import com.mplayer.pro.network.api.XtreamEpisode
import com.mplayer.pro.network.api.XtreamSeason
import com.mplayer.pro.network.api.EpisodeInfo
import org.kodein.di.DIAware
import org.kodein.di.instance
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * [DetailsViewModel] — FIEL ao `page.tsx` da WEB MAXX PLAYER.
 * Resolve o `itemId` (`vod_`, `series_`, `tmdb_`) em um [ContentItem] real,
 * carregando: backdrop/logo TMDB, elenco (credits), similares, temporadas,
 * episódios, histórico de retomada e trailer.
 */
class DetailsViewModel : ViewModel(), DIAware {

    override val di by lazy { (MaxxApplication.instance).di }

    private val xtream: com.mplayer.pro.network.repository.XtreamRepository by instance()
    private val tmdb: com.mplayer.pro.network.repository.TmdbRepository by instance()
    private val db: com.mplayer.pro.database.AppDatabase by instance()
    private val favoritesRepository: com.mplayer.pro.network.repository.FavoritesRepository by instance()
    
    // Catalog Manager compartilhado (B1-A: singleton Kodein — antes era cópia própria)
    private val catalogManager: XtreamCatalogManager by instance()

    private val _isFavorite = MutableStateFlow(false)
    val isFavorite: StateFlow<Boolean> = _isFavorite

    data class UserFeedbackState(
        val reaction: String = "", // "LIKE", "DISLIKE", ""
        val tags: List<String> = emptyList(),
        val comment: String = "",
        val updatedAt: Long = 0L
    )

    private val _userFeedback = MutableStateFlow(UserFeedbackState())
    val userFeedback: StateFlow<UserFeedbackState> = _userFeedback
    private var currentTmdbId: Int? = null

    // B4b (2026-09-04): fontes canônicas da OBRA (content_source WHERE work_id=...). 
    // Cada entry: (fonte, obra é a mesma). Vazio até o backfill conhecer o stream.
    private val _workSources = MutableStateFlow<List<com.mplayer.pro.database.entities.ContentSourceEntity>>(emptyList())
    val workSources: StateFlow<List<com.mplayer.pro.database.entities.ContentSourceEntity>> = _workSources

    // SEPARAÇÃO DEFINITIVA (2026-11-08): + FONTES = Servidores físicos distintos
    data class ServerOptionItem(
        val serverId: Int,
        val label: String,
        val streamCount: Int,
        val isCurrent: Boolean
    )

    private val _availableServers = MutableStateFlow<List<ServerOptionItem>>(emptyList())
    val availableServers: StateFlow<List<ServerOptionItem>> = _availableServers

    private val _selectedServerId = MutableStateFlow<Int?>(null)
    val selectedServerId: StateFlow<Int?> = _selectedServerId

    // MS-IDENTITY séries (fix multisservidor 2026-10-17, frente 221427): servidor da
    // FONTE quando o id carrega identidade explícita (series_s<server>_<stream>).
    // Nulo => fluxo legado (servidor ativo). O DetailsScreen usa este servidor para
    // montar a URL do episódio, mantendo server_id vivo até o Player.
    private val _sourceServer = MutableStateFlow<com.mplayer.pro.database.entities.ServerEntity?>(null)
    val sourceServer: StateFlow<com.mplayer.pro.database.entities.ServerEntity?> = _sourceServer

    private val _item = MutableStateFlow<ContentItem?>(null)
    val item: StateFlow<ContentItem?> = _item

    private val _cast = MutableStateFlow<List<TmdbCast>>(emptyList())
    val cast: StateFlow<List<TmdbCast>> = _cast

    private val _similar = MutableStateFlow<List<ContentItem>>(emptyList())
    val similar: StateFlow<List<ContentItem>> = _similar

    private val _categoryRecommendations = MutableStateFlow<List<ContentItem>>(emptyList())
    val categoryRecommendations: StateFlow<List<ContentItem>> = _categoryRecommendations

    private val _seasons = MutableStateFlow<List<XtreamSeason>>(emptyList())
    val seasons: StateFlow<List<XtreamSeason>> = _seasons

    private val _episodesMap = MutableStateFlow<Map<String, List<XtreamEpisode>>>(emptyMap())
    val episodesMap: StateFlow<Map<String, List<XtreamEpisode>>> = _episodesMap

    private val _tmdbEpisodesBySeason = MutableStateFlow<Map<String, Map<Int, TmdbEpisodeDetail>>>(emptyMap())
    val tmdbEpisodesBySeason: StateFlow<Map<String, Map<Int, TmdbEpisodeDetail>>> = _tmdbEpisodesBySeason

    private val _selectedSeasonIndex = MutableStateFlow(0)
    val selectedSeasonIndex: StateFlow<Int> = _selectedSeasonIndex

    private val _titleLogoUrl = MutableStateFlow<String?>(null)
    val titleLogoUrl: StateFlow<String?> = _titleLogoUrl

    private val _trailerVideoId = MutableStateFlow<String?>(null)
    val trailerVideoId: StateFlow<String?> = _trailerVideoId

    private val _platformBadge = MutableStateFlow<Pair<String?, String?>?>(null)
    val platformBadge: StateFlow<Pair<String?, String?>?> = _platformBadge

    private val _savedHistory = MutableStateFlow<HistoryEntity?>(null)
    val savedHistory: StateFlow<HistoryEntity?> = _savedHistory

    private val _episodesHistory = MutableStateFlow<Map<String, HistoryEntity>>(emptyMap())
    val episodesHistory: StateFlow<Map<String, HistoryEntity>> = _episodesHistory

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    data class ActorCreditItem(
        val tmdbId: Int,
        val title: String,
        val character: String?,
        val year: String?,
        val posterUrl: String?,
        val isMovie: Boolean,
        val catalogItem: ContentItem?
    )

    private val _richMetadata = MutableStateFlow<com.mplayer.pro.network.repository.TmdbRichMetadata?>(null)
    val richMetadata: StateFlow<com.mplayer.pro.network.repository.TmdbRichMetadata?> = _richMetadata

    private val _collectionName = MutableStateFlow<String?>(null)
    val collectionName: StateFlow<String?> = _collectionName

    private val _collectionItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val collectionItems: StateFlow<List<ContentItem>> = _collectionItems

    private val _selectedActor = MutableStateFlow<TmdbCast?>(null)
    val selectedActor: StateFlow<TmdbCast?> = _selectedActor

    private val _selectedActorDetail = MutableStateFlow<com.mplayer.pro.network.api.TmdbPersonDetail?>(null)
    val selectedActorDetail: StateFlow<com.mplayer.pro.network.api.TmdbPersonDetail?> = _selectedActorDetail

    private val _selectedActorWorks = MutableStateFlow<List<ActorCreditItem>>(emptyList())
    val selectedActorWorks: StateFlow<List<ActorCreditItem>> = _selectedActorWorks

    private val _isLoadingActorWorks = MutableStateFlow(false)
    val isLoadingActorWorks: StateFlow<Boolean> = _isLoadingActorWorks

    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre: StateFlow<String?> = _selectedGenre

    private val _genreCatalogItems = MutableStateFlow<List<ContentItem>>(emptyList())
    val genreCatalogItems: StateFlow<List<ContentItem>> = _genreCatalogItems

    private val _isLoadingGenreItems = MutableStateFlow(false)
    val isLoadingGenreItems: StateFlow<Boolean> = _isLoadingGenreItems

    private val _extraVideos = MutableStateFlow<List<com.mplayer.pro.network.api.TmdbVideo>>(emptyList())
    val extraVideos: StateFlow<List<com.mplayer.pro.network.api.TmdbVideo>> = _extraVideos

    private val _isWatchlist = MutableStateFlow(false)
    val isWatchlist: StateFlow<Boolean> = _isWatchlist

    private val tmdbImgBase = "https://image.tmdb.org/t/p"

    private var historyJob: kotlinx.coroutines.Job? = null

    private suspend fun resolveSavedHistory(
        itemId: String,
        numericId: Int,
        canonicalWorkId: Long?,
        tmdbId: Int? = null,
        title: String? = null,
        typeStr: String = "movie"
    ): HistoryEntity? {
        val cleanSuffix = if (numericId > 0) numericId.toString() else itemId.substringAfterLast("_")
        
        // 1. Tenta query unificada direta no banco (id exato, vod_id ou sufixo _id)
        val direct = runCatching { db.historyDao().findPlaybackHistory(itemId, cleanSuffix) }.getOrNull()
        if (direct != null) return direct

        val streamType = if (typeStr.equals("series", ignoreCase = true)) "series" else "movie"

        // 2. Se temos canonicalWorkId, busca o registro da obra para extrair tmdb_id e título
        val work = if (canonicalWorkId != null && canonicalWorkId > 0) {
            runCatching { db.contentWorkDao().findById(canonicalWorkId) }.getOrNull()
        } else null
        
        val effectiveTmdbId = tmdbId?.takeIf { it > 0 } ?: work?.tmdb_id?.takeIf { it > 0 }

        // 3. Busca por todas as obras com o mesmo TMDB ID (consolidação multisservidor de fontes)
        if (effectiveTmdbId != null && effectiveTmdbId > 0) {
            val siblingWorks = runCatching { db.contentWorkDao().getWorksByTmdbAndType(effectiveTmdbId, streamType) }.getOrDefault(emptyList())
            val allSources = siblingWorks.flatMap { w ->
                runCatching { db.contentSourceDao().getSourcesForWork(w.work_id) }.getOrDefault(emptyList())
            }
            val candidateIds = allSources.flatMap { src ->
                listOf(
                    "vod_${src.stream_id}",
                    "vod_s${src.server_id}_${src.stream_id}",
                    "series_${src.stream_id}",
                    "series_s${src.server_id}_${src.stream_id}",
                    src.stream_id.toString()
                )
            }.distinct()
            if (candidateIds.isNotEmpty()) {
                val match = runCatching { db.historyDao().findPlaybackHistoryByAnyId(candidateIds) }.getOrNull()
                if (match != null) return match
            }
        }

        // 4. Se temos canonicalWorkId sem TMDB ID, busca fontes apenas daquela obra
        if (canonicalWorkId != null && canonicalWorkId > 0) {
            val sources = runCatching { db.contentSourceDao().getSourcesForWork(canonicalWorkId) }.getOrDefault(emptyList())
            val candidateIds = sources.flatMap { src ->
                listOf(
                    "vod_${src.stream_id}",
                    "vod_s${src.server_id}_${src.stream_id}",
                    "series_${src.stream_id}",
                    "series_s${src.server_id}_${src.stream_id}",
                    src.stream_id.toString()
                )
            }.distinct()
            if (candidateIds.isNotEmpty()) {
                val match = runCatching { db.historyDao().findPlaybackHistoryByAnyId(candidateIds) }.getOrNull()
                if (match != null) return match
            }
        }

        // 5. Fallback por título normalizado / similar
        val effectiveTitle = title?.takeIf { it.isNotBlank() } ?: work?.title
        if (!effectiveTitle.isNullOrBlank()) {
            val match = runCatching { db.historyDao().findPlaybackHistoryByTitle(effectiveTitle) }.getOrNull()
            if (match != null) return match
        }

        return null
    }

    fun load(itemId: String, typeStr: String) {
        android.util.Log.i("DetailsVM", "load() itemId=$itemId type=$typeStr")
        val cleanStreamId = itemId.substringAfterLast("_")
        val numericId = cleanStreamId.toIntOrNull() ?: 0
        val isMovie = typeStr.equals("movie", ignoreCase = true) || !typeStr.equals("series", ignoreCase = true)

        historyJob?.cancel()
        historyJob = viewModelScope.launch(Dispatchers.IO) {
            db.historyDao().getAllHistory().collect { historyList ->
                // 1. Episódios para séries
                val epMap = mutableMapOf<String, HistoryEntity>()
                for (hist in historyList) {
                    val id = hist.id
                    if (id.contains("-ep-")) {
                        val belongs = id.startsWith("$itemId-ep-") ||
                            (numericId > 0 && (id.contains("_${numericId}-ep-") || id.startsWith("series_${numericId}-ep-")))
                        if (belongs) {
                            epMap[id] = hist
                        }
                    }
                }
                _episodesHistory.value = epMap

                // 2. Atualização reativa para filme / obra principal
                if (isMovie) {
                    val match = historyList.firstOrNull { hist ->
                        hist.id == itemId ||
                        (numericId > 0 && (
                            hist.id == "vod_$numericId" ||
                            hist.id.endsWith("_$numericId") ||
                            hist.id == numericId.toString()
                        ))
                    }
                    if (match != null) {
                        _savedHistory.value = match
                    } else if (_savedHistory.value == null) {
                        val resolved = resolveSavedHistory(
                            itemId = itemId,
                            numericId = numericId,
                            canonicalWorkId = null,
                            tmdbId = currentTmdbId,
                            title = _item.value?.title,
                            typeStr = typeStr
                        )
                        if (resolved != null) {
                            _savedHistory.value = resolved
                        }
                    }
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            val profileId = com.mplayer.pro.core.utils.SessionManager.getEffectiveProfileId()
            _isFavorite.value = favoritesRepository.isFavorite(profileId, itemId)
            loadUserFeedback(profileId, itemId)
            loadWatchlistState(profileId, itemId)
        }
        viewModelScope.launch(Dispatchers.IO) {
            _isLoading.value = true
            _error.value = null
            try {
                val type = runCatching { ContentType.valueOf(typeStr) }.getOrDefault(ContentType.MOVIE)
                preloadFromRoom(itemId, type)
                resolveItem(itemId, type)
            } catch (e: Exception) {
                android.util.Log.e("DetailsVM", "❌ Erro ao carregar details $itemId: ${e.message}", e)
                _error.value = "Não foi possível carregar os detalhes."
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Pré-carga síncrona/instantânea do Room (content_work e content_source).
     * Exibe imediatamente título limpo, posters e logo oficial TMDB sem esperar rede.
     */
    private suspend fun preloadFromRoom(itemId: String, type: ContentType) {
        try {
            val streamType = if (type == ContentType.SERIES) "series" else "movie"
            val cleanId = itemId.substringAfterLast("_")
            val numericId = cleanId.toIntOrNull() ?: 0

            var canonicalWork: com.mplayer.pro.database.entities.ContentWorkEntity? = null

            if (itemId.startsWith("vod_tmdb_") || itemId.startsWith("series_tmdb_") || itemId.startsWith("tmdb_")) {
                val tmdbId = itemId.removePrefix("vod_tmdb_").removePrefix("series_tmdb_").removePrefix("tmdb_").toIntOrNull()
                if (tmdbId != null && tmdbId > 0) {
                    canonicalWork = db.contentWorkDao().getWorksByTmdbAndType(tmdbId, streamType).firstOrNull()
                        ?: db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(tmdbId, streamType)?.let {
                            db.contentWorkDao().findById(it.work_id)
                        }
                }
            } else if (numericId > 0) {
                val sid = if (itemId.startsWith("vod_s")) {
                    itemId.removePrefix("vod_s").substringBefore("_").toIntOrNull()
                } else if (itemId.startsWith("series_s")) {
                    itemId.removePrefix("series_s").substringBefore("_").toIntOrNull()
                } else null

                val source = if (sid != null && sid > 0) {
                    db.contentSourceDao().findSource(sid, numericId, streamType)
                } else {
                    db.contentSourceDao().findSource(xtream.activeServerId, numericId, streamType)
                }
                canonicalWork = source?.let { db.contentWorkDao().findById(it.work_id) }
                if (canonicalWork == null) {
                    val allServers = runCatching { db.serverDao().getServers() }.getOrDefault(emptyList())
                    for (srv in allServers) {
                        val src = db.contentSourceDao().findSource(srv.serverId, numericId, streamType)
                        if (src != null) {
                            canonicalWork = db.contentWorkDao().findById(src.work_id)
                            if (canonicalWork != null) break
                        }
                    }
                }
                if (canonicalWork == null) {
                    for (fallbackSid in 1..10) {
                        val src = db.contentSourceDao().findSource(fallbackSid, numericId, streamType)
                        if (src != null) {
                            canonicalWork = db.contentWorkDao().findById(src.work_id)
                            if (canonicalWork != null) break
                        }
                    }
                }
            }

            if (canonicalWork != null) {
                val resolvedLogo = canonicalWork.logo_url?.takeIf { it.isNotBlank() }
                    ?: (canonicalWork.tmdb_id?.let { tid ->
                        db.contentWorkDao().findEnrichedSiblingByTmdbAndType(tid, streamType)?.logo_url?.takeIf { it.isNotBlank() }
                    })
                android.util.Log.i("DetailsVM", "⚡ Pré-carga instantânea Room: ${canonicalWork.title} (logo=${resolvedLogo != null})")
                if (!resolvedLogo.isNullOrBlank()) {
                    _titleLogoUrl.value = resolvedLogo
                }
                val preloadedItem = ContentItem(
                    id = itemId,
                    title = canonicalWork.title,
                    posterUrl = canonicalWork.poster_url,
                    backdropUrl = canonicalWork.backdrop_url,
                    description = canonicalWork.overview,
                    year = canonicalWork.year,
                    rating = canonicalWork.rating,
                    type = type
                )
                _item.value = preloadedItem
                if (_savedHistory.value == null) {
                    val initialHist = resolveSavedHistory(
                        itemId = itemId,
                        numericId = numericId,
                        canonicalWorkId = canonicalWork.work_id,
                        tmdbId = canonicalWork.tmdb_id,
                        title = canonicalWork.title,
                        typeStr = streamType
                    )
                    if (initialHist != null) {
                        Log.i("DetailsVM", "⚡ Histórico restaurado via Room preload: ${initialHist.id} pos=${initialHist.position}ms")
                        _savedHistory.value = initialHist
                    }
                }
            }
            if (_savedHistory.value == null && numericId > 0) {
                val initialHist = resolveSavedHistory(
                    itemId = itemId,
                    numericId = numericId,
                    canonicalWorkId = null,
                    tmdbId = null,
                    title = null,
                    typeStr = streamType
                )
                if (initialHist != null) {
                    _savedHistory.value = initialHist
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("DetailsVM", "preloadFromRoom não bloqueante: ${e.message}")
        }
    }

    private suspend fun resolveItem(itemId: String, type: ContentType) {
        val cleanId = itemId.substringAfterLast("_")
        val numericId = cleanId.toIntOrNull() ?: 0

        // MS-IDENTITY (2026-10-12, frente 221427, v2 ISOLADA): id "vod_s{server}_{stream}"
        // transporta o servidor real da fonte. A resolução usa consultas ISOLADAS por
        // requisição (getVodInfo(vodId, server) / buildStreamUrl(..., server)) — o
        // singleton XtreamRepository NUNCA muda de contexto (sem initializeFor aqui).
        // Fonte não encontrada => obra marcada indisponível, nunca dados de outra obra.
        // MS-IDENTITY séries (2026-10-17): mesmo contrato para "series_s{server}_{stream}"
        // — stream_id de série NÃO é globalmente único entre servidores.
        val msSeriesSourceServer = if (itemId.startsWith("series_s")) {
            val sid = itemId.removePrefix("series_s").substringBefore("_").toIntOrNull()
            if (sid != null && sid > 0) runCatching { db.serverDao().getServer(sid) }.getOrNull() else null
        } else null
        _sourceServer.value = msSeriesSourceServer
        val msSourceServer = if (itemId.startsWith("vod_s")) {
            val sid = itemId.removePrefix("vod_s").substringBefore("_").toIntOrNull()
            if (sid != null && sid > 0) runCatching { db.serverDao().getServer(sid) }.getOrNull() else null
        } else null

        if (itemId.startsWith("vod_tmdb_") || itemId.startsWith("series_tmdb_") || itemId.startsWith("tmdb_")) {
            android.util.Log.i("DetailsVM", "TMDB-puro branch itemId=$itemId")
            // Conteúdo vindo do TMDB (não mapeou para stream Xtream local): carrega dados TMDB
            // e tenta resolver o conteúdo real no painel antes de marcar como indisponível.
            val isMovie = type == ContentType.MOVIE
            val tmdbId = itemId
                .removePrefix("vod_tmdb_")
                .removePrefix("series_tmdb_")
                .removePrefix("tmdb_")
            loadTmdbOnlyItem(tmdbId, isMovie, type, itemId)
            return
        } else if (itemId.startsWith("vod_")) {
            // MS-IDENTITY v2: com servidor da fonte no id, consulta ISOLADA no servidor
            // correto; sem ele, fluxo legado (servidor ativo — comportamento preservado).
            val info = if (msSourceServer != null) {
                android.util.Log.i("DetailsVM", "MS-IDENTITY v2: getVodInfo isolado server_id=${msSourceServer.serverId} p/ itemId=$itemId")
                xtream.getVodInfo(numericId, msSourceServer)
            } else {
                xtream.getVodInfo(numericId)
            }
            val vodCategoryId = info?.info?.category_id ?: info?.movie_data?.category_id
            val preloaded = _item.value
            val cleanTitle = preloaded?.title?.takeIf { 
                it.isNotBlank() && it != "Carregando..." && it != "Filme" && it != "Série" 
            }
            val base = ContentItem(
                id = itemId,
                title = cleanTitle ?: info?.info?.name ?: "Filme",
                posterUrl = preloaded?.posterUrl ?: info?.info?.cover_big ?: info?.info?.movie_image,
                backdropUrl = preloaded?.backdropUrl ?: info?.info?.backdrop_path?.firstOrNull(),
                description = preloaded?.description ?: info?.info?.plot ?: info?.info?.description,
                year = preloaded?.year ?: info?.info?.releasedate?.substringBefore("-"),
                rating = preloaded?.rating ?: info?.info?.rating,
                type = ContentType.MOVIE,
                streamUrl = info?.movie_data?.stream_id?.takeIf { it > 0 }?.let {
                    if (msSourceServer != null) {
                        xtream.buildStreamUrl(it, "movie", info?.movie_data?.container_extension ?: "mp4", msSourceServer)
                    } else {
                        xtream.buildStreamUrl(it, "movie", info?.movie_data?.container_extension ?: "mp4")
                    }
                }
            )
            _item.value = base
            loadWorkSources(numericId, "movie")
            enrichFromTmdb(base, true, "vod_$numericId")
            // Recomendados da mesma categoria Xtream (Web categoryRecommendations)
            loadCategoryRecommendations(vodCategoryId, numericId, isSeries = false)
        } else if (itemId.startsWith("series_")) {
            // MS-IDENTITY séries (2026-10-17, frente 221427): id "series_s{server}_{stream}"
            // consulta ISOLADA no servidor da fonte (mesma regra do vod_s de movies).
            // Id legado "series_{stream}" continua no servidor ativo (comportamento
            // preservado). Fonte não encontrada => série indisponível, nunca outra obra
            // (stream_id não é globalmente único: colisões 542/918/1106 comprovadas).
            val info = if (msSeriesSourceServer != null) {
                android.util.Log.i("DetailsVM", "MS-IDENTITY series: getSeriesInfo isolado server_id=${msSeriesSourceServer.serverId} p/ itemId=$itemId")
                xtream.getSeriesInfo(numericId, msSeriesSourceServer)
            } else {
                xtream.getSeriesInfo(numericId)
            }
            android.util.Log.i("DetailsVM", "series_ branch id=$numericId info=${info != null} " +
                "seasons=${info?.seasons?.size} " +
                "episodesKeys=${info?.episodes?.keys} " +
                "episodeTotal=${info?.episodes?.values?.sumOf { it.size }}")
            val seriesCategoryId = info?.info?.category_id
            val preloaded = _item.value
            val cleanTitle = preloaded?.title?.takeIf { 
                it.isNotBlank() && it != "Carregando..." && it != "Filme" && it != "Série" 
            }
            val base = ContentItem(
                id = itemId,
                title = cleanTitle ?: info?.info?.name ?: "Série",
                posterUrl = preloaded?.posterUrl ?: info?.info?.cover,
                backdropUrl = preloaded?.backdropUrl ?: info?.info?.backdrop_path?.firstOrNull(),
                description = preloaded?.description ?: info?.info?.plot,
                year = preloaded?.year ?: info?.info?.releaseDate?.substringBefore("-"),
                rating = preloaded?.rating ?: info?.info?.rating,
                type = ContentType.SERIES
            )
            _item.value = base
            loadWorkSources(numericId, "series")
            _seasons.value = info?.seasons ?: emptyList()
            _episodesMap.value = info?.episodes ?: emptyMap()
            _selectedSeasonIndex.value = 0
            enrichFromTmdb(base, false, "series_$numericId")
            // Recomendados da mesma categoria Xtream (Web categoryRecommendations)
            loadCategoryRecommendations(seriesCategoryId, numericId, isSeries = true)
        } else if (itemId.isNotEmpty() && itemId.all { it.isDigit() }) {
            // BUGFIX 2026-09-03 (Criador): hero/rows da plataforma navegam com o
            // stream_id Xtream PURO (sem prefixo). Antes caía no ramo TMDB-puro e
            // abria OUTRO título (buscava o nº como ID TMDB). Número puro = Xtream:
            // prefixa por tipo, fiel ao WEB (vod_/series_).
            android.util.Log.i("DetailsVM", "normalizando id Xtream puro $itemId (type=$type)")
            resolveItem(if (type == ContentType.MOVIE) "vod_$itemId" else "series_$itemId", type)
            return
        } else {
            // tmdb_123 (puro TMDB sem prefixo garantido — mesmo fluxo do item TMDB puro)
            val isMovie = type == ContentType.MOVIE
            loadTmdbOnlyItem(cleanId, isMovie, type, itemId)
            return
        }
    }

    /**
     * Carrega um item TMDB puro (`tmdb_`/`vod_tmdb_`/`series_tmdb_`) de forma centralizada.
     * Busca detalhes/cast/trailer/similar TMDB e tenta resolver o stream Xtream real
     * por título antes de deixar o item indisponível.
     */
    private suspend fun loadTmdbOnlyItem(tmdbId: String, isMovie: Boolean, type: ContentType, itemId: String) {
        currentTmdbId = tmdbId.removePrefix("tmdb_").toIntOrNull()
        val detail = tmdb.getFullDetails(tmdbId, isMovie)
        val base = ContentItem(
            id = itemId,
            title = detail?.title ?: "Catálogo",
            posterUrl = tmdb.getPosterUrl(detail?.poster_path),
            backdropUrl = tmdb.getBackdropUrl(detail?.backdrop_path),
            description = detail?.overview,
            year = detail?.release_date?.take(4),
            rating = detail?.vote_average?.toString(),
            type = type
        )
        _item.value = base
        val canonicalWork = currentTmdbId?.let { tid ->
            runCatching { db.contentWorkDao().getWorksByTmdbAndType(tid, if (isMovie) "movie" else "series").firstOrNull() }.getOrNull()
        }
        val logo = canonicalWork?.logo_url?.takeIf { it.isNotBlank() }
            ?: tmdb.getTitleLogoUrl(tmdbId, isMovie)
            ?: _titleLogoUrl.value
        if (!logo.isNullOrBlank()) {
            _titleLogoUrl.value = logo
        }
        _cast.value = tmdb.getCredits(tmdbId, isMovie)
        _trailerVideoId.value = tmdb.getTrailerVideoId(tmdbId, isMovie)
        loadTmdbPlatformBadgeAsync(tmdbId, isMovie)
        loadEnrichedSimilar(tmdbId, isMovie)
        if (_savedHistory.value == null) {
            val numId = itemId.substringAfterLast("_").toIntOrNull() ?: 0
            val hist = resolveSavedHistory(
                itemId = itemId,
                numericId = numId,
                canonicalWorkId = canonicalWork?.work_id,
                tmdbId = currentTmdbId ?: tmdbId.toIntOrNull(),
                title = canonicalWork?.title ?: base.title,
                typeStr = if (isMovie) "movie" else "series"
            )
            if (hist != null) {
                Log.i("DetailsVM", "✅ Histórico restaurado via loadTmdbOnlyItem: ${hist.id} pos=${hist.position}ms")
                _savedHistory.value = hist
            }
        }

        if (isMovie) {
            val tId = currentTmdbId
            val consolidated = if (tId != null && tId > 0) {
                runCatching { db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(tId, "movie") }.getOrNull()
            } else null

            if (consolidated != null && consolidated.stream_id > 0) {
                loadResolvedMovie(consolidated.stream_id, tmdbId, base)
            } else {
                val matchVodId = resolveXtreamMatch(base.title ?: "", isSeries = false)
                if (matchVodId != null) {
                    loadResolvedMovie(matchVodId, tmdbId, base)
                } else {
                    Log.w("DetailsVM", "❌ Filme TMDB sem match no VOD: ${base.title}")
                }
            }
        } else {
            val matchSeriesId = resolveXtreamMatch(base.title ?: "", isSeries = true)
            if (matchSeriesId != null) {
                loadSeriesEpisodes(matchSeriesId)
                if (_episodesMap.value.isNotEmpty()) {
                    loadTmdbEpisodeDetails(tmdbId, _episodesMap.value)
                }
                val cur = _item.value
                if (cur != null) _item.value = cur.copy(id = "series_$matchSeriesId")
            } else {
                // Série TMDB sem match no Xtream → carrega temporadas/episódios do TMDB
                Log.w("DetailsVM", "Série TMDB sem match no catálogo Xtream, carregando episódios TMDB: ${base.title}")
                loadTmdbSeriesEpisodes(tmdbId)
            }
        }
    }

    private suspend fun loadResolvedMovie(vodId: Int, tmdbId: String, tmdbBase: ContentItem) {
        val info = runCatching { xtream.getVodInfo(vodId) }.getOrNull()
        val categoryId = info?.info?.category_id ?: info?.movie_data?.category_id
        val extension = info?.movie_data?.container_extension?.takeIf { it.isNotBlank() } ?: "mp4"
        val streamUrl = xtream.buildStreamUrl(vodId, "movie", extension)
        val current = _item.value ?: tmdbBase

        val resolved = current.copy(
            id = "vod_$vodId",
            title = current.title.takeIf { it.isNotBlank() } ?: info?.info?.name ?: tmdbBase.title,
            posterUrl = current.posterUrl ?: info?.info?.cover_big ?: info?.info?.movie_image,
            backdropUrl = current.backdropUrl ?: info?.info?.backdrop_path?.firstOrNull(),
            description = current.description ?: info?.info?.plot ?: info?.info?.description,
            year = current.year ?: info?.info?.releasedate?.substringBefore("-"),
            rating = current.rating ?: info?.info?.rating,
            streamUrl = streamUrl
        )

        Log.i("DetailsVM", "✅ Filme TMDB resolvido para VOD real: ${tmdbBase.title} -> vod_$vodId")
        _item.value = resolved
        if (_savedHistory.value == null) {
            val hist = resolveSavedHistory(
                itemId = "vod_$vodId",
                numericId = vodId,
                canonicalWorkId = null,
                tmdbId = tmdbId.toIntOrNull(),
                title = resolved.title,
                typeStr = "movie"
            )
            if (hist != null) {
                Log.i("DetailsVM", "✅ Histórico restaurado via loadResolvedMovie: ${hist.id} pos=${hist.position}ms")
                _savedHistory.value = hist
            }
        }
        loadCategoryRecommendations(categoryId, vodId, isSeries = false)
        loadWorkSources(vodId, "movie")

        // Mantém assets TMDB do item original e só garante que trailers/cast/similares permaneçam carregados.
        if (_cast.value.isEmpty()) _cast.value = tmdb.getCredits(tmdbId, true)
        if (_trailerVideoId.value.isNullOrBlank()) _trailerVideoId.value = tmdb.getTrailerVideoId(tmdbId, true)
        if (_platformBadge.value == null) loadTmdbPlatformBadgeAsync(tmdbId, true)
        if (_similar.value.isEmpty()) loadEnrichedSimilar(tmdbId, true)
    }

    private fun loadTmdbPlatformBadgeAsync(tmdbId: String, isMovie: Boolean) {
        val cleanId = tmdbId.trim()
        if (cleanId.isBlank() || cleanId == "0") return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching {
                val apiKey = com.mplayer.pro.core.constants.NetworkConstants.TMDB_API_KEY
                if (!isMovie) {
                    val url = java.net.URL("https://api.themoviedb.org/3/tv/$cleanId?api_key=$apiKey&language=pt-BR")
                    val jsonStr = url.openStream().bufferedReader().use { it.readText() }
                    val obj = org.json.JSONObject(jsonStr)
                    val networks = obj.optJSONArray("networks")
                    if (networks != null && networks.length() > 0) {
                        for (i in 0 until networks.length()) {
                            val net = networks.optJSONObject(i) ?: continue
                            val logoPath = net.optString("logo_path", "").takeIf { it.isNotBlank() && it != "null" }
                            val netName = net.optString("name", "").takeIf { it.isNotBlank() && it != "null" }
                            if (logoPath != null) {
                                _platformBadge.value = netName to "https://image.tmdb.org/t/p/w200$logoPath"
                                return@launch
                            }
                        }
                    }
                } else {
                    val provUrl = java.net.URL("https://api.themoviedb.org/3/movie/$cleanId/watch/providers?api_key=$apiKey")
                    val provStr = provUrl.openStream().bufferedReader().use { it.readText() }
                    val br = org.json.JSONObject(provStr).optJSONObject("results")?.optJSONObject("BR")
                    val flatrate = br?.optJSONArray("flatrate")
                    if (flatrate != null && flatrate.length() > 0) {
                        val prov = flatrate.optJSONObject(0)
                        val logoPath = prov?.optString("logo_path", "")?.takeIf { it.isNotBlank() && it != "null" }
                        val provName = prov?.optString("provider_name", "")?.takeIf { it.isNotBlank() && it != "null" }
                        if (logoPath != null) {
                            _platformBadge.value = provName to "https://image.tmdb.org/t/p/w200$logoPath"
                            return@launch
                        }
                    }
                }
            }
        }
    }

    private suspend fun resolveTmdbSearch(title: String, isMovie: Boolean): Any? {
        val raw = title.trim()
        if (raw.isBlank()) return null
        
        // PROIBIDO buscar TMDB por strings genéricas que corrompem a identidade
        val lower = raw.lowercase()
        if (lower in listOf("filme", "série", "serie", "desconhecido", "sem título", "sem titulo", "video", "vídeo")) {
            android.util.Log.w("DetailsVM", "Ignorando busca TMDB por título genérico: '$raw'")
            return null
        }

        val candidates = linkedSetOf<String>()
        candidates.add(raw)
        val withoutParens = raw.replace(Regex("\\(\\d{4}\\)"), "")
            .replace(Regex("\\s*\\(.*?\\)\\s*$"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .trim()
        if (withoutParens.isNotBlank()) {
            candidates.add(withoutParens)
        }
        val trailingYearMatch = Regex("^(.*[a-zA-ZÀ-ÿ].*?)\\s+(19\\d{2}|20\\d{2})$").matchEntire(withoutParens)
        if (trailingYearMatch != null) {
            val rootTitle = trailingYearMatch.groupValues[1].trim()
            if (rootTitle.length >= 2) {
                candidates.add(rootTitle)
            }
        }

        for (candidate in candidates.filter { it.length >= 2 }) {
            val result = runCatching {
                if (isMovie) tmdb.searchMovie(candidate) else tmdb.searchTv(candidate)
            }.getOrNull()
            if (result != null) return result
        }

        return null
    }

    /**
     * B4b: liga o botão FONTES à Room.
     * work_id da fonte atual → content_source WHERE work_id=... → variants reais.
     * Cada variant carrega o id no formato que o fluxo já entende ("vod_{stream}"/"series_{stream}"),
     * então a seleção reusa navegação + buildStreamUrl sem tocar no Player.
     * Nunca inventa qualidade: label vem do que o nome realmente sinaliza.
     */
    private suspend fun loadWorkSources(streamId: Int, type: String) {
        if (streamId <= 0) { _workSources.value = emptyList(); return }
        try {
            // MS-IDENTITY v2: se o details foi aberto por um id de fonte específica
            // (vod_s{server}_{stream}), a fonte atual é procurada NO servidor da fonte;
            // caso contrário, no ativo (fluxo legado preservado).
            // MS-IDENTITY séries (2026-10-17): "series_s{server}_{stream}" idem.
            var current = if (_item.value?.id?.startsWith("vod_s") == true) {
                val sid = _item.value?.id?.removePrefix("vod_s")?.substringBefore("_")?.toIntOrNull() ?: 0
                if (sid > 0) db.contentSourceDao().findSource(sid, streamId, type)
                else db.contentSourceDao().findSource(xtream.activeServerId, streamId, type)
            } else if (_item.value?.id?.startsWith("series_s") == true) {
                val sid = _item.value?.id?.removePrefix("series_s")?.substringBefore("_")?.toIntOrNull() ?: 0
                if (sid > 0) db.contentSourceDao().findSource(sid, streamId, type)
                else db.contentSourceDao().findSource(xtream.activeServerId, streamId, type)
            } else {
                db.contentSourceDao().findSource(xtream.activeServerId, streamId, type)
            }

            if (current == null) {
                val allServers = runCatching { db.serverDao().getServers() }.getOrDefault(emptyList())
                for (srv in allServers) {
                    if (srv.serverId != xtream.activeServerId) {
                        val found = db.contentSourceDao().findSource(srv.serverId, streamId, type)
                        if (found != null) {
                            current = found
                            break
                        }
                    }
                }
            }

            // UMA OBRA CANÔNICA, TODAS AS VERSÕES REAIS:
            val allSources = mutableListOf<com.mplayer.pro.database.entities.ContentSourceEntity>()
            if (current != null) {
                allSources.addAll(db.contentSourceDao().getSourcesForWork(current.work_id))
                val work = db.contentWorkDao().findById(current.work_id)
                val tmdbId = work?.tmdb_id ?: currentTmdbId
                if (tmdbId != null && tmdbId > 0) {
                    val siblingWorks = db.contentWorkDao().getWorksByTmdbAndType(tmdbId, type.lowercase())
                    for (sibling in siblingWorks) {
                        if (sibling.work_id != current.work_id) {
                            allSources.addAll(db.contentSourceDao().getSourcesForWork(sibling.work_id))
                        }
                    }
                }
            } else {
                val tmdbFallbackId = currentTmdbId ?: _item.value?.id?.let {
                    if (it.startsWith("vod_tmdb_") || it.startsWith("series_tmdb_") || it.startsWith("tmdb_")) {
                        it.removePrefix("vod_tmdb_").removePrefix("series_tmdb_").removePrefix("tmdb_").toIntOrNull()
                    } else null
                }
                if (tmdbFallbackId != null && tmdbFallbackId > 0) {
                    val siblingWorks = db.contentWorkDao().getWorksByTmdbAndType(tmdbFallbackId, type.lowercase())
                    for (sibling in siblingWorks) {
                        allSources.addAll(db.contentSourceDao().getSourcesForWork(sibling.work_id))
                    }
                }
            }

            if (allSources.isEmpty()) {
                _workSources.value = emptyList()
                _availableServers.value = emptyList()
                return
            }

            // 3. Deduplica estritamente por tupla (server_id, stream_id)
            val all = allSources.distinctBy { "${it.server_id}_${it.stream_id}" }
            _workSources.value = all

            // Agrupa por server_id para + FONTES (SOMENTE SERVIDORES)
            val serverGroups = all.groupBy { it.server_id }
            val activeSid = current?.server_id ?: _selectedServerId.value ?: xtream.activeServerId
            val defaultSid = if (serverGroups.containsKey(activeSid)) activeSid else serverGroups.keys.firstOrNull() ?: activeSid
            _selectedServerId.value = defaultSid

            val allDbServers = runCatching { db.serverDao().getServers() }.getOrDefault(emptyList()).associateBy { it.serverId }
            val serverList = serverGroups.map { (sid, sources) ->
                val serverEntity = allDbServers[sid] ?: runCatching { db.serverDao().getServer(sid) }.getOrNull()
                val label = serverEntity?.label?.takeIf { it.isNotBlank() } ?: "Servidor $sid"
                ServerOptionItem(
                    serverId = sid,
                    label = label,
                    streamCount = sources.size,
                    isCurrent = (sid == defaultSid)
                )
            }.sortedBy { it.serverId }
            _availableServers.value = serverList

            // Aplica as variantes EXCLUSIVAS do servidor selecionado
            applyVariantsForServer(defaultSid, all, type)
        } catch (e: Exception) {
            android.util.Log.w("DetailsVM", "loadWorkSources falhou (não bloqueia details): ${e.message}")
        }
    }

    /**
     * Aplica as variantes reais EXCLUSIVAS do servidor selecionado e atualiza a fonte de abertura.
     */
    private suspend fun applyVariantsForServer(serverId: Int, allSources: List<com.mplayer.pro.database.entities.ContentSourceEntity>, type: String) {
        val serverSources = allSources.filter { it.server_id == serverId }
        val prefix = if (type == "series") "series" else "vod"
        val srcServer = runCatching { db.serverDao().getServer(serverId) }.getOrNull()

        val variants = serverSources.map { s ->
            val variantId = if (s.server_id != xtream.activeServerId) {
                "${prefix}_s${s.server_id}_${s.stream_id}"
            } else {
                "${prefix}_${s.stream_id}"
            }
            com.mplayer.pro.network.api.ContentVariant(
                id = variantId,
                title = formatSourceVariantLabel(s),
                streamUrl = if (srcServer != null) {
                    xtream.buildStreamUrl(
                        s.stream_id,
                        type,
                        s.container_extension?.takeIf { it.isNotBlank() } ?: "mp4",
                        srcServer
                    )
                } else {
                    xtream.buildStreamUrl(
                        s.stream_id,
                        type,
                        s.container_extension?.takeIf { it.isNotBlank() } ?: "mp4"
                    )
                }
            )
        }

        // Determina a melhor variante primária (1080p DUB preferencialmente)
        val bestSource = pickBestSource(serverSources)
        val bestStreamUrl = bestSource?.let { s ->
            if (srcServer != null) {
                xtream.buildStreamUrl(s.stream_id, type, s.container_extension?.takeIf { it.isNotBlank() } ?: "mp4", srcServer)
            } else {
                xtream.buildStreamUrl(s.stream_id, type, s.container_extension?.takeIf { it.isNotBlank() } ?: "mp4")
            }
        }
        val bestId = bestSource?.let { s ->
            if (s.server_id != xtream.activeServerId) "${prefix}_s${s.server_id}_${s.stream_id}"
            else "${prefix}_${s.stream_id}"
        }

        val cur = _item.value
        if (cur != null) {
            _item.value = cur.copy(
                id = bestId ?: cur.id,
                streamUrl = bestStreamUrl ?: cur.streamUrl,
                variants = variants
            )
        }
        android.util.Log.i("DetailsVM", "✅ Servidor $serverId ativo: ${variants.size} variantes disponíveis. Primária: $bestId")
    }

    private fun pickBestSource(sources: List<com.mplayer.pro.database.entities.ContentSourceEntity>): com.mplayer.pro.database.entities.ContentSourceEntity? {
        if (sources.isEmpty()) return null
        fun parseInfo(s: com.mplayer.pro.database.entities.ContentSourceEntity): Pair<String, String> {
            val raw = s.raw_name.uppercase()
            val res = s.resolution?.takeIf { it.isNotBlank() } ?: when {
                raw.contains("4K") || raw.contains("2160") || raw.contains("UHD") -> "4K"
                raw.contains("1080") || raw.contains("FHD") || raw.contains("FULL HD") -> "1080p"
                raw.contains("720") || raw.contains("HD") -> "720p"
                else -> "1080p"
            }
            val audio = s.audio_label?.takeIf { it.isNotBlank() } ?: when {
                raw.contains("DUAL") || (raw.contains("DUB") && raw.contains("LEG")) -> "DUAL"
                raw.contains("[L]") || raw.contains("(LEG)") || raw.contains("- LEG") || raw.contains("LEG") || raw.contains("LEGENDADO") -> "LEG"
                raw.contains("DUB") || raw.contains("DUBLADO") -> "DUB"
                else -> "DUB"
            }
            return res to audio
        }

        // 1. 1080p DUB ou DUAL
        val fhdDub = sources.firstOrNull {
            val (res, aud) = parseInfo(it)
            res == "1080p" && (aud == "DUB" || aud == "DUAL")
        }
        if (fhdDub != null) return fhdDub

        // 2. 1080p qualquer
        val fhd = sources.firstOrNull { parseInfo(it).first == "1080p" }
        if (fhd != null) return fhd

        // 3. Qualquer DUB ou DUAL
        val anyDub = sources.firstOrNull {
            val (_, aud) = parseInfo(it)
            aud == "DUB" || aud == "DUAL"
        }
        if (anyDub != null) return anyDub

        return sources.firstOrNull()
    }

    /**
     * Chamado quando o usuário escolhe outro SERVIDOR no diálogo + FONTES.
     */
    fun selectServer(serverId: Int) {
        if (_selectedServerId.value == serverId) return
        _selectedServerId.value = serverId
        val all = _workSources.value
        val curItem = _item.value
        val type = if (curItem?.type == ContentType.SERIES) "series" else "movie"

        // Atualiza a lista de servidores marcando o novo como atual
        _availableServers.value = _availableServers.value.map {
            it.copy(isCurrent = (it.serverId == serverId))
        }

        viewModelScope.launch(Dispatchers.IO) {
            applyVariantsForServer(serverId, all, type)
        }
    }

    /** Rótulo da variante dentro do servidor: somente qualidade e idioma (sem repetir o nome do servidor). */
    private fun formatSourceVariantLabel(s: com.mplayer.pro.database.entities.ContentSourceEntity): String {
        val rawUpper = s.raw_name.uppercase()
        val detectedRes = s.resolution?.takeIf { it.isNotBlank() } ?: when {
            rawUpper.contains("4K") || rawUpper.contains("2160") || rawUpper.contains("UHD") -> "4K UHD"
            rawUpper.contains("1080") || rawUpper.contains("FHD") || rawUpper.contains("FULL HD") -> "Full HD 1080p"
            rawUpper.contains("720") || rawUpper.contains("HD") -> "HD 720p"
            rawUpper.contains("480") || rawUpper.contains("SD") -> "SD 480p"
            else -> "Full HD 1080p"
        }
        val detectedAudio = s.audio_label?.takeIf { it.isNotBlank() } ?: when {
            rawUpper.contains("DUAL") || (rawUpper.contains("DUB") && rawUpper.contains("LEG")) -> "DUAL"
            rawUpper.contains("[L]") || rawUpper.contains("(LEG)") || rawUpper.contains("- LEG") || rawUpper.contains("LEG") || rawUpper.contains("LEGENDADO") -> "LEG"
            rawUpper.contains("DUB") || rawUpper.contains("DUBLADO") -> "DUB"
            else -> "DUB"
        }
        val q = listOfNotNull(detectedRes, s.hdr_type, s.quality_label?.takeIf { it != detectedRes && it != s.hdr_type }).distinct().joinToString(" ")
        val audio = detectedAudio?.let { " • $it" } ?: ""
        return if (q.isBlank()) "$detectedRes$audio" else "$q$audio"
    }

    /** Rótulo honesto da fonte: servidor + qualidade real quando existir. */
    private suspend fun formatSourceLabel(s: com.mplayer.pro.database.entities.ContentSourceEntity): String {
        val server = runCatching { db.serverDao().getServer(s.server_id)?.label ?: "Servidor ${s.server_id}" }.getOrDefault("Servidor ${s.server_id}")
        val rawUpper = s.raw_name.uppercase()
        val detectedRes = s.resolution?.takeIf { it.isNotBlank() } ?: when {
            rawUpper.contains("4K") || rawUpper.contains("2160") || rawUpper.contains("UHD") -> "4K UHD"
            rawUpper.contains("1080") || rawUpper.contains("FHD") || rawUpper.contains("FULL HD") -> "Full HD 1080p"
            rawUpper.contains("720") || rawUpper.contains("HD") -> "HD 720p"
            rawUpper.contains("480") || rawUpper.contains("SD") -> "SD 480p"
            else -> "Full HD 1080p"
        }
        val detectedAudio = s.audio_label?.takeIf { it.isNotBlank() } ?: when {
            rawUpper.contains("DUAL") || (rawUpper.contains("DUB") && rawUpper.contains("LEG")) -> "DUAL"
            rawUpper.contains("[L]") || rawUpper.contains("(LEG)") || rawUpper.contains("- LEG") || rawUpper.contains("LEG") || rawUpper.contains("LEGENDADO") -> "LEG"
            rawUpper.contains("DUB") || rawUpper.contains("DUBLADO") -> "DUB"
            else -> "DUB"
        }
        val q = listOfNotNull(detectedRes, s.hdr_type, s.quality_label?.takeIf { it != detectedRes && it != s.hdr_type }).distinct().joinToString(" ")
        val audio = detectedAudio?.let { " • $it" } ?: ""
        return if (q.isBlank()) "$server • $detectedRes$audio" else "$server • $q$audio"
    }

    private suspend fun enrichFromTmdb(base: ContentItem, isMovie: Boolean, idForHistory: String) {
        val streamType = if (isMovie) "movie" else "series"
        val numericId = base.id.substringAfterLast("_").toIntOrNull() ?: 0
        val sid = if (base.id.startsWith("vod_s")) {
            base.id.removePrefix("vod_s").substringBefore("_").toIntOrNull()
        } else if (base.id.startsWith("series_s")) {
            base.id.removePrefix("series_s").substringBefore("_").toIntOrNull()
        } else null

        // 1. Prioridade Canônica Absoluta: SmartCatálogo content_source -> content_work
        var confirmedTmdbId: Int? = null
        var canonicalWork: com.mplayer.pro.database.entities.ContentWorkEntity? = null
        if (base.id.contains("tmdb_")) {
            val tidFromId = base.id.substringAfter("tmdb_").substringBefore("_").toIntOrNull()
            if (tidFromId != null && tidFromId > 0) {
                confirmedTmdbId = tidFromId
                canonicalWork = db.contentWorkDao().getWorksByTmdbAndType(tidFromId, streamType).firstOrNull()
                    ?: db.contentWorkDao().findEnrichedSiblingByTmdbAndType(tidFromId, streamType)
            }
        }
        if (canonicalWork == null && numericId > 0) {
            val source = if (sid != null && sid > 0) {
                db.contentSourceDao().findSource(sid, numericId, streamType)
            } else {
                db.contentSourceDao().findSource(xtream.activeServerId, numericId, streamType)
            } ?: run {
                val servers = runCatching { db.serverDao().getServers() }.getOrDefault(emptyList())
                var found: com.mplayer.pro.database.entities.ContentSourceEntity? = null
                for (srv in servers) {
                    found = db.contentSourceDao().findSource(srv.serverId, numericId, streamType)
                    if (found != null) break
                }
                if (found == null) {
                    for (fallbackSid in 1..10) {
                        found = db.contentSourceDao().findSource(fallbackSid, numericId, streamType)
                        if (found != null) break
                    }
                }
                found
            }
            if (source != null) {
                val work = db.contentWorkDao().findById(source.work_id)
                if (work != null) {
                    canonicalWork = work
                    val tid = work.tmdb_id
                    if (tid != null && tid > 0) {
                        confirmedTmdbId = tid
                        android.util.Log.i("DetailsVM", "Identidade Canônica SmartCatálogo: stream $numericId -> TMDB $confirmedTmdbId (${work.title})")
                    }
                }
            }
        }

        val cleanSearchTitle = base.title?.replace(Regex("(?i)\\b(dub|leg|dublado|legendado|fhd|4k|uhd|hd|720p|1080p|dual)\\b"), "")
            ?.replace(Regex("[\\[\\(].*?[\\]\\)]"), "")
            ?.trim()

        val tmdbId: Int? = confirmedTmdbId ?: run {
            val title = cleanSearchTitle?.takeIf { it.isNotBlank() } ?: base.title.orEmpty()
            val search = resolveTmdbSearch(title, isMovie)
            if (isMovie) (search as? com.mplayer.pro.network.api.TmdbMovieResponse)?.id
            else (search as? com.mplayer.pro.network.api.TmdbTvResponse)?.id
        }
        currentTmdbId = tmdbId
        if (numericId > 0) {
            loadWorkSources(numericId, streamType)
        }

        // Recupera metadados enriquecidos do TMDB oficial pelo ID canônico
        val cached = tmdbId?.let { db.tmdbCacheDao().getByTmdbId(it) }
        val fullDetails = if (tmdbId != null && (cached?.overview.isNullOrBlank() || base.description.isNullOrBlank() || base.title == "Filme" || base.title == "Série")) {
            runCatching { tmdb.getFullDetails(tmdbId.toString(), isMovie) }.getOrNull()
        } else null

        val logoUrl = canonicalWork?.logo_url?.takeIf { it.isNotBlank() }
            ?: (if (tmdbId != null && tmdbId > 0) db.contentWorkDao().findEnrichedSiblingByTmdbAndType(tmdbId, streamType)?.logo_url?.takeIf { it.isNotBlank() } else null)
            ?: tmdbId?.let { tmdb.getTitleLogoUrl(it.toString(), isMovie) }
            ?: cached?.logo_path
            ?: _titleLogoUrl.value
            ?: runCatching {
                val t = (canonicalWork?.title ?: cleanSearchTitle ?: base.title).orEmpty().trim()
                val lower = t.lowercase()
                if (t.isNotBlank() && lower !in listOf("filme", "filmes", "série", "serie", "series", "séries", "desconhecido", "sem título", "sem titulo", "video", "vídeo", "movie", "tv")) {
                    tmdb.getTitleLogoUrlByTitle(t, isMovie)
                } else null
            }.getOrNull()
        if (!logoUrl.isNullOrBlank()) {
            _titleLogoUrl.value = logoUrl
        }

        val backdrop = canonicalWork?.backdrop_url?.takeIf { it.isNotBlank() }
            ?: base.backdropUrl
            ?: fullDetails?.backdrop_path?.let { "$tmdbImgBase/original$it" }
            ?: cached?.backdrop_path?.let { "$tmdbImgBase/original$it" }

        val poster = canonicalWork?.poster_url?.takeIf { it.isNotBlank() }
            ?: base.posterUrl
            ?: fullDetails?.poster_path?.let { "$tmdbImgBase/w500$it" }
            ?: cached?.poster_path?.let { "$tmdbImgBase/w500$it" }

        val desc = canonicalWork?.overview?.takeIf { it.isNotBlank() }
            ?: if (base.description.isNullOrBlank() || base.description == "Nenhuma sinopse disponível.") {
                fullDetails?.overview ?: cached?.overview ?: base.description
            } else base.description

        val resolvedTitle = canonicalWork?.title?.takeIf { it.isNotBlank() && it != "Filme" && it != "Série" }
            ?: fullDetails?.title?.takeIf { it.isNotBlank() }
            ?: cached?.title?.takeIf { it.isNotBlank() }
            ?: cleanSearchTitle?.takeIf { it.isNotBlank() }
            ?: base.title

        val resolvedYear = canonicalWork?.year?.takeIf { it.isNotBlank() }
            ?: if (base.year.isNullOrBlank() || base.year == "2026") {
                fullDetails?.release_date?.take(4) ?: cached?.year ?: base.year
            } else base.year

        val resolvedRating = fullDetails?.vote_average?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.1f", it) }
            ?: canonicalWork?.rating?.takeIf { it.isNotBlank() && it != "0.0" && it != "0" }
            ?: cached?.rating?.takeIf { it.isNotBlank() && it != "0.0" }
            ?: base.rating

        _item.value = (_item.value ?: base).copy(
            title = resolvedTitle,
            description = desc,
            backdropUrl = backdrop,
            posterUrl = poster,
            year = resolvedYear,
            rating = resolvedRating,
            variants = _item.value?.variants?.takeIf { it.isNotEmpty() } ?: base.variants
        )

        if (tmdbId != null) {
            _cast.value = tmdb.getCredits(tmdbId.toString(), isMovie)
            _trailerVideoId.value = tmdb.getTrailerVideoId(tmdbId.toString(), isMovie)
            loadTmdbPlatformBadgeAsync(tmdbId.toString(), isMovie)
            loadRichMetadataAndCollectionAsync(tmdbId.toString(), isMovie)
            loadEnrichedSimilar(tmdbId.toString(), isMovie)
            // Enriquecimento TMDB dos episódios (fiel Web loadTmdbSeasonEpisodes):
            // cruza episódios locais da série com still/name/overview/runtime/air_date/nota TMDB.
            if (!isMovie) {
                loadTmdbEpisodeDetails(tmdbId.toString(), _episodesMap.value)
            }
        }
        if (_savedHistory.value == null) {
            val cleanStreamId = idForHistory.substringAfterLast("_").toIntOrNull() ?: 0
            val hist = resolveSavedHistory(
                itemId = idForHistory,
                numericId = cleanStreamId,
                canonicalWorkId = canonicalWork?.work_id,
                tmdbId = canonicalWork?.tmdb_id ?: tmdbId,
                title = canonicalWork?.title ?: base.title,
                typeStr = if (isMovie) "movie" else "series"
            )
            if (hist != null) _savedHistory.value = hist
        }
    }

    /** Fiel Web `loadTmdbSeasonEpisodes`: enriquece cada temporada com episódios TMDB. */
    private suspend fun loadTmdbEpisodeDetails(tmdbId: String, episodesMapLocal: Map<String, List<XtreamEpisode>>) {
        val seasonKeys = episodesMapLocal.keys.sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }
        if (seasonKeys.isEmpty()) return
        val result = mutableMapOf<String, Map<Int, TmdbEpisodeDetail>>()
        for (key in seasonKeys) {
            val seasonNumber = key.toIntOrNull() ?: continue
            val localEpisodes = episodesMapLocal[key] ?: continue
            if (localEpisodes.isEmpty()) continue
            val tmdbByNum = runCatching { tmdb.getTmdbEpisodeMap(tmdbId, seasonNumber, localEpisodes) }
                .getOrDefault(emptyMap())
            if (tmdbByNum.isNotEmpty()) result[key] = tmdbByNum
        }
        _tmdbEpisodesBySeason.value = result
        android.util.Log.i("DetailsVM", "loadTmdbEpisodeDetails($tmdbId) -> ${result.size} temporadas enriquecidas")
    }


    fun selectSeason(index: Int) {
        _selectedSeasonIndex.value = index
    }

    fun toggleFavorite() {
        val current = _item.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val profileId = com.mplayer.pro.core.utils.SessionManager.getEffectiveProfileId()
            val canonicalKey = current.id
            val streamId = current.id.substringAfterLast("_").toIntOrNull()
            val entity = com.mplayer.pro.database.entities.FavoritesEntity(
                profileId = profileId,
                canonicalKey = canonicalKey,
                id = current.id,
                title = current.title,
                posterUrl = current.posterUrl,
                backdropUrl = current.backdropUrl,
                type = if (current.type == ContentType.SERIES) "series" else "movie",
                tmdbId = currentTmdbId,
                streamId = streamId,
                serverId = null
            )
            val newState = favoritesRepository.toggleFavorite(entity)
            _isFavorite.value = newState
        }
    }

    private fun feedbackKey(profileId: Int, itemId: String): String {
        return "${profileId}_${itemId}"
    }

    private fun loadUserFeedback(profileId: Int, itemId: String) {
        runCatching {
            val prefs = com.mplayer.pro.MaxxApplication.instance
                .getSharedPreferences("maxx_user_feedback", android.content.Context.MODE_PRIVATE)
            val raw = prefs.getString(feedbackKey(profileId, itemId), null) ?: return
            val obj = org.json.JSONObject(raw)
            val tagsArr = obj.optJSONArray("tags")
            val tags = buildList {
                if (tagsArr != null) {
                    for (i in 0 until tagsArr.length()) {
                        val t = tagsArr.optString(i, "").trim()
                        if (t.isNotBlank()) add(t)
                    }
                }
            }
            _userFeedback.value = UserFeedbackState(
                reaction = obj.optString("reaction", ""),
                tags = tags,
                comment = obj.optString("comment", ""),
                updatedAt = obj.optLong("updatedAt", 0L)
            )
        }
    }

    fun saveUserFeedback(reaction: String, tags: List<String>, comment: String) {
        val current = _item.value ?: return
        val now = System.currentTimeMillis()
        val newState = UserFeedbackState(
            reaction = reaction,
            tags = tags.distinct(),
            comment = comment.trim(),
            updatedAt = now
        )
        _userFeedback.value = newState
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val profileId = com.mplayer.pro.core.utils.SessionManager.getEffectiveProfileId()
                val prefs = com.mplayer.pro.MaxxApplication.instance
                    .getSharedPreferences("maxx_user_feedback", android.content.Context.MODE_PRIVATE)
                val obj = org.json.JSONObject().apply {
                    put("reaction", newState.reaction)
                    put("tags", org.json.JSONArray(newState.tags))
                    put("comment", newState.comment)
                    put("updatedAt", newState.updatedAt)
                    put("tmdbId", currentTmdbId ?: 0)
                    put("title", current.title)
                }
                prefs.edit().putString(feedbackKey(profileId, current.id), obj.toString()).apply()
            }
        }
    }

    private fun loadRichMetadataAndCollectionAsync(tmdbId: String, isMovie: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val videos = runCatching { tmdb.getAllVideos(tmdbId, isMovie) }.getOrDefault(emptyList())
            _extraVideos.value = videos
            val meta = runCatching { tmdb.getRichMetadata(tmdbId, isMovie) }.getOrNull() ?: return@launch
            _richMetadata.value = meta

            val colId = meta.collectionId
            if (isMovie && colId != null && colId > 0) {
                _collectionName.value = meta.collectionName
                val parts = runCatching { tmdb.getCollectionParts(colId) }.getOrDefault(emptyList())
                val mapped = parts.mapNotNull { part ->
                    val work = runCatching {
                        db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(part.tmdbId, "movie")
                    }.getOrNull()
                    val poster = work?.poster_url?.takeIf { it.isNotBlank() }
                        ?: part.posterPath?.let { "$tmdbImgBase/w500$it" }
                    val backdrop = work?.backdrop_url?.takeIf { it.isNotBlank() }
                        ?: part.backdropPath?.let { "$tmdbImgBase/w780$it" }
                    val itemId = if (work != null && work.stream_id > 0) {
                        "vod_${work.stream_id}"
                    } else {
                        "vod_tmdb_${part.tmdbId}"
                    }
                    ContentItem(
                        id = itemId,
                        title = work?.title?.takeIf { it.isNotBlank() } ?: part.title,
                        description = part.overview,
                        posterUrl = poster,
                        backdropUrl = backdrop,
                        type = ContentType.MOVIE,
                        year = part.releaseDate?.take(4),
                        rating = part.voteAverage.takeIf { it > 0.0 }?.let { String.format(java.util.Locale.US, "%.1f", it) },
                        quality = if (part.tmdbId == tmdbId.toIntOrNull()) "ATUAL" else if (work != null) "NO CATÁLOGO" else null
                    )
                }
                _collectionItems.value = mapped
            } else {
                _collectionName.value = null
                _collectionItems.value = emptyList()
            }
        }
    }

    fun openActorModal(actor: TmdbCast) {
        _selectedActor.value = actor
        _selectedActorDetail.value = null
        _selectedActorWorks.value = emptyList()
        _isLoadingActorWorks.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val detail = runCatching { tmdb.getPersonDetails(actor.id) }.getOrNull()
            _selectedActorDetail.value = detail

            val credits = runCatching { tmdb.getPersonCombinedCredits(actor.id) }.getOrDefault(emptyList())
            val selfTmdb = currentTmdbId
            val enriched = credits
                .filter { it.tmdbId != selfTmdb && !it.posterPath.isNullOrBlank() }
                .take(36)
                .mapNotNull { credit ->
                    val streamType = if (credit.isMovie) "movie" else "series"
                    val work = runCatching {
                        db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(credit.tmdbId, streamType)
                    }.getOrNull() ?: return@mapNotNull null

                    val itemId = if (work.stream_id > 0) {
                        if (credit.isMovie) "vod_${work.stream_id}" else "series_${work.stream_id}"
                    } else {
                        if (credit.isMovie) "vod_tmdb_${credit.tmdbId}" else "series_tmdb_${credit.tmdbId}"
                    }
                    val catalogItem = ContentItem(
                        id = itemId,
                        title = work.title.ifBlank { credit.title },
                        posterUrl = work.poster_url?.takeIf { it.isNotBlank() } ?: "$tmdbImgBase/w500${credit.posterPath}",
                        backdropUrl = work.backdrop_url,
                        type = if (credit.isMovie) ContentType.MOVIE else ContentType.SERIES,
                        year = work.year ?: credit.year,
                        rating = work.rating ?: credit.voteAverage.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.1f", it) },
                        quality = if (credit.isMovie) "FILME" else "SÉRIE"
                    )
                    ActorCreditItem(
                        tmdbId = credit.tmdbId,
                        title = catalogItem.title,
                        character = credit.character,
                        year = catalogItem.year,
                        posterUrl = catalogItem.posterUrl,
                        isMovie = credit.isMovie,
                        catalogItem = catalogItem
                    )
                }
            _selectedActorWorks.value = enriched
            _isLoadingActorWorks.value = false
        }
    }

    fun closeActorModal() {
        _selectedActor.value = null
    }

    fun openGenreModal(genre: String) {
        _selectedGenre.value = genre
        _genreCatalogItems.value = emptyList()
        _isLoadingGenreItems.value = true
        viewModelScope.launch(Dispatchers.IO) {
            val works = runCatching { db.contentWorkDao().getActiveWorks() }.getOrDefault(emptyList())
            val matching = works
                .filter { w ->
                    val g = w.genres ?: ""
                    g.contains(genre, ignoreCase = true) && w.tmdb_id != currentTmdbId
                }
                .take(30)
                .map { w ->
                    val isMovie = w.content_type.equals("movie", ignoreCase = true)
                    val id = if (w.tmdb_id != null && w.tmdb_id > 0) {
                        if (isMovie) "vod_tmdb_${w.tmdb_id}" else "series_tmdb_${w.tmdb_id}"
                    } else {
                        "work_${w.work_id}"
                    }
                    ContentItem(
                        id = id,
                        title = w.title,
                        posterUrl = w.poster_url,
                        backdropUrl = w.backdrop_url,
                        type = if (isMovie) ContentType.MOVIE else ContentType.SERIES,
                        year = w.year,
                        rating = w.rating,
                        quality = if (isMovie) "FILME" else "SÉRIE"
                    )
                }
            _genreCatalogItems.value = matching
            _isLoadingGenreItems.value = false
        }
    }

    fun closeGenreModal() {
        _selectedGenre.value = null
    }

    private fun loadWatchlistState(profileId: Int, itemId: String) {
        runCatching {
            val prefs = com.mplayer.pro.MaxxApplication.instance
                .getSharedPreferences("maxx_user_watchlist", android.content.Context.MODE_PRIVATE)
            _isWatchlist.value = prefs.getBoolean(feedbackKey(profileId, itemId), false)
        }
    }

    fun toggleWatchlist() {
        val current = _item.value ?: return
        val next = !_isWatchlist.value
        _isWatchlist.value = next
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val profileId = com.mplayer.pro.core.utils.SessionManager.getEffectiveProfileId()
                val prefs = com.mplayer.pro.MaxxApplication.instance
                    .getSharedPreferences("maxx_user_watchlist", android.content.Context.MODE_PRIVATE)
                prefs.edit().putBoolean(feedbackKey(profileId, current.id), next).apply()
            }
        }
    }

    fun clearPlaybackHistory(itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val numericId = itemId.substringAfterLast("_")
            runCatching {
                db.historyDao().deleteById(itemId)
                if (numericId.isNotBlank()) {
                    db.historyDao().deleteById("vod_$numericId")
                    db.historyDao().deleteById("series_$numericId")
                }
            }
            _savedHistory.value = null
        }
    }

    fun toggleEpisodeWatched(historyId: String, title: String, posterUrl: String?, markWatched: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                if (markWatched) {
                    val dur = 3_600_000L
                    db.historyDao().upsertHistory(
                        HistoryEntity(
                            id = historyId,
                            title = title,
                            posterUrl = posterUrl,
                            position = dur,
                            duration = dur,
                            lastPlayed = System.currentTimeMillis(),
                            type = "series"
                        )
                    )
                } else {
                    db.historyDao().deleteById(historyId)
                }
            }
        }
    }

    fun markSeasonWatched(entries: List<Triple<String, String, String?>>, markWatched: Boolean) {
        if (entries.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val dur = 3_600_000L
            entries.forEach { (historyId, title, posterUrl) ->
                runCatching {
                    if (markWatched) {
                        db.historyDao().upsertHistory(
                            HistoryEntity(
                                id = historyId,
                                title = title,
                                posterUrl = posterUrl,
                                position = dur,
                                duration = dur,
                                lastPlayed = now,
                                type = "series"
                            )
                        )
                    } else {
                        db.historyDao().deleteById(historyId)
                    }
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────
    // RESOLUÇÃO TMDB → XTREAM (para itens tmdb_ puros)
    // A WEB resolve o item TMDB puro na busca sob-demanda. Aqui fazemos o mesmo:
    // se veio como `tmdb_`, tentamos achar VOD/Série real por título antes
    // de declarar o item indisponível.
    // ─────────────────────────────────────────────────────────────

    private fun nativeNormalize(raw: String): String {
        var s = raw
            .replace(Regex("\\(\\d{4}\\)"), "")
            .replace(Regex("\\[.*?\\]"), "")
            .replace(Regex("S\\d{2}\\s*-?\\s*S\\d{2}|S\\d{2}|T\\d{1,3}\\s*Temporada", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\b(4K|UHD|FHD|HD|1080p|1080|720p|720|DUBLADO|LEGENDADO|DUB|LEG|DUAL)\\b", RegexOption.IGNORE_CASE), "")
            .replace(Regex("[\\W_]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()
        val sb = StringBuilder(s.length)
        for (ch in s) {
            val c = when (ch) {
                'á','à','â','ã','ä' -> 'a'; 'é','è','ê','ë' -> 'e'; 'í','ì','î','ï' -> 'i'
                'ó','ò','ô','õ','ö' -> 'o'; 'ú','ù','û','ü' -> 'u'; 'ç' -> 'c'; else -> ch
            }
            sb.append(c)
        }
        return sb.toString()
    }

    private fun diceSimilarity(a: String, b: String): Float {
        if (a == b) return 1f
        if (a.isEmpty() || b.isEmpty()) return 0f
        val pa = a.windowed(2, 1); val pb = b.windowed(2, 1)
        if (pa.isEmpty() || pb.isEmpty()) return if (a == b) 1f else 0f
        val setA = pa.toSet()
        val inter = pb.count { it in setA }
        return 2f * inter / (pa.size + pb.size)
    }

    private fun isSafeTitleMatch(target: String, candidate: String, score: Float): Boolean {
        if (target == candidate) return true
        val targetIsShort = target.length <= 4
        val targetIsNumeric = target.all { it.isDigit() }
        if (targetIsShort || targetIsNumeric) return false
        return score >= 0.72f
    }

    /** Busca o stream Xtream real (série ou VOD) por título — usa catálogo completo. */
    private suspend fun resolveXtreamMatch(title: String, isSeries: Boolean): Int? = withContext(Dispatchers.IO) {
        val target = nativeNormalize(title)
        if (target.isBlank()) return@withContext null

        if (!catalogManager.isLoaded) {
            val loadedFromCache = catalogManager.loadFromCache()
            if (!loadedFromCache) {
                // B1-B (2026-09-03): forceRefresh=true removido. O manager é compartilhado
                // e a invalidação por sessão é garantida por epoch — nada carregado em
                // memória nesta sessão significa que dá para buscar do zero sem forçar.
                val stats = runCatching { catalogManager.loadFullCatalog(forceRefresh = false) }.getOrNull()
                Log.i(
                    "DetailsVM",
                    "Catálogo carregado em Details: ${stats?.totalVod ?: 0} VOD, ${stats?.totalSeries ?: 0} séries"
                )
            }
        }

        val freshMinTime = System.currentTimeMillis() - 6 * 3600 * 1000L
        val cachedItems = runCatching { db.vodDao().getAllVodFresh(freshMinTime) }.getOrDefault(emptyList())
        val exactFromDb = cachedItems
            .asSequence()
            .filter { it.stream_id > 0 && it.stream_type == if (isSeries) "series" else "movie" }
            .firstOrNull { nativeNormalize(it.name) == target }
        if (exactFromDb != null) {
            Log.i("DetailsVM", "✅ Cache local: '$title' → #${exactFromDb.stream_id} (${exactFromDb.name})")
            return@withContext exactFromDb.stream_id
        }
        
        // Usa catálogo completo (se disponível)
        if (isSeries) {
            val match = catalogManager.findSeriesByTitle(title)
            if (match != null && match.stream_id > 0 && isSafeTitleMatch(target, nativeNormalize(match.name), diceSimilarity(target, nativeNormalize(match.name)))) {
                Log.i("DetailsVM", "✅ Catálogo: '$title' → Série #${match.stream_id} (${match.name})")
                return@withContext match.stream_id
            }
        } else {
            val match = catalogManager.findVodByTitle(title)
            if (match != null && match.stream_id > 0 && isSafeTitleMatch(target, nativeNormalize(match.name), diceSimilarity(target, nativeNormalize(match.name)))) {
                Log.i("DetailsVM", "✅ Catálogo: '$title' → VOD #${match.stream_id} (${match.name})")
                return@withContext match.stream_id
            }
        }

        // B1-B (2026-09-03): era forceRefresh=true — rebaixava o catálogo inteiro
        // (tempestade de rede) cada vez que um título não casava. Agora: carrega o
        // catálogo completo UMA vez por sessão; se já foi carregado, não refaz nada.
        val fullStats = runCatching { catalogManager.loadFullCatalog(forceRefresh = false) }.getOrNull()
        if (fullStats != null) {
            Log.i(
                "DetailsVM",
                "Catálogo completo carregado para resolver '$title': ${fullStats.totalVod} VOD, ${fullStats.totalSeries} séries"
            )
            val fullMatch = if (isSeries) catalogManager.findSeriesByTitle(title) else catalogManager.findVodByTitle(title)
            if (fullMatch != null && fullMatch.stream_id > 0) {
                val fullCandidate = nativeNormalize(fullMatch.name)
                if (isSafeTitleMatch(target, fullCandidate, diceSimilarity(target, fullCandidate))) {
                    Log.i("DetailsVM", "✅ Catálogo completo: '$title' → #${fullMatch.stream_id} (${fullMatch.name})")
                    return@withContext fullMatch.stream_id
                }
            }
        }
        
        // Fallback: busca na API (limitado)
        Log.w("DetailsVM", "Catálogo sem match para '$title', buscando na API...")
        val maxCategories = 40
        val maxPerCategory = 200
        try {
            val cats = if (isSeries) runCatching { xtream.getSeriesCategories() }.getOrDefault(emptyList())
                       else runCatching { xtream.getVodCategories() }.getOrDefault(emptyList())
            Log.i("DetailsVM", "resolveXtreamMatch: ${cats.size} categorias p/ '$title'")
            var best: com.mplayer.pro.network.api.XtreamStream? = null
            var bestScore = 0f
            var catCount = 0
            for (cat in cats) {
                if (catCount >= maxCategories) break
                catCount++
                val streams = if (isSeries) {
                    runCatching { xtream.getSeries(cat.category_id) }.getOrDefault(emptyList()).take(maxPerCategory)
                } else {
                    runCatching { xtream.getVodStreams(cat.category_id) }.getOrDefault(emptyList()).take(maxPerCategory)
                }
                for (s in streams) {
                    val score = diceSimilarity(target, nativeNormalize(s.name))
                    if (score > bestScore) { bestScore = score; best = s }
                    if (bestScore >= 1f) break
                }
                if (bestScore >= 1f) break
            }
            Log.i("DetailsVM", "resolveXtreamMatch('$title', isSeries=$isSeries) best=${best?.name} score=$bestScore -> ${best?.stream_id}")
            if (best != null && best.stream_id > 0 && isSafeTitleMatch(target, nativeNormalize(best.name), bestScore)) {
                best.stream_id
            } else {
                null
            }
        } catch (e: Exception) {
            Log.w("DetailsVM", "resolveXtreamMatch erro: ${e.message}")
            null
        }
    }

    /**
     * Carrega episódios do TMDB quando não há série correspondente no Xtream.
     * Paridade Web: TMDB seasons/episodes aparecem na tela de detalhes.
     */
    private suspend fun loadTmdbSeriesEpisodes(tmdbId: String) {
        try {
            val tmdbIdInt = tmdbId.removePrefix("tmdb_").toIntOrNull() ?: return
            val seasons = tmdb.getTvShowSeasons(tmdbIdInt)
            if (seasons.isEmpty()) {
                Log.w("DetailsVM", "Série TMDB sem temporadas: $tmdbId")
                return
            }
            
            val episodesMap = mutableMapOf<String, List<XtreamEpisode>>()
            val xtreamSeasons = mutableListOf<XtreamSeason>()
            
            for (season in seasons) {
                val seasonNumber = season.season_number ?: continue
                val episodeList = tmdb.getSeasonEpisodes(tmdbIdInt, seasonNumber)
                
                if (episodeList.isNotEmpty()) {
                    episodesMap[seasonNumber.toString()] = episodeList.map { ep ->
                        XtreamEpisode(
                            id = "tmdb_${ep.id}",
                            episode_num = ep.episode_number,
                            title = ep.name,
                            container_extension = null,
                            info = EpisodeInfo(
                                movie_image = ep.still_path?.let { "https://image.tmdb.org/t/p/w300$it" },
                                plot = ep.overview,
                                releasedate = ep.air_date,
                                rating = ep.vote_average?.toString(),
                                duration = ep.runtime?.let { "${it}min" }
                            ),
                            custom_sid = null,
                            added = null,
                            season = seasonNumber,
                            direct_source = null
                        )
                    }
                    xtreamSeasons.add(
                        XtreamSeason(
                            air_date = null,
                            episode_count = season.episode_count ?: episodeList.size,
                            id = season.id ?: seasonNumber,
                            name = season.name ?: "Temporada $seasonNumber",
                            overview = null,
                            season_number = seasonNumber,
                            vote_average = null,
                            cover = null,
                            cover_big = null
                        )
                    )
                }
            }
            
            _seasons.value = xtreamSeasons
            _episodesMap.value = episodesMap
            _selectedSeasonIndex.value = 0
            
            Log.i("DetailsVM", "loadTmdbSeriesEpisodes($tmdbId) seasons=${xtreamSeasons.size} episodes=${episodesMap.values.sumOf { it.size }}")
        } catch (e: Exception) {
            Log.e("DetailsVM", "Erro ao carregar episódios TMDB: ${e.message}")
        }
    }
    private suspend fun loadSeriesEpisodes(seriesId: Int) {
        val info = runCatching { xtream.getSeriesInfo(seriesId) }.getOrNull()
        if (info != null) {
            _seasons.value = info.seasons ?: emptyList()
            _episodesMap.value = info.episodes ?: emptyMap()
            _selectedSeasonIndex.value = 0
            android.util.Log.i("DetailsVM", "loadSeriesEpisodes($seriesId) seasons=${info.seasons?.size} episodes=${info.episodes?.values?.sumOf { it.size }}")
            // Aproveita para atualizar título/pôster/backdrop reais da fonte
            val cur = _item.value
            if (cur != null) {
                _item.value = cur.copy(
                    title = info.info?.name ?: cur.title,
                    posterUrl = info.info?.cover ?: cur.posterUrl,
                    backdropUrl = info.info?.backdrop_path?.firstOrNull() ?: cur.backdropUrl,
                    description = info.info?.plot ?: cur.description,
                    year = info.info?.releaseDate?.substringBefore("-") ?: cur.year,
                    rating = info.info?.rating ?: cur.rating
                )
            }
        }
    }

    /**
     * Fiel ao Web `categoryRecommendations`: busca outros itens da MESMA categoria
     * Xtream do conteúdo (excluindo o próprio). Quando vazio, o UI usa `similar` (TMDB).
     * Séries: getSeries(catId); Filmes: getVodStreams(catId). slice(0, 24).
     */
    private suspend fun loadCategoryRecommendations(categoryId: String?, excludeId: Int, isSeries: Boolean) {
        _categoryRecommendations.value = emptyList()
        if (categoryId.isNullOrBlank()) return
        try {
            val recs = if (isSeries) {
                runCatching { xtream.getSeries(categoryId) }.getOrDefault(emptyList())
                    .filter { it.stream_id != excludeId }.take(24)
                    .map { ContentItem(
                        id = "series_${it.stream_id}",
                        title = it.name,
                        posterUrl = it.cover ?: it.stream_icon,
                        backdropUrl = it.cover ?: it.stream_icon,
                        type = ContentType.SERIES,
                        year = "", rating = ""
                    ) }
            } else {
                runCatching { xtream.getVodStreams(categoryId) }.getOrDefault(emptyList())
                    .filter { it.stream_id != excludeId }.take(24)
                    .map { ContentItem(
                        id = "vod_${it.stream_id}",
                        title = it.name,
                        posterUrl = it.stream_icon,
                        type = ContentType.MOVIE,
                        year = "", rating = ""
                    ) }
            }
            android.util.Log.i("DetailsVM", "loadCategoryRecommendations(cat=$categoryId) -> ${recs.size} itens")
            if (recs.isNotEmpty()) _categoryRecommendations.value = recs
        } catch (e: Exception) {
            android.util.Log.w("DetailsVM", "loadCategoryRecommendations erro: ${e.message}")
        }
    }

    /**
     * Carrega recomendações similares enriquecidas com obras canônicas do banco (content_work).
     * Mapeia automaticamente cada obra recomendada para o stream real do acervo.
     */
    private suspend fun loadEnrichedSimilar(tmdbId: String, isMovie: Boolean) {
        val rawSimilar = runCatching { tmdb.getSimilar(tmdbId, isMovie) }.getOrDefault(emptyList())
        val enriched = if (rawSimilar.isNotEmpty()) {
            rawSimilar.map { sim ->
                val tid = sim.id.removePrefix("tmdb_").toIntOrNull()
                if (tid != null && tid > 0) {
                    val consolidated = runCatching {
                        db.contentWorkDao().findConsolidatedWorkWithSourceByTmdb(tid, if (isMovie) "movie" else "series")
                    }.getOrNull()
                    if (consolidated != null && consolidated.stream_id > 0) {
                        sim.copy(
                            id = if (isMovie) "vod_${consolidated.stream_id}" else "series_${consolidated.stream_id}",
                            streamUrl = xtream.buildStreamUrl(consolidated.stream_id, if (isMovie) "movie" else "series", "mp4")
                        )
                    } else {
                        sim
                    }
                } else {
                    sim
                }
            }
        } else {
            emptyList()
        }

        if (enriched.isNotEmpty()) {
            _similar.value = enriched
        } else {
            val fallbackWorks = runCatching {
                db.contentWorkDao().getTopRatedConsolidatedWorks(
                    contentType = if (isMovie) "movie" else "series",
                    minRating = 6.0,
                    limit = 20,
                    offset = 0
                )
            }.getOrNull() ?: emptyList()
            if (fallbackWorks.isNotEmpty()) {
                _similar.value = fallbackWorks.map { w ->
                    ContentItem(
                        id = if (isMovie) "vod_${w.stream_id}" else "series_${w.stream_id}",
                        title = w.title,
                        posterUrl = w.poster_url,
                        backdropUrl = w.backdrop_url,
                        type = if (isMovie) ContentType.MOVIE else ContentType.SERIES,
                        year = w.year,
                        rating = w.rating,
                        description = w.overview,
                        streamUrl = xtream.buildStreamUrl(w.stream_id, if (isMovie) "movie" else "series", "mp4")
                    )
                }
            }
        }
    }
}

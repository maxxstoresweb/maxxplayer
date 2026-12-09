package com.mplayer.pro.features.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.core.utils.SessionManager
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.network.api.XtreamStream
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.kodein.di.DIAware
import org.kodein.di.instance

/**
 * Dados de um resultado de busca.
 */
data class SearchItem(
    val id: String,
    val title: String,
    val type: String, // LIVE | MOVIE | SERIES
    val posterUrl: String?,
    val streamId: String,
    val seriesId: String,
    val streamUrl: String? = null,
    // NOVO: campos para dedupe, multi-servidor e filtros reais
    val workId: String? = null,           // ContentWorkEntity.work_id
    val serverId: String? = null,         // VodEntity.server_id
    val platformId: String? = null,       // ContentWorkEntity.platform_id
    val isAnime: Boolean = false          // ContentWorkEntity.is_anime
)

/**
 * Filtros de busca disponíveis.
 */
enum class SearchFilter { ALL, MOVIE, SERIES, ANIME }

/**
 * Estados de UI da busca.
 */
sealed interface SearchUiState {
    object Idle : SearchUiState
    data class Loading(val isFirstLoad: Boolean) : SearchUiState
    data class Results(
        val items: List<SearchItem>,
        val filter: SearchFilter,
        val query: String,
        val hasMore: Boolean
    ) : SearchUiState
    data class Error(val message: String, val query: String) : SearchUiState
    data class Empty(val query: String, val filter: SearchFilter) : SearchUiState
}

/**
 * [SearchViewModel] — busca sobre dados REAIS Xtream (canais + VOD + séries).
 * Espelha a WEB /search que busca sobre allChannels + homeCategories.
 */
@OptIn(kotlinx.coroutines.FlowPreview::class)
class SearchViewModel : ViewModel(), DIAware {

    override val di by lazy { (MaxxApplication.instance).di }

    private val repository: com.mplayer.pro.network.repository.XtreamRepository by instance()
    private val db: AppDatabase by instance()
    private val historyRepository: SearchHistoryRepository by instance()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _filter = MutableStateFlow(SearchFilter.ALL)
    val filter: StateFlow<SearchFilter> = _filter

    private val _history = MutableStateFlow<List<SearchHistoryItem>>(emptyList())
    val history: StateFlow<List<SearchHistoryItem>> = _history

    private val _allItems = MutableStateFlow<List<SearchItem>>(emptyList())
    val allItems: StateFlow<List<SearchItem>> = _allItems

    private val _results = MutableStateFlow<List<SearchItem>>(emptyList())
    val results: StateFlow<List<SearchItem>> = _results

    private val _totalCount = MutableStateFlow(0)
    val totalCount: StateFlow<Int> = _totalCount

    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState

    private val searchJob = SupervisorJob()
    private val searchScope = CoroutineScope(Dispatchers.Main + searchJob)
    private var activeSearchJob: kotlinx.coroutines.Job? = null

    init {
        val url = SessionManager.getUrl()
        val user = SessionManager.getUser()
        val pass = SessionManager.getPass()
        if (!url.isNullOrEmpty() && !user.isNullOrEmpty() && !pass.isNullOrEmpty()) {
            repository.initialize(url, user, pass)
            loadIndex()
        }
    }

    private val ADULT_NAME_RE = Regex(
        "(xxx|adult|xrated|x rating|porn|porno|pornô|onlyfans|brasileirinhas|hentai|sexhot|sexprazer|" +
            "sextreme|erotica|erotico|erótica|erótico|playboy|prive|venus|venuz|redlight|hardcore|softcore|" +
            "cumfiesta|daredorm|analmom|adultos|adulto|spicy|for adults|adults only|sexy|tushy|brazzers|🔞)",
        RegexOption.IGNORE_CASE
    )

    fun loadIndex() {
        viewModelScope.launch {
            _uiState.value = SearchUiState.Loading(isFirstLoad = true)
            withContext(Dispatchers.IO) {
                val worksCount = runCatching { db.contentWorkDao().getEligibleWorkCount() }.getOrDefault(0)
                val liveCount = runCatching { db.vodDao().getLiveChannelCount() }.getOrDefault(0)
                val total = worksCount + liveCount
                _totalCount.value = total
                Log.i("SearchViewModel", "SMARTCATÁLOGO BUSCA: $worksCount obras + $liveCount canais = $total títulos elegíveis")
            }
            loadHistory()
            _uiState.value = SearchUiState.Empty(query = "", filter = _filter.value)
        }
    }

    fun loadHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val accountId = SessionManager.getUser() ?: "default_account"
            val profileId = SessionManager.getEffectiveProfileId().toString()
            val items = runCatching { historyRepository.getHistory(accountId, profileId) }.getOrDefault(emptyList())
            _history.value = items
        }
    }

    fun recordSearch(queryText: String, platformId: String? = null) {
        val q = queryText.trim()
        if (q.length < 2) return
        viewModelScope.launch(Dispatchers.IO) {
            val accountId = SessionManager.getUser() ?: "default_account"
            val profileId = SessionManager.getEffectiveProfileId().toString()
            runCatching {
                historyRepository.addOrUpdate(accountId, profileId, q, platformId)
                loadHistory()
            }
        }
    }

    fun removeHistoryItem(queryText: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val accountId = SessionManager.getUser() ?: "default_account"
            val profileId = SessionManager.getEffectiveProfileId().toString()
            runCatching {
                historyRepository.remove(accountId, profileId, queryText)
                loadHistory()
            }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch(Dispatchers.IO) {
            val accountId = SessionManager.getUser() ?: "default_account"
            val profileId = SessionManager.getEffectiveProfileId().toString()
            runCatching {
                historyRepository.clearAll(accountId, profileId)
                _history.value = emptyList()
            }
        }
    }

    fun setQuery(q: String) {
        _query.value = q
    }

    fun setFilter(f: SearchFilter) {
        _filter.value = f
    }

    fun clearQuery() {
        _query.value = ""
    }

    init {
        searchScope.launch {
            combine(_query.debounce(300), _filter) { query, filter ->
                Pair(query, filter)
            }.collect { (query, filter) ->
                runSearch(query, filter)
            }
        }
    }

    private fun runSearch(query: String, filter: SearchFilter) {
        val q = query.trim()
        if (q.isEmpty()) {
            _results.value = emptyList()
            _uiState.value = SearchUiState.Empty(query = "", filter = filter)
            return
        }
        _uiState.value = SearchUiState.Loading(isFirstLoad = false)
        
        activeSearchJob?.cancel()
        activeSearchJob = viewModelScope.launch(Dispatchers.IO) {
            val typeFilter = when (filter) {
                SearchFilter.MOVIE -> "movie"
                SearchFilter.SERIES -> "series"
                else -> null
            }
            val isAnimeFilter = if (filter == SearchFilter.ANIME) 1 else null

            // 1. Busca direcionada nas obras únicas do SmartCatálogo
            val works = runCatching {
                db.contentWorkDao().searchConsolidatedWorks(
                    query = q,
                    type = typeFilter,
                    isAnime = isAnimeFilter,
                    limit = 80
                )
            }.getOrDefault(emptyList())

            val activeServer = runCatching {
                db.serverDao().getServers().firstOrNull { it.isActive }?.serverId ?: 1
            }.getOrDefault(1)

            val workItems = works.map { w ->
                val isSeries = w.content_type == "series"
                SearchItem(
                    id = when {
                        isSeries && w.server_id != activeServer -> "series_s${w.server_id}_${w.stream_id}"
                        isSeries -> "series_${w.stream_id}"
                        w.server_id != activeServer -> "vod_s${w.server_id}_${w.stream_id}"
                        else -> "vod_${w.stream_id}"
                    },
                    title = w.title,
                    type = if (isSeries) "SERIES" else "MOVIE",
                    posterUrl = w.poster_url ?: w.backdrop_url,
                    streamId = if (isSeries) "" else w.stream_id.toString(),
                    seriesId = if (isSeries) w.stream_id.toString() else "",
                    serverId = w.server_id.toString(),
                    workId = w.work_id.toString(),
                    platformId = w.platform_id,
                    isAnime = w.is_anime == 1
                )
            }

            // 2. Fallback VOD caso a busca nas obras consolidadas retorne pouco (garante 100% de cobertura)
            val fallbackVodItems = if (workItems.size < 10 && filter != SearchFilter.ANIME) {
                val vodTypeFilter = when (filter) {
                    SearchFilter.MOVIE -> "movie"
                    SearchFilter.SERIES -> "series"
                    else -> null
                }
                runCatching {
                    db.vodDao().searchVodByTitle(q, limit = 40)
                }.getOrDefault(emptyList()).filter { v ->
                    (vodTypeFilter == null || v.stream_type == vodTypeFilter) &&
                    !workItems.any { it.streamId == v.stream_id.toString() || it.seriesId == v.stream_id.toString() }
                }.map { v ->
                    val isSeries = v.stream_type == "series"
                    SearchItem(
                        id = when {
                            isSeries && v.server_id != activeServer -> "series_s${v.server_id}_${v.stream_id}"
                            isSeries -> "series_${v.stream_id}"
                            v.server_id != activeServer -> "vod_s${v.server_id}_${v.stream_id}"
                            else -> "vod_${v.stream_id}"
                        },
                        title = v.name,
                        type = if (isSeries) "SERIES" else "MOVIE",
                        posterUrl = v.cover ?: v.stream_icon,
                        streamId = if (isSeries) "" else v.stream_id.toString(),
                        seriesId = if (isSeries) v.stream_id.toString() else "",
                        serverId = v.server_id.toString()
                    )
                }
            } else emptyList()

            val isKids = SessionManager.getActiveIsKids()

            // Busca restrita a obras e catálogo VOD/Séries/Animes (sem canais ao vivo)
            val combined = (workItems + fallbackVodItems).distinctBy { it.id }

            withContext(Dispatchers.Main) {
                _results.value = combined
                _uiState.value = if (combined.isEmpty()) {
                    SearchUiState.Empty(query = q, filter = filter)
                } else {
                    SearchUiState.Results(
                        items = combined,
                        filter = filter,
                        query = q,
                        hasMore = false
                    )
                }
            }
        }
    }

    private fun fromStream(stream: XtreamStream, type: String): SearchItem {
        val isSeries = type == "SERIES"
        return SearchItem(
            id = when (type) {
                "LIVE" -> "live_${stream.stream_id}"
                "SERIES" -> "series_${stream.stream_id}"
                else -> "vod_${stream.stream_id}"
            },
            title = stream.name,
            type = type,
            posterUrl = stream.cover ?: stream.stream_icon,
            streamId = if (isSeries) "" else stream.stream_id.toString(),
            seriesId = if (isSeries) stream.stream_id.toString() else "",
            streamUrl = stream.streamUrl
            // Nota: workId, serverId, platformId, isAnime só são preenchidos ao carregar do Room
        )
    }

    override fun onCleared() {
        super.onCleared()
        searchJob.cancel()
    }
}
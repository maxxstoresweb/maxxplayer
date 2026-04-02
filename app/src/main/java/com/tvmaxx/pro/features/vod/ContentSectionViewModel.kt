package com.tvmaxx.pro.features.vod

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.ContentType
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

class ContentSectionViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    
    private val xtreamRepository: com.tvmaxx.pro.network.repository.XtreamRepository by instance()
    private val sportsRepository: com.tvmaxx.pro.network.repository.SportsRepository by instance()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _matches = MutableStateFlow<List<com.tvmaxx.pro.network.api.SportMatch>>(emptyList())
    val matches: StateFlow<List<com.tvmaxx.pro.network.api.SportMatch>> = _matches

    private val platformKeywords = listOf(
        "NETFLIX", "AMAZON", "PRIME", "HBO", "DISNEY", "STAR+", "PARAMOUNT", 
        "GLOBOPLAY", "APPLE TV", "CUEVANA", "PELICULAS", "POPULARES", "ONLYFANS", "OF ", 
        "BRASILEIRINHAS", "SEXHOT", "SEXPRAZER", "BRAZZERS", "TUSHY", "DADCRUSH", 
        "BFFS", "CUMFIESTA", "DAREDORM", "CRAZYCOLLEGEGFS", "YESGIRLZ", "KATAS", 
        "PURE TABOO", "SCAMANGELS", "BELLA DA SEMANA", "MARVEL", "UCM", "OSCAR", "SHOWS", "STAND UP",
        "MUBI", "MGM", "LOOKE", "UNIVER VIDEO", "OLDFLIX", "LIONSGATE", "CRUNCHYROLL", "NATAL", "KARAOKÊ", "COLETÂNEA"
    )

    private val sportsKeywords = listOf(
        "FUTEBOL", "UFC", "COMBATE", "ESPORTE", "CONMEBOL", "LIBERTADORES", 
        "BRASILEIRAO", "CHAMPIONS", "PREMIERE", "DAZN", "SKY SPORTS", "ESPN", "FOX SPORTS",
        "NFL", "NBA", "TENIS", "MOTOGP", "F1", "FÓRMULA", "JOGOS DO DIA", "BRASILEIRÃO",
        "SPORTV", "X SPORTS", "XSPORTS", "SPORTYNET"
    )

    // IDs de Jogos do Dia de todos os 6 servidores — só devem aparecer na aba Esportes
    private val jogosDodiaCategoryIds = setOf(
        "3557", // ultraflex.top
        "641",  // upro1.shop
        "475",  // cdn.primemax.site
        "99",   // bkpac.cc (Eventos do Dia)
        "36",   // fivestars.site
        "1"     // z01.shop
    )

    fun loadContent(type: ContentType, platformFilter: String? = null) {
        viewModelScope.launch {
            // --- SMART CACHE: Carregamento Instantâneo ---
            if (_categories.value.isEmpty()) {
                val cached = loadCache(type)
                if (cached != null) {
                    android.util.Log.d("ContentSectionViewModel", "🧠 Smart Cache: Catálogo carregado (${cached.size} cats)")
                    _categories.value = cached
                }
            }

            _isLoading.value = true
            try {
                if (type == ContentType.SPORT) {
                    // Buscar jogos reais (SportsData.io e Maxx Sports API)
                    val soccerGames = sportsRepository.getTodayGames()
                    val maxxMatches = sportsRepository.getMaxxLiveMatches()
                    val mappedSoccer = soccerGames.map { game ->
                        com.tvmaxx.pro.network.api.SportMatch(
                            id = game.id.toString(),
                            league = game.competitionName ?: "SOCCER",
                            homeTeamId = game.homeTeamId,
                            awayTeamId = game.awayTeamId,
                            homeTeam = game.homeTeam,
                            awayTeam = game.awayTeam,
                            homeScore = (game.homeScore ?: 0).toString(),
                            awayScore = (game.awayScore ?: 0).toString(),
                            time = game.status ?: "Scheduled",
                            status = if (game.status == "InProgress") "LIVE" else if (game.status == "Final") "FINISHED" else "UPCOMING"
                        )
                    }
                    _matches.value = maxxMatches + mappedSoccer
                }

                val allCategories = mutableListOf<com.tvmaxx.pro.network.api.XtreamCategory>()
                val actions = when (type) {
                    ContentType.MOVIE -> listOf("get_vod_categories" to "get_vod_streams")
                    ContentType.SERIES -> listOf("get_series_categories" to "get_series")
                    ContentType.SPORT -> listOf("get_live_categories" to "get_live_streams")
                    ContentType.VOD_UNIFIED -> listOf("get_vod_categories" to "get_vod_streams", "get_series_categories" to "get_series")
                    else -> return@launch
                }

                val result = mutableListOf<Category>()
                val actualFilter = if (platformFilter == "MAXX PLAY") null else platformFilter

                for ((catAction, streamAction) in actions) {
                    val xtreamCategories = xtreamRepository.getCategories(catAction)
                    
                    val filteredCategories = when (type) {
                        ContentType.SPORT -> {
                            xtreamCategories.filter { cat ->
                                val nameUpper = cat.category_name.uppercase()
                                val isJogos = cat.category_id in jogosDodiaCategoryIds
                                val isSports = sportsKeywords.any { keyword -> nameUpper.contains(keyword) }
                                isJogos || isSports
                            }
                        }
                        else -> {
                             if (actualFilter != null) {
                                val filterUpper = actualFilter.uppercase()
                                xtreamCategories.filter { it.category_name.uppercase().contains(filterUpper) }
                             } else {
                                xtreamCategories.filter { cat ->
                                    val nameUpper = cat.category_name.uppercase()
                                    platformKeywords.none { keyword -> nameUpper.contains(keyword) }
                                }
                             }
                        }
                    }

                    result.addAll(filteredCategories.mapNotNull { xtreamCat ->
                        try {
                            val streams = xtreamRepository.getStreams(streamAction, xtreamCat.category_id)
                            val itemType = if (catAction.contains("series")) ContentType.SERIES else ContentType.MOVIE
                            val streamType = if (itemType == ContentType.SERIES) "series" else "movie"

                            // --- MAXX PRO SMART GROUPING ---
                            val groupedStreams = streams.groupBy { com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(it.name).first }
                            val sortedStreams = groupedStreams.values.map { g ->
                                val first = g.first()
                                val extension = first.container_extension ?: "mp4"
                                
                                val variants = g.map { v ->
                                    com.tvmaxx.pro.network.api.ContentVariant(
                                        id = v.stream_id.toString(),
                                        title = com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(v.name).second,
                                        streamUrl = xtreamRepository.buildStreamUrl(v.stream_id, streamType, extension)
                                    )
                                }.sortedByDescending { it.title }

                                ContentItem(
                                    id = "iptv_${streamType}_${first.stream_id}",
                                    title = com.tvmaxx.pro.engine.quality.SmartLayer.normalizeVodName(first.name).first,
                                    posterUrl = first.stream_icon ?: first.cover ?: "",
                                    backdropUrl = null, // Evita fundo esticado em IPTV puro
                                    rating = "0.0",
                                    year = "",
                                    streamUrl = variants.first().streamUrl,
                                    type = itemType,
                                    variants = variants
                                )
                            }

                            // --- REMOVER DUPLICADOS (SMART LAYER) ---
                            val cleanStreams = com.tvmaxx.pro.engine.quality.SmartLayer.removeDuplicates(sortedStreams) { it.title + it.year }

                            if (cleanStreams.isNotEmpty()) {
                                Category(
                                    id = xtreamCat.category_id + "_" + itemType.name,
                                    title = xtreamCat.category_name,
                                    items = cleanStreams
                                )
                            } else null
                        } catch (e: Exception) {
                            null
                        }
                    }.filter { it.items.isNotEmpty() })
                }

                _categories.value = result
                saveCache(type, result) // Salva catálogo para carregamento offline/instantâneo
                _isLoading.value = false
            } catch (e: Exception) {
                android.util.Log.e("ContentSectionViewModel", "❌ Erro ao carregar conteúdo: ${e.message}")
                _isLoading.value = false
            }
        }
    }

    // --- SMART CACHE PERSISTENCE ---
    private fun saveCache(type: ContentType, categories: List<Category>) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val context = MaxxApplication.instance
                val user = com.tvmaxx.pro.core.utils.SessionManager.getUser() ?: "default"
                val fileName = "cache_${type.name.lowercase()}_$user.json"
                val file = java.io.File(context.filesDir, fileName)
                val json = com.google.gson.Gson().toJson(categories)
                file.writeText(json)
            } catch (e: Exception) {
                android.util.Log.e("ContentSectionViewModel", "Erro ao salvar cache", e)
            }
        }
    }

    private fun loadCache(type: ContentType): List<Category>? {
        return try {
            val context = MaxxApplication.instance
            val user = com.tvmaxx.pro.core.utils.SessionManager.getUser() ?: "default"
            val fileName = "cache_${type.name.lowercase()}_$user.json"
            val file = java.io.File(context.filesDir, fileName)
            if (file.exists()) {
                val json = file.readText()
                val itemType = object : com.google.gson.reflect.TypeToken<List<Category>>() {}.type
                com.google.gson.Gson().fromJson<List<Category>>(json, itemType)
            } else null
        } catch (e: Exception) {
            null
        }
    }

    fun getStreamUrl(streamId: Int): String {
        return xtreamRepository.buildStreamUrl(streamId, "live", "ts")
    }
}

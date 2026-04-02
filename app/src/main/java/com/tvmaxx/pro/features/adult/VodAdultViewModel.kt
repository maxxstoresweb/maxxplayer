package com.tvmaxx.pro.features.adult

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.ContentType
import com.tvmaxx.pro.network.api.ContentVariant
import com.tvmaxx.pro.network.repository.XtreamRepository
import com.tvmaxx.pro.engine.quality.SmartLayer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication

class VodAdultViewModel : ViewModel(), DIAware {
    override val di by lazy { (MaxxApplication.instance).di }
    private val xtreamRepository: XtreamRepository by instance()

    private val _adultCategories = MutableStateFlow<List<Category>>(emptyList())
    val adultCategories: StateFlow<List<Category>> = _adultCategories

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val adultKeywords = listOf(
        "ONLYFANS", "OF ", "BRAZZERS", "TUSHY", "DADCRUSH", "BFFS", "CUMFIESTA", 
        "DAREDORM", "CRAZYCOLLEGEGFS", "MONSTERS OF COCK", "REAL TEENS", "YESGIRLZ", 
        "KATAS", "PURE TABOO", "SCAMANGELS", "MY STEP SISTER", "BELLA DA SEMANA",
        "SEXHOT", "SEXPRAZER", "BRASILEIRINHAS", "PLAYBOY", "XXX", "ADULTO"
    )

    fun loadAdultContent() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // Buscar Filmes e Séries Adultas
                val actions = listOf(
                    "get_vod_categories" to "get_vod_streams",
                    "get_series_categories" to "get_series"
                )

                val allResults = mutableListOf<Category>()

                for ((catAction, streamAction) in actions) {
                    val xtreamCategories = xtreamRepository.getCategories(catAction)
                    
                    val filteredCats = xtreamCategories.filter { cat ->
                        val nameUpper = cat.category_name.uppercase()
                        adultKeywords.any { it in nameUpper } || nameUpper.contains("XXX") || nameUpper.contains("🔞")
                    }

                    val categoriesResult = filteredCats.mapNotNull { xtreamCat ->
                        try {
                            val streams = xtreamRepository.getStreams(streamAction, xtreamCat.category_id)
                            val isSeries = catAction.contains("series")
                            val contentType = if (isSeries) ContentType.SERIES else ContentType.MOVIE
                            val streamType = if (isSeries) "series" else "movie"

                            // Agrupamento Inteligente
                            val grouped = streams.groupBy { SmartLayer.normalizeVodName(it.name).first }
                            
                            val items = grouped.values.map { g ->
                                val first = g.first()
                                val variants = g.map { v ->
                                    ContentVariant(
                                        id = v.stream_id.toString(),
                                        title = SmartLayer.normalizeVodName(v.name).second,
                                        streamUrl = xtreamRepository.buildStreamUrl(v.stream_id, streamType, first.container_extension ?: "mp4")
                                    )
                                }.sortedByDescending { it.title }

                                ContentItem(
                                    id = "adult_${streamType}_${first.stream_id}",
                                    title = SmartLayer.normalizeVodName(first.name).first,
                                    posterUrl = first.stream_icon ?: first.cover ?: "",
                                    backdropUrl = first.cover ?: "",
                                    rating = "18+",
                                    year = "",
                                    streamUrl = variants.first().streamUrl,
                                    type = contentType,
                                    variants = variants
                                )
                            }

                            if (items.isNotEmpty()) {
                                Category(xtreamCat.category_id, xtreamCat.category_name, items)
                            } else null
                        } catch (e: Exception) { null }
                    }
                    allResults.addAll(categoriesResult)
                }

                _adultCategories.value = allResults
            } catch (e: Exception) {
                android.util.Log.e("VodAdultViewModel", "Erro ao carregar MaxxAdult", e)
            } finally {
                _isLoading.value = false
            }
        }
    }
}

package com.tvmaxx.pro.features.sports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.network.api.ContentType
import com.tvmaxx.pro.network.repository.XtreamRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.kodein.di.DIAware
import org.kodein.di.instance

/**
 * Carrega VODs de Esportes (Futebol + Lutas) para as telas Sports & Fight.
 * Filtra categorias usando SmartCategorySportsProvider e SmartCategoryFightProvider.
 */
class VodSportsViewModel : ViewModel(), DIAware {
    override val di by lazy { MaxxApplication.instance.di }
    private val xtreamRepository: XtreamRepository by instance()

    // ── Soccer VODs ───────────────────────────────────────────────────────────
    private val _soccerVods = MutableStateFlow<List<Category>>(emptyList())
    val soccerVods: StateFlow<List<Category>> = _soccerVods

    // ── Fight VODs ────────────────────────────────────────────────────────────
    private val _fightVods = MutableStateFlow<List<Category>>(emptyList())
    val fightVods: StateFlow<List<Category>> = _fightVods

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadVods()
    }

    fun loadVods() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val vodCategories = xtreamRepository.getVodCategories()

                // ── Soccer: filtra por keywords ──────────────────────────────
                val soccerSmarts = SmartCategorySportsProvider.categories
                    .filter { it.id == "sports_soccer" }

                val soccerCats = mutableListOf<Category>()
                for (smart in soccerSmarts) {
                    val matched = vodCategories.filter { cat ->
                        val nameUpper = cat.category_name.uppercase()
                        val byId = smart.serverCategoryIds.contains(cat.category_id)
                        val byKeyword = smart.keywords.any { kw -> nameUpper.contains(kw.uppercase()) }
                        byId || byKeyword
                    }
                    for (cat in matched) {
                        val streams = xtreamRepository.getVodStreams(cat.category_id)
                        if (streams.isNotEmpty()) {
                            soccerCats.add(
                                Category(
                                    id = "soccer_${cat.category_id}",
                                    title = "⚽ ${cat.category_name}",
                                    items = streams.take(20).map { stream ->
                                        ContentItem(
                                            id = stream.stream_id.toString(),
                                            title = stream.name,
                                            posterUrl = stream.stream_icon ?: stream.cover,
                                            streamUrl = xtreamRepository.buildStreamUrl(stream.stream_id, "movie", stream.container_extension ?: "mp4"),
                                            type = ContentType.MOVIE
                                        )
                                    }
                                )
                            )
                        }
                    }
                }
                _soccerVods.value = soccerCats.distinctBy { it.id }

                // ── Fight: filtra por IDs e keywords UFC/MMA/WWE ─────────────
                val fightSmarts = SmartCategoryFightProvider.categories
                val fightCats = mutableListOf<Category>()

                for (smart in fightSmarts) {
                    val matched = vodCategories.filter { cat ->
                        val nameUpper = cat.category_name.uppercase()
                        val byId = smart.serverCategoryIds.contains(cat.category_id)
                        val byKeyword = smart.keywords.any { kw -> nameUpper.contains(kw.uppercase()) }
                        byId || byKeyword
                    }
                    for (cat in matched) {
                        val streams = xtreamRepository.getVodStreams(cat.category_id)
                        if (streams.isNotEmpty()) {
                            fightCats.add(
                                Category(
                                    id = "fight_${cat.category_id}",
                                    title = "${smart.label.split(" ").first()} ${cat.category_name}",
                                    items = streams.take(20).map { stream ->
                                        ContentItem(
                                            id = stream.stream_id.toString(),
                                            title = stream.name,
                                            posterUrl = stream.stream_icon ?: stream.cover,
                                            streamUrl = xtreamRepository.buildStreamUrl(stream.stream_id, "movie", stream.container_extension ?: "mp4"),
                                            type = ContentType.MOVIE
                                        )
                                    }
                                )
                            )
                        }
                    }
                }
                _fightVods.value = fightCats.distinctBy { it.id }

            } catch (e: Exception) {
                android.util.Log.e("VodSportsViewModel", "Erro ao carregar VODs: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }
}

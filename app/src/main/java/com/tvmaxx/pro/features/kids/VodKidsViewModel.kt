package com.tvmaxx.pro.features.kids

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
 * ViewModel para a tela MAXX KIDS
 * Carrega VODs e Séries infantis usando SmartCategoryKidsProvider
 */
class VodKidsViewModel : ViewModel(), DIAware {
    override val di by lazy { MaxxApplication.instance.di }
    private val xtreamRepository: XtreamRepository by instance()
    private val tmdbRepository: com.tvmaxx.pro.network.repository.TmdbRepository by instance()

    private val _seriesKids = MutableStateFlow<List<Category>>(emptyList())
    val seriesKids: StateFlow<List<Category>> = _seriesKids

    private val _filmesKids = MutableStateFlow<List<Category>>(emptyList())
    val filmesKids: StateFlow<List<Category>> = _filmesKids

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadKidsContent()
    }

    private fun loadKidsContent() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // ── SÉRIES KIDS ──────────────────────────────────────────────
                val seriesCats = xtreamRepository.getSeriesCategories()
                val seriesResult = mutableListOf<Category>()

                for (smart in SmartCategoryKidsProvider.seriesCategories) {
                    val matched = seriesCats.filter { cat ->
                        val nameUpper = cat.category_name.uppercase()
                        val byId = smart.serverCategoryIds.contains(cat.category_id)
                        val byKeyword = smart.keywords.any { kw -> nameUpper.contains(kw.uppercase()) }
                        byId || byKeyword
                    }
                    for (cat in matched.take(3)) { // max 3 categorias por smart
                        val streams = xtreamRepository.getSeries(cat.category_id)
                        if (streams.isNotEmpty()) {
                            seriesResult.add(
                                Category(
                                    id = "ks_${cat.category_id}",
                                    title = "${smart.label.split(" ").first()} ${cat.category_name}",
                                    items = streams.take(15).map { s ->
                                        ContentItem(
                                            id = "kids_s_${s.stream_id}",
                                            title = s.name,
                                            posterUrl = s.stream_icon ?: s.cover,
                                            type = ContentType.SERIES
                                        )
                                    }
                                )
                            )
                        }
                    }
                }
                _seriesKids.value = seriesResult.distinctBy { it.id }

                // ── FASE 1.5: Buscar Logos para Séries Kids ──────────────────────
                seriesResult.firstOrNull()?.items?.take(5)?.forEach { item ->
                    launch {
                        val tmdb = tmdbRepository.searchTv(item.title)
                        tmdb?.let {
                            val logo = tmdbRepository.getTitleLogoUrl(it.id.toString(), false)
                            if (logo != null) {
                                updateItemLogo(item.id, logo)
                            }
                        }
                    }
                }

                // ── FILMES KIDS ──────────────────────────────────────────────
                val vodCats = xtreamRepository.getVodCategories()
                val filmesResult = mutableListOf<Category>()

                for (smart in SmartCategoryKidsProvider.filmesCategories) {
                    val matched = vodCats.filter { cat ->
                        val nameUpper = cat.category_name.uppercase()
                        val byId = smart.serverCategoryIds.contains(cat.category_id)
                        val byKeyword = smart.keywords.any { kw -> nameUpper.contains(kw.uppercase()) }
                        byId || byKeyword
                    }
                    for (cat in matched.take(3)) {
                        val streams = xtreamRepository.getVodStreams(cat.category_id)
                        if (streams.isNotEmpty()) {
                            filmesResult.add(
                                Category(
                                    id = "kf_${cat.category_id}",
                                    title = "${smart.label.split(" ").first()} ${cat.category_name}",
                                    items = streams.take(15).map { s ->
                                        ContentItem(
                                            id = "kids_m_${s.stream_id}",
                                            title = s.name,
                                            posterUrl = s.stream_icon ?: s.cover,
                                            // streamUrl removido: navegação vai para Detalhes primeiro
                                            type = ContentType.MOVIE
                                        )
                                    }
                                )
                            )
                        }
                    }
                }
                _filmesKids.value = filmesResult.distinctBy { it.id }

                // ── FASE 2.5: Buscar Logos para Filmes Kids ──────────────────────
                filmesResult.firstOrNull()?.items?.take(5)?.forEach { item ->
                    launch {
                        val tmdb = tmdbRepository.searchMovie(item.title)
                        tmdb?.let {
                            val logo = tmdbRepository.getTitleLogoUrl(it.id.toString(), true)
                            if (logo != null) {
                                updateItemLogo(item.id, logo)
                            }
                        }
                    }
                }

            } catch (e: Exception) {
                android.util.Log.e("VodKidsViewModel", "Erro ao carregar conteúdo kids: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun updateItemLogo(itemId: String, logoUrl: String) {
        // Atualiza Séries
        _seriesKids.value = _seriesKids.value.map { cat ->
            cat.copy(items = cat.items.map { item ->
                if (item.id == itemId) item.copy(logoUrl = logoUrl) else item
            })
        }
        // Atualiza Filmes
        _filmesKids.value = _filmesKids.value.map { cat ->
            cat.copy(items = cat.items.map { item ->
                if (item.id == itemId) item.copy(logoUrl = logoUrl) else item
            })
        }
    }
}

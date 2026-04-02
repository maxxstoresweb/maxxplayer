package com.tvmaxx.pro.features.animes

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
 * ViewModel para a tela MAXX ANIME
 * Carrega Séries + Filmes + Gêneros de anime via Xtream API
 */
class VodAnimeViewModel : ViewModel(), DIAware {
    override val di by lazy { MaxxApplication.instance.di }
    private val xtreamRepository: XtreamRepository by instance()
    private val tmdbRepository: com.tvmaxx.pro.network.repository.TmdbRepository by instance()

    // ── Séries Anime ──────────────────────────────────────────────────────────
    private val _animeSeries = MutableStateFlow<List<Category>>(emptyList())
    val animeSeries: StateFlow<List<Category>> = _animeSeries

    // ── Filmes Anime ──────────────────────────────────────────────────────────
    private val _animeFilmes = MutableStateFlow<List<Category>>(emptyList())
    val animeFilmes: StateFlow<List<Category>> = _animeFilmes

    // ── Ranking (top items from first category) ───────────────────────────────
    private val _animeRanking = MutableStateFlow<List<ContentItem>>(emptyList())
    val animeRanking: StateFlow<List<ContentItem>> = _animeRanking

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading

    init {
        loadAnimeContent()
    }

    private fun loadAnimeContent() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                // ── SÉRIES ───────────────────────────────────────────────────
                val seriesCats = xtreamRepository.getSeriesCategories()
                val seriesResult = mutableListOf<Category>()

                val allSmarts = SmartCategoryAnimesProvider.seriesCategories +
                        SmartCategoryAnimesProvider.genreCategories

                for (smart in allSmarts) {
                    val matched = seriesCats.filter { cat ->
                        val nameUpper = cat.category_name.uppercase()
                        val byId = smart.serverCategoryIds.contains(cat.category_id)
                        val byKeyword = smart.keywords.any { kw -> nameUpper.contains(kw.uppercase()) }
                        byId || byKeyword
                    }
                    for (cat in matched.take(2)) {
                        val streams = xtreamRepository.getSeries(cat.category_id)
                        if (streams.isNotEmpty()) {
                            seriesResult.add(
                                Category(
                                    id = "as_${cat.category_id}",
                                    title = "${smart.label.split(" ").take(2).joinToString(" ")} ${cat.category_name}",
                                    items = streams.take(15).map { s ->
                                        ContentItem(
                                            id = "anime_s_${s.stream_id}",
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
                _animeSeries.value = seriesResult.distinctBy { it.id }

                // ── FASE 1.5: Buscar Logos para o Banner de Séries ────────────────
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

                // ── Ranking: top 5 da primeira categoria com poster ──────────
                val ranking = seriesResult
                    .flatMap { it.items }
                    .filter { it.posterUrl != null }
                    .distinctBy { it.title }
                    .take(5)
                _animeRanking.value = ranking

                // ── FILMES ───────────────────────────────────────────────────
                val vodCats = xtreamRepository.getVodCategories()
                val filmesResult = mutableListOf<Category>()

                for (smart in SmartCategoryAnimesProvider.filmesCategories) {
                    val matched = vodCats.filter { cat ->
                        val nameUpper = cat.category_name.uppercase()
                        val byId = smart.serverCategoryIds.contains(cat.category_id)
                        val byKeyword = smart.keywords.any { kw -> nameUpper.contains(kw.uppercase()) }
                        byId || byKeyword
                    }
                    for (cat in matched.take(2)) {
                        val streams = xtreamRepository.getVodStreams(cat.category_id)
                        if (streams.isNotEmpty()) {
                            filmesResult.add(
                                Category(
                                    id = "af_${cat.category_id}",
                                    title = "${smart.label.split(" ").take(2).joinToString(" ")} ${cat.category_name}",
                                    items = streams.take(15).map { s ->
                                        ContentItem(
                                            id = "anime_m_${s.stream_id}",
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
                _animeFilmes.value = filmesResult.distinctBy { it.id }

                // ── FASE 2.5: Buscar Logos para Filmes Anime ─────────────────────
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
                android.util.Log.e("VodAnimeViewModel", "Erro ao carregar animes: ${e.message}")
            } finally {
                _isLoading.value = false
            }
        }
    }

    private fun updateItemLogo(itemId: String, logoUrl: String) {
        // Atualiza Séries
        _animeSeries.value = _animeSeries.value.map { cat ->
            cat.copy(items = cat.items.map { item ->
                if (item.id == itemId) item.copy(logoUrl = logoUrl) else item
            })
        }
        // Atualiza Filmes
        _animeFilmes.value = _animeFilmes.value.map { cat ->
            cat.copy(items = cat.items.map { item ->
                if (item.id == itemId) item.copy(logoUrl = logoUrl) else item
            })
        }
    }
}

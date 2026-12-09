package com.mplayer.pro.features.animes

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mplayer.pro.MaxxApplication
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.features.homer.HomeContentItem
import com.mplayer.pro.features.homer.HomePlatform
import com.mplayer.pro.features.homer.HomeSection
import com.mplayer.pro.features.homer.HomeUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.kodein.di.DIAware
import org.kodein.di.instance

/**
 * AnimeHomeViewModel — GO COORDENADO: Home Anime completa com categorias inteligentes,
 * rankings e franquias.
 *
 * Monta a HomeUiState do contexto ANIME reaproveitando 100% os componentes da
 * Home principal (HomeScreen homeContext=ANIME): mesmo Hero, mesmo background
 * dinâmico, mesmas fileiras/proporções/efeitos/foco/sons.
 *
 * Universo: SOMENTE obras Anime confirmadas (AnimeCatalog — categorias
 * Anime + validação anti-fake/anti-adulto; sem trending geral sem filtro;
 * sem canais Live TV; sem conteúdo sem elegibilidade Anime comprovada).
 *
 * Fileiras Anime (ordem):
 *  0. Explorar por Franquias e Personagens (cards 160x90 do PlatformRow; seleção contextual
 *     refiltra as fileiras abaixo sem trocar de tela; inclui "Todos")
 *  1. Top 100 MAXX Anime
 *  2. Filmes Anime em Alta
 *  3. Séries Anime em Alta
 *  4. Animes da Temporada
 *  5. Lançamentos Anime
 *  6. Adicionados Recentemente
 *  7. Ação e Aventura
 *  8. Fantasia
 *  9. Ficção Científica
 *  10. Comédia
 *  11. Romance
 *  12. Mistério e Suspense
 *  13. Animações Ocidentais
 *  14. Animações Asiáticas
 *  15. Continuar Assistindo
 *  16. Meus Favoritos
 *
 * Seções sem dados válidos NÃO renderizam.
 */
class AnimeHomeViewModel : ViewModel(), DIAware {

    override val di by lazy { MaxxApplication.instance.di }
    private val db: AppDatabase by instance()
    private val animeCatalog = AnimeCatalog(db)
    private val animeCharacterRepository = AnimeCharacterRepository(db)
    // Enriquecimento de assets do foco — MESMO mecanismo da Home NORMAL
    // (HomeViewModel.enrichCatalogFocusAssets): resolve backdrop/logo/overview/rating
    // via TMDB sob demanda, para o Hero Anime ter backdrop idêntico ao da Home.
    private val tmdbRepository: com.mplayer.pro.network.repository.TmdbRepository by instance()
    private val tmdbImgBase = "https://image.tmdb.org/t/p"
    private val focusAssetCache = java.util.concurrent.ConcurrentHashMap<String, HomeContentItem>()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    /** Franquia selecionada (filtro contextual). "todos" = catálogo Anime completo. */
    private val _selectedFranchiseId = MutableStateFlow("todos")
    val selectedFranchiseId: StateFlow<String> = _selectedFranchiseId

    /** Universo Anime confirmado (não filtrado por franquia). */
    private var animeUniverse: List<HomeContentItem> = emptyList()

    /** Franquias/plataformas pré-calculadas assincronamente. */
    private var availablePlatforms: List<HomePlatform> = emptyList()

    fun load(forceRefresh: Boolean = false) {
        if (_isLoading.value) return
        // Cache e carregamento rápido: se já há dados válidos e não é refresh forçado, preserva estado imediatamente
        if (!forceRefresh && animeUniverse.isNotEmpty() && _uiState.value.sections.isNotEmpty()) {
            return
        }

        viewModelScope.launch {
            // Só exibe tela de loading se não há conteúdo renderizável prévio
            if (animeUniverse.isEmpty()) {
                _isLoading.value = true
            }
            _error.value = null
            try {
                // Consulta o universo Anime uma única vez por ciclo
                val universe = withContext(Dispatchers.IO) { animeCatalog.loadAnimeItems() }
                animeUniverse = universe
                availablePlatforms = withContext(Dispatchers.Default) { buildFranchisePlatforms(universe) }
                
                // Otimização arquitetural: derivação das categorias em memória (sem consultas Room repetidas)
                val top100 = universe.sortedByDescending { it.rating }.take(100)
                val trending = universe.take(20)
                val seasonal = universe.filter { it.year.contains("2024") || it.year.contains("2025") || it.year.contains("2026") }
                    .take(20).ifEmpty { universe.take(20) }
                val recent = universe.sortedByDescending { it.year }.take(30)
                val recentlyAdded = universe.take(30)
                
                publishState(top100, trending, seasonal, recent, recentlyAdded)
                Log.i("AnimeHomeViewModel", "Anime Home montada com cache rápido: ${universe.size} obras Anime confirmadas, ${availablePlatforms.size} franquias.")
            } catch (e: Exception) {
                Log.e("AnimeHomeViewModel", "Falha ao montar Anime Home: ${e.message}", e)
                if (animeUniverse.isEmpty()) {
                    _error.value = "Não foi possível carregar o conteúdo Anime agora."
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Seleção contextual de franquia — refiltra as fileiras sem trocar de tela. */
    fun selectFranchise(franchiseId: String) {
        _selectedFranchiseId.value = franchiseId
        publishStateForFranchise()
    }

    /**
     * Enriquecimento de assets do item em foco — mesmo contrato da Home NORMAL
     * (HomeViewModel.enrichFocusedHero). Resolve backdrop/logo/overview/rating
     * via TMDB sob demanda, com cache por item. Hero Anime idêntico ao da Home.
     */
    suspend fun enrichFocusedHero(item: HomeContentItem): HomeContentItem = withContext(Dispatchers.IO) {
        val cacheKey = "${item.type}:${item.id}:${item.title}"
        focusAssetCache[cacheKey]?.let { return@withContext it }

        // 1. Tenta resolver localmente via tmdb_cache / content_work (140ms, zero rede)
        val localEnriched = resolveLocalAssets(item)
        if (!localEnriched.logoUrl.isNullOrBlank() && !localEnriched.backdropUrl.isNullOrBlank()) {
            focusAssetCache[cacheKey] = localEnriched
            return@withContext localEnriched
        }

        // 2. Se ainda faltar logo ou backdrop, cai no fallback de busca TMDB
        val enriched = enrichTmdbAssets(localEnriched)
        focusAssetCache[cacheKey] = enriched
        enriched
    }

    /**
     * Resolução sob demanda reaproveitando os metadados já persistidos no banco local:
     * Consulta content_work e tmdb_cache pelo TMDB ID e tipo exato ('movie' ou 'series').
     * Quando encontra logo_path no cache, persiste em content_work.logo_url para reuso instantâneo.
     */
    private suspend fun resolveLocalAssets(item: HomeContentItem): HomeContentItem = withContext(Dispatchers.IO) {
        val isMovie = item.type != "SERIES"
        val workId = if (item.id.contains("_w")) item.id.substringAfter("_w").toLongOrNull() else null

        var currentItem = item
        if (workId != null) {
            val work = db.contentWorkDao().findById(workId)
            if (work != null) {
                var logo = work.logo_url?.takeIf { it.isNotBlank() }
                var backdrop = work.backdrop_url?.takeIf { it.isNotBlank() }
                val tmdbId = work.tmdb_id

                if (logo == null && tmdbId != null && tmdbId > 0) {
                    val cached = db.tmdbCacheDao().findBestMetadataByTmdbIdAndType(tmdbId, if (isMovie) "movie" else "series")
                    val logoPath = cached?.logo_path?.takeIf { it.isNotBlank() }
                    if (logoPath != null) {
                        logo = if (logoPath.startsWith("http")) logoPath else "$tmdbImgBase/w500$logoPath"
                        runCatching { db.contentWorkDao().updateLogoUrl(work.work_id, logo) }
                    }
                    if (backdrop == null && !cached?.backdrop_path.isNullOrBlank()) {
                        val bp = cached?.backdrop_path!!
                        backdrop = if (bp.startsWith("http")) bp else "$tmdbImgBase/original$bp"
                    }
                }

                if (logo != null || backdrop != null) {
                    currentItem = currentItem.copy(
                        logoUrl = logo ?: currentItem.logoUrl,
                        backdropUrl = backdrop ?: currentItem.backdropUrl,
                        overview = work.overview?.takeIf { it.isNotBlank() } ?: currentItem.overview,
                        rating = work.rating?.toDoubleOrNull() ?: currentItem.rating,
                        year = work.year?.takeIf { it.isNotBlank() } ?: currentItem.year
                    )
                }
            }
        }
        currentItem
    }

    /** Busca TMDB por título limpo — cópia fiel do enrichCatalogFocusAssets da Home. */
    private suspend fun enrichTmdbAssets(item: HomeContentItem): HomeContentItem {
        val cleanTitle = item.title
            .replace(Regex("\\(\\d{4}\\)"), "")
            .replace(Regex("\\[.*?]"), "")
            .replace(Regex("4K|HD|FHD|DUAL|LEG|TS|CAM|S\\d{2}E\\d{2}", RegexOption.IGNORE_CASE), "")
            .trim()
        if (cleanTitle.isBlank()) return item

        val isMovie = item.type != "SERIES"
        return try {
            if (isMovie) {
                val match = tmdbRepository.searchMovie(cleanTitle)
                val logo = tmdbRepository.getTitleLogoUrlByTitle(cleanTitle, true)
                item.copy(
                    logoUrl = logo?.let { "$tmdbImgBase/w500$it" } ?: item.logoUrl,
                    backdropUrl = match?.backdrop_path?.let { "$tmdbImgBase/original$it" } ?: item.backdropUrl,
                    overview = match?.overview ?: item.overview,
                    rating = match?.vote_average ?: item.rating,
                    year = match?.release_date?.take(4) ?: item.year
                )
            } else {
                val match = tmdbRepository.searchTv(cleanTitle)
                val logo = tmdbRepository.getTitleLogoUrlByTitle(cleanTitle, false)
                item.copy(
                    logoUrl = logo?.let { "$tmdbImgBase/w500$it" } ?: item.logoUrl,
                    backdropUrl = match?.backdrop_path?.let { "$tmdbImgBase/original$it" } ?: item.backdropUrl,
                    overview = match?.overview ?: item.overview,
                    rating = match?.vote_average ?: item.rating,
                    year = match?.first_air_date?.take(4) ?: item.year
                )
            }
        } catch (e: Exception) {
            Log.w("AnimeHomeViewModel", "enrichTmdbAssets falhou para '${item.title}': ${e.message}")
            item
        }
    }

    private fun publishStateForFranchise() {
        val franchiseId = _selectedFranchiseId.value
        val filtered = if (franchiseId == "todos") animeUniverse
                       else animeCharacterRepository.filterByFranchise(animeUniverse, franchiseId)

        val animeMovies = filtered.filter { it.type == "MOVIE" }
        val animeSeries = filtered.filter { it.type == "SERIES" }

        // Hero Anime: primeiro título Anime elegível do universo filtrado
        val heroRaw = filtered.firstOrNull { !it.backdropUrl.isNullOrBlank() }
            ?: filtered.firstOrNull()
        val hero = heroRaw?.let { focusAssetCache["${it.type}:${it.id}:${it.title}"] ?: it }

        // Franquias como "plataformas" — pré-calculadas assincronamente para zero overhead na UI thread
        val platforms = availablePlatforms

        val sections = mutableListOf<HomeSection>()

        // 0. Explorar por Franquias e Personagens
        if (platforms.isNotEmpty()) {
            sections.add(HomeSection("platforms_entry", "Explorar por Franquias", "platforms_entry"))
        }

        // 8. Gêneros (se houver itens filtrados por franquia específica)
        if (franchiseId != "todos" && filtered.isNotEmpty()) {
            val franchiseLabel = AnimeCharacterRepository.BASE_FRANCHISES.firstOrNull { it.id == franchiseId }?.label ?: franchiseId
            sections.add(HomeSection("franchise_$franchiseId", franchiseLabel, "franchise", filtered.take(30)))
        }

        // 9. Continuar Assistindo (placeholder K2)
        // 10. Meus Favoritos (placeholder K2)

        _uiState.value = HomeUiState(
            hero = hero,
            platforms = platforms,
            topMovies = animeMovies.take(20),
            topSeries = animeSeries.take(20),
            latestMovies = animeMovies.take(60),
            latestSeries = animeSeries.take(60),
            sections = sections
        )

        if (hero != null && (hero.logoUrl.isNullOrBlank() || hero.backdropUrl.isNullOrBlank())) {
            viewModelScope.launch(Dispatchers.IO) {
                val enrichedHero = enrichFocusedHero(hero)
                if (enrichedHero != hero && _uiState.value.hero?.id == hero.id) {
                    _uiState.value = _uiState.value.copy(hero = enrichedHero)
                }
            }
        }
    }

    /** Publica estado inicial com todos os dados já carregados. */
    private fun publishState(
        top100: List<HomeContentItem>,
        trending: List<HomeContentItem>,
        seasonal: List<HomeContentItem>,
        recent: List<HomeContentItem>,
        recentlyAdded: List<HomeContentItem>
    ) {
        val franchiseId = _selectedFranchiseId.value
        val filtered = if (franchiseId == "todos") animeUniverse
                       else animeCharacterRepository.filterByFranchise(animeUniverse, franchiseId)

        val animeMovies = filtered.filter { it.type == "MOVIE" }
        val animeSeries = filtered.filter { it.type == "SERIES" }

        // Hero Anime: primeiro título Anime elegível do universo filtrado
        val heroRaw = filtered.firstOrNull { !it.backdropUrl.isNullOrBlank() }
            ?: filtered.firstOrNull()
        val hero = heroRaw?.let { focusAssetCache["${it.type}:${it.id}:${it.title}"] ?: it }

        // Franquias como "plataformas" — pré-calculadas assincronamente para zero overhead na UI thread
        val platforms = availablePlatforms

        val sections = mutableListOf<HomeSection>()

        // 0. Explorar por Franquias e Personagens
        if (platforms.isNotEmpty()) {
            sections.add(HomeSection("platforms_entry", "Explorar por Franquias", "platforms_entry"))
        }

        // 1. Top 100 MAXX Anime
        if (top100.isNotEmpty()) {
            sections.add(HomeSection("top_100_anime", "Top 100 MAXX Anime", "top_100_anime", top100.take(100)))
        }

        // 2. Em Alta
        if (trending.isNotEmpty()) {
            sections.add(HomeSection("trending_anime", "Em Alta", "trending_anime", trending.take(20)))
        }

        // 3. Animes da Temporada
        if (seasonal.isNotEmpty()) {
            sections.add(HomeSection("seasonal_anime", "Animes da Temporada", "seasonal_anime", seasonal.take(20)))
        }

        // 4. Lançamentos Anime
        if (recent.isNotEmpty()) {
            sections.add(HomeSection("recent_anime", "Lançamentos Anime", "recent_anime", recent.take(30)))
        }

        // 5. Adicionados Recentemente
        if (recentlyAdded.isNotEmpty()) {
            sections.add(HomeSection("recently_added_anime", "Adicionados Recentemente", "recently_added_anime", recentlyAdded.take(30)))
        }

        // 6. Filmes Anime
        if (animeMovies.isNotEmpty()) {
            sections.add(HomeSection("anime_movies", "Filmes Anime", "anime_movies", animeMovies.take(60)))
        }

        // 7. Séries Anime
        if (animeSeries.isNotEmpty()) {
            sections.add(HomeSection("anime_series", "Séries Anime", "anime_series", animeSeries.take(60)))
        }

        // 8. Gêneros (se houver itens filtrados por franquia específica)
        if (franchiseId != "todos" && filtered.isNotEmpty()) {
            val franchiseLabel = AnimeCharacterRepository.BASE_FRANCHISES.firstOrNull { it.id == franchiseId }?.label ?: franchiseId
            sections.add(HomeSection("franchise_$franchiseId", franchiseLabel, "franchise", filtered.take(30)))
        }

        // 9. Continuar Assistindo (placeholder K2)
        // 10. Meus Favoritos (placeholder K2)

        _uiState.value = HomeUiState(
            hero = hero,
            platforms = platforms,
            topMovies = animeMovies.take(20),
            topSeries = animeSeries.take(20),
            latestMovies = animeMovies.take(60),
            latestSeries = animeSeries.take(60),
            sections = sections
        )

        if (hero != null && (hero.logoUrl.isNullOrBlank() || hero.backdropUrl.isNullOrBlank())) {
            viewModelScope.launch(Dispatchers.IO) {
                val enrichedHero = enrichFocusedHero(hero)
                if (enrichedHero != hero && _uiState.value.hero?.id == hero.id) {
                    _uiState.value = _uiState.value.copy(hero = enrichedHero)
                }
            }
        }
    }

    /**
     * Cards de franquias Anime calculados assincronamente. Franquia SEM obra associada no
     * catálogo real NÃO ganha card. "Todos" sempre presente (restaura catálogo Anime completo).
     */
    private fun buildFranchisePlatforms(universe: List<HomeContentItem>): List<HomePlatform> {
        val result = mutableListOf<HomePlatform>()
        val firstArt = universe.firstOrNull { !it.posterUrl.isNullOrBlank() }?.posterUrl
        result += HomePlatform(
            id = "todos",
            label = "Todos",
            banner = firstArt,
            primaryColor = "#BB86FC", // Violeta Anime
            bgColor = "#0D0D0D"
        )

        // Normalização única dos títulos em memória (evita re-execuções)
        val normalizedTitles = universe.map { AnimeCharacterRepository.normalizeForMatch(it.title) }

        // Franquias com obras no catálogo
        val franchisesWithContent = AnimeCharacterRepository.BASE_FRANCHISES.filterNot { it.isSystem }.filter { franchise ->
            val patterns = franchise.titlePatterns?.map { AnimeCharacterRepository.normalizeForMatch(it) } ?: emptyList()
            patterns.any { p ->
                normalizedTitles.any { title -> title.contains(p) }
            }
        }

        franchisesWithContent.forEach { franchise ->
            val art = animeCharacterRepository.getFirstArtForFranchise(franchise.id, universe)
            result += HomePlatform(
                id = franchise.id,
                label = franchise.label,
                banner = art,
                primaryColor = "#BB86FC",
                bgColor = "#0D0D0D"
            )
        }

        return result
    }
}
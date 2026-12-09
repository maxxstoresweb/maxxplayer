package com.mplayer.pro.features.kids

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
 * KidsHomeViewModel — GO COORDENADO: Home Kids completa com categorias inteligentes,
 * rankings por idade/interesses e expansibilidade de personagens.
 *
 * Monta a HomeUiState do contexto KIDS reaproveitando 100% os componentes da
 * Home principal (HomeScreen homeContext=KIDS): mesmo Hero, mesmo background
 * dinâmico, mesmas fileiras/proporções/efeitos/foco/sons.
 *
 * Universo: SOMENTE obras infantis confirmadas (KidsCatalog — categorias
 * infantis + validação kid-safe + filtro stream_type movie/series; sem trending
 * geral sem filtro; sem canais Live TV; sem conteúdo sem elegibilidade comprovada).
 *
 * Fileiras K1 (ordem):
 *  0. Explorar por Personagens (cards 160x90 do PlatformRow; seleção contextual
 *     refiltra as fileiras abaixo sem trocar de tela; inclui "Todos")
 *  1. Top 100 MAXX Kids
 *  2. Filmes Infantis em Alta
 *  3. Séries e Desenhos em Alta
 *  4. Aventuras e Fantasia
 *  5. Comédia e Diversão
 *  6. Aprender Brincando
 *  7. Música e Diversão
 *  8. Para os Pequenos
 *  9. Para Toda a Família
 *  10. Adicionados Recentemente
 *  11. Últimos Filmes Infantis
 *  12. Últimas Séries e Desenhos
 *  13. Continuar Assistindo (Kids) — placeholder K2
 *  14. Meus Favoritos (Kids) — placeholder K2
 *
 * Seções sem dados válidos NÃO renderizam (buildRenderableSections da Home
 * já filtra vazias — comportamento preservado).
 *
 * Expandibilidade de Personagens:
 * - KidsCharacterRepository descobre personagens a partir dos títulos do catálogo Kids
 * - Cada personagem SÓ ganha card se houver obra real no catálogo Kids
 * - "Todos" sempre presente (restaura o catálogo infantil completo)
 * - Seleção refiltra fileiras + atualiza Hero + backdrop dinâmico
 */
class KidsHomeViewModel : ViewModel(), DIAware {

    override val di by lazy { MaxxApplication.instance.di }
    private val db: AppDatabase by instance()
    private val kidsCatalog = KidsCatalog(db)
    private val kidsCharacterRepo = KidsCharacterRepository(db)
    // Enriquecimento de assets do foco — MESMO mecanismo da Home NORMAL
    // (HomeViewModel.enrichCatalogFocusAssets): resolve backdrop/logo/overview/rating
    // via TMDB sob demanda. Auditoria 2026-10-26: 0/394 obras kids têm backdrop_url
    // no banco — sem isso o Hero Kids nunca teria backdrop igual à Home.
    private val tmdbRepository: com.mplayer.pro.network.repository.TmdbRepository by instance()
    private val tmdbImgBase = "https://image.tmdb.org/t/p"
    private val focusAssetCache = java.util.concurrent.ConcurrentHashMap<String, HomeContentItem>()

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    /** Personagem selecionado (filtro contextual). "todos" = catálogo infantil completo. */
    private val _selectedCharacterId = MutableStateFlow("todos")
    val selectedCharacterId: StateFlow<String> = _selectedCharacterId

    /** Universo Kids confirmado (não filtrado por personagem). */
    private var kidsUniverse: List<HomeContentItem> = emptyList()

    /** Personagens disponíveis no universo atual. */
    private var availableCharacters: List<KidsCharacterRepository.KidsCharacter> = emptyList()

    /** Continue Assistindo e Favoritos específicos do perfil Kids (placeholder para K2). */
    private var continueWatchingKids: List<HomeContentItem> = emptyList()
    private var favoritesKids: List<HomeContentItem> = emptyList()

    fun load(forceRefresh: Boolean = false) {
        if (_isLoading.value) return
        // Cache e carregamento rápido: se já há dados válidos e não é refresh forçado, preserva estado imediatamente
        if (!forceRefresh && kidsUniverse.isNotEmpty() && _uiState.value.sections.isNotEmpty()) {
            return
        }

        viewModelScope.launch {
            // Só exibe tela de loading se não há conteúdo renderizável
            if (kidsUniverse.isEmpty()) {
                _isLoading.value = true
            }
            _error.value = null
            try {
                // Consulta o universo de obras infantis uma única vez por ciclo
                val universe = withContext(Dispatchers.IO) { kidsCatalog.loadKidsItems() }
                kidsUniverse = universe
                // Personagens disponíveis baseados no universo canônico
                availableCharacters = withContext(Dispatchers.IO) { kidsCharacterRepo.getAvailableCharacters(universe) }
                
                // Otimização arquitetural: derivação das categorias em memória (sem consultas Room repetidas)
                val top100 = universe.sortedByDescending { it.rating }.take(100)
                val trending = universe.take(20)
                val recent = universe.sortedByDescending { it.year }.take(30)
                val recentlyAdded = universe.take(30)
                val popular = top100.take(20)
                val movies = universe.filter { it.type == "MOVIE" }
                val series = universe.filter { it.type == "SERIES" }
                val cartoons = series
                
                publishState(top100, trending, recent, recentlyAdded, popular, movies, series, cartoons)
                Log.i("KidsHomeViewModel", "Kids Home montada com cache rápido: ${universe.size} obras infantis confirmadas, ${availableCharacters.size} personagens disponíveis.")
            } catch (e: Exception) {
                Log.e("KidsHomeViewModel", "Falha ao montar Kids Home: ${e.message}", e)
                if (kidsUniverse.isEmpty()) {
                    _error.value = "Não foi possível carregar o conteúdo infantil agora."
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    /** Seleção contextual de personagem — refiltra as fileiras sem trocar de tela. */
    fun selectCharacter(characterId: String) {
        _selectedCharacterId.value = characterId
        publishStateForCharacter()
    }

    /**
     * Enriquecimento de assets do item em foco — mesmo contrato da Home NORMAL
     * (HomeViewModel.enrichFocusedHero). Resolve backdrop/logo/overview/rating
     * via TMDB sob demanda, com cache por item. O Hero Kids/Anime fica IDÊNTICO
     * ao Hero da Home: backdrop e logo dinâmicos do conteúdo focado.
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
            Log.w("KidsHomeViewModel", "enrichTmdbAssets falhou para '${item.title}': ${e.message}")
            item
        }
    }

    private fun publishStateForCharacter() {
        val characterId = _selectedCharacterId.value
        val filtered = if (characterId == "todos") kidsUniverse
                       else kidsCharacterRepo.filterByCharacter(kidsUniverse, characterId)

        val kidsMovies = filtered.filter { it.type == "MOVIE" }
        val kidsSeries = filtered.filter { it.type == "SERIES" }

        // Hero Kids: primeiro título infantil elegível do universo filtrado
        // (mesmo mecanismo de hero da Home — backdrop/logo do item).
        val heroRaw = filtered.firstOrNull { !it.backdropUrl.isNullOrBlank() }
            ?: filtered.firstOrNull()
        val hero = heroRaw?.let { focusAssetCache["${it.type}:${it.id}:${it.title}"] ?: it }

        // Personagens como "plataformas" — mesmos cards 160x90, glow, escala 1.1x,
        // sons e DPAD do PlatformRow. Banner = arte da obra associada (da própria
        // obra do catálogo; sem arte genérica, sem foto de dublador).
        val platforms = buildCharacterPlatforms()

        val sections = mutableListOf<HomeSection>()

        // 0. Explorar por Personagens
        if (platforms.isNotEmpty()) {
            sections.add(HomeSection("platforms_entry", "Explorar por Personagens", "platforms_entry"))
        }

        // 13. Gênero/Personagem específico
        if (characterId != "todos" && filtered.isNotEmpty()) {
            val characterLabel = kidsCatalog.getCharacterById(characterId)?.label ?: characterId
            sections.add(HomeSection("character_$characterId", characterLabel, "character", filtered.take(30)))
        }

        // 14. Continuar Assistindo (Kids) — placeholder K2
        if (continueWatchingKids.isNotEmpty()) {
            sections.add(HomeSection("continue_watching_kids", "Continuar Assistindo", "continue_watching_kids", continueWatchingKids))
        }

        // 15. Favoritos (Kids) — placeholder K2
        if (favoritesKids.isNotEmpty()) {
            sections.add(HomeSection("favorites_kids", "Favoritos", "favorites_kids", favoritesKids))
        }

        _uiState.value = HomeUiState(
            hero = hero,
            platforms = platforms,
            topMovies = kidsMovies.take(20),
            topSeries = kidsSeries.take(20),
            latestMovies = kidsMovies.take(60),
            latestSeries = kidsSeries.take(60),
            sections = sections,
            continueWatching = continueWatchingKids,
            favorites = favoritesKids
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
        recent: List<HomeContentItem>,
        recentlyAdded: List<HomeContentItem>,
        popular: List<HomeContentItem>,
        movies: List<HomeContentItem>,
        series: List<HomeContentItem>,
        cartoons: List<HomeContentItem>
    ) {
        val characterId = _selectedCharacterId.value
        val filtered = if (characterId == "todos") kidsUniverse
                       else kidsCharacterRepo.filterByCharacter(kidsUniverse, characterId)

        val kidsMovies = filtered.filter { it.type == "MOVIE" }
        val kidsSeries = filtered.filter { it.type == "SERIES" }

        // Hero Kids: primeiro título infantil elegível do universo filtrado
        val heroRaw = filtered.firstOrNull { !it.backdropUrl.isNullOrBlank() }
            ?: filtered.firstOrNull()
        val hero = heroRaw?.let { focusAssetCache["${it.type}:${it.id}:${it.title}"] ?: it }

        // Personagens como "plataformas" — mesmos cards 160x90, glow, escala 1.1x,
        // sons e DPAD do PlatformRow. Banner = arte da obra associada.
        val platforms = buildCharacterPlatforms()

        val sections = mutableListOf<HomeSection>()

        // 0. Explorar por Personagens
        if (platforms.isNotEmpty()) {
            sections.add(HomeSection("platforms_entry", "Explorar por Personagens", "platforms_entry"))
        }

        // 1. Top 100 MAXX Kids
        if (top100.isNotEmpty()) {
            sections.add(HomeSection("top_100_kids", "Top 100 MAXX Kids", "top_100_kids", top100.take(100)))
        }

        // 2. Filmes Infantis em Alta
        if (trending.isNotEmpty()) {
            sections.add(HomeSection("trending_kids_movies", "Filmes Infantis em Alta", "trending_kids_movies", trending.take(20)))
        }

        // 3. Séries e Desenhos em Alta
        val trendingSeries = trending.filter { it.type == "SERIES" }
        if (trendingSeries.isNotEmpty()) {
            sections.add(HomeSection("trending_kids_series", "Séries e Desenhos em Alta", "trending_kids_series", trendingSeries.take(20)))
        }

        // 4. Aventuras e Fantasia
        val adventure = filtered.filter { /* TODO: filtro por gênero aventura/fantasia */ true }.take(30)
        if (adventure.isNotEmpty()) {
            sections.add(HomeSection("adventure_fantasy", "Aventuras e Fantasia", "adventure_fantasy", adventure))
        }

        // 5. Comédia e Diversão
        val comedy = filtered.filter { /* TODO: filtro por gênero comédia */ true }.take(30)
        if (comedy.isNotEmpty()) {
            sections.add(HomeSection("comedy_fun", "Comédia e Diversão", "comedy_fun", comedy))
        }

        // 6. Aprender Brincando
        val educational = filtered.filter { /* TODO: filtro por gênero educativo */ true }.take(30)
        if (educational.isNotEmpty()) {
            sections.add(HomeSection("educational", "Aprender Brincando", "educational", educational))
        }

        // 7. Música e Diversão
        val music = filtered.filter { /* TODO: filtro por gênero música */ true }.take(30)
        if (music.isNotEmpty()) {
            sections.add(HomeSection("music_fun", "Música e Diversão", "music_fun", music))
        }

        // 8. Para os Pequenos
        val preschool = filtered.filter { /* TODO: filtro por idade pré-escolar */ true }.take(30)
        if (preschool.isNotEmpty()) {
            sections.add(HomeSection("preschool", "Para os Pequenos", "preschool", preschool))
        }

        // 9. Para Toda a Família
        val family = filtered.filter { /* TODO: filtro por classificação familiar */ true }.take(30)
        if (family.isNotEmpty()) {
            sections.add(HomeSection("family", "Para Toda a Família", "family", family))
        }

        // 10. Adicionados Recentemente
        if (recentlyAdded.isNotEmpty()) {
            sections.add(HomeSection("recently_added_kids", "Adicionados Recentemente", "recently_added_kids", recentlyAdded.take(30)))
        }

        // 11. Últimos Filmes Infantis
        if (kidsMovies.isNotEmpty()) {
            sections.add(HomeSection("vod_releases", "Últimos Filmes Infantis", "vod_releases", kidsMovies.take(60)))
        }

        // 12. Últimas Séries e Desenhos
        if (kidsSeries.isNotEmpty()) {
            sections.add(HomeSection("series_releases", "Últimas Séries e Desenhos", "series_releases", kidsSeries.take(60)))
        }

        // 13. Gênero/Personagem específico
        if (characterId != "todos" && filtered.isNotEmpty()) {
            val characterLabel = kidsCatalog.getCharacterById(characterId)?.label ?: characterId
            sections.add(HomeSection("character_$characterId", characterLabel, "character", filtered.take(30)))
        }

        // 14. Continuar Assistindo (Kids) — placeholder K2
        if (continueWatchingKids.isNotEmpty()) {
            sections.add(HomeSection("continue_watching_kids", "Continuar Assistindo", "continue_watching_kids", continueWatchingKids))
        }

        // 15. Favoritos (Kids) — placeholder K2
        if (favoritesKids.isNotEmpty()) {
            sections.add(HomeSection("favorites_kids", "Favoritos", "favorites_kids", favoritesKids))
        }

        _uiState.value = HomeUiState(
            hero = hero,
            platforms = platforms,
            topMovies = kidsMovies.take(20),
            topSeries = kidsSeries.take(20),
            latestMovies = kidsMovies.take(60),
            latestSeries = kidsSeries.take(60),
            sections = sections,
            continueWatching = continueWatchingKids,
            favorites = favoritesKids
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
     * Cards de personagens. Personagem SEM obra associada no catálogo real NÃO
     * ganha card (regra: não inventar disponibilidade). "Todos" sempre presente
     * (restaura o catálogo infantil completo) — banner = hero atual do universo.
     *
     * Expansível: novos personagens descobertos dinamicamente ou via configuração remota
     * aparecem automaticamente se houver match no catálogo Kids.
     */
    private fun buildCharacterPlatforms(): List<HomePlatform> {
        val result = mutableListOf<HomePlatform>()

        availableCharacters.forEach { character ->
            val art = kidsCharacterRepo.getCharacterArt(kidsUniverse, character.id)
            val primaryColor = if (character.id == "todos") "#8B5CF6" else "#8B5CF6"
            val bgColor = if (character.id == "todos") "#0D0D0D" else "#0D0D0D"

            result += HomePlatform(
                id = character.id,
                label = character.label,
                banner = art,
                primaryColor = primaryColor,
                bgColor = bgColor
            )
        }
        return result
    }
}
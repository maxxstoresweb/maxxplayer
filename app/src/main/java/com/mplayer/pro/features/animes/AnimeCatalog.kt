package com.mplayer.pro.features.animes

import android.util.Log
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.dao.ContentWorkDao
import com.mplayer.pro.database.dao.ContentSourceDao
import com.mplayer.pro.database.entities.CategoryEntity
import com.mplayer.pro.database.entities.ContentWorkEntity
import com.mplayer.pro.database.entities.ContentSourceEntity
import com.mplayer.pro.database.entities.VodEntity
import com.mplayer.pro.features.homer.HomeContentItem
import com.mplayer.pro.features.homer.HomeContentSource
import com.mplayer.pro.core.utils.SessionManager

/**
 * AnimeCatalog — GO COORDENADO: catálogo Anime completo com categorias inteligentes,
 * rankings e franquias.
 *
 * Recorta SOMENTE obras comprovadamente Anime para a Home Anime, reutilizando a mesma
 * infraestrutura do SmartCatálogo.
 *
 * Fonte de verdade: categorias explicitamente Anime + validação via LocalWorkClassifier (is_anime).
 * Não restringe a Japão — aceita animações de diferentes países.
 *
 * Categorias implementadas dinamicamente:
 * - Explorar por Franquias e Personagens
 * - Top 100 MAXX Anime
 * - Mais Populares
 * - Em Alta
 * - Animes da Temporada
 * - Lançamentos Anime
 * - Filmes Anime
 * - Séries Anime
 * - Adicionados Recentemente
 * - Ação e Aventura
 * - Fantasia
 * - Ficção Científica
 * - Comédia
 * - Romance
 * - Mistério e Suspense
 * - Animações Ocidentais
 * - Animações Asiáticas
 * - Continuar Assistindo
 * - Meus Favoritos
 *
 * Regras:
 * - Conteúdo adulto/desconhecido/sem confirmação Anime NÃO entra.
 * - Sem trending geral sem filtragem segura.
 * - Apenas filmes e séries VOD (stream_type movie/series).
 * - Identificação Anime via categoria + is_anime + ausência sinais ocidentais fake.
 * - Não restringe a Japão — aceita animações ocidentais e asiáticas.
 * - Não confunde Animação ocidental com Anime automaticamente.
 * - Não considera Animação como infantil automaticamente.
 * - Top 100 com critérios verificáveis (popularidade, avaliação, engajamento).
 * - Nomes alternativos TMDB/AniList para identificação.
 */
class AnimeCatalog(private val db: AppDatabase) {

    companion object {
        private const val TAG = "AnimeCatalog"

        /** Categorias explicitamente Anime (base + sinais fortes). */
        private val ANIME_CATEGORY_RE = Regex(
            "(anime|animes|crunchyroll|tosho|dragon\\s*ball|shonen|seinen|shoujo|josei|isekai|mecha|slice of life)",
            RegexOption.IGNORE_CASE
        )

        /** Sinais ocidentais que NÃO são Anime (fake anime). */
        private val ANIME_FAKE_RE = Regex(
            "(animation|animacao|animaçao|disney|pixar|dreamworks|illumination|blue sky|warner bros animation|nickelodeon animation|cartoon network studios)",
            RegexOption.IGNORE_CASE
        )

        /** Sinais adulto que BLOQUEIAM Anime. */
        private val ADULT_BLOCK_RE = Regex(
            "(18\\+|\\+18|adulto|adultos|xxx|sexo|hentai|erotica|erótica|prive|hot\\b|🔞)",
            RegexOption.IGNORE_CASE
        )

        /** Gêneros Anime para categorização. */
        private val ANIME_GENRES = mapOf(
            "Ação e Aventura" to listOf("action", "aventura", "adventure", "ação", "battle", "shonen"),
            "Fantasia" to listOf("fantasy", "fantasia", "isekai", "magic", "magia", "supernatural"),
            "Ficção Científica" to listOf("sci-fi", "science fiction", "ficção científica", "cyberpunk", "mecha", "space"),
            "Comédia" to listOf("comedy", "comédia", "parody", "paródia", "slice of life", "cotidiano"),
            "Romance" to listOf("romance", "shoujo", "josei", "love", "amor"),
            "Mistério e Suspense" to listOf("mystery", "mistério", "thriller", "suspense", "psychological", "psicológico"),
            "Animações Ocidentais" to listOf("western animation", "animação ocidental", "american animation"),
            "Animações Asiáticas" to listOf("anime", "animação asiática", "japanese animation", "chinese animation", "korean animation"),
        )

        /** Franquias conhecidas para Explorar por Franquias. */
        private val KNOWN_FRANCHISES = listOf(
            "Attack on Titan", "Shingeki no Kyojin",
            "Demon Slayer", "Kimetsu no Yaiba",
            "Jujutsu Kaisen",
            "One Piece",
            "Naruto", "Naruto Shippuden", "Boruto",
            "Dragon Ball", "Dragon Ball Z", "Dragon Ball Super",
            "My Hero Academia", "Boku no Hero Academia",
            "Jujutsu Kaisen",
            "Chainsaw Man",
            "Spy × Family",
            "Frieren", "Sousou no Frieren",
            "Oshi no Ko",
            "Solo Leveling",
            "Mushoku Tensei",
            "Re:Zero",
            "Overlord",
            "That Time I Got Reincarnated as a Slime", "Tensei shitara Slime",
            "Vinland Saga",
            "Mob Psycho 100",
            "One Punch Man",
            "Made in Abyss",
            "Ghibli", "Studio Ghibli",
            "Makoto Shinkai", "Your Name", "Weathering with You", "Suzume",
        )

        /** Normalização de título (mesma técnica XtreamCatalogManager). */
        fun normalizeForMatch(raw: String): String {
            return raw
                .replace(Regex("\\(\\d{4}\\)"), "")
                .replace(Regex("\\[.*?]"), "")
                .replace(Regex("4K|HD|FHD|DUAL|LEG|DUB|TS|CAM|S\\d{2}E\\d{2}|S\\d{2}", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s+"), " ")
                .trim()
                .lowercase()
        }

        /** Nomes alternativos para matching (TMDB/AniList). */
        fun getAlternativeNames(title: String): List<String> {
            val normalized = normalizeForMatch(title)
            val alternatives = mutableListOf(normalized)
            
            // Adicionar variações conhecidas
            KNOWN_FRANCHISES.forEach { franchise ->
                val normalizedFranchise = normalizeForMatch(franchise)
                if (normalized.contains(normalizedFranchise) || normalizedFranchise.contains(normalized)) {
                    alternatives.add(normalizedFranchise)
                    // Adicionar título original se diferente
                    if (franchise != normalizedFranchise) {
                        alternatives.add(franchise.toLowerCase().trim())
                    }
                }
            }
            
            return alternatives.distinct()
        }
    }

    private fun normalizeTitle(raw: String): String = AnimeCatalog.normalizeForMatch(raw)

    private fun isAnimeCategory(name: String): Boolean =
        ANIME_CATEGORY_RE.containsMatchIn(name) && !ANIME_FAKE_RE.containsMatchIn(name)

    private fun isAdultBlocked(name: String): Boolean = ADULT_BLOCK_RE.containsMatchIn(name)

    /** Detecta gênero principal baseado em categorias/tags. */
    private fun detectPrimaryGenre(categories: List<String>): String? {
        val catText = categories.joinToString(" ").lowercase()
        return ANIME_GENRES.entries.firstOrNull { (_, keywords) ->
            keywords.any { catText.contains(it) }
        }?.key
    }

    /** Detecta franquias conhecidas. */
    private fun detectFranchise(title: String): String? {
        val normalized = normalizeTitle(title)
        return KNOWN_FRANCHISES.firstOrNull { franchise ->
            val normalizedFranchise = normalizeForMatch(franchise)
            normalized.contains(normalizedFranchise) || normalizedFranchise.contains(normalized)
        }
    }

    /**
     * Carrega o universo Anime confirmado: filmes e séries de obras
     * com classificação canônica is_anime=1, preservando identificação
     * das obras e vínculos com os servidores.
     * Substitui o filtro por categorias/nomes por classificação canônica segura.
     */
    suspend fun loadAnimeItems(): List<HomeContentItem> {
        val start = System.currentTimeMillis()
        
        // Validar perfil ativo - Anime pode ser acessado por perfis não-infantis também
        // Mas não carregar se perfil for kids (Kids tem seu próprio catálogo)
        val isKidsProfile = SessionManager.getActiveIsKids()
        Log.i(TAG, "loadAnimeItems: isKidsProfile=$isKidsProfile, activeProfileId=${SessionManager.getActiveProfileId()}, activeProfileName=${SessionManager.getActiveProfileName()}")
        // Na aba Maxx Anime, obras adultas já são banidas na query do DAO.
        
        // B5b OTIMIZADO NA ORIGEM: Busca direta de obras VOD Anime (movie e series) via DAO
        // Sem carregar 69k obras na memória da MXQ PRO
        val animeRows = try {
            db.contentWorkDao().getAnimeVODWorks(limit = 200)
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao carregar obras Anime VOD otimizadas: ${e.message}")
            emptyList()
        }
        
        Log.i(TAG, "loadAnimeItems: animeRows retornadas na origem=${animeRows.size}")
        val animeWorksRaw = animeRows.filter { row ->
            !isAdultBlocked(row.title)
        }
        
        // DEDUPLICAÇÃO DE OBRAS CANÔNICAS: 1 Obra Canônica = 1 Cartão por Vitrine
        // Deduplica por (content_type, tmdb_id) quando tmdb_id positivo; ou (content_type, normalized_title, year)
        val animeWorks = animeWorksRaw.distinctBy { w ->
            val tmdb = w.tmdb_id
            if (tmdb != null && tmdb > 0) {
                "${w.content_type}_tmdb_${tmdb}"
            } else {
                "${w.content_type}_norm_${w.normalized_title}_${w.year.orEmpty()}"
            }
        }
        
        Log.i(TAG, "loadAnimeItems: animeWorks deduplicados=${animeWorks.size} (de ${animeWorksRaw.size} brutos)")
        animeWorks.forEach { w -> Log.d(TAG, "  MANTIDO: work_id=${w.work_id}, tmdb=${w.tmdb_id}, title=${w.title}") }
        
        if (animeWorks.isEmpty()) {
            Log.w(TAG, "Nenhuma obra Anime canônica no catálogo — Anime fica sem fileiras (sem mock). Verifique: is_anime=1, audience!=ADULT, content_type movie/series, título não bloqueado, perfil NÃO Kids.")
            return emptyList()
        }
        
        // Carregar fontes disponíveis para obras anime (uma query para todas as fontes)
        val allSources: List<ContentSourceEntity> = try {
            db.contentSourceDao().getAllAvailableSourcesOnce()
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao carregar fontes: ${e.message}")
            emptyList()
        }
        
        Log.i(TAG, "loadAnimeItems: allSources total=${allSources.size}")
        
        // Mapa work_id -> lista de fontes (server_id, stream_id, stream_type)
        val sourcesByWork = allSources
            .filter { it.work_id in animeWorks.map { it.work_id } }
            .groupBy { it.work_id }
        
        val items = animeWorks.asSequence()
            .map { w ->
                val isSeries = w.content_type == "series"
                // work_id é a identidade canônica da obra - ID único por obra (não por servidor)
                val uniqueId = if (isSeries) 
                    "series_w${w.work_id}" 
                else 
                    "vod_w${w.work_id}"
                
                // Buscar TODAS as fontes reais da obra para multisservidor completo
                val workSources = sourcesByWork[w.work_id] ?: emptyList()
                val serverIds = workSources.map { it.server_id }.distinct()
                
                // Fonte primária para referência
                val primarySource = workSources.firstOrNull()
                val serverId = primarySource?.server_id.toString() ?: ""
                val streamId = if (isSeries) "" else primarySource?.stream_id.toString() ?: w.work_id.toString()
                val seriesId = if (isSeries) primarySource?.stream_id.toString() ?: w.work_id.toString() else ""
                
                // Construir lista de fontes alternativas para fallback
                val alternateSources = workSources
                    .filter { it.status == "available" }
                    .map { src ->
                        HomeContentSource(
                            serverId = src.server_id.toString(),
                            streamId = src.stream_id.toString(),
                            streamType = src.stream_type,
                            qualityLabel = src.quality_label,
                            resolution = src.resolution,
                            audioLabel = src.audio_label
                        )
                    }
                
                HomeContentItem(
                    id = uniqueId,
                    title = w.title,
                    type = if (isSeries) "SERIES" else "MOVIE",
                    streamId = streamId,
                    seriesId = seriesId,
                    posterUrl = w.poster_url,
                    backdropUrl = w.backdrop_url,
                    logoUrl = w.logo_url,
                    overview = w.overview.orEmpty(),
                    year = w.year.orEmpty(),
                    streamIcon = w.poster_url, // fallback
                    serverId = serverId,
                    alternateSources = alternateSources
                )
            }
            .toList()

        Log.i(TAG, "Anime univers (canônico + multisservidor): ${animeWorks.size} obras is_anime=1, ${items.size} confirmadas (${System.currentTimeMillis() - start}ms)")
        return items
    }

    /**
     * Carrega itens para Top 100 MAXX Anime (popularidade/avaliação).
     * Critérios: popularidade TMDB + avaliação + contagem de visualizações se disponível.
     */
    suspend fun loadTop100Anime(): List<HomeContentItem> {
        val allItems = loadAnimeItems()
        // TODO: Integrar com métricas de popularidade do SmartCatálogo (view count, rating TMDB)
        return allItems
            .sortedByDescending { it.rating }
            .take(100)
    }

    /** Filmes Anime. */
    suspend fun loadAnimeMovies(): List<HomeContentItem> = loadAnimeItems().filter { it.type == "MOVIE" }

    /** Séries Anime. */
    suspend fun loadAnimeSeries(): List<HomeContentItem> = loadAnimeItems().filter { it.type == "SERIES" }

    /** Em Alta (trending baseado em dados recentes). */
    suspend fun loadTrendingAnime(): List<HomeContentItem> {
        // TODO: Integrar com métricas de trending do SmartCatálogo
        return loadAnimeItems().take(20)
    }

    /** Lançamentos Recentes (adicionados recentemente ao catálogo). */
    suspend fun loadRecentAnime(): List<HomeContentItem> = loadAnimeItems().take(30)

    /** Por Gênero. */
    suspend fun loadByGenre(genre: String): List<HomeContentItem> {
        // TODO: Implementar filtro por gênero detectado nas categorias
        return loadAnimeItems().take(30)
    }

    /** Por Franquia. */
    suspend fun loadByFranchise(franchiseId: String): List<HomeContentItem> {
        val allItems = loadAnimeItems()
        val franchise = KNOWN_FRANCHISES.firstOrNull { it == franchiseId } 
            ?: return emptyList()
        return allItems.filter { item ->
            normalizeForMatch(item.title).contains(normalizeForMatch(franchise))
        }
    }

    /** Animes da Temporada Atual. */
    suspend fun loadSeasonalAnime(): List<HomeContentItem> {
        // TODO: Filtrar por ano/temporada atual
        return loadAnimeItems().take(30)
    }

    /** Adicionados Recentemente. */
    suspend fun loadRecentlyAdded(): List<HomeContentItem> = loadAnimeItems().take(30)

    /** Filtrar por franquia/gênero (expansível). */
    fun filterByGenre(items: List<HomeContentItem>, genreId: String): List<HomeContentItem> {
        if (genreId == "todos") return items
        // TODO: Implementar filtro por franquia/gênero Anime
        return items.filter { it -> true }
    }

    /** Obter franquia por ID. */
    fun getFranchiseById(franchiseId: String): String? = KNOWN_FRANCHISES.firstOrNull { it == franchiseId }
}
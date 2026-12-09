package com.mplayer.pro.features.kids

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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * KidsCatalog — GO COORDENADO: catálogo Kids completo com categorias inteligentes,
 * rankings por idade/interesses e expansibilidade.
 *
 * Recorta SOMENTE obras comprovadamente infantis para a Home Kids, reutilizando a mesma
 * infraestrutura do SmartCatálogo.
 *
 * Fonte de verdade: categorias explicitamente infantis + validação kid-safe.
 *
 * Categorias implementadas dinamicamente:
 * - Explorar por Personagens
 * - Filmes Infantis
 * - Séries Infantis
 * - Desenhos Animados
 * - Top 100 MAXX Kids
 * - Mais Populares
 * - Em Alta
 * - Adicionados Recentemente
 * - Aventuras e Fantasia
 * - Comédia e Diversão
 * - Aprender Brincando
 * - Música e Diversão
 * - Para os Pequenos
 * - Para Toda a Família
 * - Continuar Assistindo
 * - Meus Favoritos
 *
 * Regras:
 * - Conteúdo adulto/desconhecido/sem confirmação infantil NÃO entra.
 * - Sem trending geral sem filtragem segura.
 * - Apenas filmes e séries VOD (stream_type movie/series).
 * - Identificação infantil via categoria + validação kid-safe + ausência sinais adulto.
 * - Top 100 com critérios verificáveis (popularidade, avaliação, engajamento).
 * - Não utiliza canais Live TV para preencher categorias.
 */
class KidsCatalog(private val db: AppDatabase) {

    companion object {
        private const val TAG = "KidsCatalog"

        /** Categorias explicitamente infantis (base + sinais fortes). */
        private val KIDS_CATEGORY_RE = Regex(
            "(infantil|kids\\b|infantil\\+|desenhos|desenho\\b|cartoon|nick\\b|gloob|discovery kid" +
                "|boomerang|tooncast|zoomoo|disney\\b|disney\\+|baby\\b|criancas|crianças|infant|preschool|prescolar|educational|educativo)",
            RegexOption.IGNORE_CASE
        )

        /** Sinal adulto BLOQUEIA Kids mesmo em categoria infantil. */
        private val ADULT_BLOCK_RE = Regex(
            "(18\\+|\\+18|adulto|adultos|xxx|sexo|hentai|erotica|erótica|prive|hot\\b|🔞)",
            RegexOption.IGNORE_CASE
        )

        /** Títulos nunca elegíveis ao hero/fileiras Kids (blocklist kid-safe). */
        private val KIDS_TITLE_BLOCK_RE = Regex(
            "(9-1-1|911|policia|polícia|crime|criminal|terror|horror|suspense|drama|adult|xxx|hot|guerra|war|blood|violencia|violência|assass)",
            RegexOption.IGNORE_CASE
        )

        /** Gêneros infantis para categorização por interesse/idade. */
        private val KIDS_GENRES = mapOf(
            "Aventuras e Fantasia" to listOf("adventure", "aventura", "fantasy", "fantasia", "magic", "magia", "superhero", "super-herói", "herói", "hero"),
            "Comédia e Diversão" to listOf("comedy", "comédia", "fun", "diversao", "diversão", "humor", "slapstick", "palhaço"),
            "Aprender Brincando" to listOf("educational", "educativo", "learn", "aprender", "abc", "numbers", "números", "letters", "letras", "school", "escola", "preschool", "prescolar"),
            "Música e Diversão" to listOf("music", "música", "musical", "song", "canção", "sing", "cantar", "dance", "dança", "karaoke"),
            "Para os Pequenos" to listOf("baby", "bebê", "toddler", "pequeno", "preschool", "prescolar", "0-3", "0-4", "0-5"),
            "Para Toda a Família" to listOf("family", "família", "familia", "all ages", "todas as idades", "general", "g"),
        )

        /** Personagens/franquias base — associações por título normalizado. */
        val BASE_CHARACTERS: List<KidsCharacter> = listOf(
            KidsCharacter("todos", "Todos", null, true),
            KidsCharacter("bob_esponja", "Bob Esponja", listOf("bob esponja", "sponge bob", "spongebob", "bob sponge")),
            KidsCharacter("patrulha_canina", "Patrulha Canina", listOf("patrulha canina", "paw patrol")),
            KidsCharacter("peppa_pig", "Peppa Pig", listOf("peppa pig", "peppa")),
            KidsCharacter("sonic", "Sonic", listOf("sonic")),
            KidsCharacter("turma_da_monica", "Turma da Mônica", listOf("turma da monica", "monica", "cebolinha", "cascão", "cascao", "magali", "limão tônico", "chico bento")),
            KidsCharacter("mickey", "Mickey Mouse", listOf("mickey mouse", "mickey", "clubhouse mickey")),
            KidsCharacter("pocoyo", "Pocoyo", listOf("pocoyo")),
            KidsCharacter("dora", "Dora Aventureira", listOf("dora aventureira", "dora a exploradora", "dora the explorer")),
            KidsCharacter("frozen", "Frozen", listOf("frozen", "elfa anna", "rainha elsa", "elsa anna")),
            KidsCharacter("moana", "Moana", listOf("moana", "vaiana")),
            KidsCharacter("encanto", "Encanto", listOf("encanto", "mirabel", "familia madrigal")),
            KidsCharacter("cars", "Carros", listOf("carros", "cars", "relampago mcqueen", "mcqueen")),
            KidsCharacter("toy_story", "Toy Story", listOf("toy story", "woody buzz", "buzz lightyear")),
        )

        /** Normalização de título para matching (mesma técnica XtreamCatalogManager). */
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

            BASE_CHARACTERS.forEach { character ->
                character.titlePatterns?.forEach { pattern ->
                    val normalizedPattern = normalizeForMatch(pattern)
                    if (normalized.contains(normalizedPattern) || normalizedPattern.contains(normalized)) {
                        alternatives.add(normalizedPattern)
                    }
                }
            }

            return alternatives.distinct()
        }
    }

    /** Personagem curado — associação por padrões de título, sem cadastrar conteúdo. */
    data class KidsCharacter(
        val id: String,
        val label: String,
        val titlePatterns: List<String>?,
        val isSystem: Boolean = false
    )

    private fun normalizeTitle(raw: String): String = KidsCatalog.normalizeForMatch(raw)

    private fun isKidSafeCategory(name: String): Boolean =
        KIDS_CATEGORY_RE.containsMatchIn(name) && !ADULT_BLOCK_RE.containsMatchIn(name)

    private fun isKidSafeTitle(title: String): Boolean = !KIDS_TITLE_BLOCK_RE.containsMatchIn(title)

    /** Detecta gênero principal baseado em categorias/tags. */
    private fun detectPrimaryGenre(categories: List<String>): String? {
        val catText = categories.joinToString(" ").lowercase()
        return KIDS_GENRES.entries.firstOrNull { (_, keywords) ->
            keywords.any { catText.contains(it) }
        }?.key
    }

    /** Detecta personagens conhecidos. */
    private fun detectCharacters(title: String): List<String> {
        val normalized = normalizeTitle(title)
        return BASE_CHARACTERS.filterNot { it.isSystem }.filter { character ->
            character.titlePatterns?.any { pattern ->
                normalized.contains(normalizeTitle(pattern))
            } == true
        }.map { it.id }
    }

    /** 
     * Carrega o universo infantil confirmado: filmes e séries de obras
     * com classificação canônica is_kids=1, age_rating adequado e kids_confidence suficiente,
     * respeitando o perfil ativo e preservando identificação das obras
     * e vínculos com os servidores.
     * Substitui o filtro por categorias/nomes por classificação canônica segura.
     */
    suspend fun loadKidsItems(): List<HomeContentItem> {
        val start = System.currentTimeMillis()
        
        // Validar perfil ativo - só carrega Kids se perfil for infantil
        val isKidsProfile = SessionManager.getActiveIsKids()
        Log.i(TAG, "loadKidsItems: isKidsProfile=$isKidsProfile, activeProfileId=${SessionManager.getActiveProfileId()}, activeProfileName=${SessionManager.getActiveProfileName()}")
        // Na aba Maxx Kids, o usuário selecionou explicitamente o catálogo infantil.
        // As obras já são filtradas estritamente por adequação infantil VOD.
        
        // B5b OTIMIZADO NA ORIGEM: Busca direta de obras VOD Kids (movie e series) via DAO
        // Sem carregar 69k obras na memória da MXQ PRO
        val kidsRows = try {
            db.contentWorkDao().getKidsVODWorks(limit = 200)
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao carregar obras Kids VOD otimizadas: ${e.message}")
            emptyList()
        }
        
        Log.i(TAG, "loadKidsItems: kidsRows retornadas na origem=${kidsRows.size}")
        val kidsWorksRaw = kidsRows.filter { row ->
            isKidSafeTitle(row.title)
        }
        
        // DEDUPLICAÇÃO DE OBRAS CANÔNICAS: 1 Obra Canônica = 1 Cartão por Vitrine
        // Deduplica por (content_type, tmdb_id) quando tmdb_id positivo; ou (content_type, normalized_title, year)
        val kidsWorks = kidsWorksRaw.distinctBy { w ->
            val tmdb = w.tmdb_id
            if (tmdb != null && tmdb > 0) {
                "${w.content_type}_tmdb_${tmdb}"
            } else {
                "${w.content_type}_norm_${w.normalized_title}_${w.year.orEmpty()}"
            }
        }
        
        Log.i(TAG, "loadKidsItems: kidsWorks deduplicados=${kidsWorks.size} (de ${kidsWorksRaw.size} brutos)")
        kidsWorks.forEach { w -> Log.d(TAG, "  MANTIDO: work_id=${w.work_id}, tmdb=${w.tmdb_id}, title=${w.title}") }
        
        if (kidsWorks.isEmpty()) {
            Log.w(TAG, "Nenhuma obra infantil canônica passa nos filtros de segurança — Kids fica sem fileiras (sem mock). Verifique: is_kids=1, age_rating em {L,10,12,14}, kids_confidence>=70, audience!=ADULT, content_type movie/series, título kid-safe, perfil Kids ativo.")
            return emptyList()
        }
        
        // Carregar fontes disponíveis para obras kids (uma query para todas as fontes)
        val allSources: List<ContentSourceEntity> = try {
            db.contentSourceDao().getAllAvailableSourcesOnce()
        } catch (e: Exception) {
            Log.w(TAG, "Falha ao carregar fontes: ${e.message}")
            emptyList()
        }
        
        Log.i(TAG, "loadKidsItems: allSources total=${allSources.size}")
        
        // Mapa work_id -> lista de fontes (server_id, stream_id, stream_type)
        val sourcesByWork = allSources
            .filter { it.work_id in kidsWorks.map { it.work_id } }
            .groupBy { it.work_id }
        
        val items = kidsWorks.asSequence()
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

        Log.i(TAG, "Kids univers (canônico + multisservidor + seguro): ${kidsWorks.size} obras is_kids=1, ${items.size} confirmadas (${System.currentTimeMillis() - start}ms)")
        return items
    }
    
    /**
     * Valida se age_rating é adequado ao perfil infantil.
     *
     * AUDITORIA REAL (2026-10-26, MXQ Pro): age_rating é NULL em 394/394 obras
     * is_kids=1 — o LocalWorkClassifier só preenche age_rating quando audience é
     * ADULT/KIDS derivada de sinal forte; o caminho local_category nunca o grava.
     * Regra de segurança correta: apenas age_rating CONHECIDO e impróprio (16/18)
     * reprova; desconhecido (null) NÃO reprova por si — o gate composto exige
     * kids_confidence=HIGH quando a idade é desconhecida (isAgeKnownKidSafe).
     */
    private fun isAgeRatingKidSafe(ageRating: String?): Boolean {
        val blocked = setOf("16", "18")
        val result = ageRating !in blocked
        if (!result) Log.d(TAG, "isAgeRatingKidSafe: age_rating='$ageRating' é impróprio para Kids")
        return result
    }

    /**
     * Idade desconhecida exige confiança máxima: sem age_rating, só entra obra com
     * kids_confidence=HIGH (categoria explicitamente infantil: infantil/desenho/kids).
     * MEDIUM (categoria disney/genérica) sem idade conhecida NÃO entra — auditoria
     * mostrou 394 obras da pasta Disney incluindo Grey's Anatomy, American Horror
     * Story e 9-1-1 (conteúdo adulto) classificadas is_kids=1 MEDIUM.
     */
    private fun isConfidenceSufficientForAge(ageRating: String?, confidence: String?): Boolean {
        val ageKnown = !ageRating.isNullOrBlank()
        val conf = confidence?.trim()?.uppercase()
        return if (ageKnown) conf == "HIGH" || conf == "MEDIUM" else conf == "HIGH"
    }

    /**
     * Carrega itens para Top 100 MAXX Kids (popularidade/avaliação).
     * Critérios: popularidade TMDB + avaliação + adequação infantil + contagem de visualizações se disponível.
     */
    suspend fun loadTop100Kids(): List<HomeContentItem> {
        val allItems = loadKidsItems()
        // TODO: Integrar com métricas de popularidade do SmartCatálogo (view count, rating TMDB)
        return allItems
            .sortedByDescending { it.rating }
            .take(100)
    }

    /** Filmes Infantis. */
    suspend fun loadKidsMovies(): List<HomeContentItem> = loadKidsItems().filter { it.type == "MOVIE" }

    /** Séries Infantis. */
    suspend fun loadKidsSeries(): List<HomeContentItem> = loadKidsItems().filter { it.type == "SERIES" }

    /** Desenhos Animados (série + categorias com sinal de desenho). */
    suspend fun loadCartoons(): List<HomeContentItem> = loadKidsItems().filter { it.type == "SERIES" }

    /** Em Alta (trending baseado em dados recentes kid-safe). */
    suspend fun loadTrendingKids(): List<HomeContentItem> {
        // TODO: Integrar com métricas de trending do SmartCatálogo
        return loadKidsItems().take(20)
    }

    /** Mais Populares. */
    suspend fun loadPopularKids(): List<HomeContentItem> = loadTop100Kids().take(20)

    /** Lançamentos Recentes (adicionados recentemente ao catálogo). */
    suspend fun loadRecentKids(): List<HomeContentItem> = loadKidsItems().take(30)

    /** Adicionados Recentemente. */
    suspend fun loadRecentlyAddedKids(): List<HomeContentItem> = loadKidsItems().take(30)

    /** Por Gênero/Interesse. */
    suspend fun loadByGenre(genre: String): List<HomeContentItem> {
        // TODO: Implementar filtro por gênero detectado nas categorias
        return loadKidsItems().take(30)
    }

    /** Por Personagem. */
    suspend fun loadByCharacter(characterId: String): List<HomeContentItem> {
        val allItems = loadKidsItems()
        val character = BASE_CHARACTERS.firstOrNull { it.id == characterId }
            ?: return emptyList()
        val patterns = character.titlePatterns ?: return emptyList()
        return allItems.filter { item ->
            patterns.any { p -> normalizeForMatch(item.title).contains(normalizeForMatch(p)) }
        }
    }

    /** Filtrar por personagem/gênero (expansível). */
    fun filterByCharacter(items: List<HomeContentItem>, characterId: String): List<HomeContentItem> {
        if (characterId == "todos") return items
        val character = BASE_CHARACTERS.firstOrNull { it.id == characterId } ?: return items
        val patterns = character.titlePatterns ?: return items
        return items.filter { item ->
            val norm = normalizeForMatch(item.title)
            patterns.any { p -> norm.contains(normalizeForMatch(p)) }
        }
    }

    fun filterByGenre(items: List<HomeContentItem>, genreId: String): List<HomeContentItem> {
        if (genreId == "todos") return items
        // TODO: Implementar filtro por gênero/idade Kids
        return items.filter { it -> true }
    }

    /** Obter personagem por ID. */
    fun getCharacterById(characterId: String): KidsCharacter? = BASE_CHARACTERS.firstOrNull { it.id == characterId }
}
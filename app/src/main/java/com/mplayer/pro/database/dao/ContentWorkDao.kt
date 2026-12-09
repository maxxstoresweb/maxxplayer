package com.mplayer.pro.database.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.mplayer.pro.database.entities.ContentWorkEntity

/**
 * B4b (2026-09-04): DAO da obra canônica.
 *
 * Idempotência: canonical_key é UNIQUE — INSERT OR IGNORE garante que rodar
 * o backfill duas vezes não cria duas obras iguais.
 */
@Dao
interface ContentWorkDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(work: ContentWorkEntity): Long

    @Query("SELECT * FROM content_work WHERE canonical_key = :key LIMIT 1")
    suspend fun findByCanonicalKey(key: String): ContentWorkEntity?

    @Query("SELECT * FROM content_work WHERE work_id = :id LIMIT 1")
    suspend fun findById(id: Long): ContentWorkEntity?

    /** Busca por TMDB ID + tipo (fonte de verdade máxima). */
    @Query("SELECT * FROM content_work WHERE tmdb_id = :tmdbId AND content_type = :type LIMIT 1")
    suspend fun findByTmdb(tmdbId: Int, type: String): ContentWorkEntity?

    /** Busca HIGH: título normalizado + ano + tipo. */
    @Query("SELECT * FROM content_work WHERE normalized_title = :norm AND year = :year AND content_type = :type LIMIT 1")
    suspend fun findByTitleYearType(norm: String, year: String, type: String): ContentWorkEntity?

    /** Enriquecimento posterior: anexa tmdb_id a uma obra UNRESOLVED/HIGH (sem mudar canonical_key). */
    @Query("UPDATE content_work SET tmdb_id = :tmdbId, updated_at = :ts WHERE work_id = :id AND tmdb_id IS NULL")
    suspend fun attachTmdbId(id: Long, tmdbId: Int, ts: Long = System.currentTimeMillis()): Int

    @Query("UPDATE content_work SET match_state = :state, updated_at = :ts WHERE work_id = :id")
    suspend fun updateMatchState(id: Long, state: String, ts: Long = System.currentTimeMillis()): Int

    @Query("SELECT COUNT(*) FROM content_work")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM content_work WHERE match_state = :state")
    suspend fun countByState(state: String): Int

    @Query("SELECT COUNT(*) FROM content_work WHERE match_state = :state AND content_type = :type")
    suspend fun countByStateAndType(state: String, type: String): Int

    data class StateTypeCount(
        val match_state: String,
        val content_type: String,
        val count: Int
    )

    /**
     * OTIMIZAÇÃO CRÍTICA (Eliminação de 14 queries repetidas por uma única agregação):
     * Retorna todas as contagens por estado e tipo de mídia agrupadas em uma só varredura de índice.
     */
    @Query("SELECT match_state, content_type, COUNT(*) as count FROM content_work GROUP BY match_state, content_type")
    suspend fun getGroupedStateCounts(): List<StateTypeCount>

    /**
     * OBRAS IDENTIFICADAS ÚNICAS: Somente IDs TMDB válidos, confirmados, persistidos e distintos por tipo.
     */
    @Query("SELECT COUNT(DISTINCT tmdb_id) FROM content_work WHERE content_type = :type AND match_state = 'TMDB_EXACT' AND tmdb_id > 0")
    suspend fun countUniqueTmdbExactByType(type: String): Int

    @Query("SELECT COUNT(*) FROM (SELECT content_type, tmdb_id FROM content_work WHERE tmdb_id > 0 AND match_state = 'TMDB_EXACT' GROUP BY content_type, tmdb_id)")
    suspend fun countUniqueTmdbExactTotal(): Int

    /**
     * CONSOLIDAÇÃO MULTISSERVIDOR REAL:
     * Obras únicas totais = (TMDB IDs confirmados únicos) + (Obras provisórias únicas consolidadas por título e ano).
     * Evita duplicar filmes/séries presentes em múltiplos servidores ou com múltiplas resoluções.
     */
    @Query(
        "SELECT (" +
            "SELECT COUNT(DISTINCT tmdb_id) FROM content_work WHERE content_type = 'movie' AND match_state = 'TMDB_EXACT' AND tmdb_id > 0" +
        ") + (" +
            "SELECT COUNT(*) FROM (" +
                "SELECT normalized_title, year FROM content_work WHERE content_type = 'movie' AND (match_state != 'TMDB_EXACT' OR tmdb_id IS NULL OR tmdb_id <= 0) GROUP BY normalized_title, year" +
            ")" +
        ")"
    )
    suspend fun countConsolidatedUniqueMovies(): Int

    @Query(
        "SELECT (" +
            "SELECT COUNT(DISTINCT tmdb_id) FROM content_work WHERE content_type = 'series' AND match_state = 'TMDB_EXACT' AND tmdb_id > 0" +
        ") + (" +
            "SELECT COUNT(*) FROM (" +
                "SELECT normalized_title FROM content_work WHERE content_type = 'series' AND (match_state != 'TMDB_EXACT' OR tmdb_id IS NULL OR tmdb_id <= 0) GROUP BY normalized_title" +
            ")" +
        ")"
    )
    suspend fun countConsolidatedUniqueSeries(): Int

    /**
     * PENDENTES DE IDENTIFICAÇÃO: Registros elegíveis que ainda não receberam identificação confirmada (exclui adultos/erros/ambíguos).
     */
    @Query("SELECT COUNT(*) FROM content_work WHERE content_type = :type AND (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR' OR match_state = 'TMDB_PENDING') AND (is_adult = 0 OR is_adult IS NULL)")
    suspend fun countEligiblePendingByType(type: String): Int

    @Query("SELECT COUNT(*) FROM content_work WHERE (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR' OR match_state = 'TMDB_PENDING') AND (is_adult = 0 OR is_adult IS NULL)")
    suspend fun countEligiblePendingTotal(): Int

    /**
     * NÃO PESQUISADOS: Obras elegíveis que ainda nunca passaram por consulta na fila circular.
     */
    @Query("SELECT COUNT(*) FROM content_work WHERE content_type = :type AND (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR') AND (updated_at IS NULL OR updated_at <= created_at) AND (is_adult = 0 OR is_adult IS NULL)")
    suspend fun countNeverQueriedByType(type: String): Int

    /**
     * PESQUISADOS SEM CORRESPONDÊNCIA VÁLIDA: Obras que já foram enviadas à API TMDB e não encontraram match inequívoco.
     */
    @Query("SELECT COUNT(*) FROM content_work WHERE content_type = :type AND (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR') AND updated_at > created_at AND (is_adult = 0 OR is_adult IS NULL)")
    suspend fun countQueriedNoMatchByType(type: String): Int

    /**
     * B5a (2026-09-06): grava as dimensões multidimensionais de UMA obra.
     * UPDATE apenas nas colunas nova (nullable) — não toca identidade/artwork.
     * Os parametros com valor NULL não sobrescrevem um valor já classificado
     * (passar null = "não mudar" quando a coluna já tem valor); para limpar uma
     * dimensão use os valores sentinela abaixo explicitamente.
     */
    @Query(
        "UPDATE content_work SET " +
            "platform_id = COALESCE(:platformId, platform_id), " +
            "platform_source = COALESCE(:platformSource, platform_source), " +
            "audience = COALESCE(:audience, audience), " +
            "age_rating = COALESCE(:ageRating, age_rating), " +
            "age_rating_region = COALESCE(:ageRatingRegion, age_rating_region), " +
            "age_rating_source = COALESCE(:ageRatingSource, age_rating_source), " +
            "age_rating_confidence = COALESCE(:ageRatingConfidence, age_rating_confidence), " +
            "genres = COALESCE(:genres, genres), " +
            "is_kids = COALESCE(:isKids, is_kids), " +
            "kids_source = COALESCE(:kidsSource, kids_source), " +
            "kids_confidence = COALESCE(:kidsConfidence, kids_confidence), " +
            "is_anime = COALESCE(:isAnime, is_anime), " +
            "anime_source = COALESCE(:animeSource, anime_source), " +
            "anime_confidence = COALESCE(:animeConfidence, anime_confidence), " +
            "is_adult = COALESCE(:isAdult, is_adult), " +
            "adult_source = COALESCE(:adultSource, adult_source), " +
            "adult_confidence = COALESCE(:adultConfidence, adult_confidence), " +
            "classification_score = COALESCE(:score, classification_score), " +
            "classified_at = COALESCE(:classifiedAt, classified_at) " +
            "WHERE work_id = :id"
    )
    suspend fun updateClassification(
        id: Long,
        platformId: String? = null,
        platformSource: String? = null,
        audience: String? = null,
        ageRating: String? = null,
        ageRatingRegion: String? = null,
        ageRatingSource: String? = null,
        ageRatingConfidence: String? = null,
        genres: String? = null,
        isKids: Int? = null,
        kidsSource: String? = null,
        kidsConfidence: String? = null,
        isAnime: Int? = null,
        animeSource: String? = null,
        animeConfidence: String? = null,
        isAdult: Int? = null,
        adultSource: String? = null,
        adultConfidence: String? = null,
        score: Float? = null,
        classifiedAt: Long? = System.currentTimeMillis()
    ): Int

    /** Universo ativo de inteligência: obras com ≥1 source available (B5). Live/stale NÃO entram. */
    @Query(
        "SELECT DISTINCT cw.* FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "ORDER BY cw.work_id"
    )
    suspend fun getActiveWorks(): List<ContentWorkEntity>

    /**
     * B5b (2026-09-06): works ativas + categorias das fontes available agregadas.
     * Usado pela classificação LOCAL multidimensional — basta 1 SELECT para todo o
     * universo ativo (18k works no box 32-bit: NÃO 1 SELECT por work).
     */
    @Query(
        "SELECT cw.work_id AS work_id, cw.title AS title, cw.normalized_title AS normalized_title, " +
            "cw.content_type AS content_type, cw.tmdb_id AS tmdb_id, cw.match_state AS match_state, " +
            "'' AS overview, cw.year AS year, cw.platform_id AS platform_id, " +
            "GROUP_CONCAT(cs.category_id, '|') AS cats FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE (cw.tmdb_id IS NOT NULL AND cw.tmdb_id > 0) AND (cw.platform_id IS NULL OR cw.platform_id = '') " +
            "GROUP BY cw.work_id ORDER BY cw.work_id LIMIT :limit"
    )
    suspend fun getActiveWorksEligibleForProviders(limit: Int): List<ActiveWorkRow>

    @Query(
        "SELECT cw.work_id AS work_id, cw.title AS title, cw.normalized_title AS normalized_title, " +
            "cw.content_type AS content_type, cw.tmdb_id AS tmdb_id, cw.match_state AS match_state, " +
            "'' AS overview, cw.year AS year, cw.platform_id AS platform_id, " +
            "GROUP_CONCAT(cs.category_id, '|') AS cats FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE (cw.classified_at IS NULL OR cw.classified_at = 0 OR (cw.is_kids IS NULL AND cw.is_anime IS NULL)) " +
            "GROUP BY cw.work_id ORDER BY cw.work_id LIMIT 100"
    )
    suspend fun getActiveWorksWithCategories(): List<ActiveWorkRow>

    data class ActiveWorkRow(
        val work_id: Long,
        val title: String,
        val normalized_title: String,
        val content_type: String,
        val tmdb_id: Int? = null,
        val match_state: String,
        val overview: String? = null,
        val year: String? = null,
        val platform_id: String? = null,
        val cats: String? = null,
        val poster_url: String? = null,
        val backdrop_url: String? = null,
        val logo_url: String? = null
    )

    /**
     * ADENDO — PLATAFORMA → FILMES/SÉRIES (2026-09-07).
     * Fonte da verdade = content_work (obra única) + content_source available (pelo menos 1 fonte viva).
     * Separa FILMES (content_type='movie') de SÉRIES (content_type='series') por plataforma
     * (platform_id), SEM depender do nome da pasta Xtream. GROUP BY work_id → 1 obra, N fontes não duplica.
     * Live/stale-only ficam fora (status='available' + content_type movie/series).
     * ADENDO: is_adult != 1 → conteúdo adulto NÃO entra em plataforma comum (vai para MAXXRED).
     */
    @Query(
        "SELECT DISTINCT cw.work_id, cw.title, cw.normalized_title, cw.content_type, cw.tmdb_id, " +
            "cw.match_state, cw.overview, cw.year, cw.platform_id, ' ' AS cats FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE cw.platform_id = :platformId AND cw.content_type = :contentType " +
            "AND COALESCE(cw.is_adult, 0) != 1 " +
            "GROUP BY cw.work_id ORDER BY cw.work_id"
    )
    suspend fun getActiveWorksByPlatform(platformId: String, contentType: String): List<ActiveWorkRow>

    /**
     * MAXX ANIME VOD: Obras únicas anime (movie e series) com fontes available.
     * Exclui live/tv linear e conteúdo adulto.
     */
    @Query(
        "SELECT DISTINCT cw.work_id, cw.title, cw.normalized_title, cw.content_type, cw.tmdb_id, " +
            "cw.match_state, cw.overview, cw.year, cw.platform_id, ' ' AS cats, " +
            "cw.poster_url, cw.backdrop_url, cw.logo_url FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "LEFT JOIN categories c ON c.category_id = cs.category_id AND c.server_id = cs.server_id AND c.type = cs.stream_type " +
            "WHERE (cw.is_anime = 1 OR cs.category_name LIKE '%anime%' OR cs.category_name LIKE '%crunchyroll%' OR c.category_name LIKE '%anime%' OR c.category_name LIKE '%crunchyroll%') " +
            "AND cw.content_type IN ('movie', 'series') " +
            "AND (cw.audience IS NULL OR cw.audience != 'ADULT') " +
            "AND COALESCE(cw.is_adult, 0) != 1 " +
            "GROUP BY cw.work_id ORDER BY cw.title ASC LIMIT :limit"
    )
    suspend fun getAnimeVODWorks(limit: Int = 150): List<ActiveWorkRow>

    /**
     * MAXX KIDS VOD: Obras únicas infantis (movie e series) com fontes available.
     * Exclui live/tv linear e conteúdo adulto.
     */
    @Query(
        "SELECT DISTINCT cw.work_id, cw.title, cw.normalized_title, cw.content_type, cw.tmdb_id, " +
            "cw.match_state, cw.overview, cw.year, cw.platform_id, ' ' AS cats, " +
            "cw.poster_url, cw.backdrop_url, cw.logo_url FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "LEFT JOIN categories c ON c.category_id = cs.category_id AND c.server_id = cs.server_id AND c.type = cs.stream_type " +
            "WHERE (cw.is_kids = 1 OR cs.category_name LIKE '%infantil%' OR cs.category_name LIKE '%kids%' OR cs.category_name LIKE '%desenho%' OR c.category_name LIKE '%infantil%' OR c.category_name LIKE '%kids%' OR c.category_name LIKE '%desenho%') " +
            "AND cw.content_type IN ('movie', 'series') " +
            "AND (cw.audience IS NULL OR cw.audience != 'ADULT') " +
            "AND COALESCE(cw.is_adult, 0) != 1 " +
            "GROUP BY cw.work_id ORDER BY cw.title ASC LIMIT :limit"
    )
    suspend fun getKidsVODWorks(limit: Int = 150): List<ActiveWorkRow>

    /** Atualização exclusiva de provedor de streaming sem alterar o classified_at dimensional. */
    @Query("UPDATE content_work SET platform_id = :platformId, platform_source = :platformSource WHERE work_id = :id AND (platform_id IS NULL OR platform_id = '')")
    suspend fun updatePlatformProvider(id: Long, platformId: String, platformSource: String): Int

    /** Contagem de obras únicas (com fonte available) de uma plataforma + tipo — exclui adult. */
    @Query(
        "SELECT COUNT(DISTINCT cw.work_id) FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE cw.platform_id = :platformId AND cw.content_type = :contentType " +
            "AND COALESCE(cw.is_adult, 0) != 1"
    )
    suspend fun countActiveWorksByPlatform(platformId: String, contentType: String): Int

    /** MAXXRED: obras únicas ADULT (is_adult=1), com fonte available, dedupe por obra. Live/stale fora. */
    @Query(
        "SELECT DISTINCT cw.work_id, cw.title, cw.normalized_title, cw.content_type, cw.tmdb_id, " +
            "cw.match_state, cw.overview, cw.year, cw.platform_id, ' ' AS cats FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE COALESCE(cw.is_adult, 0) = 1 " +
            "GROUP BY cw.work_id ORDER BY cw.work_id"
    )
    suspend fun getActiveAdultWorks(): List<ActiveWorkRow>

    @Query(
        "SELECT COUNT(DISTINCT cw.work_id) FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE COALESCE(cw.is_adult, 0) = 1"
    )
    suspend fun countActiveAdultWorks(): Int

    @Query(
        "SELECT COUNT(DISTINCT cw.work_id) FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available'"
    )
    suspend fun countActiveWorks(): Int

    /** MS1 (2026-10-01): contagem UNIQUE por tipo (movie|series) com ≥1 fonte viva — o número oficial do catálogo. */
    @Query(
        "SELECT COUNT(DISTINCT cw.work_id) FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE cw.content_type = :contentType"
    )
    suspend fun countActiveWorksByType(contentType: String): Int

    /** Works somente stale (política histórica; NÃO alimentam coleções ativas). */
    @Query(
        "SELECT COUNT(*) FROM content_work cw WHERE cw.work_id NOT IN " +
            "(SELECT work_id FROM content_source WHERE status = 'available')"
    )
    suspend fun countStaleOnlyWorks(): Int

    /** Obras já classificadas (qualquer dimensão preenchida) — métrica p/ checkpoint. */
    @Query(
        "SELECT COUNT(*) FROM content_work WHERE is_kids IS NOT NULL OR is_anime IS NOT NULL " +
            "OR audience IS NOT NULL OR age_rating IS NOT NULL OR genres IS NOT NULL"
    )
    suspend fun countClassified(): Int

    @Query("SELECT COUNT(*) FROM content_work WHERE is_kids = 1")
    suspend fun countKidsConfirmed(): Int

    @Query("SELECT COUNT(*) FROM content_work WHERE is_anime = 1")
    suspend fun countAnimeConfirmed(): Int

    @Query("SELECT COUNT(*) FROM content_work WHERE age_rating IS NOT NULL")
    suspend fun countAgeRatingKnown(): Int

    @Query("SELECT COUNT(*) FROM content_work WHERE genres IS NOT NULL")
    suspend fun countGenresKnown(): Int

    /**
     * B4b-fix2 (2026-09-05): obras sem nenhuma fonte após o purge de contaminação live.
     * Por construção do backfill toda obra tem ≥1 fonte; obra zerada = resíduo de live.
     */
    @Query("DELETE FROM content_work WHERE work_id NOT IN (SELECT work_id FROM content_source)")
    suspend fun purgeWorksWithoutSources(): Int

    // ==== MERGE OPERATIONS ====
    /**
     * E1-fix (2026-10-20, frente 221427): a fila de consolidacao precisa avancar
     * progressivamente. Antes: LIMIT sem ordenacao devolvia sempre as mesmas 10
     * UNRESOLVED sem ano do topo, que o pipeline pula para sempre (sem ano nao
     * consolida), bloqueando ~51k obras HIGH elegiveis. Agora: obras ELEGIVEIS
     * (com ano) primeiro em ordem de criacao, obras sem ano por ultimo. Sem OFFSET
     * persistente; as sem ano continuam visiveis na fila (skip contabilizado),
     * mas nunca mais na frente dela. Identidade persistida (normalized_title,
     * work_id, chaves) permanece intocada.
     */
    @Query("SELECT * FROM content_work WHERE (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR') AND year IS NOT NULL AND year != '' AND NOT EXISTS (SELECT 1 FROM title_alias ta WHERE ta.normalized_title = content_work.normalized_title AND ta.year = CAST(content_work.year AS INTEGER) AND ta.content_type = content_work.content_type AND ta.tmdb_id <= 0) ORDER BY created_at ASC LIMIT :limit")
    suspend fun getUnresolvedWorks(limit: Int): List<ContentWorkEntity>

    /** Obras da fila sem ano confiavel — verificadas depois das elegiveis (E1-fix 221427). */
    @Query("SELECT * FROM content_work WHERE (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR') AND (year IS NULL OR year = '') ORDER BY created_at ASC LIMIT :limit")
    suspend fun getUnresolvedWorksWithoutYear(limit: Int): List<ContentWorkEntity>

    @Query("SELECT * FROM content_work WHERE (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR') AND (tmdb_id IS NULL OR tmdb_id <= 0) ORDER BY created_at ASC LIMIT :limit")
    suspend fun getPendingTmdbWorks(limit: Int): List<ContentWorkEntity>

    @Query("SELECT * FROM content_work WHERE content_type = :type AND (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR') AND (tmdb_id IS NULL OR tmdb_id <= 0) ORDER BY created_at ASC LIMIT :limit")
    suspend fun getPendingTmdbWorksByType(type: String, limit: Int): List<ContentWorkEntity>

    /**
     * Avanço circular de fila (Round-Robin FIFO por updated_at):
     * Garante que obras que resultaram em NO_MATCH ou ambiguidade saiam do topo da fila
     * ao atualizar updated_at, dando vez a todas as outras obras sem travar nos mesmos títulos.
     */
    @Query("SELECT * FROM content_work WHERE content_type = :type AND (match_state = 'UNRESOLVED' OR match_state = 'HIGH_TITLE_YEAR') AND (tmdb_id IS NULL OR tmdb_id <= 0) ORDER BY updated_at ASC, created_at ASC LIMIT :limit")
    suspend fun getPendingTmdbWorksByTypeRoundRobin(type: String, limit: Int): List<ContentWorkEntity>

    /** Paginação integral e exaustiva para relatórios técnicos da Caixa-Preta (sem OOM). */
    @Query("SELECT * FROM content_work WHERE content_type = :type ORDER BY work_id ASC LIMIT :limit OFFSET :offset")
    suspend fun getWorksByTypePaged(type: String, limit: Int, offset: Int): List<ContentWorkEntity>

    /** Contagem exata de obras excluídas por classificação adulta (is_adult = 1). */
    @Query("SELECT COUNT(*) FROM content_work WHERE content_type = :type AND is_adult = 1")
    suspend fun countAdultExcludedByType(type: String): Int

    @Query("SELECT * FROM content_work WHERE tmdb_id = :tmdbId AND content_type = :type ORDER BY created_at ASC LIMIT 1")
    suspend fun findMasterWorkByTmdb(tmdbId: Int, type: String): ContentWorkEntity?

    @Query("UPDATE content_work SET tmdb_id = :tmdbId, match_state = 'TMDB_EXACT' WHERE work_id = :workId")
    suspend fun promoteToMaster(workId: Long, tmdbId: Int)

    /**
     * Promoção canônica com preservação integral dos metadados recebidos do TMDB.
     * Nunca sobrescreve dados válidos existentes por null ou string vazia.
     */
    @Query(
        "UPDATE content_work SET " +
            "tmdb_id = :tmdbId, " +
            "match_state = 'TMDB_EXACT', " +
            "title = CASE WHEN :title IS NOT NULL AND :title != '' THEN :title ELSE title END, " +
            "original_title = COALESCE(NULLIF(:originalTitle, ''), original_title), " +
            "poster_url = COALESCE(NULLIF(:posterUrl, ''), poster_url), " +
            "backdrop_url = COALESCE(NULLIF(:backdropUrl, ''), backdrop_url), " +
            "logo_url = COALESCE(NULLIF(:logoUrl, ''), logo_url), " +
            "overview = COALESCE(NULLIF(:overview, ''), overview), " +
            "rating = CASE WHEN :rating IS NOT NULL AND :rating != '' AND CAST(:rating AS REAL) > 0.0 THEN :rating ELSE rating END, " +
            "year = COALESCE(NULLIF(:year, ''), year), " +
            "updated_at = :updatedAt " +
            "WHERE work_id = :workId"
    )
    suspend fun promoteToMasterWithMetadata(
        workId: Long,
        tmdbId: Int,
        title: String? = null,
        originalTitle: String? = null,
        posterUrl: String? = null,
        backdropUrl: String? = null,
        logoUrl: String? = null,
        overview: String? = null,
        rating: String? = null,
        year: String? = null,
        updatedAt: Long = System.currentTimeMillis()
    )

    /**
     * Atualiza apenas os metadados de uma obra específica (por work_id) sem tocar em tmdb_id,
     * match_state, canonical_key nem updated_at (preservando a fila circular).
     */
    @Query(
        "UPDATE content_work SET " +
            "title = CASE WHEN :title IS NOT NULL AND :title != '' THEN :title ELSE title END, " +
            "original_title = COALESCE(NULLIF(:originalTitle, ''), original_title), " +
            "poster_url = COALESCE(NULLIF(:posterUrl, ''), poster_url), " +
            "backdrop_url = COALESCE(NULLIF(:backdropUrl, ''), backdrop_url), " +
            "logo_url = COALESCE(NULLIF(:logoUrl, ''), logo_url), " +
            "overview = COALESCE(NULLIF(:overview, ''), overview), " +
            "rating = CASE WHEN :rating IS NOT NULL AND :rating != '' AND CAST(:rating AS REAL) > 0.0 THEN :rating ELSE rating END, " +
            "year = COALESCE(NULLIF(:year, ''), year) " +
            "WHERE work_id = :workId"
    )
    suspend fun updateWorkMetadataByIdPreservingTimestamp(
        workId: Long,
        title: String? = null,
        originalTitle: String? = null,
        posterUrl: String? = null,
        backdropUrl: String? = null,
        logoUrl: String? = null,
        overview: String? = null,
        rating: String? = null,
        year: String? = null
    ): Int

    @Query(
        "SELECT * FROM content_work " +
            "WHERE tmdb_id = :tmdbId AND content_type = :contentType " +
            "ORDER BY work_id ASC"
    )
    suspend fun getWorksByTmdbAndType(tmdbId: Int, contentType: String): List<ContentWorkEntity>

    @Query(
        "SELECT * FROM content_work " +
            "WHERE tmdb_id = :tmdbId AND content_type = :contentType " +
            "AND ((backdrop_url IS NOT NULL AND backdrop_url != '') OR (overview IS NOT NULL AND overview != '')) " +
            "ORDER BY (backdrop_url IS NOT NULL AND backdrop_url != '') DESC, (logo_url IS NOT NULL AND logo_url != '') DESC, work_id ASC " +
            "LIMIT 1"
    )
    suspend fun findEnrichedSiblingByTmdbAndType(tmdbId: Int, contentType: String): ContentWorkEntity?

    /**
     * Paginação determinística por cursor work_id para recuperação gradual de obras identificadas sem backdrop.
     * Quando o cursor chega ao fim, o chamador pode reiniciar em afterWorkId = 0L para revisitar itens após expiração de cooldown.
     */
    @Query(
        "SELECT cw.* FROM content_work cw " +
            "INNER JOIN content_source cs ON cs.work_id = cw.work_id AND cs.status = 'available' " +
            "WHERE cw.content_type = :contentType " +
            "AND cw.match_state = 'TMDB_EXACT' " +
            "AND cw.tmdb_id IS NOT NULL AND cw.tmdb_id > 0 " +
            "AND (cw.backdrop_url IS NULL OR cw.backdrop_url = '') " +
            "AND COALESCE(cw.is_adult, 0) != 1 " +
            "AND cw.work_id > :afterWorkId " +
            "GROUP BY cw.work_id " +
            "ORDER BY cw.work_id ASC " +
            "LIMIT :limit"
    )
    suspend fun getIdentifiedWorksMissingBackdropPage(
        contentType: String,
        afterWorkId: Long,
        limit: Int = 10
    ): List<ContentWorkEntity>

    data class EnrichedPromotionRow(
        val workId: Long,
        val tmdbId: Int,
        val title: String? = null,
        val originalTitle: String? = null,
        val posterUrl: String? = null,
        val backdropUrl: String? = null,
        val logoUrl: String? = null,
        val overview: String? = null,
        val rating: String? = null,
        val year: String? = null
    )

    @androidx.room.Transaction
    suspend fun batchPromoteToMasterWithMetadata(updates: List<EnrichedPromotionRow>) {
        val now = System.currentTimeMillis()
        for (row in updates) {
            promoteToMasterWithMetadata(
                workId = row.workId,
                tmdbId = row.tmdbId,
                title = row.title,
                originalTitle = row.originalTitle,
                posterUrl = row.posterUrl,
                backdropUrl = row.backdropUrl,
                logoUrl = row.logoUrl,
                overview = row.overview,
                rating = row.rating,
                year = row.year,
                updatedAt = now
            )
        }
    }

    /**
     * PIPELINE TRIFÁSICO - ETAPA C: Persistência em lote de alta velocidade.
     * Atualiza múltiplos IDs em uma única transação atômica do SQLite, eliminando contenção de disco.
     */
    @androidx.room.Transaction
    suspend fun batchPromoteToMaster(updates: List<Pair<Long, Int>>) {
        for ((workId, tmdbId) in updates) {
            promoteToMaster(workId, tmdbId)
        }
    }

    @androidx.room.Transaction
    suspend fun batchUpdateMatchState(updates: List<Triple<Long, String, Long>>) {
        for ((workId, state, ts) in updates) {
            updateMatchState(workId, state, ts)
        }
    }

    @Query("DELETE FROM content_work WHERE work_id = :workId")
    suspend fun deleteWork(workId: Long)

    @androidx.room.Transaction
    suspend fun executeMerge(
        duplicateWorkId: Long,
        masterWorkId: Long,
        aliasEntity: com.mplayer.pro.database.entities.TitleAliasEntity?,
        aliasDao: com.mplayer.pro.database.dao.TitleAliasDao,
        sourceDao: com.mplayer.pro.database.dao.ContentSourceDao
    ) {
        // 1. Move todas as fontes da duplicata para a obra mestre
        sourceDao.reattachSourcesToMaster(duplicateWorkId, masterWorkId)
        // 2. Grava o alias para proteger futuras ingestões
        if (aliasEntity != null) {
            aliasDao.upsertAlias(aliasEntity)
        }
        // 3. Deleta a obra duplicada
        deleteWork(duplicateWorkId)
    }

    data class LatestConsolidatedWorkRow(
        val work_id: Long,
        val title: String,
        val tmdb_id: Int?,
        val year: String?,
        val poster_url: String?,
        val backdrop_url: String?,
        val logo_url: String?,
        val rating: String?,
        val overview: String?,
        val stream_id: Int,
        val server_id: Int
    )

    /**
     * SMARTCATÁLOGO NA HOMER (FASE 1: Últimos Filmes MAXX)
     * Recupera as fontes mais recentes do IPTV vinculadas às suas obras únicas consolidadas,
     * garantindo ordenação cronológica idêntica ao Xtream (stream_id DESC) sem bloquear a UI.
     * A deduplicação por work_id ocorre em memória preservando a ordem exata das novidades.
     */
    @Query(
        "SELECT cw.work_id, cw.title, cw.tmdb_id, cw.year, cw.poster_url, cw.backdrop_url, cw.logo_url, " +
        "cw.rating, cw.overview, cs.stream_id, cs.server_id " +
        "FROM content_source cs INNER JOIN content_work cw ON cs.work_id = cw.work_id " +
        "WHERE cs.stream_type = :type AND cs.status = 'available' " +
        "AND COALESCE(cw.is_adult, 0) != 1 AND COALESCE(cw.audience, '') != 'ADULT' " +
        "AND COALESCE(cw.is_kids, 0) != 1 AND COALESCE(cw.audience, '') NOT IN ('KIDS', 'CHILDREN') " +
        "AND COALESCE(cw.is_anime, 0) != 1 AND COALESCE(cw.audience, '') != 'ANIME' " +
        "AND NOT (cw.title LIKE '%XXX%' OR cw.title LIKE '%PORN%' OR cw.title LIKE '%HENTAI%' OR cw.title LIKE '%ADULT%' OR cw.title LIKE '%BRASILEIRINHAS%') " +
        "ORDER BY cs.stream_id DESC LIMIT :limit"
    )
    suspend fun getLatestConsolidatedSources(type: String = "movie", limit: Int = 180): List<LatestConsolidatedWorkRow>

    /**
     * VITRINES SEMANAIS (FASE C): Busca obra consolidada por TMDB ID com fonte IPTV disponível.
     */
    @Query(
        "SELECT cw.work_id, cw.title, cw.tmdb_id, cw.year, cw.poster_url, cw.backdrop_url, cw.logo_url, " +
        "cw.rating, cw.overview, cs.stream_id, cs.server_id " +
        "FROM content_work cw INNER JOIN content_source cs ON cw.work_id = cs.work_id " +
        "WHERE cw.tmdb_id = :tmdbId AND cw.content_type = :contentType AND cs.status = 'available' " +
        "AND COALESCE(cw.is_adult, 0) != 1 AND COALESCE(cw.audience, '') != 'ADULT' " +
        "AND COALESCE(cw.is_kids, 0) != 1 AND COALESCE(cw.audience, '') NOT IN ('KIDS', 'CHILDREN') " +
        "AND COALESCE(cw.is_anime, 0) != 1 AND COALESCE(cw.audience, '') != 'ANIME' " +
        "ORDER BY cs.server_id ASC, cs.stream_id DESC LIMIT 1"
    )
    suspend fun findConsolidatedWorkWithSourceByTmdb(tmdbId: Int, contentType: String): LatestConsolidatedWorkRow?

    /**
     * VITRINES SEMANAIS (FASE C): Complementação ordenada com obras do SmartCatálogo com nota >= :minRating.
     * Seleciona 1 obra representante determinística por (tmdb_id, content_type) e a fonte de maior prioridade
     * (menor server_id, maior stream_id), suportando paginação com limit e offset sem duplicar versões [L]/Dublado.
     */
    @Query(
        "SELECT cw.work_id, cw.title, cw.tmdb_id, cw.year, cw.poster_url, cw.backdrop_url, cw.logo_url, " +
        "cw.rating, cw.overview, cs.stream_id, cs.server_id " +
        "FROM content_work cw " +
        "INNER JOIN content_source cs ON cs.rowid = (" +
        "    SELECT cs2.rowid FROM content_source cs2 " +
        "    WHERE cs2.work_id = cw.work_id AND cs2.status = 'available' " +
        "    ORDER BY cs2.server_id ASC, cs2.stream_id DESC LIMIT 1" +
        ") " +
        "WHERE cw.content_type = :contentType " +
        "AND cw.match_state = 'TMDB_EXACT' " +
        "AND cw.tmdb_id IS NOT NULL AND cw.tmdb_id > 0 " +
        "AND COALESCE(cw.is_adult, 0) != 1 AND COALESCE(cw.audience, '') != 'ADULT' " +
        "AND COALESCE(cw.is_kids, 0) != 1 AND COALESCE(cw.audience, '') NOT IN ('KIDS', 'CHILDREN') " +
        "AND COALESCE(cw.is_anime, 0) != 1 AND COALESCE(cw.audience, '') != 'ANIME' " +
        "AND cw.rating IS NOT NULL AND cw.rating != '' AND CAST(cw.rating AS REAL) >= :minRating " +
        "ORDER BY (cw.backdrop_url IS NOT NULL AND cw.backdrop_url != '') DESC, CAST(cw.rating AS REAL) DESC, cs.stream_id DESC " +
        "LIMIT :limit OFFSET :offset"
    )
    suspend fun getTopRatedConsolidatedWorks(
        contentType: String,
        minRating: Double = 7.0,
        limit: Int = 40,
        offset: Int = 0
    ): List<LatestConsolidatedWorkRow>

    data class SearchWorkRow(
        val work_id: Long,
        val title: String,
        val original_title: String?,
        val content_type: String,
        val tmdb_id: Int?,
        val year: String?,
        val poster_url: String?,
        val backdrop_url: String?,
        val logo_url: String?,
        val platform_id: String?,
        val is_anime: Int?,
        val stream_id: Int,
        val server_id: Int,
        val stream_type: String
    )

    /**
     * BUSCA NO SMARTCATÁLOGO (PRIORIDADE 1)
     * Pesquisa direta por título ou título original em todo o catálogo consolidado,
     * agrupando por obra para deduplicação instantânea sem limite artificial global.
     */
    @Query(
        "SELECT cw.work_id, cw.title, cw.original_title, cw.content_type, cw.tmdb_id, cw.year, " +
        "cw.poster_url, cw.backdrop_url, cw.logo_url, cw.platform_id, cw.is_anime, " +
        "cs.stream_id, cs.server_id, cs.stream_type " +
        "FROM content_source cs INNER JOIN content_work cw ON cs.work_id = cw.work_id " +
        "WHERE cs.status = 'available' AND COALESCE(cw.is_adult, 0) != 1 AND COALESCE(cw.audience, '') != 'ADULT' " +
        "AND (cw.title LIKE '%' || :query || '%' OR (cw.original_title IS NOT NULL AND cw.original_title LIKE '%' || :query || '%')) " +
        "AND (:type IS NULL OR cw.content_type = :type) " +
        "AND (:isAnime IS NULL OR cw.is_anime = :isAnime) " +
        "GROUP BY cw.work_id " +
        "ORDER BY cs.stream_id DESC LIMIT :limit"
    )
    suspend fun searchConsolidatedWorks(
        query: String,
        type: String? = null,
        isAnime: Int? = null,
        limit: Int = 100
    ): List<SearchWorkRow>

    @Query("SELECT COUNT(*) FROM content_work WHERE COALESCE(is_adult, 0) != 1 AND COALESCE(audience, '') != 'ADULT'")
    suspend fun getEligibleWorkCount(): Int

    @Query("UPDATE content_work SET logo_url = :logoUrl WHERE work_id = :workId")
    suspend fun updateLogoUrl(workId: Long, logoUrl: String)
}

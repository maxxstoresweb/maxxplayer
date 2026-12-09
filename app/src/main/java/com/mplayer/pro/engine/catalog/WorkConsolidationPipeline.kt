package com.mplayer.pro.engine.catalog

import android.util.Log
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.TitleAliasEntity
import com.mplayer.pro.network.repository.TmdbRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Pipeline idempotente de consolidação de Obras.
 * Varre obras "órfãs" (sem TMDB), pesquisa no TMDB, promove ou mescla com a Mestre.
 * Respeita estritamente: (filmes != séries).
 *
 * F0 (frente 691): query/normalização delegadas a WorkTitleQuery (objeto real,
 * testado diretamente — fim da suíte por réplica) e busca TMDB injetável via
 * TmdbLookupSource (testes simulam falhas transitórias sem tocar no provedor).
 */
class WorkConsolidationPipeline(
    private val db: AppDatabase,
    private val tmdbRepo: TmdbRepository,
    private val lookupSource: TmdbLookupSource = RetrofitTmdbLookupSource()
) {
    companion object {
        private const val TAG = "WorkMerge"
    }

    /**
     * Serialização de TODAS as entradas do E1 (F0): a mesma instância do pipeline
     * é usada pelo gatilho pós-backfill e será usada pelo E1DrainWorker futuro —
     * o Mutex garante que duas entradas nunca processem a mesma obra em paralelo.
     */
    private val consolidationMutex = Mutex()

    // ── Correção 2 (E1): falha transitória não vira "sem correspondência" definitiva ──
    sealed class TmdbLookup {
        data class Matched(val tmdbId: Int) : TmdbLookup()
        object NoMatch : TmdbLookup()          // busca respondeu: zero candidatos ou nenhum passou
        object TransientError : TmdbLookup()    // rede falhou: timeout/conexão/HTTP 5xx/429
    }

    suspend fun runConsolidation(limit: Int = 50): Result = withContext(Dispatchers.IO) {
        consolidationMutex.withLock {
        // E1-fix (2026-10-20, frente 221427): fila progressiva.
        // getUnresolvedWorks agora devolve apenas obras ELEGIVEIS (com ano), em
        // ordem de criacao. Obras sem ano sairam da fila principal (o pipeline
        // pulava todas para sempre e nunca alcancava as ~51k HIGH elegiveis).
        // Ainda assim, uma obra elegivel que FALHA no TMDB ficaria no topo para
        // sempre. Solucao sem migracao e sem tocar identidade persistida:
        // alias negativo (tmdb_id = 0) registra a falha na title_alias e a
        // propria query de elegiveis exclui obras com falha ja registrada.
        // title_alias continua com 0 = nunca processado; >0 = ja promovida.
        val works = runCatching { db.contentWorkDao().getUnresolvedWorks(limit) }.getOrDefault(emptyList())
        if (works.isEmpty()) return@withContext Result(0, 0, 0, 0, 0)

        var processed = 0
        var promoted = 0
        var merged = 0
        var noTmdbFound = 0
        var transientErrors = 0

        for (work in works) {
            processed++
            val isMovie = work.content_type == "movie"

            // 1. Tenta usar Alias persistente primeiro (Evita ir pra rede de novo se já falhou ou se já resolvemos)
            val yearInt = work.year?.toIntOrNull()
            if (yearInt == null) {
                // Regra: sem ano seguro, não consolida, mantém isolado para evitar false merge
                // E1-fix: obras sem ano não entram mais nesta fila (getUnresolvedWorks exige ano);
                // caso apareçam por corrida de escrita, apenas contabiliza o skip.
                noTmdbFound++
                continue
            }

            val alias = db.titleAliasDao().getAlias(work.normalized_title, yearInt, work.content_type)
            val lookup = when {
                alias != null && alias.tmdb_id > 0 -> TmdbLookup.Matched(alias.tmdb_id)
                alias != null && alias.tmdb_id <= 0 -> {
                    // E1-fix: falha anterior registrada (alias negativo) — não refaz rede
                    noTmdbFound++
                    continue
                }
                else -> fetchTmdb(work.title, isMovie, yearInt)
            }

            when (lookup) {
                is TmdbLookup.Matched -> {
                    val tmdbId = lookup.tmdbId
                    // 2. Procura obra Mestre
                    val master = db.contentWorkDao().findMasterWorkByTmdb(tmdbId, work.content_type)

                    if (master == null || master.work_id == work.work_id) {
                        // 3a. Promover a própria obra como mestre
                        db.contentWorkDao().promoteToMaster(work.work_id, tmdbId)
                        db.titleAliasDao().upsertAlias(
                            TitleAliasEntity(
                                normalized_title = work.normalized_title,
                                year = yearInt,
                                content_type = work.content_type,
                                tmdb_id = tmdbId
                            )
                        )
                        promoted++
                    } else {
                        // 3b. Mesclar com a Mestre usando Transação
                        val newAlias = TitleAliasEntity(
                            normalized_title = work.normalized_title,
                            year = yearInt,
                            content_type = work.content_type,
                            tmdb_id = tmdbId
                        )
                        db.contentWorkDao().executeMerge(
                            duplicateWorkId = work.work_id,
                            masterWorkId = master.work_id,
                            aliasEntity = newAlias,
                            aliasDao = db.titleAliasDao(),
                            sourceDao = db.contentSourceDao()
                        )
                        merged++
                    }
                }
                is TmdbLookup.NoMatch -> {
                    // E1-fix: registra falha definitiva para NÃO travar a fila no topo na proxima rodada.
                    // Alias negativo = memoria de falha; nao e um "match", nao promove nada.
                    runCatching {
                        db.titleAliasDao().upsertAlias(
                            TitleAliasEntity(
                                normalized_title = work.normalized_title,
                                year = yearInt,
                                content_type = work.content_type,
                                tmdb_id = 0
                            )
                        )
                    }
                    noTmdbFound++
                }
                is TmdbLookup.TransientError -> {
                    // E1-fix: falha transitória (rede/timeout/HTTP 5xx/429) — NÃO grava alias negativo.
                    // Obra permanece elegível para o próximo ciclo de consolidação.
                    transientErrors++
                }
            }
        }

        Log.i(TAG, "Merge concluído. proc=${processed} prom=${promoted} merged=${merged} noTmdb=${noTmdbFound} transient=${transientErrors}")
        Result(processed, promoted, merged, noTmdbFound, transientErrors)
        }
    }

    private suspend fun fetchTmdb(title: String, isMovie: Boolean, year: Int): TmdbLookup {
        // FIX 121121-retomada (2026-10-11): match SEGURO — mesmo critério do
        // TmdbEnrichmentController.findSafeMovieMatch/findSafeTvMatch desta frente.
        // O primeiro resultado da busca NUNCA é aceito às cegas: exige título
        // normalizado compatível E ano dentro de ±1; se nenhum candidato passar,
        // NÃO consolida (obra permanece isolada) — falso merge é pior que não unir.
        return try {
            if (year <= 0) return TmdbLookup.NoMatch // sem ano local seguro, não consolida (regra existente da runConsolidation)

            // Correção 1: query sem o ano embutido — evita "Dahmer 2002" + validação 2002 duplicada
            // F0: lógica REAL extraída para WorkTitleQuery (objeto puro testado diretamente)
            val query = WorkTitleQuery.titleWithoutYear(title, year).ifBlank { title }

            val candidates = if (isMovie) lookupSource.searchMovie(query)
                             else lookupSource.searchTv(query)
            if (candidates.isEmpty()) return TmdbLookup.NoMatch

            val normLocal = WorkTitleQuery.normalizeForMatch(title)
            var match: Int? = null
            for (c in candidates) {
                val titleMatch = WorkTitleQuery.titleCompat(normLocal, c.title)
                val yearOk = WorkTitleQuery.yearMatch(c.resultYear, year)
                if (titleMatch && yearOk) {
                    if (match != null && match != c.id) return TmdbLookup.NoMatch // ambiguidade → não consolida
                    match = c.id
                }
            }
            if (match != null) TmdbLookup.Matched(match) else TmdbLookup.NoMatch
        } catch (e: Exception) {
            // Correção 2: qualquer exceção de rede/timeout/HTTP 5xx/429 → TransientError
            // (não grava alias negativo, obra volta para o próximo ciclo)
            Log.w(TAG, "Falha transitória TMDB: ${e.message}")
            TmdbLookup.TransientError
        }
    }

    data class Result(
        val processed: Int,
        val promoted: Int,
        val merged: Int,
        val noTmdbFound: Int,
        val transientErrors: Int = 0
    )
}

/**
 * Implementação REAL de produção de TmdbLookupSource (Retrofit existente).
 * Mantida fora do corpo do pipeline para que os testes JVM injetem fakes
 * sem construir Retrofit/Android.
 */
class RetrofitTmdbLookupSource : TmdbLookupSource {
    override suspend fun searchMovie(query: String): List<TmdbLookupSource.TmdbCandidate> {
        val response = com.mplayer.pro.network.retrofit.RetrofitClient.tmdbApi
            .searchMovie(query, com.mplayer.pro.core.constants.NetworkConstants.TMDB_API_KEY)
        val results = response?.results ?: return emptyList()
        return results.mapNotNull { res ->
            val m = res as? com.mplayer.pro.network.api.TmdbMovieResponse ?: return@mapNotNull null
            TmdbLookupSource.TmdbCandidate(
                id = m.id,
                title = m.title ?: "",
                resultYear = m.release_date?.take(4)?.toIntOrNull()
            )
        }
    }

    override suspend fun searchTv(query: String): List<TmdbLookupSource.TmdbCandidate> {
        val response = com.mplayer.pro.network.retrofit.RetrofitClient.tmdbApi
            .searchTv(query, com.mplayer.pro.core.constants.NetworkConstants.TMDB_API_KEY)
        val results = response?.results ?: return emptyList()
        return results.mapNotNull { res ->
            val t = res as? com.mplayer.pro.network.api.TmdbTvResponse ?: return@mapNotNull null
            TmdbLookupSource.TmdbCandidate(
                id = t.id,
                title = t.name ?: "",
                resultYear = t.first_air_date?.take(4)?.toIntOrNull()
            )
        }
    }
}

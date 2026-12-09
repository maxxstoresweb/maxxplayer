package com.mplayer.pro.engine.catalog

/**
 * TmdbLookupSource (F0, frente 691): porta de busca TMDB injetável no pipeline.
 *
 * A PRODUÇÃO injeta a implementação real (Retrofit, RetrofitClient.tmdbApi).
 * Os TESTES injetam fakes que simulam timeout/IOException/HTTP 429/ausência/
 * match — sem chamar o provedor real e sem duplicar lógica de produção.
 *
 * Implementações devem lançar exceção em falha transitória (timeout, IO, 5xx,
 * 429). O pipeline converte exceção em TmdbLookup.TransientError — nunca em
 * NoMatch — garantindo que erro temporário nunca vira alias negativo.
 */
interface TmdbLookupSource {
    /**
     * Busca candidatos TMDB para a query (título sem ano embutido).
     * @return pares (id, título) + ano do candidato em [resultYear], por tipo.
     */
    suspend fun searchMovie(query: String): List<TmdbCandidate>
    suspend fun searchTv(query: String): List<TmdbCandidate>

    data class TmdbCandidate(
        val id: Int,
        val title: String,
        val resultYear: Int? // release_date/first_air_date (ano, 4 dígitos) ou null
    )
}

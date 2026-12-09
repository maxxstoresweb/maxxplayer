package com.mplayer.pro.network.api

data class ContentVariant(
    val id: String,
    val title: String, // Ex: "DUB", "LEG", "4K", "FHD"
    val streamUrl: String
)

data class ContentItem(
    val id: String,
    val title: String,
    val posterUrl: String? = null,
    val streamUrl: String? = null,
    val type: ContentType,
    val platformId: String? = null,
    val backdropUrl: String? = null,
    val description: String? = null,
    val year: String? = null,
    val rating: String? = null,
    val logoUrl: String? = null,
    val platformLogo: String? = null,
    val variants: List<ContentVariant> = emptyList(),
    // Campos extras para compatibilidade com WEB PlatformBanner
    val overview: String? = null,
    val releaseYear: String? = null,
    val certification: String? = null,
    val duration: String? = null,
    val genres: List<String> = emptyList(),
    val quality: String? = null,
    // Data de adicao (ISO) — usada pelo badge NOVO, fiel ao WEB item.added
    val added: String? = null
)

data class StreamingService(
    val id: String,
    val name: String,
    val logo: String,
    val banner: String? = null,
    val color: String,
    val description: String
)

enum class ContentType {
    LIVE_TV, MOVIE, SERIES, SPORT, VOD_UNIFIED
}

data class Category(
    val id: String,
    val title: String,
    val items: List<ContentItem>
)

data class SportMatch(
    val id: String,
    val league: String, // Ex: "Champions League", "UFC 300"
    val homeTeamId: Int? = null,
    val awayTeamId: Int? = null,
    val homeTeam: String,
    val awayTeam: String,
    val homeScore: String = "0",
    val awayScore: String = "0",
    val time: String, // Ex: "45'", "R1 2:30"
    val status: String, // Ex: "LIVE", "UPCOMING", "FINISHED"
    val homeIcon: String? = null,
    val awayIcon: String? = null
)

/**
 * TmdbData — dados de enrichment vindo da API TMDB.
 * Usado para enriquecer os ContentItems com metadados adicionais.
 */
data class TmdbData(
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val logoUrl: String? = null,
    val overview: String? = null,
    val rating: Float? = null,
    val genres: List<String> = emptyList(),
    val releaseDate: String? = null
)

package com.mplayer.pro.features.homer

/** 
 * Fonte de stream multisservidor - preserva todas as fontes disponíveis para fallback.
 */
data class HomeContentSource(
    val serverId: String,
    val streamId: String,
    val streamType: String = "vod",
    val qualityLabel: String? = null,
    val resolution: String? = null,
    val audioLabel: String? = null
)

/**
 * Espelho do ContentItem da WEB (type: LIVE|MOVIE|SERIES|ANIME|SPORT|KIDS|ADULT).
 */
data class HomeContentItem(
    val id: String = "",
    val title: String = "",
    val type: String = "MOVIE",                 // LIVE | MOVIE | SERIES | ANIME | SPORT | KIDS | ADULT
    val streamId: String = "",
    val seriesId: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val logoUrl: String? = null,
    val platformLogo: String? = null,
    val overview: String = "",
    val rating: Double = 0.0,
    val year: String = "",
    val genres: List<String> = emptyList(),
    val isTmdb: Boolean = false,
    val streamIcon: String? = null,
    // C4: ID do servidor de origem para evitar colisão multisservidor e preservar origem
    val serverId: String? = null,
    // NOVO: Fontes alternativas multisservidor para fallback
    val alternateSources: List<HomeContentSource> = emptyList(),
    // Histórico de reprodução: posição e duração (em ms) para exibição de tempo e progresso
    val playbackPosition: Long = 0L,
    val playbackDuration: Long = 0L
)

/** Plataforma do carrossel "Explorar por Plataforma" (banner 160x90). */
data class HomePlatform(
    val id: String = "",
    val label: String = "",
    val banner: String? = null,
    val fallbackBanner: String? = null,
    val primaryColor: String = "#FC5F16",
    val bgColor: String = "#0D0D0D"
)

/** Seção renderizável da Home, normalizada a partir do painel + obrigatórias da Web. */
data class HomeSection(
    val id: String,
    val title: String,
    val type: String,
    val items: List<HomeContentItem> = emptyList()
)

/**
 * Estado completo da Home — igual ao estado derivado em home/page.tsx.
 * No app real vem das APIs; no Preview vem de PreviewData.home.
 */
data class HomeUiState(
    val hero: HomeContentItem? = null,
    val platforms: List<HomePlatform> = emptyList(),
    val topMovies: List<HomeContentItem> = emptyList(),
    val topSeries: List<HomeContentItem> = emptyList(),
    val latestMovies: List<HomeContentItem> = emptyList(),
    val latestSeries: List<HomeContentItem> = emptyList(),
    val sections: List<HomeSection> = emptyList(),
    val continueWatching: List<HomeContentItem> = emptyList(),
    val favorites: List<HomeContentItem> = emptyList(),
    val soccerGames: List<HomeSoccerGameItem> = emptyList()
)
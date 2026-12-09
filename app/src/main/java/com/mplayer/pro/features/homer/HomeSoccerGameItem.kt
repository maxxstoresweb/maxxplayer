package com.mplayer.pro.features.homer

/**
 * Modelo de dados unificado para um jogo de futebol exibido no card da Home e no Dashboard.
 */
data class HomeSoccerGameItem(
    val id: String = "",
    val homeTeam: String = "",
    val awayTeam: String = "",
    val homeLogo: String? = null,
    val awayLogo: String? = null,
    val score: String? = null,
    val time: String = "",
    val league: String = "FUTEBOL",
    val status: String = "HOJE",
    val isLive: Boolean = false,
    val quality: String = "HD",
    val source: String = "",
    val channelStreamId: String = ""
)

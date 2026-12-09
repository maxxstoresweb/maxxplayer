package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

/**
 * TheSportsDB API Models para fallback de logos de times.
 */
object TheSportsDbModels {

    data class SearchTeamsResponse(
        @SerializedName("teams") val teams: List<SportsDbTeam>?
    )

    data class SportsDbTeam(
        @SerializedName("idTeam") val idTeam: String?,
        @SerializedName("strTeam") val strTeam: String?,
        @SerializedName("strAlternate") val strAlternate: String?,
        @SerializedName("strSport") val strSport: String?,
        @SerializedName("strBadge") val strBadge: String?,       // Escudo principal
        @SerializedName("strLogo") val strLogo: String?,         // Logo alternativa
        @SerializedName("strLogoWide") val strLogoWide: String?,
        @SerializedName("strTeamShort") val strTeamShort: String?
    )

    data class TheSportsDbResult(
        val teamId: Int,
        val name: String,
        val shortName: String,
        val crestUrl: String?,
        val provider: String = "thesportsdb"
    )
}
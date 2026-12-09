package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

data class SoccerCompetition(
    @SerializedName("CompetitionId") val id: Int,
    @SerializedName("Name") val name: String,
    @SerializedName("AreaName") val areaName: String?,
    @SerializedName("Key") val key: String?
)

data class SoccerTeam(
    @SerializedName("TeamId") val id: Int,
    @SerializedName("Name") val name: String,
    @SerializedName("FullName") val fullName: String?,
    @SerializedName("WikipediaLogoUrl") val logoUrl: String?,
    @SerializedName("City") val city: String?,
    @SerializedName("Website") val website: String?
)

data class SoccerPlayer(
    @SerializedName("PlayerId") val id: Int,
    @SerializedName("CommonName") val name: String,
    @SerializedName("Position") val position: String?,
    @SerializedName("Jersey") val jersey: Int?,
    @SerializedName("BirthDate") val birthDate: String?,
    @SerializedName("Nationality") val nationality: String?,
    @SerializedName("PhotoUrl") val photoUrl: String?
)

data class SoccerGame(
    @SerializedName("GameId") val id: Int,
    @SerializedName("DateTime") val dateTime: String?,
    @SerializedName("Status") val status: String?, // Scheduled, InProgress, Final
    @SerializedName("HomeTeamId") val homeTeamId: Int?,
    @SerializedName("AwayTeamId") val awayTeamId: Int?,
    @SerializedName("HomeTeamName") val homeTeam: String,
    @SerializedName("AwayTeamName") val awayTeam: String,
    @SerializedName("HomeTeamScore") val homeScore: Int?,
    @SerializedName("AwayTeamScore") val awayScore: Int?,
    @SerializedName("CompetitionName") val competitionName: String?
)

data class SoccerStanding(
    @SerializedName("TeamId") val teamId: Int?,
    @SerializedName("Name") val name: String,
    @SerializedName("ShortName") val shortName: String?,
    @SerializedName("Points") val points: Int?,
    @SerializedName("Wins") val wins: Int?,
    @SerializedName("Losses") val losses: Int?,
    @SerializedName("Draws") val draws: Int?,
    @SerializedName("GoalsScored") val goalsScored: Int?,
    @SerializedName("GoalsConceded") val goalsConceded: Int?,
    @SerializedName("WikipediaLogoUrl") val logoUrl: String?
)

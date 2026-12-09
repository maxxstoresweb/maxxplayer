package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

data class MmaFighter(
    @SerializedName("FighterId") val id: Int,
    @SerializedName("FirstName") val firstName: String,
    @SerializedName("LastName") val lastName: String,
    @SerializedName("Nickname") val nickname: String?,
    @SerializedName("WeightClass") val weightClass: String?,
    @SerializedName("BirthDate") val birthDate: String?,
    @SerializedName("PhotoUrl") val photoUrl: String?
) {
    val fullName: String get() = "$firstName $lastName"
}

data class MmaEvent(
    @SerializedName("EventId") val id: Int,
    @SerializedName("Name") val name: String,
    @SerializedName("Day") val day: String?,
    @SerializedName("Status") val status: String?, // Scheduled, Final
    @SerializedName("Fights") val fights: List<MmaFight>?
)

data class MmaFight(
    @SerializedName("FightId") val id: Int,
    @SerializedName("Fighter1Id") val fighter1Id: Int?,
    @SerializedName("Fighter2Id") val fighter2Id: Int?,
    @SerializedName("Fighter1Name") val fighter1Name: String?,
    @SerializedName("Fighter2Name") val fighter2Name: String?,
    @SerializedName("Status") val status: String?,
    @SerializedName("WeightClass") val weightClass: String?,
    @SerializedName("Rounds") val rounds: Int?
)

/**
 * Modelos de UI para Lutas e Replays (Preenchidos via Xtream/TMDB)
 */
data class FightCard(
    val id: String,
    val fighter1: String,
    val fighter2: String,
    val flag1: String,
    val flag2: String,
    val date: String,
    val imageUrl: String,
    val streamUrl: String? = null,
    val categoryId: String? = null
)

data class FightReplay(
    val id: String,
    val result: String,
    val round: String,
    val time: String,
    val imageUrl: String,
    val streamUrl: String? = null,
    val title: String = ""
)

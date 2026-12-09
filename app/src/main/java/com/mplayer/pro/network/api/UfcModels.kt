package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

/**
 * 🥊 MODELO DE LUTADOR (UFC API)
 */
data class UfcFighter(
    @SerializedName("_id") val id: String,
    val name: String,
    val nickname: String?,
    val wins: Int?,
    val losses: Int?,
    val draws: Int?,
    @SerializedName("weight_class") val weightClass: String?,
    val height: String?,
    val weight: String?,
    val reach: String?,
    val stance: String?,
    val age: Int?,
    val status: String?,
    @SerializedName("hometown") val homeTown: String?,
    @SerializedName("img_url") val imgUrl: String?
)

/**
 * 🥊 MODELO DE LUTA/EVENTO (UFC API)
 */
data class UfcFight(
    @SerializedName("_id") val id: String,
    val event: String,
    val date: String,
    val location: String?,
    val fighter1: String,
    val fighter2: String,
    val win: String?,
    val lose: String?,
    @SerializedName("weight_class") val weightClass: String?,
    val method: String?,
    @SerializedName("endWith") val endWith: String?, // decision, ko, sub
    @SerializedName("roundd") val round: String?,
    val time: String?
)

/**
 * 📦 RESPOSTA DE LISTAGEM DE LUTADORES
 */
data class UfcFightersResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("count") val count: Int,
    @SerializedName("fighters") val fighters: List<UfcFighter>
)

/**
 * 📦 RESPOSTA DE LISTAGEM DE LUTAS
 */
data class UfcFightsResponse(
    @SerializedName("success") val success: Boolean,
    @SerializedName("count") val count: Int,
    @SerializedName("fights") val fights: List<UfcFight>
)

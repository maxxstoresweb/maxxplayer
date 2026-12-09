package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

data class OctagonFighterDetail(
    @SerializedName("category") val category: String? = null,
    @SerializedName("draws") val draws: String? = null,
    @SerializedName("imgUrl") val imgUrl: String? = null,
    @SerializedName("losses") val losses: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("nickname") val nickname: String? = null,
    @SerializedName("wins") val wins: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("height") val height: String? = null,
    @SerializedName("weight") val weight: String? = null,
    @SerializedName("age") val age: String? = null
)

data class OctagonDivision(
    @SerializedName("id") val id: String,
    @SerializedName("categoryName") val categoryName: String,
    @SerializedName("champion") val champion: OctagonChampion?,
    @SerializedName("fighters") val fighters: List<OctagonFighterSummary>?
)

data class OctagonChampion(
    @SerializedName("id") val id: String,
    @SerializedName("championName") val championName: String
)

data class OctagonFighterSummary(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String
)

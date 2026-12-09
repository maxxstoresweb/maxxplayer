package com.mplayer.pro.network.api

import com.google.gson.annotations.SerializedName

data class MeteoblueResponse(
    @SerializedName("metadata") val metadata: MeteoblueMetadata?,
    @SerializedName("data_current") val current: MeteoblueCurrent?,
    @SerializedName("data_1h") val forecast1h: MeteoblueForecast1h?
)

data class MeteoblueMetadata(
    val name: String?,
    val latitude: Double?,
    val longitude: Double?,
    val height: Int?,
    val timezone_abbreviation: String?
)

data class MeteoblueCurrent(
    val temperature: List<Double>?,
    val humidity: List<Int>?,
    val windspeed: List<Double>?,
    val pictocode: List<Int>?,
    val isdaylight: List<Int>?,
    val time: List<String>?
)

data class MeteoblueForecast1h(
    val time: List<String>?,
    val temperature: List<Double>?,
    val pictocode: List<Int>?
)

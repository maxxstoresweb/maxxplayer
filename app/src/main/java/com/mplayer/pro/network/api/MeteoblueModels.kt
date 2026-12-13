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
    @SerializedName("timezone_abbrevation") val timezoneAbbreviation: String?
)

/**
 * Contrato real do pacote `basic-1h_current` da Meteoblue:
 * `data_current` retorna valores escalares (não listas).
 */
data class MeteoblueCurrent(
    val time: String?,
    val temperature: Double?,
    val windspeed: Double?,
    val pictocode: Int?,
    @SerializedName("pictocode_detailed") val pictocodeDetailed: Int?,
    val isdaylight: Int?,
    val isobserveddata: Int?
)

/**
 * Previsão horária real do pacote `basic-1h_current`:
 * inclui temperatura, sensação térmica, umidade relativa, vento (m/s),
 * fração de neve e probabilidade de precipitação.
 */
data class MeteoblueForecast1h(
    val time: List<String>?,
    val temperature: List<Double>?,
    val felttemperature: List<Double>?,
    val relativehumidity: List<Int>?,
    val windspeed: List<Double>?,
    val pictocode: List<Int>?,
    val isdaylight: List<Int>?,
    val snowfraction: List<Double>?,
    @SerializedName("precipitation_probability") val precipitationProbability: List<Int>?
)

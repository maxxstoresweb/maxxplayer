package com.mplayer.pro.network.api

import retrofit2.http.GET
import retrofit2.http.Query

interface MeteoblueApiService {
    @GET("basic-1h_current")
    suspend fun getWeatherData(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("apikey") apiKey: String,
        @Query("asjson") asJson: Boolean = true,
        @Query("format") format: String = "json"
    ): MeteoblueResponse
}

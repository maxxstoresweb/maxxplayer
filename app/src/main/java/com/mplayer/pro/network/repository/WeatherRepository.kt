package com.mplayer.pro.network.repository

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.network.api.MeteoblueResponse
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class WeatherRepository {
    private val api = RetrofitClient.meteoblueApi
    
    // São Paulo como padrão inicial. TODO: Pegar do IP ou GPS.
    suspend fun getWeatherData(lat: Double = -23.55, lon: Double = -46.63): Result<MeteoblueResponse> = withContext(Dispatchers.IO) {
        try {
            val response = api.getWeatherData(lat, lon, NetworkConstants.METEOBLUE_API_KEY)
            Result.success(response)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

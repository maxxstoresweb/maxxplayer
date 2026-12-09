package com.mplayer.pro.network.repository

import com.mplayer.pro.network.api.MaxxApiService
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MaxxRepository {
    private val api: MaxxApiService = RetrofitClient.maxxApi

    suspend fun getAggregatedChannels(): List<Any> = withContext(Dispatchers.IO) {
        try {
            api.getAggregatedChannels()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getAggregatedVod(): List<Any> = withContext(Dispatchers.IO) {
        try {
            api.getAggregatedVod()
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getLiveMatches(): List<com.mplayer.pro.network.api.SportMatch> = withContext(Dispatchers.IO) {
        try {
            RetrofitClient.sportsApi.getLiveMatches()
        } catch (e: Exception) {
            emptyList()
        }
    }
}

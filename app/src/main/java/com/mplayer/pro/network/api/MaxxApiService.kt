package com.mplayer.pro.network.api

import retrofit2.http.GET
import retrofit2.http.Header

interface MaxxApiService {
    @GET("aggr/channels")
    suspend fun getAggregatedChannels(): List<Any>
    
    @GET("aggr/vod")
    suspend fun getAggregatedVod(): List<Any>
}

interface SportsApiService {
    @GET("matches/live")
    suspend fun getLiveMatches(): List<SportMatch>
}

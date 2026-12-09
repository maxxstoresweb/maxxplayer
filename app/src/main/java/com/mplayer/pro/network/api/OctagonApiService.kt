package com.mplayer.pro.network.api

import retrofit2.http.GET
import retrofit2.http.Path

interface OctagonApiService {
    @GET("fighters")
    suspend fun getFighters(): Map<String, OctagonFighterDetail>

    @GET("rankings")
    suspend fun getRankings(): List<OctagonDivision>
    
    @GET("fighter/{id}")
    suspend fun getFighterById(@Path("id") id: String): OctagonFighterDetail
}

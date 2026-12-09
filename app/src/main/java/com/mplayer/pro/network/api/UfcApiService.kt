package com.mplayer.pro.network.api

import retrofit2.http.*

/**
 * 📡 SERVIÇO RETROFIT - UFC API (Vercel)
 * Conforme documentação: https://documenter.getpostman.com/view/26964445/2s9Y5TyPx6
 */
interface UfcApiService {

    // --- LUTADORES ---

    @GET("fighters")
    suspend fun getFighters(
        @Query("page") page: Int = 1,
        @Query("limit") limit: Int = 20,
        @Query("name") name: String? = null
    ): UfcFightersResponse

    @GET("fighters/{id}")
    suspend fun getFighterById(
        @Path("id") id: String
    ): UfcFighter

    // --- LUTAS / EVENTOS ---

    @GET("fights")
    suspend fun getFights(
        @Query("name") fighterName: String? = null,
        @Query("win") win: Boolean? = null,
        @Query("lose") lose: Boolean? = null
    ): UfcFightsResponse

    @GET("fights/{id}")
    suspend fun getFightById(
        @Path("id") id: String
    ): UfcFight

    // --- RELAÇÕES ---

    @GET("fighter-fight/{fighterId}")
    suspend fun getFightsByFighter(
        @Path("fighterId") fighterId: String
    ): UfcFightsResponse
}

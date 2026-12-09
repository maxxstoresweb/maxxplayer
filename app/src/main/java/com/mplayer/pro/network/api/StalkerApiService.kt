package com.mplayer.pro.network.api

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

interface StalkerApiService {
    @GET("portal.php")
    suspend fun handshake(
        @Query("type") type: String = "stb",
        @Query("action") action: String = "handshake",
        @Header("User-Agent") agent: String = "Mozilla/5.0 (QtEmbedded; U; Linux; C) AppleWebKit/533.3 (KHTML, like Gecko) MAG200 stbapp ver: 2 rev: 250 Safari/533.3",
        @Header("Cookie") mac: String // mac=XX%3AXX%3AXX%3AXX...
    ): StalkerResponse<HandshakeData>

    @GET("portal.php")
    suspend fun getProfile(
        @Query("type") type: String = "stb",
        @Query("action") action: String = "get_profile",
        @Header("Authorization") token: String,
        @Header("Cookie") mac: String
    ): StalkerResponse<ProfileData>

    @GET("portal.php")
    suspend fun getChannels(
        @Query("type") type: String = "itv",
        @Query("action") action: String = "get_all_channels",
        @Header("Authorization") token: String,
        @Header("Cookie") mac: String
    ): StalkerResponse<List<StalkerChannel>>
}

data class StalkerResponse<T>(
    val js: T
)

data class HandshakeData(
    val token: String
)

data class ProfileData(
    val sn: String,
    val fname: String?
)

data class StalkerChannel(
    val id: String,
    val name: String,
    val cmd: String,
    val logo: String?
)

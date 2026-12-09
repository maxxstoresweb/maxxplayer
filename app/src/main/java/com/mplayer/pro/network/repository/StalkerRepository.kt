package com.mplayer.pro.network.repository

import com.mplayer.pro.network.api.StalkerApiService
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class StalkerRepository {
    private var api: StalkerApiService? = null
    private var token: String? = null
    private var mac: String? = null
    private var portalUrl: String? = null

    fun initialize(url: String, macAddress: String) {
        portalUrl = if (url.endsWith("/")) url else "$url/"
        mac = macAddress
        api = RetrofitClient.createStalkerApi(portalUrl!!)
    }

    suspend fun login(): Result<String> = withContext(Dispatchers.IO) {
        try {
            val currentMac = mac ?: return@withContext Result.failure(Exception("MAC não configurado"))
            val cookie = "mac=${java.net.URLEncoder.encode(currentMac, "UTF-8")}"
            
            val response = api?.handshake(mac = cookie)
            val newToken = response?.js?.token
            if (newToken != null) {
                token = "Bearer $newToken"
                Result.success(newToken)
            } else {
                Result.failure(Exception("Falha no handshake do portal"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

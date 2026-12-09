package com.mplayer.pro.network.repository

import com.mplayer.pro.network.api.*
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OctagonRepository {
    private val octagonApi = RetrofitClient.octagonApi

    suspend fun getAllFighters(): Map<String, OctagonFighterDetail> = withContext(Dispatchers.IO) {
        try {
            octagonApi.getFighters()
        } catch (e: Exception) {
            android.util.Log.e("OctagonRepository", "Error fetching fighters map: ${e.message}")
            emptyMap()
        }
    }

    suspend fun getRankings(): List<OctagonDivision> = withContext(Dispatchers.IO) {
        try {
            octagonApi.getRankings()
        } catch (e: Exception) {
            android.util.Log.e("OctagonRepository", "Error fetching rankings: ${e.message}")
            emptyList()
        }
    }
}

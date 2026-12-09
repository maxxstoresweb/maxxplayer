package com.mplayer.pro.network.repository

import com.mplayer.pro.network.api.*
import com.mplayer.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class UfcRepository {
    private val ufcApi = RetrofitClient.ufcApi

    suspend fun getFighters(page: Int = 1, limit: Int = 20, name: String? = null): List<UfcFighter> = withContext(Dispatchers.IO) {
        try {
            val response = ufcApi.getFighters(page, limit, name)
            response.fighters
        } catch (e: Exception) {
            android.util.Log.e("UfcRepository", "Erro ao buscar lutadores: ${e.message}")
            emptyList()
        }
    }

    suspend fun getFights(fighterName: String? = null): List<UfcFight> = withContext(Dispatchers.IO) {
        try {
            val response = ufcApi.getFights(fighterName)
            response.fights
        } catch (e: Exception) {
            android.util.Log.e("UfcRepository", "Erro ao buscar lutas: ${e.message}")
            emptyList()
        }
    }

    suspend fun getFighterById(id: String): UfcFighter? = withContext(Dispatchers.IO) {
        try {
            ufcApi.getFighterById(id)
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getFightsByFighter(fighterId: String): List<UfcFight> = withContext(Dispatchers.IO) {
        try {
            val response = ufcApi.getFightsByFighter(fighterId)
            response.fights
        } catch (e: Exception) {
            android.util.Log.e("UfcRepository", "Erro ao buscar lutas do lutador: ${e.message}")
            emptyList()
        }
    }
}

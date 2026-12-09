package com.mplayer.pro.network.repository

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.network.api.TheSportsDbApiClient
import com.mplayer.pro.network.api.TheSportsDbModels.TheSportsDbResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * TheSportsDB Repository para fallback de logos de times.
 * 
 * IMPORTANTE: NÃO embutir chave sensível no APK.
 * A consulta deve passar pelo backend DEV oficial.
 * 
 * Fluxo preferido (documentado):
 * APK → backend DEV → TheSportsDB → validação → Cloudinary/biblioteca → URL final para APK
 * 
 * Esta implementação é um fallback documentado caso o backend não esteja disponível.
 * A produção DEVE usar o proxy do backend.
 */
class TheSportsDbRepository {
    
    private val client = TheSportsDbApiClient()
    
    /**
     * Busca time por nome no TheSportsDB.
     * 
     * ATENÇÃO: Esta chamada direta é apenas para desenvolvimento/teste.
     * Em produção, deve usar o proxy do backend DEV oficial.
     */
    suspend fun searchTeamByName(teamName: String): TheSportsDbResult? = withContext(Dispatchers.IO) {
        try {
            client.searchTeamByName(teamName)
        } catch (e: Exception) {
            null
        }
    }
}
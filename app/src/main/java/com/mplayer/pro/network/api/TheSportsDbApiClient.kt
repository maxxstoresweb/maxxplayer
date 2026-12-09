package com.mplayer.pro.network.api

import com.mplayer.pro.core.constants.NetworkConstants
import com.mplayer.pro.network.api.TheSportsDbModels.TheSportsDbResult
import com.mplayer.pro.network.api.TheSportsDbModels.SearchTeamsResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * TheSportsDB Client para fallback de logos de times.
 *
 * IMPORTANTE: NÃO embutir chave sensível no APK.
 * A consulta deve passar pelo backend DEV oficial.
 *
 * Fluxo preferido:
 * APK → backend DEV → TheSportsDB → validação → Cloudinary/biblioteca → URL final para APK
 */
interface TheSportsDbApiService {
    @GET("searchteams.php")
    suspend fun searchTeams(
        @Query("t") teamName: String,
        @Query("key") apiKey: String = NetworkConstants.THESPORTSDB_API_KEY
    ): SearchTeamsResponse
}

/**
 * Cliente para TheSportsDB via Retrofit.
 */
class TheSportsDbApiClient {
    private val api: TheSportsDbApiService = Retrofit.Builder()
        .baseUrl(NetworkConstants.THESPORTSDB_BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(TheSportsDbApiService::class.java)

    /**
     * Busca time por nome no TheSportsDB.
     * Apenas para fallback quando football-data.org não tem o logo.
     */
    suspend fun searchTeamByName(teamName: String): TheSportsDbResult? = withContext(Dispatchers.IO) {
        try {
            val response = api.searchTeams(teamName)
            val teams = response.teams ?: emptyList()
            val soccerTeams = teams.filter { it.strSport?.lowercase() == "soccer" }

            if (soccerTeams.isEmpty()) return@withContext null

            // Normalização simples para matching
            val queryNormalized = java.text.Normalizer.normalize(teamName, java.text.Normalizer.Form.NFD)
            val normalizedQuery = queryNormalized
                .replace(Regex("[\\u0300-\\u036f]"), "")
                .toLowerCase()
                .replace(Regex("[^a-z0-9]+"), " ")
                .trim()
                .replace(Regex("\\s+"), " ")

            // Encontrar melhor match
            val bestMatch = soccerTeams
                .mapNotNull { team ->
                    val name = team.strTeam ?: ""
                    val alternate = team.strAlternate ?: ""
                    val nameNorm = java.text.Normalizer.normalize(name, java.text.Normalizer.Form.NFD)
                    val normalizedName = nameNorm
                        .replace(Regex("[\\u0300-\\u036f]"), "")
                        .toLowerCase()
                        .replace(Regex("[^a-z0-9]+"), " ")
                        .trim()

                    val altNorm = java.text.Normalizer.normalize(alternate, java.text.Normalizer.Form.NFD)
                    val normalizedAlternate = altNorm
                        .replace(Regex("[\\u0300-\\u036f]"), "")
                        .toLowerCase()
                        .replace(Regex("[^a-z0-9]+"), " ")
                        .trim()

                    var score = 0
                    val nameLower = name.lowercase()
                    val altLower = alternate.lowercase()
                    if (normalizedQuery == nameLower) score = 100
                    else if (normalizedQuery.length >= 5 && nameLower.contains(normalizedQuery as CharSequence)) score = 86
                    else if (normalizedQuery.length >= 5 && altLower.contains(normalizedQuery as CharSequence)) score = 86

                    if (score >= 70 && (team.strBadge?.isNotBlank() == true || team.strLogo?.isNotBlank() == true)) {
                        TheSportsDbResult(
                            teamId = team.idTeam?.toInt() ?: 0,
                            name = name,
                            shortName = alternate.takeIf { it.isNotBlank() } ?: name,
                            crestUrl = team.strBadge?.takeIf { it.isNotBlank() } ?: team.strLogo,
                            provider = "thesportsdb"
                        )
                    } else null
                }
                .filterNotNull()
                .maxByOrNull { 100 } // simplified scoring

            bestMatch
        } catch (e: Exception) {
            null
        }
    }
}
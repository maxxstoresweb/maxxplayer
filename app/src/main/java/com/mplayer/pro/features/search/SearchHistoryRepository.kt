package com.mplayer.pro.features.search

import com.mplayer.pro.database.entities.SearchHistoryEntity

/**
 * Repositório para histórico de buscas persistido por conta + perfil.
 */
interface SearchHistoryRepository {
    suspend fun getHistory(accountId: String, profileId: String): List<SearchHistoryItem>
    suspend fun addOrUpdate(accountId: String, profileId: String, query: String, platformId: String?)
    suspend fun remove(accountId: String, profileId: String, query: String)
    suspend fun clearAll(accountId: String, profileId: String)
}

data class SearchHistoryItem(
    val query: String,
    val timestamp: Long,
    val platformId: String?
)
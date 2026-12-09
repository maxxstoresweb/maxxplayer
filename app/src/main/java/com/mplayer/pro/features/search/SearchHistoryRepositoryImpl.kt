package com.mplayer.pro.features.search

import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.dao.SearchHistoryDao
import com.mplayer.pro.database.entities.SearchHistoryEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.kodein.di.DIAware
import org.kodein.di.instance

class SearchHistoryRepositoryImpl : SearchHistoryRepository, DIAware {
    override val di by lazy { (com.mplayer.pro.MaxxApplication.instance).di }

    private val db: AppDatabase by instance()
    private val dao: SearchHistoryDao = db.searchHistoryDao()

    override suspend fun getHistory(accountId: String, profileId: String): List<SearchHistoryItem> = withContext(Dispatchers.IO) {
        dao.getHistoryByProfile(profileId).map { entity ->
            SearchHistoryItem(
                query = entity.query,
                timestamp = entity.timestamp,
                platformId = entity.platformId
            )
        }
    }

    override suspend fun addOrUpdate(accountId: String, profileId: String, query: String, platformId: String?) = withContext(Dispatchers.IO) {
        val entity = SearchHistoryEntity(
            accountId = accountId,
            profileId = profileId,
            query = query,
            timestamp = System.currentTimeMillis(),
            platformId = platformId
        )
        dao.insert(entity)
    }

    override suspend fun remove(accountId: String, profileId: String, query: String): Unit = withContext(Dispatchers.IO) {
        dao.removeByQuery(accountId, profileId, query)
    }

    override suspend fun clearAll(accountId: String, profileId: String): Unit = withContext(Dispatchers.IO) {
        dao.clearAll(accountId, profileId)
    }
}
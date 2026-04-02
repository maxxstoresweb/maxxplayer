package com.tvmaxx.pro.network.repository

import com.tvmaxx.pro.database.dao.HistoryDao
import com.tvmaxx.pro.database.entities.HistoryEntity
import kotlinx.coroutines.flow.Flow

class HistoryRepository(private val historyDao: HistoryDao) {
    val allHistory: Flow<List<HistoryEntity>> = historyDao.getAllHistory()

    suspend fun saveProgress(entity: HistoryEntity) {
        historyDao.upsertHistory(entity.copy(lastPlayed = System.currentTimeMillis()))
    }

    suspend fun getHistoryById(id: String) = historyDao.getHistoryById(id)
    
    suspend fun deleteHistoryById(id: String) = historyDao.deleteById(id)
}

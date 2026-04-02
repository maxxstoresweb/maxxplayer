package com.tvmaxx.pro.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.tvmaxx.pro.database.dao.CategoryDao
import com.tvmaxx.pro.database.dao.ErrorReportDao
import com.tvmaxx.pro.database.dao.HistoryDao
import com.tvmaxx.pro.database.dao.PerformanceReportDao
import com.tvmaxx.pro.database.dao.TmdbDao
import com.tvmaxx.pro.database.dao.VodDao
import com.tvmaxx.pro.database.entities.CategoryEntity
import com.tvmaxx.pro.database.entities.ErrorReportEntity
import com.tvmaxx.pro.database.entities.HistoryEntity
import com.tvmaxx.pro.database.entities.PerformanceReportEntity
import com.tvmaxx.pro.database.entities.TmdbTrendingEntity
import com.tvmaxx.pro.database.entities.VodEntity
import com.tvmaxx.pro.database.entities.ProfileEntity
import com.tvmaxx.pro.database.entities.PlatformCacheEntity
import com.tvmaxx.pro.database.dao.ProfileDao
import com.tvmaxx.pro.database.dao.PlatformCacheDao

@Database(
    entities = [
        HistoryEntity::class, 
        CategoryEntity::class, 
        VodEntity::class, 
        TmdbTrendingEntity::class,
        ErrorReportEntity::class,
        PerformanceReportEntity::class,
        ProfileEntity::class,
        PlatformCacheEntity::class,
        com.tvmaxx.pro.database.entities.TmdbCacheEntity::class
    ],
    version = 8,  // ✅ Incrementado de 7 para 8
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao
    abstract fun categoryDao(): CategoryDao
    abstract fun vodDao(): VodDao
    abstract fun tmdbDao(): TmdbDao
    abstract fun errorReportDao(): ErrorReportDao
    abstract fun performanceReportDao(): PerformanceReportDao
    abstract fun profileDao(): ProfileDao
    abstract fun platformCacheDao(): PlatformCacheDao
    abstract fun tmdbCacheDao(): com.tvmaxx.pro.database.dao.TmdbCacheDao
}

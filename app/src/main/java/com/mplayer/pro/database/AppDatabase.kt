package com.mplayer.pro.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.mplayer.pro.database.dao.CategoryDao
import com.mplayer.pro.database.dao.ErrorReportDao
import com.mplayer.pro.database.dao.FavoritesDao
import com.mplayer.pro.database.dao.HistoryDao
import com.mplayer.pro.database.dao.PerformanceReportDao
import com.mplayer.pro.database.dao.PlatformCacheDao
import com.mplayer.pro.database.dao.ProfileDao
import com.mplayer.pro.database.dao.TmdbCacheDao
import com.mplayer.pro.database.dao.TmdbDao
import com.mplayer.pro.database.dao.VodDao
import com.mplayer.pro.database.entities.CategoryEntity
import com.mplayer.pro.database.entities.ContentSourceEntity
import com.mplayer.pro.database.entities.ContentWorkEntity
import com.mplayer.pro.database.entities.DownloadEntity
import com.mplayer.pro.database.entities.ErrorReportEntity
import com.mplayer.pro.database.entities.FavoritesEntity
import com.mplayer.pro.database.entities.HistoryEntity
import com.mplayer.pro.database.entities.PerformanceReportEntity
import com.mplayer.pro.database.entities.PlatformCacheEntity
import com.mplayer.pro.database.entities.ProfileEntity
import com.mplayer.pro.database.entities.TmdbCacheEntity
import com.mplayer.pro.database.entities.TmdbTrendingEntity
import com.mplayer.pro.database.entities.TeamLogoEntity
import com.mplayer.pro.database.entities.UserListEntity
import com.mplayer.pro.database.entities.UserListItemEntity
import com.mplayer.pro.database.entities.VodEntity
import com.mplayer.pro.database.entities.ServerEntity
import com.mplayer.pro.database.entities.SearchHistoryEntity

@Database(
    entities = [
        HistoryEntity::class,
                com.mplayer.pro.database.entities.TitleAliasEntity::class,
                CategoryEntity::class,
                VodEntity::class,
                TmdbTrendingEntity::class,
                ErrorReportEntity::class,
                PerformanceReportEntity::class,
                ProfileEntity::class,
                PlatformCacheEntity::class,
                TmdbCacheEntity::class,
                FavoritesEntity::class,
                UserListEntity::class,
                UserListItemEntity::class,
                DownloadEntity::class,
                ServerEntity::class,
                ContentWorkEntity::class,
                ContentSourceEntity::class,
                TeamLogoEntity::class,
                SearchHistoryEntity::class
            ],
            version = 20,
    exportSchema = true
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
    abstract fun tmdbCacheDao(): TmdbCacheDao
    abstract fun favoritesDao(): FavoritesDao
    abstract fun userListDao(): com.mplayer.pro.database.dao.UserListDao
    abstract fun downloadDao(): com.mplayer.pro.database.dao.DownloadDao
    abstract fun serverDao(): com.mplayer.pro.database.dao.ServerDao
    abstract fun contentWorkDao(): com.mplayer.pro.database.dao.ContentWorkDao
    abstract fun titleAliasDao(): com.mplayer.pro.database.dao.TitleAliasDao
    abstract fun contentSourceDao(): com.mplayer.pro.database.dao.ContentSourceDao
    abstract fun teamLogoDao(): com.mplayer.pro.database.dao.TeamLogoDao
        abstract fun searchHistoryDao(): com.mplayer.pro.database.dao.SearchHistoryDao
    }
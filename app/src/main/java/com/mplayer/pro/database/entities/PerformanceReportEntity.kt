package com.mplayer.pro.database.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for storing performance reports locally.
 */
@Entity(tableName = "performance_reports")
data class PerformanceReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    @ColumnInfo(name = "events_json")
    val eventsJson: String, // Serialized List<PerformanceEvent>
    
    @ColumnInfo(name = "session_stats_json")
    val sessionStatsJson: String, // Serialized SessionStatistics
    
    @ColumnInfo(name = "modelo")
    val modelo: String,
    
    @ColumnInfo(name = "app_version")
    val appVersion: String,
    
    @ColumnInfo(name = "device_id")
    val deviceId: Int?,
    
    @ColumnInfo(name = "timestamp")
    val timestamp: Long,
    
    @ColumnInfo(name = "session_duration_ms")
    val sessionDurationMs: Long,
    
    @ColumnInfo(name = "synced")
    val synced: Boolean = false,
    
    @ColumnInfo(name = "retry_count")
    val retryCount: Int = 0
)

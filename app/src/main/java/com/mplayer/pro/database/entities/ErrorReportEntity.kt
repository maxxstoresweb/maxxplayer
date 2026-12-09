package com.mplayer.pro.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverters
import com.mplayer.pro.database.converters.ErrorContextConverter

/**
 * Room entity for storing error reports locally.
 * Errors are persisted to ensure no data loss even if the app crashes or network is unavailable.
 */
@Entity(tableName = "error_reports")
@TypeConverters(ErrorContextConverter::class)
data class ErrorReportEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val severity: String,
    val type: String,
    val stackTrace: String,
    val modelo: String,
    val appVersion: String,
    val deviceId: Int?,
    val context: String, // JSON serialized ErrorContext
    val timestamp: Long,
    val synced: Boolean = false,
    val retryCount: Int = 0
)

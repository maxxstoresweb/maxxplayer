package com.mplayer.pro.network.api

import retrofit2.http.Body
import retrofit2.http.POST

interface BugReportApiService {
    @POST("bug_report.php")
    suspend fun sendReport(@Body report: BugReport): Unit
}

data class BugReport(
    val mac: String,
    val model: String,
    val androidVersion: String,
    val appVersion: String,
    val errorLog: String,
    val timestamp: Long = System.currentTimeMillis()
)

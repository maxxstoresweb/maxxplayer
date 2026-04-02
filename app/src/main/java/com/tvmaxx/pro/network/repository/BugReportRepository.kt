package com.tvmaxx.pro.network.repository

import android.os.Build
import com.tvmaxx.pro.core.constants.NetworkConstants
import com.tvmaxx.pro.network.api.BugReport
import com.tvmaxx.pro.network.api.BugReportApiService
import com.tvmaxx.pro.network.retrofit.RetrofitClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class BugReportRepository {
    private val api: BugReportApiService by lazy { 
        RetrofitClient.createBugReportApi("${NetworkConstants.BUG_REPORT_URL}/api/bug/")
    }

    suspend fun sendReport(mac: String, error: String) = withContext(Dispatchers.IO) {
        try {
            val report = BugReport(
                mac = mac,
                model = "${Build.MANUFACTURER} ${Build.MODEL}",
                androidVersion = Build.VERSION.RELEASE,
                appVersion = com.tvmaxx.pro.BuildConfig.VERSION_NAME,
                errorLog = error
            )
            api.sendReport(report)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

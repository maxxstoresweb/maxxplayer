package com.mplayer.pro.core.monitoring

import android.content.Context
import android.util.Log
import com.mplayer.pro.core.monitoring.models.ErrorSeverity
import com.mplayer.pro.core.monitoring.models.ErrorType
import kotlinx.coroutines.CoroutineExceptionHandler

/**
 * Creates a CoroutineExceptionHandler for capturing exceptions in coroutines.
 * 
 * This handler captures exceptions that occur in coroutines without crashing the app.
 * It saves errors asynchronously with ERROR severity and CRASH type.
 * 
 * Usage:
 * ```
 * val handler = createCoroutineExceptionHandler(context, errorQueue)
 * val scope = CoroutineScope(SupervisorJob() + handler)
 * ```
 * 
 * @param context Android context for collecting error information
 * @param errorQueue Queue for storing error reports
 * @return CoroutineExceptionHandler that captures and stores exceptions
 */
fun createCoroutineExceptionHandler(
    context: Context,
    errorQueue: ErrorReportQueue
): CoroutineExceptionHandler {
    return CoroutineExceptionHandler { coroutineContext, throwable ->
        try {
            Log.e(TAG, "Coroutine exception caught", throwable)
            
            // Build error report with ERROR severity and CRASH type
            val errorReport = ErrorReportBuilder(context)
                .setThrowable(throwable)
                .setSeverity(ErrorSeverity.ERROR)
                .setType(ErrorType.CRASH)
                .setCoroutineContext(coroutineContext.toString())
                .setContext(ErrorContextCollector.collect(context))
                .build()
            
            // Save asynchronously - app continues running
            errorQueue.enqueue(errorReport)
            
            Log.d(TAG, "Coroutine error report enqueued successfully")
        } catch (e: Exception) {
            // Silent failure - don't interfere with app execution
            Log.e(TAG, "Failed to capture coroutine exception", e)
        }
    }
}

private const val TAG = "CoroutineExceptionHandler"

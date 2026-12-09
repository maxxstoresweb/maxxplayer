package com.mplayer.pro.core.monitoring

import android.content.Context
import android.util.Log
import com.mplayer.pro.core.monitoring.models.ErrorSeverity
import com.mplayer.pro.core.monitoring.models.ErrorType

/**
 * Global exception handler that captures uncaught exceptions (fatal crashes).
 * 
 * This handler is registered as the default uncaught exception handler and will
 * capture all exceptions that would otherwise crash the app. It saves the error
 * synchronously to ensure it's persisted before the app terminates.
 * 
 * After saving the error, it delegates to the default handler to allow the app
 * to crash normally.
 */
class GlobalExceptionHandler(
    private val context: Context,
    private val errorQueue: ErrorReportQueue,
    private val screenshotCapturer: ScreenshotCapturer? = null
) : Thread.UncaughtExceptionHandler {
    
    private val defaultHandler: Thread.UncaughtExceptionHandler? = 
        Thread.getDefaultUncaughtExceptionHandler()
    
    /**
     * Called when an uncaught exception occurs.
     * 
     * This method:
     * 1. Captures the exception with CRITICAL severity and CRASH type
     * 2. Saves it synchronously to the error queue
     * 3. Delegates to the default handler to crash the app
     * 
     * @param thread The thread where the exception occurred
     * @param throwable The uncaught exception
     */
    override fun uncaughtException(thread: Thread, throwable: Throwable) {
        try {
            Log.e(TAG, "Uncaught exception in thread ${thread.name}", throwable)
            
            // Try to capture a screenshot synchronously
            val screenshot = screenshotCapturer?.captureBase64()
            
            // Build error report with CRITICAL severity and CRASH type
            val errorReport = ErrorReportBuilder(context)
                .setThrowable(throwable)
                .setSeverity(ErrorSeverity.CRITICAL)
                .setType(ErrorType.CRASH)
                .setThreadName(thread.name)
                .setContext(ErrorContextCollector.collect(context, screenshotBase64 = screenshot))
                .build()
            
            // Save synchronously - app is about to crash
            errorQueue.enqueueSync(errorReport)
            
            Log.d(TAG, "Error report saved successfully before crash")
        } catch (e: Exception) {
            // Silent failure - we can't do anything more
            // Don't log here as logging might fail too
            // The app will crash anyway
        } finally {
            // Always call the default handler to crash the app normally
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
    
    companion object {
        private const val TAG = "GlobalExceptionHandler"
    }
}

package com.mplayer.pro.core.monitoring

import android.content.Context
import android.util.Log
import com.mplayer.pro.core.monitoring.models.ErrorReport
import com.mplayer.pro.core.monitoring.models.ErrorSeverity
import com.mplayer.pro.core.monitoring.models.ErrorType
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.kodein.di.DI
import org.kodein.di.DIAware

/**
 * Singleton coordinator for the crash monitoring system.
 * 
 * This class is responsible for:
 * - Initializing all exception handlers (Global, Coroutine, Compose)
 * - Coordinating error capture and storage
 * - Providing a CoroutineExceptionHandler for use in ViewModels
 * - Providing a captureException() method for manual error reporting
 * 
 * Usage:
 * ```
 * // In Application.onCreate()
 * CrashMonitoringManager.getInstance(this, di).initialize()
 * 
 * // In ViewModels
 * val handler = CrashMonitoringManager.getInstance(context, di).getCoroutineExceptionHandler()
 * val scope = CoroutineScope(SupervisorJob() + handler)
 * 
 * // Manual error capture
 * CrashMonitoringManager.getInstance(context, di).captureException(
 *     throwable = exception,
 *     severity = ErrorSeverity.ERROR,
 *     type = ErrorType.API
 * )
 * ```
 */
class CrashMonitoringManager private constructor(
    private val context: Context,
    override val di: DI
) : DIAware {
    
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var globalHandler: GlobalExceptionHandler
    private lateinit var errorQueue: ErrorReportQueue
    private var isInitialized = false
    
    /**
     * Initialize the crash monitoring system.
     * 
     * This method:
     * 1. Creates the error queue for storing errors locally
     * 2. Registers the global exception handler for uncaught exceptions
     * 3. Sets up the system for capturing errors
     * 4. Schedules periodic sync with WorkManager
     * 
     * This method is safe to call multiple times - it will only initialize once.
     * If initialization fails, it logs the error but does not crash the app.
     */
    fun initialize() {
        if (isInitialized) {
            Log.w(TAG, "CrashMonitoringManager already initialized, skipping")
            return
        }
        
        try {
            Log.d(TAG, "Initializing CrashMonitoringManager...")
            
            // Initialize error queue
            errorQueue = ErrorReportQueue(context, di)
            Log.d(TAG, "ErrorReportQueue initialized")
            
            // Initialize and register ScreenshotCapturer
            var screenshotCapturer: ScreenshotCapturer? = null
            if (context.applicationContext is android.app.Application) {
                screenshotCapturer = ScreenshotCapturer()
                (context.applicationContext as android.app.Application).registerActivityLifecycleCallbacks(screenshotCapturer)
                Log.d(TAG, "ScreenshotCapturer registered")
            }
            
            // Register global exception handler
            globalHandler = GlobalExceptionHandler(context, errorQueue, screenshotCapturer)
            Thread.setDefaultUncaughtExceptionHandler(globalHandler)
            Log.d(TAG, "GlobalExceptionHandler registered")
            
            // Schedule periodic sync with WorkManager
            com.mplayer.pro.services.ErrorReportSyncWorker.schedulePeriodicSync(context)
            Log.d(TAG, "Periodic sync scheduled")
            
            isInitialized = true
            Log.i(TAG, "CrashMonitoringManager initialized successfully")
            
        } catch (e: Exception) {
            // Log error but don't crash the app
            Log.e(TAG, "Failed to initialize CrashMonitoringManager", e)
            // System continues without crash monitoring
        }
    }
    
    /**
     * Get a CoroutineExceptionHandler for use in ViewModels and coroutine scopes.
     * 
     * This handler will capture exceptions that occur in coroutines and save them
     * with ERROR severity and CRASH type.
     * 
     * @return CoroutineExceptionHandler that captures and stores exceptions
     */
    fun getCoroutineExceptionHandler(): CoroutineExceptionHandler {
        if (!isInitialized) {
            Log.w(TAG, "CrashMonitoringManager not initialized, creating handler anyway")
            errorQueue = ErrorReportQueue(context, di)
        }
        
        return createCoroutineExceptionHandler(context, errorQueue)
    }
    
    /**
     * Manually capture an exception with custom severity and type.
     * 
     * Use this method to report errors that you catch and handle in your code,
     * but still want to track in the monitoring system.
     * 
     * Example:
     * ```
     * try {
     *     // Some operation
     * } catch (e: Exception) {
     *     CrashMonitoringManager.getInstance(context, di).captureException(
     *         throwable = e,
     *         severity = ErrorSeverity.WARNING,
     *         type = ErrorType.API
     *     )
     *     // Handle the error gracefully
     * }
     * ```
     * 
     * @param throwable The exception to capture
     * @param severity The severity level (CRITICAL, ERROR, WARNING)
     * @param type The error type (CRASH, NAVIGATION, PLAYER, API, UI, NETWORK)
     * @param customContext Optional custom context information
     */
    fun captureException(
        throwable: Throwable,
        severity: ErrorSeverity = ErrorSeverity.ERROR,
        type: ErrorType = ErrorType.CRASH,
        customContext: Map<String, Any>? = null
    ) {
        try {
            if (!isInitialized) {
                Log.w(TAG, "CrashMonitoringManager not initialized, initializing now")
                errorQueue = ErrorReportQueue(context, di)
            }
            
            Log.d(TAG, "Capturing exception manually: ${throwable.message}")
            
            // Collect context (using unique name to avoid shadowing)
            val gatheredContext = ErrorContextCollector.collect(context)
            
            // Build error report
            val errorReport = ErrorReportBuilder(context)
                .setThrowable(throwable)
                .setSeverity(severity)
                .setType(type)
                .setContext(gatheredContext)
                .build()
            
            // Enqueue for storage and sync
            errorQueue.enqueue(errorReport)
            
            Log.d(TAG, "Exception captured successfully")
            
        } catch (e: Exception) {
            // Silent failure - don't interfere with app execution
            Log.e(TAG, "Failed to capture exception", e)
        }
    }
    
    companion object {
        private const val TAG = "CrashMonitoringManager"
        
        @Volatile
        private var instance: CrashMonitoringManager? = null
        
        /**
         * Get the singleton instance of CrashMonitoringManager.
         * 
         * This method is thread-safe and uses double-checked locking.
         * 
         * @param context Android context (will be converted to application context)
         * @param di Kodein DI instance
         * @return The singleton instance
         */
        fun getInstance(context: Context, di: DI): CrashMonitoringManager {
            return instance ?: synchronized(this) {
                instance ?: CrashMonitoringManager(
                    context.applicationContext,
                    di
                ).also { instance = it }
            }
        }
    }
}

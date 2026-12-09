package com.mplayer.pro.core.monitoring

import android.content.Context
import com.mplayer.pro.core.monitoring.models.ErrorContext
import com.mplayer.pro.core.monitoring.models.ErrorReport
import com.mplayer.pro.core.monitoring.models.ErrorSeverity
import com.mplayer.pro.core.monitoring.models.ErrorType
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Builder for creating ErrorReport instances.
 * Provides a fluent API for constructing error reports with all required information.
 */
class ErrorReportBuilder(private val context: Context) {
    
    private var throwable: Throwable? = null
    private var severity: ErrorSeverity? = null
    private var type: ErrorType? = null
    private var errorContext: ErrorContext? = null
    private var threadName: String? = null
    private var coroutineContext: String? = null
    private var deviceId: Int? = null
    
    /**
     * Set the throwable/exception that caused the error.
     */
    fun setThrowable(throwable: Throwable): ErrorReportBuilder {
        this.throwable = throwable
        return this
    }
    
    /**
     * Set the severity level of the error.
     */
    fun setSeverity(severity: ErrorSeverity): ErrorReportBuilder {
        this.severity = severity
        return this
    }
    
    /**
     * Set the type of error.
     */
    fun setType(type: ErrorType): ErrorReportBuilder {
        this.type = type
        return this
    }
    
    /**
     * Set the error context with system information.
     */
    fun setContext(context: ErrorContext): ErrorReportBuilder {
        this.errorContext = context
        return this
    }
    
    /**
     * Set the thread name where the error occurred.
     */
    fun setThreadName(threadName: String): ErrorReportBuilder {
        this.threadName = threadName
        return this
    }
    
    /**
     * Set the coroutine context information.
     */
    fun setCoroutineContext(coroutineContext: String): ErrorReportBuilder {
        this.coroutineContext = coroutineContext
        return this
    }
    
    /**
     * Set the device ID from shared preferences or API.
     */
    fun setDeviceId(deviceId: Int?): ErrorReportBuilder {
        this.deviceId = deviceId
        return this
    }
    
    /**
     * Build the ErrorReport instance.
     * Validates that all required fields are set.
     * 
     * @throws IllegalStateException if required fields are missing
     * @return Complete ErrorReport ready to be stored
     */
    fun build(): ErrorReport {
        // Validate required fields
        requireNotNull(throwable) { "Throwable must be set" }
        requireNotNull(severity) { "Severity must be set" }
        requireNotNull(type) { "Type must be set" }
        
        // Get stack trace from throwable
        val stackTrace = getStackTraceString(throwable!!)
        
        // Truncate stack trace to 5000 characters to avoid excessive storage
        val truncatedStackTrace = if (stackTrace.length > MAX_STACK_TRACE_LENGTH) {
            stackTrace.substring(0, MAX_STACK_TRACE_LENGTH) + "\n... [truncated]"
        } else {
            stackTrace
        }
        
        // Use provided context or collect new one
        val finalContext = errorContext ?: ErrorContextCollector.collect(context)
        
        // Update context with thread and coroutine info if provided
        val updatedContext = finalContext.copy(
            threadName = threadName ?: finalContext.threadName,
            coroutineContext = coroutineContext ?: finalContext.coroutineContext
        )
        
        return ErrorReport(
            severity = severity!!,
            type = type!!,
            stackTrace = truncatedStackTrace,
            modelo = ErrorContextCollector.getDeviceModel(),
            appVersion = ErrorContextCollector.getAppVersion(context),
            deviceId = deviceId,
            context = updatedContext,
            timestamp = System.currentTimeMillis(),
            synced = false,
            retryCount = 0
        )
    }
    
    /**
     * Convert throwable to stack trace string.
     */
    private fun getStackTraceString(throwable: Throwable): String {
        val stringWriter = StringWriter()
        val printWriter = PrintWriter(stringWriter)
        throwable.printStackTrace(printWriter)
        return stringWriter.toString()
    }
    
    companion object {
        private const val MAX_STACK_TRACE_LENGTH = 5000
    }
}

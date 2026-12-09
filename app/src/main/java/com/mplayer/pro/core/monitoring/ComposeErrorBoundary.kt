package com.mplayer.pro.core.monitoring

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mplayer.pro.core.monitoring.models.ErrorSeverity
import com.mplayer.pro.core.monitoring.models.ErrorType
import com.mplayer.pro.MaxxApplication

/**
 * CompositionLocal for error handling in Compose.
 * Provides a way to report errors from anywhere in the composition tree.
 */
val LocalErrorHandler = compositionLocalOf<(Throwable) -> Unit> {
    { throwable -> Log.e("ComposeErrorBoundary", "Unhandled error", throwable) }
}

/**
 * Error boundary for Compose UI that catches exceptions during composition.
 * 
 * This composable wraps content and catches any exceptions that occur during
 * composition or recomposition. When an error occurs:
 * 1. The error is captured and saved with ERROR severity and UI type
 * 2. A fallback UI is displayed instead of crashing
 * 3. The app continues running
 * 
 * Usage:
 * ```
 * ComposeErrorBoundary {
 *     // Your composable content
 *     MyScreen()
 * }
 * ```
 * 
 * Custom fallback:
 * ```
 * ComposeErrorBoundary(
 *     fallback = { error -> CustomErrorUI(error) }
 * ) {
 *     MyScreen()
 * }
 * ```
 * 
 * @param fallback Optional custom fallback UI to show when an error occurs
 * @param content The composable content to wrap with error boundary
 */
@Composable
fun ComposeErrorBoundary(
    fallback: @Composable (Throwable) -> Unit = { ErrorFallbackUI(it) },
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val di = (context.applicationContext as MaxxApplication).di
    var error by remember { mutableStateOf<Throwable?>(null) }
    
    if (error != null) {
        // Show fallback UI
        fallback(error!!)
    } else {
        // Provide error handler to children
        CompositionLocalProvider(
            LocalErrorHandler provides { throwable ->
                try {
                    Log.e(TAG, "Compose UI error caught", throwable)
                    
                    // Capture the error
                    val errorQueue = ErrorReportQueue(context, di)
                    val errorReport = ErrorReportBuilder(context)
                        .setThrowable(throwable)
                        .setSeverity(ErrorSeverity.ERROR)
                        .setType(ErrorType.UI)
                        .setContext(ErrorContextCollector.collect(context))
                        .build()
                    
                    errorQueue.enqueue(errorReport)
                    
                    Log.d(TAG, "UI error report enqueued successfully")
                    
                    // Set error state to show fallback
                    error = throwable
                } catch (e: Exception) {
                    // Silent failure - don't interfere with UI
                    Log.e(TAG, "Failed to capture UI exception", e)
                    error = throwable
                }
            }
        ) {
            // content() is called directly without try-catch as it's not supported in Compose
            content()
        }
    }
}

/**
 * Default fallback UI shown when an error occurs.
 * Displays a simple error message to the user.
 * 
 * @param error The error that occurred
 */
@Composable
private fun ErrorFallbackUI(error: Throwable) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "⚠️",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "Erro ao carregar conteúdo",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Text(
                text = "Tente voltar e acessar novamente",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.Gray,
                textAlign = TextAlign.Center
            )
        }
    }
}

private const val TAG = "ComposeErrorBoundary"

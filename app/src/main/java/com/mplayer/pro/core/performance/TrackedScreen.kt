package com.mplayer.pro.core.performance

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * Composable wrapper para rastrear tempos de carregamento de tela.
 * Versão simplificada sem dependência de DI na Activity.
 */
@Composable
fun TrackedScreen(
    screenName: String,
    content: @Composable () -> Unit
) {
    // Performance tracking simplificado - apenas log por enquanto
    DisposableEffect(screenName) {
        android.util.Log.d("TrackedScreen", "Screen started: $screenName")
        onDispose {
            android.util.Log.d("TrackedScreen", "Screen disposed: $screenName")
        }
    }
    content()
}

package com.mplayer.pro.core.constants

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import kotlin.math.min

/**
 * COMPOSITION_LOCAL_CHOICE = staticCompositionLocalOf
 * JUSTIFICATIVA = valor esperado como estavel em Android TV; mudanca de viewport/configuration e rara; adequado para um provider global de metricas pouco mutavel.
 * PERFORMANCE_GAIN = NAO MEDIDO
 */

data class ScreenMetrics(
    val scale: Float
)

@Composable
fun rememberScreenMetrics(): ScreenMetrics {
    val configuration = LocalConfiguration.current
    val widthDp = configuration.screenWidthDp.toFloat()
    val heightDp = configuration.screenHeightDp.toFloat()
    
    // Contrato XPLUS: viewport 1280x720dp resultara em scale = 1.00
    val scale = min(
        widthDp / 1280f,
        heightDp / 720f
    )
    
    return remember(scale) {
        ScreenMetrics(scale = scale)
    }
}

package com.mplayer.pro.core.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import kotlin.math.min

enum class PocVariant {
    BASELINE,
    DENSITY_ONLY,
    CONFIG_ONLY,
    DENSITY_CONFIG
}

@Composable
fun CanonicalTvViewport(variant: PocVariant, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val displayMetrics = context.resources.displayMetrics
    val physicalWidthPx = displayMetrics.widthPixels
    val physicalHeightPx = displayMetrics.heightPixels

    val baseW = 1280f
    val baseH = 720f

    val scale = min(physicalWidthPx / baseW, physicalHeightPx / baseH)

    val currentDensity = LocalDensity.current
    val currentConfig = LocalConfiguration.current

    val newDensity = Density(density = scale, fontScale = currentDensity.fontScale)

    val logicalWidthDp = (physicalWidthPx / scale).toInt()
    val logicalHeightDp = (physicalHeightPx / scale).toInt()

    val newConfig = Configuration(currentConfig).apply {
        screenWidthDp = logicalWidthDp
        screenHeightDp = logicalHeightDp
    }

    val canonicalDimensions = createResponsiveDimensions(1.0f)
    
    // Provide isolated responsive dimensions so Type B doesn't scale on top
    CompositionLocalProvider(LocalResponsiveDimensions provides canonicalDimensions) {
        when (variant) {
            PocVariant.BASELINE -> {
                content()
            }
            PocVariant.DENSITY_ONLY -> {
                CompositionLocalProvider(LocalDensity provides newDensity) {
                    content()
                }
            }
            PocVariant.CONFIG_ONLY -> {
                CompositionLocalProvider(LocalConfiguration provides newConfig) {
                    content()
                }
            }
            PocVariant.DENSITY_CONFIG -> {
                CompositionLocalProvider(
                    LocalDensity provides newDensity,
                    LocalConfiguration provides newConfig
                ) {
                    content()
                }
            }
        }
    }
}

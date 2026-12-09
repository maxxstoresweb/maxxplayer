package com.mplayer.pro.core.components

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp

data class ScreenMetrics(
    val viewportWidthDp: Dp,
    val viewportHeightDp: Dp,
    val scaleMultiplier: Float
)

val LocalScreenMetrics = staticCompositionLocalOf<ScreenMetrics> {
    error("ScreenMetrics not provided")
}

package com.tvmaxx.pro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

import androidx.compose.ui.graphics.Color

@Composable
fun TVMaxxTheme(
    accentColor: Color = NeonMaxxOrange,
    content: @Composable () -> Unit
) {
    val colorScheme = darkColorScheme(
        primary = accentColor,
        secondary = SecondaryBackground,
        background = DarkBackground,
        surface = DarkBackground,
        onPrimary = White,
        onSecondary = White,
        onBackground = White,
        onSurface = White
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

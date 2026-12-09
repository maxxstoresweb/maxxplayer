package com.mplayer.pro.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.Devices
import com.mplayer.pro.features.homer.SplashScreenContent
import com.mplayer.pro.ui.theme.TVMaxxTheme

/**
 * SplashPreview — reativado (2026-08-13) após criação da SplashScreenContent fiel à WEB.
 * Renderiza a Splash sem navegação (mock) para validação de layout via Compose Preview.
 */
@Preview(
    name = "Splash Screen - TV 1080p",
    device = Devices.TV_1080p,
    showBackground = true
)
@Composable
fun SplashPreview() {
    TVMaxxTheme {
        SplashScreenContent(onNavigateToLogin = {})
    }
}

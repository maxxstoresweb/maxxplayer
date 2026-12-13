package com.mplayer.pro.features.weather

import androidx.compose.runtime.Composable

/**
 * Rota legada mantida apenas por compatibilidade de navegação:
 * o fluxo principal do MAXX Player abre diretamente `WeatherPopupDialog` sobre a tela atual.
 */
@Composable
fun WeatherScreen(
    onBack: () -> Unit
) {
    WeatherPopupDialog(onDismiss = onBack)
}

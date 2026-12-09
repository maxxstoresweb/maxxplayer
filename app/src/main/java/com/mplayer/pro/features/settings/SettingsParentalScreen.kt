package com.mplayer.pro.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mplayer.pro.ui.theme.TVMaxxTheme

/**
 * SettingsParentalScreen — STUB mínimo (placeholder).
 * Será substituído por implementação fiel à WEB MAXX PLAYER quando solicitado.
 */
@Composable
fun SettingsParentalScreen(onBack: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize()) {
        Text("SettingsParentalScreen", color = Color.Gray)
    }
}

@Preview(name = "SettingsParentalScreen — Stub", showBackground = true)
@Composable
fun SettingsParentalScreenPreviewStub() {
    TVMaxxTheme {
        SettingsParentalScreen()
    }
}

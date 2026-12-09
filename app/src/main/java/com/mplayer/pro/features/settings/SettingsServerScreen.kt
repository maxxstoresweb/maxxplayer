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
 * SettingsServerScreen — STUB mínimo (placeholder).
 * Será substituído por implementação fiel à WEB MAXX PLAYER quando solicitado.
 */
@Composable
fun SettingsServerScreen(onBack: () -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize()) {
        Text("SettingsServerScreen", color = Color.Gray)
    }
}

@Preview(name = "SettingsServerScreen — Stub", showBackground = true)
@Composable
fun SettingsServerScreenPreviewStub() {
    TVMaxxTheme {
        SettingsServerScreen()
    }
}

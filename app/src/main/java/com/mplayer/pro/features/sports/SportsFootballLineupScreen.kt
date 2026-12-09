package com.mplayer.pro.features.sports

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.mplayer.pro.ui.theme.TVMaxxTheme

/**
 * SportsFootballLineupScreen — STUB mínimo (placeholder).
 * Será substituído por implementação fiel à WEB MAXX PLAYER quando solicitado.
 */
@Composable
fun SportsFootballLineupScreen(onNavigate: (String) -> Unit = {}) {
    Box(modifier = Modifier.fillMaxSize()) {
        Text("SportsFootballLineupScreen", color = Color.Gray)
    }
}

@Preview(name = "SportsFootballLineupScreen — Stub", showBackground = true)
@Composable
fun SportsFootballLineupScreenPreviewStub() {
    TVMaxxTheme {
        SportsFootballLineupScreen()
    }
}

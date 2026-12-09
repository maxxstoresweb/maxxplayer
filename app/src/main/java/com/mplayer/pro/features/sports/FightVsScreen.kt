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
 * FightVsScreen — STUB mínimo (placeholder).
 */
@Composable
fun FightVsScreen(
    fighterA: String = "",
    fighterB: String = "",
    onBack: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize()) {
        Text("FightVsScreen", color = Color.Gray)
    }
}

@Preview(name = "FightVsScreen — Stub", showBackground = true)
@Composable
fun FightVsScreenPreviewStub() {
    TVMaxxTheme { FightVsScreen() }
}

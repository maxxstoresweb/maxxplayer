package com.mplayer.pro.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.mplayer.pro.ui.theme.DarkBackground
import com.mplayer.pro.ui.theme.TVMaxxTheme

/**
 * Wrapper para previews do Jetpack Compose.
 * Garante que o tema seja aplicado corretamente e que o fundo seja o padrão do app.
 */
@Composable
fun PreviewWrapper(content: @Composable () -> Unit) {
    TVMaxxTheme {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DarkBackground)
        ) {
            content()
        }
    }
}

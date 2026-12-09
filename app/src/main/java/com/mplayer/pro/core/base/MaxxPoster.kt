package com.mplayer.pro.core.base

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import com.mplayer.pro.core.constants.Dimens
import coil.compose.AsyncImage
import androidx.compose.ui.layout.ContentScale

import androidx.compose.runtime.remember

import com.mplayer.pro.components.MaxxImage

import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color

@Composable
fun MaxxPoster(
    modifier: Modifier = Modifier,
    imageUrl: String,
    platformLogo: String? = null, // ✅ Novo: Selo da plataforma (Netflix, HBO, etc)
    onFocus: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    MaxxCard(
        modifier = modifier,
        width = Dimens.PosterWidth,
        height = Dimens.PosterHeight,
        onClick = onClick,
        onFocus = onFocus ?: {}
    ) {
        // 1. Imagem do Poster
        MaxxImage(
            modelPath = imageUrl,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // 2. Selo da Plataforma (Canto Superior Direito - Estilo Next TV Premium)
        if (platformLogo != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.Black.copy(alpha = 0.4f)) // Fundo sutil para contraste
                    .padding(2.dp)
            ) {
                AsyncImage(
                    model = platformLogo,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}

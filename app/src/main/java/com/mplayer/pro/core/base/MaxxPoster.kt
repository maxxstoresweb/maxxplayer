package com.mplayer.pro.core.base

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import com.mplayer.pro.weather.AmbientSpriteSet
import com.mplayer.pro.weather.LocalAmbientFrostState
import com.mplayer.pro.weather.LocalAmbientPlan
import com.mplayer.pro.weather.LocalAmbientPulse
import com.mplayer.pro.weather.LocalAmbientSprites
import com.mplayer.pro.weather.LocalAmbientTimeState
import com.mplayer.pro.weather.ambientCardIdleDecoration
import com.mplayer.pro.weather.ambientPosterDecoration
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
    var isFocused by remember { mutableStateOf(false) }
    val ambientPlan = LocalAmbientPlan.current
    val ambientFocusAlpha by animateFloatAsState(
        targetValue = if (isFocused) 1f else 0f,
        animationSpec = tween(durationMillis = if (ambientPlan.frostBorderActive) 420 else 220),
        label = "basePosterAmbientFocus"
    )
    val ambientSprites = if (ambientFocusAlpha > 0.01f && ambientPlan.effectsActive) {
        LocalAmbientSprites.current
    } else {
        AmbientSpriteSet.EMPTY
    }
    val ambientPulse = LocalAmbientPulse.current
    val ambientTimeState = LocalAmbientTimeState.current
    val ambientFrostState = LocalAmbientFrostState.current

    MaxxCard(
        modifier = modifier
            .onFocusChanged { isFocused = it.hasFocus }
            .then(
                if (ambientFocusAlpha > 0.01f) {
                    Modifier.ambientPosterDecoration(
                        plan = ambientPlan,
                        isFocused = isFocused,
                        cornerRadiusDp = 12f,
                        focusProgress = ambientFocusAlpha,
                        sprites = ambientSprites,
                        pulse = ambientPulse,
                        timeState = ambientTimeState,
                        frostState = ambientFrostState
                    )
                } else if (ambientPlan.effectsActive) {
                    Modifier.ambientCardIdleDecoration(
                        plan = ambientPlan,
                        cornerRadiusDp = 12f,
                        timeState = ambientTimeState,
                        frostState = ambientFrostState
                    )
                } else {
                    Modifier
                }
            ),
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

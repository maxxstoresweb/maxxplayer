package com.mplayer.pro.features.homer.components

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.mplayer.pro.features.homer.HomePlatform
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.weather.AmbientSpriteSet
import com.mplayer.pro.weather.LocalAmbientFrostState
import com.mplayer.pro.weather.LocalAmbientPlan
import com.mplayer.pro.weather.LocalAmbientPulse
import com.mplayer.pro.weather.LocalAmbientSprites
import com.mplayer.pro.weather.LocalAmbientTimeState
import com.mplayer.pro.weather.ambientCardIdleDecoration
import com.mplayer.pro.weather.ambientPosterDecoration

private fun parseHexColorSafe(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        Color(android.graphics.Color.parseColor(hex.trim()))
    } catch (e: Exception) {
        fallback
    }
}

/** PlatformRow — fiel ao WEB (page.module.css .platformIcon). */
@Composable
fun PlatformRow(
    items: List<HomePlatform>,
    onPlatformClick: (String) -> Unit = {},
    onSectionFocus: () -> Unit = {},
    firstItemFocusRequester: FocusRequester? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null
) {
    val dc = LocalDynamicColors.current
    LazyRowFix(
        modifier = Modifier.padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        // Respiraço real nas pontas via contentPadding (fiel ao Web paddingLeft/Right 60px).
        // start 60dp alincha com o Web; end 90dp para o glow/foco do último card entrar inteiro.
        contentPadding = PaddingValues(start = 60.dp, end = 90.dp, top = 4.dp, bottom = 4.dp)
    ) {
        itemsIndexed(items) { index, plat ->
            var focused by remember { mutableStateOf(false) }
            val focusColor = parseHexColorSafe(plat.primaryColor, dc.focus)
            val cardColor = parseHexColorSafe(plat.bgColor, dc.secondary)
            val ambientPlan = LocalAmbientPlan.current
            val ambientFocusAlpha by animateFloatAsState(
                targetValue = if (focused) 1f else 0f,
                animationSpec = tween(durationMillis = if (ambientPlan.frostBorderActive) 420 else 220),
                label = "platformAmbientFocus"
            )
            val ambientSprites = if (ambientFocusAlpha > 0.01f && ambientPlan.effectsActive) {
                LocalAmbientSprites.current
            } else {
                AmbientSpriteSet.EMPTY
            }
            val ambientPulse = LocalAmbientPulse.current
            val ambientTimeState = LocalAmbientTimeState.current
            val ambientFrostState = LocalAmbientFrostState.current
            Box(
                modifier = Modifier
                    // O card focado escala 1.1x como no Web. Sem zIndex, o vizinho pode
                    // ser desenhado por cima e esconder a borda/glow do foco.
                    .zIndex(if (focused) 10f else 0f)
                    .then(
                        // Liga o foco explícito do TopNav ao primeiro card (foco robusto, sem depender só de moveFocus).
                        if (index == 0 && firstItemFocusRequester != null) {
                            Modifier.focusRequester(firstItemFocusRequester)
                        } else Modifier
                    )
                    .width(160.dp)
                    .height(90.dp)
                    // GLOW NEON colorido quando focado — fiel ao Web:
                    // .platformIcon:focus { box-shadow: 0 0 25px color-mix(--platform-focus-color 72%, transparent) }
                    // O glow forte é garantido pela camada dinâmica atrás (dentro do Box) e pelo
                    // Modifier.shadow colorido antes do clip — para não cortar o brilho.
                    .graphicsLayer {
                        scaleX = if (focused) 1.1f else 1f
                        scaleY = if (focused) 1.1f else 1f
                        shadowElevation = if (focused) 25f else 0f
                        ambientShadowColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent
                        spotShadowColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent
                    }
                    .shadow(
                        elevation = if (focused) 25.dp else 0.dp,
                        shape = RoundedCornerShape(12.dp),
                        ambientColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent,
                        spotColor = if (focused) focusColor.copy(alpha = 0.72f) else Color.Transparent
                    )
                    .then(
                        if (ambientFocusAlpha > 0.01f) {
                            Modifier.ambientPosterDecoration(
                                plan = ambientPlan,
                                isFocused = focused,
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
                    )
                    .clip(RoundedCornerShape(12.dp))
                    .border(
                        width = 2.dp,
                        color = if (focused) focusColor else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .background(cardColor)
                    .onFocusChanged {
                        val fst = it.isFocused
                        focused = fst
                        if (fst) {
                            SoundManager.play("focus")
                            // Qualquer card de plataforma focado atualiza a seção ativa (igual WEB).
                            onSectionFocus()
                        }
                    }
                    .onPreviewKeyEvent { event ->
                        if (event.nativeKeyEvent.action != KeyEvent.ACTION_DOWN) return@onPreviewKeyEvent false
                        when (event.nativeKeyEvent.keyCode) {
                            KeyEvent.KEYCODE_DPAD_LEFT -> index == 0
                            KeyEvent.KEYCODE_DPAD_RIGHT -> index == items.lastIndex
                            KeyEvent.KEYCODE_DPAD_UP -> onMoveUp?.invoke() ?: false
                            KeyEvent.KEYCODE_DPAD_DOWN -> onMoveDown?.invoke() ?: false
                            else -> false
                        }
                    }
                    .focusable()
                    .clickable {
                        SoundManager.play("select")
                        onPlatformClick(plat.id)
                    }
            ) {
                // Camada de glow dinâmico atrás da imagem do banner (sem clipar o brilho forte).
                if (focused) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(focusColor.copy(alpha = 0.14f))
                    )
                }
                if (!plat.banner.isNullOrBlank()) {
                    AsyncImage(
                        model = plat.banner,
                        contentDescription = plat.label,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}

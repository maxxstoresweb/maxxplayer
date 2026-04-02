package com.tvmaxx.pro.features.platform.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.platform.PlatformConfig
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.core.utils.SoundManager

/**
 * 🎬 PlatformBanner Premium — Fiel ao layout Netflix da imagem de referência
 *
 * Layout:
 *  - Backdrop FULL SCREEN (direita/centro)
 *  - Gradiente forte da ESQUERDA → Transparente (para legibilidade)
 *  - Gradiente vertical na PARTE INFERIOR (para fundir com a tela)
 *  - Conteúdo à ESQUERDA (40% da tela):
 *      - "TOP 1 NA NETFLIX" (tag pequena)
 *      - Logo do conteúdo OU Título grande
 *      - "NETFLIX ORIGINAL SERIE"
 *      - Descrição (3 linhas)
 *      - Botões ▶ Assistir | + Minha Lista
 */
@Composable
fun PlatformBanner(
    item: ContentItem?,
    config: PlatformConfig,
    platformName: String,
    platformLogo: String?,
    onPlay: () -> Unit = {},
    onAddList: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (item == null) return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.58f) // ~58% da altura da tela — como na referência
    ) {
        // ── LAYER 1: Backdrop Full Screen (Apenas se houver Backdrop HD de verdade) ──
        AsyncImage(
            model = item.backdropUrl,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterEnd // Imagem ancorada à direita
        )

        // ── LAYER 2: Gradiente Horizontal Forte (esq → transparente) ──
        // Garante legibilidade do texto à esquerda em qualquer imagem
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to config.backgroundColor,
                        0.35f to config.backgroundColor.copy(alpha = 0.92f),
                        0.55f to config.backgroundColor.copy(alpha = 0.7f),
                        0.75f to config.backgroundColor.copy(alpha = 0.3f),
                        1.0f to Color.Transparent
                    )
                )
        )

        // ── LAYER 3: Gradiente Vertical (topo/baixo→ backgroundColor para fundir) ──
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to config.backgroundColor.copy(alpha = 0.5f),
                        0.15f to Color.Transparent,
                        0.7f to Color.Transparent,
                        1.0f to config.backgroundColor
                    )
                )
        )

        // ── LAYER 4: Conteúdo à esquerda ──
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.48f) // Ocupa 48% da esquerda
                .padding(start = 60.dp, top = 24.dp, bottom = 32.dp)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.Center
        ) {

            // "TOP 1 NA NETFLIX"
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "TOP 1 NA",
                    color = White.copy(alpha = 0.9f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.5.sp
                )
                Text(
                    text = " ${platformName.uppercase()}",
                    color = config.primaryColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Logo do conteúdo (ex: Stranger Things logo) OU Título grande em texto
            if (item.logoUrl != null) {
                AsyncImage(
                    model = item.logoUrl,
                    contentDescription = item.title,
                    modifier = Modifier
                        .height(100.dp)
                        .fillMaxWidth(0.8f),
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.CenterStart
                )
            } else {
                Text(
                    text = item.title?.uppercase() ?: "TÍTULO",
                    color = White,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 44.sp,
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tag original
            Text(
                text = config.originalTag,
                color = config.primaryColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.5.sp,
                fontStyle = FontStyle.Normal
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Descrição — até 3 linhas
            Text(
                text = item.description ?: "Conteúdo exclusivo premium selecionado.",
                color = White.copy(alpha = 0.85f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                lineHeight = 21.sp,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(24.dp))

            // ── Botões ▶ Assistir | + Minha Lista ──
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PlatformButton(
                    text = "▶  Assistir",
                    backgroundColor = White,
                    textColor = Color.Black,
                    onClick = {
                        SoundManager.playClick()
                        onPlay()
                    }
                )
                PlatformButton(
                    text = "+  Minha Lista",
                    backgroundColor = Color.White.copy(alpha = 0.15f),
                    textColor = White,
                    borderColor = White.copy(alpha = 0.35f),
                    onClick = {
                        SoundManager.playClick()
                        onAddList()
                    }
                )
            }
        }
    }
}

/**
 * Botão do Banner — com foco D-Pad, som e scale animation
 */
@Composable
private fun PlatformButton(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    borderColor: Color = Color.Transparent,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.08f else 1.0f, label = "btn_scale")

    Box(
        modifier = Modifier
            .scale(scale)
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .then(
                if (borderColor != Color.Transparent)
                    Modifier.border(1.dp, borderColor, RoundedCornerShape(6.dp))
                else Modifier
            )
            .onFocusChanged {
                val wasFocused = isFocused
                isFocused = it.isFocused
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
            }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 28.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

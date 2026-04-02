package com.tvmaxx.pro.features.platform.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tvmaxx.pro.features.platform.PlatformConfig
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.core.utils.SoundManager

/**
 * 🏆 Seção "Destaques" — Números 1-10 gigantes vazados (Netflix Style)
 *
 * Fiel à imagem de referência MAXX TV:
 * - Números colossais (180sp) com Outline Stroke (Borda branca, miolo preto/transparente)
 * - Poster PORTRAIT (135x200) ancorado à DIREITA do card
 * - O poster fica SOBRE o número (overlapping)
 */
@Composable
fun PlatformRankedRow(
    title: String,
    items: List<ContentItem>,
    config: PlatformConfig,
    onItemClick: (ContentItem) -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    Column(modifier = modifier.padding(bottom = 24.dp)) {
        // Título da seção
        Text(
            text = title,
            color = White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 60.dp, bottom = 16.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(start = 60.dp, end = 60.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp) // Espaçamento normal, o overlap ocorre DENTRO do card
        ) {
            itemsIndexed(
                items = items.take(10),
                key = { idx, item -> "rank_${idx}_${item.id}" }
            ) { index, item ->
                RankedCard(
                    index = index + 1,
                    item = item,
                    config = config,
                    onClick = { onItemClick(item) }
                )
            }
        }
    }
}

@Composable
private fun RankedCard(
    index: Int,
    item: ContentItem,
    config: PlatformConfig,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f, label = "rank_scale")

    Column(
        modifier = Modifier
            .width(220.dp) // Card inteiro contendo Número (esq) + Poster (dir)
            .padding(bottom = 8.dp)
            .scale(scale)
            .onFocusChanged {
                val wasFocused = isFocused
                isFocused = it.isFocused
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
            }
            .focusable()
            .clickable {
                SoundManager.playClick()
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp) // Altura Portrait
        ) {
            // ── Número Gigante (Vazado com Borda Branca) ──
            // Text inferior: Borda (Stroke) Cinza claro / Branco transparente
            Text(
                text = "$index",
                color = Color.White.copy(alpha = 0.8f),
                fontSize = 180.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-12).sp,
                style = androidx.compose.ui.text.TextStyle(
                    drawStyle = androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 8f,
                        join = androidx.compose.ui.graphics.StrokeJoin.Round
                    )
                ),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-10).dp, y = 35.dp)
            )

            // Text superior: Miolo (Preto), criando o efeito "Vazado" que mostra o fundo do app
            Text(
                text = "$index",
                color = Color(0xFF050505), // Mesma cor do background da TV
                fontSize = 180.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-12).sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-10).dp, y = 35.dp)
            )

            // ── Poster Portrait (Sobreposto ao número) ──
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(135.dp)
                    .fillMaxHeight()
                    .offset(x = (-10).dp) // Traz o poster um pouco pra esquerda pra sobrepor o número
                    .clip(RoundedCornerShape(6.dp))
                    .border(
                        width = if (isFocused) 3.dp else 0.dp,
                        color = if (isFocused) config.primaryColor else Color.Transparent,
                        shape = RoundedCornerShape(6.dp)
                    )
                    .background(Color(0xFF1A1A1A))
            ) {
                // Imagem Portrait original
                AsyncImage(
                    model = item.posterUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Selo N (Netflix) no topo direito do poster
                AsyncImage(
                    model = "https://upload.wikimedia.org/wikipedia/commons/thumb/0/0c/Netflix_2015_N_logo.svg/1200px-Netflix_2015_N_logo.svg.png",
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(16.dp),
                    contentScale = ContentScale.Fit
                )

                // Glow no foco
                if (isFocused) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(config.primaryColor.copy(alpha = 0.2f))
                    )
                }
            }
        }
    }
}

package com.mplayer.pro.features.homer.components

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.features.homer.HomePlatform

/**
 * CircularCharacterRow — Padrão visual oficial dos atores da tela de detalhes (ActorCard)
 * aplicado às seções de exploração por personagens e franquias de MAXX Kids e MAXX Anime.
 *
 * Medidas e fidelidade com DetailsScreen.kt ActorCard:
 * - Avatar circular: 100.dp x 100.dp (CircleShape)
 * - Largura da coluna: 136.dp
 * - Espaçamento horizontal entre itens: 16.dp
 * - Borda de foco: 3.dp sólida na cor do tema (accentColor)
 * - Nome: 12.sp, FontWeight.Bold, Color.White, 1 linha
 * - Subtítulo: 10.sp, Color.Gray, 1 linha
 * - Espaçamento entre avatar e nome: 4.dp
 * - Recorte: CircleShape + ContentScale.Crop
 * - Background do avatar: #202020
 * - Fallback: emoji centralizado 👤 em 28.sp
 * - DPAD: navegação horizontal com som de foco e seleção
 */
@Composable
fun CircularCharacterRow(
    items: List<HomePlatform>,
    onCharacterClick: (String) -> Unit = {},
    onSectionFocus: () -> Unit = {},
    firstItemFocusRequester: FocusRequester? = null,
    onMoveUp: (() -> Boolean)? = null,
    onMoveDown: (() -> Boolean)? = null,
    subtitleProvider: (HomePlatform) -> String = { item ->
        if (item.id == "todos") "Catálogo completo" else "Personagem"
    },
    modifier: Modifier = Modifier
) {
    val dc = LocalDynamicColors.current
    val accentColor = dc.accent

    LazyRowFix(
        modifier = modifier.padding(bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(start = 60.dp, end = 90.dp, top = 4.dp, bottom = 4.dp)
    ) {
        itemsIndexed(items) { index, item ->
            var isFocused by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .width(136.dp)
                    .zIndex(if (isFocused) 10f else 0f)
                    .then(
                        if (index == 0 && firstItemFocusRequester != null) {
                            Modifier.focusRequester(firstItemFocusRequester)
                        } else Modifier
                    )
                    .onFocusChanged {
                        val focused = it.isFocused
                        isFocused = focused
                        if (focused) {
                            SoundManager.play("focus")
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
                        onCharacterClick(item.id)
                    },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Avatar circular de 100.dp
                Box(
                    modifier = Modifier
                        .size(100.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF202020))
                        .border(if (isFocused) 3.dp else 0.dp, accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (!item.banner.isNullOrBlank()) {
                        AsyncImage(
                            model = item.banner,
                            contentDescription = item.label,
                            modifier = Modifier.size(100.dp),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        // Fallback idêntico ao ActorCard
                        Text(
                            text = if (item.id == "todos") "🌟" else "👤",
                            fontSize = 28.sp
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                // Nome do personagem / franquia: 12.sp, Bold, Branco
                Text(
                    text = item.label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                // Subtítulo descritivo: 10.sp, Gray
                val subtitle = subtitleProvider(item)
                Text(
                    text = subtitle,
                    color = Color.Gray,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

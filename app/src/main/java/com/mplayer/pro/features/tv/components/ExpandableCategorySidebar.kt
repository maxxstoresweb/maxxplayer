package com.mplayer.pro.features.tv.components

import android.view.KeyEvent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.utils.SoundManager
import com.mplayer.pro.features.tv.R12Trace
import com.mplayer.pro.features.tv.SmartCategory
import com.mplayer.pro.ui.theme.White
import java.util.Locale

/**
 * Barra lateral expansivel universal da Live TV (compartilhada entre TODAS as categorias).
 *
 * Blindagem R12 e performance MXQ Pro 1 GB:
 * - ZERO return@Box / return@Row / return@Column / return@LazyColumn.
 * - ZERO AnimatedVisibility dentro de itens da LazyColumn (labels usam graphicsLayer + clipToBounds).
 * - Slot do icone ancorado na mesma coordenada X em ambos os estados (sem salto horizontal).
 * - Foco nos itens da barra bloqueado via focusProperties { canFocus = isInteractive } quando
 *   o usuario navega nas colunas 2/3, evitando roubo acidental de foco 2D.
 */
@Composable
fun ExpandableCategorySidebar(
    categories: List<SmartCategory>,
    selectedCategoryId: String,
    sidebarWidth: Dp,
    sidebarProgress: Float,
    isInteractive: Boolean,
    listState: LazyListState,
    listRequester: FocusRequester,
    itemRequesters: MutableMap<String, FocusRequester>,
    topBannerRes: Int,
    backgroundColor: Color,
    onCategoryFocused: (SmartCategory) -> Unit,
    onCategoryEnter: (SmartCategory) -> Unit
) {
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val clampedProgress = sidebarProgress.coerceIn(0f, 1f)
    val labelAlpha = LiveTvCategoryLayoutPolicy.labelAlphaFor(clampedProgress)
    val compactEmblemAlpha = LiveTvCategoryLayoutPolicy.compactEmblemAlphaFor(clampedProgress)
    val bannerHeight = lerp(56.dp, 92.dp, clampedProgress)

    Column(
        modifier = Modifier
            .width(sidebarWidth)
            .fillMaxHeight()
            .background(backgroundColor)
            .clipToBounds()
            .drawBehind {
                val strokeWidth = 1.dp.toPx()
                drawLine(
                    color = White.copy(alpha = 0.045f),
                    start = Offset(size.width, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = strokeWidth
                )
            }
    ) {
        // Cabecalho: transicao suave entre banner completo e emblema compacto
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp)
                .height(bannerHeight),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(topBannerRes),
                contentDescription = "Futebol ao vivo",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 1f - compactEmblemAlpha }
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.dp, White.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
            )

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .graphicsLayer { alpha = compactEmblemAlpha }
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.16f))
                    .border(1.dp, accentColor.copy(alpha = 0.55f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.LiveTv,
                    contentDescription = "Live TV",
                    tint = accentColor,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .focusRequester(listRequester),
            contentPadding = PaddingValues(vertical = 6.dp)
        ) {
            items(
                items = categories,
                key = { category -> category.id }
            ) { category ->
                val itemRequester = remember { FocusRequester() }
                SideEffect {
                    itemRequesters[category.id] = itemRequester
                }
                DisposableEffect(category.id) {
                    onDispose { itemRequesters.remove(category.id) }
                }

                // [R12·FIX_3] Selecao por foco processada fora do evento sincrono via withFrameNanos
                var pendingFocusCategory by remember { mutableStateOf<SmartCategory?>(null) }
                LaunchedEffect(pendingFocusCategory) {
                    val target = pendingFocusCategory
                    if (target != null) {
                        R12Trace.log("PENDING_CATEGORY_EXEC_START", "id=${target.id}")
                        withFrameNanos { }
                        onCategoryFocused(target)
                        R12Trace.log("PENDING_CATEGORY_EXEC_DONE", "id=${target.id}")
                        pendingFocusCategory = null
                        R12Trace.log("PENDING_CATEGORY_CLEARED", "previousId=${target.id}")
                    }
                }

                ExpandableCategoryRailItem(
                    category = category,
                    isSelected = selectedCategoryId == category.id,
                    labelAlpha = labelAlpha,
                    compactAlpha = compactEmblemAlpha,
                    isInteractive = isInteractive,
                    focusRequester = itemRequester,
                    onFocus = {
                        R12Trace.log("CATEGORY_ON_FOCUS", "id=${category.id} label=${category.label}")
                        pendingFocusCategory = category
                        R12Trace.log("PENDING_CATEGORY_SET", "id=${category.id}")
                    },
                    onSelectEnter = { onCategoryEnter(category) }
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun ExpandableCategoryRailItem(
    category: SmartCategory,
    isSelected: Boolean,
    labelAlpha: Float,
    compactAlpha: Float,
    isInteractive: Boolean,
    focusRequester: FocusRequester,
    onFocus: () -> Unit,
    onSelectEnter: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val dashboardColors = LocalDynamicColors.current
    val accentColor = dashboardColors.accent
    val focusColor = dashboardColors.focus
    val focusGlow = dashboardColors.focusGlow
    val compactBadge = remember(category.id, category.label, category.isServer) {
        resolveCompactCategoryBadge(category)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(8.dp))
            .then(
                if (isFocused) {
                    Modifier.shadow(
                        elevation = 10.dp,
                        shape = RoundedCornerShape(8.dp),
                        ambientColor = focusGlow,
                        spotColor = focusGlow
                    )
                } else {
                    Modifier
                }
            )
            .background(
                brush = when {
                    isFocused -> Brush.horizontalGradient(
                        listOf(
                            focusColor.copy(alpha = 0.24f),
                            Color.White.copy(alpha = 0.03f)
                        )
                    )
                    isSelected -> Brush.horizontalGradient(
                        listOf(
                            accentColor.copy(alpha = 0.14f),
                            Color.White.copy(alpha = 0.03f)
                        )
                    )
                    else -> Brush.horizontalGradient(
                        listOf(Color.Transparent, Color.Transparent)
                    )
                },
                shape = RoundedCornerShape(if (isFocused) 6.dp else 8.dp)
            )
            .border(
                width = 1.dp,
                color = when {
                    isFocused -> focusColor
                    isSelected -> accentColor.copy(alpha = 0.45f)
                    else -> Color.Transparent
                },
                shape = RoundedCornerShape(if (isFocused) 6.dp else 8.dp)
            )
            .focusRequester(focusRequester)
            .focusProperties {
                canFocus = isInteractive
            }
            .onFocusChanged { state ->
                if (state.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = state.isFocused
                wasFocused = state.isFocused
                if (state.isFocused) onFocus()
            }
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_CENTER,
                        KeyEvent.KEYCODE_ENTER,
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            SoundManager.playClick()
                            onSelectEnter()
                            true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> true
                        else -> false
                    }
                } else {
                    false
                }
            }
            .focusable(enabled = isInteractive)
            .clickable(enabled = isInteractive) {
                SoundManager.playClick()
                onSelectEnter()
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Indicador lateral da categoria ativa (visivel tanto expandido quanto compacto)
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(
                    when {
                        isFocused -> focusColor
                        isSelected -> accentColor
                        else -> Color.Transparent
                    }
                )
        )

        Spacer(modifier = Modifier.width(5.dp))

        val categoryIconTint = when {
            isFocused -> focusColor
            isSelected -> accentColor
            else -> accentColor.copy(alpha = 0.88f)
        }

        // Slot fixo de 48dp ancorado no mesmo X em ambos os estados (10 + 8 + 3 + 5 + 48 + 14 = 88dp)
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            val vectorIcon = when (category.id) {
                "search" -> Icons.Default.Search
                "favorites" -> Icons.Default.Star
                "eventos_dia" -> Icons.Default.CalendarMonth
                "adultos_all" -> Icons.Default.Lock
                else -> null
            }
            if (vectorIcon != null) {
                Icon(
                    imageVector = vectorIcon,
                    contentDescription = category.label,
                    tint = categoryIconTint,
                    modifier = Modifier.size(34.dp)
                )
            } else {
                Icon(
                    painter = painterResource(category.iconRes),
                    contentDescription = category.label,
                    tint = categoryIconTint,
                    modifier = Modifier.size(36.dp)
                )
            }

            if (compactBadge != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .graphicsLayer { alpha = compactAlpha }
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.86f))
                        .border(0.8.dp, accentColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = compactBadge,
                        color = White,
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = category.label,
            color = when {
                isFocused -> focusColor
                isSelected -> White.copy(alpha = 0.95f)
                else -> White.copy(alpha = 0.72f)
            },
            fontSize = 19.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .graphicsLayer { alpha = labelAlpha }
        )
    }
}

internal fun resolveCompactCategoryBadge(category: SmartCategory): String? = when (category.id) {
    "4k_all" -> "4K"
    "h265_all" -> "265"
    "fhd_all" -> "FHD"
    "hd_all" -> "HD"
    "sd_all" -> "SD"
    "24h_maxx" -> "24H"
    "playback" -> "REC"
    "bbb_2026" -> "BBB"
    "int_eua" -> "US"
    "int_portugal" -> "PT"
    "int_espanha" -> "ES"
    "int_italia" -> "IT"
    "int_argentina" -> "AR"
    "int_franca" -> "FR"
    "int_chile" -> "CL"
    else -> if (category.isServer) {
        category.label
            .trim()
            .replace(Regex("[^A-Za-z0-9\\s]"), "")
            .trim()
            .take(2)
            .uppercase(Locale("pt", "BR"))
            .takeIf { it.isNotBlank() }
    } else {
        null
    }
}

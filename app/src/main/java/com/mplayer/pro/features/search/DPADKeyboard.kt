package com.mplayer.pro.features.search

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.ui.theme.White

/**
 * DPADKeyboard — Teclado virtual alfabético com navegação DPAD 100% determinística em grade.
 *
 * Grade:
 *  Row 0: A  B  C  D  E  F  G  (7 teclas)
 *  Row 1: H  I  J  K  L  M  N  (7 teclas)
 *  Row 2: O  P  Q  R  S  T  U  (7 teclas)
 *  Row 3: V  W  X  Y  Z  0  1  (7 teclas)
 *  Row 4: 2  3  4  5  6  7  8  9  (8 teclas)
 *  Row 5: 🗑 (Limpar) | ESPAÇO | ⌫ (Apagar) | 🔍 BUSCAR
 *
 * Cada tecla possui FocusRequester explícito e mapeamento bidirecional rigoroso
 * (up, down, left, right), eliminando desvios acidentais para o TopNav.
 */
@Composable
fun DPADKeyboard(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    primaryColor: Color,
    modifier: Modifier = Modifier,
    firstKeyFocusRequester: FocusRequester? = null,
    onNavigateUp: () -> Unit = {},
    onNavigateDown: () -> Unit = {},
    onNavigateRight: () -> Unit = {}
) {
    val row0Keys = listOf("A", "B", "C", "D", "E", "F", "G")
    val row1Keys = listOf("H", "I", "J", "K", "L", "M", "N")
    val row2Keys = listOf("O", "P", "Q", "R", "S", "T", "U")
    val row3Keys = listOf("V", "W", "X", "Y", "Z", "0", "1")
    val row4Keys = listOf("2", "3", "4", "5", "6", "7", "8", "9")

    val row0Requesters = remember(firstKeyFocusRequester) {
        List(row0Keys.size) { index ->
            if (index == 0 && firstKeyFocusRequester != null) firstKeyFocusRequester else FocusRequester()
        }
    }
    val row1Requesters = remember { List(row1Keys.size) { FocusRequester() } }
    val row2Requesters = remember { List(row2Keys.size) { FocusRequester() } }
    val row3Requesters = remember { List(row3Keys.size) { FocusRequester() } }
    val row4Requesters = remember { List(row4Keys.size) { FocusRequester() } }
    val actionRequesters = remember { List(4) { FocusRequester() } }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .focusGroup()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF0D0D11).copy(alpha = 0.9f))
            .border(1.dp, primaryColor.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 0 (A..G)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row0Keys.forEachIndexed { c, char ->
                KeyboardCharKey(
                    char = char,
                    weight = 1f,
                    primaryColor = primaryColor,
                    focusRequester = row0Requesters[c],
                    targetUp = null,
                    targetDown = row1Requesters[c],
                    targetLeft = if (c > 0) row0Requesters[c - 1] else null,
                    targetRight = if (c < row0Keys.lastIndex) row0Requesters[c + 1] else null,
                    onClick = { onQueryChange(query + char) },
                    onNavigateUp = onNavigateUp,
                    onNavigateRight = if (c == row0Keys.lastIndex) onNavigateRight else null
                )
            }
        }

        // Row 1 (H..N)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row1Keys.forEachIndexed { c, char ->
                KeyboardCharKey(
                    char = char,
                    weight = 1f,
                    primaryColor = primaryColor,
                    focusRequester = row1Requesters[c],
                    targetUp = row0Requesters[c],
                    targetDown = row2Requesters[c],
                    targetLeft = if (c > 0) row1Requesters[c - 1] else null,
                    targetRight = if (c < row1Keys.lastIndex) row1Requesters[c + 1] else null,
                    onClick = { onQueryChange(query + char) },
                    onNavigateRight = if (c == row1Keys.lastIndex) onNavigateRight else null
                )
            }
        }

        // Row 2 (O..U)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row2Keys.forEachIndexed { c, char ->
                KeyboardCharKey(
                    char = char,
                    weight = 1f,
                    primaryColor = primaryColor,
                    focusRequester = row2Requesters[c],
                    targetUp = row1Requesters[c],
                    targetDown = row3Requesters[c],
                    targetLeft = if (c > 0) row2Requesters[c - 1] else null,
                    targetRight = if (c < row2Keys.lastIndex) row2Requesters[c + 1] else null,
                    onClick = { onQueryChange(query + char) },
                    onNavigateRight = if (c == row2Keys.lastIndex) onNavigateRight else null
                )
            }
        }

        // Row 3 (V..1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row3Keys.forEachIndexed { c, char ->
                KeyboardCharKey(
                    char = char,
                    weight = 1f,
                    primaryColor = primaryColor,
                    focusRequester = row3Requesters[c],
                    targetUp = row2Requesters[c],
                    targetDown = row4Requesters[c],
                    targetLeft = if (c > 0) row3Requesters[c - 1] else null,
                    targetRight = if (c < row3Keys.lastIndex) row3Requesters[c + 1] else null,
                    onClick = { onQueryChange(query + char) },
                    onNavigateRight = if (c == row3Keys.lastIndex) onNavigateRight else null
                )
            }
        }

        // Row 4 (2..9 - 8 teclas numéricas)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            row4Keys.forEachIndexed { c, char ->
                val targetActionDown = when {
                    c <= 1 -> actionRequesters[0] // 🗑
                    c in 2..4 -> actionRequesters[1] // ESPAÇO
                    c in 5..6 -> actionRequesters[2] // ⌫
                    else -> actionRequesters[3] // 🔍 BUSCAR
                }
                KeyboardCharKey(
                    char = char,
                    weight = 1f,
                    primaryColor = primaryColor,
                    focusRequester = row4Requesters[c],
                    targetUp = row3Requesters[c.coerceAtMost(row3Keys.lastIndex)],
                    targetDown = targetActionDown,
                    targetLeft = if (c > 0) row4Requesters[c - 1] else null,
                    targetRight = if (c < row4Keys.lastIndex) row4Requesters[c + 1] else null,
                    onClick = { onQueryChange(query + char) },
                    onNavigateRight = if (c == row4Keys.lastIndex) onNavigateRight else null
                )
            }
        }

        // Row 5 (Ações: 🗑, ESPAÇO, ⌫, 🔍 BUSCAR)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Botão Limpar Tudo (🗑)
            ActionButton(
                label = "🗑",
                weight = 1.0f,
                primaryColor = primaryColor,
                focusRequester = actionRequesters[0],
                targetUp = row4Requesters[0], // '2'
                targetDown = null,
                targetLeft = null,
                targetRight = actionRequesters[1],
                onClick = { onQueryChange("") },
                onNavigateDown = onNavigateDown
            )

            // Barra de Espaço
            ActionButton(
                label = "ESPAÇO",
                weight = 2.4f,
                primaryColor = primaryColor,
                focusRequester = actionRequesters[1],
                targetUp = row4Requesters[3], // '5'
                targetDown = null,
                targetLeft = actionRequesters[0],
                targetRight = actionRequesters[2],
                onClick = { onQueryChange("$query ") },
                onNavigateDown = onNavigateDown
            )

            // Botão Apagar / Backspace (⌫)
            ActionButton(
                label = "⌫",
                weight = 1.1f,
                primaryColor = primaryColor,
                focusRequester = actionRequesters[2],
                targetUp = row4Requesters[5], // '7'
                targetDown = null,
                targetLeft = actionRequesters[1],
                targetRight = actionRequesters[3],
                onClick = {
                    if (query.isNotEmpty()) {
                        onQueryChange(query.dropLast(1))
                    }
                },
                onNavigateDown = onNavigateDown
            )

            // Botão Buscar com Ícone de Lupa (🔍 BUSCAR)
            ActionButton(
                label = "BUSCAR",
                icon = Icons.Default.Search,
                weight = 2.2f,
                primaryColor = primaryColor,
                focusRequester = actionRequesters[3],
                targetUp = row4Requesters[7], // '9'
                targetDown = null,
                targetLeft = actionRequesters[2],
                targetRight = null,
                onClick = onSearch,
                onNavigateDown = onNavigateDown,
                onNavigateRight = onNavigateRight
            )
        }
    }
}

@Composable
private fun RowScope.KeyboardCharKey(
    char: String,
    weight: Float,
    primaryColor: Color,
    focusRequester: FocusRequester,
    targetUp: FocusRequester? = null,
    targetDown: FocusRequester? = null,
    targetLeft: FocusRequester? = null,
    targetRight: FocusRequester? = null,
    onClick: () -> Unit,
    onNavigateUp: (() -> Unit)? = null,
    onNavigateDown: (() -> Unit)? = null,
    onNavigateRight: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.08f else 1.0f, label = "key_scale")

    val containerBrush = if (isFocused) {
        Brush.linearGradient(
            listOf(
                primaryColor.copy(alpha = 0.38f),
                Color(0x40252D3C)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0x2E2C3342),
                Color(0x1C1C222E)
            )
        )
    }

    val borderColor = if (isFocused) primaryColor else Color.White.copy(alpha = 0.16f)

    Box(
        modifier = Modifier
            .weight(weight)
            .height(38.dp)
            .scale(scale)
            .drawBehind {
                if (isFocused) {
                    val outSteps = 5
                    for (i in outSteps downTo 1) {
                        val spread = 2.dp.toPx() * i
                        val alpha = (1f - (i.toFloat() / (outSteps + 1))) * 0.45f
                        drawRoundRect(
                            color = primaryColor.copy(alpha = alpha),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx() + spread, 8.dp.toPx() + spread),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(containerBrush)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .focusRequester(focusRequester)
            .focusProperties {
                targetUp?.let { up = it }
                targetDown?.let { down = it }
                targetLeft?.let { left = it }
                targetRight?.let { right = it }
            }
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val raw = keyEvent.key
                val kc = keyEvent.nativeKeyEvent.keyCode
                when {
                    raw == Key.Enter || raw == Key.NumPadEnter || raw == Key.DirectionCenter || kc == 66 || kc == 23 -> {
                        onClick()
                        true
                    }
                    raw == Key.DirectionUp || kc == 19 -> {
                        when {
                            targetUp != null -> {
                                targetUp.requestFocus()
                                true
                            }
                            onNavigateUp != null -> {
                                onNavigateUp()
                                true
                            }
                            else -> true // Borda superior ou sem destino: consome e não escapa para o TopNav!
                        }
                    }
                    raw == Key.DirectionDown || kc == 20 -> {
                        when {
                            targetDown != null -> {
                                targetDown.requestFocus()
                                true
                            }
                            onNavigateDown != null -> {
                                onNavigateDown()
                                true
                            }
                            else -> true
                        }
                    }
                    raw == Key.DirectionLeft || kc == 21 -> {
                        if (targetLeft != null) {
                            targetLeft.requestFocus()
                            true
                        } else {
                            true // Borda esquerda: consome e fica na tecla
                        }
                    }
                    raw == Key.DirectionRight || kc == 22 -> {
                        when {
                            targetRight != null -> {
                                targetRight.requestFocus()
                                true
                            }
                            onNavigateRight != null -> {
                                onNavigateRight()
                                true
                            }
                            else -> true
                        }
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = char,
            color = if (isFocused) White else White.copy(alpha = 0.95f),
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun RowScope.ActionButton(
    label: String,
    weight: Float,
    primaryColor: Color,
    icon: ImageVector? = null,
    focusRequester: FocusRequester,
    targetUp: FocusRequester? = null,
    targetDown: FocusRequester? = null,
    targetLeft: FocusRequester? = null,
    targetRight: FocusRequester? = null,
    onClick: () -> Unit,
    onNavigateDown: (() -> Unit)? = null,
    onNavigateRight: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(targetValue = if (isFocused) 1.05f else 1.0f, label = "action_scale")

    val containerBrush = if (isFocused) {
        Brush.linearGradient(
            listOf(
                primaryColor.copy(alpha = 0.38f),
                Color(0x40252D3C)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color(0x2E2C3342),
                Color(0x1C1C222E)
            )
        )
    }

    val borderColor = if (isFocused) primaryColor else Color.White.copy(alpha = 0.16f)

    Box(
        modifier = Modifier
            .weight(weight)
            .height(40.dp)
            .scale(scale)
            .drawBehind {
                if (isFocused) {
                    val outSteps = 5
                    for (i in outSteps downTo 1) {
                        val spread = 2.dp.toPx() * i
                        val alpha = (1f - (i.toFloat() / (outSteps + 1))) * 0.45f
                        drawRoundRect(
                            color = primaryColor.copy(alpha = alpha),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2f, size.height + spread * 2f),
                            cornerRadius = CornerRadius(8.dp.toPx() + spread, 8.dp.toPx() + spread),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }
            }
            .clip(RoundedCornerShape(8.dp))
            .background(containerBrush)
            .border(
                width = if (isFocused) 2.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(8.dp)
            )
            .focusRequester(focusRequester)
            .focusProperties {
                targetUp?.let { up = it }
                targetDown?.let { down = it }
                targetLeft?.let { left = it }
                targetRight?.let { right = it }
            }
            .onFocusChanged { isFocused = it.isFocused }
            .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val raw = keyEvent.key
                val kc = keyEvent.nativeKeyEvent.keyCode
                when {
                    raw == Key.Enter || raw == Key.NumPadEnter || raw == Key.DirectionCenter || kc == 66 || kc == 23 -> {
                        onClick()
                        true
                    }
                    raw == Key.DirectionUp || kc == 19 -> {
                        if (targetUp != null) {
                            targetUp.requestFocus()
                            true
                        } else true
                    }
                    raw == Key.DirectionDown || kc == 20 -> {
                        when {
                            targetDown != null -> {
                                targetDown.requestFocus()
                                true
                            }
                            onNavigateDown != null -> {
                                onNavigateDown()
                                true
                            }
                            else -> true
                        }
                    }
                    raw == Key.DirectionLeft || kc == 21 -> {
                        if (targetLeft != null) {
                            targetLeft.requestFocus()
                            true
                        } else true
                    }
                    raw == Key.DirectionRight || kc == 22 -> {
                        when {
                            targetRight != null -> {
                                targetRight.requestFocus()
                                true
                            }
                            onNavigateRight != null -> {
                                onNavigateRight()
                                true
                            }
                            else -> true
                        }
                    }
                    else -> false
                }
            }
            .focusable()
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isFocused) White else White.copy(alpha = 0.95f),
                    modifier = Modifier.size(16.dp)
                )
            }
            if (label.isNotBlank()) {
                Text(
                    text = label,
                    color = if (isFocused) White else White.copy(alpha = 0.95f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}

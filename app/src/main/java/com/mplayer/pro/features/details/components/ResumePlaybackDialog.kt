package com.mplayer.pro.features.details.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors

/**
 * [ResumePlaybackDialog] — Pop-up inteligente de retomada de reprodução para Android TV.
 * Exibido quando o usuário abre um filme ou série que possui progresso salvo válido no histórico.
 * Focado por padrão em "CONTINUAR DE ONDE PAROU", com navegação por DPAD e saída segura via BACK.
 */
@Composable
fun ResumePlaybackDialog(
    title: String,
    posterUrl: String?,
    backdropUrl: String?,
    isSeries: Boolean,
    seasonNumber: Int? = null,
    episodeNumber: Int? = null,
    episodeTitle: String? = null,
    savedPositionMs: Long,
    durationMs: Long,
    year: String? = null,
    onDismiss: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit
) {
    val dc = LocalDynamicColors.current
    val continueFocusRequester = remember { FocusRequester() }

    BackHandler { onDismiss() }

    val formattedStoppedAt = remember(savedPositionMs) {
        formatTime(savedPositionMs)
    }
    val formattedDuration = remember(durationMs) {
        if (durationMs > 0) formatTime(durationMs) else null
    }
    val progressFraction = remember(savedPositionMs, durationMs) {
        if (durationMs > 0) (savedPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    }
    val progressPercent = (progressFraction * 100).toInt()

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100)
        runCatching { continueFocusRequester.requestFocus() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF101014),
                border = BorderStroke(1.5.dp, dc.focus.copy(alpha = 0.45f)),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .width(680.dp)
                    .wrapContentHeight()
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp)
                ) {
                    // CABEÇALHO DO POP-UP
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = dc.buttonPrimary
                        ) {
                            Text(
                                text = if (isSeries) "SÉRIE" else "FILME",
                                color = Color.Black,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "MAXX PLAYER • CONTINUAR ASSISTINDO",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                    }

                    Spacer(Modifier.height(20.dp))

                    // CORPO: PÔSTER + INFORMAÇÕES
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Pôster oficial
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .height(175.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                .background(Color(0xFF1A1A1F))
                        ) {
                            val img = posterUrl ?: backdropUrl
                            if (!img.isNullOrBlank()) {
                                AsyncImage(
                                    model = img,
                                    contentDescription = title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }

                        Spacer(Modifier.width(22.dp))

                        // Detalhes textuais
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                color = Color.White,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )

                            if (isSeries && seasonNumber != null && episodeNumber != null) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Temporada $seasonNumber • Episódio $episodeNumber" +
                                            if (!episodeTitle.isNullOrBlank()) " — $episodeTitle" else "",
                                    color = dc.focus,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (!year.isNullOrBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Ano: $year",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Spacer(Modifier.height(14.dp))

                            // Informações de tempo e parada
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Você parou em: ",
                                    color = Color.White.copy(alpha = 0.7f),
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = formattedStoppedAt,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black
                                )
                                if (formattedDuration != null) {
                                    Text(
                                        text = " de $formattedDuration",
                                        color = Color.White.copy(alpha = 0.5f),
                                        fontSize = 13.sp
                                    )
                                }
                            }

                            Spacer(Modifier.height(10.dp))

                            // Barra visual de progresso
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color.White.copy(alpha = 0.15f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(progressFraction)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(dc.buttonPrimary, dc.focus)
                                                )
                                            )
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "$progressPercent% concluído",
                                    color = Color.White.copy(alpha = 0.5f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.align(Alignment.End)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(28.dp))

                    // BOTÕES DE AÇÃO TOTALMENTE NAVEGÁVEIS POR DPAD
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // BOTÃO 1: CONTINUAR DE ONDE PAROU (estilo oficial DetailActionButton)
                        com.mplayer.pro.features.details.DetailActionButton(
                            text = "CONTINUAR DE ONDE PAROU",
                            icon = Icons.Default.PlayArrow,
                            isContinue = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .focusRequester(continueFocusRequester),
                            onClick = onResume
                        )

                        // BOTÃO 2: COMEÇAR DO INÍCIO (estilo oficial DetailActionButton)
                        com.mplayer.pro.features.details.DetailActionButton(
                            text = "COMEÇAR DO INÍCIO",
                            icon = Icons.Default.Replay,
                            isContinue = false,
                            modifier = Modifier.weight(1f),
                            onClick = onRestart
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumeActionButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isPrimary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val dc = LocalDynamicColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val bgColor = when {
        isFocused -> if (isPrimary) dc.buttonPrimary else Color.White
        isPrimary -> dc.buttonPrimary.copy(alpha = 0.85f)
        else -> Color(0xFF202028)
    }
    val contentColor = when {
        isFocused -> Color.Black
        isPrimary -> Color.Black
        else -> Color.White
    }
    val borderStroke = if (isFocused) BorderStroke(2.dp, Color.White) else BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = borderStroke,
        modifier = modifier
            .height(54.dp)
            .focusable(interactionSource = interactionSource)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                color = contentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format("%02d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format("%02d:%02d", minutes, seconds)
    }
}

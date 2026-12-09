package com.mplayer.pro.core.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mplayer.pro.core.volume.VolumeState
import com.mplayer.pro.ui.theme.DarkBackground
import com.mplayer.pro.ui.theme.MaxxBlue
import com.mplayer.pro.ui.theme.MaxxOrange
import com.mplayer.pro.ui.theme.NeonFocusGlow
import com.mplayer.pro.ui.theme.NeonGreen
import com.mplayer.pro.ui.theme.White

// Paleta CinemaCore Master Audio
private val MuteRed = Color(0xFFFF334B)
private val MuteGlow = Color(0x66FF334B)
private val NeonCyan = Color(0xFF00E5FF)
private val GoldAccent = Color(0xFFFFB300)
private val CardBgDark = Color(0xF20D0E13)
private val CardBgDeep = Color(0xF8060709)
private val TrackBorderColor = Color(0x33FFFFFF)
private val TrackSlotColor = Color(0xFF181920)

/**
 * CinemaCore Master Audio Volume HUD
 * HUD de volume ultra-premium para Android TV Box / Smart TV com estilo Dark Glass,
 * indicador VU-Meter espectral animado, barra de plasma com cabeça de brilho neon,
 * ícone acústico dinâmico e feedback háptico visual a cada tecla pressionada.
 */
@Composable
fun CinemaCoreVolumeHud(
    state: VolumeState,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.isVisible,
        enter = fadeIn(animationSpec = tween(150, easing = FastOutSlowInEasing)) +
                slideInHorizontally(
                    initialOffsetX = { it / 2 },
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 400f)
                ),
        exit = fadeOut(animationSpec = tween(260, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(
                    targetOffsetX = { it / 3 },
                    animationSpec = tween(260, easing = FastOutSlowInEasing)
                ),
        modifier = modifier
    ) {
        // Pulso visual (micro scale bounce) disparado a cada alteração de volume
        val scalePulse = remember { Animatable(1f) }
        LaunchedEffect(state.volumePercent, state.isMuted) {
            scalePulse.animateTo(
                targetValue = 1.035f,
                animationSpec = tween(50, easing = FastOutSlowInEasing)
            )
            scalePulse.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f)
            )
        }

        // Progresso suave com interpolação precisa
        val animatedProgress by animateFloatAsState(
            targetValue = if (state.isMuted) 0f else (state.volumePercent / 100f).coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
            label = "volume_progress"
        )

        // Borda de vidro com reflexo especular superior
        val borderGradient = Brush.linearGradient(
            colors = if (state.isMuted) {
                listOf(
                    MuteRed.copy(alpha = 0.85f),
                    Color(0x33FF334B),
                    Color(0x15FFFFFF)
                )
            } else {
                listOf(
                    MaxxOrange.copy(alpha = 0.90f),
                    NeonCyan.copy(alpha = 0.70f),
                    MaxxBlue.copy(alpha = 0.50f),
                    Color(0x22FFFFFF)
                )
            },
            start = Offset(0f, 0f),
            end = Offset(320f, 160f)
        )

        val cardBgGradient = Brush.verticalGradient(
            colors = listOf(
                CardBgDark,
                CardBgDeep
            )
        )

        val ambientShadowColor = if (state.isMuted) MuteGlow else NeonFocusGlow.copy(alpha = 0.45f)
        val spotShadowColor = if (state.isMuted) MuteRed.copy(alpha = 0.35f) else MaxxOrange.copy(alpha = 0.55f)

        Box(
            modifier = Modifier
                .scale(scalePulse.value)
                .shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(20.dp),
                    ambientColor = ambientShadowColor,
                    spotColor = spotShadowColor
                )
                .clip(RoundedCornerShape(20.dp))
                .background(cardBgGradient)
                .border(1.5.dp, borderGradient, RoundedCornerShape(20.dp))
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .width(300.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Linha Superior: Badge CinemaCore + Leitura de Nível / Status MUDO
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Badge tecnológico com LED indicador
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x25FFFFFF))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (state.isMuted) MuteRed else NeonGreen)
                        )
                        Text(
                            text = "CINEMA AUDIO",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFFD4D4D8),
                            letterSpacing = 1.2.sp
                        )
                    }

                    // Leitura do Volume em destaque
                    if (state.isMuted) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "MUDO",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                                color = MuteRed,
                                letterSpacing = 1.sp
                            )
                        }
                    } else {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "${state.volumePercent}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = White
                            )
                            Text(
                                text = "%",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaxxOrange,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                        }
                    }
                }

                // Linha Principal: Alto-Falante Dinâmico + Mini Equalizador + Barra de Plasma
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Alto-Falante Vetorial Acústico
                    VolumeSpeakerIcon(
                        volumePercent = state.volumePercent,
                        isMuted = state.isMuted,
                        modifier = Modifier.size(30.dp)
                    )

                    // Mini Barras Espectrais Equalizer (animam sutilmente dando vida)
                    MiniSpectrumVisualizer(
                        isActive = !state.isMuted && state.volumePercent > 0,
                        volumePercent = state.volumePercent,
                        modifier = Modifier
                            .height(20.dp)
                            .width(18.dp)
                    )

                    // Barra de Volume Estilo Plasma com Head Glow
                    PlasmaVolumeTrack(
                        progress = animatedProgress,
                        isMuted = state.isMuted,
                        modifier = Modifier
                            .weight(1f)
                            .height(12.dp)
                    )
                }
            }
        }
    }
}

/**
 * Mini Equalizador Espectral: 4 barras verticais pulsantes que reagem ao volume
 */
@Composable
private fun MiniSpectrumVisualizer(
    isActive: Boolean,
    volumePercent: Int,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "spectrum")
    val animWave1 by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(280, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave1"
    )
    val animWave2 by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 0.30f,
        animationSpec = infiniteRepeatable(
            animation = tween(210, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave2"
    )
    val animWave3 by infiniteTransition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(340, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave3"
    )
    val animWave4 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.20f,
        animationSpec = infiniteRepeatable(
            animation = tween(240, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave4"
    )

    Canvas(modifier = modifier) {
        val barCount = 4
        val spacing = 2.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = (size.width - totalSpacing) / barCount
        val maxHeight = size.height

        val volumeFactor = (volumePercent / 100f).coerceIn(0.15f, 1f)

        val heights = if (isActive) {
            listOf(
                animWave1 * volumeFactor,
                animWave2 * volumeFactor,
                animWave3 * volumeFactor,
                animWave4 * volumeFactor
            )
        } else {
            listOf(0.12f, 0.12f, 0.12f, 0.12f)
        }

        for (i in 0 until barCount) {
            val barH = (heights[i] * maxHeight).coerceAtLeast(2.dp.toPx())
            val x = i * (barWidth + spacing)
            val y = maxHeight - barH

            val barColor = when {
                !isActive -> Color(0x33FFFFFF)
                i == 3 -> MaxxOrange
                i == 2 -> MaxxBlue
                else -> NeonCyan
            }

            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}

/**
 * Barra de Volume com Efeito Plasma, Ticks Graduados e Cabeça Neon Brilhante
 */
@Composable
private fun PlasmaVolumeTrack(
    progress: Float,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cornerRadius = CornerRadius(h / 2f, h / 2f)

        // 1. Fundo do trilho escuro com profundidade
        drawRoundRect(
            color = TrackSlotColor,
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = cornerRadius
        )

        // Borda sutil do trilho
        drawRoundRect(
            color = TrackBorderColor,
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = cornerRadius,
            style = Stroke(width = 1.dp.toPx())
        )

        // 2. Ticks discretos de referência (20 divisões = cada 5%)
        val totalTicks = 15
        for (i in 1 until totalTicks) {
            val tickX = (w / totalTicks) * i
            drawLine(
                color = Color(0x18FFFFFF),
                start = Offset(tickX, h * 0.25f),
                end = Offset(tickX, h * 0.75f),
                strokeWidth = 1.dp.toPx()
            )
        }

        // 3. Preenchimento de plasma gradiente
        val activeWidth = (w * progress).coerceIn(0f, w)
        if (activeWidth > 0f) {
            val plasmaBrush = if (isMuted) {
                Brush.horizontalGradient(
                    colors = listOf(MuteRed.copy(alpha = 0.5f), MuteRed),
                    startX = 0f,
                    endX = activeWidth
                )
            } else {
                Brush.horizontalGradient(
                    colors = listOf(
                        NeonCyan,
                        MaxxBlue,
                        MaxxOrange,
                        GoldAccent
                    ),
                    startX = 0f,
                    endX = activeWidth.coerceAtLeast(w * 0.4f)
                )
            }

            drawRoundRect(
                brush = plasmaBrush,
                topLeft = Offset(0f, 0f),
                size = Size(activeWidth, h),
                cornerRadius = cornerRadius
            )

            // 4. Cabeça de brilho neon (Ponto de plasma no final da barra)
            val headRadius = (h / 2f) * 0.85f
            val headCenterX = activeWidth - headRadius
            if (headCenterX >= headRadius) {
                // Brilho exterior difuso
                drawCircle(
                    color = if (isMuted) MuteGlow else MaxxOrange.copy(alpha = 0.55f),
                    radius = headRadius * 1.8f,
                    center = Offset(headCenterX, h / 2f)
                )
                // Ponto de luz quente no centro
                drawCircle(
                    color = White,
                    radius = headRadius * 0.65f,
                    center = Offset(headCenterX, h / 2f)
                )
            }
        }
    }
}

/**
 * Ícone Vetorial de Alto-Falante Acústico com Arcos Dinâmicos
 */
@Composable
private fun VolumeSpeakerIcon(
    volumePercent: Int,
    isMuted: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val iconColor = if (isMuted) MuteRed else White

        // Cone do alto-falante acústico
        val speakerPath = Path().apply {
            moveTo(w * 0.10f, h * 0.35f)
            lineTo(w * 0.28f, h * 0.35f)
            lineTo(w * 0.54f, h * 0.15f)
            lineTo(w * 0.54f, h * 0.85f)
            lineTo(w * 0.28f, h * 0.65f)
            lineTo(w * 0.10f, h * 0.65f)
            close()
        }
        drawPath(path = speakerPath, color = iconColor)

        if (isMuted) {
            // Corte laser diagonal vermelho
            drawLine(
                color = MuteRed,
                start = Offset(w * 0.10f, h * 0.12f),
                end = Offset(w * 0.90f, h * 0.88f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )
        } else {
            val strokeW = 2.4.dp.toPx()

            // Onda 1 (1% - 34%)
            if (volumePercent >= 1) {
                drawArc(
                    color = NeonCyan.copy(alpha = 0.95f),
                    startAngle = -42f,
                    sweepAngle = 84f,
                    useCenter = false,
                    topLeft = Offset(w * 0.40f, h * 0.28f),
                    size = Size(w * 0.30f, h * 0.44f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Onda 2 (35% - 69%)
            if (volumePercent >= 35) {
                drawArc(
                    color = MaxxBlue.copy(alpha = 0.95f),
                    startAngle = -45f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(w * 0.40f, h * 0.18f),
                    size = Size(w * 0.48f, h * 0.64f),
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )
            }

            // Onda 3 (70% - 100%) - Pico com fogo MaxxOrange
            if (volumePercent >= 70) {
                drawArc(
                    color = MaxxOrange,
                    startAngle = -48f,
                    sweepAngle = 96f,
                    useCenter = false,
                    topLeft = Offset(w * 0.40f, h * 0.08f),
                    size = Size(w * 0.64f, h * 0.84f),
                    style = Stroke(width = strokeW + 0.6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}

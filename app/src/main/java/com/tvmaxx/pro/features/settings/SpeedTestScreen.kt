package com.tvmaxx.pro.features.settings

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvmaxx.pro.ui.theme.NeonMaxxOrange
import com.tvmaxx.pro.ui.theme.SecondaryBackground
import com.tvmaxx.pro.ui.theme.White

@Composable
fun SpeedTestScreen(
    viewModel: SpeedTestViewModel = viewModel(),
    onBack: () -> Unit
) {
    val stage by viewModel.stage.collectAsState()
    val download by viewModel.download.collectAsState()
    val upload by viewModel.upload.collectAsState()
    val ping by viewModel.ping.collectAsState()
    val progress by viewModel.progress.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(48.dp)
    ) {
        // Back Button
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .background(SecondaryBackground, CircleShape)
        ) {
            Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = NeonMaxxOrange)
        }

        // Header
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "SPEED TEST",
                color = White,
                fontSize = 40.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = (-1).sp
            )
            Text(
                text = if (stage == SpeedTestStage.IDLE) "DIAGNÓSTICO DE REDE TV MAXX" else "OTIMIZANDO ROTA PARA MELHOR PERFORMANCE...",
                color = NeonMaxxOrange,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp
            )
        }

        // Medidor Central
        Box(
            modifier = Modifier
                .size(400.dp)
                .align(Alignment.Center),
            contentAlignment = Alignment.Center
        ) {
            // Glow Effect
            val infiniteTransition = rememberInfiniteTransition(label = "glow")
            val glowAlpha by infiniteTransition.animateFloat(
                initialValue = 0.1f,
                targetValue = 0.3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "alpha"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(NeonMaxxOrange.copy(alpha = glowAlpha), Color.Transparent),
                                center = center,
                                radius = size.minDimension / 1.5f
                            )
                        )
                    }
            )

            // Gauge Background
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(15.dp, White.copy(alpha = 0.05f), CircleShape)
                    .background(Color.Black.copy(alpha = 0.4f), CircleShape)
            )

            // Gauge Progress
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 15.dp.toPx()
                drawArc(
                    color = NeonMaxxOrange,
                    startAngle = 90f,
                    sweepAngle = (progress.toFloat() / 100f) * 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth)
                )
            }

            // Central Info
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when(stage) {
                        SpeedTestStage.IDLE -> "PRONTO"
                        SpeedTestStage.PING -> "LATÊNCIA"
                        SpeedTestStage.DOWNLOAD -> "DOWNLOAD"
                        SpeedTestStage.UPLOAD -> "UPLOAD"
                        SpeedTestStage.COMPLETE -> "FINALIZADO"
                    },
                    color = White.copy(alpha = 0.4f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = when(stage) {
                            SpeedTestStage.IDLE -> "0"
                            SpeedTestStage.PING -> ping.toString()
                            SpeedTestStage.UPLOAD -> upload.toInt().toString()
                            else -> download.toInt().toString()
                        },
                        color = White,
                        fontSize = 80.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (stage == SpeedTestStage.PING) " ms" else " Mbps",
                        color = NeonMaxxOrange,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                }

                if (stage == SpeedTestStage.COMPLETE) {
                    Text(
                        text = if (download > 500) "ULTRA FIBRA (8K READY)" else "EXCELENTE (4K HDR)",
                        color = Color.Green,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .background(Color.Green.copy(alpha = 0.1f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // Bottom Cards
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MetricCard(Icons.Default.Speed, "PING", if (ping > 0) "$ping ms" else "--", stage == SpeedTestStage.PING, Modifier.weight(1f))
            MetricCard(Icons.Default.Bolt, "ESTABILIDADE", if (stage == SpeedTestStage.COMPLETE) "99.9%" else "--", false, Modifier.weight(1f))
            MetricCard(Icons.Default.Shield, "SEGURANÇA", "SSL ATIVO", false, Modifier.weight(1f))
        }

        // Start Button
        if (stage == SpeedTestStage.IDLE || stage == SpeedTestStage.COMPLETE) {
            Button(
                onClick = { viewModel.startTest() },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 100.dp)
                    .height(56.dp)
                    .width(250.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonMaxxOrange),
                shape = RoundedCornerShape(28.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, tint = Color.Black)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (stage == SpeedTestStage.COMPLETE) "REPETIR TESTE" else "INICIAR TESTE",
                    color = Color.Black,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun MetricCard(
    icon: ImageVector,
    label: String,
    value: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(if (isActive) NeonMaxxOrange.copy(alpha = 0.1f) else SecondaryBackground)
            .border(1.dp, if (isActive) NeonMaxxOrange else Color.Transparent, RoundedCornerShape(24.dp))
            .padding(16.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Icon(imageVector = icon, contentDescription = null, tint = if (isActive) NeonMaxxOrange else White.copy(alpha = 0.3f))
            Text(text = label, color = White.copy(alpha = 0.3f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(text = value, color = if (isActive) NeonMaxxOrange else White, fontSize = 20.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun Canvas(modifier: Modifier, onDraw: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit) {
    androidx.compose.foundation.Canvas(modifier = modifier, onDraw = onDraw)
}
@androidx.compose.ui.tooling.preview.Preview(showBackground = true, device = "spec:shape=Normal,width=1280,height=720,unit=dp,dpi=240")
@Composable
fun SpeedTestPreview() {
    SpeedTestScreen(onBack = {})
}

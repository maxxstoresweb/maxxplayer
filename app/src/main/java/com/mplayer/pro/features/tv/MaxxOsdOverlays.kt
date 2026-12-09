package com.mplayer.pro.features.tv

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.material3.MaterialTheme
import com.mplayer.pro.ui.theme.White
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import java.text.SimpleDateFormat
import java.util.*


@Composable
fun MaxxOsdOverlay(
    channel: ChannelGroup?,
    epg: List<com.mplayer.pro.network.api.EpgListing>,
    selectedVariantIndex: Int,
    p2pStatus: String = "100/100",
    speedKbps: String = "148 KB/s",
    onQualityChange: (Int) -> Unit,
    onClose: () -> Unit,
    onBackToDashboard: () -> Unit,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null
) {
    val currentProg = epg.firstOrNull()
    val nextProg = epg.getOrNull(1)
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    
    val startTime = currentProg?.start_timestamp?.let { timeFormatter.format(Date(it * 1000)) } ?: "--:--"
    val endTime = currentProg?.stop_timestamp?.let { timeFormatter.format(Date(it * 1000)) } ?: "--:--"
    
    val progress = remember(currentProg) {
        if (currentProg == null) 0f
        else {
            val start = currentProg.start_timestamp ?: 0L
            val stop = currentProg.stop_timestamp ?: 1L
            val now = System.currentTimeMillis() / 1000
            ((now - start).toFloat() / (stop - start).toFloat()).coerceIn(0f, 1f)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // --- 1. PÍLULA VERTICAL ESQUERDA (IMAGEM FORNECIDA) ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 24.dp, bottom = 24.dp)
                .width(110.dp)
                .height(340.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.85f))
                // Efeito Neon Circulando (Layered Border para brilho)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .border(4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                .padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Logo
            AsyncImage(
                model = channel?.logo ?: "",
                contentDescription = null,
                modifier = Modifier.size(56.dp).clip(CircleShape),
                contentScale = ContentScale.Fit
            )
            
            Text(
                text = channel?.baseName?.uppercase() ?: "",
                color = White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp).padding(horizontal = 8.dp),
                maxLines = 2,
                lineHeight = 13.sp
            )

            // Lista de Qualidades
            val qualities = listOf("HD", "FHD", "UHD")
            qualities.forEachIndexed { index, q ->
                val isSelected = index == selectedVariantIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp)
                        .clickable { onQualityChange(index) }
                        .focusable(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (isSelected) {
                        Icon(Icons.Default.CheckCircleOutline, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                    } else {
                        Spacer(modifier = Modifier.width(18.dp))
                    }
                    Text(
                        text = q,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else White.copy(alpha = 0.5f),
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                        style = androidx.compose.ui.text.TextStyle(
                            shadow = if (isSelected) androidx.compose.ui.graphics.Shadow(
                                color = MaterialTheme.colorScheme.primary,
                                blurRadius = 8f
                            ) else null
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))
            
            // Número do Canal
            Text(
                text = channel?.number?.toString() ?: "---",
                color = White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black
            )
        }

        // --- 2. BARRA DE FUNDO (EPG + AÇÕES) ---
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 146.dp, bottom = 24.dp, end = 24.dp) 
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(Color.Black.copy(alpha = 0.9f))
                // Efeito Neon Circulando (Glow)
                .border(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                .border(4.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(22.dp))
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            // Linha EPG Superior (Duas colunas)
            Row(modifier = Modifier.fillMaxWidth()) {
                // Programa Atual (Esquerda)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(startTime, color = White.copy(alpha = 0.6f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Surface(
                            color = com.mplayer.pro.ui.theme.MaxxOrange,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "AO VIVO",
                                color = White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = currentProg?.title ?: "Programação indisponível",
                        color = White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                
                // Programa Seguinte (Direita)
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(endTime, color = White.copy(alpha = 0.6f), fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("A Seguir", color = White.copy(alpha = 0.5f), fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = nextProg?.title ?: "Programação indisponível",
                        color = White.copy(alpha = 0.6f),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Barra de Progresso Azul com Dot
            val blueMaxx = MaterialTheme.colorScheme.primary // Azul removido para padrão TV MAXX
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(White.copy(alpha = 0.1f), CircleShape)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(blueMaxx, CircleShape)
                )
                // Usando row e alinhamento para o dot
                Row(modifier = Modifier.fillMaxSize()) {
                    Spacer(modifier = Modifier.fillMaxWidth(progress))
                    Box(
                        modifier = Modifier
                            .offset(x = (-4).dp, y = (-2).dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(White)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Linha de Ações Inferior
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Default.UnfoldMore, null, tint = com.mplayer.pro.ui.theme.MaxxOrange, modifier = Modifier.size(16.dp).offset(y = 1.dp))
                Spacer(modifier = Modifier.width(4.dp))
                OsdActionItem(null, "Menu de Canais", onClick = onBackToDashboard, modifier = if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
                Spacer(modifier = Modifier.width(16.dp))
                
                OsdActionItem(Icons.Default.Favorite, "Favoritar", iconColor = Color(0xFFE91E63))
                Spacer(modifier = Modifier.width(16.dp))
                OsdActionItem(null, "Original")
                Spacer(modifier = Modifier.width(16.dp))
                OsdActionItem(null, "Tela cheia")
                
                Spacer(modifier = Modifier.weight(1f))
                
                Text(
                    text = "P2P ",
                    color = White.copy(alpha = 0.6f),
                    fontSize = 12.sp
                )
                Text(
                    text = p2pStatus,
                    color = blueMaxx,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun OsdActionItem(
    icon: ImageVector?, 
    label: String, 
    iconColor: Color = White, 
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    var isFocused by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isFocused) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        if (icon != null) {
            Icon(icon, null, tint = iconColor, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(label, color = White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

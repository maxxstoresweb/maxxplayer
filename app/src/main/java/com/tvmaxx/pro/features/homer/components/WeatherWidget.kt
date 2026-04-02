package com.tvmaxx.pro.features.homer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.foundation.focusable
import androidx.compose.foundation.border
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.SecondaryBackground
import com.tvmaxx.pro.ui.theme.White
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun WeatherWidget(
    weather: com.tvmaxx.pro.network.api.MeteoblueResponse?,
    modifier: Modifier = Modifier
) {
    val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
    val currentTime = sdf.format(Date())
    
    val daySdf = SimpleDateFormat("EEEE, d 'de' MMMM", Locale("pt", "BR"))
    val currentDate = daySdf.format(Date())

    val currentTemp = weather?.current?.temperature?.firstOrNull()?.let { "${it.toInt()}°C" } ?: "--°"
    val location = weather?.metadata?.name?.uppercase() ?: "SÃO PAULO"
    val pictocode = weather?.current?.pictocode?.firstOrNull() ?: 1
    
    // Mapeamento Simples de Clima (Baseado no pictocode do Meteoblue)
    val weatherStatus = when(pictocode) {
        1 -> "ENSOLARADO"
        2, 3 -> "PARCIALMENTE NUBLADO"
        4, 5 -> "NUBLADO"
        6, 7, 8, 9, 10, 11 -> "CHUVA FRACA"
        12, 13, 14, 15 -> "TEMPESTADE"
        else -> "CÉU LIMPO"
    }

    // Usar imagens reais geradas para estados principais
    val weatherIcon = when(pictocode) {
        1 -> "file:///R:/Users/Usuario/.gemini/antigravity/brain/46dca208-3d8f-4ea9-b2bf-7d7124143e24/weather_sunny_maxx_1772063702664.png"
        2, 3, 4, 5 -> "file:///R:/Users/Usuario/.gemini/antigravity/brain/46dca208-3d8f-4ea9-b2bf-7d7124143e24/weather_cloudy_maxx_1772063864372.png"
        else -> Icons.Default.WbSunny // Fallback
    }

    var isFocused by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(140.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        SecondaryBackground,
                        SecondaryBackground.copy(alpha = 0.5f)
                    )
                )
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .border(
                width = if (isFocused) 2.dp else 0.dp,
                color = Color.White,
                shape = RoundedCornerShape(24.dp)
            )
            .padding(horizontal = 32.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Seção 1: Relógio e Data
            Column {
                Text(
                    text = currentTime,
                    color = White,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Light,
                    lineHeight = 48.sp
                )
                Text(
                    text = currentDate.uppercase(),
                    color = White.copy(alpha = 0.5f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // Seção 2: Localização e Status
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = location,
                    color = White.copy(alpha = 0.8f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = weatherStatus,
                    color = MaxxOrange,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Seção 3: Ícone e Temperatura
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (weatherIcon is String) {
                    androidx.compose.foundation.layout.Box(modifier = Modifier.size(80.dp)) {
                         coil.compose.AsyncImage(
                            model = weatherIcon,
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    Icon(
                        imageVector = weatherIcon as androidx.compose.ui.graphics.vector.ImageVector,
                        contentDescription = "Clima",
                        tint = MaxxOrange,
                        modifier = Modifier.size(56.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Text(
                    text = currentTemp,
                    color = White,
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        
        // Sutil brilho de fundo
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(100.dp)
                .offset(x = (-30).dp)
                .background(MaxxOrange.copy(alpha = 0.1f), RoundedCornerShape(50.dp))
        )
    }
}

package com.tvmaxx.pro.components

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tvmaxx.pro.core.constants.ImageUrls
import com.tvmaxx.pro.core.navigation.Screen
import com.tvmaxx.pro.components.MaxxImage
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.ui.theme.White
import android.view.KeyEvent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.draw.shadow

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import com.tvmaxx.pro.core.utils.SoundManager

@OptIn(ExperimentalComposeUiApi::class, ExperimentalFoundationApi::class)
@Composable
fun TopNav(
    selectedRoute: String,
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(85.dp) // Reduzido de 100 para 85 (Next TV Style)
            .background(
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF050505), // Fundo sólido TV MAXX no topo
                        Color(0xFF050505).copy(alpha = 0.7f),
                        Color.Transparent 
                    )
                )
            )
            .padding(horizontal = 60.dp) // Alinhado com a margem do Hero
            .focusGroup() // Define explicitamente como um grupo de foco (Barra superior)
            .focusProperties { 
                canFocus = false // Apenas os filhos focam
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        MaxxImage(
            modelPath = ImageUrls.LOGO,
            contentDescription = "Logo TV MAXX",
            modifier = Modifier
                .height(45.dp)
                .wrapContentWidth()
                .padding(end = 16.dp),
            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
            isLogo = true
        )

        TopNavItem("TV", selectedRoute == Screen.LiveTV.route) { onNavigate(Screen.LiveTV.route) }
        TopNavItem("HOME", selectedRoute == Screen.Home.route) { onNavigate(Screen.Home.route) }
        TopNavItem("ESPORTES", selectedRoute == Screen.Sports.route) { onNavigate(Screen.Sports.route) }
        TopNavItem("DESTAQUES", selectedRoute == Screen.Featured.route) { onNavigate(Screen.Featured.route) }
        TopNavItem("ANIME", selectedRoute == Screen.Anime.route) { onNavigate(Screen.Anime.route) }
        TopNavItem("KIDS", selectedRoute == Screen.MaxxKids.route) { onNavigate(Screen.MaxxKids.route) }
        
        Spacer(modifier = Modifier.weight(1f))

        // Right side status (Time, Weather, Settings)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(end = 16.dp)
        ) {
            val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
            var currentTime by remember { mutableStateOf(timeFormat.format(Date())) }

            LaunchedEffect(Unit) {
                while(true) {
                    currentTime = timeFormat.format(Date())
                    delay(1000)
                }
            }

            Icon(androidx.compose.material.icons.Icons.Default.WbSunny, contentDescription = "Clima", tint = com.tvmaxx.pro.ui.theme.White, modifier = Modifier.size(20.dp))
            Text(text = "28°C", color = com.tvmaxx.pro.ui.theme.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Text(text = currentTime, color = com.tvmaxx.pro.ui.theme.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            
            // Ícone de Configurações Navegável
            var isSettingsFocused by remember { mutableStateOf(false) }
            val settingsScale by animateFloatAsState(if (isSettingsFocused) 1.1f else 1.0f)

            Box(
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer(scaleX = settingsScale, scaleY = settingsScale)
                    .clip(RoundedCornerShape(20.dp))
                    .run {
                        if (isSettingsFocused) {
                            this.shadow(
                                elevation = 10.dp,
                                shape = RoundedCornerShape(20.dp),
                                ambientColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow,
                                spotColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow
                            )
                        } else this
                    }
                    .background(if (isSettingsFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color.Transparent)
                    .onFocusChanged { 
                        if (it.isFocused) SoundManager.playFocus()
                        isSettingsFocused = it.isFocused 
                    }
                    .focusable()
                    .clickable { 
                        SoundManager.playClick()
                        onNavigate(Screen.Settings.route) 
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Settings, 
                    contentDescription = "Configurações", 
                    tint = if (isSettingsFocused) Color.Black else White, 
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
fun TopNavItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    
    // Animações oficiais TV MAXX
    val scale by animateFloatAsState(if (isFocused) 1.05f else 1.0f)
    val glowAlpha by animateFloatAsState(if (isFocused) 0.6f else 0f)

    Box(
        modifier = Modifier
            .graphicsLayer(
                scaleX = scale,
                scaleY = scale,
                clip = false
            )
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 15.dp,
                        shape = RoundedCornerShape(50.dp),
                        ambientColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow,
                        spotColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow
                    )
                } else this
            }
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) SoundManager.playFocus()
                isFocused = it.isFocused
                wasFocused = it.isFocused
            }
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN &&
                    event.nativeKeyEvent.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN) {
                    focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                    true // Consume the event
                } else {
                    false
                }
            }
            .clip(RoundedCornerShape(50.dp))
            .background(
                if (isFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange
                else if (isSelected) com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.1f) 
                else Color.Transparent
            )
            .run {
                if (isFocused) {
                    this.shadow(
                        elevation = 15.dp,
                        shape = RoundedCornerShape(50.dp),
                        ambientColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow,
                        spotColor = com.tvmaxx.pro.ui.theme.NeonFocusGlow
                    )
                } else this
            }
            .focusable()
            .clickable { 
                SoundManager.playClick()
                onClick() 
            }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                color = if (isFocused) Color.Black else if (isSelected) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else White,
                fontSize = 15.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.Black else FontWeight.Bold,
                letterSpacing = 0.5.sp
            )
            
            // Indicador de Seleção (Barra inferior sutil)
            if (isSelected && !isFocused) {
                Box(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .width(20.dp)
                        .height(3.dp)
                        .background(com.tvmaxx.pro.ui.theme.NeonMaxxOrange, RoundedCornerShape(2.dp))
                )
            }
        }
    }
}

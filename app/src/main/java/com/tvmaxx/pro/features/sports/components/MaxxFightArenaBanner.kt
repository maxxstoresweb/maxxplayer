package com.tvmaxx.pro.features.sports.components

import androidx.compose.animation.core.*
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.core.utils.SoundManager

@Composable
fun MaxxFightArenaBanner(
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (isFocused) com.tvmaxx.pro.core.constants.Dimens.FocusScale else 1.0f,
        label = "banner_scale"
    )
 
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp)
            .height(180.dp) // Um pouco maior para TVs
            .scale(scale)
            .onFocusChanged { 
                if (it.isFocused && !wasFocused) com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                isFocused = it.isFocused 
                wasFocused = it.isFocused
            }
            .onKeyEvent { keyEvent: androidx.compose.ui.input.key.KeyEvent ->
                if (keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) {
                    when (keyEvent.nativeKeyEvent.keyCode) {
                        android.view.KeyEvent.KEYCODE_DPAD_CENTER,
                        android.view.KeyEvent.KEYCODE_ENTER,
                        android.view.KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            com.tvmaxx.pro.core.utils.SoundManager.playClick()
                            onClick()
                            true
                        }
                        else -> false
                    }
                } else false
            }
            .focusable()
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Background Image (UFC/Fight themed)
        AsyncImage(
            model = "https://images.unsplash.com/photo-1555597673-b21d5c935865?q=80&w=2072", 
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = if (isFocused) 0.6f else 0.4f
        )

        // Gradient Glow
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = if (isFocused) 0.8f else 0.9f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Content
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .background(MaxxOrange, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "LIVE & VOD",
                            color = Color.Black,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "ARENA MAXX FIGHT",
                        color = MaxxOrange,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    )
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    "UFC • PFL • BOXE • BELLATOR",
                    color = White,
                    fontSize = 28.sp, // Maior para TV
                    fontWeight = FontWeight.Black
                )
                
                Text(
                    "Acompanhe as maiores lutas do mundo em 4K",
                    color = White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }

            // Action Badge
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(30.dp))
                    .background(if (isFocused) MaxxOrange else MaxxOrange.copy(alpha = 0.2f))
                    .border(
                        width = if (isFocused) 0.dp else 1.dp,
                        color = if (isFocused) Color.Transparent else MaxxOrange,
                        shape = RoundedCornerShape(30.dp)
                    )
                    .padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    "ENTRAR NA ARENA",
                    color = if (isFocused) Color.Black else MaxxOrange,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp
                )
            }
        }
        
        // Animated Glow when focused
        if (isFocused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(4.dp, MaxxOrange.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
            )
        }
    }
}

package com.tvmaxx.pro.features.homer.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import coil.compose.AsyncImage
import com.tvmaxx.pro.core.constants.StreamingServices
import androidx.compose.material3.MaterialTheme
import android.view.KeyEvent
import androidx.compose.ui.input.key.onKeyEvent

@Composable
fun PlatformRow(
    onPlatformClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 60.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp) // Aumentado spacing para respiro
    ) {
        items(
            items = StreamingServices.LIST,
            key = { service -> service.id }
        ) { service ->
            PlatformCircleItem(
                name = service.name,
                imageUrl = service.logo, // Usa o logo quadrado/PNG em vez do banner wide
                onClick = { onPlatformClick(service.id) }
            )
        }
    }
}

@Composable
fun PlatformCircleItem(name: String, imageUrl: Any, onClick: () -> Unit) {
    var isFocused by remember { mutableStateOf(false) }
    var wasFocused by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.12f else 1.0f,
        label = "platform_scale"
    )

    val context = androidx.compose.ui.platform.LocalContext.current
    val model = remember(imageUrl) {
        if (imageUrl is String && !imageUrl.startsWith("http")) {
            val resId = context.resources.getIdentifier(imageUrl, "drawable", context.packageName)
            if (resId != 0) resId else imageUrl
        } else {
            imageUrl
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(110.dp)
    ) {
        Box(
            modifier = Modifier
                .size(100.dp)
                .scale(scale)
                .clip(RoundedCornerShape(20.dp)) // Estilo Next TV: Quadrado com bordas bem arredondadas
                .background(if (isFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.05f))
                .border(
                    width = if (isFocused) 3.dp else 0.dp,
                    color = if (isFocused) com.tvmaxx.pro.ui.theme.NeonMaxxOrange else Color.Transparent,
                    shape = RoundedCornerShape(20.dp)
                )
                .onFocusChanged { 
                    if (it.isFocused && !wasFocused) {
                        com.tvmaxx.pro.core.utils.SoundManager.playFocus()
                    }
                    isFocused = it.isFocused 
                    wasFocused = it.isFocused
                }
                .onKeyEvent { keyEvent ->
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
                .clickable { onClick() }
        ) {
            AsyncImage(
                model = model,
                contentDescription = name,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp), // Padding interno para o logo respirar
                contentScale = ContentScale.Fit
            )
        }
    }
}

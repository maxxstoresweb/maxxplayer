package com.mplayer.pro.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mplayer.pro.ui.theme.DarkBackground
import com.mplayer.pro.core.branding.LocalDynamicColors

/**
 * MaxxLoadingDialog — fiel ao Web showLoadingModal
 * Popup central com spinner + título "Aguarde..." + texto descritivo
 * Usa LocalDynamicColors — reage às cores do painel.
 */
@Composable
fun MaxxLoadingDialog(
    text: String = "Aguarde..."
) {
    val dc = LocalDynamicColors.current
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xEB050505))
                .border(1.5.dp, dc.accent.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Spinner — fiel ao Web .maxx-spinner
            CircularProgressIndicator(
                color = dc.accent,
                strokeWidth = 3.dp,
                modifier = Modifier.size(48.dp)
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Título — fiel ao Web .dialogTitle "Aguarde..."
            Text(
                text = "Aguarde...",
                color = dc.accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Texto descritivo — fiel ao Web loadingText
            Text(
                text = text,
                color = Color(0xFFAAAAAA),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 20.sp
            )
        }
    }
}

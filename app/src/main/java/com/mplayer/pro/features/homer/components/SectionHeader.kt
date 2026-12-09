package com.mplayer.pro.features.homer.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.vector.ImageVector
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.ui.theme.White

/**
 * SectionHeader — FIEL à Home WEB (globals.css .section-header).
 * Web: barra 4x22 rgba 2 (--maxx-orange = cor do PAINEL) + título 15px/900.
 * Paridade painel: barra usa dc.accent (--maxx-orange dinamico do painel).
 * Suporte a ícone temático (ex: calendário para JOGOS DO DIA).
 */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    val dc = LocalDynamicColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 60.dp, end = 60.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(22.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(dc.accent)
        )
        Spacer(Modifier.width(7.dp))
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = dc.accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(
            title,
            color = White,
            // Web: section-header__title 15px -> presente (fidelidade direta)
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.5.sp
        )
    }
}

package com.tvmaxx.pro.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvmaxx.pro.core.navigation.Screen
import androidx.compose.material3.MaterialTheme
import com.tvmaxx.pro.ui.theme.White

@Composable
fun SidebarNav(
    selectedRoute: String,
    onNavigate: (String) -> Unit
) {
    var isExpanded by remember { mutableStateOf(false) }
    val width by animateDpAsState(if (isExpanded) 180.dp else 70.dp, label = "width")

    Column(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .background(Color(0xFF050505))
            .padding(vertical = 16.dp)
            .onFocusChanged { isExpanded = it.hasFocus },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Logo (Mini ou Full)
        Box(
            modifier = Modifier
                .size(if (isExpanded) 60.dp else 40.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF111111)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isExpanded) "TV MAXX" else "MX",
                color = MaterialTheme.colorScheme.primary,
                fontSize = if (isExpanded) 14.sp else 12.sp,
                fontWeight = FontWeight.Black
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Itens do Menu (MAXX PRO Style)
        val menuItems = listOf(
            SidebarItemData("Início", Icons.Default.Home, Screen.Home.route),
            SidebarItemData("Canais", Icons.Default.Tv, Screen.LiveTV.route),
            SidebarItemData("Filmes", Icons.Default.Movie, Screen.MaxxPlay.route),
            SidebarItemData("Séries", Icons.Default.VideoLibrary, Screen.MaxxPlay.route), // Ajustar rota se houver separada
            SidebarItemData("Kids", Icons.Default.ChildCare, "kids"),
            SidebarItemData("Esportes", Icons.Default.SportsSoccer, Screen.Sports.route),
            SidebarItemData("Games", Icons.Default.Gamepad, "games"),
            SidebarItemData("Ajustes", Icons.Default.Settings, Screen.Settings.route)
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = if (isExpanded) Alignment.Start else Alignment.CenterHorizontally
        ) {
            menuItems.forEach { item ->
                SidebarItem(
                    data = item,
                    isSelected = selectedRoute == item.route,
                    isExpanded = isExpanded,
                    onClick = { onNavigate(item.route) }
                )
            }
        }
    }
}

data class SidebarItemData(
    val label: String,
    val icon: ImageVector,
    val route: String
)

@Composable
fun SidebarItem(
    data: SidebarItemData,
    isSelected: Boolean,
    isExpanded: Boolean,
    onClick: () -> Unit
) {
    var isFocused by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .padding(horizontal = if (isExpanded) 16.dp else 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isFocused -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    isSelected -> Color(0xFF111111)
                    else -> Color.Transparent
                }
            )
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .clickable { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (isExpanded) Arrangement.Start else Arrangement.Center
    ) {
        Icon(
            imageVector = data.icon,
            contentDescription = data.label,
            tint = if (isFocused || isSelected) MaterialTheme.colorScheme.primary else White.copy(alpha = 0.6f),
            modifier = Modifier.size(24.dp)
        )
        
        if (isExpanded) {
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = data.label,
                color = if (isFocused || isSelected) White else White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                fontWeight = if (isFocused || isSelected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

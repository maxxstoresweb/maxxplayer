package com.tvmaxx.pro.features.sports.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import androidx.compose.foundation.clickable
import com.tvmaxx.pro.network.api.SportMatch
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.SecondaryBackground
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.core.utils.SoundManager

@Composable
fun MatchCard(
    match: SportMatch, 
    onTeamClick: (Int, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val isUfc = match.league.contains("UFC", ignoreCase = true)
    
    Box(
        modifier = modifier
            .width(300.dp)
            .height(140.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        SecondaryBackground,
                        Color.Black
                    )
                )
            )
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = match.league.uppercase(),
                    color = MaxxOrange,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )
                
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaxxOrange.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = match.status,
                        color = MaxxOrange,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                TeamInfo(
                    name = match.homeTeam, 
                    icon = match.homeIcon, 
                    isFighter = isUfc,
                    onClick = { match.homeTeamId?.let { onTeamClick(it, match.homeTeam) } }
                )
                
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isUfc) "VS" else "${match.homeScore} - ${match.awayScore}",
                        color = White,
                        fontSize = if (isUfc) 20.sp else 24.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = match.time,
                        color = White.copy(alpha = 0.5f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                TeamInfo(
                    name = match.awayTeam, 
                    icon = match.awayIcon, 
                    isFighter = isUfc,
                    onClick = { match.awayTeamId?.let { onTeamClick(it, match.awayTeam) } }
                )
            }
        }
    }
}

@Composable
fun TeamInfo(name: String, icon: String?, isFighter: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { 
                SoundManager.playClick()
                onClick() 
            }
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (isFighter) 60.dp else 45.dp)
                .clip(if (isFighter) RoundedCornerShape(12.dp) else CircleShape)
                .background(White.copy(alpha = 0.05f)),
            contentAlignment = Alignment.Center
        ) {
            if (icon != null) {
                AsyncImage(
                    model = icon,
                    contentDescription = name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = if (isFighter) androidx.compose.ui.layout.ContentScale.Crop else androidx.compose.ui.layout.ContentScale.Fit
                )
            } else {
                Text(
                    text = name.take(1),
                    color = White.copy(alpha = 0.3f),
                    fontSize = if (isFighter) 24.sp else 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = if (name.length > 10) name.take(9) + ".." else name,
            color = White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
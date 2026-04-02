package com.tvmaxx.pro.features.sports.components

import androidx.compose.animation.core.animateIntAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tvmaxx.pro.features.sports.models.ScoreState
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.White

@Composable
fun ScoreBoard(score: ScoreState, modifier: Modifier = Modifier) {
    val animatedScore1 by animateIntAsState(targetValue = score.fighter1Score, label = "Score1")
    val animatedScore2 by animateIntAsState(targetValue = score.fighter2Score, label = "Score2")

    val minutes = score.timeRemaining / 60
    val seconds = score.timeRemaining % 60
    val timeStr = String.format("%02d:%02d", minutes, seconds)

    val neonRed = Color(0xFFFF1A1A)

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.9f),
                        Color.Black.copy(alpha = 0.7f)
                    )
                )
            )
            .border(1.dp, neonRed.copy(alpha = 0.3f), RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp))
            .padding(horizontal = 32.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(40.dp)
    ) {
        // Round Info
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "ROUND",
                color = neonRed,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.sp
            )
            Text(
                text = "${score.round}/${score.totalRounds}",
                color = White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Timer
        Text(
            text = timeStr,
            color = White,
            fontSize = 28.sp,
            fontWeight = FontWeight.Light
        )

        // Fighters & Score
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Fighter 1
            Text(
                text = score.fighter1Name,
                color = White.copy(alpha = 0.6f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            
            Spacer(modifier = Modifier.width(16.dp))
            
            // Score 1
            Text(
                text = "$animatedScore1",
                color = White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )

            Text(
                text = " : ",
                color = neonRed,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            // Score 2
            Text(
                text = "$animatedScore2",
                color = White,
                fontSize = 32.sp,
                fontWeight = FontWeight.Black
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Fighter 2
            Text(
                text = score.fighter2Name,
                color = White.copy(alpha = 0.6f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
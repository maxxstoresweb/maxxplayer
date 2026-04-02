package com.tvmaxx.pro.features.sports.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 🥊 MODELO DE ESTADO DO PLACAR
 */
data class FightScoreState(
    val fighterA: String = "MAKHACHEV",
    val fighterB: String = "OLIVEIRA",
    val scoreA: Int = 20,
    val scoreB: Int = 19,
    val round: Int = 3,
    val timeRemaining: Int = 134 // em segundos (ex: 2:14)
)

/**
 * 🧠 VIEWMODEL DO PLACAR COM TIMER REAL
 */
class ScoreboardViewModel : ViewModel() {
    private val _state = MutableStateFlow(FightScoreState())
    val state: StateFlow<FightScoreState> = _state

    init {
        startTimer()
    }

    private fun startTimer() {
        viewModelScope.launch {
            while (_state.value.timeRemaining > 0) {
                delay(1000)
                _state.update { it.copy(timeRemaining = it.timeRemaining - 1) }
            }
        }
    }

    fun updateScore(scoreA: Int, scoreB: Int) {
        _state.update { it.copy(scoreA = scoreA, scoreB = scoreB) }
    }
}

/**
 * 🎨 PLACAR PROFISSIONAL MAXX FIGHT (TV READY)
 */
@Composable
fun MaxxFightScoreboard(
    state: FightScoreState,
    modifier: Modifier = Modifier
) {
    val minutes = state.timeRemaining / 60
    val seconds = state.timeRemaining % 60

    val animatedScoreA by animateIntAsState(targetValue = state.scoreA, label = "scoreA")
    val animatedScoreB by animateIntAsState(targetValue = state.scoreB, label = "scoreB")

    // Animação de Glow Neon
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "alpha"
    )

    Box(
        modifier = modifier
            .fillMaxWidth(0.55f)  // Responsivo: 55% da tela em qualquer TV
            .padding(top = 32.dp)
            .background(
                color = Color(0xFF0A0A0A).copy(alpha = 0.9f),
                shape = RoundedCornerShape(16.dp)
            )
            .border(
                width = 2.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        Color(0xFFFF6A00).copy(alpha = glowAlpha),
                        Color(0xFFFF8C00),
                        Color(0xFFFF6A00).copy(alpha = glowAlpha)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(horizontal = 32.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Lutador A
            FighterScoreInfo(name = state.fighterA, score = animatedScoreA, alignment = Alignment.Start)

            // Centro: Round e Timer
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "ROUND ${state.round}",
                    fontSize = 16.sp,
                    color = Color.LightGray,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = String.format("%02d:%02d", minutes, seconds),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    color = Color.White
                )
            }

            // Lutador B
            FighterScoreInfo(name = state.fighterB, score = animatedScoreB, alignment = Alignment.End)
        }
    }
}

@Composable
private fun FighterScoreInfo(
    name: String,
    score: Int,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = name.uppercase(),
            fontSize = 20.sp,
            fontWeight = FontWeight.Black,
            color = Color.White
        )
        Text(
            text = score.toString(),
            fontSize = 48.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFFFF6A00)
        )
    }
}

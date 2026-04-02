package com.tvmaxx.pro.features.sports

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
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
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 🥊 PLACAR ANIMADO MAXX FIGHT
 * Overlay profissional para player com:
 * - Timer regressivo automático
 * - Glow animado nas bordas
 * - Pontuação com efeito pulse
 * - Visual UFC 4K
 */

// 📊 MODEL DO PLACAR
data class FightScoreState(
    val fighterA: String,
    val fighterB: String,
    val scoreA: Int,
    val scoreB: Int,
    val round: Int,
    val timeRemaining: Int // segundos
)

/**
 * 🧠 VIEWMODEL COM TIMER INTELIGENTE
 */
class ScoreboardViewModel : ViewModel() {
    
    private val _state = MutableStateFlow(
        FightScoreState(
            fighterA = "MAKHACHEV",
            fighterB = "OLIVEIRA",
            scoreA = 20,
            scoreB = 19,
            round = 3,
            timeRemaining = 134 // 2:14
        )
    )
    val state: StateFlow<FightScoreState> = _state

    init {
        startTimer()
    }

    private fun startTimer() {
        viewModelScope.launch {
            while (_state.value.timeRemaining > 0) {
                delay(1000)
                _state.update {
                    it.copy(timeRemaining = it.timeRemaining - 1)
                }
            }
        }
    }

    fun updateScoreA(newScore: Int) {
        _state.update { it.copy(scoreA = newScore) }
    }

    fun updateScoreB(newScore: Int) {
        _state.update { it.copy(scoreB = newScore) }
    }

    fun updateFighters(fighterA: String, fighterB: String) {
        _state.update { 
            it.copy(
                fighterA = fighterA,
                fighterB = fighterB
            ) 
        }
    }

    fun updateRound(round: Int) {
        _state.update { it.copy(round = round) }
    }

    fun resetTimer(seconds: Int) {
        _state.update { it.copy(timeRemaining = seconds) }
    }
}

/**
 * 🎨 COMPONENTE DO PLACAR (ANIMADO)
 * Overlay que aparece sobre o player
 */
@Composable
fun MaxxFightScoreboard(
    state: FightScoreState,
    modifier: Modifier = Modifier
) {
    val minutes = state.timeRemaining / 60
    val seconds = state.timeRemaining % 60

    // Animação da pontuação
    val animatedScoreA by animateIntAsState(
        targetValue = state.scoreA,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )
    val animatedScoreB by animateIntAsState(
        targetValue = state.scoreB,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        )
    )

    // Animação do glow (borda pulsante)
    val infiniteTransition = rememberInfiniteTransition()
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 24.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                color = Color(0xFF111111).copy(alpha = 0.95f)
            )
            .border(
                width = 3.dp,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        FightOrange.copy(alpha = glowAlpha),
                        FightOrangeLight,
                        FightOrange.copy(alpha = glowAlpha)
                    )
                ),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Lutador A
            FighterColumn(
                name = state.fighterA,
                score = animatedScoreA,
                isLeading = animatedScoreA > animatedScoreB
            )

            // Timer Central
            CenterTimer(
                round = state.round,
                minutes = minutes,
                seconds = seconds
            )

            // Lutador B
            FighterColumn(
                name = state.fighterB,
                score = animatedScoreB,
                isLeading = animatedScoreB > animatedScoreA
            )
        }
    }
}

/**
 * 🥊 COLUNA DO LUTADOR
 * Nome + Pontuação com destaque para quem está ganhando
 */
@Composable
fun FighterColumn(
    name: String,
    score: Int,
    isLeading: Boolean
) {
    // Pulse effect para quem está ganhando
    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isLeading) 1.05f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        )
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(180.dp)
    ) {
        Text(
            text = name,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = if (isLeading) FightOrange else Color.White
        )
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(
                    if (isLeading) 
                        FightOrange.copy(alpha = 0.2f) 
                    else 
                        Color.Transparent
                )
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = score.toString(),
                fontSize = 54.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isLeading) FightOrange else Color.White
            )
        }
    }
}

/**
 * ⏱ TIMER CENTRAL
 * Round + Tempo restante
 */
@Composable
fun CenterTimer(
    round: Int,
    minutes: Int,
    seconds: Int
) {
    // Alerta quando tempo está acabando (< 30s)
    val isLowTime = (minutes == 0 && seconds < 30)
    
    val infiniteTransition = rememberInfiniteTransition()
    val alertColor by infiniteTransition.animateColor(
        label = "alertColor",
        initialValue = FightOrangeLight,
        targetValue = if (isLowTime) Color.Red else FightOrangeLight,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        )
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(160.dp)
    ) {
        // Badge do Round
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(FightCardBg)
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Text(
                text = "ROUND $round",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color.LightGray
            )
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        // Timer
        Text(
            text = String.format("%02d:%02d", minutes, seconds),
            fontSize = 48.sp,
            fontWeight = FontWeight.Black,
            color = if (isLowTime) alertColor else FightOrangeLight
        )
    }
}

/**
 * 🎥 PLACAR COMPACTO (versão menor para canto da tela)
 */
@Composable
fun CompactScoreboard(
    state: FightScoreState,
    modifier: Modifier = Modifier
) {
    val minutes = state.timeRemaining / 60
    val seconds = state.timeRemaining % 60

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF111111).copy(alpha = 0.9f))
            .border(
                width = 2.dp,
                color = FightOrange,
                shape = RoundedCornerShape(12.dp)
            )
            .padding(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Score A
            Text(
                text = state.scoreA.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = FightOrange
            )

            // Timer
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = String.format("%02d:%02d", minutes, seconds),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "R${state.round}",
                    fontSize = 12.sp,
                    color = Color.LightGray
                )
            }

            // Score B
            Text(
                text = state.scoreB.toString(),
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = FightOrange
            )
        }
    }
}
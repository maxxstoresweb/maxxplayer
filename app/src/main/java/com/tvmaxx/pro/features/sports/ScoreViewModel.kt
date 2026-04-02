package com.tvmaxx.pro.features.sports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.tvmaxx.pro.features.sports.models.ScoreState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ScoreViewModel : ViewModel() {

    private val _score = MutableStateFlow(ScoreState())
    val score: StateFlow<ScoreState> = _score

    private var isTimerRunning = false

    fun startMatch() {
        if (isTimerRunning) return
        isTimerRunning = true
        startTimer()
    }

    private fun startTimer() {
        viewModelScope.launch {
            while (isTimerRunning) {
                delay(1000)
                _score.update { current ->
                    val newTime = current.timeRemaining - 1
                    if (newTime <= 0) {
                        if (current.round < current.totalRounds) {
                            current.copy(
                                round = current.round + 1,
                                timeRemaining = 300
                            )
                        } else {
                            isTimerRunning = false
                            current.copy(timeRemaining = 0)
                        }
                    } else {
                        current.copy(timeRemaining = newTime)
                    }
                }
                
                // Simulação de atualização de golpes/pontuação ocasional
                if (System.currentTimeMillis() % 15000L < 1000L) {
                    updateRandomStats()
                }
            }
        }
    }

    private fun updateRandomStats() {
        _score.update { current ->
            val f1Add = if (Math.random() > 0.5) 1 else 0
            val f2Add = if (Math.random() > 0.5) 1 else 0
            current.copy(
                fighter1Score = current.fighter1Score + f1Add,
                fighter2Score = current.fighter2Score + f2Add,
                fighter1Strikes = current.fighter1Strikes + (Math.random() * 5).toInt(),
                fighter2Strikes = current.fighter2Strikes + (Math.random() * 5).toInt()
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        isTimerRunning = false
    }
}

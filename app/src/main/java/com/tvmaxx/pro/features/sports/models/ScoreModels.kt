package com.tvmaxx.pro.features.sports.models

data class ScoreState(
    val round: Int = 1,
    val totalRounds: Int = 5,
    val fighter1Name: String = "OLIVEIRA",
    val fighter2Name: String = "MAKHACHEV",
    val fighter1Score: Int = 0,
    val fighter2Score: Int = 0,
    val fighter1Strikes: Int = 0,
    val fighter2Strikes: Int = 0,
    val timeRemaining: Int = 300 // 5 minutos em segundos
)

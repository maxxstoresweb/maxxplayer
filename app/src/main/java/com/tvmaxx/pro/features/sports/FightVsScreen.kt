package com.tvmaxx.pro.features.sports

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

// Usa MaxxOrange do MaxxFightScreen.kt (mesmo pacote)
private val DarkBackground = Color(0xFF0A0A0A)
private val GreenWin = Color(0xFF2E7D32)
private val RedLoss = Color(0xFFD32F2F)
private val StatGray = Color(0xFF333333)

data class FighterStats(
    val name: String,
    val firstName: String,
    val lastName: String,
    val nickname: String,
    val countryFlag: String,
    val recordUrl: String, // "24-3-0"
    val isWin: Boolean,
    
    val height: String,
    val weight: String,
    val reach: String,
    val age: String,
    val imageUrl: String,

    val striking: Int,
    val grappling: Int,
    val cardio: Int,
    val defense: Int
)

fun predictWinner(a: FighterStats, b: FighterStats): Pair<Int, Int> {
    val scoreA = a.striking + a.grappling + a.cardio + a.defense
    val scoreB = b.striking + b.grappling + b.cardio + b.defense
    val total = scoreA + scoreB
    if (total == 0) return 50 to 50
    val percentA = (scoreA * 100) / total
    val percentB = 100 - percentA
    return percentA to percentB
}

@Composable
fun FightVsScreen(
    fightId: String = "1",
    onBack: () -> Unit = {},
    onWatchLive: () -> Unit = {}
) {
    val viewModel: FightVsViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(fightId) {
        viewModel.loadMatchup(fightId)
    }

    androidx.activity.compose.BackHandler { onBack() }

    val fighterA = uiState.fighterA
    val fighterB = uiState.fighterB

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
    ) {
        AnimatedVsBackground()

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 60.dp, vertical = 40.dp)) {
            
            if (fighterA != null && fighterB != null) {
                // HEADER (LUTADORES + VS)
                VsHeader(fighterA, fighterB)

                Spacer(modifier = Modifier.height(24.dp))

                // PAINEL CENTRAL (ESTATÍSTICAS COMPARATIVAS)
                Row(modifier = Modifier.fillMaxWidth().height(260.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    // ESTATÍSTICAS (Barras)
                    FightStatsComparison(fighterA, fighterB, modifier = Modifier.weight(1.3f))
                    Spacer(modifier = Modifier.width(32.dp))
                    // DADOS FÍSICOS
                    FightDataCenter(fighterA, fighterB, modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.width(32.dp))
                    // PREVISÃO
                    WinPredictionCircle(fighterA, fighterB, modifier = Modifier.weight(1.2f))
                }
            } else if (uiState.isLoading) {
                 Box(modifier = Modifier.fillMaxWidth().height(624.dp), contentAlignment = Alignment.Center) {
                     Text("CARREGANDO ESTATÍSTICAS...", color = MaxxOrange, fontSize = 24.sp, fontWeight = FontWeight.Black)
                 }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // PAINEL INFERIOR (HISTÓRICO + BOTÕES)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                // Últimas Lutas do Lutador A
                FightHistoryColumn(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.width(24.dp))
                
                // Head to head e botões
                Column(modifier = Modifier.weight(1.2f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("CONFRONTOS", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    // Card Confrontos (H2H)
                    Box(modifier = Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(8.dp))) {
                        AsyncImage(
                            model = "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop, alpha = 0.4f
                        )
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("2", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.width(8.dp))
                                Text("VITÓRIAS", color = Color.White.copy(0.7f), fontSize = 16.sp)
                            }
                            Text("VS", fontSize = 48.sp, color = MaxxOrange, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("1", color = Color.White, fontSize = 36.sp, fontWeight = FontWeight.Black)
                                Spacer(Modifier.width(8.dp))
                                Text("VITÓRIA", color = Color.White.copy(0.7f), fontSize = 16.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // BOTOES DE ACAO
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        var focusWatch by remember { mutableStateOf(false) }
                        Row(
                            modifier = Modifier
                                .height(64.dp)
                                .scale(if(focusWatch) 1.05f else 1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFFFF1744), Color(0xFFD50000))))
                                .onFocusChanged { focusWatch = it.isFocused }
                                .focusable()
                                .clickable { onWatchLive() }
                                .padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.PlayArrow, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("ASSISTIR AO VIVO", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black)
                        }

                        var focusComp by remember { mutableStateOf(false) }
                        Column(
                            modifier = Modifier
                                .height(64.dp)
                                .scale(if(focusComp) 1.05f else 1f)
                                .border(1.dp, if(focusComp) MaxxOrange else Color.White.copy(0.2f), RoundedCornerShape(8.dp))
                                .onFocusChanged { focusComp = it.isFocused }
                                .focusable()
                                .clickable { }
                                .padding(horizontal = 24.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("VER LUTA", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("COMPLETA", color = Color.White.copy(0.7f), fontSize = 14.sp)
                        }
                    }
                }
                
                Spacer(modifier = Modifier.width(24.dp))
                // Highlights
                HighlightsColumn(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AnimatedVsBackground() {
    val infinite = rememberInfiniteTransition()
    val alpha by infinite.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        )
    )

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = "https://i.postimg.cc/KzTBYKpk/fundoufc.png",
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = alpha
        )
        // Red glow on the right, Orange glow on the left
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.horizontalGradient(
                colors = listOf(
                    MaxxOrange.copy(alpha = 0.15f),
                    Color.Transparent,
                    Color.Red.copy(alpha = 0.15f)
                )
            )
        ))
    }
}

@Composable
fun VsHeader(a: FighterStats, b: FighterStats) {
    Box(modifier = Modifier.fillMaxWidth().height(340.dp)) {
        
        // Fighter A (Left)
        Row(modifier = Modifier.align(Alignment.CenterStart), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = a.imageUrl,
                contentDescription = null,
                modifier = Modifier.height(260.dp).width(200.dp).padding(top = 16.dp),
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.countryFlag, fontSize = 22.sp)
                    Spacer(Modifier.width(8.dp))
                    Text(a.firstName, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                }
                Text(a.lastName, color = MaxxOrange, fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                Text(a.nickname, color = MaxxOrange.copy(0.8f), fontSize = 18.sp, fontStyle = FontStyle.Italic)
                
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(a.recordUrl, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.background(GreenWin, RoundedCornerShape(4.dp)).padding(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("WIN", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Center VS Animation
        val infinite = rememberInfiniteTransition()
        val vsScale by infinite.animateFloat(
            initialValue = 0.9f, targetValue = 1.15f,
            animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse)
        )
        
        Column(modifier = Modifier.align(Alignment.Center).padding(top = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("VS", color = MaxxOrange, fontSize = 80.sp, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic, 
                 modifier = Modifier.scale(vsScale).blur(if(vsScale > 1.05f) 2.dp else 0.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Box(modifier = Modifier.background(MaxxOrange, RoundedCornerShape(8.dp)).padding(horizontal = 20.dp, vertical = 4.dp)) {
                Text("CAMPEONATO", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
        }

        // Fighter B (Right)
        Row(modifier = Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(b.firstName, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
                    Spacer(Modifier.width(8.dp))
                    Text(b.countryFlag, fontSize = 22.sp)
                }
                Text(b.lastName, color = MaxxOrange, fontSize = 40.sp, fontWeight = FontWeight.Black, letterSpacing = (-1).sp)
                Text(b.nickname, color = MaxxOrange.copy(0.8f), fontSize = 18.sp, fontStyle = FontStyle.Italic)
                
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.background(RedLoss, RoundedCornerShape(4.dp)).padding(horizontal = 10.dp, vertical = 2.dp)) {
                        Text("LOSS", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(b.recordUrl, color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Black)
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            AsyncImage(
                model = b.imageUrl,
                contentDescription = null,
                modifier = Modifier.height(260.dp).width(200.dp).padding(top = 16.dp),
                contentScale = ContentScale.Fit,
                alignment = Alignment.BottomCenter
            )
        }
    }
}

@Composable
fun FightStatsComparison(a: FighterStats, b: FighterStats, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(12.dp))
            .background(Color(0xFF111111))
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("ESTATÍSTICAS", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(modifier = Modifier.height(16.dp))
        
        StatBar("STRIKING", a.striking, b.striking)
        StatBar("GRAPPLING", a.grappling, b.grappling)
        StatBar("CARDIO", a.cardio, b.cardio)
        StatBar("DEFESA", a.defense, b.defense)
    }
}

@Composable
fun StatBar(label: String, valA: Int, valB: Int) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, color = Color.White.copy(0.8f), fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(110.dp))
        
        // Bar A
        LinearProgressIndicator(
            progress = valA / 100f,
            color = GreenWin,
            trackColor = StatGray,
            strokeCap = StrokeCap.Round,
            modifier = Modifier.weight(1f).height(8.dp)
        )
        Text(valA.toString(), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 12.dp))
        
        // Bar B (reversed direction effect logic not supported purely by LPI, but standard layout used)
        LinearProgressIndicator(
            progress = valB / 100f,
            color = RedLoss,
            trackColor = StatGray,
            strokeCap = StrokeCap.Round,
            modifier = Modifier.weight(1f).height(8.dp)
        )
    }
}

@Composable
fun FightDataCenter(a: FighterStats, b: FighterStats, modifier: Modifier) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(12.dp))
            .background(Color(0xFF111111))
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("DADOS", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        DataRow("IDADE", a.age, b.age)
        DataRow("ALTURA", a.height, b.height, isAColor = GreenWin, isBColor = RedLoss)
        DataRow("PESO", a.weight, b.weight)
        DataRow("REACH", a.reach, b.reach, isBColor = RedLoss)
    }
}

@Composable
fun DataRow(label: String, valA: String, valB: String, isAColor: Color = Color.White, isBColor: Color = Color.White) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
        Text(valA, color = isAColor, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        Text(label, color = Color.White.copy(0.6f), fontSize = 14.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
        Text(valB, color = isBColor, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
    }
}

@Composable
fun WinPredictionCircle(a: FighterStats, b: FighterStats, modifier: Modifier) {
    val (pctA, pctB) = predictWinner(a, b)
    
    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(12.dp))
            .border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(12.dp))
            .background(Color(0xFF111111))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("PREVISÃO DE VITÓRIA", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.weight(1f))
        
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly, modifier = Modifier.fillMaxWidth()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${pctA}%", color = GreenWin, fontSize = 32.sp, fontWeight = FontWeight.Black)
                Text(a.lastName, color = Color.White, fontSize = 14.sp)
            }
            
            // Circular Indicator Mock
            Box(modifier = Modifier.size(90.dp).border(6.dp, GreenWin, CircleShape), contentAlignment = Alignment.Center) {
                Text("VS", fontSize = 24.sp, color = MaxxOrange, fontWeight = FontWeight.Black, fontStyle = FontStyle.Italic)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${pctB}%", color = RedLoss, fontSize = 32.sp, fontWeight = FontWeight.Black)
                Text(b.lastName, color = Color.White, fontSize = 14.sp)
            }
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun FightHistoryColumn(modifier: Modifier) {
    Column(modifier = modifier) {
        Text("ÚLTIMAS LUTAS", color = MaxxOrange, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(16.dp))
        
        listOf(
            Triple("ADESANYA VS PEREIRA", "WIN", "R2 02:15"),
            Triple("ADESANYA VS CANNONIER", "WIN", "DEC"),
            Triple("ADESANYA VS STRICKLAND", "LOSS", "R5 05:00")
        ).forEach {
            SimpleFightCard(it.first, it.second, it.third)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun HighlightsColumn(modifier: Modifier) {
    Column(modifier = modifier) {
        Text("HIGHLIGHTS", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        Spacer(Modifier.height(16.dp))
        
        listOf(
            "KO PEREIRA" to "R2 01:15",
            "KNOCKDOWN" to "R3 02:45"
        ).forEach {
            SimpleHighlightCard(it.first, it.second)
            Spacer(Modifier.height(12.dp))
        }
        
        // Extra button space
        Box(modifier = Modifier.fillMaxWidth().height(60.dp).border(1.dp, Color.White.copy(0.2f), RoundedCornerShape(8.dp)).background(Color(0xFF1A1A1A)), contentAlignment = Alignment.Center) {
            Text("MELHORES MOMENTOS", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SimpleFightCard(title: String, result: String, info: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1A1A1A)).border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(info, color = Color.White.copy(0.6f), fontSize = 14.sp)
        }
        Text(result, color = if(result == "WIN") GreenWin else RedLoss, fontSize = 18.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
fun SimpleHighlightCard(title: String, time: String) {
    Row(
        modifier = Modifier.fillMaxWidth().height(60.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF1A1A1A)).border(1.dp, Color.White.copy(0.1f), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(36.dp).background(RedLoss, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column {
            Text(title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Text(time, color = Color.White.copy(0.6f), fontSize = 14.sp)
        }
    }
}

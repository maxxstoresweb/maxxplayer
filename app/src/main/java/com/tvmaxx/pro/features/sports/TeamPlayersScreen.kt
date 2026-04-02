package com.tvmaxx.pro.features.sports

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import org.kodein.di.direct
import org.kodein.di.instance
import com.tvmaxx.pro.MaxxApplication
import com.tvmaxx.pro.network.api.SoccerPlayer
import com.tvmaxx.pro.ui.theme.MaxxOrange
import com.tvmaxx.pro.ui.theme.White
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import com.tvmaxx.pro.ui.theme.SecondaryBackground

@Composable
fun TeamPlayersScreen(
    teamId: Int,
    teamName: String,
    onBack: () -> Unit
) {
    val sportsRepository = remember { (MaxxApplication.instance).di.direct.instance<com.tvmaxx.pro.network.repository.SportsRepository>() }
    var players by remember { mutableStateOf<List<SoccerPlayer>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    BackHandler { onBack() }

    LaunchedEffect(teamId) {
        isLoading = true
        players = sportsRepository.getPlayersByTeam(teamId)
        isLoading = false
    }

    Box(modifier = Modifier.fillMaxSize().background(com.tvmaxx.pro.ui.theme.DarkBackground)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Premium
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp, vertical = 32.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.1f))
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Voltar", tint = White)
                }
                
                Spacer(modifier = Modifier.width(24.dp))
                
                Column {
                    Text(
                        text = "ELENCO OFICIAL",
                        color = MaxxOrange,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                    Text(
                        text = teamName.uppercase(),
                        color = White,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            if (isLoading) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = MaxxOrange)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(160.dp),
                    contentPadding = PaddingValues(48.dp, 0.dp, 48.dp, 48.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalArrangement = Arrangement.spacedBy(32.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(players) { player ->
                        PlayerItem(player)
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerItem(player: SoccerPlayer) {
    var isFocused by remember { mutableStateOf(false) }
    
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .onFocusChanged { isFocused = it.isFocused }
            .focusable()
            .scale(if (isFocused) 1.1f else 1.0f)
            .animateContentSize()
    ) {
        Box(
            modifier = Modifier
                .size(160.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    if (isFocused) MaxxOrange.copy(alpha = 0.2f) 
                    else White.copy(alpha = 0.05f)
                ),
            contentAlignment = Alignment.Center
        ) {
            val photoUrl = player.photoUrl ?: "https://api.sportsdata.io/v3/soccer/scores/json/PlayerPhoto/${player.id}"
            
            AsyncImage(
                model = photoUrl,
                contentDescription = player.name,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (isFocused) 4.dp else 0.dp)
                    .clip(RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
            )
            
            // Player Number Overlay
            if (player.jersey != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaxxOrange)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "#${player.jersey}",
                        color = Color.Black,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        
        Spacer(modifier = Modifier.height(12.dp))
        
        Text(
            text = player.name.uppercase(),
            color = if (isFocused) MaxxOrange else White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = player.position ?: "JOGADOR",
            color = White.copy(alpha = 0.5f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// Helper Composable context extension or just use scope if needed
@Composable
fun rememberCoroutineEffect() = rememberCoroutineScope()
package com.tvmaxx.pro.features.homer

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvmaxx.pro.R
import com.tvmaxx.pro.ui.theme.DarkBackground
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    viewModel: SplashViewModel = viewModel(),
    onNavigateToLogin: () -> Unit,
    onNavigateToHome: () -> Unit
) {
    val alpha = remember { Animatable(0f) }
    val navigationState by viewModel.navigationState.collectAsState()

    // Animação do logo começa imediatamente - não depende de nenhuma chamada de rede
    LaunchedEffect(Unit) {
        alpha.animateTo(1f, animationSpec = tween(1000))
        // Só inicia a verificação da sessão após o logo aparecer
        viewModel.checkSessionAndLogin()
    }

    // Gerencia a navegação baseada no resultado do ViewModel
    LaunchedEffect(navigationState) {
        if (navigationState != SplashNavigationState.Idle) {
            delay(400) // Pequena espera para o logo brilhar
            when (navigationState) {
                SplashNavigationState.NavigateToHome -> onNavigateToHome()
                SplashNavigationState.NavigateToLogin -> onNavigateToLogin()
                else -> {}
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_maxx_player),
            contentDescription = "TV MAXX PRO",
            modifier = Modifier
                .size(180.dp)
                .alpha(alpha.value)
        )
    }
}

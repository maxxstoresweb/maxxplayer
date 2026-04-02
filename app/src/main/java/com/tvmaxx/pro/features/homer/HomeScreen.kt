package com.tvmaxx.pro.features.homer

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tvmaxx.pro.core.base.MaxxPoster
import com.tvmaxx.pro.core.constants.Dimens
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import com.tvmaxx.pro.features.homer.components.HeroSection
import com.tvmaxx.pro.features.homer.components.PlatformRow
import com.tvmaxx.pro.features.homer.components.RankedRow
import com.tvmaxx.pro.features.homer.components.WeatherWidget // Mantido caso queira usar futuramente, mas não renderizado agora
import com.tvmaxx.pro.network.api.Category
import com.tvmaxx.pro.network.api.ContentItem
import com.tvmaxx.pro.features.homer.components.StandardCategoryRow
import com.tvmaxx.pro.features.homer.components.StandardWideCategoryRow
import com.tvmaxx.pro.ui.theme.White
import com.tvmaxx.pro.ui.theme.DarkBackground
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = viewModel(),
    onItemSelect: (ContentItem) -> Unit,
    onPlatformSelect: (String) -> Unit
) {
    val categories = viewModel.categories.collectAsState().value
    val heroItems = viewModel.heroItems.collectAsState().value
    val errorMessage = viewModel.errorMessage.collectAsState().value
    var showExitDialog by remember { mutableStateOf(false) }
    
    // Forçar recarregamento se categorias estiverem vazias ao entrar (segurança pós-login)
    LaunchedEffect(Unit) {
        if (categories.isEmpty() && !viewModel.isLoading.value) {
            viewModel.loadHomeData()
        }
    }
    
    // CORREÇÃO: Recarregar ao voltar do background (onResume)
    val lifecycleOwner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                if (categories.isEmpty() && !viewModel.isLoading.value) {
                    viewModel.loadHomeData()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    
    // Interceptar BACK para mostrar dialog de saída
    androidx.activity.compose.BackHandler {
        showExitDialog = true
    }

    Box(modifier = Modifier.fillMaxSize().background(com.tvmaxx.pro.ui.theme.DarkBackground)) {
        // Fundo premium estilo Next TV: Backdrop do item focado ou do primeiro item de destaque (Hero)
        val focusedItem = com.tvmaxx.pro.features.homer.components.GlobalFocusManager.focusedItem.collectAsState().value
        val backdropUrl = focusedItem?.backdropUrl ?: heroItems.firstOrNull()?.backdropUrl
        com.tvmaxx.pro.components.BackgroundManager(backdropUrl = backdropUrl)

        val isLoading = viewModel.isLoading.collectAsState().value
        if (isLoading && categories.isEmpty() && heroItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                androidx.compose.material3.CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        } else if (errorMessage != null) {
            // --- ESTADO DE ERRO OU VAZIO ---
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.material3.Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.Warning,
                        contentDescription = "Erro",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(64.dp).padding(bottom = 16.dp)
                    )
                    Text(
                        text = errorMessage,
                        color = White.copy(alpha = 0.8f),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Medium,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 48.dp)
                    )
                }
            }
        } else {
            // 1. HERO SECTION (Sempre visível na Home)
            if (heroItems.isNotEmpty()) {
            HeroSection(
                items = heroItems,
                onItemSelect = onItemSelect, // ✅ Agora o Hero tem ação
                onPlatformSelect = onPlatformSelect,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // 📺 LISTA DE CONTEÚDE - Respeitando a ordem do ViewModel (igual ao MAXX PRO)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(top = 100.dp),
            contentPadding = PaddingValues(
                top = if (heroItems.isEmpty()) 0.dp else 360.dp,
                bottom = 120.dp
            ),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Renderizar todas as categorias na ordem exata que o ViewModel definiu
            items(categories, key = { it.id }) { category ->
                when {
                    category.id == "history" -> {
                        StandardWideCategoryRow(category = category, onItemSelect = onItemSelect, onFocusItem = { com.tvmaxx.pro.features.homer.components.GlobalFocusManager.updateFocus(it) })
                    }
                    category.id == "platforms_entry" -> {
                        // Fileira de Ícones (Canais de Streaming) - NEXT TV STYLE
                        Column(modifier = Modifier.padding(bottom = 16.dp)) {
                            Text(
                                text = "Canais de Streaming",
                                color = com.tvmaxx.pro.ui.theme.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 60.dp, bottom = 14.dp)
                            )
                            PlatformRow(onPlatformClick = onPlatformSelect)
                        }
                    }
                    category.id.startsWith("top_10") -> {
                        // Fileiras estilo MAXX PRO: Título em minusculas + numbered
                        RankedRow(category = category, onItemSelect = onItemSelect, onFocusItem = { com.tvmaxx.pro.features.homer.components.GlobalFocusManager.updateFocus(it) })
                    }
                    else -> {
                        StandardCategoryRow(category = category, onItemSelect = onItemSelect, onFocusItem = { com.tvmaxx.pro.features.homer.components.GlobalFocusManager.updateFocus(it) })
                    }
                }
            }

        }

        // ✅ NOVO: Máscara de Desvanecimento Superior (DCS Style)
        // Faz com que os cards desapareçam suavemente antes de chegarem ao TopNav
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp) // Cobre o TopNav (85dp) + um respiro de fade
                .align(Alignment.TopCenter)
                .background(
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        0.0f to Color(0xFF050505), // Preto sólido no topo
                        0.6f to Color(0xFF050505).copy(alpha = 0.8f),
                        1.0f to Color.Transparent // Transparente para deixar os cards visíveis embaixo
                    )
                )
        )
        
        // Dialog de confirmação de saída (MAXX PRO Style)
        if (showExitDialog) {
            ExitConfirmationDialog(
                onConfirm = {
                    // Sair do app
                    android.os.Process.killProcess(android.os.Process.myPid())
                },
                onDismiss = { showExitDialog = false }
            )
        }
    }
    }
}

@Composable
fun ExitConfirmationDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Sair do App",
                color = White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "Deseja realmente sair do TV MAXX PRO?",
                color = White.copy(alpha = 0.8f),
                fontSize = 16.sp
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = onConfirm,
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text("SIM", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = onDismiss,
                colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                    contentColor = White
                )
            ) {
                Text("NÃO", fontWeight = FontWeight.Bold)
            }
        },
        containerColor = Color(0xFF1A1A1A),
        tonalElevation = 8.dp
    )
}

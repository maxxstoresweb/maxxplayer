package com.mplayer.pro.features.homer.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.mplayer.pro.core.branding.LocalDynamicColors
import com.mplayer.pro.core.constants.ImageUrls
import com.mplayer.pro.features.homer.HomeContext
import com.mplayer.pro.network.api.BrandingConfig
import com.mplayer.pro.network.repository.MaxxControlRepository
import com.mplayer.pro.ui.theme.White
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.kodein.di.direct
import org.kodein.di.instance
import com.mplayer.pro.MaxxApplication
import androidx.compose.foundation.shape.RoundedCornerShape

/**
 * ContextualLoading — Loading contextual por HomeContext (NORMAL/KIDS/ANIME).
 *
 * Substitui o bloco fixo "Carregando Home..." do HomeScreen.kt (linhas 88-117).
 * Reaproveita a infraestrutura existente: Box full-screen, CircularProgressIndicator,
 * mas parametriza mensagem, logo, cores e animação por contexto.
 *
 * Regras:
 * - NORMAL: mensagem original, logo do painel/fallback, cor dc.accent
 * - KIDS: "Preparando o MAXX Kids...", logo Kids Cloudinary, roxo #8B5CF6 + turquesa/amarelo
 * - ANIME: "Preparando o MAXX Anime...", logo Anime Cloudinary, violeta/magenta/azul
 * - Logo centralizada, proporção preservada, fallback gracioso
 * - Animação suave de entrada/saída (fade + scale)
 * - Sem atrasos artificiais, sem porcentagens fictícias
 * - Mínimo 800ms de exibição para garantir visibilidade
 */
@Composable
fun ContextualLoading(
    homeContext: HomeContext = HomeContext.NORMAL,
    isLoading: Boolean,
    errorMessage: String? = null,
    onRetry: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val dc = LocalDynamicColors.current

    // Branding config para logo do painel (apenas NORMAL)
    var branding by remember { mutableStateOf<BrandingConfig?>(null) }
    LaunchedEffect(Unit) {
        runCatching {
            val repository = MaxxApplication.instance.di.direct.instance<MaxxControlRepository>()
            repository.getBranding().getOrNull()
        }.getOrNull()?.let { branding = it }
    }

    // Configuração por contexto
    val loadingConfig = when (homeContext) {
        HomeContext.NORMAL -> {
            val logo = resolveTopNavAssetUrl(branding?.logo_url) ?: ImageUrls.LOGO
            LoadingConfig("Carregando Home...", logo, dc.accent, White, dc.background)
        }
        HomeContext.KIDS -> {
            val kidsLogo = "https://res.cloudinary.com/l63b6h8x/image/upload/v1792854687/logomaxxkids_l71mdt.png"
            LoadingConfig("Preparando o MAXX Kids...", kidsLogo, Color(0xFF8B5CF6), White, Color(0xFF0A0A0A))
        }
        HomeContext.ANIME -> {
            val animeLogo = "https://res.cloudinary.com/l63b6h8x/image/upload/v1792853548/Logo_Anime_Neon_MAXX_op6fyv.png"
            LoadingConfig("Preparando o MAXX Anime...", animeLogo, Color(0xFFBB86FC), White, Color(0xFF0A0A0A))
        }
    }

    val loadingText = loadingConfig.text
    val logoUrl = loadingConfig.logoUrl ?: ""
    val progressColor = loadingConfig.progressColor
    val logoColor = loadingConfig.logoColor
    val bgColor = loadingConfig.bgColor

    // Estado para garantir tempo mínimo de exibição do loading (800ms).
    // CORREÇÃO (2026-10-26): showLoading nasce TRUE quando isLoading já é true no
    // primeiro frame — antes, a animação começava em alpha=0 (targetValue de estado
    // recém-criado) e, se o catálogo carregava rápido, o loading sumia antes de
    // qualquer frame visível ("loading nunca aparece").
    var showLoading by remember { mutableStateOf(isLoading) }
    LaunchedEffect(isLoading) {
        if (isLoading) {
            showLoading = true
        } else {
            // Aguarda 800ms antes de esconder para garantir visibilidade
            delay(800)
            showLoading = false
        }
    }

    val shouldShow = showLoading || (errorMessage?.isNotBlank() == true)
    if (!shouldShow) return

    // Animação de entrada suave (fade + scale)
    val alpha by animateFloatAsState(targetValue = if (showLoading) 1f else 0f, label = "loadingAlpha", animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f))
    val scale by animateFloatAsState(targetValue = if (showLoading) 1f else 0.95f, label = "loadingScale", animationSpec = spring(dampingRatio = 0.7f, stiffness = 400f))

    Box(
        modifier = modifier
            .fillMaxSize()
            .zIndex(100f)
            .graphicsLayer(alpha = alpha, scaleX = scale, scaleY = scale)
            .background(bgColor),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Logo contextual centralizada com cores originais preservadas (sem ColorFilter destrutivo)
            AsyncImage(
                model = logoUrl,
                contentDescription = null,
                modifier = Modifier
                    .widthIn(max = 320.dp)
                    .heightIn(max = 180.dp),
                contentScale = ContentScale.Fit
            )

            if (showLoading) {
                // Indicador de carregamento
                CircularProgressIndicator(
                    color = progressColor,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(48.dp)
                )

                // Mensagem contextual
                Text(
                    text = loadingText,
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
            }

            if (errorMessage?.isNotBlank() == true) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Erro ao carregar",
                        color = dc.accent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = errorMessage!!,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 16.sp,
                        textAlign = TextAlign.Center
                    )
                    Box(
                        modifier = Modifier
                            .border(1.dp, dc.accent, RoundedCornerShape(16.dp))
                            .background(dc.accent.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                            .clickable { onRetry() }
                            .padding(horizontal = 26.dp, vertical = 14.dp)
                    ) {
                        Text(
                            text = "Tentar novamente",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

private data class LoadingConfig(
    val text: String,
    val logoUrl: String,
    val progressColor: Color,
    val logoColor: Color,
    val bgColor: Color
)

// Helper para resolver URL da logo (copiado do TopNav.kt)
private fun resolveTopNavAssetUrl(url: String?): String? =
    url?.takeIf { it.isNotBlank() }?.let {
        if (it.startsWith("http://", ignoreCase = true) || it.startsWith("https://", ignoreCase = true) || it.startsWith("file://", ignoreCase = true)) {
            it
        } else {
            "https://maxxcontrol.com.br$it"
        }
    }
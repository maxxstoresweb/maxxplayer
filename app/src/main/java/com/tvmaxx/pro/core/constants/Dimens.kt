package com.tvmaxx.pro.core.constants

import androidx.compose.ui.unit.dp

/**
 * Dimensões ajustadas para TV 720p (1280×720)
 * Medidos diretamente do MAXX PRO APK via análise ADB em 192.168.100.40
 */
object Dimens {
    // 🎬 Pôster vertical (Catálogos IPTV: Últimos filmes, categorias)
    val PosterWidth = 130.dp
    val PosterHeight = 195.dp

    // 🏆 Card landscape (RankedRow: Top 10 TMDB)
    val CardWidth = 280.dp
    val CardHeight = 160.dp

    // 🏙️ Layout geral (Compacto conforme solicitado para 1080p)
    val PagePadding = 40.dp       // Margem lateral do MAXX PRO
    val RowSpacing = 12.dp         // Espaço entre cards na mesma linha (AUMENTADO para respiro DCS)
    val RowTitlePadding = 8.dp    // Espaço entre título da row e os cards
    val SectionSpacing = 24.dp    // Espaço entre linhas/seções diferentes (AUMENTADO)
    val FocusScale = 1.08f        // Zoom levemente maior para TV
    val CornerRadius = 12.dp

    // Constantes p/ FeaturedScreen
    val FeaturedCardWidth = 140.dp
    val FeaturedCardHeight = 200.dp
    val TrendingCardWidth = 160.dp
    val TrendingCardHeight = 230.dp
}


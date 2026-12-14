package com.mplayer.pro.features.tv.components

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp

/**
 * Larguras resolvidas para as 3 colunas do MaxxDashboard em qualquer instante da transicao.
 * Invariante garantida: sidebarWidth + contentWidth + detailsWidth == screenWidth.
 */
data class LiveTvColumnWidths(
    val sidebarWidth: Dp,
    val contentWidth: Dp,
    val detailsWidth: Dp
)

/**
 * Politica compartilhada de redistribuicao de espaco para TODAS as categorias da Live TV.
 *
 * Baseline congelado: 1280dp (XPLUS_V3 e MXQ Pro a 160dpi):
 * - Expandida (progress = 1f): 426.7dp | 426.7dp | 426.7dp (paridade 100% com layout anterior)
 * - Compacta (progress = 0f):
 *   - JOGOS DO DIA (isGamesMode):     88dp | ~560dp | ~632dp
 *   - Canais com EPG aberto (EPG):    88dp | ~460dp | ~732dp
 *   - Canais navegando (CHANNELS):    88dp | ~500dp | ~692dp (mais video ao vivo visivel)
 */
object LiveTvCategoryLayoutPolicy {

    val COLLAPSED_SIDEBAR_TARGET_WIDTH: Dp = 88.dp

    fun calculateColumnWidths(
        screenWidth: Dp,
        isGamesMode: Boolean,
        activePane: DashboardPane,
        sidebarProgress: Float
    ): LiveTvColumnWidths {
        val safeScreen = screenWidth.coerceAtLeast(320.dp)
        val p = sidebarProgress.coerceIn(0f, 1f)

        val expandedSidebar = safeScreen / 3f
        val expandedContent = safeScreen / 3f

        val collapsedSidebar = COLLAPSED_SIDEBAR_TARGET_WIDTH.coerceAtMost(safeScreen * 0.14f)
        val remainingCollapsed = (safeScreen - collapsedSidebar).coerceAtLeast(0.dp)

        val collapsedContentFraction = when {
            isGamesMode -> 0.47f
            activePane == DashboardPane.EPG -> 0.386f
            else -> 0.42f
        }
        val collapsedContent = remainingCollapsed * collapsedContentFraction

        val sidebarWidth = lerp(collapsedSidebar, expandedSidebar, p)
        val contentWidth = lerp(collapsedContent, expandedContent, p)
        val detailsWidth = (safeScreen - sidebarWidth - contentWidth).coerceAtLeast(0.dp)

        return LiveTvColumnWidths(
            sidebarWidth = sidebarWidth,
            contentWidth = contentWidth,
            detailsWidth = detailsWidth
        )
    }

    /**
     * Opacidade dos nomes das categorias durante a animacao.
     * Desaparece antes de atingir a largura compacta para evitar truncamento visual feio.
     */
    fun labelAlphaFor(sidebarProgress: Float): Float =
        ((sidebarProgress.coerceIn(0f, 1f) - 0.35f) / 0.65f).coerceIn(0f, 1f)

    /**
     * Opacidade do emblema compacto no topo (inverso do banner largo).
     */
    fun compactEmblemAlphaFor(sidebarProgress: Float): Float =
        (1f - ((sidebarProgress.coerceIn(0f, 1f) - 0.20f) / 0.50f)).coerceIn(0f, 1f)
}

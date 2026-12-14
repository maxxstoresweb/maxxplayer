package com.mplayer.pro.features.tv.components

/**
 * Painel ativo no MaxxDashboard de 3 colunas da Live TV.
 * Usado para dirigir de forma deterministica o foco DPAD e a expansao do menu lateral.
 */
enum class DashboardPane {
    CATEGORIES,
    CHANNELS,
    EPG
}

/**
 * Estado visual da barra lateral de categorias (compartilhado entre todas as categorias).
 */
enum class SidebarMode {
    EXPANDED,
    COLLAPSED
}

/**
 * Acao deterministica ao pressionar BACK dentro do MaxxDashboard.
 */
sealed class DashboardBackAction {
    data class MoveToPane(val targetPane: DashboardPane) : DashboardBackAction()
    data object TriggerExitConfirmation : DashboardBackAction()
}

/**
 * Resultado da tentativa de entrar no conteudo (DPAD_RIGHT / DPAD_CENTER) a partir de uma categoria.
 */
enum class CategoryEnterResult {
    OPEN_ADULT_PIN,
    OPEN_SEARCH,
    STAY_IN_CATEGORIES_EMPTY,
    ENTER_CONTENT
}

fun sidebarModeFor(pane: DashboardPane): SidebarMode =
    if (pane == DashboardPane.CATEGORIES) SidebarMode.EXPANDED else SidebarMode.COLLAPSED

fun isSidebarExpandedFor(pane: DashboardPane): Boolean =
    pane == DashboardPane.CATEGORIES

/**
 * Politica hierarquica de BACK aprovada para o MaxxDashboard:
 * - Coluna 3 (EPG / Detalhes): retorna para Coluna 2 (CHANNELS), mantendo o menu compacto.
 * - Coluna 2 (CHANNELS / Jogos): retorna para Coluna 1 (CATEGORIES), expandindo o menu.
 * - Coluna 1 (CATEGORIES): preserva o comportamento atual de confirmacao de saida (double-back).
 */
fun resolveDashboardBackAction(currentPane: DashboardPane): DashboardBackAction = when (currentPane) {
    DashboardPane.EPG -> DashboardBackAction.MoveToPane(DashboardPane.CHANNELS)
    DashboardPane.CHANNELS -> DashboardBackAction.MoveToPane(DashboardPane.CATEGORIES)
    DashboardPane.CATEGORIES -> DashboardBackAction.TriggerExitConfirmation
}

/**
 * Regras de entrada na Coluna 2 a partir de uma categoria na Coluna 1.
 * Evita colapsar o menu ou prender o foco em categorias vazias ou bloqueadas por PIN.
 */
fun resolveCategoryEnterTransition(
    categoryId: String,
    isAdult: Boolean,
    isAdultUnlocked: Boolean,
    hasContent: Boolean
): CategoryEnterResult = when {
    isAdult && !isAdultUnlocked -> CategoryEnterResult.OPEN_ADULT_PIN
    categoryId == "search" -> CategoryEnterResult.OPEN_SEARCH
    !hasContent -> CategoryEnterResult.STAY_IN_CATEGORIES_EMPTY
    else -> CategoryEnterResult.ENTER_CONTENT
}

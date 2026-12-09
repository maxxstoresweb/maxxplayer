package com.mplayer.pro.features.platform

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * PlatformRowRegistry — tradução do `focusAdjacentPlatformRow`
 * (WEB PlatformContentRow.tsx:93-123 e PlatformRankedRow.tsx:93-123).
 *
 * WEB: ao pressionar UP/DOWN num card, procura a row vizinha
 * ([data-platform-row]) e foca o card cujo CENTRO horizontal está mais
 * próximo do centro do card ativo. Se não há row vizinha acima da primeira,
 * o handleHeroReturn (page.tsx:634-651) volta ao HERO_BANNER + scroll topo.
 *
 * ANDROID: as rows registram aqui seu LazyListState e cada card composto
 * registra seu FocusRequester + centerX (em coordenadas de janela).
 * moveVertical() replica a escolha por proximidade horizontal.
 *
 * Residual honesto: cards fora do viewport da row vizinha não estão
 * compostos no LazyRow (virtualização). Nesses casos o registry rola a
 * row alvo até o índice equivalente e então aplica o foco — o Web não
 * virtualiza as rows, então a seleção por posição é sempre exata lá; aqui
 * é exata entre os cards visíveis + fallback por índice.
 */
class PlatformRowRegistry(private val scope: CoroutineScope) {

    class RowEntry(val rowKey: String, val listState: LazyListState) {
        val cards = mutableMapOf<Int, CardEntry>()
    }

    class CardEntry(
        val cardIndex: Int,
        val focusRequester: FocusRequester,
        var centerX: Float
    )

    private val rows = LinkedHashMap<String, RowEntry>()

    /** Foco do hero (WEB setFocus('HERO_BANNER') em handleHeroReturn). */
    var heroFocusRequester: FocusRequester? = null

    /** Chamado quando UP sai da primeira row: scroll topo + foco hero (WEB 649-651). */
    var onHeroReturn: (() -> Unit)? = null

    fun registerRow(rowKey: String, listState: LazyListState) {
        if (!rows.containsKey(rowKey)) rows[rowKey] = RowEntry(rowKey, listState)
    }

    fun unregisterRow(rowKey: String) {
        rows.remove(rowKey)
    }

    fun registerCard(rowKey: String, cardIndex: Int, focusRequester: FocusRequester, centerX: Float) {
        rows[rowKey]?.cards?.put(cardIndex, CardEntry(cardIndex, focusRequester, centerX))
    }

    fun updateCardCenter(rowKey: String, cardIndex: Int, centerX: Float) {
        rows[rowKey]?.cards?.get(cardIndex)?.centerX = centerX
    }

    fun unregisterCard(rowKey: String, cardIndex: Int) {
        rows[rowKey]?.cards?.remove(cardIndex)
    }

    /**
     * WEB focusAdjacentPlatformRow(direction): retorna true se o registry
     * assumiu o movimento (consumiu a tecla), false se deve cair no focus
     * search nativo (ex.: última row descendo).
     */
    fun moveVertical(currentRowKey: String, currentCenterX: Float, directionUp: Boolean): Boolean {
        val order = rows.keys.toList()
        val i = order.indexOf(currentRowKey)
        if (i < 0) return false
        val j = if (directionUp) i - 1 else i + 1

        // WEB handleHeroReturn (page.tsx:634-651): UP na primeira row → hero + topo
        if (directionUp && j < 0) {
            onHeroReturn?.invoke()
            return true
        }
        if (j < 0 || j >= order.size) return false

        val target = rows[order[j]] ?: return false
        val current = rows[currentRowKey]
        val preferredIndex = current?.cards?.values
            ?.minByOrNull { kotlin.math.abs(it.centerX - currentCenterX) }
            ?.cardIndex ?: 0
        if (target.cards.isEmpty()) {
            focusWhenCardIsReady(target, currentCenterX, preferredIndex)
            return true
        }

        // WEB: reduce sobre [data-focus-key] visíveis, min |candidateCenterX - activeCenterX|
        val nearest = target.cards.values.minByOrNull { kotlin.math.abs(it.centerX - currentCenterX) }
            ?: return false

        scope.launch {
            try {
                // Garante que o card alvo está composto antes do requestFocus
                target.listState.animateScrollToItem(nearest.cardIndex)
                nearest.focusRequester.requestFocus()
            } catch (_: Exception) {
            }
        }
        return true
    }

    /**
     * LEFT/RIGHT num card: move o foco para o card vizinho da MESMA row.
     *
     * Por que isto existe (evidência TV Box 2026-09-02): o card focado da
     * primeira linha vira "billboard" expandido (450x253dp) e cobre os cards
     * seguintes; o focus search espacial nativo do Compose não encontra o
     * próximo card e a tecla escapa para o header ("←"). O Web não tem este
     * problema porque lá o billboard é um painel sobreposto e o RIGHT anda
     * pelo array de cards. Aqui andamos por índice no registry:
     * index+1 (RIGHT) / index-1 (LEFT), rolando o LazyRow até compor o alvo.
     *
     * Nas bordas (sem vizinho composto e sem mais itens) devolve false para
     * cair no traversal nativo (LEFT na primeira row → tabs/header, como Web).
     */
    fun moveHorizontal(currentRowKey: String, currentCardIndex: Int, directionRight: Boolean): Boolean {
        android.util.Log.d("MAXX_PLAT", "moveH ENTER row=$currentRowKey idx=$currentCardIndex right=$directionRight known=${rows.keys}")
        val row = rows[currentRowKey] ?: return false
        val targetIndex = if (directionRight) currentCardIndex + 1 else currentCardIndex - 1
        if (targetIndex < 0) return false

        val existing = row.cards[targetIndex]
        if (existing != null) {
            scope.launch {
                val ok = runCatching { existing.focusRequester.requestFocus() }.isSuccess
                android.util.Log.d("MAXX_PLAT", "moveH row=$currentRowKey ->$targetIndex composed ok=$ok")
            }
            return true
        }

        // Card ainda não composto (LazyRow virtualiza): rola até ele e espera registrar.
        val totalItems = row.listState.layoutInfo.totalItemsCount
        if (targetIndex >= totalItems) return false
        scope.launch {
            try {
                row.listState.animateScrollToItem(targetIndex)
            } catch (_: Exception) {
            }
            repeat(10) {
                val candidate = row.cards[targetIndex]
                if (candidate != null) {
                    try {
                        candidate.focusRequester.requestFocus()
                    } catch (_: Exception) {
                    }
                    return@launch
                }
                delay(60)
            }
        }
        return true
    }

    /** Foco HERO_BANNER -> primeira row, equivalente ao fluxo espacial do Web ao pressionar DOWN no banner. */
    fun focusFirstRow(): Boolean {
        val first = rows.values.firstOrNull() ?: return false
        val firstCard = first.cards.values.minByOrNull { it.cardIndex }
        android.util.Log.d("MAXX_PLAT", "focusFirstRow row=${first.rowKey} cards=${first.cards.keys}")
        if (firstCard == null) {
            focusWhenCardIsReady(first, currentCenterX = 0f, preferredIndex = 0)
            return true
        }

        scope.launch {
            try {
                first.listState.animateScrollToItem(firstCard.cardIndex)
                val ok = runCatching { firstCard.focusRequester.requestFocus() }.isSuccess
                android.util.Log.d("MAXX_PLAT", "focusFirstRow reqFocus idx=${firstCard.cardIndex} ok=$ok")
            } catch (_: Exception) {
            }
        }
        return true
    }

    private fun focusWhenCardIsReady(row: RowEntry, currentCenterX: Float, preferredIndex: Int) {
        scope.launch {
            try {
                row.listState.animateScrollToItem(preferredIndex.coerceAtLeast(0))
            } catch (_: Exception) {
            }

            repeat(10) {
                val candidate = if (currentCenterX > 0f) {
                    row.cards.values.minByOrNull { kotlin.math.abs(it.centerX - currentCenterX) }
                } else {
                    row.cards.values.minByOrNull { it.cardIndex }
                }
                if (candidate != null) {
                    try {
                        candidate.focusRequester.requestFocus()
                    } catch (_: Exception) {
                    }
                    return@launch
                }
                delay(60)
            }
        }
    }
}

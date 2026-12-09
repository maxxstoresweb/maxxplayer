package com.mplayer.pro.features.homer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * LazyRowFix — linha horizontal rolável (equivalente ao .rowWrapper da WEB).
 *
 * Fiel ao Web: a row do Web usa padding interno (paddingLeft 60px / paddingRight 60px)
 * que cria respiro no COMEÇO e no FIM da lista, de modo que o primeiro e o último card
 * entram inteiros na tela ao rolar (overflow-x auto + overflow-y visible).
 *
 * Em LazyRow, esse respiro das pontas deve ser feito com `contentPadding` (padding interno do
 * conteúdo), NÃO com Modifier.padding no container — senão o último card fica cortado no canto.
 *
 * @param contentPadding padding interno (start/end de 60dp por padrão) para o 1º e último card respirarem.
 *   Ajuste end = 80dp/90dp se o glow/foco (scale) ainda cortar no canto direito.
 */
@Composable
fun LazyRowFix(
    modifier: Modifier = Modifier,
    state: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(14.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 60.dp, vertical = 4.dp),
    content: LazyListScope.() -> Unit
) {
    LazyRow(
        state = state,
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = contentPadding,
        content = content
    )
}
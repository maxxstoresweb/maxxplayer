package com.mplayer.pro.features.homer

/**
 * HomeContext — K0 (2026-10-22, frente MAXX KIDS t_d48710e3).
 *
 * Contrato de contexto da Home compartilhada. A Home principal (NORMAL) permanece
 * com comportamento e identidade intactos; KIDS (e o futuro ANIME) apenas recorta
 * o universo de conteudo por audiencia, sem duplicar telas nem componentes.
 *
 * Regras (auditoria AUDITORIA-MAXX-KIDS-READONLY-20261022.md):
 *  - NORMAL: exatamente o comportamento atual da Home (default). Zero delta visivel.
 *  - KIDS: somente obras comprovadamente infantis (is_kids=1 / audience=KIDS),
 *    sem exposicao de titulos, imagens, metadados ou recomendacoes adultas ou
 *    desconhecidas; secoes sem dados validos nao renderizam.
 *  - ANIME: reservado para a futura frente MAXX Anime. Nao implementado nesta fase.
 */
enum class HomeContext {
    NORMAL,
    KIDS,
    ANIME;

    val isKids: Boolean get() = this == KIDS
    val isAnime: Boolean get() = this == ANIME
    val isNormal: Boolean get() = this == NORMAL
}

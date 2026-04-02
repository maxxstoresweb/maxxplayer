package com.tvmaxx.pro.features.sports

import com.tvmaxx.pro.features.tv.SmartCategory

/**
 * Categorias de VOD para as telas de Esportes e MAXX Fight
 * Contém IDs reais dos 6 servidores mapeados
 *
 * Servidores:
 *   ultraflex.top | upro1.shop | cdn.primemax.site
 *   bkpac.cc | fivestars.site | z01.shop
 */
object SmartCategorySportsProvider {
    val categories = listOf(

        // ── ⚽ FUTEBOL VOD ────────────────────────────────────────────────────
        SmartCategory(
            id = "sports_soccer",
            label = "⚽ FUTEBOL (VOD)",
            alias = "Futebol VOD",
            iconRes = com.tvmaxx.pro.R.drawable.ic_sports,
            keywords = listOf(
                "futebol", "soccer", "brasileirão", "libertadores", "champions",
                "copa do brasil", "copa america", "world cup", "copa do mundo",
                "bundesliga", "premier league", "la liga", "serie a"
            ),
            serverCategoryIds = emptyList() // filtrado via keywords
        ),

        // ── 🥊 UFC & LUTAS VOD ───────────────────────────────────────────────
        SmartCategory(
            id = "sports_ufc",
            label = "🥊 UFC & LUTAS (VOD)",
            alias = "UFC",
            iconRes = com.tvmaxx.pro.R.drawable.ic_fav,
            keywords = listOf("ufc", "combate", "luta", "mma", "wwe", "bellator", "one championship"),
            serverCategoryIds = listOf(
                "248",   // bkpac.cc       — FILMES | UFC
                "3350",  // ultraflex.top   — UFC
                "142",   // upro1.shop     — UFC & MMA
                "545"    // cdn.primemax   — LUTAS & UFC
            )
        ),

        // ── 🏀 NBA & BASQUETE VOD ────────────────────────────────────────────
        SmartCategory(
            id = "sports_nba",
            label = "🏀 NBA & BASQUETE",
            alias = "NBA",
            iconRes = com.tvmaxx.pro.R.drawable.ic_docs,
            keywords = listOf("nba", "basquete", "basketball"),
            serverCategoryIds = emptyList()
        ),

        // ── 🏎️ FÓRMULA 1 & MOTORSPORT ────────────────────────────────────────
        SmartCategory(
            id = "sports_f1",
            label = "🏎️ FÓRMULA 1",
            alias = "F1",
            iconRes = com.tvmaxx.pro.R.drawable.ic_docs,
            keywords = listOf("formula 1", "f1", "motogp", "motorsport", "nascar"),
            serverCategoryIds = emptyList()
        )
    )
}

/** IDs usados exclusivamente para a tela MAXX FIGHT (UFC/MMA) **/
object SmartCategoryFightProvider {
    val categories = listOf(
        SmartCategory(
            id = "fight_ufc",
            label = "🥊 UFC",
            alias = "UFC",
            iconRes = com.tvmaxx.pro.R.drawable.ic_fav,
            keywords = listOf("ufc"),
            serverCategoryIds = listOf("248", "3350", "142", "545")
        ),
        SmartCategory(
            id = "fight_mma",
            label = "🥋 MMA & COMBATE",
            alias = "MMA",
            iconRes = com.tvmaxx.pro.R.drawable.ic_fav,
            keywords = listOf("mma", "combate", "luta", "fight", "bellator", "one championship"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "fight_wwe",
            label = "💪 WWE & WRESTLING",
            alias = "WWE",
            iconRes = com.tvmaxx.pro.R.drawable.ic_fav,
            keywords = listOf("wwe", "wrestling", "raw", "smackdown", "aew"),
            serverCategoryIds = emptyList()
        )
    )
}

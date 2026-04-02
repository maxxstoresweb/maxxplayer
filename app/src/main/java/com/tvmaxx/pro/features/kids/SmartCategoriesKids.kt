package com.tvmaxx.pro.features.kids

import com.tvmaxx.pro.features.tv.SmartCategory

/**
 * Categorias Kids organizadas para a tela MAXX KIDS
 * Mapeia VODs de todos os 6 servidores IPTV
 *
 * Servidores: bkpac.cc | ultraflex.top | upro1.shop
 *             fivestars.site | z01.shop | cdn.primemax.site
 */
object SmartCategoryKidsProvider {

    // ── SÉRIES KIDS (LazyRow superior) (Filtrados por Títulos Específicos) ────
    val seriesCategories = listOf(
        SmartCategory(
            id = "kids_series_populares",
            label = "🌟 KIDS MAIS POPULARES",
            alias = "Populares",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf(
                "peppa pig", "peppa", "patrulha canina", "paw patrol",
                "bob esponja", "spongebob", "cocomelon", "baby shark",
                "masha e o urso", "masha", "pocoyo", "bluey"
            ),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "kids_series_educativo",
            label = "🎓 KIDS EDUCATIVOS",
            alias = "Educativo",
            iconRes = com.tvmaxx.pro.R.drawable.ic_docs,
            keywords = listOf(
                "dora aventureira", "dora", "vila sésamo", "sesame",
                "blippi", "word party", "sid the science", "storybots",
                "numberblocks", "alphablocks", "discovery kids"
            ),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "kids_series_classicos",
            label = "🧸 CLÁSSICOS INFANTIS",
            alias = "Clássicos",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf(
                "tom e jerry", "tom & jerry", "scooby-doo", "scooby doo",
                "looney tunes", "smurfs", "garfield", "he-man", "thundercats",
                "pica pau", "pica-pau"
            ),
            serverCategoryIds = emptyList()
        )
    )

    // ── FILMES KIDS ───────────────────────────────────────────────────────────
    val filmesCategories = listOf(
        SmartCategory(
            id = "kids_filmes_animacao",
            label = "🎬 FILMES ANIMAÇÃO",
            alias = "Filmes Kids",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("animação", "animation", "animado", "infantil", "kids", "desenho"),
            serverCategoryIds = listOf(
                "27", "176",    // bkpac.cc
                "3924", "3915", // ultraflex.top
                "929", "920",   // upro1.shop
                "50", "136",    // fivestars.site
                "140", "157",   // z01.shop
                "239", "542"    // cdn.primemax.site
            )
        ),
        SmartCategory(
            id = "kids_filmes_disney",
            label = "🏰 DISNEY FILMES",
            alias = "Disney",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf("disney", "pixar", "frozen", "moana", "encanto", "luca"),
            serverCategoryIds = listOf(
                "176",        // bkpac.cc
                "3915",       // ultraflex.top
                "920",        // upro1.shop
                "136",        // fivestars.site
                "157",        // z01.shop
                "8052", "542" // cdn.primemax.site
            )
        ),
        SmartCategory(
            id = "kids_filmes_hp",
            label = "⚡ HARRY POTTER",
            alias = "Harry Potter",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("harry potter", "magia", "hogwarts"),
            serverCategoryIds = listOf("135", "3968", "973", "8041")
        ),
        SmartCategory(
            id = "kids_filmes_aventura",
            label = "🗺️ AVENTURAS",
            alias = "Aventuras",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("aventura", "adventure", "ação", "heroi", "super"),
            serverCategoryIds = emptyList()
        )
    )

    // ── 24H KIDS (Canais ao vivo infantis) ────────────────────────────────────
    val liveCategories = listOf(
        SmartCategory(
            id = "kids_live_channels",
            label = "📺 AO VIVO INFANTIL",
            alias = "Ao Vivo Kids",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf(
                "disney channel", "nick", "cartoon", "discovery kids", "gloob",
                "toon", "boomerang", "infantil", "kids", "criança", "crianca"
            ),
            serverCategoryIds = listOf(
                "12",         // ultraflex.top — INFANTIS
                "74",         // upro1.shop — INFANTIL
                "496", "497", // cdn.primemax — INFANTIS, DESENHOS
                "88",         // bkpac.cc — Infantil
                "17",         // fivestars.site — Infantis
                "20"          // z01.shop — INFANTIL
            )
        ),
        SmartCategory(
            id = "kids_24h_desenhos",
            label = "🕒 24H DESENHOS",
            alias = "24H Kids",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf(
                "24h desenhos", "24h kids", "24h infantil",
                "peppa 24", "bob esponja 24", "chaves 24", "24 horas"
            ),
            serverCategoryIds = listOf(
                "16",         // ultraflex.top
                "87",         // upro1.shop
                "521", "525", // cdn.primemax
                "180",        // bkpac.cc
                "128", "177", "181" // fivestars.site
            )
        )
    )

    /** Todas as categorias combinadas */
    val allCategories = seriesCategories + filmesCategories + liveCategories
}

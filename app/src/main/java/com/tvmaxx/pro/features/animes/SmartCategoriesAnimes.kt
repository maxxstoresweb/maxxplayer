package com.tvmaxx.pro.features.animes

import com.tvmaxx.pro.features.tv.SmartCategory

/**
 * Categorias de Anime para a tela MAXX ANIME
 * Organizadas por tipo: Séries, Filmes, Gêneros, Live/24H
 *
 * Servidores: bkpac.cc | ultraflex.top | upro1.shop
 *             fivestars.site | z01.shop | cdn.primemax.site
 */
object SmartCategoryAnimesProvider {

    // ── SÉRIES ANIME ──────────────────────────────────────────────────────────
    val seriesCategories = listOf(
        SmartCategory(
            id = "anime_geral",
            label = "🍥 ANIMES",
            alias = "Animes",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("anime", "animes"),
            serverCategoryIds = listOf(
                "111",        // bkpac.cc
                "4033",       // ultraflex.top
                "1038",       // upro1.shop
                "51",         // fivestars.site
                "119", "131", // z01.shop
                "261", "28"   // cdn.primemax.site
            )
        ),
        SmartCategory(
            id = "anime_crunchyroll",
            label = "🟧 CRUNCHYROLL",
            alias = "Crunchyroll",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("crunchyroll"),
            serverCategoryIds = listOf(
                "221",        // bkpac.cc
                "4023",       // ultraflex.top
                "1028",       // upro1.shop
                "142", "155", // fivestars.site
                "146",        // z01.shop
                "244", "367", "540" // cdn.primemax.site
            )
        ),
        SmartCategory(
            id = "anime_doramas",
            label = "🇰🇷 DORAMAS",
            alias = "Doramas",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("dorama", "doramas", "k-drama", "coreana"),
            serverCategoryIds = listOf(
                "118",        // bkpac.cc
                "4028",       // ultraflex.top
                "1033",       // upro1.shop
                "98",         // fivestars.site
                "229",        // z01.shop
                "268", "270", "273", "8084", "8032" // cdn.primemax.site
            )
        )
    )

    // ── FILMES ANIME ──────────────────────────────────────────────────────────
    val filmesCategories = listOf(
        SmartCategory(
            id = "anime_filmes",
            label = "🎬 FILMES ANIME",
            alias = "Filmes",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("anime", "animes", "animação japonesa"),
            serverCategoryIds = listOf("111", "4033", "1038", "51", "119", "261")
        ),
        SmartCategory(
            id = "anime_filmes_ghibli",
            label = "🌿 STUDIO GHIBLI",
            alias = "Ghibli",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("ghibli", "miyazaki", "totoro", "spirited"),
            serverCategoryIds = emptyList()
        )
    )

    // ── GÊNEROS ANIME ─────────────────────────────────────────────────────────
    // ── GÊNEROS / COLEÇÕES ANIME (Filtrados por Títulos Específicos) ──────────
    val genreCategories = listOf(
        SmartCategory(
            id = "anime_gigantes",
            label = "🏔️ GIGANTES DO ANIME",
            alias = "Gigantes",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf(
                "attack on titan", "shingeki", "one piece", "naruto", "shippuden",
                "dragon ball super", "death note", "hunter x hunter",
                "fullmetal alchemist", "jojo", "pokemon", "pokémon"
            ),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "anime_trending",
            label = "🚀 EM ALTA (TRENDING)",
            alias = "Trending",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf(
                "jujutsu kaisen", "demon slayer", "kimetsu", "chainsaw man",
                "solo leveling", "my hero academia", "boku no hero", "black clover",
                "dr. stone", "tokyo ghoul", "sword art online", "sao",
                "seven deadly sins", "nanatsu"
            ),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "anime_famosos",
            label = "⭐ CLÁSSICOS & FAMOSOS",
            alias = "Famosos",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf(
                "bleach", "haikyuu", "haikyu", "fairy tail", "vinland saga",
                "spy x family", "spy family", "blue lock", "oshi no ko", "steins gate"
            ),
            serverCategoryIds = emptyList()
        )
    )

    // ── CANAIS ANIME AO VIVO / 24H ───────────────────────────────────────────
    val liveCategories = listOf(
        SmartCategory(
            id = "anime_24h",
            label = "📺 24H ANIMES",
            alias = "24H Anime",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("24h anime", "24h animes", "anime 24"),
            serverCategoryIds = listOf(
                "16",         // ultraflex.top — 24H Animes
                "87",         // upro1.shop — 24H
                "521",        // cdn.primemax
                "180",        // bkpac.cc
                "128"         // fivestars.site
            )
        )
    )

    /** Todas combinadas */
    val allCategories = seriesCategories + filmesCategories + genreCategories + liveCategories
}

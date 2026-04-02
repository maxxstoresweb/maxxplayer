package com.tvmaxx.pro.features.series

import com.tvmaxx.pro.features.tv.SmartCategory

object SmartCategorySeriesProvider {
    val categories = listOf(
        // ── Tendências e Destaques ───────────────────────────────────────────
        SmartCategory(
            id = "series_trending",
            label = "EM ALTA",
            alias = "Em Alta",
            iconRes = com.tvmaxx.pro.R.drawable.ic_fav,
            keywords = listOf("em alta", "tendências", "populares", "top"),
            serverCategoryIds = listOf("204", "4018", "1023", "233", "8035") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_subbed",
            label = "LEGENDADAS",
            alias = "Legendadas",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("legendada", "legendadas", "sub"),
            serverCategoryIds = listOf("169", "4039", "1044", "235", "259", "8074", "535") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_4k",
            label = "SÉRIES 4K",
            alias = "4K",
            iconRes = com.tvmaxx.pro.R.drawable.ic_uhd,
            keywords = listOf("4k", "uhd", "2160p"),
            serverCategoryIds = listOf("167") // bkpac.cc - Séries | 4K - Alta Definição
        ),

        // ── Plataformas de Streaming ─────────────────────────────────────────
        SmartCategory(
            id = "series_netflix",
            label = "NETFLIX",
            alias = "Netflix",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("netflix"),
            serverCategoryIds = listOf("105", "4019", "1024", "85", "161", "263", "546") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_prime",
            label = "PRIME VIDEO",
            alias = "Prime",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("prime", "amazon"),
            serverCategoryIds = listOf("106", "4022", "1027", "94", "152", "237", "262", "537") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_max",
            label = "HBO MAX",
            alias = "Max",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("hbo", "max"),
            serverCategoryIds = listOf("116", "4026", "1031", "89", "160", "241", "265", "545") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_disney",
            label = "DISNEY+",
            alias = "Disney",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf("disney", "pixar", "marvel", "star wars"),
            serverCategoryIds = listOf("107", "4027", "1032", "87", "110", "157", "230", "542") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_star",
            label = "STAR+",
            alias = "Star+",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("star+", "star plus"),
            serverCategoryIds = listOf("120", "4037", "1042", "96") // bkpac, ultraflex, upro1, fivestars
        ),
        SmartCategory(
            id = "series_paramount",
            label = "PARAMOUNT+",
            alias = "Paramount+",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("paramount", "paramount+"),
            serverCategoryIds = listOf("115", "4021", "1026", "92", "162", "260", "547") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_apple",
            label = "APPLE TV+",
            alias = "Apple",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("apple tv", "apple"),
            serverCategoryIds = listOf("119", "4020", "1025", "84", "153", "245", "538") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_globoplay",
            label = "GLOBOPLAY",
            alias = "Globoplay",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("globoplay", "globo"),
            serverCategoryIds = listOf("109", "4025", "1030", "88", "158", "264", "543") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_looke",
            label = "LOOKE",
            alias = "Looke",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("looke"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "series_oldflix",
            label = "OLDFLIX",
            alias = "Oldflix",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("oldflix"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "series_univer",
            label = "UNIVER VÍDEO",
            alias = "Univer",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("univer"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "series_lionsgate",
            label = "LIONSGATE+",
            alias = "Lionsgate",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("lionsgate"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "series_claro",
            label = "CLARO",
            alias = "Claro",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("claro"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "series_mubi",
            label = "MUBI",
            alias = "MUBI",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("mubi"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "series_googleplay",
            label = "GOOGLE PLAY",
            alias = "Google Play",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("google play"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "series_mgm",
            label = "MGM+",
            alias = "MGM+",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("mgm"),
            serverCategoryIds = emptyList()
        ),

        // ── Gêneros & Específicos ────────────────────────────────────────────
        SmartCategory(
            id = "series_novelas",
            label = "NOVELAS",
            alias = "Novelas",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("novela", "novelas", "brasileiras", "mexicanas", "turcas"),
            serverCategoryIds = listOf("80", "149", "108", "205", "4030", "4031", "4029", "1035", "1036", "1034", "117", "120", "127", "234", "269", "271", "272", "258", "274", "236", "467", "8033", "8034") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_animes",
            label = "ANIMES",
            alias = "Animes",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("anime", "animes", "crunchyroll"),
            serverCategoryIds = listOf("111", "221", "4033", "4023", "1038", "1028", "119", "155", "261", "244", "540") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_doramas",
            label = "DORAMAS",
            alias = "Doramas",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("dorama", "doramas", "coreana"),
            serverCategoryIds = listOf("118", "4028", "1033", "98", "229", "268", "270", "273", "8084", "8032") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "series_kids",
            label = "ANIMAÇÕES E DESENHOS",
            alias = "Animação",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf("animação", "infantil", "kids", "desenho"),
            serverCategoryIds = listOf("112", "4038", "1043", "100", "257", "239") // bkpac, ultraflex, upro1, fivestars, z01
        ),
        SmartCategory(
            id = "series_docs",
            label = "DOCUMENTÁRIOS",
            alias = "Docs",
            iconRes = com.tvmaxx.pro.R.drawable.ic_docs,
            keywords = listOf("documentário", "docs", "história"),
            serverCategoryIds = listOf("121", "4024", "1029", "86", "106", "156", "251") // bkpac, ultraflex, upro1, fivestars, z01
        ),
        
        // ── 🔞 Adultos ───────────────────────────────────────────────────────
        SmartCategory(
            id = "series_adults",
            label = "🔞 SÉRIES ADULTAS",
            alias = "Adultos",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("adulto", "+18", "xxx", "wave"),
            isAdult = true,
            serverCategoryIds = emptyList()
        )
    )
}

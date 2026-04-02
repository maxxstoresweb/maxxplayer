package com.tvmaxx.pro.features.vod

import com.tvmaxx.pro.features.tv.SmartCategory

object SmartCategoryVodProvider {
    val categories = listOf(
        // ── Tendências e Lançamentos ─────────────────────────────────────────
        SmartCategory(
            id = "vod_trending",
            label = "EM ALTA",
            alias = "Em Alta",
            iconRes = com.tvmaxx.pro.R.drawable.ic_fav,
            keywords = listOf("em alta", "tendências", "populares", "top"),
            serverCategoryIds = listOf("203") // bkpac.cc - FILMES | EM ALTA
        ),
        SmartCategory(
            id = "vod_releases",
            label = "LANÇAMENTOS",
            alias = "Lançamentos",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("lançamentos", "2026", "2025", "2024", "cinema"),
            serverCategoryIds = listOf("247", "218", "226", "227", "28", "3909", "3910", "3942", "914", "915", "947", "44", "45", "46", "47", "48", "160", "161", "162", "135", "147", "149", "159", "534", "8036", "8081", "8037", "4", "416", "8038") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_4k",
            label = "FILMES 4K",
            alias = "4K",
            iconRes = com.tvmaxx.pro.R.drawable.ic_uhd,
            keywords = listOf("4k", "uhd", "2160p"),
            serverCategoryIds = listOf("98") // bkpac.cc - FILMES | 4K
        ),

        // ── Plataformas de Streaming ─────────────────────────────────────────
        SmartCategory(
            id = "vod_netflix",
            label = "NETFLIX",
            alias = "Netflix",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("netflix"),
            serverCategoryIds = listOf("172", "3913", "918", "140", "142", "355") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_prime",
            label = "PRIME VIDEO",
            alias = "Prime",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("prime", "amazon"),
            serverCategoryIds = listOf("173", "3916", "921", "133", "143", "121", "350", "364") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_max",
            label = "HBO MAX",
            alias = "Max",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("hbo", "max"),
            serverCategoryIds = listOf("174", "3919", "924", "139", "127", "352") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_disney",
            label = "DISNEY+",
            alias = "Disney",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf("disney", "pixar", "marvel", "star wars"),
            serverCategoryIds = listOf("176", "36", "236", "3915", "1054", "920", "987", "1009", "136", "81", "123", "354", "405", "8052", "8049") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_globoplay",
            label = "NACIONAIS / GLOBOPLAY",
            alias = "Globoplay",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("globoplay", "globo", "nacionais", "nacional"),
            serverCategoryIds = listOf("178", "37", "3918", "3936", "923", "941", "137", "64", "134", "177", "361", "23") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_paramount",
            label = "PARAMOUNT+",
            alias = "Paramount",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("paramount"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_apple",
            label = "APPLE TV+",
            alias = "Apple TV",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("apple"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_crunchyroll",
            label = "CRUNCHYROLL",
            alias = "Crunchy",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("crunchyroll", "animes filmes"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_looke",
            label = "LOOKE",
            alias = "Looke",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("looke"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_oldflix",
            label = "OLDFLIX",
            alias = "Oldflix",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("oldflix"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_univer",
            label = "UNIVER VÍDEO",
            alias = "Univer",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("univer"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_lionsgate",
            label = "LIONSGATE+",
            alias = "Lionsgate",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("lionsgate"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_claro",
            label = "CLARO",
            alias = "Claro",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("claro"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_mubi",
            label = "MUBI",
            alias = "MUBI",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("mubi"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_googleplay",
            label = "GOOGLE PLAY",
            alias = "Google Play",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("google play"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_mgm",
            label = "MGM+",
            alias = "MGM+",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("mgm"),
            serverCategoryIds = emptyList()
        ),

        // ── Gêneros ──────────────────────────────────────────────────────────
        SmartCategory(
            id = "vod_action",
            label = "AÇÃO & AVENTURA",
            alias = "Ação",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("ação", "aventura", "action"),
            serverCategoryIds = listOf("25", "152", "224", "225", "3923", "3925", "928", "930", "1018", "977", "976", "49", "52", "80", "131", "63", "120", "163", "137", "166", "15", "19", "8042", "8053", "8047") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_comedy",
            label = "COMÉDIA",
            alias = "Comédia",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("comédia", "comedy", "engraçado", "stand-up", "stand up"),
            serverCategoryIds = listOf("29", "228", "3927", "932", "1012", "54", "55", "77", "145", "168", "169", "182", "17", "304", "376") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_horror",
            label = "TERROR & SUSPENSE",
            alias = "Terror",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("terror", "horror", "suspense", "medo"),
            serverCategoryIds = listOf("41", "40", "237", "238", "3940", "3939", "3951", "3967", "945", "944", "956", "972", "68", "67", "139", "181", "180", "138", "25", "26", "8043", "8046", "8045", "8048") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_scifi",
            label = "FANTASIA & FICÇÃO",
            alias = "Ficção",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("fantasia", "ficção", "sci-fi"),
            serverCategoryIds = listOf("32", "135", "240", "3933", "938", "973", "1008", "60", "76", "124", "128", "156", "174", "21", "407", "8041", "8040", "8050") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_drama",
            label = "DRAMA & ROMANCE",
            alias = "Drama",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("drama", "romance"),
            serverCategoryIds = listOf("31", "39", "3930", "3938", "935", "943", "57", "66", "132", "171", "126", "179", "18", "24") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_kids",
            label = "ANIMAÇÃO & INFANTIL",
            alias = "Animação",
            iconRes = com.tvmaxx.pro.R.drawable.ic_kids,
            keywords = listOf("animação", "infantil", "kids", "desenho", "família", "familia"),
            serverCategoryIds = listOf("27", "3924", "929", "50", "62", "140", "150", "164", "176", "412", "22") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_docs",
            label = "DOCUMENTÁRIOS",
            alias = "Docs",
            iconRes = com.tvmaxx.pro.R.drawable.ic_docs,
            keywords = listOf("documentário", "docs", "história"),
            serverCategoryIds = listOf("30", "3929", "934", "58", "133", "153", "172", "136", "305") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        ),
        SmartCategory(
            id = "vod_crime",
            label = "CRIME",
            alias = "Crime",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("crime", "criminal"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_western",
            label = "FAROESTE",
            alias = "Faroeste",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("faroeste", "western"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_war",
            label = "GUERRA",
            alias = "Guerra",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("guerra", "war"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_religion",
            label = "RELIGIOSOS",
            alias = "Religiosos",
            iconRes = com.tvmaxx.pro.R.drawable.ic_docs,
            keywords = listOf("religioso", "religiosos", "gospel", "cristão"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_subbed",
            label = "LEGENDADOS",
            alias = "Legendados",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("legendado", "legendados", "sub"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_shows",
            label = "MÚSICA & SHOWS",
            alias = "Música",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("música", "musical", "shows", "karaoke", "karaokê", "rock in rio"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_classic",
            label = "CLÁSSICOS",
            alias = "Clássicos",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("clássico", "classic", "antigo"),
            serverCategoryIds = emptyList()
        ),
        SmartCategory(
            id = "vod_collections",
            label = "COLEÇÕES & SAGAS",
            alias = "Coleções",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("coleção", "sagas", "box", "franquia", "coletânea"),
            serverCategoryIds = emptyList()
        ),

        // ── 🔞 Adultos ───────────────────────────────────────────────────────
        SmartCategory(
            id = "vod_adults",
            label = "🔞 FILMES ADULTOS",
            alias = "Adultos",
            iconRes = com.tvmaxx.pro.R.drawable.ic_movies,
            keywords = listOf("adulto", "+18", "xxx"),
            isAdult = true,
            serverCategoryIds = listOf("42", "4017", "1022", "82", "149", "275", "158", "185", "233", "366") // bkpac, ultraflex, upro1, fivestars, z01, primemax
        )
    )
}

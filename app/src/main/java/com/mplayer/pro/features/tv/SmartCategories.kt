package com.mplayer.pro.features.tv

data class SmartCategory(
    val id: String,
    val label: String,
    val alias: String,
    val iconRes: Int,
    val keywords: List<String> = emptyList(),
    val isServer: Boolean = false,
    val isAdult: Boolean = false,
    // IDs reais do servidor para filtro direto (sem depender de palavras-chave)
    val serverCategoryIds: List<String> = emptyList(),
    // Palavras-chave que EXCLUEM o canal desta categoria
    val excludeKeywords: List<String> = emptyList()
)

/**
 * Categorias baseadas nos dados REAIS de múltiplos servidores IPTV
 * Servidores: listas Xtream configuradas explicitamente pelo perfil/painel
 * Última atualização: 2026-03-09
 */
object SmartCategoryProvider {
    val categories = listOf(
        // ── Fixas de navegação ───────────────────────────────────────────────
        // Atalho para o sistema de busca global de canais do aplicativo
        SmartCategory("search",    "BUSCAR",        "Buscar",    com.mplayer.pro.R.drawable.ic_all),
        
        // Exibe a lista personalizada de canais marcados como favoritos pelo usuário
        SmartCategory("favorites", "FAVORITOS",     "Favoritos", com.mplayer.pro.R.drawable.ic_fav),
        
        // Mostra a lista completa e bruta de todos os canais de todos os servidores ativos
        SmartCategory("all",       "TODOS CANAIS",  "Todos",     com.mplayer.pro.R.drawable.ic_all),
        
        // Capta eventos e partidas ao vivo programadas pelos servidores nos murais de destaque
        SmartCategory(
            id = "eventos_dia",
            label = "JOGOS DO DIA",
            alias = "Eventos",
            iconRes = com.mplayer.pro.R.drawable.ic_sports,
            keywords = listOf("jogos do", "jogo do", "evento em breve", "partidas de hoje", "gols da rodada", "eventos ao vivo", "pay-per-view", "campeonato", "paulistão", "cariocão", "⚽", "〽️", "premiere", "ppv", "x-sports", "conmebol", "libertadores", "copa do brasil", "brasileirão", "brasileirao", "champions", "uefa", "jogos de hoje", "futebol ao vivo", "sportv", "espn", "band sports", "tnt sports", "cazé", "caze", "canal goat", "nosso futebol", "dazn"),
            excludeKeywords = listOf("fazenda", "bbb", "big brother", "novela", "apple tv", "disney", "netflix", "globoplay", "cine ", "filme", "série", "serie", "infantil", "kids", "adulto", "+18", "xxx")
        ),

        // Mapeia pastas que permitem assistir novamente a programação (Catchup/Playback)
        SmartCategory(
            id = "playback",
            label = "REPLAY",
            alias = "Replay",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("playback", "catchup", "reprise")
        ),

        // Concentra o sinal 24h e mosaicos do Big Brother Brasil de todos os servidores
        SmartCategory(
            id = "bbb_2026",
            label = "BBB 2026",
            alias = "BBB",
            iconRes = com.mplayer.pro.R.drawable.ic_movies,
            keywords = listOf("bbb", "bbb 26", "bbb 2026")
        ),

        // ── CATEGORIA GLOBO (UNIFICADA) ──────────────────────────────────────
        // Agrupa todas as globos locais e afiliadas espalhadas pelas listas dos servidores
        SmartCategory(
            id = "globo_all",
            label = "GLOBO",
            alias = "Globo",
            iconRes = com.mplayer.pro.R.drawable.ic_news,
            keywords = listOf("globo", "amazônica", "rbs", "nsc", "rpc", "anhanguera", "morena", "bahia tv", "asa branca", "verdes mares", "eptv", "vanguarda", "intertv")
        ),

        // ── ABERTOS ─────────────────────────────────────────────────────────
        // Reúne canais públicos e da TV aberta nacional como SBT, Record, Band e Cultura
        SmartCategory(
            id = "abertos",
            label = "CANAIS ABERTOS",
            alias = "Abertos",
            iconRes = com.mplayer.pro.R.drawable.ic_news,
            keywords = listOf("abertos", "sbt", "band", "record", "rede tv", "cultura", "futura", "publico", "público", "legislativa", "assembleia", "câmara", "senado")
        ),

        // ── ESPORTES (UNIFICADO) ────────────────────────────────────────────
        // Mapeamento massivo de toda a grade esportiva premium, incluindo ligas e lutas
        SmartCategory(
            id = "esportes_all",
            label = "ESPORTES",
            alias = "Esportes",
            iconRes = com.mplayer.pro.R.drawable.ic_sports,
            keywords = listOf("esporte", "sportv", "premiere", "espn", "fox sports", "tnt sports", "band sports", "dazn", "nba", "nba pass", "ufc", "paramount", "x-sports", "goat", "nosso futebol", "caze", "cazé", "combat", "luta", "sportynet", "ge tv", "apple tv", "fifa+", "furacão", "futsal", "nsports", "one football", "zapping", "itnet", "olympia", "real madrid", "flamengo tv", "estaduais", "paulistão", "carioca", "mineiro", "gaúcho")
        ),

        // ── FILMES E SERIES ──────────────────────────────────────────────────
        SmartCategory(
            id = "disney_plus",
            label = "DISNEY+",
            alias = "Disney+",
            iconRes = com.mplayer.pro.R.drawable.ic_movies,
            keywords = listOf("disney+", "disney +", "disney plus")
        ),

        SmartCategory(
            id = "cinema_lancamentos",
            label = "CINEMA & LANÇAMENTOS",
            alias = "Estreias",
            iconRes = com.mplayer.pro.R.drawable.ic_movies,
            keywords = listOf("lançamentos", "lancamentos", "estreias", "estréias", "recentes", "marvel", "ucm", "oscar", "exclusivos", "novidades", "2026", "2025", "2024", "2023", "novidades da semana", "pedidos exclusivo")
        ),

        // Mapeia exclusivamente os canais das redes Telecine e HBO, separando-os da grade geral
        SmartCategory(
            id = "telecine_hbo",
            label = "TELECINE & HBO",
            alias = "Cinema",
            iconRes = com.mplayer.pro.R.drawable.ic_movies,
            keywords = listOf("telecine", "hbo"),
            excludeKeywords = listOf("24h", "24 h", "24 hora", "24hrs", "loop", "reprise", "usa |", "uk |", "pt |", "es |", "ar |", "it |", "fr |", "cl |", "chi |", "esp |", "latino", "international")
        ),

        // Agrupa os canais de cinema e séries por assinatura conforme a lista oficial (A&E, AMC, TNT, Warner, Universal, etc)
        SmartCategory(
            id = "filmes_series_premium",
            label = "FILMES E SÉRIES",
            alias = "Canais",
            iconRes = com.mplayer.pro.R.drawable.ic_movies,
            keywords = listOf("a&e", "amc", "axn", "cinemax", "film&arts", "megapix", "paramount channel", "space", "studio universal", "syfy", "tcm", "tnt", "tnt series", "universal channel", "warner channel", "cine brasil tv", "dreamworks", "universal premiere", "universal reality", "universal tv", "canal sony", "sony movies", "runtime", "cine sky", "sky filmes", "usa fhd", "usa hd", "usa sd"),
            excludeKeywords = listOf("24h", "24 h", "24 hora", "24hrs", "loop", "reprise", "usa |", "uk |", "pt |", "es |", "ar |", "it |", "fr |", "cl |", "chi |", "esp |", "latino", "international")
        ),

        // ── DOCUMENTARIOS ──────────────────────────────────────
        SmartCategory(
            id = "documentarios",
            label = "DOCUMENTÁRIOS",
            alias = "Docs",
            iconRes = com.mplayer.pro.R.drawable.ic_docs,
            keywords = listOf("documentário", "documentario", "discovery", "animal planet", "history", "h2", "hgtv", "id - investigação")
        ),

        SmartCategory(
            id = "noticias",
            label = "NOTÍCIAS",
            alias = "News",
            iconRes = com.mplayer.pro.R.drawable.ic_news,
            keywords = listOf("notícia", "cnn", "jovem pan", "globo news", "record news", "band news")
        ),

        SmartCategory(
            id = "infantil",
            label = "INFANTIL",
            alias = "Kids",
            iconRes = com.mplayer.pro.R.drawable.ic_kids,
            keywords = listOf("infantil", "cartoon", "nick", "discovery kids", "gloob", "boomerang", "tooncast", "zoomoo", "desenho", "dragon ball", "power rangers", "anime")
        ),

        // Mapeia canais de variedades, agro, rádios e sistemas de monitoramento por câmeras e praias
        SmartCategory(
            id = "variedades",
            label = "VARIEDADES",
            alias = "Variedades",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("variedades", "+sbt", "woohoo", "comedy central", "fashion tv", "food network", "gnt", "mtv", "multishow", "off", "viva", "travel box", "agro", "radio", "praias", "monitoramento", "cameras", "câmeras")
        ),

        SmartCategory(
            id = "religiosos",
            label = "RELIGIOSOS",
            alias = "Fé",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("religioso", "gospel", "espírita", "espirita", "catolico", "católico", "canção nova", "aparecida", "novo tempo", "evangelizar", "pai eterno", "imaculada", "igreja", "rit tv", "gênesis", "século 21", "boa vontade")
        ),

        // Filtra canais transmitidos em ultra alta definição (4K/UHD)
        SmartCategory(
            id = "4k_all",
            label = "CANAIS 4K",
            alias = "4K",
            iconRes = com.mplayer.pro.R.drawable.ic_uhd,
            keywords = listOf("4k", "uhd", "resolução")
        ),

        // Agrupa canais com tecnologia de compressão H.265 (HEVC), oferecendo alta eficiência
        SmartCategory(
            id = "h265_all",
            label = "CANAIS H.265 (HEVC)",
            alias = "H.265",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("h.265", "h265", "hevc")
        ),

        // Agrupa canais com resolução Full HD (1080p) para máxima nitidez em telas grandes
        SmartCategory(
            id = "fhd_all",
            label = "CANAIS FULL HD",
            alias = "FHD",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("full hd", "fhd", "1080p")
        ),

        // Reúne canais transmitidos em alta definição padrão (720p)
        SmartCategory(
            id = "hd_all",
            label = "CANAIS HD",
            alias = "HD",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf(" hd ", "| hd", "720p")
        ),

        // Concentra canais em definição padrão (SD/480p), ideais para conexões mais lentas
        SmartCategory(
            id = "sd_all",
            label = "CANAIS SD",
            alias = "SD",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf(" sd ", "| sd", "480p", "baixa qualidade")
        ),

        // ── CANAIS INTERNACIONAIS (POR PAÍS) ────────────────────────────────
        // Agrupa canais dos Estados Unidos e Reino Unido transmitidos em Inglês
        SmartCategory(
            id = "int_eua",
            label = "EUA & UK (INGLÊS)",
            alias = "English",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("usa |", "u.s.a", "united states", "uk |", "united kingdom", "ingles", "english", "eng |", "fox news", "cnn internacional", "bbc world", "euronews english")
        ),
        // Reúne os principais canais públicos e privados de Portugal
        SmartCategory(
            id = "int_portugal",
            label = "PORTUGAL",
            alias = "Portugal",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("pt |", "portugal", "p.t", "cnn portugal", "euronews português", "rtp", "tvi", "sic")
        ),
        // Concentra canais de notícias e entretenimento direto da Espanha
        SmartCategory(
            id = "int_espanha",
            label = "ESPANHA",
            alias = "Espanha",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("es |", "spa |", "latino", "espanha", "españa", "esp |", "euronews en español", "tve", "antena 3")
        ),
        // Mapeia canais da rede RAI e outras transmissões da Itália
        SmartCategory(
            id = "int_italia",
            label = "ITÁLIA",
            alias = "Itália",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("rai internacional", "rai")
        ),
        // Agrupa canais argentinos de todos os gêneros (Notícias, Esportes, Filmes)
        SmartCategory(
            id = "int_argentina",
            label = "ARGENTINA",
            alias = "Argentina",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("ar |", "arg |", "argentina", "a.r")
        ),
        // Reúne canais franceses e coberturas de notícias em língua francesa
        SmartCategory(
            id = "int_franca",
            label = "FRANÇA",
            alias = "França",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("fr |", "fra |", "frança", "france")
        ),
        // Concentra canais chilenos regionais e nacionais
        SmartCategory(
            id = "int_chile",
            label = "CHILE",
            alias = "Chile",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("cl |", "chi |", "chile")
        ),

        // ── 24H MAXX (AGRUPADOR) ─────────────────────────────────────────────
        // Centraliza canais de loop (24 horas) e coletâneas de sagas famosas (Chaves, Harry Potter, etc)
        SmartCategory(
            id = "24h_maxx",
            label = "24H MAXX",
            alias = "24 Horas",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("24 hora", "24h ", "24 h", "24hrs", "24 hrs", "coletânea", "coletanea", "coleção", "colecao", "dorama", "series 24h", "desenhos 24h", "dragon ball 24h", "power rangers 24h", "programas de tv 24h", "runtime", "discovery plus", "batman", "trapalhões", "007", "star wars", "bourne", "brinquedo assassino", "rocky", "jornada nas estrelas", "resident evil", "jogos vorazes", "x-men", "vingadores", "robocop", "rambo", "velozes & furiosos", "harry potter", "o senhor dos aneis", "panico na floresta", "a hora do pesadelo", "jogos mortais", "massacre da serra eletrica", "chaves", "chapolin", "24h chapolin - chaves", "24h filmes hd", "24h series", "24h discovery plus", "24h doramas", "24h power rangers", "24h dragon ball", "24h desenho", "24h animes")
        ),

        // Reúne conteúdos adultos (+18) com sistema de proteção por senha e filtro de foco
        SmartCategory(
            id = "adultos_all",
            label = "CANAIS ADULTOS",
            alias = "Adultos",
            iconRes = com.mplayer.pro.R.drawable.ic_all,
            keywords = listOf("adulto", "xxx", "onlyfans", "brasileirinhas", "hentai", "playboy", "sextreme", "venus", "prive", "hot", "🔞", "of ", "extra", "sextapa", "sexhot", "sexprazer", "sexo", "erotica", "erótica", "cumfiesta", "daredorm", "analmom", "anal mom", "winter jade", "jill kassidy", "tushy", "wave", "mari avila", "debora peixoto", "martina oliver", "maikelly muhl"),
            isAdult = true
        )
    )
}


package com.mplayer.pro.core.constants

import com.mplayer.pro.network.api.StreamingService
import com.mplayer.pro.R

/**
 * Catálogo oficial de Serviços de Streaming
 * Imagens locais para carregamento instantâneo
 */
object StreamingServices {
    val LIST = listOf(
        StreamingService(
            id = "nfx",
            name = "Netflix",
            logo = "android.resource://com.mplayer.pro/${R.drawable.netflix}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_ntx}",
            color = "#E50914",
            description = "Filmes, séries e muito mais. Sem limites."
        ),
        StreamingService(
            id = "prm",
            name = "Prime Video",
            logo = "android.resource://com.mplayer.pro/${R.drawable.prime}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_pv}",
            color = "#00A8E1",
            description = "Originais Amazon, filmes populares e séries."
        ),
        StreamingService(
            id = "dis",
            name = "Disney+",
            logo = "android.resource://com.mplayer.pro/${R.drawable.disney}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_disney}",
            color = "#006E99",
            description = "As melhores histórias da Disney, Pixar, Marvel e mais."
        ),
        StreamingService(
            id = "hbo",
            name = "HBO Max",
            logo = "android.resource://com.mplayer.pro/${R.drawable.hbomax}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_hm}",
            color = "#991BFA",
            description = "Séries icônicas, filmes premiados e originais exclusivos."
        ),
        StreamingService(
            id = "glo",
            name = "Globoplay",
            logo = "android.resource://com.mplayer.pro/${R.drawable.globoplay}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_glo}",
            color = "#FF3501",
            description = "Novelas, séries originais e filmes brasileiros."
        ),
        StreamingService(
            id = "hul",
            name = "Hulu",
            logo = "android.resource://com.mplayer.pro/${R.drawable.hulu}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_hulu}",
            color = "#3DBB3D",
            description = "O melhor da TV e do cinema."
        ),
        StreamingService(
            id = "sta",
            name = "Star+",
            logo = "android.resource://com.mplayer.pro/${R.drawable.star}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_star}",
            color = "#121926",
            description = "Esportes ao vivo e as melhores séries."
        ),
        StreamingService(
            id = "par",
            name = "Paramount+",
            logo = "android.resource://com.mplayer.pro/${R.drawable.paramount}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_pt}",
            color = "#0066FF",
            description = "Uma montanha de entretenimento."
        ),
        StreamingService(
            id = "ani",
            name = "Crunchyroll",
            logo = "android.resource://com.mplayer.pro/${R.drawable.crunchyroll}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_cru}",
            color = "#F47521",
            description = "O melhor do anime, direto do Japão."
        ),
        StreamingService(
            id = "app",
            name = "Apple TV+",
            logo = "android.resource://com.mplayer.pro/${R.drawable.ic_maxx_player}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_apptv}",
            color = "#000000",
            description = "Originais Apple, filmes premiados e muito mais."
        ),
        StreamingService(
            id = "loo",
            name = "Looke",
            logo = "android.resource://com.mplayer.pro/${R.drawable.ic_maxx_player}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_ntx}",
            color = "#FFE100",
            description = "Milhares de filmes e séries para você assistir."
        ),
        StreamingService(
            id = "old",
            name = "Oldflix",
            logo = "android.resource://com.mplayer.pro/${R.drawable.ic_maxx_player}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_ntx}",
            color = "#8B0000",
            description = "O melhor do cinema clássico e retrô."
        ),
        StreamingService(
            id = "gaming",
            name = "GAMES",
            logo = "android.resource://com.mplayer.pro/${R.drawable.maxxgaming}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_mgaming}",
            color = "#6200EE",
            description = "Diversão e jogos selecionados."
        ),
        StreamingService(
            id = "maxx",
            name = "MAXX",
            logo = "android.resource://com.mplayer.pro/${R.drawable.ic_maxx_player}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_mplay}",
            color = "#FC5F16",
            description = "O melhor do cinema e das séries exclusivas MAXX PLAYERS."
        ),
        StreamingService(
            id = "hot",
            name = "ADULTOS",
            logo = "android.resource://com.mplayer.pro/${R.drawable.maxxhot}",
            banner = "android.resource://com.mplayer.pro/${R.drawable.banner_mred}",
            color = "#ff2a16",
            description = "Conteúdo adulto premium selecionado."
        )
    )

    fun getById(id: String?) = LIST.find { it.id == id }
}

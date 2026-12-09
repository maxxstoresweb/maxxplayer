package com.mplayer.pro.features.animes

import android.util.Log
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.CategoryEntity
import com.mplayer.pro.database.entities.VodEntity
import com.mplayer.pro.features.homer.HomeContentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * AnimeCharacterRepository — GO COORDENADO: expansibilidade profissional para
 * "Explorar por Franquias e Personagens" do contexto Anime.
 *
 * Mesmo princípio do KidsCharacterRepository:
 * - Catálogo base de franquias conhecidas (associação por padrões de título).
 * - Auto-match dinâmico: só aparece franquia se houver obra real no catálogo Anime.
 * - "Todos" sempre presente (restaura catálogo Anime completo).
 * - Arte dinâmica: banner = poster/backdrop da primeira obra match da franquia.
 * - Filtro por franquia refiltra fileiras + atualiza Hero.
 * - Normalização de título (mesma técnica AnimeCatalog/XtreamCatalogManager).
 * - Expansível via configuração remota, descoberta futura, AniList.
 *
 * NÃO cadastra conteúdo; apenas nomes + padrões de associação.
 * Cards usam arte das próprias obras do catálogo MAXX.
 */
class AnimeCharacterRepository(private val db: AppDatabase) {

    companion object {
        private const val TAG = "AnimeCharacterRepository"

        /** Franquias e Personagens Anime base — mais de 50 entidades mapeadas. */
        val BASE_FRANCHISES: List<AnimeFranchise> = listOf(
            AnimeFranchise("todos", "Todos", null),
            // Shonen e Ação
            AnimeFranchise("dragon_ball", "Dragon Ball", listOf("dragon ball", "dragon ball z", "dragon ball super", "goku", "vegeta", "ドラゴンボール")),
            AnimeFranchise("naruto", "Naruto", listOf("naruto", "naruto shippuden", "boruto", "sasuke", "kakashi", "itachi", "ナルト")),
            AnimeFranchise("one_piece", "One Piece", listOf("one piece", "luffy", "zoro", "sanji", "ワンピース")),
            AnimeFranchise("bleach", "Bleach", listOf("bleach", "ichigo", "thousand-year blood war")),
            AnimeFranchise("attack_on_titan", "Attack on Titan", listOf("attack on titan", "shingeki no kyojin", "eren", "levi", "進撃の巨人")),
            AnimeFranchise("demon_slayer", "Demon Slayer", listOf("demon slayer", "kimetsu no yaiba", "tanjiro", "nezuko", "zenitsu", "inosuke", "rengoku", "鬼滅の刃")),
            AnimeFranchise("jujutsu_kaisen", "Jujutsu Kaisen", listOf("jujutsu kaisen", "gojo", "itadori", "sukuna", "megumi", "呪術廻戦")),
            AnimeFranchise("my_hero_academia", "My Hero Academia", listOf("my hero academia", "boku no hero academia", "deku", "bakugo", "all might", "僕のヒーローアカデミア")),
            AnimeFranchise("chainsaw_man", "Chainsaw Man", listOf("chainsaw man", "denji", "makima", "power", "チェンソーマン")),
            AnimeFranchise("black_clover", "Black Clover", listOf("black clover", "asta", "yuno")),
            AnimeFranchise("hunter_x_hunter", "Hunter × Hunter", listOf("hunter x hunter", "gon", "killua", "kurapika")),
            AnimeFranchise("fairy_tail", "Fairy Tail", listOf("fairy tail", "natsu", "lucy")),
            AnimeFranchise("one_punch_man", "One Punch Man", listOf("one punch man", "saitama", "genos", "ワンパンマン")),
            AnimeFranchise("mob_psycho_100", "Mob Psycho 100", listOf("mob psycho 100", "shigeo kageyama", "reigen", "モブサイコ100")),
            AnimeFranchise("tokyo_ghoul", "Tokyo Ghoul", listOf("tokyo ghoul", "kaneki")),
            AnimeFranchise("death_note", "Death Note", listOf("death note", "light yagami", "ryuk")),
            AnimeFranchise("fullmetal_alchemist", "Fullmetal Alchemist", listOf("fullmetal alchemist", "edward elric", "alphonse")),
            // Isekai e Fantasia
            AnimeFranchise("solo_leveling", "Solo Leveling", listOf("solo leveling", "sung jinwoo", "jin-woo", "나 혼자만 레벨업")),
            AnimeFranchise("sword_art_online", "Sword Art Online", listOf("sword art online", "sao", "kirito", "asuna")),
            AnimeFranchise("slime", "That Time I Got Reincarnated as a Slime", listOf("tensei shitara slime", "that time i got reincarnated as a slime", "rimuru", "転生したらスライム")),
            AnimeFranchise("mushoku_tensei", "Mushoku Tensei", listOf("mushoku tensei", "rudeus", "無職転生")),
            AnimeFranchise("re_zero", "Re:Zero", listOf("re:zero", "re zero", "subaru", "emilia", "rem", "re:ゼロ")),
            AnimeFranchise("overlord", "Overlord", listOf("overlord", "ainz ooal gown", "albedo", "オーバーロード")),
            AnimeFranchise("konosuba", "KonoSuba", listOf("konosuba", "kazuma", "megumin", "aqua")),
            AnimeFranchise("the_rising_of_the_shield_hero", "The Rising of the Shield Hero", listOf("shield hero", "tate no yuusha", "naofumi")),
            AnimeFranchise("frieren", "Frieren", listOf("frieren", "sousou no frieren", "fern", "stark", "葬送のフリーレン")),
            AnimeFranchise("danmachi", "DanMachi", listOf("danmachi", "is it wrong to try to pick up girls in a dungeon", "bell cranel", "hestia")),
            AnimeFranchise("goblin_slayer", "Goblin Slayer", listOf("goblin slayer")),
            AnimeFranchise("made_in_abyss", "Made in Abyss", listOf("made in abyss", "riko", "reg", "メイドインアビス")),
            // Ficção Científica, Mecha e Seinen
            AnimeFranchise("evangelion", "Neon Genesis Evangelion", listOf("evangelion", "shinji", "asuka", "rei ayanami")),
            AnimeFranchise("cowboy_bebop", "Cowboy Bebop", listOf("cowboy bebop", "spike spiegel")),
            AnimeFranchise("vinland_saga", "Vinland Saga", listOf("vinland saga", "thorfinn", "askeladd", "ヴィンランド・サガ")),
            AnimeFranchise("berserk", "Berserk", listOf("berserk", "guts", "griffith")),
            AnimeFranchise("code_geass", "Code Geass", listOf("code geass", "lelouch")),
            AnimeFranchise("steins_gate", "Steins;Gate", listOf("steins;gate", "steins gate", "okabe")),
            AnimeFranchise("cyberpunk", "Cyberpunk: Edgerunners", listOf("edgerunners", "cyberpunk edgerunners", "david martinez")),
            AnimeFranchise("gundam", "Gundam", listOf("gundam", "mobile suit gundam")),
            // Slice of Life, Comédia e Romance
            AnimeFranchise("spy_x_family", "Spy × Family", listOf("spy x family", "spy family", "anya", "loid", "yor", "スパイファミリー")),
            AnimeFranchise("oshi_no_ko", "Oshi no Ko", listOf("oshi no ko", "ai hoshino", "aqua", "ruby", "推しの子")),
            AnimeFranchise("kaguya_sama", "Kaguya-sama: Love Is War", listOf("kaguya-sama", "kaguya sama", "love is war")),
            AnimeFranchise("bocchi_the_rock", "Bocchi the Rock!", listOf("bocchi the rock", "hitori gotoh")),
            AnimeFranchise("dr_stone", "Dr. Stone", listOf("dr. stone", "dr stone", "senku")),
            AnimeFranchise("fire_force", "Fire Force", listOf("fire force", "enen no shouboutai", "shinra")),
            AnimeFranchise("tokyo_revengers", "Tokyo Revengers", listOf("tokyo revengers", "takemichi", "mikey tokyo revengers")),
            AnimeFranchise("blue_lock", "Blue Lock", listOf("blue lock", "isagi")),
            AnimeFranchise("haikyuu", "Haikyu!!", listOf("haikyu", "haikyuu", "hinata", "kageyama")),
            AnimeFranchise("kuroko_no_basket", "Kuroko no Basket", listOf("kuroko no basket", "kuroko")),
            // Clássicos e Nostalgia
            AnimeFranchise("cavaleiros_do_zodiaco", "Os Cavaleiros do Zodíaco", listOf("cavaleiros do zodiaco", "cavaleiros do zodíaco", "saint seiya", "seiya", "shiryu", "hyoga", "shun", "ikki")),
            AnimeFranchise("yu_yu_hakusho", "Yu Yu Hakusho", listOf("yu yu hakusho", "yusuke urameshi", "kurama", "hiei")),
            AnimeFranchise("inuyasha", "InuYasha", listOf("inuyasha", "kagome")),
            AnimeFranchise("digimon", "Digimon", listOf("digimon", "taichi", "agumon")),
            AnimeFranchise("pokemon_anime", "Pokémon Anime", listOf("pokemon", "pokémon", "ash ketchum", "pikachu")),
            AnimeFranchise("sailor_moon", "Sailor Moon", listOf("sailor moon", "usagi")),
            AnimeFranchise("rurouni_kenshin", "Samurai X / Rurouni Kenshin", listOf("samurai x", "rurouni kenshin", "kenshin")),
            AnimeFranchise("cardcaptor_sakura", "Sakura Card Captors", listOf("cardcaptor sakura", "sakura card captors", "sakura kinomoto")),
            // Cinema e Autores Consagrados
            AnimeFranchise("ghibli", "Studio Ghibli", listOf("ghibli", "studio ghibli", "totoro", "chihiro", "mononoke", "castelo animado", "howl", "ジブリ")),
            AnimeFranchise("makoto_shinkai", "Makoto Shinkai", listOf("makoto shinkai", "your name", "weathering with you", "suzume", "5 centimeters per second", "君の名は", "天気の子", "すずめの戸締まり"))
        )

        private val REGEX_YEAR = Regex("\\(\\d{4}\\)")
        private val REGEX_BRACKETS = Regex("\\[.*?]")
        private val REGEX_TAGS = Regex("4K|HD|FHD|DUAL|LEG|DUB|TS|CAM|S\\d{2}E\\d{2}|S\\d{2}", RegexOption.IGNORE_CASE)
        private val REGEX_SPACES = Regex("\\s+")

        /** Normalização de título para matching (mesma técnica AnimeCatalog). */
        fun normalizeForMatch(raw: String): String {
            return raw
                .replace(REGEX_YEAR, "")
                .replace(REGEX_BRACKETS, "")
                .replace(REGEX_TAGS, "")
                .replace(REGEX_SPACES, " ")
                .trim()
                .lowercase()
        }
    }

    /** Franquia Anime curada — associação por padrões de título, sem cadastrar conteúdo. */
    data class AnimeFranchise(
        val id: String,
        val label: String,
        val titlePatterns: List<String>?
    ) {
        val isSystem: Boolean get() = id == "todos"
    }

    private fun normalizeTitle(raw: String): String = AnimeCharacterRepository.normalizeForMatch(raw)

    /**
     * Carrega as franquias com obras reais no catálogo Anime.
     * "Todos" sempre incluso. Demais só se tiverem pelo menos 1 obra match.
     */
    suspend fun loadFranchisesWithContent(animeUniverse: List<HomeContentItem>): List<AnimeFranchise> {
        val start = System.currentTimeMillis()
        val result = mutableListOf<AnimeFranchise>()
        result += BASE_FRANCHISES.first { it.id == "todos" }

        BASE_FRANCHISES.filterNot { it.isSystem }.forEach { franchise ->
            val patterns = franchise.titlePatterns ?: return@forEach
            val hasMatch = animeUniverse.any { item ->
                val norm = normalizeTitle(item.title)
                patterns.any { p -> norm.contains(p) }
            }
            if (hasMatch) result += franchise
        }

        Log.i(TAG, "Anime franquias com conteúdo: ${result.size} (${System.currentTimeMillis() - start}ms)")
        return result
    }

    /**
     * Obtém a primeira obra (arte) de uma franquia para usar como banner.
     */
    fun getFirstArtForFranchise(franchiseId: String, animeUniverse: List<HomeContentItem>): String? {
        if (franchiseId == "todos") {
            return animeUniverse.firstOrNull { !it.posterUrl.isNullOrBlank() }?.posterUrl
        }
        val franchise = BASE_FRANCHISES.firstOrNull { it.id == franchiseId } ?: return null
        val patterns = franchise.titlePatterns ?: return null
        return animeUniverse.firstOrNull { item ->
            val norm = normalizeTitle(item.title)
            patterns.any { p -> norm.contains(p) }
        }?.posterUrl
    }

    /**
     * Filtra o universo Anime por franquia (padrões de título).
     * "todos" devolve o universo completo.
     */
    fun filterByFranchise(items: List<HomeContentItem>, franchiseId: String): List<HomeContentItem> {
        if (franchiseId == "todos") return items
        val franchise = BASE_FRANCHISES.firstOrNull { it.id == franchiseId } ?: return items
        val patterns = franchise.titlePatterns ?: return items
        return items.filter { item ->
            val norm = normalizeTitle(item.title)
            patterns.any { p -> norm.contains(p) }
        }
    }
}
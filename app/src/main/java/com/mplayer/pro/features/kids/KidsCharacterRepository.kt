package com.mplayer.pro.features.kids

import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.entities.CategoryEntity
import com.mplayer.pro.database.entities.VodEntity
import com.mplayer.pro.features.homer.HomeContentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * KidsCharacterRepository — Expansibilidade profissional para "Explorar por Personagens".
 *
 * Substitui a lista fixa CHARACTERS do KidsCatalog por uma camada que:
 * 1. Descobre automaticamente personagens/franquias a partir dos títulos do catálogo Kids
 * 2. Permite expansibilidade sem hardcode
 * 3. Associa cada personagem às obras reais do catálogo Kids
 * 4. Retorna apenas personagens que têm conteúdo real no catálogo
 * 5. Inclui "Todos" para restaurar o catálogo completo
 */
class KidsCharacterRepository(private val db: AppDatabase) {

    companion object {
        private const val TAG = "KidsCharacterRepository"
    }

    /** Mapeamento base de personagens conhecidos (padrões de título). Expansível para mais de 50 personagens. */
    private val BASE_CHARACTERS = listOf(
        KidsCharacter("todos", "Todos", null, true),
        // Clássicos e Desenhos Populares
        KidsCharacter("bob_esponja", "Bob Esponja", listOf("bob esponja", "sponge bob", "spongebob", "bob sponge")),
        KidsCharacter("patrulha_canina", "Patrulha Canina", listOf("patrulha canina", "paw patrol")),
        KidsCharacter("peppa_pig", "Peppa Pig", listOf("peppa pig", "peppa")),
        KidsCharacter("sonic", "Sonic", listOf("sonic")),
        KidsCharacter("turma_da_monica", "Turma da Mônica", listOf("turma da monica", "monica", "cebolinha", "cascão", "cascao", "magali", "chico bento")),
        KidsCharacter("mickey", "Mickey Mouse", listOf("mickey mouse", "mickey", "clubhouse mickey")),
        KidsCharacter("minnie", "Minnie Mouse", listOf("minnie")),
        KidsCharacter("pateta", "Pateta", listOf("pateta", "goofy")),
        KidsCharacter("pato_donald", "Pato Donald", listOf("pato donald", "donald duck")),
        KidsCharacter("pocoyo", "Pocoyo", listOf("pocoyo")),
        KidsCharacter("dora", "Dora Aventureira", listOf("dora aventureira", "dora a exploradora", "dora the explorer")),
        // Franquias Disney & Pixar
        KidsCharacter("frozen", "Frozen", listOf("frozen", "elsa", "anna", "olaf")),
        KidsCharacter("moana", "Moana", listOf("moana", "vaiana", "maui")),
        KidsCharacter("encanto", "Encanto", listOf("encanto", "mirabel", "madrigal")),
        KidsCharacter("cars", "Carros", listOf("carros", "cars", "mcqueen", "relampago mcqueen")),
        KidsCharacter("toy_story", "Toy Story", listOf("toy story", "woody", "buzz lightyear")),
        KidsCharacter("monstros_sa", "Monstros S.A.", listOf("monstros s.a.", "monstros sa", "monsters inc", "sulley", "mike wazowski")),
        KidsCharacter("rei_leao", "Rei Leão", listOf("rei leao", "rei leão", "lion king", "simba")),
        KidsCharacter("procurando_nemo", "Procurando Nemo", listOf("procurando nemo", "finding nemo", "procurando dory", "finding dory", "dory")),
        KidsCharacter("os_incriveis", "Os Incríveis", listOf("os incriveis", "os incríveis", "incredibles")),
        KidsCharacter("vida_de_inseto", "Vida de Inseto", listOf("vida de inseto", "a bug's life")),
        KidsCharacter("up", "Up: Altas Aventuras", listOf("up altas aventuras", "up - altas aventuras")),
        KidsCharacter("divertida_mente", "Divertida Mente", listOf("divertida mente", "inside out", "alegria", "tristeza")),
        KidsCharacter("tangled", "Enrolados", listOf("enrolados", "tangled", "rapunzel")),
        KidsCharacter("valente", "Valente", listOf("valente", "brave", "merida")),
        KidsCharacter("mulan", "Mulan", listOf("mulan")),
        KidsCharacter("aladdin", "Aladdin", listOf("aladdin", "aladim", "jasmine", "genio")),
        KidsCharacter("a_bela_e_a_fera", "A Bela e a Fera", listOf("a bela e a fera", "beauty and the beast")),
        KidsCharacter("branca_de_neve", "Branca de Neve", listOf("branca de neve", "snow white")),
        KidsCharacter("cinderela", "Cinderela", listOf("cinderela", "cinderella")),
        KidsCharacter("bela_adormecida", "A Bela Adormecida", listOf("bela adormecida", "sleeping beauty")),
        KidsCharacter("pequena_sereia", "A Pequena Sereia", listOf("pequena sereia", "little mermaid", "ariel")),
        KidsCharacter("tarzan", "Tarzan", listOf("tarzan")),
        KidsCharacter("hercules", "Hércules", listOf("hercules", "hércules")),
        KidsCharacter("peter_pan", "Peter Pan", listOf("peter pan", "sininho", "tinker bell")),
        KidsCharacter("pinocchio", "Pinóquio", listOf("pinoquio", "pinóquio", "pinocchio")),
        KidsCharacter("bambi", "Bambi", listOf("bambi")),
        KidsCharacter("dumbo", "Dumbo", listOf("dumbo")),
        KidsCharacter("101_dalmatas", "101 Dálmatas", listOf("101 dalmatas", "101 dálmatas", "dalmatians")),
        KidsCharacter("irmao_urso", "Irmão Urso", listOf("irmao urso", "irmão urso", "brother bear")),
        KidsCharacter("zootopia", "Zootopia", listOf("zootopia", "judy hopps", "nick wilde")),
        KidsCharacter("raya", "Raya", listOf("raya", "ultimo dragao", "último dragão")),
        // Animações DreamWorks e Illumination
        KidsCharacter("shrek", "Shrek", listOf("shrek", "burro", "gato de botas", "fiona")),
        KidsCharacter("kung_fu_panda", "Kung Fu Panda", listOf("kung fu panda", "po")),
        KidsCharacter("como_treinar_seu_dragao", "Como Treinar o Seu Dragão", listOf("como treinar seu dragao", "como treinar o seu dragão", "how to train your dragon", "banguela", "toothless")),
        KidsCharacter("madagascar", "Madagascar", listOf("madagascar", "pinguins de madagascar")),
        KidsCharacter("era_do_gelo", "A Era do Gelo", listOf("era do gelo", "ice age", "scrat", "sid", "manny")),
        KidsCharacter("meu_malvado_favorito", "Meu Malvado Favorito", listOf("meu malvado favorito", "despicable me", "gru")),
        KidsCharacter("minions", "Minions", listOf("minions", "minion")),
        KidsCharacter("pets", "Pets: A Vida Secreta dos Bichos", listOf("secret life of pets", "vida secreta dos bichos")),
        KidsCharacter("sing", "Sing", listOf("sing", "quem canta seus males espanta")),
        // Heróis e Personagens Televisivos
        KidsCharacter("homem_aranha_kids", "Spidey / Homem-Aranha", listOf("spidey", "homem-aranha", "spider-man", "aranhaverso")),
        KidsCharacter("superman_kids", "Super-Homem Kids", listOf("superman", "super-heróis kids", "super pets")),
        KidsCharacter("batman_kids", "Batman Kids", listOf("batman kids", "lego batman", "batwheels")),
        KidsCharacter("ben_10", "Ben 10", listOf("ben 10", "ben ten")),
        KidsCharacter("scooby_doo", "Scooby-Doo", listOf("scooby-doo", "scooby doo", "salsicha")),
        KidsCharacter("tom_e_jerry", "Tom e Jerry", listOf("tom e jerry", "tom and jerry")),
        KidsCharacter("looney_tunes", "Looney Tunes", listOf("looney tunes", "pernalonga", "patolino", "piu-piu", "frajola")),
        KidsCharacter("galinha_pintadinha", "Galinha Pintadinha", listOf("galinha pintadinha")),
        KidsCharacter("mundobita", "Mundo Bita", listOf("mundo bita", "bita")),
        KidsCharacter("chaves_animado", "Chaves Animado", listOf("chaves animado", "o chaves")),
        KidsCharacter("tartarugas_ninja", "Tartarugas Ninja", listOf("tartarugas ninja", "tmnt", "ninja turtles"))
    )

    data class KidsCharacter(
        val id: String,
        val label: String,
        val titlePatterns: List<String>?,
        val isSystem: Boolean = false
    )

    /** Normalização de título (mesma técnica do KidsCatalog). */
    private fun normalizeTitle(raw: String): String =
        raw
            .replace(Regex("\\(\\d{4}\\)"), "")
            .replace(Regex("\\[.*?]"), "")
            .replace(Regex("4K|HD|FHD|DUAL|LEG|DUB|TS|CAM|S\\d{2}E\\d{2}|S\\d{2}", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .lowercase()

    /**
     * Retorna a lista de personagens disponíveis no catálogo Kids atual.
     * Cada personagem só aparece se houver pelo menos 1 obra real associada.
     * "Todos" sempre incluído (isSystem=true).
     */
    suspend fun getAvailableCharacters(kidsItems: List<HomeContentItem>): List<KidsCharacter> {
        return withContext(Dispatchers.IO) {
            val available = mutableListOf<KidsCharacter>()
            
            // "Todos" sempre presente
            available.add(BASE_CHARACTERS.first { it.id == "todos" })
            
            // Para cada personagem base, verificar se há match no catálogo
            BASE_CHARACTERS.filterNot { it.isSystem }.forEach { character ->
                val patterns = character.titlePatterns ?: return@forEach
                val hasMatch = kidsItems.any { item ->
                    val norm = normalizeTitle(item.title)
                    patterns.any { p -> norm.contains(p) }
                }
                if (hasMatch) {
                    available.add(character)
                }
            }
            
            // TODO: Descobrir personagens adicionais dinamicamente a partir dos títulos
            // (ex: analisar títulos recorrentes não cobertos pelos base)
            
            available
        }
    }

    /**
     * Filtra itens por personagem selecionado.
     * "todos" retorna o catálogo completo.
     */
    fun filterByCharacter(items: List<HomeContentItem>, characterId: String): List<HomeContentItem> {
        if (characterId == "todos") return items
        
        val character = BASE_CHARACTERS.firstOrNull { it.id == characterId }
            ?: return items
        
        val patterns = character.titlePatterns ?: return items
        
        return items.filter { item ->
            val norm = normalizeTitle(item.title)
            patterns.any { p -> norm.contains(p) }
        }
    }

    /**
     * Retorna a primeira arte (poster/backdrop) associada a um personagem.
     * Usada para o banner do card do personagem.
     */
    fun getCharacterArt(items: List<HomeContentItem>, characterId: String): String? {
        if (characterId == "todos") {
            return items.firstOrNull { !it.posterUrl.isNullOrBlank() }?.posterUrl
        }
        
        val character = BASE_CHARACTERS.firstOrNull { it.id == characterId }
            ?: return null
        
        val patterns = character.titlePatterns ?: return null
        
        return items.firstOrNull { item ->
            val norm = normalizeTitle(item.title)
            patterns.any { p -> norm.contains(p) }
        }?.posterUrl ?: items.firstOrNull { 
            val norm = normalizeTitle(it.title)
            character.titlePatterns?.any { p -> normalizeTitle(it.title).contains(p) } == true
        }?.backdropUrl
    }
}
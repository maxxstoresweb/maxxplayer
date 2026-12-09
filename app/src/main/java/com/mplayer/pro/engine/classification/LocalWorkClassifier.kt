package com.mplayer.pro.engine.classification

import android.util.Log
import com.mplayer.pro.core.utils.PlatformMapper
import com.mplayer.pro.database.AppDatabase
import com.mplayer.pro.database.dao.ContentWorkDao
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * B5b (2026-09-06): CLASSIFICAÇÃO LOCAL MULTIDIMENSIONAL sobre content_work ATIVAS.
 *
 * Trabalha SOMENTE sobre obras com ≥1 content_source status='available' (B5 —
 * universo ativo = 16.853). NÃO toca stale-only (12.938) nem live (B4b-fix2).
 * Identidade: UMA obra = UMA classificação (sources são só opções de reprodução).
 *
 * Sinais locais (sem TMDB remoto):
 *  - platform_id: lê platform_cache existente (B3 keyword-v3/nexus-v1) via PlatformMapper
 *    sobre as categorias das fontes available; NÃO sobrescreve platform_id confiável.
 *  - audience/genre/ageRating: reusa metadata já cacheadada (tmdb_cache) quando houver.
 *  - is_kids / is_anime: regras CONSERVADORAS por categoria + gênero + metadata local.
 *
 * Idempotente: ContentWorkDao.updateClassification usa COALESCE — um valor já
 * classificado NÃO é sobrescrito por um sinal pior em execução seguinte.
 *
 * Consumidor: XtreamCatalogManager, disparado em background após o backfill
 * (mesmo escopo Io+Supervisor, Mutex interno — não bloqueia Perfil/Home/POP).
 */
class LocalWorkClassifier(
    private val db: AppDatabase
) {
    private val mutex = Mutex()
    @Volatile private var lastRunMilli: Long = 0

    data class Result(
        val activeWorks: Int,
        val classified: Int,
        val platformSeeded: Int,
        val kidsHigh: Int,
        val kidsMedium: Int,
        val animeHigh: Int,
        val animeMedium: Int,
        val audienceKnown: Int,
        val genresKnown: Int,
        val ageRatingKnown: Int,
        val elapsedMs: Long
    )

    companion object {
        private const val TAG = "LocalWorkClassifier"
        // Cooldown de repetição (sessão quente) — idempotência do DAO já impede
        // degradação; este cooldown evita re-scan a cada entrada na Home.
        private const val REPEAT_COOLDOWN_MS = 60_000L

        // Sinais locais Kids (argumentados, conservadores + títulos mundiais infantis)
        private val KIDS_CATEGORY_RE = Regex(
            "(infantil|kids|desenho|desenhos|cartoon|nick\\b|gloob|discovery\\s*kids|boomerang|tooncast|zoomoo|disney|baby\\b|crianca|criança|infant|toons|junior|júnior)",
            RegexOption.IGNORE_CASE
        )
        // Títulos e franquias infantis universais que garantem classificação Kids
        private val KIDS_TITLE_RE = Regex(
            "(hello\\s*kitty|peppa\\s*pig|patrulha\\s*canina|paw\\s*patrol|galinha\\s*pintadinha|mundo\\s*bita|" +
                "bob\\s*esponja|spongebob|pj\\s*masks|pocoyo|masha\\s*e\\s*o\\s*urso|masha\\s*and\\s*the\\s*bear|" +
                "baby\\s*shark|turma\\s*da\\s*m[oó]nica|dora\\s*aventureira|dora\\s*the\\s*explorer|show\\s*da\\s*luna|" +
                "blippi|cocoric[oó]|chaves\\s*em\\s*desenho|patati\\s*patat[aá]|bolofofos|os\\s*smurfs|smurfs|" +
                "os\\s*flintstones|moranguinho|my\\s*little\\s*pony|thomas\\s*e\\s*seus\\s*amigos|bob\\s*o\\s*construtor|" +
                "teletubbies|ursinhos\\s*carinhosos|caillou|ben\\s*10|looney\\s*tunes|tom\\s*e\\s*jerry|scooby\\s*doo)",
            RegexOption.IGNORE_CASE
        )
        // Gêneros de animação que sugerem Kids quando combinados, mas NÃO garantem sozinho
        private val KIDS_GENRE_RE = Regex("(animation|animaçao|animação|family|familiar|children)", RegexOption.IGNORE_CASE)
        // Sinais adulto/18+ que BLOQUEIAM Kids (mesmo se tiver "desenho"/"animation")
        private val ADULT_BLOCK_RE = Regex("(18\\+|\\+18|adulto|adultos|xxx|sexo|hentai|erotica|erótica|prive|hot\\b|🔞)", RegexOption.IGNORE_CASE)
        // ADENDO — DIMENSÃO ADULT (MAXXRED priority). Adult/XXX explícito ≠ 18+ (ageRating).
        // Normaliza sem acentos/caixa/símbolos e casa variações REAIS do catálogo.
        // Não usa "18"/"+18" aqui (é ageRating, não adult). Palavras ambíguas (hot/sex) só em
        // contexto de categoria adult estabelecido pelo projeto (SmartCategoriesAdult/PlatformMapper hot).
        private val ADULT_CATEGORY_RE = Regex(
            "(xxx|adult|xrated|x rating|porn|porno|pornô|onlyfans|brasileirinhas|hentai|sexhot|sexprazer|" +
                "sextreme|erotica|erotico|erótica|erótico|playboy|prive|venus|venuz|redlight|hardcore|softcore|" +
                "cumfiesta|daredorm|analmom|adultos|adulto|spicy|for adults|adults only|sexy|tushy|brazzers|" +
                "🔞|18\\+ onlyfans adulto)" ,
            RegexOption.IGNORE_CASE
        )
        // Sinais Anime fortes (categoria) — distinto de Animation (ocidental)
        private val ANIME_CATEGORY_RE = Regex("(anime|animes|crunchyroll|tosho|otaku|animax|funimation)", RegexOption.IGNORE_CASE)
        // Títulos e franquias anime consagradas
        private val ANIME_TITLE_RE = Regex(
            "(naruto|boruto|one\\s*piece|dragon\\s*ball|dragonball|bleach|jujutsu\\s*kaisen|demon\\s*slayer|" +
                "kimetsu\\s*no\\s*yaiba|attack\\s*on\\s*titan|shingeki\\s*no\\s*kyojin|my\\s*hero\\s*academia|" +
                "boku\\s*no\\s*hero|death\\s*note|hunter\\s*x\\s*hunter|fullmetal\\s*alchemist|chainsaw\\s*man|" +
                "solo\\s*leveling|sword\\s*art\\s*online|tokyo\\s*ghoul|spy\\s*x\\s*family|black\\s*clover|" +
                "haikyuu|sailor\\s*moon|cavaleiros\\s*do\\s*zod[ií]aco|saint\\s*seiya|yu\\s*yu\\s*hakusho|" +
                "digimon|pokemon|pok[eé]mon|inuyasha|fairy\\s*tail|evangelion|berserk|one\\s*punch\\s*man|" +
                "jojo\\s*bizarre|mob\\s*psycho|vinland\\s*saga|frieren|kaiju\\s*no\\.?\\s*8|dandadan)",
            RegexOption.IGNORE_CASE
        )
        // Animation pura NÃO é anime (ocidental): Shrek/Toy Story/Family Guy
        private val ANIME_FAKE_RE = Regex("(animation|animacao|animaçao|disney|pixar|dreamworks)", RegexOption.IGNORE_CASE)
        // Gêneros locais de metadata (CSV); fonte = "local_genre"
        private val GENRE_HINT_RE = mapOf(
            "Animação" to Regex("(animation|animaçao|animação)", RegexOption.IGNORE_CASE),
            "Comédia" to Regex("(comedia|comédia|comedy)", RegexOption.IGNORE_CASE),
            "Ação" to Regex("(acao|ação|action)", RegexOption.IGNORE_CASE),
            "Aventura" to Regex("(aventura|adventure)", RegexOption.IGNORE_CASE),
            "Família" to Regex("(family|familiar|familia|família)", RegexOption.IGNORE_CASE),
            "Terror" to Regex("(terror|horror)", RegexOption.IGNORE_CASE),
            "Romance" to Regex("(romance|romantico|romântico)", RegexOption.IGNORE_CASE),
            "Drama" to Regex("(drama)", RegexOption.IGNORE_CASE),
            "Documentário" to Regex("(documentario|documentário|documentary)", RegexOption.IGNORE_CASE)
        )
    }

    suspend fun runOnce(): Result = mutex.withLock {
        val start = System.currentTimeMillis()
        if (start - lastRunMilli < REPEAT_COOLDOWN_MS) {
            return Result(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        }

        val rows = try { db.contentWorkDao().getActiveWorksWithCategories() } catch (e: Exception) {
            Log.w(TAG, "getActiveWorksWithCategories falhou: ${e.message}")
            return Result(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
        }
        if (rows.isEmpty()) { Log.d(TAG, "Sem works ativas para classificar"); return Result(0,0,0,0,0,0,0,0,0,0,0) }

        // Resolve category_id→name (o content_source grava só o id; o nome real está em categories).
        val catName = HashMap<String, String>()
        try { for (c in db.categoryDao().getAllCategories()) if (c.category_id.isNotBlank()) catName[c.category_id] = c.category_name } catch (e: Exception) {
            Log.w(TAG, "Mapa de categorias falhou (offline?): ${e.message}")
        }

        val workDao = db.contentWorkDao()
        var classified = 0
        var platformSeeded = 0
        var kidsHigh = 0; var kidsMedium = 0
        var animeHigh = 0; var animeMedium = 0
        var audienceKnown = 0; var genresKnown = 0; var ageRatingKnown = 0

        for (row in rows) {
            val dims = classifyRow(row, catName)

            val changed = workDao.updateClassification(
                id = row.work_id,
                platformId = dims.platformId,
                platformSource = dims.platformSource,
                audience = dims.audience,
                ageRating = dims.ageRating,
                ageRatingRegion = "BR",
                ageRatingSource = dims.ageRatingSource,
                ageRatingConfidence = dims.ageRatingConfidence,
                genres = dims.genres,
                isKids = dims.isKids,
                kidsSource = dims.kidsSource,
                kidsConfidence = dims.kidsConfidence,
                isAnime = dims.isAnime,
                animeSource = dims.animeSource,
                animeConfidence = dims.animeConfidence,
                isAdult = dims.isAdult,
                adultSource = dims.adultSource,
                adultConfidence = dims.adultConfidence,
                score = dims.score,
                classifiedAt = start
            )
            if (changed > 0) {
                // COALESCE: 1 linha atualizada mesmo quando só classified_at mudou.
                // Métricas contam obras com pelo menos um sinal REAL preenchido.
                val real = dims.platformId != null || dims.audience != null || dims.genres != null ||
                    dims.ageRating != null || dims.isKids != null || dims.isAnime != null || dims.isAdult != null
                if (real) classified++
                else continue
            }

            if (dims.kidsConfidence == "HIGH") kidsHigh++ else if (dims.kidsConfidence != null) kidsMedium++
            if (dims.animeConfidence == "HIGH") animeHigh++ else if (dims.animeConfidence != null) animeMedium++
            if (dims.audience != null) audienceKnown++
            if (dims.genres != null) genresKnown++
            if (dims.ageRating != null) ageRatingKnown++
            if (dims.platformId != null) platformSeeded++
        }

        val elapsed = System.currentTimeMillis() - start
        lastRunMilli = start
        val r = Result(rows.size, classified, platformSeeded, kidsHigh, kidsMedium, animeHigh, animeMedium, audienceKnown, genresKnown, ageRatingKnown, elapsed)
        Log.i(TAG, "B5b classificação local: ativas=${r.activeWorks} classificadas=$classified plataforma=$platformSeeded kidsH=$kidsHigh kidsM=$kidsMedium aniH=$animeHigh aniM=$animeMedium aud=$audienceKnown gen=$genresKnown age=$ageRatingKnown (${elapsed}ms)")
        r
    }

    /** Decisão multidimensional de UMA obra (uma linha content_work). */
    private fun classifyRow(row: ContentWorkDao.ActiveWorkRow, catName: Map<String, String>): Dims {
        // Resolve ids de categoria → nomes reais (content_source guarda só category_id).
        val categoryNames = row.cats.orEmpty().split('|')
            .mapNotNull { catName[it] }
            .filter { it.isNotBlank() }
        val cats = categoryNames.joinToString("|").lowercase()
        val titleNorm = row.title.lowercase()

        // ── Plataforma (seed por PlatformMapper sobre categorias, preserva confiável) ──
        var platformId: String? = row.platform_id
        var platformSource: String? = row.platform_id?.let { null } // não reescreve o que já tem
        if (platformId == null) {
            for (c in categoryNames) {
                val conf = PlatformMapper.detectPlatformConfident(c.takeIf { it.isNotBlank() })
                if (conf != null && conf != "maxx") { platformId = conf; platformSource = "local_category"; break }
            }
        }

        // ── ADENDO: DIMENSÃO ADULT (MAXXRED priority 2026-09-07) ──
        // Se explicitamente Adult/XXX na categoria → MAXXRED (is_adult=1) e NÃO classificado em
        // plataforma comum (netflix/prime/disney/max/...). platform 'hot' (MAXXRED) já é o destino.
        // Adult ≠ 18+ (ageRating); 18 normal não é Adult. Live/stale ficam fora na query.
        var isAdult: Int? = null
        var adultSource: String? = null
        var adultConfidence: String? = null
        if (ADULT_CATEGORY_RE.containsMatchIn(cats) || ADULT_CATEGORY_RE.containsMatchIn(titleNorm)) {
            isAdult = 1
            adultSource = "local_category_adult"
            adultConfidence = "HIGH"
            // Adult ganha sobre QUALQUER plataforma comum (caso "XXX NETFLIX"/"NETFLIX ADULT").
            if (platformId != null && platformId != "hot") {
                // Não sobrescreve platform_id já confiável se já for hot; caso contrário anula
                // plataforma comum: adult vai para MAXXRED (sem platform_id comum).
                if (platformSource != "platform_cache") platformId = null
                platformId = "hot"
                platformSource = "adult_override"
            } else if (platformId == null) {
                platformId = "hot"
                platformSource = "adult_category"
            }
        } else if (platformId == "hot") {
            // Já estava em MAXXRED (hot) por classificação anterior → permanece adult.
            isAdult = 1
            adultSource = "platform_hot"
            adultConfidence = "MEDIUM"
        }

        // ── Kids (conservador) ──
        var isKids: Int? = null
        var kidsSource: String? = null
        var kidsConfidence: String? = null
        if (ADULT_BLOCK_RE.containsMatchIn(cats) || ADULT_BLOCK_RE.containsMatchIn(titleNorm)) {
            isKids = 0 // sinal adulto presente → NUNCA kids
            kidsSource = "adult_signal"; kidsConfidence = "HIGH"
        } else {
            val titleKids = KIDS_TITLE_RE.containsMatchIn(titleNorm)
            val catKids = KIDS_CATEGORY_RE.containsMatchIn(cats)
            val genreKids = KIDS_GENRE_RE.containsMatchIn(cats)
            // Título ou categoria explicitamente infantil → HIGH
            if (titleKids || catKids) {
                isKids = 1
                kidsSource = if (titleKids) "local_title_kids" else "local_category"
                kidsConfidence = "HIGH"
            } else if (genreKids) {
                // Animation/Family por si só NÃO basta (adultas existem): MEDIUM e conta
                // como candidato, mas coleção Kids exige HIGH → não entra automaticamente.
                isKids = 0 // conservador: animation adulta não vira Kids
                kidsSource = "local_genre"; kidsConfidence = "MEDIUM"
            }
        }
        // (is_kids permanece null = UNKNOWN sem sinal confiável)

        // ── Anime (tag, NÃO plataforma; Animation !== Anime) ──
        var isAnime: Int? = null
        var animeSource: String? = null
        var animeConfidence: String? = null
        val titleAnime = ANIME_TITLE_RE.containsMatchIn(titleNorm)
        val catAnime = ANIME_CATEGORY_RE.containsMatchIn(cats)
        if ((titleAnime || catAnime) && !ANIME_FAKE_RE.containsMatchIn(cats)) {
            isAnime = 1
            animeSource = if (titleAnime) "local_title_anime" else "local_category"
            animeConfidence = "HIGH"
        } else if (ANIME_FAKE_RE.containsMatchIn(cats) && !titleAnime) {
            // Só "Animation"/"animação" (ocidental) OU "anime" + sinais ocidentais → NÃO anime.
            isAnime = 0
            animeSource = "local_genre_not_anime"; animeConfidence = "MEDIUM"
        }
        // (is_anime null = UNKNOWN)

        // ── Audience (deriva dos sinais locais) ──
        var audience: String? = null
        if (isKids == 1 && kidsConfidence == "HIGH") audience = "KIDS"
        else if (isAdult == 1) audience = "ADULT"
        else if (isAnime == 1 && animeConfidence == "HIGH") audience = "ANIME"
        if (audience == null && (row.match_state == "TMDB_EXACT") && isAnime == 1) audience = "TEEN"
        // UNKNOWN fica null (a coluna audience fica null até melhor evidência)

        // ── Genres (local, reusa hints) ──
        var genres: String? = null
        if (cats.isNotBlank()) {
            val found = GENRE_HINT_RE.mapNotNull { (label, re) -> if (re.containsMatchIn(cats)) label else null }.distinct()
            if (found.isNotEmpty()) genres = found.joinToString(",")
        }

        // ── AgeRating (local; sem TMDB remoto neste B5b) ──
        var ageRating: String? = null
        var ageRatingSource: String? = null
        var ageRatingConfidence: String? = null
        if (audience == "ADULT") { ageRating = "18"; ageRatingSource = "adult_signal"; ageRatingConfidence = "HIGH" }
        else if (audience == "KIDS") { ageRating = "L"; ageRatingSource = "kids_signal"; ageRatingConfidence = "HIGH" }
        // else null/unknown

        // ── score (soma de sinais fornecidos, mexer nunca) ──
        var score = 0f
        if (kidsConfidence == "HIGH") score += 1f
        if (animeConfidence == "HIGH") score += 1f
        if (audience != null) score += 0.5f
        if (genres != null) score += 0.5f

        return Dims(
            platformId, platformSource, audience, ageRating, ageRatingSource, ageRatingConfidence,
            genres, isKids, kidsSource, kidsConfidence, isAnime, animeSource, animeConfidence,
            isAdult, adultSource, adultConfidence,
            if (score > 0f) score else null
        )
    }

    /** Resultado de uma linha — mapeado 1:1 para os parâmetros do updateClassification. */
    data class Dims(
        val platformId: String? = null,
        val platformSource: String? = null,
        val audience: String? = null,
        val ageRating: String? = null,
        val ageRatingSource: String? = null,
        val ageRatingConfidence: String? = null,
        val genres: String? = null,
        val isKids: Int? = null,
        val kidsSource: String? = null,
        val kidsConfidence: String? = null,
        val isAnime: Int? = null,
        val animeSource: String? = null,
        val animeConfidence: String? = null,
        val isAdult: Int? = null,
        val adultSource: String? = null,
        val adultConfidence: String? = null,
        val score: Float? = null
    )
}
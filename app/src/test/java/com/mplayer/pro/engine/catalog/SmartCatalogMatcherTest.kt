package com.mplayer.pro.engine.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * B4b: teste de dedupe controlado (casos A–E da spec), JVM puro.
 * Não toca produção, banco ou rede.
 */
class SmartCatalogMatcherTest {

    private fun keyOf(name: String, explicitYear: String? = null, type: String = "movie", server: Int = 1, stream: Int = 100, tmdb: Int? = null): SmartCatalogMatcher.CanonicalIdentity =
        SmartCatalogMatcher.canonicalIdentity(
            SmartCatalogMatcher.analyze(name, explicitYear), type, server, stream, tmdb
        )

    // A) mesmo TMDB ID + nomes/títulos diferentes → MESMA obra (1 work / 2 sources)
    @Test
    fun `A - mesmo tmdb id une mesmo com titulo sujo`() {
        val a = keyOf("Avatar (2009) [1080p] DUB", tmdb = 19995)
        val b = keyOf("AVATAR", explicitYear = "2009", stream = 777, tmdb = 19995)
        assertEquals(a.key, b.key)
        assertEquals("tmdb:19995:movie", a.key)
        assertEquals(SmartCatalogMatcher.MatchState.TMDB_EXACT, a.state)
    }

    // B) mesmo título + anos diferentes → OBRAS DIFERENTES (IT 1990 vs IT 2017)
    @Test
    fun `B - mesmo titulo anos diferentes nao une`() {
        val it1990 = keyOf("IT (1990)")
        val it2017 = keyOf("IT (2017)")
        assertNotEquals(it1990.key, it2017.key)
        assertEquals("ny:it:1990:movie", it1990.key)
        assertEquals("ny:it:2017:movie", it2017.key)
    }

    // C) mesmo título movie vs series → OBRAS DIFERENTES
    @Test
    fun `C - filme e serie nunca unem`() {
        val movie = keyOf("The Flash (2018)", type = "movie")
        val series = keyOf("The Flash (2018)", type = "series")
        assertNotEquals(movie.key, series.key)
    }

    // D) título sujo + TMDB id → chave TMDB manda, nome não importa
    @Test
    fun `D - titulo sujo com tmdb colapsa na chave tmdb`() {
        val dirty = keyOf("Avatar: O Retorno do Planeta 4K HDR10 DUBLADO | ID: 45123", tmdb = 19995)
        val clean = keyOf("avatar", explicitYear = "2009", tmdb = 19995)
        assertEquals(clean.key, dirty.key)
    }

    // E) sem TMDB + sem ano → UNRESOLVED por FONTE (nunca mescla automático)
    @Test
    fun `E - sem ano sem tmdb nunca mescla`() {
        val s1 = keyOf("Avatar", stream = 100)
        val s2 = keyOf("Avatar", stream = 200)
        assertNotEquals(s1.key, s2.key) // duas fontes, duas obras até haver evidência
        assertEquals(SmartCatalogMatcher.MatchState.UNRESOLVED, s1.state)
        assertEquals("un:1:100:movie", s1.key)
        assertEquals("un:1:200:movie", s2.key)
    }

    // HIGH: título normalizado + ano + tipo → une mesmo com qualidade/áudio diferentes
    @Test
    fun `HIGH - norm+ano+tipo une variantes`() {
        val a = keyOf("Avatar (2009) 1080p")
        val b = keyOf("AVATAR 4K HDR DUBLADO", explicitYear = "2009")
        assertEquals(a.key, b.key)
        assertEquals("ny:avatar:2009:movie", a.key)
    }

    // decideMerge: tmdb diferentes NUNCA unem, mesmo título
    @Test
    fun `decideMerge - tmdb diferentes bloqueia`() {
        val r = SmartCatalogMatcher.decideMerge(
            existingTmdbId = 19995, existingNorm = "avatar", existingYear = "2009", existingType = "movie",
            candidateTmdbId = 76600, candidateNorm = "avatar", candidateYear = "2009", candidateType = "movie"
        )
        assertNull(r)
    }

    // decideMerge: um lado tmdb, outro não, título+ano batem → HIGH
    @Test
    fun `decideMerge - tmdb vs sem tmdb com titulo ano bate`() {
        val r = SmartCatalogMatcher.decideMerge(
            existingTmdbId = 19995, existingNorm = "avatar", existingYear = "2009", existingType = "movie",
            candidateTmdbId = null, candidateNorm = "avatar", candidateYear = "2009", candidateType = "movie"
        )
        assertEquals(SmartCatalogMatcher.MatchState.HIGH_TITLE_YEAR, r)
    }

    // qualidade: só resolve quando numérica explícita; 4K vira label, não resolução
    @Test
    fun `qualidade honesta - 4K nao vira resolucao`() {
        val a = SmartCatalogMatcher.analyze("Blade Runner 2049 4K HDR10")
        assertEquals("4K", a.qualityLabel)
        assertNull(a.resolution)
        assertEquals("HDR10", a.hdrType)
        val b = SmartCatalogMatcher.analyze("Blade Runner 2049 2160p Dolby Vision")
        assertEquals("2160p", b.resolution)
        assertEquals("Dolby Vision", b.hdrType)
    }

    // normalização não colapsa homônimos com anos diferentes
    @Test
    fun `normalize - acentos e tokens removidos`() {
        assertEquals("corrida contra o tempo", SmartCatalogMatcher.normalizeTitle("Corrida Contra o Tempo (2025) [1080p]"))
        // "Capítulo Dois" é parte do título — não é junk; IT 2019 ≠ IT 2017 (anos e títulos diferentes)
        assertEquals("it capitulo dois", SmartCatalogMatcher.normalizeTitle("IT - Capítulo Dois (2019) DUB"))
        assertEquals("it", SmartCatalogMatcher.normalizeTitle("IT (1990)"))
    }

    // FASE 1: Amostras reais de auditoria (A Poet, Resident Evil, preservação de letras legítimas)
    @Test
    fun `fase1 - A Poet com tag L isolada antes do ano extrai ano e titulo limpo`() {
        val analysis = SmartCatalogMatcher.analyze("A Poet (L) 2026")
        assertEquals("2026", analysis.year)
        assertEquals("a poet", analysis.normalizedTitle)
        assertEquals("LEG", analysis.audioLabel)

        // Comprovando que a chave canônica HIGH_TITLE_YEAR une com a versão limpa "A Poet (2026)"
        val keyWithTag = keyOf("A Poet (L) 2026")
        val keyClean = keyOf("A Poet (2026)")
        assertEquals(keyClean.key, keyWithTag.key)
        assertEquals("ny:a poet:2026:movie", keyWithTag.key)
    }

    @Test
    fun `fase1 - Resident Evil com multiplas fontes preserva identidade canonica`() {
        val s1 = keyOf("Resident Evil (2002) [1080p] DUB", server = 1, stream = 101, tmdb = 1576)
        val s2 = keyOf("Resident Evil 4K UHD LEGENDADO", explicitYear = "2002", server = 2, stream = 202, tmdb = 1576)
        assertEquals("tmdb:1576:movie", s1.key)
        assertEquals(s1.key, s2.key)
        assertEquals(SmartCatalogMatcher.MatchState.TMDB_EXACT, s1.state)
    }

    @Test
    fun `fase1 - nao remove letras legitimas como L e D de nomes de filmes`() {
        assertEquals("paul", SmartCatalogMatcher.normalizeTitle("Paul (2011)"))
        assertEquals("soul", SmartCatalogMatcher.normalizeTitle("Soul (2020) [4K]"))
        assertEquals("lucy", SmartCatalogMatcher.normalizeTitle("Lucy (2014) DUB"))
        assertEquals("kill bill", SmartCatalogMatcher.normalizeTitle("Kill Bill (2003)"))
        assertEquals("all the money", SmartCatalogMatcher.normalizeTitle("All the Money (2017)"))
    }

    @Test
    fun `fase1 - dois titulos semelhantes de obras diferentes com anos ou tipos distintos`() {
        val movie1990 = keyOf("IT (1990)", type = "movie")
        val movie2017 = keyOf("IT (2017)", type = "movie")
        val series = keyOf("IT (1990)", type = "series")

        assertNotEquals(movie1990.key, movie2017.key)
        assertNotEquals(movie1990.key, series.key)
    }
}

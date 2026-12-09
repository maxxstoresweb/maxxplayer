package com.mplayer.pro.engine.catalog

import org.junit.Test
import org.junit.Assert.*

/**
 * F0 (frente 691): testes sobre o CÓDIGO REAL.
 *
 * WorkTitleQuery é o objeto usado pela PRODUÇÃO (WorkConsolidationPipeline
 * delega a ele). Esta suíte importa a implementação real — nenhuma cópia
 * de regex/normalização vive aqui. O bug da YEAR_TRAILING_QUERY malformada
 * (que passou 16/16 na suíte por réplica e explodiu na TV Box) não pode
 * mais acontecer: o que este arquivo testa é exatamente o que roda.
 */
class WorkTitleQueryTest {

    // ── Ano na query ──

    @Test
    fun titleWithoutYear_anoCorreto_removidoDaQuery() {
        assertEquals("Dahmer", WorkTitleQuery.titleWithoutYear("Dahmer 2002", 2002))
    }

    @Test
    fun titleWithoutYear_anoDivergente_naoRemovido() {
        // year=2000 difere do token 1999 → token é número legítimo do título, fica
        assertEquals("Matrix 1999", WorkTitleQuery.titleWithoutYear("Matrix 1999", 2000))
    }

    @Test
    fun titleWithoutYear_anoEmParentesesCorreto_removido() {
        assertEquals("1917", WorkTitleQuery.titleWithoutYear("1917 (2019)", 2019))
    }

    @Test
    fun titleWithoutYear_anoEmParentesesDivergente_naoRemovido() {
        assertEquals("Matrix (1999)", WorkTitleQuery.titleWithoutYear("Matrix (1999)", 2000))
    }

    @Test
    fun titleWithoutYear_anoIsoladoIguaoAoAnoLocal_guardAntiVazio() {
        // "1917" com year=1917: remoção geraria query vazia → mantém título original
        assertEquals("1917", WorkTitleQuery.titleWithoutYear("1917", 1917))
    }

    @Test
    fun titleWithoutYear_tituloSemAno_mantemOriginal() {
        assertEquals("Matrix", WorkTitleQuery.titleWithoutYear("Matrix", 1999))
    }

    // ── Casos de ano duplicado comprovados (harness year-dup-harness) ──

    @Test
    fun titleWithoutYear_anoDuplicado_parenEParen() {
        // "Night Stalker 2021 (2021)" → remove 2021 dos dois locais
        assertEquals("Night Stalker: Tortura e Terror", WorkTitleQuery.titleWithoutYear("Night Stalker: Tortura e Terror 2021 (2021)", 2021))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_tituloComAnoEParen() {
        assertEquals("Título", WorkTitleQuery.titleWithoutYear("Título 2021 (2021)", 2021))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_apenasParen() {
        assertEquals("Título", WorkTitleQuery.titleWithoutYear("Título (2021)", 2021))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_apenasAno() {
        assertEquals("Título", WorkTitleQuery.titleWithoutYear("Título 2021", 2021))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_parenDuplicado() {
        assertEquals("Título", WorkTitleQuery.titleWithoutYear("Título (2021) (2021)", 2021))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_anoERParen() {
        assertEquals("Título", WorkTitleQuery.titleWithoutYear("Título 2021 2021", 2021))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_idosoComParen() {
        // 1917 (year 2019): o 1917 é número legítimo do título, só sai o 2019 do paren
        assertEquals("1917", WorkTitleQuery.titleWithoutYear("1917", 2019))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_numeroLegitimoComParen() {
        // 300 (year 2007): só o 2007 sai do paren
        assertEquals("300", WorkTitleQuery.titleWithoutYear("300", 2007))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_numeroCurtoNaoE19xx20xx() {
        // 24 (year 2001): 24 não é 19xx/20xx → nunca removido
        assertEquals("24", WorkTitleQuery.titleWithoutYear("24", 2001))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_se7enComParen() {
        // Se7en (year 1995): só o 1995 sai do paren
        assertEquals("Se7en", WorkTitleQuery.titleWithoutYear("Se7en", 1995))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_parenVazioParaVazio() {
        // (2021) (year 2021): vazio após limpeza → guard anti-vazio devolve original
        assertEquals("(2021)", WorkTitleQuery.titleWithoutYear("(2021)", 2021))
    }

    @Test
    fun titleWithoutYear_anoDuplicado_numeroSimplesComAno() {
        // 2021 (year 2021): só o ano válido sai
        assertEquals("2021", WorkTitleQuery.titleWithoutYear("2021", 2021))
    }

    // ── Números legítimos do título ──

    @Test
    fun titleWithoutYear_numeroLegitimoPreservado() {
        // "95" não é 19xx/20xx → nunca removido; só o ano validado sai da query
        assertEquals(
            "KLASS 95 O Poder da Beleza",
            WorkTitleQuery.titleWithoutYear("KLASS 95 O Poder da Beleza 2024", 2024)
        )
    }

    @Test
    fun titleWithoutYear_multiplosAnos_apenasOValidadoRemovido() {
        val result = WorkTitleQuery.titleWithoutYear("Saga 2020 Parte 2021", 2020)
        assertTrue(result.contains("2021"))
        assertFalse(result.contains("2020"))
    }

    @Test
    fun titleWithoutYear_qualidadeDepoisDoAno_preservada() {
        assertEquals("Superman 4K", WorkTitleQuery.titleWithoutYear("Superman 2025 4K", 2025))
    }

    @Test
    fun titleWithoutYear_tituloVazio_retornaVazioSemCrash() {
        assertEquals("", WorkTitleQuery.titleWithoutYear("", 2020))
    }

    @Test
    fun titleWithoutYear_apenasEspacos_retornaVazio() {
        assertEquals("", WorkTitleQuery.titleWithoutYear("   ", 2020))
    }

    // ── Edge case documentado (Blade Runner 2049) ──

    @Test
    fun titleWithoutYear_anoParteDoTituloVerdadeiro_casoDocumentado() {
        // Edge aceito: query "Blade Runner", mas yearMatch ±1 (2048–2050) rejeita o
        // resultado real (2017) → NoMatch seguro, sem falso merge. Mesmo destino e
        // custo de 1 chamada do comportamento antigo.
        assertEquals("Blade Runner", WorkTitleQuery.titleWithoutYear("Blade Runner 2049", 2049))
        assertFalse(WorkTitleQuery.yearMatch(2017, 2049))
    }

    // ── Normalização (código real do Safe Matcher) ──

    @Test
    fun normalizacao_acentosRemovidos() {
        assertEquals("saopaulo", WorkTitleQuery.normalizeForMatch("São Paulo"))
    }

    @Test
    fun normalizacao_pontuacaoRemovida() {
        assertEquals("opoderdabeleza", WorkTitleQuery.normalizeForMatch("O Poder da Beleza!"))
    }

    @Test
    fun normalizacao_minusculasENumeros() {
        assertEquals("klass95", WorkTitleQuery.normalizeForMatch("KLASS 95"))
    }

    // ── Compatibilidade de títulos (Safe Matcher) ──

    @Test
    fun titleCompat_igualdadeExata() {
        assertTrue(WorkTitleQuery.titleCompat("matrix", "Matrix"))
    }

    @Test
    fun titleCompat_contencaoLocalContemResultado() {
        assertTrue(WorkTitleQuery.titleCompat("dahmer", "Dahmer Monster The Jeffrey Dahmer Story"))
    }

    @Test
    fun titleCompat_contencaoResultadoContemLocal() {
        assertTrue(WorkTitleQuery.titleCompat("dahmer monster", "Dahmer"))
    }

    @Test
    fun titleCompat_semCorrespondencia() {
        assertFalse(WorkTitleQuery.titleCompat("matrix", "inception"))
    }

    @Test
    fun titleCompat_nullRejeitado() {
        assertFalse(WorkTitleQuery.titleCompat("matrix", null))
    }

    // ── yearMatch (Safe Matcher ±1) ──

    @Test
    fun yearMatch_anoExato() {
        assertTrue(WorkTitleQuery.yearMatch(2002, 2002))
    }

    @Test
    fun yearMatch_maisOuMenosUm() {
        assertTrue(WorkTitleQuery.yearMatch(2001, 2002))
        assertTrue(WorkTitleQuery.yearMatch(2003, 2002))
    }

    @Test
    fun yearMatch_foraDaJanela() {
        assertFalse(WorkTitleQuery.yearMatch(2000, 2002))
        assertFalse(WorkTitleQuery.yearMatch(2004, 2002))
    }

    @Test
    fun yearMatch_anoAusenteOuZeroRejeitado() {
        assertFalse(WorkTitleQuery.yearMatch(null, 2002))
        assertFalse(WorkTitleQuery.yearMatch(0, 2002))
    }

    // ── Rejeição de correspondência insegura (Safe Matcher end-to-end via componentes reais) ──

    @Test
    fun safeMatcher_candidatoSemAnoRejeitadoMesmoComTituloCerto() {
        // título bate, mas candidato sem ano não é match seguro
        val norm = WorkTitleQuery.normalizeForMatch("Dahmer 2002")
        val compat = WorkTitleQuery.titleCompat(norm, "Dahmer")
        assertTrue(compat)                 // título compatível
        assertFalse(WorkTitleQuery.yearMatch(null, 2002)) // mas ano ausente → rejeita
    }

    @Test
    fun safeMatcher_anoErradoRejeitado() {
        val norm = WorkTitleQuery.normalizeForMatch("Dahmer 2002")
        assertTrue(WorkTitleQuery.titleCompat(norm, "Dahmer"))
        assertFalse(WorkTitleQuery.yearMatch(2017, 2002)) // título certo, ano errado → não une
    }
}

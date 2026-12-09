package com.mplayer.pro.engine.catalog

import java.text.Normalizer
import java.util.Locale

/**
 * WorkTitleQuery (F0, frente 691): lógica REAL de consulta/normalização do E1.
 *
 * Extraída 1:1 de WorkConsolidationPipeline (mesmas regexes, mesmos guards,
 * mesmo comportamento) para eliminar a suíte por réplica: o pipeline de
 * produção DELEGA a este objeto e os testes importam exatamente ESTA
 * implementação — nenhuma cópia da regex existe em teste.
 *
 * Regras preservadas (comprovadas nos 2 ciclos físicos na MXQ PRO):
 *  - remoção do ano SOMENTE quando o token é exatamente o ano validado;
 *  - números legítimos do título (ex.: "KLASS 95") nunca removidos;
 *  - guard anti-vazio ("1917" com year=1917 mantém o título original);
 *  - Safe Matcher: título compatível + ano ±1, ambiguidade rejeita;
 *  - normalização sem acentos, minúscula, alfanumérica.
 */
object WorkTitleQuery {

    private val YEAR_PAREN_QUERY = Regex("\\((19\\d{2}|20\\d{2})\\)")
    private val YEAR_TRAILING_QUERY = Regex("(?:^|[\\s._\\-])((?:19|20)\\d{2})(?=$|[\\s._\\-\\[\\]()])")

    /**
     * Query de busca: remove do título TODAS as ocorrências do ano que já estamos
     * validando separadamente (ex.: "Night Stalker 2021 (2021)" → "Night Stalker",
     * com year=2021 seguindo na consulta TMDB). Nunca remove números legítimos
     * do título: só remove tokens exatamente iguais ao ano validado (year).
     * Se o resultado ficar vazio (obra "1917" com year=1917), mantém o título
     * original. Ano divergente nunca é removido ("Matrix 1999" com year=2000 fica).
     * Não altera normalized_title persistido nem chaves canônicas — é só a query.
     */
    fun titleWithoutYear(title: String, year: Int): String {
        val y = year.toString()
        var result = title

        // Remove TODAS as ocorrências do ano validado entre parênteses.
        result = YEAR_PAREN_QUERY.replace(result) { m ->
            if (m.groupValues[1] == y) " " else m.value
        }

        // Remove TODAS as ocorrências do ano validado como token trailing
        // (separado por espaço/ponto/hífen/underline), preservando números
        // legítimos (o lookahead só casa anos com separador após, nunca no meio
        // do título) e anos divergentes.
        result = YEAR_TRAILING_QUERY.replace(result) { m ->
            if (m.groupValues[1] == y) "" else m.value
        }

        result = result.replace(Regex("\\s+"), " ").trim()
        return if (result.isBlank()) title.trim() else result
    }

    /** Normalização idêntica à do Safe Matcher (sem acentos, minúscula, alfanumérico). */
    fun normalizeForMatch(t: String): String {
        val noAccents = Normalizer.normalize(t.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
        return noAccents.replace(Regex("[^a-z0-9]"), "")
    }

    /** Título compatível: igualdade ou contenção após normalização (mesmo critério do Safe Matcher). */
    fun titleCompat(normLocal: String, other: String?): Boolean {
        if (other == null) return false
        val normRes = normalizeForMatch(other)
        return normLocal == normRes || normLocal.contains(normRes) || normRes.contains(normLocal)
    }

    /** Ano do resultado compatível com o ano local (±1, Safe Matcher). */
    fun yearMatch(resultYear: Int?, localYear: Int): Boolean {
        if (resultYear == null || resultYear == 0) return false
        return resultYear in (localYear - 1)..(localYear + 1)
    }
}

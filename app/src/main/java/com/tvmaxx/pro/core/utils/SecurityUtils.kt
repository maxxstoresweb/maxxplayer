package com.tvmaxx.pro.core.utils

/**
 * Utilitário global para segurança e filtragem de conteúdo sensível.
 */
object SecurityUtils {

    private val ADULT_KEYWORDS = listOf(
        "adulto", "🔞", "xxx", "sex", "hentai", "hot", "porn", "erotic", "erótico", 
        "+18", "18+", "onlyfans", "venuz", "venus", "playboy", "prive", "privado",
        "redlight", "sexy", "hardcore", "softcore", "adults", "pin", "plus", "prateada"
    )

    /**
     * Verifica se o nome de uma categoria ou canal contém palavras-chave de conteúdo adulto.
     */
    fun isAdultContent(name: String?): Boolean {
        if (name.isNullOrEmpty()) return false
        val lower = name.lowercase()
        return ADULT_KEYWORDS.any { lower.contains(it) }
    }
}

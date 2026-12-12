// Turkish-aware case and accent folding for search queries and app labels.
// Why custom folding: standard lowercase turns Turkish 'İ' into 'i' + combining dot, and does not fold 'ı' to 'i'.
// Arama sorguları ve uygulama adları için Türkçe büyük/küçük harf ve aksan katlama.
// Neden özel katlama: standart küçük harf 'İ'yi 'i' + birleştirici noktaya çevirir ve 'ı'yı 'i'ye eşlemez.
package com.shurai.ruby.feature.search.provider

import java.text.Normalizer
import java.util.Locale

object TurkishNormalizer {
    private val COMBINING_MARKS = Regex("\\p{InCombiningDiacriticalMarks}+")

    /**
     * Folds Turkish letters (İ/I/ı/i -> i, ş/Ş -> s, ğ/Ğ -> g, ü/Ü -> u, ö/Ö -> o, ç/Ç -> c)
     * and strips other diacritics so users can search with or without accents.
     *
     * Türkçe harfleri (İ/I/ı/i -> i, ş/Ş -> s, ğ/Ğ -> g, ü/Ü -> u, ö/Ö -> o, ç/Ç -> c) ve
     * diğer aksanları katlar; kullanıcı aksanlı ya da aksansız arama yapabilir.
     */
    fun normalize(input: String): String {
        if (input.isEmpty()) return ""
        val folded = buildString(input.length) {
            for (ch in input) {
                when (ch) {
                    'İ', 'I', 'ı', 'i' -> append('i')
                    'Ş', 'ş' -> append('s')
                    'Ğ', 'ğ' -> append('g')
                    'Ü', 'ü' -> append('u')
                    'Ö', 'ö' -> append('o')
                    'Ç', 'ç' -> append('c')
                    else -> append(ch)
                }
            }
        }
        val decomposed = Normalizer.normalize(folded, Normalizer.Form.NFD)
        return COMBINING_MARKS.replace(decomposed, "").lowercase(Locale.ROOT)
    }
}

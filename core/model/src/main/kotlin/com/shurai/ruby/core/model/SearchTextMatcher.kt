// Turkish-aware text normalization and app/label matcher shared by Search and Drawer.
// Why in core:model: feature:search and feature:drawer never depend on each other, yet both need
// identical Turkish folding, word-start matching and CamelCase/multi-word initials ("tt" -> TikTok, "gm" -> Google Maps).
//
// Arama ve Çekmece'nin paylaştığı Türkçe duyarlı metin katlama ve uygulama/etiket eşleyici.
// Neden core:model içinde: feature:search ve feature:drawer birbirini görmez ama ikisi de aynı
// Türkçe katlama, kelime başı ve baş harf eşleşmesine ("tt" -> TikTok, "gm" -> Google Maps) ihtiyaç duyar.
package com.shurai.ruby.core.model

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

object AppMatcher {
    const val SCORE_EXACT = 400
    const val SCORE_PREFIX = 300
    const val SCORE_WORD_START = 200
    const val SCORE_INITIALS = 150
    const val SCORE_CONTAINS = 100

    private val WORD_SPLIT = Regex("[^a-z0-9]+")

    /**
     * Scores [label] against [query] using Turkish folding, word-start matching, and
     * word/CamelCase initials ("tt" -> TikTok, "gm" -> Google Maps, "sr"/"şr" -> Şehir Rehberi).
     * Higher score = stronger match; 0 = no match.
     *
     * [label]'ı [query]'ye karşı Türkçe katlama, kelime başı ve kelime/CamelCase baş harfleriyle
     * ("tt" -> TikTok, "gm" -> Google Maps, "sr"/"şr" -> Şehir Rehberi) puanlar. 0 = eşleşme yok.
     */
    fun score(label: String, query: String): Int {
        val normQuery = TurkishNormalizer.normalize(query.trim())
        if (normQuery.isEmpty()) return 0
        val normLabel = TurkishNormalizer.normalize(label)
        if (normLabel.isEmpty()) return 0

        return when {
            normLabel == normQuery -> SCORE_EXACT
            normLabel.startsWith(normQuery) -> SCORE_PREFIX
            matchesWordStart(normLabel, normQuery) -> SCORE_WORD_START
            matchesInitials(label, normQuery) -> SCORE_INITIALS
            normLabel.contains(normQuery) -> SCORE_CONTAINS
            else -> 0
        }
    }

    private fun matchesWordStart(normLabel: String, normQuery: String): Boolean =
        normLabel.split(WORD_SPLIT).any { word -> word.isNotEmpty() && word.startsWith(normQuery) }

    /**
     * Extracts normalized first characters of each whitespace/punctuation/CamelCase token before
     * lowercasing so "TikTok" -> "tt", "Google Maps" -> "gm", and "Şehir Rehberi" -> "sr".
     *
     * Küçük harfe çevirmeden önce boşluk/noktalama/CamelCase parçalarının ilk harflerini çıkarır:
     * "TikTok" -> "tt", "Google Maps" -> "gm", "Şehir Rehberi" -> "sr".
     */
    internal fun extractInitials(rawLabel: String): String {
        if (rawLabel.isEmpty()) return ""
        val sb = StringBuilder()
        var inToken = false
        for (i in rawLabel.indices) {
            val ch = rawLabel[i]
            if (!ch.isLetterOrDigit()) {
                inToken = false
                continue
            }
            val startsNewToken = when {
                !inToken -> true
                ch.isUpperCase() && i > 0 && rawLabel[i - 1].isLowerCase() -> true
                ch.isUpperCase() &&
                    i > 0 && rawLabel[i - 1].isUpperCase() &&
                    i + 1 < rawLabel.length && rawLabel[i + 1].isLowerCase() -> true
                else -> false
            }
            if (startsNewToken) {
                val folded = TurkishNormalizer.normalize(ch.toString())
                if (folded.isNotEmpty()) sb.append(folded[0])
            }
            inToken = true
        }
        return sb.toString()
    }

    private fun matchesInitials(rawLabel: String, normQuery: String): Boolean {
        if (normQuery.length < 2) return false
        // Initials queries are compact letters/digits without spaces.
        // Baş harf sorguları boşluksuz harf/rakam dizisidir.
        if (normQuery.any { !it.isLetterOrDigit() }) return false
        val initials = extractInitials(rawLabel)
        return initials.length >= normQuery.length && initials.startsWith(normQuery)
    }
}

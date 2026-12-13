// Pure JSON parser for Google (Firefox client) and DuckDuckGo autocomplete suggestion responses.
// Why isolated: keeps parsing pure, deterministic and unit-testable without network calls.
//
// Google (Firefox istemcisi) ve DuckDuckGo otomatik tamamlama JSON yanıtları için saf ayrıştırıcı.
// Neden ayrı: ağ çağrısı olmadan saf, kararlı ve birim test edilebilir tutar.
package com.shurai.ruby.feature.search.provider

import com.shurai.ruby.core.model.WebSearchEngine
import org.json.JSONArray
import org.json.JSONException

object WebSuggestionParser {
    const val DEFAULT_LIMIT = 4

    /**
     * Parses suggestions for [engine] from [body], removing blanks, exact matches to [originalQuery]
     * and case-insensitive duplicates, capped at [limit]. Returns empty list on any malformed JSON.
     *
     * [engine] için [body] gövdesinden önerileri ayrıştırır; boşları, [originalQuery] ile birebir
     * aynı olanları ve tekrarları atar, en çok [limit] tane döner. Bozuk JSON'da sessizce boş döner.
     */
    fun parse(
        engine: WebSearchEngine,
        body: String,
        originalQuery: String = "",
        limit: Int = DEFAULT_LIMIT,
    ): List<String> = when (engine) {
        WebSearchEngine.GOOGLE -> parseGoogle(body, originalQuery, limit)
        WebSearchEngine.DUCKDUCKGO -> parseDuckDuckGo(body, originalQuery, limit)
        WebSearchEngine.STARTPAGE, WebSearchEngine.BING -> emptyList()
    }

    /**
     * Google Firefox endpoint format: `["query", ["suggestion 1", "suggestion 2", ...]]`.
     * Google Firefox uç noktası biçimi: `["sorgu", ["öneri 1", "öneri 2", ...]]`.
     */
    fun parseGoogle(
        body: String,
        originalQuery: String = "",
        limit: Int = DEFAULT_LIMIT,
    ): List<String> {
        if (body.isBlank() || limit <= 0) return emptyList()
        return try {
            val root = JSONArray(body)
            if (root.length() < 2) return emptyList()
            val arr = root.optJSONArray(1) ?: return emptyList()
            val raw = ArrayList<String>(arr.length())
            for (i in 0 until arr.length()) {
                val item = arr.optString(i, "")
                if (item.isNotBlank()) raw.add(item)
            }
            cleanAndCap(raw, originalQuery, limit)
        } catch (_: JSONException) {
            emptyList()
        }
    }

    /**
     * DuckDuckGo autocomplete format: `[{"phrase":"suggestion 1"}, {"phrase":"suggestion 2"}]`.
     * DuckDuckGo otomatik tamamlama biçimi: `[{"phrase":"öneri 1"}, {"phrase":"öneri 2"}]`.
     */
    fun parseDuckDuckGo(
        body: String,
        originalQuery: String = "",
        limit: Int = DEFAULT_LIMIT,
    ): List<String> {
        if (body.isBlank() || limit <= 0) return emptyList()
        return try {
            val root = JSONArray(body)
            val raw = ArrayList<String>(root.length())
            for (i in 0 until root.length()) {
                val obj = root.optJSONObject(i) ?: continue
                val phrase = if (obj.isNull("phrase")) "" else obj.optString("phrase", "")
                if (phrase.isNotBlank()) raw.add(phrase)
            }
            cleanAndCap(raw, originalQuery, limit)
        } catch (_: JSONException) {
            emptyList()
        }
    }

    private fun cleanAndCap(raw: List<String>, originalQuery: String, limit: Int): List<String> {
        val normOriginal = originalQuery.trim()
        val result = ArrayList<String>(minOf(raw.size, limit))
        for (entry in raw) {
            val trimmed = entry.trim()
            if (trimmed.isEmpty()) continue
            if (normOriginal.isNotEmpty() && trimmed.equals(normOriginal, ignoreCase = true)) continue
            if (result.any { it.equals(trimmed, ignoreCase = true) }) continue
            result.add(trimmed)
            if (result.size >= limit) break
        }
        return result
    }
}

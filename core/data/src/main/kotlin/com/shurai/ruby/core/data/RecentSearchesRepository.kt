// Persisted recent search queries in DataStore (capped at 10, deduplicated, newest first).
// Why in core:data: both feature:search (reads/adds/deletes) and feature:settings (clears history)
// share the same store without depending on each other.
//
// DataStore'da saklanan son arama sorguları (en çok 10, tekrarsız, en yeni en başta).
// Neden core:data içinde: feature:search (okur/ekler/siler) ve feature:settings (geçmişi temizler)
// birbirini görmeden aynı depoyu paylaşır.
package com.shurai.ruby.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.recentSearchesStore: DataStore<Preferences> by preferencesDataStore(name = "recent_searches")

class RecentSearchesRepository(private val context: Context) {

    val recentSearches: Flow<List<String>> = context.recentSearchesStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs -> decodeHistory(prefs[HISTORY_KEY]) }
        .distinctUntilChanged()

    suspend fun add(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.recentSearchesStore.edit { prefs ->
            val updated = addQuery(decodeHistory(prefs[HISTORY_KEY]), trimmed)
            prefs[HISTORY_KEY] = encodeHistory(updated)
        }
    }

    suspend fun remove(query: String) {
        context.recentSearchesStore.edit { prefs ->
            val updated = removeQuery(decodeHistory(prefs[HISTORY_KEY]), query)
            prefs[HISTORY_KEY] = encodeHistory(updated)
        }
    }

    suspend fun clear() {
        context.recentSearchesStore.edit { prefs ->
            prefs.remove(HISTORY_KEY)
        }
    }

    companion object {
        const val MAX_ITEMS = 10
        private const val SEPARATOR = "\u001F"
        internal val HISTORY_KEY = stringPreferencesKey("recent_queries")

        /**
         * Pure helper: inserts [query] at the front, removes case-insensitive duplicates, and caps at [maxSize].
         * Saf yardımcı: [query]'yi başa ekler, büyük/küçük harf duyarsız tekrarları kaldırır ve [maxSize] ile sınırlar.
         */
        fun addQuery(
            existing: List<String>,
            query: String,
            maxSize: Int = MAX_ITEMS,
        ): List<String> {
            val trimmed = query.trim()
            if (trimmed.isEmpty() || maxSize <= 0) return existing.take(maxSize.coerceAtLeast(0))
            val result = ArrayList<String>(minOf(existing.size + 1, maxSize))
            result.add(trimmed)
            for (item in existing) {
                if (result.size >= maxSize) break
                val clean = item.trim()
                if (clean.isNotEmpty() && !clean.equals(trimmed, ignoreCase = true)) {
                    result.add(clean)
                }
            }
            return result
        }

        fun removeQuery(existing: List<String>, query: String): List<String> =
            existing.filterNot { it.equals(query.trim(), ignoreCase = true) }

        internal fun encodeHistory(items: List<String>): String =
            items.map { it.replace(SEPARATOR, " ").trim() }
                .filter { it.isNotEmpty() }
                .take(MAX_ITEMS)
                .joinToString(SEPARATOR)

        internal fun decodeHistory(raw: String?): List<String> {
            if (raw.isNullOrEmpty()) return emptyList()
            val seen = ArrayList<String>(MAX_ITEMS)
            for (part in raw.split(SEPARATOR)) {
                val trimmed = part.trim()
                if (trimmed.isNotEmpty() && seen.none { it.equals(trimmed, ignoreCase = true) }) {
                    seen.add(trimmed)
                    if (seen.size >= MAX_ITEMS) break
                }
            }
            return seen
        }
    }
}

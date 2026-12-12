// Updater preferences stored in a dedicated DataStore ("update"): pre-release opt-in and last check timestamp.
// Ayrı bir DataStore'da ("update") saklanan güncelleyici tercihleri: ön sürüm seçeneği ve son denetim zamanı.
package com.shurai.ruby.core.update

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// Top-level delegate = one DataStore per process so concurrent accesses never corrupt the file.
// Üst düzey delege = süreç başına tek DataStore, böylece eşzamanlı erişimler dosyayı bozmaz.
private val Context.updateStore: DataStore<Preferences> by preferencesDataStore(name = "update")

class UpdatePreferences(private val context: Context) {

    // Defaults to true because all 0.x releases are pre-releases.
    // Varsayılan true, çünkü 0.x sürümlerinin tümü ön sürümdür.
    val includePrerelease: Flow<Boolean> = context.updateStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs -> prefs[INCLUDE_PRERELEASE] ?: DEFAULT_INCLUDE_PRERELEASE }
        .distinctUntilChanged()

    val lastCheckEpochMs: Flow<Long> = context.updateStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs -> prefs[LAST_CHECK_EPOCH_MS] ?: 0L }
        .distinctUntilChanged()

    suspend fun isIncludePrerelease(): Boolean = includePrerelease.first()

    suspend fun getLastCheckEpochMs(): Long = lastCheckEpochMs.first()

    suspend fun setIncludePrerelease(include: Boolean) {
        context.updateStore.edit { prefs ->
            prefs[INCLUDE_PRERELEASE] = include
        }
    }

    suspend fun setLastCheckEpochMs(epochMs: Long) {
        context.updateStore.edit { prefs ->
            prefs[LAST_CHECK_EPOCH_MS] = epochMs
        }
    }

    private companion object {
        const val DEFAULT_INCLUDE_PRERELEASE = true
        val INCLUDE_PRERELEASE = booleanPreferencesKey("include_prerelease")
        val LAST_CHECK_EPOCH_MS = longPreferencesKey("last_check_epoch_ms")
    }
}

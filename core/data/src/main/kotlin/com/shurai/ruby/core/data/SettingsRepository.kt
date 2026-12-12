// User settings in DataStore Preferences, exposed as a Flow of the Settings model.
// Kullanıcı ayarları DataStore Preferences'ta; Settings modelinin Flow'u olarak verilir.
package com.shurai.ruby.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

// Top-level delegate = one DataStore per process (two instances on one file would corrupt it).
// Üst düzey delege = süreç başına tek DataStore (aynı dosyada iki örnek onu bozar).
private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(private val context: Context) {

    val settings: Flow<Settings> = context.settingsStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs -> prefs.toSettings() }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) = update { it[THEME_MODE] = mode.name }

    suspend fun setColorScheme(id: ColorSchemeId) = update { it[COLOR_SCHEME] = id.name }

    suspend fun setThemedIcons(enabled: Boolean) = update { it[THEMED_ICONS] = enabled }

    suspend fun setRubyWallpaper(enabled: Boolean) = update { it[RUBY_WALLPAPER] = enabled }

    suspend fun setGridColumns(columns: Int) = update {
        it[GRID_COLUMNS] = columns.coerceIn(Settings.GRID_COLUMN_OPTIONS.min(), Settings.GRID_COLUMN_OPTIONS.max())
    }

    suspend fun setAppHidden(appId: String, hidden: Boolean) = update {
        val current = it[HIDDEN_APPS].orEmpty()
        it[HIDDEN_APPS] = if (hidden) current + appId else current - appId
    }

    suspend fun setDefaultHomePromptDismissed(dismissed: Boolean) = update { it[DEFAULT_HOME_PROMPT_DISMISSED] = dismissed }

    /** Internal flag: the first-run dock was already filled. / İç bayrak: ilk kurulum dock'u zaten dolduruldu. */
    suspend fun isHomeSeeded(): Boolean = context.settingsStore.data.first()[HOME_SEEDED] ?: false

    suspend fun markHomeSeeded() = update { it[HOME_SEEDED] = true }

    private suspend fun update(block: (MutablePreferences) -> Unit) {
        context.settingsStore.edit { prefs -> block(prefs) }
    }

    private fun Preferences.toSettings(): Settings {
        val defaults = Settings()
        return Settings(
            themeMode = enumOrNull<ThemeMode>(this[THEME_MODE]) ?: defaults.themeMode,
            colorScheme = enumOrNull<ColorSchemeId>(this[COLOR_SCHEME]) ?: defaults.colorScheme,
            themedIcons = this[THEMED_ICONS] ?: defaults.themedIcons,
            rubyWallpaper = this[RUBY_WALLPAPER] ?: defaults.rubyWallpaper,
            gridColumns = this[GRID_COLUMNS] ?: defaults.gridColumns,
            hiddenApps = this[HIDDEN_APPS] ?: defaults.hiddenApps,
            defaultHomePromptDismissed = this[DEFAULT_HOME_PROMPT_DISMISSED] ?: defaults.defaultHomePromptDismissed,
        )
    }

    private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
        name?.let { value -> enumValues<E>().firstOrNull { it.name == value } }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        val THEMED_ICONS = booleanPreferencesKey("themed_icons")
        val RUBY_WALLPAPER = booleanPreferencesKey("ruby_wallpaper")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
        val DEFAULT_HOME_PROMPT_DISMISSED = booleanPreferencesKey("default_home_prompt_dismissed")
        val HOME_SEEDED = booleanPreferencesKey("home_seeded")
    }
}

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
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.DrawerSort
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HapticsLevel
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.model.WebSearchEngine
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
        .map { prefs -> preferencesToSettings(prefs) }
        .distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) = update { it[THEME_MODE] = mode.name }

    suspend fun setColorScheme(id: ColorSchemeId) = update { it[COLOR_SCHEME] = id.name }

    suspend fun setIconStyle(style: IconStyle) = update { it[ICON_STYLE] = style.name }

    suspend fun setIconCornerPercent(percent: Int) = update {
        it[ICON_CORNER_PERCENT] = percent.coerceIn(
            Settings.MIN_ICON_CORNER_PERCENT,
            Settings.MAX_ICON_CORNER_PERCENT,
        )
    }

    suspend fun setUiCornerPercent(percent: Int) = update {
        it[UI_CORNER_PERCENT] = percent.coerceIn(
            Settings.MIN_UI_CORNER_PERCENT,
            Settings.MAX_UI_CORNER_PERCENT,
        )
    }

    suspend fun setFont(font: FontChoice) = update { it[FONT] = font.name }

    suspend fun setWallpaperKind(kind: WallpaperKind) = update { it[WALLPAPER_KIND] = kind.name }

    /** Marks a freshly copied photo as the wallpaper. / Yeni kopyalanan fotoğrafı duvar kâğıdı yapar. */
    suspend fun setPhotoWallpaper(version: Long) = update {
        it[WALLPAPER_KIND] = WallpaperKind.PHOTO.name
        it[WALLPAPER_PHOTO_VERSION] = version
    }

    suspend fun setIconShape(shape: IconShape) = update { it[ICON_SHAPE] = shape.name }

    suspend fun setIconSize(size: IconSize) = update { it[ICON_SIZE] = size.name }

    suspend fun setIconLabels(labels: IconLabels) = update { it[ICON_LABELS] = labels.name }

    suspend fun setGridColumns(columns: Int) = update {
        it[GRID_COLUMNS] = columns.coerceIn(Settings.GRID_COLUMN_OPTIONS.min(), Settings.GRID_COLUMN_OPTIONS.max())
    }

    suspend fun setGridRows(rows: Int) = update {
        it[GRID_ROWS] = rows.coerceIn(Settings.GRID_ROW_OPTIONS.min(), Settings.GRID_ROW_OPTIONS.max())
    }

    suspend fun setGlanceEnabled(enabled: Boolean) = update { it[GLANCE_ENABLED] = enabled }

    suspend fun setLayoutLocked(locked: Boolean) = update { it[LAYOUT_LOCKED] = locked }

    suspend fun setDrawerSort(sort: DrawerSort) = update { it[DRAWER_SORT] = sort.name }

    suspend fun setDrawerFrequent(enabled: Boolean) = update { it[DRAWER_FREQUENT] = enabled }

    suspend fun setAppHidden(appId: String, hidden: Boolean) = update {
        val current = it[HIDDEN_APPS].orEmpty()
        it[HIDDEN_APPS] = if (hidden) current + appId else current - appId
    }

    suspend fun setSwipeUp(action: SwipeUpAction) = update { it[SWIPE_UP] = action.name }

    suspend fun setSwipeDown(action: SwipeDownAction) = update { it[SWIPE_DOWN] = action.name }

    suspend fun setDoubleTap(action: DoubleTapAction) = update { it[DOUBLE_TAP] = action.name }

    suspend fun setNotificationDots(enabled: Boolean) = update { it[NOTIFICATION_DOTS] = enabled }

    suspend fun setAnimationSpeed(speed: AnimationSpeed) = update { it[ANIMATION_SPEED] = speed.name }

    suspend fun setHaptics(level: HapticsLevel) = update { it[HAPTICS] = level.name }

    /**
     * Atomically replaces user-facing preferences from a restored backup while keeping local
     * device flags (photo wallpaper file version, first-run seeding) consistent.
     *
     * Geri yüklenen yedekten kullanıcı tercihlerini atomik olarak yazar; cihaza özgü bayrakları
     * (fotoğraf sürümü, ilk kurulum) tutarlı tutar.
     */
    suspend fun restoreSettings(restored: Settings) = update { prefs ->
        prefs[THEME_MODE] = restored.themeMode.name
        prefs[COLOR_SCHEME] = restored.colorScheme.name
        prefs[ICON_STYLE] = restored.iconStyle.name
        prefs[ICON_CORNER_PERCENT] = restored.iconCornerPercent.coerceIn(
            Settings.MIN_ICON_CORNER_PERCENT,
            Settings.MAX_ICON_CORNER_PERCENT,
        )
        prefs[UI_CORNER_PERCENT] = restored.uiCornerPercent.coerceIn(
            Settings.MIN_UI_CORNER_PERCENT,
            Settings.MAX_UI_CORNER_PERCENT,
        )
        prefs.remove(THEMED_ICONS)
        prefs[FONT] = restored.font.name
        // A backed-up PHOTO wallpaper file does not exist on another device; fall back to RUBY crystal.
        // Fotoğraf duvar kâğıdı başka cihazda bulunmayabilir; PHOTO yedeği RUBY kristal olarak geri yüklenir.
        prefs[WALLPAPER_KIND] = if (restored.wallpaperKind == WallpaperKind.PHOTO) {
            WallpaperKind.RUBY.name
        } else {
            restored.wallpaperKind.name
        }
        prefs[ICON_SHAPE] = restored.iconShape.name
        prefs[ICON_SIZE] = restored.iconSize.name
        prefs[ICON_LABELS] = restored.labels.name
        prefs[GRID_COLUMNS] = restored.gridColumns.coerceIn(
            Settings.GRID_COLUMN_OPTIONS.min(),
            Settings.GRID_COLUMN_OPTIONS.max(),
        )
        prefs[GRID_ROWS] = restored.gridRows.coerceIn(
            Settings.GRID_ROW_OPTIONS.min(),
            Settings.GRID_ROW_OPTIONS.max(),
        )
        prefs[GLANCE_ENABLED] = restored.glanceEnabled
        prefs[LAYOUT_LOCKED] = restored.layoutLocked
        prefs[DRAWER_SORT] = restored.drawerSort.name
        prefs[DRAWER_FREQUENT] = restored.drawerFrequent
        prefs[HIDDEN_APPS] = restored.hiddenApps
        prefs[SWIPE_UP] = restored.swipeUp.name
        prefs[SWIPE_DOWN] = restored.swipeDown.name
        prefs[DOUBLE_TAP] = restored.doubleTap.name
        prefs[DISABLED_SEARCH_PROVIDERS] = restored.disabledSearchProviders - SearchProviderIds.APPS
        prefs[SEARCH_PROVIDER_ORDER] = SettingsMigration.resolveSearchProviderOrder(restored.searchProviderOrder)
            .joinToString(",")
        prefs[WEB_SEARCH_ENGINE] = restored.webSearchEngine.name
        prefs[SEARCH_WEB_SUGGESTIONS] = restored.searchWebSuggestions
        prefs[SEARCH_SHOW_RECENT_FILES] = restored.searchShowRecentFiles
        prefs[SEARCH_AUTO_KEYBOARD] = restored.searchAutoKeyboard
        prefs[SEARCH_ENTER_OPENS_TOP] = restored.searchEnterOpensTop
        prefs[SEARCH_LIVE_MOTION] = restored.searchLiveMotion
        prefs[SEARCH_SAVE_HISTORY] = restored.searchSaveHistory
        prefs[NOTIFICATION_DOTS] = restored.notificationDots
        prefs[ANIMATION_SPEED] = restored.animationSpeed.name
        prefs[HAPTICS] = restored.haptics.name
        prefs[HOME_SEEDED] = true
        prefs[HOME_FILLED_V2] = true
        prefs[HOME_FILLED_V3] = true
    }

    /**
     * Toggles a search provider. "apps" is always kept enabled so search can never become empty.
     * Bir arama sağlayıcısını açar/kapatır. "apps" hep açık kalır ki arama hiç boşalmasın.
     */
    suspend fun setSearchProviderEnabled(providerId: String, enabled: Boolean) = update {
        if (providerId == SearchProviderIds.APPS && !enabled) return@update
        val current = it[DISABLED_SEARCH_PROVIDERS].orEmpty()
        it[DISABLED_SEARCH_PROVIDERS] = if (enabled) current - providerId else current + providerId
    }

    suspend fun setDisabledSearchProviders(disabled: Set<String>) = update {
        it[DISABLED_SEARCH_PROVIDERS] = disabled - SearchProviderIds.APPS
    }

    suspend fun setSearchProviderOrder(order: List<String>) = update {
        it[SEARCH_PROVIDER_ORDER] = SettingsMigration.resolveSearchProviderOrder(order).joinToString(",")
    }

    suspend fun setWebSearchEngine(engine: WebSearchEngine) = update {
        it[WEB_SEARCH_ENGINE] = engine.name
    }

    suspend fun setSearchWebSuggestions(enabled: Boolean) = update { it[SEARCH_WEB_SUGGESTIONS] = enabled }

    suspend fun setSearchShowRecentFiles(enabled: Boolean) = update { it[SEARCH_SHOW_RECENT_FILES] = enabled }

    suspend fun setSearchAutoKeyboard(enabled: Boolean) = update { it[SEARCH_AUTO_KEYBOARD] = enabled }

    suspend fun setSearchEnterOpensTop(enabled: Boolean) = update { it[SEARCH_ENTER_OPENS_TOP] = enabled }

    suspend fun setSearchLiveMotion(enabled: Boolean) = update { it[SEARCH_LIVE_MOTION] = enabled }

    suspend fun setSearchSaveHistory(enabled: Boolean) = update { it[SEARCH_SAVE_HISTORY] = enabled }

    suspend fun setDefaultHomePromptDismissed(dismissed: Boolean) = update { it[DEFAULT_HOME_PROMPT_DISMISSED] = dismissed }

    /** Internal flag: the first-run dock was already filled. / İç bayrak: ilk kurulum dock'u zaten dolduruldu. */
    suspend fun isHomeSeeded(): Boolean = context.settingsStore.data.first()[HOME_SEEDED] ?: false

    suspend fun markHomeSeeded() = update { it[HOME_SEEDED] = true }

    /** v0.1.2 one-time fill of an empty home page and half-empty dock. / v0.1.2 boş ana sayfa ve yarım dock için tek seferlik doldurma. */
    suspend fun isHomeFilledV2(): Boolean = context.settingsStore.data.first()[HOME_FILLED_V2] ?: false

    suspend fun markHomeFilledV2() = update { it[HOME_FILLED_V2] = true }

    /** v0.3.0 one-time default layout seed (widgets + category folders) on empty home only. / v0.3.0 yalnız boş ana ekranda tek seferlik varsayılan düzen. */
    suspend fun isHomeFilledV3(): Boolean = context.settingsStore.data.first()[HOME_FILLED_V3] ?: false

    suspend fun markHomeFilledV3() = update { it[HOME_FILLED_V3] = true }

    private suspend fun update(block: (MutablePreferences) -> Unit) {
        context.settingsStore.edit { prefs -> block(prefs) }
    }

    internal companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        // Legacy boolean kept read-only for migrating pre-06a installs to IconStyle.
        // 06a öncesi kurulumları IconStyle'a taşımak için yalnız okunan eski anahtar.
        val THEMED_ICONS = booleanPreferencesKey("themed_icons")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val ICON_CORNER_PERCENT = intPreferencesKey("icon_corner_percent")
        val UI_CORNER_PERCENT = intPreferencesKey("ui_corner_percent")
        val FONT = stringPreferencesKey("font")
        val RUBY_WALLPAPER = booleanPreferencesKey("ruby_wallpaper")
        val WALLPAPER_KIND = stringPreferencesKey("wallpaper_kind")
        val WALLPAPER_PHOTO_VERSION = longPreferencesKey("wallpaper_photo_version")
        val ICON_SHAPE = stringPreferencesKey("icon_shape")
        val ICON_SIZE = stringPreferencesKey("icon_size")
        val ICON_LABELS = stringPreferencesKey("icon_labels")
        val GRID_COLUMNS = intPreferencesKey("grid_columns")
        val GRID_ROWS = intPreferencesKey("grid_rows")
        val GLANCE_ENABLED = booleanPreferencesKey("glance_enabled")
        val LAYOUT_LOCKED = booleanPreferencesKey("layout_locked")
        val DRAWER_SORT = stringPreferencesKey("drawer_sort")
        val DRAWER_FREQUENT = booleanPreferencesKey("drawer_frequent")
        val HIDDEN_APPS = stringSetPreferencesKey("hidden_apps")
        val SWIPE_UP = stringPreferencesKey("swipe_up")
        val SWIPE_DOWN = stringPreferencesKey("swipe_down")
        val DOUBLE_TAP = stringPreferencesKey("double_tap")
        val DISABLED_SEARCH_PROVIDERS = stringSetPreferencesKey("disabled_search_providers")
        val SEARCH_PROVIDER_ORDER = stringPreferencesKey("search_provider_order")
        val WEB_SEARCH_ENGINE = stringPreferencesKey("web_search_engine")
        val SEARCH_WEB_SUGGESTIONS = booleanPreferencesKey("search_web_suggestions")
        val SEARCH_SHOW_RECENT_FILES = booleanPreferencesKey("search_show_recent_files")
        val SEARCH_AUTO_KEYBOARD = booleanPreferencesKey("search_auto_keyboard")
        val SEARCH_ENTER_OPENS_TOP = booleanPreferencesKey("search_enter_opens_top")
        val SEARCH_LIVE_MOTION = booleanPreferencesKey("search_live_motion")
        val SEARCH_SAVE_HISTORY = booleanPreferencesKey("search_save_history")
        val NOTIFICATION_DOTS = booleanPreferencesKey("notification_dots")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val HAPTICS = stringPreferencesKey("haptics")
        val DEFAULT_HOME_PROMPT_DISMISSED = booleanPreferencesKey("default_home_prompt_dismissed")
        val HOME_SEEDED = booleanPreferencesKey("home_seeded")
        val HOME_FILLED_V2 = booleanPreferencesKey("home_filled_v2")
        val HOME_FILLED_V3 = booleanPreferencesKey("home_filled_v3")

        internal fun preferencesToSettings(prefs: Preferences): Settings {
            val defaults = Settings()
            val iconStyle = SettingsMigration.resolveIconStyle(
                rawStyle = prefs[ICON_STYLE],
                legacyThemedIcons = prefs[THEMED_ICONS],
            )
            val (iconShape, iconCornerPercent) = SettingsMigration.resolveIconShapeAndCorner(
                rawShape = prefs[ICON_SHAPE],
                rawCornerPercent = prefs[ICON_CORNER_PERCENT],
            )
            val uiCornerPercent = SettingsMigration.resolveUiCornerPercent(prefs[UI_CORNER_PERCENT])
            return Settings(
                themeMode = enumOrNull<ThemeMode>(prefs[THEME_MODE]) ?: defaults.themeMode,
                colorScheme = enumOrNull<ColorSchemeId>(prefs[COLOR_SCHEME]) ?: defaults.colorScheme,
                iconStyle = iconStyle,
                iconCornerPercent = iconCornerPercent,
                uiCornerPercent = uiCornerPercent,
                font = enumOrNull<FontChoice>(prefs[FONT]) ?: defaults.font,
                // v0.1.0 stored a boolean; read it as a fallback so the choice survives the update.
                // v0.1.0 bir boolean saklıyordu; seçim güncellemede kaybolmasın diye yedek olarak okunur.
                wallpaperKind = enumOrNull<WallpaperKind>(prefs[WALLPAPER_KIND])
                    ?: prefs[RUBY_WALLPAPER]?.let { if (it) WallpaperKind.RUBY else WallpaperKind.SYSTEM }
                    ?: defaults.wallpaperKind,
                wallpaperPhotoVersion = prefs[WALLPAPER_PHOTO_VERSION] ?: defaults.wallpaperPhotoVersion,
                iconShape = iconShape,
                iconSize = enumOrNull<IconSize>(prefs[ICON_SIZE]) ?: defaults.iconSize,
                labels = enumOrNull<IconLabels>(prefs[ICON_LABELS]) ?: defaults.labels,
                gridColumns = (prefs[GRID_COLUMNS] ?: defaults.gridColumns).coerceIn(
                    Settings.GRID_COLUMN_OPTIONS.min(),
                    Settings.GRID_COLUMN_OPTIONS.max(),
                ),
                gridRows = (prefs[GRID_ROWS] ?: defaults.gridRows).coerceIn(
                    Settings.GRID_ROW_OPTIONS.min(),
                    Settings.GRID_ROW_OPTIONS.max(),
                ),
                glanceEnabled = prefs[GLANCE_ENABLED] ?: defaults.glanceEnabled,
                layoutLocked = prefs[LAYOUT_LOCKED] ?: defaults.layoutLocked,
                drawerSort = enumOrNull<DrawerSort>(prefs[DRAWER_SORT]) ?: defaults.drawerSort,
                drawerFrequent = prefs[DRAWER_FREQUENT] ?: defaults.drawerFrequent,
                hiddenApps = prefs[HIDDEN_APPS] ?: defaults.hiddenApps,
                swipeUp = enumOrNull<SwipeUpAction>(prefs[SWIPE_UP]) ?: defaults.swipeUp,
                swipeDown = enumOrNull<SwipeDownAction>(prefs[SWIPE_DOWN]) ?: defaults.swipeDown,
                doubleTap = enumOrNull<DoubleTapAction>(prefs[DOUBLE_TAP]) ?: defaults.doubleTap,
                disabledSearchProviders = (prefs[DISABLED_SEARCH_PROVIDERS] ?: defaults.disabledSearchProviders) -
                    SearchProviderIds.APPS,
                searchProviderOrder = SettingsMigration.resolveSearchProviderOrder(
                    prefs[SEARCH_PROVIDER_ORDER]?.split(',')?.filter { it.isNotBlank() },
                ),
                webSearchEngine = enumOrNull<WebSearchEngine>(prefs[WEB_SEARCH_ENGINE]) ?: defaults.webSearchEngine,
                searchWebSuggestions = prefs[SEARCH_WEB_SUGGESTIONS] ?: defaults.searchWebSuggestions,
                searchShowRecentFiles = prefs[SEARCH_SHOW_RECENT_FILES] ?: defaults.searchShowRecentFiles,
                searchAutoKeyboard = prefs[SEARCH_AUTO_KEYBOARD] ?: defaults.searchAutoKeyboard,
                searchEnterOpensTop = prefs[SEARCH_ENTER_OPENS_TOP] ?: defaults.searchEnterOpensTop,
                searchLiveMotion = prefs[SEARCH_LIVE_MOTION] ?: defaults.searchLiveMotion,
                searchSaveHistory = prefs[SEARCH_SAVE_HISTORY] ?: defaults.searchSaveHistory,
                notificationDots = prefs[NOTIFICATION_DOTS] ?: defaults.notificationDots,
                animationSpeed = enumOrNull<AnimationSpeed>(prefs[ANIMATION_SPEED]) ?: defaults.animationSpeed,
                haptics = enumOrNull<HapticsLevel>(prefs[HAPTICS]) ?: defaults.haptics,
                defaultHomePromptDismissed = prefs[DEFAULT_HOME_PROMPT_DISMISSED] ?: defaults.defaultHomePromptDismissed,
            )
        }

        private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
            name?.let { value -> enumValues<E>().firstOrNull { it.name == value } }
    }
}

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
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.CornerStyle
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
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.model.WallpaperScrollMode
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

    /**
     * Manual color scheme selection: updates both active and manual fallback fields and turns off
     * automatic wallpaper matching because the user picked a scheme explicitly.
     *
     * Elle renk şeması seçimi: hem etkin hem elle yedek alanlarını günceller ve kullanıcı açıkça
     * şema seçtiği için duvar kâğıdından otomatik temayı kapatır.
     */
    suspend fun setColorScheme(id: ColorSchemeId) = update {
        it[COLOR_SCHEME] = id.name
        it[MANUAL_COLOR_SCHEME] = id.name
        it[AUTO_PALETTE_FROM_WALLPAPER] = false
    }

    /**
     * Manual palette selection: saves both active and manual fallback palette and disables
     * auto-palette matching.
     *
     * Elle palet seçimi: hem etkin hem elle yedek paleti kaydeder ve otomatik eşlemeyi kapatır.
     */
    suspend fun setThemePalette(palette: ThemePalette) = update {
        it[THEME_PALETTE] = palette.name
        it[MANUAL_THEME_PALETTE] = palette.name
        it[AUTO_PALETTE_FROM_WALLPAPER] = false
    }

    /**
     * Manual Catppuccin dark flavour selection (light mode always stays Latte).
     * Elle Catppuccin koyu mod tadı seçimi (açık mod hep Latte kalır).
     */
    suspend fun setCatppuccinFlavor(flavor: CatppuccinFlavor) = update {
        it[CATPPUCCIN_FLAVOR] = flavor.name
        it[MANUAL_CATPPUCCIN_FLAVOR] = flavor.name
        it[AUTO_PALETTE_FROM_WALLPAPER] = false
    }

    /**
     * Toggles automatic wallpaper palette matching. Turning it on snapshots the current manual
     * selection first; turning it off restores the last manual palette, scheme and flavour.
     *
     * Duvar kâğıdından otomatik temayı açar/kapatır. Açarken mevcut elle seçimi yedekler;
     * kapatırken son elle seçilen palet, şema ve tada döner.
     */
    suspend fun setAutoPaletteFromWallpaper(enabled: Boolean) = update { prefs ->
        val wasEnabled = prefs[AUTO_PALETTE_FROM_WALLPAPER] ?: false
        if (enabled && !wasEnabled) {
            val defaults = Settings()
            prefs[MANUAL_THEME_PALETTE] = prefs[THEME_PALETTE] ?: defaults.themePalette.name
            prefs[MANUAL_COLOR_SCHEME] = prefs[COLOR_SCHEME] ?: defaults.colorScheme.name
            prefs[MANUAL_CATPPUCCIN_FLAVOR] = prefs[CATPPUCCIN_FLAVOR] ?: defaults.catppuccinFlavor.name
            prefs[AUTO_PALETTE_FROM_WALLPAPER] = true
        } else if (!enabled) {
            val defaults = Settings()
            prefs[AUTO_PALETTE_FROM_WALLPAPER] = false
            prefs[THEME_PALETTE] = prefs[MANUAL_THEME_PALETTE] ?: defaults.manualThemePalette.name
            prefs[COLOR_SCHEME] = prefs[MANUAL_COLOR_SCHEME] ?: defaults.manualColorScheme.name
            prefs[CATPPUCCIN_FLAVOR] = prefs[MANUAL_CATPPUCCIN_FLAVOR] ?: defaults.manualCatppuccinFlavor.name
        }
    }

    /**
     * Applies the automatically matched palette/scheme and extracted swatch colors without
     * overwriting the user's saved manual selection or [ThemeMode].
     *
     * Otomatik eşleşen palet/şemayı ve çıkarılan renk noktalarını uygular; kullanıcının elle
     * seçtiği yedeği ya da [ThemeMode]'u değiştirmez.
     */
    suspend fun applyAutoMatchedPalette(
        palette: ThemePalette,
        colorScheme: ColorSchemeId?,
        catppuccinFlavor: CatppuccinFlavor?,
        extractedColors: List<Int>,
    ) = update { prefs ->
        prefs[EXTRACTED_WALLPAPER_COLORS] = serializeColors(extractedColors)
        if (prefs[AUTO_PALETTE_FROM_WALLPAPER] == true) {
            prefs[THEME_PALETTE] = palette.name
            if (palette == ThemePalette.RUBY && colorScheme != null) {
                prefs[COLOR_SCHEME] = colorScheme.name
            }
            if (palette == ThemePalette.CATPPUCCIN && catppuccinFlavor != null) {
                prefs[CATPPUCCIN_FLAVOR] = catppuccinFlavor.name
            }
        }
    }

    /** Saves extracted dominant wallpaper colors for preview even before auto-palette is enabled. / Çıkarılan baskın renkleri kaydeder. */
    suspend fun setExtractedWallpaperColors(extractedColors: List<Int>) = update { prefs ->
        prefs[EXTRACTED_WALLPAPER_COLORS] = serializeColors(extractedColors)
    }

    /** Saves all wallpaper fine-tuning adjustments atomically. / Tüm duvar kâğıdı ince ayarlarını atomik olarak kaydeder. */
    suspend fun setWallpaperAdjustments(adjustments: WallpaperAdjustments) = update { prefs ->
        prefs[WALLPAPER_OFFSET_X] = adjustments.offsetX.coerceIn(
            Settings.MIN_WALLPAPER_OFFSET,
            Settings.MAX_WALLPAPER_OFFSET,
        )
        prefs[WALLPAPER_OFFSET_Y] = adjustments.offsetY.coerceIn(
            Settings.MIN_WALLPAPER_OFFSET,
            Settings.MAX_WALLPAPER_OFFSET,
        )
        prefs[WALLPAPER_ZOOM] = adjustments.zoom.coerceIn(
            Settings.MIN_WALLPAPER_ZOOM,
            Settings.MAX_WALLPAPER_ZOOM,
        )
        prefs[WALLPAPER_BLUR] = adjustments.blur.coerceIn(
            Settings.MIN_WALLPAPER_BLUR,
            Settings.MAX_WALLPAPER_BLUR,
        )
        prefs[WALLPAPER_DIM] = adjustments.dim.coerceIn(
            Settings.MIN_WALLPAPER_DIM,
            Settings.MAX_WALLPAPER_DIM,
        )
        prefs[WALLPAPER_SATURATION] = adjustments.saturation.coerceIn(
            Settings.MIN_WALLPAPER_SATURATION,
            Settings.MAX_WALLPAPER_SATURATION,
        )
        prefs[WALLPAPER_SCROLL_MODE] = adjustments.scrollMode.name
        prefs[WALLPAPER_AUTO_DIM_DARK] = adjustments.autoDimDark
    }

    suspend fun setSyncSystemWallpaper(enabled: Boolean) = update { it[SYNC_SYSTEM_WALLPAPER] = enabled }

    suspend fun setIconStyle(style: IconStyle) = update { it[ICON_STYLE] = style.name }

    suspend fun setIconCornerPercent(percent: Int) = update {
        it[ICON_CORNER_PERCENT] = percent.coerceIn(
            Settings.MIN_ICON_CORNER_PERCENT,
            Settings.MAX_ICON_CORNER_PERCENT,
        )
    }

    /**
     * Updates icon corner radius and switches [IconShape] to [IconShape.ROUNDED] atomically
     * so touching the corner slider always produces immediate visual feedback (H2).
     *
     * Simge köşesini günceller ve [IconShape]'i atomik olarak [IconShape.ROUNDED] yapar;
     * böylece kaydırıcıya dokununca değişiklik anında görünür (H2).
     */
    suspend fun setIconCornerAndRoundShape(percent: Int) = update {
        it[ICON_SHAPE] = IconShape.ROUNDED.name
        it[ICON_CORNER_PERCENT] = percent.coerceIn(
            Settings.MIN_ICON_CORNER_PERCENT,
            Settings.MAX_ICON_CORNER_PERCENT,
        )
    }

    suspend fun setUiStyle(style: UiStyle) = update { it[UI_STYLE] = style.name }

    suspend fun setDensity(density: UiDensity) = update { it[UI_DENSITY] = density.name }

    suspend fun setSurfaceOpacity(opacity: Int) = update {
        it[SURFACE_OPACITY] = opacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
    }

    suspend fun setForegroundLayersEnabled(enabled: Boolean) = update {
        it[FOREGROUND_LAYERS_ENABLED] = enabled
    }

    suspend fun setForegroundOpacity(opacity: Int) = update {
        it[FOREGROUND_OPACITY] = opacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
    }

    suspend fun setLayerOutline(enabled: Boolean) = update { it[LAYER_OUTLINE] = enabled }

    suspend fun setBorderEnabled(enabled: Boolean) = update { it[BORDER_ENABLED] = enabled }

    suspend fun setBorderColor(color: UiBorderColor) = update { it[BORDER_COLOR] = color.name }

    suspend fun setBorderWidthDp(widthDp: Float) = update {
        it[BORDER_WIDTH_DP] = widthDp.coerceIn(Settings.MIN_BORDER_WIDTH_DP, Settings.MAX_BORDER_WIDTH_DP)
    }

    suspend fun setBackgroundBlurEnabled(enabled: Boolean) = update {
        it[BACKGROUND_BLUR_ENABLED] = enabled
    }

    suspend fun setBackgroundBlur(blur: Int) = update {
        it[BACKGROUND_BLUR] = blur.coerceIn(Settings.MIN_BACKGROUND_BLUR, Settings.MAX_BACKGROUND_BLUR)
    }

    suspend fun setShadowEnabled(enabled: Boolean) = update { it[SHADOW_ENABLED] = enabled }

    suspend fun setShadowStrength(strength: Int) = update {
        it[SHADOW_STRENGTH] = strength.coerceIn(Settings.MIN_SHADOW_STRENGTH, Settings.MAX_SHADOW_STRENGTH)
    }

    suspend fun setShadowDirection(direction: ShadowDirection) = update {
        it[SHADOW_DIRECTION] = direction.name
    }

    suspend fun setCornerStyle(style: CornerStyle) = update { it[CORNER_STYLE] = style.name }

    suspend fun setCornerStrength(strength: Int) = update {
        it[CORNER_STRENGTH] = strength.coerceIn(Settings.MIN_CORNER_STRENGTH, Settings.MAX_CORNER_STRENGTH)
        it.remove(UI_CORNER_PERCENT)
    }

    suspend fun setButtonColor(role: ButtonColorRole) = update { it[BUTTON_COLOR] = role.name }

    suspend fun setContainerSaturation(saturation: Int) = update {
        it[CONTAINER_SATURATION] = saturation.coerceIn(
            Settings.MIN_CONTAINER_SATURATION,
            Settings.MAX_CONTAINER_SATURATION,
        )
    }

    suspend fun setMenuOpacity(opacity: Int) = update {
        it[MENU_OPACITY] = opacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
    }

    suspend fun setSheetOpacity(opacity: Int) = update {
        it[SHEET_OPACITY] = opacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
    }

    suspend fun setScrimEnabled(enabled: Boolean) = update { it[SCRIM_ENABLED] = enabled }

    suspend fun setScrimAmount(amount: Int) = update {
        it[SCRIM_AMOUNT] = amount.coerceIn(Settings.MIN_SCRIM_AMOUNT, Settings.MAX_SCRIM_AMOUNT)
    }

    /**
     * Resets all UI Style screen controls back to factory defaults while keeping wallpaper, theme,
     * palette, grid and other preferences untouched.
     *
     * Arayüz stili sayfasındaki tüm ayarları varsayılanlara döndürür; duvar kâğıdı, tema, palet,
     * ızgara ve diğer tercihlere dokunmaz.
     */
    suspend fun resetUiStyleDefaults() = update { prefs ->
        val d = Settings()
        prefs[UI_STYLE] = d.uiStyle.name
        prefs[UI_DENSITY] = d.density.name
        prefs[SURFACE_OPACITY] = d.surfaceOpacity
        prefs[FOREGROUND_LAYERS_ENABLED] = d.foregroundLayersEnabled
        prefs[FOREGROUND_OPACITY] = d.foregroundOpacity
        prefs[LAYER_OUTLINE] = d.layerOutline
        prefs[BORDER_ENABLED] = d.borderEnabled
        prefs[BORDER_COLOR] = d.borderColor.name
        prefs[BORDER_WIDTH_DP] = d.borderWidthDp
        prefs[BACKGROUND_BLUR_ENABLED] = d.backgroundBlurEnabled
        prefs[BACKGROUND_BLUR] = d.backgroundBlur
        prefs[SHADOW_ENABLED] = d.shadowEnabled
        prefs[SHADOW_STRENGTH] = d.shadowStrength
        prefs[SHADOW_DIRECTION] = d.shadowDirection.name
        prefs[CORNER_STYLE] = d.cornerStyle.name
        prefs[CORNER_STRENGTH] = d.cornerStrength
        prefs.remove(UI_CORNER_PERCENT)
        prefs[ICON_CORNER_PERCENT] = d.iconCornerPercent
        prefs[BUTTON_COLOR] = d.buttonColor.name
        prefs[CONTAINER_SATURATION] = d.containerSaturation
        prefs[MENU_OPACITY] = d.menuOpacity
        prefs[SHEET_OPACITY] = d.sheetOpacity
        prefs[SCRIM_ENABLED] = d.scrimEnabled
        prefs[SCRIM_AMOUNT] = d.scrimAmount
        prefs[ANIMATION_SPEED] = d.animationSpeed.name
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

    suspend fun setNetworkWeatherEnabled(enabled: Boolean) = update { it[NETWORK_WEATHER_ENABLED] = enabled }

    /** Records one-time weather internet consent and enables weather fetches atomically (H5). */
    suspend fun confirmWeatherNetworkNotice() = update {
        it[NETWORK_WEATHER_NOTICED] = true
        it[NETWORK_WEATHER_ENABLED] = true
    }

    /** Records one-time web search suggestions consent and enables suggestions atomically (H5). */
    suspend fun confirmSearchSuggestionsNetworkNotice() = update {
        it[NETWORK_SEARCH_SUGGESTIONS_NOTICED] = true
        it[SEARCH_WEB_SUGGESTIONS] = true
    }

    suspend fun setNetworkUpdatesEnabled(enabled: Boolean) = update { it[NETWORK_UPDATES_ENABLED] = enabled }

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
        prefs[THEME_PALETTE] = restored.themePalette.name
        prefs[CATPPUCCIN_FLAVOR] = restored.catppuccinFlavor.name
        prefs[AUTO_PALETTE_FROM_WALLPAPER] = restored.autoPaletteFromWallpaper
        prefs[MANUAL_THEME_PALETTE] = restored.manualThemePalette.name
        prefs[MANUAL_COLOR_SCHEME] = restored.manualColorScheme.name
        prefs[MANUAL_CATPPUCCIN_FLAVOR] = restored.manualCatppuccinFlavor.name
        prefs[ICON_STYLE] = restored.iconStyle.name
        prefs[ICON_CORNER_PERCENT] = restored.iconCornerPercent.coerceIn(
            Settings.MIN_ICON_CORNER_PERCENT,
            Settings.MAX_ICON_CORNER_PERCENT,
        )
        prefs[UI_STYLE] = restored.uiStyle.name
        prefs[UI_DENSITY] = restored.density.name
        prefs[SURFACE_OPACITY] = restored.surfaceOpacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
        prefs[FOREGROUND_LAYERS_ENABLED] = restored.foregroundLayersEnabled
        prefs[FOREGROUND_OPACITY] = restored.foregroundOpacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
        prefs[LAYER_OUTLINE] = restored.layerOutline
        prefs[BORDER_ENABLED] = restored.borderEnabled
        prefs[BORDER_COLOR] = restored.borderColor.name
        prefs[BORDER_WIDTH_DP] = restored.borderWidthDp.coerceIn(
            Settings.MIN_BORDER_WIDTH_DP,
            Settings.MAX_BORDER_WIDTH_DP,
        )
        prefs[BACKGROUND_BLUR_ENABLED] = restored.backgroundBlurEnabled
        prefs[BACKGROUND_BLUR] = restored.backgroundBlur.coerceIn(
            Settings.MIN_BACKGROUND_BLUR,
            Settings.MAX_BACKGROUND_BLUR,
        )
        prefs[SHADOW_ENABLED] = restored.shadowEnabled
        prefs[SHADOW_STRENGTH] = restored.shadowStrength.coerceIn(
            Settings.MIN_SHADOW_STRENGTH,
            Settings.MAX_SHADOW_STRENGTH,
        )
        prefs[SHADOW_DIRECTION] = restored.shadowDirection.name
        prefs[CORNER_STYLE] = restored.cornerStyle.name
        prefs[CORNER_STRENGTH] = restored.cornerStrength.coerceIn(
            Settings.MIN_CORNER_STRENGTH,
            Settings.MAX_CORNER_STRENGTH,
        )
        prefs.remove(UI_CORNER_PERCENT)
        prefs[BUTTON_COLOR] = restored.buttonColor.name
        prefs[CONTAINER_SATURATION] = restored.containerSaturation.coerceIn(
            Settings.MIN_CONTAINER_SATURATION,
            Settings.MAX_CONTAINER_SATURATION,
        )
        prefs[MENU_OPACITY] = restored.menuOpacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
        prefs[SHEET_OPACITY] = restored.sheetOpacity.coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY)
        prefs[SCRIM_ENABLED] = restored.scrimEnabled
        prefs[SCRIM_AMOUNT] = restored.scrimAmount.coerceIn(Settings.MIN_SCRIM_AMOUNT, Settings.MAX_SCRIM_AMOUNT)
        prefs.remove(THEMED_ICONS)
        prefs[FONT] = restored.font.name
        // A backed-up PHOTO wallpaper file does not exist on another device; fall back to RUBY crystal.
        // Fotoğraf duvar kâğıdı başka cihazda bulunmayabilir; PHOTO yedeği RUBY kristal olarak geri yüklenir.
        prefs[WALLPAPER_KIND] = if (restored.wallpaperKind == WallpaperKind.PHOTO) {
            WallpaperKind.RUBY.name
        } else {
            restored.wallpaperKind.name
        }
        prefs[WALLPAPER_OFFSET_X] = restored.wallpaperOffsetX.coerceIn(
            Settings.MIN_WALLPAPER_OFFSET,
            Settings.MAX_WALLPAPER_OFFSET,
        )
        prefs[WALLPAPER_OFFSET_Y] = restored.wallpaperOffsetY.coerceIn(
            Settings.MIN_WALLPAPER_OFFSET,
            Settings.MAX_WALLPAPER_OFFSET,
        )
        prefs[WALLPAPER_ZOOM] = restored.wallpaperZoom.coerceIn(
            Settings.MIN_WALLPAPER_ZOOM,
            Settings.MAX_WALLPAPER_ZOOM,
        )
        prefs[WALLPAPER_BLUR] = restored.wallpaperBlur.coerceIn(
            Settings.MIN_WALLPAPER_BLUR,
            Settings.MAX_WALLPAPER_BLUR,
        )
        prefs[WALLPAPER_DIM] = restored.wallpaperDim.coerceIn(
            Settings.MIN_WALLPAPER_DIM,
            Settings.MAX_WALLPAPER_DIM,
        )
        prefs[WALLPAPER_SATURATION] = restored.wallpaperSaturation.coerceIn(
            Settings.MIN_WALLPAPER_SATURATION,
            Settings.MAX_WALLPAPER_SATURATION,
        )
        prefs[WALLPAPER_SCROLL_MODE] = restored.wallpaperScrollMode.name
        prefs[WALLPAPER_AUTO_DIM_DARK] = restored.wallpaperAutoDimDark
        prefs[SYNC_SYSTEM_WALLPAPER] = restored.syncSystemWallpaper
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
        prefs[NETWORK_WEATHER_ENABLED] = restored.networkWeatherEnabled
        prefs[NETWORK_WEATHER_NOTICED] = restored.networkWeatherNoticed
        prefs[NETWORK_SEARCH_SUGGESTIONS_NOTICED] = restored.networkSearchSuggestionsNoticed
        prefs[NETWORK_UPDATES_ENABLED] = restored.networkUpdatesEnabled
        prefs[ANIMATION_SPEED] = restored.animationSpeed.name
        prefs[HAPTICS] = restored.haptics.name
        prefs[HOME_SEEDED] = true
        prefs[HOME_FILLED_V2] = true
        prefs[HOME_FILLED_V3] = true
        prefs[GLANCE_MIGRATED_TO_WIDGET] = true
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

    /** H1 one-time migration flag converting the fixed At-a-glance header into a 4×1 GLANCE widget. / H1 tek seferlik Bir bakışta widget taşıma bayrağı. */
    suspend fun isGlanceMigratedToWidget(): Boolean = context.settingsStore.data.first()[GLANCE_MIGRATED_TO_WIDGET] ?: false

    suspend fun markGlanceMigratedToWidget() = update { it[GLANCE_MIGRATED_TO_WIDGET] = true }

    private suspend fun update(block: (MutablePreferences) -> Unit) {
        context.settingsStore.edit { prefs -> block(prefs) }
    }

    internal companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_SCHEME = stringPreferencesKey("color_scheme")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val CATPPUCCIN_FLAVOR = stringPreferencesKey("catppuccin_flavor")
        val AUTO_PALETTE_FROM_WALLPAPER = booleanPreferencesKey("auto_palette_from_wallpaper")
        val MANUAL_THEME_PALETTE = stringPreferencesKey("manual_theme_palette")
        val MANUAL_COLOR_SCHEME = stringPreferencesKey("manual_color_scheme")
        val MANUAL_CATPPUCCIN_FLAVOR = stringPreferencesKey("manual_catppuccin_flavor")
        val EXTRACTED_WALLPAPER_COLORS = stringPreferencesKey("extracted_wallpaper_colors")
        // Legacy boolean kept read-only for migrating pre-06a installs to IconStyle.
        // 06a öncesi kurulumları IconStyle'a taşımak için yalnız okunan eski anahtar.
        val THEMED_ICONS = booleanPreferencesKey("themed_icons")
        val ICON_STYLE = stringPreferencesKey("icon_style")
        val ICON_CORNER_PERCENT = intPreferencesKey("icon_corner_percent")
        // Legacy key kept read-only so pre-task-12 installs migrate cleanly into CORNER_STRENGTH.
        // Görev 12 öncesi kurulumlar CORNER_STRENGTH'e sorunsuz taşınsın diye yalnız okunan eski anahtar.
        val UI_CORNER_PERCENT = intPreferencesKey("ui_corner_percent")
        val UI_STYLE = stringPreferencesKey("ui_style")
        val UI_DENSITY = stringPreferencesKey("ui_density")
        val SURFACE_OPACITY = intPreferencesKey("surface_opacity")
        val FOREGROUND_LAYERS_ENABLED = booleanPreferencesKey("foreground_layers_enabled")
        val FOREGROUND_OPACITY = intPreferencesKey("foreground_opacity")
        val LAYER_OUTLINE = booleanPreferencesKey("layer_outline")
        val BORDER_ENABLED = booleanPreferencesKey("border_enabled")
        val BORDER_COLOR = stringPreferencesKey("border_color")
        val BORDER_WIDTH_DP = floatPreferencesKey("border_width_dp")
        val BACKGROUND_BLUR_ENABLED = booleanPreferencesKey("background_blur_enabled")
        val BACKGROUND_BLUR = intPreferencesKey("background_blur")
        val SHADOW_ENABLED = booleanPreferencesKey("shadow_enabled")
        val SHADOW_STRENGTH = intPreferencesKey("shadow_strength")
        val SHADOW_DIRECTION = stringPreferencesKey("shadow_direction")
        val CORNER_STYLE = stringPreferencesKey("corner_style")
        val CORNER_STRENGTH = intPreferencesKey("corner_strength")
        val BUTTON_COLOR = stringPreferencesKey("button_color")
        val CONTAINER_SATURATION = intPreferencesKey("container_saturation")
        val MENU_OPACITY = intPreferencesKey("menu_opacity")
        val SHEET_OPACITY = intPreferencesKey("sheet_opacity")
        val SCRIM_ENABLED = booleanPreferencesKey("scrim_enabled")
        val SCRIM_AMOUNT = intPreferencesKey("scrim_amount")
        val FONT = stringPreferencesKey("font")
        val RUBY_WALLPAPER = booleanPreferencesKey("ruby_wallpaper")
        val WALLPAPER_KIND = stringPreferencesKey("wallpaper_kind")
        val WALLPAPER_PHOTO_VERSION = longPreferencesKey("wallpaper_photo_version")
        val WALLPAPER_OFFSET_X = floatPreferencesKey("wallpaper_offset_x")
        val WALLPAPER_OFFSET_Y = floatPreferencesKey("wallpaper_offset_y")
        val WALLPAPER_ZOOM = floatPreferencesKey("wallpaper_zoom")
        val WALLPAPER_BLUR = intPreferencesKey("wallpaper_blur")
        val WALLPAPER_DIM = intPreferencesKey("wallpaper_dim")
        val WALLPAPER_SATURATION = intPreferencesKey("wallpaper_saturation")
        val WALLPAPER_SCROLL_MODE = stringPreferencesKey("wallpaper_scroll_mode")
        val WALLPAPER_AUTO_DIM_DARK = booleanPreferencesKey("wallpaper_auto_dim_dark")
        val SYNC_SYSTEM_WALLPAPER = booleanPreferencesKey("sync_system_wallpaper")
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
        val NETWORK_WEATHER_ENABLED = booleanPreferencesKey("network_weather_enabled")
        val NETWORK_WEATHER_NOTICED = booleanPreferencesKey("network_weather_noticed")
        val NETWORK_SEARCH_SUGGESTIONS_NOTICED = booleanPreferencesKey("network_search_suggestions_noticed")
        val NETWORK_UPDATES_ENABLED = booleanPreferencesKey("network_updates_enabled")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val HAPTICS = stringPreferencesKey("haptics")
        val DEFAULT_HOME_PROMPT_DISMISSED = booleanPreferencesKey("default_home_prompt_dismissed")
        val HOME_SEEDED = booleanPreferencesKey("home_seeded")
        val HOME_FILLED_V2 = booleanPreferencesKey("home_filled_v2")
        val HOME_FILLED_V3 = booleanPreferencesKey("home_filled_v3")
        val GLANCE_MIGRATED_TO_WIDGET = booleanPreferencesKey("glance_migrated_to_widget")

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
            val cornerStrength = SettingsMigration.resolveCornerStrength(
                rawCornerStrength = prefs[CORNER_STRENGTH],
                legacyUiCornerPercent = prefs[UI_CORNER_PERCENT],
            )
            val activePalette = enumOrNull<ThemePalette>(prefs[THEME_PALETTE]) ?: defaults.themePalette
            val activeScheme = enumOrNull<ColorSchemeId>(prefs[COLOR_SCHEME]) ?: defaults.colorScheme
            val activeFlavor = enumOrNull<CatppuccinFlavor>(prefs[CATPPUCCIN_FLAVOR]) ?: defaults.catppuccinFlavor
            return Settings(
                themeMode = enumOrNull<ThemeMode>(prefs[THEME_MODE]) ?: defaults.themeMode,
                colorScheme = activeScheme,
                themePalette = activePalette,
                catppuccinFlavor = activeFlavor,
                autoPaletteFromWallpaper = prefs[AUTO_PALETTE_FROM_WALLPAPER] ?: defaults.autoPaletteFromWallpaper,
                manualThemePalette = enumOrNull<ThemePalette>(prefs[MANUAL_THEME_PALETTE]) ?: activePalette,
                manualColorScheme = enumOrNull<ColorSchemeId>(prefs[MANUAL_COLOR_SCHEME]) ?: activeScheme,
                manualCatppuccinFlavor = enumOrNull<CatppuccinFlavor>(prefs[MANUAL_CATPPUCCIN_FLAVOR]) ?: activeFlavor,
                extractedWallpaperColors = parseColors(prefs[EXTRACTED_WALLPAPER_COLORS]),
                iconStyle = iconStyle,
                iconCornerPercent = iconCornerPercent,
                uiStyle = enumOrNull<UiStyle>(prefs[UI_STYLE]) ?: defaults.uiStyle,
                density = enumOrNull<UiDensity>(prefs[UI_DENSITY]) ?: defaults.density,
                surfaceOpacity = (prefs[SURFACE_OPACITY] ?: defaults.surfaceOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                foregroundLayersEnabled = prefs[FOREGROUND_LAYERS_ENABLED] ?: defaults.foregroundLayersEnabled,
                foregroundOpacity = (prefs[FOREGROUND_OPACITY] ?: defaults.foregroundOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                layerOutline = prefs[LAYER_OUTLINE] ?: defaults.layerOutline,
                borderEnabled = prefs[BORDER_ENABLED] ?: defaults.borderEnabled,
                borderColor = enumOrNull<UiBorderColor>(prefs[BORDER_COLOR]) ?: defaults.borderColor,
                borderWidthDp = (prefs[BORDER_WIDTH_DP] ?: defaults.borderWidthDp)
                    .coerceIn(Settings.MIN_BORDER_WIDTH_DP, Settings.MAX_BORDER_WIDTH_DP),
                backgroundBlurEnabled = prefs[BACKGROUND_BLUR_ENABLED] ?: defaults.backgroundBlurEnabled,
                backgroundBlur = (prefs[BACKGROUND_BLUR] ?: defaults.backgroundBlur)
                    .coerceIn(Settings.MIN_BACKGROUND_BLUR, Settings.MAX_BACKGROUND_BLUR),
                shadowEnabled = prefs[SHADOW_ENABLED] ?: defaults.shadowEnabled,
                shadowStrength = (prefs[SHADOW_STRENGTH] ?: defaults.shadowStrength)
                    .coerceIn(Settings.MIN_SHADOW_STRENGTH, Settings.MAX_SHADOW_STRENGTH),
                shadowDirection = enumOrNull<ShadowDirection>(prefs[SHADOW_DIRECTION]) ?: defaults.shadowDirection,
                cornerStyle = enumOrNull<CornerStyle>(prefs[CORNER_STYLE]) ?: defaults.cornerStyle,
                cornerStrength = cornerStrength,
                buttonColor = enumOrNull<ButtonColorRole>(prefs[BUTTON_COLOR]) ?: defaults.buttonColor,
                containerSaturation = (prefs[CONTAINER_SATURATION] ?: defaults.containerSaturation)
                    .coerceIn(Settings.MIN_CONTAINER_SATURATION, Settings.MAX_CONTAINER_SATURATION),
                menuOpacity = (prefs[MENU_OPACITY] ?: defaults.menuOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                sheetOpacity = (prefs[SHEET_OPACITY] ?: defaults.sheetOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                scrimEnabled = prefs[SCRIM_ENABLED] ?: defaults.scrimEnabled,
                scrimAmount = (prefs[SCRIM_AMOUNT] ?: defaults.scrimAmount)
                    .coerceIn(Settings.MIN_SCRIM_AMOUNT, Settings.MAX_SCRIM_AMOUNT),
                font = enumOrNull<FontChoice>(prefs[FONT]) ?: defaults.font,
                // v0.1.0 stored a boolean; read it as a fallback so the choice survives the update.
                // v0.1.0 bir boolean saklıyordu; seçim güncellemede kaybolmasın diye yedek olarak okunur.
                wallpaperKind = enumOrNull<WallpaperKind>(prefs[WALLPAPER_KIND])
                    ?: prefs[RUBY_WALLPAPER]?.let { if (it) WallpaperKind.RUBY else WallpaperKind.SYSTEM }
                    ?: defaults.wallpaperKind,
                wallpaperPhotoVersion = prefs[WALLPAPER_PHOTO_VERSION] ?: defaults.wallpaperPhotoVersion,
                wallpaperOffsetX = (prefs[WALLPAPER_OFFSET_X] ?: defaults.wallpaperOffsetX)
                    .coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET),
                wallpaperOffsetY = (prefs[WALLPAPER_OFFSET_Y] ?: defaults.wallpaperOffsetY)
                    .coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET),
                wallpaperZoom = (prefs[WALLPAPER_ZOOM] ?: defaults.wallpaperZoom)
                    .coerceIn(Settings.MIN_WALLPAPER_ZOOM, Settings.MAX_WALLPAPER_ZOOM),
                wallpaperBlur = (prefs[WALLPAPER_BLUR] ?: defaults.wallpaperBlur)
                    .coerceIn(Settings.MIN_WALLPAPER_BLUR, Settings.MAX_WALLPAPER_BLUR),
                wallpaperDim = (prefs[WALLPAPER_DIM] ?: defaults.wallpaperDim)
                    .coerceIn(Settings.MIN_WALLPAPER_DIM, Settings.MAX_WALLPAPER_DIM),
                wallpaperSaturation = (prefs[WALLPAPER_SATURATION] ?: defaults.wallpaperSaturation)
                    .coerceIn(Settings.MIN_WALLPAPER_SATURATION, Settings.MAX_WALLPAPER_SATURATION),
                wallpaperScrollMode = enumOrNull<WallpaperScrollMode>(prefs[WALLPAPER_SCROLL_MODE])
                    ?: defaults.wallpaperScrollMode,
                wallpaperAutoDimDark = prefs[WALLPAPER_AUTO_DIM_DARK] ?: defaults.wallpaperAutoDimDark,
                syncSystemWallpaper = prefs[SYNC_SYSTEM_WALLPAPER] ?: defaults.syncSystemWallpaper,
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
                networkWeatherEnabled = prefs[NETWORK_WEATHER_ENABLED] ?: defaults.networkWeatherEnabled,
                networkWeatherNoticed = prefs[NETWORK_WEATHER_NOTICED] ?: defaults.networkWeatherNoticed,
                networkSearchSuggestionsNoticed = prefs[NETWORK_SEARCH_SUGGESTIONS_NOTICED]
                    ?: defaults.networkSearchSuggestionsNoticed,
                networkUpdatesEnabled = prefs[NETWORK_UPDATES_ENABLED] ?: defaults.networkUpdatesEnabled,
                animationSpeed = enumOrNull<AnimationSpeed>(prefs[ANIMATION_SPEED]) ?: defaults.animationSpeed,
                haptics = enumOrNull<HapticsLevel>(prefs[HAPTICS]) ?: defaults.haptics,
                defaultHomePromptDismissed = prefs[DEFAULT_HOME_PROMPT_DISMISSED] ?: defaults.defaultHomePromptDismissed,
            )
        }

        private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
            name?.let { value -> enumValues<E>().firstOrNull { it.name == value } }

        private fun serializeColors(colors: List<Int>): String =
            colors.take(4).joinToString(",") { it.toString() }

        private fun parseColors(raw: String?): List<Int> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(',').mapNotNull { it.trim().toIntOrNull() }.take(4)
        }
    }
}

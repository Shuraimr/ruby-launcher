// Unit tests for SettingsRepository preference migration: legacy themedIcons / IconShape
// values, explicit new keys, unknown enum fallbacks, and coerceIn clamping.
//
// SettingsRepository ayar taşıma birim testleri: eski themedIcons / IconShape değerleri,
// yeni anahtarlar, bilinmeyen enum yedekleri ve coerceIn sınırlaması.
package com.shurai.ruby.core.data

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.WallpaperScrollMode
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsMigrationTest {

    @Test
    fun emptyPreferencesReturnNewDefaults() {
        val settings = SettingsRepository.preferencesToSettings(emptyPreferences())
        assertEquals(IconStyle.DEPTH, settings.iconStyle)
        assertEquals(IconShape.ROUNDED, settings.iconShape)
        assertEquals(Settings.DEFAULT_ICON_CORNER_PERCENT, settings.iconCornerPercent)
        assertEquals(Settings.DEFAULT_UI_CORNER_PERCENT, settings.uiCornerPercent)
    }

    @Test
    fun legacyThemedIconsFalseMigratesToOriginalAndTrueToDepth() {
        val unthemedPrefs = mutablePreferencesOf(SettingsRepository.THEMED_ICONS to false)
        assertEquals(IconStyle.ORIGINAL, SettingsRepository.preferencesToSettings(unthemedPrefs).iconStyle)

        val themedPrefs = mutablePreferencesOf(SettingsRepository.THEMED_ICONS to true)
        assertEquals(IconStyle.DEPTH, SettingsRepository.preferencesToSettings(themedPrefs).iconStyle)
    }

    @Test
    fun explicitIconStyleOverridesLegacyThemedIconsAndUnknownFallsBackToDepth() {
        val explicit = mutablePreferencesOf(
            SettingsRepository.THEMED_ICONS to false,
            SettingsRepository.ICON_STYLE to IconStyle.GLASS.name,
        )
        assertEquals(IconStyle.GLASS, SettingsRepository.preferencesToSettings(explicit).iconStyle)

        val unknown = mutablePreferencesOf(
            SettingsRepository.THEMED_ICONS to false,
            SettingsRepository.ICON_STYLE to "NEON_LEGACY",
        )
        assertEquals(IconStyle.DEPTH, SettingsRepository.preferencesToSettings(unknown).iconStyle)
    }

    @Test
    fun legacyIconShapesPreserveVisualRadiusWhenCornerKeyAbsent() {
        val circle = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(SettingsRepository.ICON_SHAPE to "CIRCLE"),
        )
        assertEquals(IconShape.ROUNDED, circle.iconShape)
        assertEquals(50, circle.iconCornerPercent)

        val roundedSquare = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(SettingsRepository.ICON_SHAPE to "ROUNDED_SQUARE"),
        )
        assertEquals(IconShape.ROUNDED, roundedSquare.iconShape)
        assertEquals(26, roundedSquare.iconCornerPercent)

        val teardrop = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(SettingsRepository.ICON_SHAPE to "TEARDROP"),
        )
        assertEquals(IconShape.TEARDROP, teardrop.iconShape)
        assertEquals(Settings.DEFAULT_ICON_CORNER_PERCENT, teardrop.iconCornerPercent)

        val unknownShape = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(SettingsRepository.ICON_SHAPE to "HEXAGON"),
        )
        assertEquals(IconShape.ROUNDED, unknownShape.iconShape)
        assertEquals(Settings.DEFAULT_ICON_CORNER_PERCENT, unknownShape.iconCornerPercent)
    }

    @Test
    fun cornerPercentagesAreClampedToValidBounds() {
        val tooLow = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(
                SettingsRepository.ICON_CORNER_PERCENT to -20,
                SettingsRepository.UI_CORNER_PERCENT to -10,
            ),
        )
        assertEquals(0, tooLow.iconCornerPercent)
        assertEquals(0, tooLow.uiCornerPercent)

        val tooHigh = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(
                SettingsRepository.ICON_CORNER_PERCENT to 85,
                SettingsRepository.UI_CORNER_PERCENT to 250,
            ),
        )
        assertEquals(50, tooHigh.iconCornerPercent)
        assertEquals(100, tooHigh.uiCornerPercent)
    }

    @Test
    fun searchSettingsDefaultAndProviderOrderAppendsMissingFilesProvider() {
        val empty = SettingsRepository.preferencesToSettings(emptyPreferences())
        assertEquals(com.shurai.ruby.core.model.SearchProviderIds.DEFAULT_ORDER, empty.searchProviderOrder)
        assertEquals(true, empty.searchWebSuggestions)
        assertEquals(true, empty.searchShowRecentFiles)
        assertEquals(true, empty.searchAutoKeyboard)
        assertEquals(true, empty.searchEnterOpensTop)
        assertEquals(true, empty.searchLiveMotion)
        assertEquals(true, empty.searchSaveHistory)

        // Legacy custom order without "files" should preserve order and append "files".
        val partial = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(
                SettingsRepository.SEARCH_PROVIDER_ORDER to "web,apps,unknown_id,apps",
            ),
        )
        assertEquals("web", partial.searchProviderOrder[0])
        assertEquals("apps", partial.searchProviderOrder[1])
        assertEquals(com.shurai.ruby.core.model.SearchProviderIds.DEFAULT_ORDER.size, partial.searchProviderOrder.size)
        assertEquals(true, com.shurai.ruby.core.model.SearchProviderIds.FILES in partial.searchProviderOrder)
    }

    @Test
    fun paletteAndWallpaperAdjustmentDefaultsAndBounds() {
        val empty = SettingsRepository.preferencesToSettings(emptyPreferences())
        assertEquals(ThemePalette.RUBY, empty.themePalette)
        assertEquals(CatppuccinFlavor.MOCHA, empty.catppuccinFlavor)
        assertEquals(false, empty.autoPaletteFromWallpaper)
        assertEquals(ThemePalette.RUBY, empty.manualThemePalette)
        assertEquals(ColorSchemeId.TELA, empty.manualColorScheme)
        assertEquals(0f, empty.wallpaperOffsetX, 0.001f)
        assertEquals(0f, empty.wallpaperOffsetY, 0.001f)
        assertEquals(1f, empty.wallpaperZoom, 0.001f)
        assertEquals(0, empty.wallpaperBlur)
        assertEquals(0, empty.wallpaperDim)
        assertEquals(100, empty.wallpaperSaturation)
        assertEquals(WallpaperScrollMode.PARALLAX, empty.wallpaperScrollMode)
        assertEquals(true, empty.wallpaperAutoDimDark)
        assertEquals(true, empty.syncSystemWallpaper)

        val outOfBounds = SettingsRepository.preferencesToSettings(
            mutablePreferencesOf(
                SettingsRepository.THEME_PALETTE to "UNKNOWN_PALETTE",
                SettingsRepository.CATPPUCCIN_FLAVOR to CatppuccinFlavor.FRAPPE.name,
                SettingsRepository.WALLPAPER_OFFSET_X to 4f,
                SettingsRepository.WALLPAPER_OFFSET_Y to -3f,
                SettingsRepository.WALLPAPER_ZOOM to 9f,
                SettingsRepository.WALLPAPER_BLUR to 150,
                SettingsRepository.WALLPAPER_DIM to 95,
                SettingsRepository.WALLPAPER_SATURATION to 350,
                SettingsRepository.WALLPAPER_SCROLL_MODE to WallpaperScrollMode.PAGE.name,
                SettingsRepository.WALLPAPER_AUTO_DIM_DARK to false,
                SettingsRepository.SYNC_SYSTEM_WALLPAPER to false,
            ),
        )
        assertEquals(ThemePalette.RUBY, outOfBounds.themePalette)
        assertEquals(CatppuccinFlavor.FRAPPE, outOfBounds.catppuccinFlavor)
        assertEquals(1f, outOfBounds.wallpaperOffsetX, 0.001f)
        assertEquals(-1f, outOfBounds.wallpaperOffsetY, 0.001f)
        assertEquals(3f, outOfBounds.wallpaperZoom, 0.001f)
        assertEquals(100, outOfBounds.wallpaperBlur)
        assertEquals(80, outOfBounds.wallpaperDim)
        assertEquals(200, outOfBounds.wallpaperSaturation)
        assertEquals(WallpaperScrollMode.PAGE, outOfBounds.wallpaperScrollMode)
        assertEquals(false, outOfBounds.wallpaperAutoDimDark)
        assertEquals(false, outOfBounds.syncSystemWallpaper)
        assertEquals(80, outOfBounds.wallpaperAdjustments().effectiveDimPercent(dark = true))
    }
}

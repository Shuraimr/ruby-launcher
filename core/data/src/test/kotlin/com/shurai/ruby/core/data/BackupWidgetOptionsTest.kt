// Unit tests for widget options and syncSystemWallpaper backup round-trip and legacy fallback.
// Widget ayarlarının ve syncSystemWallpaper'ın yedek gidiş-dönüş ve eski yedek yedeği testleri.
package com.shurai.ruby.core.data

import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.BatteryStyle
import com.shurai.ruby.core.model.BatteryWidgetOptions
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.ClockColorMode
import com.shurai.ruby.core.model.ClockStyle
import com.shurai.ruby.core.model.ClockWidgetOptions
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.MusicWidgetOptions
import com.shurai.ruby.core.model.PlacedItem
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.model.toBatteryWidgetOptions
import com.shurai.ruby.core.model.toClockWidgetOptions
import com.shurai.ruby.core.model.toMusicWidgetOptions
import com.shurai.ruby.core.model.toOptionsMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupWidgetOptionsTest {

    @Test
    fun widgetOptionsAndSyncSystemWallpaperRoundTripThroughBackupJson() {
        val clockOptions = ClockWidgetOptions(
            style = ClockStyle.DIGITAL,
            showDate = false,
            use24Hour = true,
            colorMode = ClockColorMode.WALLPAPER,
        )
        val batteryOptions = BatteryWidgetOptions(
            style = BatteryStyle.RING,
            showPercent = false,
        )
        val musicOptions = MusicWidgetOptions(useArtBackground = true)

        val layout = HomeLayout(
            items = listOf(
                PlacedItem(
                    HomeItem.Widget(1L, WidgetKind.CLOCK, spanX = 4, spanY = 2, options = clockOptions.toOptionsMap()),
                    HomeCell(0, 0, 0),
                ),
                PlacedItem(
                    HomeItem.Widget(2L, WidgetKind.BATTERY, spanX = 2, spanY = 2, options = batteryOptions.toOptionsMap()),
                    HomeCell(0, 0, 2),
                ),
                PlacedItem(
                    HomeItem.Widget(3L, WidgetKind.MUSIC, spanX = 4, spanY = 2, options = musicOptions.toOptionsMap()),
                    HomeCell(0, 0, 3),
                ),
            ),
        )
        val settings = Settings(syncSystemWallpaper = false)

        val rawJson = BackupRepository.serializeBackup(settings, layout, appVersion = "0.4.0")
        val inspected = BackupRepository.parseAndInspectBackup(rawJson, installed = emptyList())
        assertTrue(inspected is BackupInspectResult.Valid)

        val parsed = (inspected as BackupInspectResult.Valid).backup
        assertEquals(false, parsed.settings.syncSystemWallpaper)
        assertEquals(3, parsed.widgets.size)

        val restoredClock = parsed.widgets[0]
        assertEquals(WidgetKind.CLOCK, restoredClock.kind)
        assertEquals(4, restoredClock.spanX)
        assertEquals(2, restoredClock.spanY)
        assertEquals(clockOptions, restoredClock.options.toClockWidgetOptions())

        val restoredBattery = parsed.widgets[1]
        assertEquals(batteryOptions, restoredBattery.options.toBatteryWidgetOptions())

        val restoredMusic = parsed.widgets[2]
        assertEquals(musicOptions, restoredMusic.options.toMusicWidgetOptions())
    }

    @Test
    fun legacyBackupWithoutWidgetOptionsOrSyncFlagUsesDefaults() {
        val legacyJson = """
            {
              "version": 1,
              "settings": {
                "themeMode": "DARK"
              },
              "homeItems": [
                {
                  "type": "WIDGET",
                  "page": 0,
                  "x": 0,
                  "y": 0,
                  "widgetKind": "CLOCK",
                  "spanX": 2,
                  "spanY": 2
                }
              ],
              "hiddenApps": []
            }
        """.trimIndent()

        val inspected = BackupRepository.parseAndInspectBackup(legacyJson, installed = emptyList())
        assertTrue(inspected is BackupInspectResult.Valid)

        val parsed = (inspected as BackupInspectResult.Valid).backup
        assertEquals(true, parsed.settings.syncSystemWallpaper)
        assertEquals(false, parsed.settings.networkWeatherEnabled)
        assertEquals(false, parsed.settings.networkWeatherNoticed)
        assertEquals(false, parsed.settings.networkSearchSuggestionsNoticed)
        assertEquals(true, parsed.settings.networkUpdatesEnabled)
        assertEquals(1, parsed.widgets.size)
        assertEquals(emptyMap<String, String>(), parsed.widgets[0].options)
        assertEquals(ClockWidgetOptions(), parsed.widgets[0].options.toClockWidgetOptions())
    }

    @Test
    fun networkPrivacyFlagsRoundTripThroughBackupJson() {
        val settings = Settings(
            networkWeatherEnabled = true,
            networkWeatherNoticed = true,
            networkSearchSuggestionsNoticed = true,
            networkUpdatesEnabled = false,
        )
        val rawJson = BackupRepository.serializeBackup(settings, HomeLayout(items = emptyList()), appVersion = "0.5.0")
        val inspected = BackupRepository.parseAndInspectBackup(rawJson, installed = emptyList())
        assertTrue(inspected is BackupInspectResult.Valid)

        val restored = (inspected as BackupInspectResult.Valid).backup.settings
        assertEquals(true, restored.networkWeatherEnabled)
        assertEquals(true, restored.networkWeatherNoticed)
        assertEquals(true, restored.networkSearchSuggestionsNoticed)
        assertEquals(false, restored.networkUpdatesEnabled)
    }

    @Test
    fun uiStyleSettingsRoundTripAndLegacyUiCornerPercentMigrates() {
        val custom = Settings(
            uiStyle = UiStyle.CLASSIC,
            density = UiDensity.COMPACT,
            surfaceOpacity = 85,
            foregroundLayersEnabled = true,
            foregroundOpacity = 55,
            layerOutline = true,
            borderEnabled = false,
            borderColor = UiBorderColor.VURGU,
            borderWidthDp = 2.5f,
            backgroundBlurEnabled = true,
            backgroundBlur = 75,
            shadowEnabled = true,
            shadowStrength = 80,
            shadowDirection = ShadowDirection.TOP_LEFT,
            cornerStyle = CornerStyle.FIXED,
            cornerStrength = 70,
            buttonColor = ButtonColorRole.TERTIARY,
            containerSaturation = 140,
            menuOpacity = 70,
            sheetOpacity = 80,
            scrimEnabled = false,
            scrimAmount = 30,
            animationSpeed = AnimationSpeed.SLOW,
        )
        val rawJson = BackupRepository.serializeBackup(custom, HomeLayout(items = emptyList()), appVersion = "0.6.0")
        val inspected = BackupRepository.parseAndInspectBackup(rawJson, installed = emptyList())
        assertTrue(inspected is BackupInspectResult.Valid)

        val restored = (inspected as BackupInspectResult.Valid).backup.settings
        assertEquals(UiStyle.CLASSIC, restored.uiStyle)
        assertEquals(UiDensity.COMPACT, restored.density)
        assertEquals(85, restored.surfaceOpacity)
        assertEquals(true, restored.foregroundLayersEnabled)
        assertEquals(55, restored.foregroundOpacity)
        assertEquals(true, restored.layerOutline)
        assertEquals(false, restored.borderEnabled)
        assertEquals(UiBorderColor.VURGU, restored.borderColor)
        assertEquals(2.5f, restored.borderWidthDp, 0.001f)
        assertEquals(true, restored.backgroundBlurEnabled)
        assertEquals(75, restored.backgroundBlur)
        assertEquals(true, restored.shadowEnabled)
        assertEquals(80, restored.shadowStrength)
        assertEquals(ShadowDirection.TOP_LEFT, restored.shadowDirection)
        assertEquals(CornerStyle.FIXED, restored.cornerStyle)
        assertEquals(70, restored.cornerStrength)
        assertEquals(ButtonColorRole.TERTIARY, restored.buttonColor)
        assertEquals(140, restored.containerSaturation)
        assertEquals(70, restored.menuOpacity)
        assertEquals(80, restored.sheetOpacity)
        assertEquals(false, restored.scrimEnabled)
        assertEquals(30, restored.scrimAmount)
        assertEquals(AnimationSpeed.SLOW, restored.animationSpeed)

        // Legacy backup with uiCornerPercent=70 and no UI Style keys should migrate to cornerStrength=35 + defaults.
        // Eski uiCornerPercent=70 içeren yedek cornerStrength=35 ve varsayılan UI Stili değerlerine dönmeli.
        val legacyJson = """
            {
              "version": 1,
              "settings": {
                "themeMode": "DARK",
                "uiCornerPercent": 70
              },
              "homeItems": [],
              "hiddenApps": []
            }
        """.trimIndent()
        val legacyInspected = BackupRepository.parseAndInspectBackup(legacyJson, installed = emptyList())
        assertTrue(legacyInspected is BackupInspectResult.Valid)
        val legacySettings = (legacyInspected as BackupInspectResult.Valid).backup.settings
        assertEquals(35, legacySettings.cornerStrength)
        assertEquals(CornerStyle.MATERIAL, legacySettings.cornerStyle)
        assertEquals(UiStyle.EXPRESSIVE, legacySettings.uiStyle)
        assertEquals(UiDensity.COMFORTABLE, legacySettings.density)
        assertEquals(Settings.DEFAULT_FOREGROUND_OPACITY, legacySettings.foregroundOpacity)
        assertEquals(Settings.DEFAULT_BACKGROUND_BLUR, legacySettings.backgroundBlur)
    }
}

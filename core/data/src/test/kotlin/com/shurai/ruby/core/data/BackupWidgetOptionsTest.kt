// Unit tests for widget options and syncSystemWallpaper backup round-trip and legacy fallback.
// Widget ayarlarının ve syncSystemWallpaper'ın yedek gidiş-dönüş ve eski yedek yedeği testleri.
package com.shurai.ruby.core.data

import com.shurai.ruby.core.model.BatteryStyle
import com.shurai.ruby.core.model.BatteryWidgetOptions
import com.shurai.ruby.core.model.ClockColorMode
import com.shurai.ruby.core.model.ClockStyle
import com.shurai.ruby.core.model.ClockWidgetOptions
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.MusicWidgetOptions
import com.shurai.ruby.core.model.PlacedItem
import com.shurai.ruby.core.model.Settings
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
}

// Unit tests for BackupRepository JSON serialization and legacy backup migration
// (themedIcons, CIRCLE/ROUNDED_SQUARE/TEARDROP, clamping and round-trip of new 06a fields).
//
// BackupRepository JSON serileştirme ve eski yedek taşıma birim testleri
// (themedIcons, CIRCLE/ROUNDED_SQUARE/TEARDROP, sınırlama ve yeni 06a alanlarının gidiş-dönüşü).
package com.shurai.ruby.core.data

import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupMigrationTest {

    @Test
    fun roundTripsNewIconStyleAndCornerFields() {
        val original = Settings(
            iconStyle = IconStyle.TONAL,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = 18,
            uiCornerPercent = 40,
        )
        val json = BackupRepository.serializeBackup(original, HomeLayout(items = emptyList()), appVersion = "0.3.2")
        val inspected = BackupRepository.parseAndInspectBackup(json, installed = emptyList())

        assertTrue(inspected is BackupInspectResult.Valid)
        val restored = (inspected as BackupInspectResult.Valid).backup.settings
        assertEquals(IconStyle.TONAL, restored.iconStyle)
        assertEquals(IconShape.ROUNDED, restored.iconShape)
        assertEquals(18, restored.iconCornerPercent)
        assertEquals(40, restored.uiCornerPercent)
    }

    @Test
    fun migratesLegacyBackupWithUnthemedCircleIcons() {
        val legacyJson = """
            {
              "version": 1,
              "settings": {
                "themedIcons": false,
                "iconShape": "CIRCLE"
              },
              "homeItems": [],
              "hiddenApps": []
            }
        """.trimIndent()

        val inspected = BackupRepository.parseAndInspectBackup(legacyJson, installed = emptyList())
        assertTrue(inspected is BackupInspectResult.Valid)
        val settings = (inspected as BackupInspectResult.Valid).backup.settings
        assertEquals(IconStyle.ORIGINAL, settings.iconStyle)
        assertEquals(IconShape.ROUNDED, settings.iconShape)
        assertEquals(50, settings.iconCornerPercent)
        assertEquals(100, settings.uiCornerPercent)
    }

    @Test
    fun migratesLegacyBackupWithThemedRoundedSquareAndTeardrop() {
        val roundedSquareJson = """
            {
              "version": 1,
              "settings": {
                "themedIcons": true,
                "iconShape": "ROUNDED_SQUARE"
              },
              "homeItems": [],
              "hiddenApps": []
            }
        """.trimIndent()
        val parsedSquare = (BackupRepository.parseAndInspectBackup(roundedSquareJson, emptyList()) as BackupInspectResult.Valid)
            .backup.settings
        assertEquals(IconStyle.DEPTH, parsedSquare.iconStyle)
        assertEquals(IconShape.ROUNDED, parsedSquare.iconShape)
        assertEquals(26, parsedSquare.iconCornerPercent)

        val teardropJson = """
            {
              "version": 1,
              "settings": {
                "iconShape": "TEARDROP"
              },
              "homeItems": [],
              "hiddenApps": []
            }
        """.trimIndent()
        val parsedTeardrop = (BackupRepository.parseAndInspectBackup(teardropJson, emptyList()) as BackupInspectResult.Valid)
            .backup.settings
        assertEquals(IconStyle.DEPTH, parsedTeardrop.iconStyle)
        assertEquals(IconShape.TEARDROP, parsedTeardrop.iconShape)
        assertEquals(Settings.DEFAULT_ICON_CORNER_PERCENT, parsedTeardrop.iconCornerPercent)
    }

    @Test
    fun clampsOutOfRangeValuesAndFallsBackOnUnknownEnums() {
        val malformed = """
            {
              "version": 1,
              "settings": {
                "iconStyle": "UNKNOWN_STYLE",
                "iconShape": "STAR",
                "iconCornerPercent": 99,
                "uiCornerPercent": -15
              },
              "homeItems": [],
              "hiddenApps": []
            }
        """.trimIndent()
        val settings = (BackupRepository.parseAndInspectBackup(malformed, emptyList()) as BackupInspectResult.Valid)
            .backup.settings
        assertEquals(IconStyle.DEPTH, settings.iconStyle)
        assertEquals(IconShape.ROUNDED, settings.iconShape)
        assertEquals(50, settings.iconCornerPercent)
        assertEquals(0, settings.uiCornerPercent)
    }

    @Test
    fun roundTripsSearchSettingsAndDefaultsMissingOnesInLegacyBackup() {
        val customOrder = listOf("apps", "files", "web", "shortcuts", "contacts", "settings", "calculator")
        val original = Settings(
            searchProviderOrder = customOrder,
            searchWebSuggestions = false,
            searchShowRecentFiles = false,
            searchAutoKeyboard = false,
            searchEnterOpensTop = false,
            searchLiveMotion = false,
            searchSaveHistory = false,
        )
        val json = BackupRepository.serializeBackup(original, HomeLayout(items = emptyList()), appVersion = "0.3.2")
        val restored = (BackupRepository.parseAndInspectBackup(json, emptyList()) as BackupInspectResult.Valid)
            .backup.settings
        assertEquals(customOrder, restored.searchProviderOrder)
        assertEquals(false, restored.searchWebSuggestions)
        assertEquals(false, restored.searchShowRecentFiles)
        assertEquals(false, restored.searchAutoKeyboard)
        assertEquals(false, restored.searchEnterOpensTop)
        assertEquals(false, restored.searchLiveMotion)
        assertEquals(false, restored.searchSaveHistory)
    }
}

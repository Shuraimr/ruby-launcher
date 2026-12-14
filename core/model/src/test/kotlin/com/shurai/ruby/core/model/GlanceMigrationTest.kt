// Unit tests for one-time H1 GLANCE migration: runs once, reflows colliding items, and overflows safely.
// Tek seferlik H1 GLANCE taşıması birim testleri: bir kez çalışır, çakışanları kaydırır ve taşmayı korur.
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlanceMigrationTest {

    @Test
    fun skipsWhenAlreadyMigratedOrGlanceDisabledOrAlreadyPresent() {
        val skippedMigrated = GlanceMigration.plan(
            occupants = emptyList(),
            columns = 4,
            rows = 5,
            glanceEnabled = true,
            alreadyMigrated = true,
        )
        assertFalse(skippedMigrated.shouldAdd)

        val skippedDisabled = GlanceMigration.plan(
            occupants = emptyList(),
            columns = 4,
            rows = 5,
            glanceEnabled = false,
            alreadyMigrated = false,
        )
        assertFalse(skippedDisabled.shouldAdd)

        val skippedExisting = GlanceMigration.plan(
            occupants = emptyList(),
            columns = 4,
            rows = 5,
            glanceEnabled = true,
            alreadyMigrated = false,
            hasExistingGlanceOnPage0 = true,
        )
        assertFalse(skippedExisting.shouldAdd)
    }

    @Test
    fun placesAtTopRowWithNoMovesWhenRowZeroIsFree() {
        val occupants = listOf(
            GridOccupant(10L, HomeCell(0, 0, 1), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(11L, HomeCell(0, 2, 1), spanX = 2, spanY = 2, isFixedObstacle = true),
        )
        val plan = GlanceMigration.plan(
            occupants = occupants,
            columns = 4,
            rows = 5,
            glanceEnabled = true,
            alreadyMigrated = false,
        )
        assertTrue(plan.shouldAdd)
        assertEquals(HomeCell(0, 0, 0), plan.targetCell)
        assertEquals(4, plan.spanX)
        assertEquals(1, plan.spanY)
        assertTrue(plan.moves.isEmpty())
    }

    @Test
    fun reflowsRowZeroOccupantsDownwardWhenPageZeroHasRoom() {
        val occupants = listOf(
            GridOccupant(100L, HomeCell(0, 0, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(101L, HomeCell(0, 2, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(200L, HomeCell(0, 0, 2), spanX = 1, spanY = 1),
        )
        val plan = GlanceMigration.plan(
            occupants = occupants,
            columns = 4,
            rows = 5,
            glanceEnabled = true,
            alreadyMigrated = false,
        )
        assertTrue(plan.shouldAdd)
        assertEquals(HomeCell(0, 0, 0), plan.targetCell)
        // Both row-0 widgets moved out of row 0 and stay on page 0.
        // Satır 0'daki iki widget da satır 0 dışına taşınır ve sayfa 0'da kalır.
        val movedClock = plan.moves[100L]
        val movedBattery = plan.moves[101L]
        assertTrue(movedClock != null && movedClock.page == 0 && movedClock.y >= 1)
        assertTrue(movedBattery != null && movedBattery.page == 0 && movedBattery.y >= 1)
    }

    @Test
    fun shiftsPageZeroAndOverflowsBottomItemsToPageOneWhenPacked() {
        // Default 4×5 page completely full: 2×2 + 2×2 (rows 0..1), 4×2 (rows 2..3), 4 apps (row 4).
        // 4×5 sayfa tamamen dolu: 2×2 + 2×2 (satır 0..1), 4×2 (satır 2..3), 4 uygulama (satır 4).
        val packed = listOf(
            GridOccupant(100L, HomeCell(0, 0, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(101L, HomeCell(0, 2, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(102L, HomeCell(0, 0, 2), spanX = 4, spanY = 2, isFixedObstacle = true),
            GridOccupant(200L, HomeCell(0, 0, 4), spanX = 1, spanY = 1),
            GridOccupant(201L, HomeCell(0, 1, 4), spanX = 1, spanY = 1),
            GridOccupant(202L, HomeCell(0, 2, 4), spanX = 1, spanY = 1),
            GridOccupant(203L, HomeCell(0, 3, 4), spanX = 1, spanY = 1),
        )
        val plan = GlanceMigration.plan(
            occupants = packed,
            columns = 4,
            rows = 5,
            glanceEnabled = true,
            alreadyMigrated = false,
        )
        assertTrue(plan.shouldAdd)
        assertEquals(HomeCell(0, 0, 0), plan.targetCell)
        // Every single existing item has a destination (nothing dropped), no page-0 item stays in row 0,
        // and the 4 bottom apps overflow to page 1.
        // Hiçbir mevcut öğe kaybolmaz, satır 0 boşaltılır ve alttaki 4 uygulama sayfa 1'e taşınır.
        assertEquals(packed.size, plan.moves.size)
        assertEquals(HomeCell(0, 0, 1), plan.moves[100L])
        assertEquals(HomeCell(0, 2, 1), plan.moves[101L])
        assertEquals(HomeCell(0, 0, 3), plan.moves[102L])
        for (appId in 200L..203L) {
            val dest = plan.moves[appId]
            assertTrue("App $appId should overflow to page 1", dest != null && dest.page == 1)
        }
        // Overflowed items must not collide with each other on page 1.
        val page1Cells = (200L..203L).mapNotNull { plan.moves[it] }.toSet()
        assertEquals(4, page1Cells.size)
    }
}

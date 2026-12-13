// Unit tests for WidgetResizeMath: per-kind bounds, pixel-to-cell snapping, and reflow during resize.
// WidgetResizeMath birim testleri: tür bazlı sınırlar, pikselden hücreye yuvarlama ve boyutlandırmada reflow.
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetResizeMathTest {

    @Test
    fun widgetKindSpanBoundsMatchSpecification() {
        assertEquals(WidgetSpanBounds(2, 4, 1, 2), WidgetKind.CLOCK.spanBounds())
        assertEquals(WidgetSpanBounds(2, 4, 1, 2), WidgetKind.BATTERY.spanBounds())
        assertEquals(WidgetSpanBounds(4, 4, 1, 2), WidgetKind.MUSIC.spanBounds())
        assertEquals(WidgetSpanBounds(4, 4, 1, 2), WidgetKind.MUSIC_COMPACT.spanBounds())
        assertEquals(WidgetSpanBounds(4, 4, 2, 3), WidgetKind.AGENDA.spanBounds())
        assertFalse(WidgetKind.QUICK.spanBounds().isResizable)
        assertFalse(WidgetKind.CONTACTS.spanBounds().isResizable)
        assertTrue(WidgetKind.CLOCK.spanBounds().isResizable)
        assertTrue(WidgetKind.BATTERY.spanBounds().isResizable)
    }

    @Test
    fun snapSpanFromPixelsRoundsToNearestCellAndRespectsBounds() {
        // 4-column × 5-row grid, cell = 80×86 px, gaps = 10×12 px.
        // 3 cells wide = 3*80 + 2*10 = 260 px; 4 cells wide = 4*80 + 3*10 = 350 px.
        val snap3x2 = WidgetResizeMath.snapSpanFromPixels(
            kind = WidgetKind.CLOCK,
            widthPx = 270f,
            heightPx = 180f,
            cellWidthPx = 80f,
            cellHeightPx = 86f,
            colGapPx = 10f,
            rowGapPx = 12f,
            gridColumns = 4,
            gridRows = 5,
            originX = 0,
            originY = 0,
        )
        assertEquals(3 to 2, snap3x2)

        // Too small clamps to Clock minimum 2×1.
        val snapMin = WidgetResizeMath.snapSpanFromPixels(
            kind = WidgetKind.CLOCK,
            widthPx = 40f,
            heightPx = 30f,
            cellWidthPx = 80f,
            cellHeightPx = 86f,
            colGapPx = 10f,
            rowGapPx = 12f,
            gridColumns = 4,
            gridRows = 5,
            originX = 0,
            originY = 0,
        )
        assertEquals(2 to 1, snapMin)

        // Too large clamps to Clock maximum 4×2.
        val snapMax = WidgetResizeMath.snapSpanFromPixels(
            kind = WidgetKind.CLOCK,
            widthPx = 600f,
            heightPx = 500f,
            cellWidthPx = 80f,
            cellHeightPx = 86f,
            colGapPx = 10f,
            rowGapPx = 12f,
            gridColumns = 4,
            gridRows = 5,
            originX = 0,
            originY = 0,
        )
        assertEquals(4 to 2, snapMax)

        // Anchored at x = 2 on a 4-column grid: cannot exceed 2 columns wide.
        val snapAnchoredRight = WidgetResizeMath.snapSpanFromPixels(
            kind = WidgetKind.BATTERY,
            widthPx = 350f,
            heightPx = 184f,
            cellWidthPx = 80f,
            cellHeightPx = 86f,
            colGapPx = 10f,
            rowGapPx = 12f,
            gridColumns = 4,
            gridRows = 5,
            originX = 2,
            originY = 0,
        )
        assertEquals(2 to 2, snapAnchoredRight)
    }

    @Test
    fun resizeReflowsNeighborWidgetsAndAppsOrRejectsWhenPageIsFull() {
        // Clock 2×2 at (0,0) grows to 4×2 while Battery 2×2 sits at (2,0); rows 2..4 are free.
        val occupantsWithRoom = listOf(
            GridOccupant(100L, HomeCell(0, 0, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(101L, HomeCell(0, 2, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
        )
        val plan = WidgetResizeMath.computeResizePlan(
            occupants = occupantsWithRoom,
            columns = 4,
            rows = 5,
            widgetId = 100L,
            originCell = HomeCell(0, 0, 0),
            targetSpanX = 4,
            targetSpanY = 2,
            allowRelocateOrigin = false,
        )
        assertTrue(plan.fits)
        assertEquals(HomeCell(0, 0, 0), plan.targetCell)
        val movedBattery = plan.reflowMoves[101L]
        assertTrue(movedBattery != null && movedBattery.y >= 2)

        // When rows 2..4 are completely occupied, Battery 2×2 has nowhere to relocate -> fits = false.
        val packedOccupants = buildList {
            add(GridOccupant(100L, HomeCell(0, 0, 0), spanX = 2, spanY = 2, isFixedObstacle = true))
            add(GridOccupant(101L, HomeCell(0, 2, 0), spanX = 2, spanY = 2, isFixedObstacle = true))
            add(GridOccupant(102L, HomeCell(0, 0, 2), spanX = 4, spanY = 2, isFixedObstacle = true))
            for (x in 0 until 4) {
                add(GridOccupant(200L + x, HomeCell(0, x, 4), spanX = 1, spanY = 1))
            }
        }
        val blocked = WidgetResizeMath.computeResizePlan(
            occupants = packedOccupants,
            columns = 4,
            rows = 5,
            widgetId = 100L,
            originCell = HomeCell(0, 0, 0),
            targetSpanX = 4,
            targetSpanY = 2,
            allowRelocateOrigin = false,
        )
        assertFalse(blocked.fits)
    }

    @Test
    fun musicTargetKindTracksSpanHeight() {
        assertEquals(WidgetKind.MUSIC_COMPACT, WidgetKind.MUSIC.targetKindForSpan(4, 1))
        assertEquals(WidgetKind.MUSIC, WidgetKind.MUSIC_COMPACT.targetKindForSpan(4, 2))
        assertEquals(WidgetKind.CLOCK, WidgetKind.CLOCK.targetKindForSpan(4, 2))
    }
}

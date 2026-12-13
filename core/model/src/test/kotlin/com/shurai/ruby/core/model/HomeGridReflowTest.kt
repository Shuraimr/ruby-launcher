// Unit tests for HomeGridReflow: reading-order 1×1 shifting, fixed widget obstacles,
// multi-cell widget relocation, bounds checks, and dock reordering/swapping.
//
// HomeGridReflow birim testleri: okuma sırasında 1×1 kaydırma, sabit widget engelleri,
// çok hücreli widget taşıma, sınır denetimleri ve dock yer değiştirme/takas.
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeGridReflowTest {

    @Test
    fun samePage1x1ShiftsBackwardWhenDraggingForward() {
        // Row 4: A@(0,4), B@(1,4), C@(2,4), D@(3,4). Drag A to C's cell (2,4).
        // Origin (idx 16) < target (idx 18) → B and C shift backward to (0,4) and (1,4).
        val occupants = listOf(
            GridOccupant(1L, HomeCell(0, 0, 4)),
            GridOccupant(2L, HomeCell(0, 1, 4)),
            GridOccupant(3L, HomeCell(0, 2, 4)),
            GridOccupant(4L, HomeCell(0, 3, 4)),
        )

        val result = HomeGridReflow.compute(
            occupants = occupants,
            columns = 4,
            rows = 5,
            draggedId = 1L,
            originCell = HomeCell(0, 0, 4),
            draggedSpanX = 1,
            draggedSpanY = 1,
            targetCell = HomeCell(0, 2, 4),
        )

        assertTrue(result.fits)
        assertEquals(HomeCell(0, 0, 4), result.moves[2L])
        assertEquals(HomeCell(0, 1, 4), result.moves[3L])
        assertEquals(2, result.moves.size)
    }

    @Test
    fun samePage1x1ShiftsForwardAndJumpsOverWidgetObstacle() {
        // Widget 2×2 at (0,0) occupies indices 0,1,4,5.
        // Apps at (2,0)=idx2, (3,0)=idx3, (2,1)=idx6, (3,1)=idx7.
        // Drag app 4 from (3,1) to (3,0): origin > target → shift forward skipping widget cells (4,5).
        val occupants = listOf(
            GridOccupant(100L, HomeCell(0, 0, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(1L, HomeCell(0, 2, 0)),
            GridOccupant(2L, HomeCell(0, 3, 0)),
            GridOccupant(3L, HomeCell(0, 2, 1)),
            GridOccupant(4L, HomeCell(0, 3, 1)),
        )

        val result = HomeGridReflow.compute(
            occupants = occupants,
            columns = 4,
            rows = 5,
            draggedId = 4L,
            originCell = HomeCell(0, 3, 1),
            draggedSpanX = 1,
            draggedSpanY = 1,
            targetCell = HomeCell(0, 3, 0),
        )

        assertTrue(result.fits)
        // App 2 moves from (3,0) to (2,1), jumping over the 2×2 widget at (0..1, 0..1).
        assertEquals(HomeCell(0, 2, 1), result.moves[2L])
        assertEquals(HomeCell(0, 3, 1), result.moves[3L])
        // Widget never moves.
        assertFalse(100L in result.moves)
    }

    @Test
    fun droppingOntoWidgetObstacleFails() {
        val occupants = listOf(
            GridOccupant(100L, HomeCell(0, 0, 0), spanX = 4, spanY = 2, isFixedObstacle = true),
            GridOccupant(1L, HomeCell(0, 0, 4)),
        )

        val result = HomeGridReflow.compute(
            occupants = occupants,
            columns = 4,
            rows = 5,
            draggedId = 1L,
            originCell = HomeCell(0, 0, 4),
            draggedSpanX = 1,
            draggedSpanY = 1,
            targetCell = HomeCell(0, 2, 1),
        )

        assertFalse(result.fits)
        assertTrue(result.moves.isEmpty())
    }

    @Test
    fun widgetOutOfBoundsReturnsFitsFalse() {
        val result = HomeGridReflow.compute(
            occupants = emptyList(),
            columns = 4,
            rows = 5,
            draggedId = 100L,
            originCell = HomeCell(0, 0, 0),
            draggedSpanX = 2,
            draggedSpanY = 2,
            targetCell = HomeCell(0, 3, 4),
        )

        assertFalse(result.fits)
    }

    @Test
    fun movingWidgetOverAppsRelocatesDisplacedApps() {
        val occupants = listOf(
            GridOccupant(100L, HomeCell(0, 0, 0), spanX = 2, spanY = 2, isFixedObstacle = true),
            GridOccupant(1L, HomeCell(0, 2, 0)),
            GridOccupant(2L, HomeCell(0, 3, 1)),
        )

        val result = HomeGridReflow.compute(
            occupants = occupants,
            columns = 4,
            rows = 5,
            draggedId = 100L,
            originCell = HomeCell(0, 0, 0),
            draggedSpanX = 2,
            draggedSpanY = 2,
            targetCell = HomeCell(0, 2, 0),
        )

        assertTrue(result.fits)
        assertEquals(2, result.moves.size)
        val movedCells = result.moves.values.toSet()
        assertEquals(2, movedCells.size)
        for (cell in movedCells) {
            assertFalse(cell.x in 2..3 && cell.y in 0..1)
        }
    }

    @Test
    fun dockReordersInternallyAndSwapsWhenFullFromPage() {
        val dockApps = listOf(
            GridOccupant(1L, HomeCell(HomeCell.DOCK_PAGE, 0, 0)),
            GridOccupant(2L, HomeCell(HomeCell.DOCK_PAGE, 1, 0)),
            GridOccupant(3L, HomeCell(HomeCell.DOCK_PAGE, 2, 0)),
            GridOccupant(4L, HomeCell(HomeCell.DOCK_PAGE, 3, 0)),
            GridOccupant(6L, HomeCell(HomeCell.DOCK_PAGE, 4, 0)),
            GridOccupant(5L, HomeCell(0, 0, 4)),
        )

        // Internal dock drag: slot 0 -> slot 2 shifts slots 1 and 2 left.
        val internal = HomeGridReflow.compute(
            occupants = dockApps,
            columns = 4,
            rows = 5,
            draggedId = 1L,
            originCell = HomeCell(HomeCell.DOCK_PAGE, 0, 0),
            draggedSpanX = 1,
            draggedSpanY = 1,
            targetCell = HomeCell(HomeCell.DOCK_PAGE, 2, 0),
        )
        assertTrue(internal.fits)
        assertEquals(HomeCell(HomeCell.DOCK_PAGE, 0, 0), internal.moves[2L])
        assertEquals(HomeCell(HomeCell.DOCK_PAGE, 1, 0), internal.moves[3L])

        // Full dock drag from page 0 swaps displaced dock item to page origin.
        val fromPage = HomeGridReflow.compute(
            occupants = dockApps,
            columns = 4,
            rows = 5,
            draggedId = 5L,
            originCell = HomeCell(0, 0, 4),
            draggedSpanX = 1,
            draggedSpanY = 1,
            targetCell = HomeCell(HomeCell.DOCK_PAGE, 1, 0),
        )
        assertTrue(fromPage.fits)
        assertEquals(HomeCell(0, 0, 4), fromPage.moves[2L])

        // Widget cannot be placed into the dock.
        val widgetToDock = HomeGridReflow.compute(
            occupants = dockApps,
            columns = 4,
            rows = 5,
            draggedId = 99L,
            originCell = HomeCell(0, 0, 0),
            draggedSpanX = 2,
            draggedSpanY = 2,
            targetCell = HomeCell(HomeCell.DOCK_PAGE, 0, 0),
        )
        assertFalse(widgetToDock.fits)
    }
}

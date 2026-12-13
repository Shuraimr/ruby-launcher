// Pure Kotlin widget resize clamping, pixel-to-cell snapping and reflow placement solver.
// Why in core:model: shared by live drag resize preview (feature:home) and Room persistence
// (core:data) so preview and final drop always agree, and directly unit-testable on JVM.
//
// Saf Kotlin widget boyutlandırma sınırlandırma, pikselden hücreye yuvarlama ve yeniden yerleşim çözücüsü.
// Neden core:model'da: canlı boyutlandırma önizlemesi (feature:home) ile Room kaydı (core:data)
// aynı kuralı paylaşır ve JVM'de doğrudan birim test edilebilir.
package com.shurai.ruby.core.model

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Result of testing a widget resize at [originCell] to ([spanX]×[spanY]).
 * [originCell] konumundaki widget'ı ([spanX]×[spanY]) boyutuna getirme denemesinin sonucu.
 */
data class WidgetResizePlan(
    val fits: Boolean,
    val targetCell: HomeCell,
    val spanX: Int,
    val spanY: Int,
    val reflowMoves: Map<Long, HomeCell> = emptyMap(),
)

object WidgetResizeMath {

    /**
     * Clamps desired ([spanX], [spanY]) to [kind]'s min/max bounds and the remaining grid space
     * to the right/bottom of ([originX], [originY]) so the top-left corner stays anchored.
     *
     * İstenen ([spanX], [spanY]) boyutunu [kind] sınırlarına ve ([originX], [originY]) sol üst
     * köşesi sabit kalacak şekilde kalan ızgara alanına kırpar.
     */
    fun clampSpan(
        kind: WidgetKind,
        spanX: Int,
        spanY: Int,
        gridColumns: Int,
        gridRows: Int,
        originX: Int = 0,
        originY: Int = 0,
    ): Pair<Int, Int> {
        val bounds = kind.spanBounds()
        val availX = (gridColumns - originX).coerceAtLeast(1)
        val availY = (gridRows - originY).coerceAtLeast(1)
        val minX = bounds.minX.coerceAtMost(availX)
        val maxX = bounds.maxX.coerceAtMost(availX).coerceAtLeast(minX)
        val minY = bounds.minY.coerceAtMost(availY)
        val maxY = bounds.maxY.coerceAtMost(availY).coerceAtLeast(minY)
        return spanX.coerceIn(minX, maxX) to spanY.coerceIn(minY, maxY)
    }

    /**
     * Converts a live dragged frame size ([widthPx]×[heightPx]) into the nearest valid cell span,
     * accounting for inter-cell gaps (`n cells = n * cell + (n - 1) * gap`).
     *
     * Sürüklenen çerçevenin piksel boyutunu ([widthPx]×[heightPx]) hücre aralıklarını hesaba katarak
     * en yakın geçerli ızgara boyutuna yuvarlar.
     */
    fun snapSpanFromPixels(
        kind: WidgetKind,
        widthPx: Float,
        heightPx: Float,
        cellWidthPx: Float,
        cellHeightPx: Float,
        colGapPx: Float,
        rowGapPx: Float,
        gridColumns: Int,
        gridRows: Int,
        originX: Int,
        originY: Int,
    ): Pair<Int, Int> {
        val stepX = (cellWidthPx + colGapPx).coerceAtLeast(1f)
        val stepY = (cellHeightPx + rowGapPx).coerceAtLeast(1f)
        val rawX = ((widthPx + colGapPx) / stepX).roundToInt()
        val rawY = ((heightPx + rowGapPx) / stepY).roundToInt()
        return clampSpan(
            kind = kind,
            spanX = rawX,
            spanY = rawY,
            gridColumns = gridColumns,
            gridRows = gridRows,
            originX = originX,
            originY = originY,
        )
    }

    /**
     * Computes whether resizing [widgetId] to ([targetSpanX]×[targetSpanY]) at [originCell] fits:
     * 1. First attempts [HomeGridReflow.compute] in place (shifts colliding 1×1 neighbors cleanly).
     * 2. If another multi-cell item (e.g. an adjacent widget or 2×2 folder) overlaps, tries to
     *    relocate all colliding items on the same page to nearest free rectangles.
     * 3. When [allowRelocateOrigin] is true (e.g. style toggle in settings), also tries shifting the
     *    widget itself upward or into the first free slot on the page.
     *
     * [widgetId] widget'ının [originCell] konumunda ([targetSpanX]×[targetSpanY]) boyutuna sığıp
     * sığmadığını hesaplar: önce yerinde 1×1 reflow, sonra çok hücreli komşuları aynı sayfada boş
     * yere kaydırma, gerekirse [allowRelocateOrigin] açıksa widget'ın kendisini kaydırma denenir.
     */
    fun computeResizePlan(
        occupants: List<GridOccupant>,
        columns: Int,
        rows: Int,
        widgetId: Long,
        originCell: HomeCell,
        targetSpanX: Int,
        targetSpanY: Int,
        allowRelocateOrigin: Boolean = false,
    ): WidgetResizePlan {
        if (columns <= 0 || rows <= 0 || originCell.page < 0) {
            return WidgetResizePlan(false, originCell, targetSpanX, targetSpanY)
        }
        val inBoundsAtOrigin = originCell.x >= 0 &&
            originCell.y >= 0 &&
            originCell.x + targetSpanX <= columns &&
            originCell.y + targetSpanY <= rows

        if (inBoundsAtOrigin) {
            // 1. Existing reflow handles empty space and colliding 1×1 items.
            // 1. Var olan reflow boş alanı ve çakışan 1×1 öğeleri çözer.
            val direct = HomeGridReflow.compute(
                occupants = occupants,
                columns = columns,
                rows = rows,
                draggedId = widgetId,
                originCell = originCell,
                draggedSpanX = targetSpanX,
                draggedSpanY = targetSpanY,
                targetCell = originCell,
                allowDock = false,
            )
            if (direct.fits) {
                return WidgetResizePlan(true, originCell, targetSpanX, targetSpanY, direct.moves)
            }

            // 2. Try relocating colliding neighbors (including multi-cell widgets/folders) on the same page.
            // 2. Çakışan komşuları (çok hücreli widget/klasörler dahil) aynı sayfada boş alanlara kaydır.
            val neighborRelocation = tryRelocateCollidingNeighbors(
                occupants = occupants,
                columns = columns,
                rows = rows,
                widgetId = widgetId,
                widgetCell = originCell,
                spanX = targetSpanX,
                spanY = targetSpanY,
            )
            if (neighborRelocation != null) {
                return WidgetResizePlan(true, originCell, targetSpanX, targetSpanY, neighborRelocation)
            }
        }

        if (!allowRelocateOrigin) {
            return WidgetResizePlan(false, originCell, targetSpanX, targetSpanY)
        }

        // 3. Relocate the widget itself on the same page (shift up first, then scan free cells).
        // 3. Widget'ın kendisini aynı sayfada taşı (önce yukarı kaydır, sonra boş hücre tara).
        val shiftedUpY = (rows - targetSpanY).coerceAtLeast(0)
        val clampedX = originCell.x.coerceIn(0, (columns - targetSpanX).coerceAtLeast(0))
        val candidates = buildList {
            if (shiftedUpY != originCell.y || clampedX != originCell.x) {
                add(HomeCell(originCell.page, clampedX, shiftedUpY))
            }
            for (y in 0..(rows - targetSpanY)) {
                for (x in 0..(columns - targetSpanX)) {
                    val cell = HomeCell(originCell.page, x, y)
                    if (cell != originCell) add(cell)
                }
            }
        }
        for (candidate in candidates) {
            val res = HomeGridReflow.compute(
                occupants = occupants,
                columns = columns,
                rows = rows,
                draggedId = widgetId,
                originCell = originCell,
                draggedSpanX = targetSpanX,
                draggedSpanY = targetSpanY,
                targetCell = candidate,
                allowDock = false,
            )
            if (res.fits) {
                return WidgetResizePlan(true, candidate, targetSpanX, targetSpanY, res.moves)
            }
        }

        return WidgetResizePlan(false, originCell, targetSpanX, targetSpanY)
    }

    private fun tryRelocateCollidingNeighbors(
        occupants: List<GridOccupant>,
        columns: Int,
        rows: Int,
        widgetId: Long,
        widgetCell: HomeCell,
        spanX: Int,
        spanY: Int,
    ): Map<Long, HomeCell>? {
        val pageOthers = occupants.filter { it.cell.page == widgetCell.page && it.id != widgetId }
        val widgetCells = HashSet<Pair<Int, Int>>(spanX * spanY)
        for (dx in 0 until spanX) {
            for (dy in 0 until spanY) {
                widgetCells += (widgetCell.x + dx) to (widgetCell.y + dy)
            }
        }

        val colliding = ArrayList<GridOccupant>()
        val staticOthers = ArrayList<GridOccupant>()
        for (occ in pageOthers) {
            var hits = false
            val osx = occ.spanX.coerceAtLeast(1)
            val osy = occ.spanY.coerceAtLeast(1)
            for (dx in 0 until osx) {
                for (dy in 0 until osy) {
                    if ((occ.cell.x + dx) to (occ.cell.y + dy) in widgetCells) {
                        hits = true
                    }
                }
            }
            if (hits) colliding += occ else staticOthers += occ
        }
        if (colliding.isEmpty()) return emptyMap()

        val occupied = BooleanArray(columns * rows)
        for ((x, y) in widgetCells) {
            occupied[y * columns + x] = true
        }
        for (occ in staticOthers) {
            markOccupied(occupied, columns, rows, occ.cell.x, occ.cell.y, occ.spanX.coerceAtLeast(1), occ.spanY.coerceAtLeast(1))
        }

        // Place larger colliding items first so 2×2 widgets/folders claim room before 1×1 icons.
        // Önce büyük çakışan öğeleri yerleştir ki 2×2 widget/klasörler 1×1 simgelerden önce yer bulsun.
        val ordered = colliding.sortedByDescending { it.spanX * it.spanY }
        val moves = LinkedHashMap<Long, HomeCell>(ordered.size)
        for (occ in ordered) {
            val osx = occ.spanX.coerceAtLeast(1)
            val osy = occ.spanY.coerceAtLeast(1)
            val best = findNearestFreeRect(
                occupied = occupied,
                columns = columns,
                rows = rows,
                spanX = osx,
                spanY = osy,
                preferX = occ.cell.x,
                preferY = occ.cell.y,
            ) ?: return null
            markOccupied(occupied, columns, rows, best.first, best.second, osx, osy)
            moves[occ.id] = HomeCell(widgetCell.page, best.first, best.second)
        }
        return moves
    }

    private fun markOccupied(
        occupied: BooleanArray,
        columns: Int,
        rows: Int,
        x: Int,
        y: Int,
        spanX: Int,
        spanY: Int,
    ) {
        for (dx in 0 until spanX) {
            for (dy in 0 until spanY) {
                val cx = x + dx
                val cy = y + dy
                if (cx in 0 until columns && cy in 0 until rows) {
                    occupied[cy * columns + cx] = true
                }
            }
        }
    }

    private fun findNearestFreeRect(
        occupied: BooleanArray,
        columns: Int,
        rows: Int,
        spanX: Int,
        spanY: Int,
        preferX: Int,
        preferY: Int,
    ): Pair<Int, Int>? {
        if (spanX > columns || spanY > rows) return null
        var best: Pair<Int, Int>? = null
        var bestDist = Int.MAX_VALUE
        for (y in 0..(rows - spanY)) {
            for (x in 0..(columns - spanX)) {
                var free = true
                for (dx in 0 until spanX) {
                    for (dy in 0 until spanY) {
                        if (occupied[(y + dy) * columns + (x + dx)]) {
                            free = false
                            break
                        }
                    }
                    if (!free) break
                }
                if (free) {
                    val dist = abs(x - preferX) + abs(y - preferY)
                    if (dist < bestDist) {
                        bestDist = dist
                        best = x to y
                    }
                }
            }
        }
        return best
    }
}

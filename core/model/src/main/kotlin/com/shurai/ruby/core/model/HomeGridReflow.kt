// Pure Kotlin grid & dock reflow algorithm for drag-and-drop preview and atomic drop commits.
// Why in core:model: shared by both feature:home (live drag preview) and core:data (Room commit),
// and directly unit-testable without Android dependencies.
//
// Sürükle-bırak önizlemesi ve atomik bırakma kaydı için saf Kotlin ızgara ve dock yer değiştirme mantığı.
// Neden core:model'da: hem feature:home (canlı önizleme) hem core:data (Room kaydı) paylaşır;
// Android bağımlılığı olmadan doğrudan birim test edilebilir.
package com.shurai.ruby.core.model

/**
 * Lightweight descriptor of an item occupying cells on a home page or dock.
 * Bir ana ekran sayfasında veya dock'ta hücre kaplayan öğenin hafif tanımı.
 */
data class GridOccupant(
    val id: Long,
    val cell: HomeCell,
    val spanX: Int = 1,
    val spanY: Int = 1,
    /** Fixed obstacles (widgets and 2×2 folders) never auto-shift during 1×1 reflow. */
    val isFixedObstacle: Boolean = false,
)

/**
 * Result of testing a drop at a target cell: [fits] indicates whether the item fits cleanly,
 * and [moves] maps every displaced item's id to its new cell.
 *
 * Hedef hücreye bırakma denemesinin sonucu: [fits] öğenin sığıp sığmadığını,
 * [moves] ise kayan her öğenin kimliğinden yeni hücresine eşlemeyi verir.
 */
data class GridReflowResult(
    val fits: Boolean,
    val moves: Map<Long, HomeCell> = emptyMap(),
)

object HomeGridReflow {

    /**
     * Computes reflow displacements when dragging an item of size [draggedSpanX]×[draggedSpanY]
     * (optional [draggedId] and [originCell]) onto [targetCell].
     *
     * Rules:
     * - Grid bounds are strictly enforced; out-of-bounds returns `fits = false`.
     * - Widgets and multi-cell folders are fixed obstacles: overlapping any returns `fits = false`.
     * - 1×1 items on the same page shift in reading order toward the vacated direction (toward
     *   [originCell] when dragging on the same page, otherwise toward the nearest free slot).
     * - Dock accepts only 1×1 items ([allowDock] = true, apps only); if full and dragging from a
     *   grid page, swaps the displaced dock item into [originCell].
     *
     * [draggedSpanX]×[draggedSpanY] boyutundaki bir öğe [targetCell]'e taşındığında yer değiştirmeleri hesaplar.
     * Kurallar:
     * - Izgara dışı koordinatlar `fits = false` döner.
     * - Widget'lar ve çok hücreli klasörler sabit engeldir; çakışma `fits = false` döner.
     * - 1×1 öğeler okuma sırasında boşalan yöne kayar (aynı sayfada [originCell] yönüne,
     *   farklı sayfadan geliyorsa en yakın boş hücreye).
     * - Dock yalnızca 1×1 uygulama alır; doluysa ve ızgaradan geliyorsa yer değiştiren dock öğesi
     *   [originCell]'e alınır.
     */
    fun compute(
        occupants: List<GridOccupant>,
        columns: Int,
        rows: Int,
        draggedId: Long?,
        originCell: HomeCell?,
        draggedSpanX: Int,
        draggedSpanY: Int,
        targetCell: HomeCell,
        allowDock: Boolean = draggedSpanX == 1 && draggedSpanY == 1,
    ): GridReflowResult {
        if (targetCell.isDock) {
            return computeDockReflow(
                occupants = occupants,
                draggedId = draggedId,
                originCell = originCell,
                draggedSpanX = draggedSpanX,
                draggedSpanY = draggedSpanY,
                targetCell = targetCell,
                allowDock = allowDock,
            )
        }
        return computePageReflow(
            occupants = occupants,
            columns = columns,
            rows = rows,
            draggedId = draggedId,
            originCell = originCell,
            draggedSpanX = draggedSpanX,
            draggedSpanY = draggedSpanY,
            targetCell = targetCell,
        )
    }

    private fun computeDockReflow(
        occupants: List<GridOccupant>,
        draggedId: Long?,
        originCell: HomeCell?,
        draggedSpanX: Int,
        draggedSpanY: Int,
        targetCell: HomeCell,
        allowDock: Boolean,
    ): GridReflowResult {
        if (!allowDock || draggedSpanX != 1 || draggedSpanY != 1) {
            return GridReflowResult(fits = false)
        }
        if (targetCell.x !in 0 until HomeGrid.DOCK_SIZE) {
            return GridReflowResult(fits = false)
        }
        val dockOthers = occupants.filter { it.cell.isDock && it.id != draggedId }
        val bySlot = arrayOfNulls<GridOccupant>(HomeGrid.DOCK_SIZE)
        for (occ in dockOthers) {
            if (occ.cell.x in 0 until HomeGrid.DOCK_SIZE) {
                bySlot[occ.cell.x] = occ
            }
        }
        val occupantAtTarget = bySlot[targetCell.x]
        if (occupantAtTarget == null) {
            return GridReflowResult(fits = true)
        }

        // If at least one dock slot is free, shift items from targetCell.x toward that free slot.
        // Dock'ta en az bir boş yuva varsa öğeleri targetCell.x'ten boş yuvaya doğru kaydır.
        val hasFreeSlot = bySlot.any { it == null }
        if (hasFreeSlot) {
            val preferLeft = originCell != null && originCell.isDock && originCell.x < targetCell.x
            val moves = shiftDockLine(bySlot, targetCell.x, preferLeft = preferLeft)
                ?: shiftDockLine(bySlot, targetCell.x, preferLeft = !preferLeft)
                ?: return GridReflowResult(fits = false)
            return GridReflowResult(fits = true, moves = moves)
        }

        // Dock is full (all DOCK_SIZE slots occupied by other apps): swap with originCell if it came from a page.
        // Dock tamamen dolu: ızgara sayfasından geliyorsa hedef dock öğesini originCell ile yer değiştir.
        if (originCell != null && !originCell.isDock) {
            return GridReflowResult(
                fits = true,
                moves = mapOf(occupantAtTarget.id to originCell),
            )
        }
        return GridReflowResult(fits = false)
    }

    private fun shiftDockLine(
        bySlot: Array<GridOccupant?>,
        startX: Int,
        preferLeft: Boolean,
    ): Map<Long, HomeCell>? {
        val step = if (preferLeft) -1 else 1
        var cursor = startX
        val chain = ArrayList<Pair<GridOccupant, Int>>()
        while (cursor in bySlot.indices) {
            val occ = bySlot[cursor]
            if (occ == null) {
                val moves = LinkedHashMap<Long, HomeCell>(chain.size)
                for ((item, slotX) in chain) {
                    moves[item.id] = HomeCell(HomeCell.DOCK_PAGE, slotX + step, 0)
                }
                return moves
            }
            chain += occ to cursor
            cursor += step
        }
        return null
    }

    private fun computePageReflow(
        occupants: List<GridOccupant>,
        columns: Int,
        rows: Int,
        draggedId: Long?,
        originCell: HomeCell?,
        draggedSpanX: Int,
        draggedSpanY: Int,
        targetCell: HomeCell,
    ): GridReflowResult {
        if (columns <= 0 || rows <= 0) return GridReflowResult(fits = false)
        if (targetCell.page < 0) return GridReflowResult(fits = false)
        if (targetCell.x < 0 || targetCell.y < 0) return GridReflowResult(fits = false)
        if (targetCell.x + draggedSpanX > columns || targetCell.y + draggedSpanY > rows) {
            return GridReflowResult(fits = false)
        }

        val totalCells = columns * rows
        val pageOthers = occupants.filter { it.cell.page == targetCell.page && it.id != draggedId }

        val blocked = BooleanArray(totalCells)
        val movableByIndex = arrayOfNulls<GridOccupant>(totalCells)

        for (occ in pageOthers) {
            val sx = occ.spanX.coerceAtLeast(1)
            val sy = occ.spanY.coerceAtLeast(1)
            val isObstacle = occ.isFixedObstacle || sx > 1 || sy > 1
            for (dy in 0 until sy) {
                for (dx in 0 until sx) {
                    val cx = occ.cell.x + dx
                    val cy = occ.cell.y + dy
                    if (cx in 0 until columns && cy in 0 until rows) {
                        val idx = cy * columns + cx
                        if (isObstacle) {
                            blocked[idx] = true
                        } else {
                            movableByIndex[idx] = occ
                        }
                    }
                }
            }
        }

        // Check every cell in the dragged item's target rectangle.
        // Sürüklenen öğenin hedef dikdörtgenindeki her hücreyi denetle.
        val targetIndices = ArrayList<Int>(draggedSpanX * draggedSpanY)
        for (dy in 0 until draggedSpanY) {
            for (dx in 0 until draggedSpanX) {
                val idx = (targetCell.y + dy) * columns + (targetCell.x + dx)
                if (blocked[idx]) return GridReflowResult(fits = false)
                targetIndices += idx
            }
        }

        val colliding = targetIndices.mapNotNull { movableByIndex[it] }.distinctBy { it.id }
        if (colliding.isEmpty()) {
            return GridReflowResult(fits = true)
        }

        // Single 1×1 item: shift along reading order toward the vacated side (skipping fixed obstacles).
        // 1×1 öğe: sabit engelleri atlayarak okuma sırasında boşalan yöne kaydır.
        if (draggedSpanX == 1 && draggedSpanY == 1) {
            val targetIdx = targetIndices[0]
            val samePageOriginIdx = if (originCell != null && originCell.page == targetCell.page) {
                originCell.y * columns + originCell.x
            } else {
                null
            }
            val preferBackward = samePageOriginIdx != null && samePageOriginIdx < targetIdx
            val moves = shiftReadingOrder(
                movableByIndex = movableByIndex,
                blocked = blocked,
                columns = columns,
                page = targetCell.page,
                startIdx = targetIdx,
                backward = preferBackward,
            ) ?: shiftReadingOrder(
                movableByIndex = movableByIndex,
                blocked = blocked,
                columns = columns,
                page = targetCell.page,
                startIdx = targetIdx,
                backward = !preferBackward,
            ) ?: return GridReflowResult(fits = false)
            return GridReflowResult(fits = true, moves = moves)
        }

        // Multi-cell item (widget or 2×2 folder) landing on 1×1 items: relocate each displaced 1×1 item
        // to the nearest free unblocked cell outside the target rectangle.
        // Çok hücreli öğe 1×1 öğelerin üstüne gelirse: yerinden olan her 1×1 öğeyi hedef dikdörtgen
        // dışındaki en yakın boş engelsiz hücreye taşı.
        val targetSet = targetIndices.toHashSet()
        val reserved = BooleanArray(totalCells) { idx ->
            blocked[idx] || idx in targetSet || (movableByIndex[idx] != null && idx !in targetSet)
        }
        val moves = LinkedHashMap<Long, HomeCell>(colliding.size)
        for (item in colliding) {
            val itemIdx = item.cell.y * columns + item.cell.x
            val freeIdx = findNearestFreeIndex(itemIdx, reserved) ?: return GridReflowResult(fits = false)
            reserved[freeIdx] = true
            moves[item.id] = HomeCell(targetCell.page, freeIdx % columns, freeIdx / columns)
        }
        return GridReflowResult(fits = true, moves = moves)
    }

    /**
     * Shifts consecutive movable items starting at [startIdx] one non-blocked reading-order step
     * forward or [backward] until a free cell absorbs the shift. Fixed obstacles are jumped over.
     *
     * [startIdx]'ten başlayarak ardışık taşınabilir öğeleri sabit engelleri atlayıp okuma sırasında
     * bir adım ileri ya da [backward] yönde boş bir hücre bulunana dek kaydırır.
     */
    private fun shiftReadingOrder(
        movableByIndex: Array<GridOccupant?>,
        blocked: BooleanArray,
        columns: Int,
        page: Int,
        startIdx: Int,
        backward: Boolean,
    ): Map<Long, HomeCell>? {
        val openIndices = ArrayList<Int>(blocked.size)
        for (i in blocked.indices) {
            if (!blocked[i]) openIndices += i
        }
        val startPos = openIndices.indexOf(startIdx)
        if (startPos < 0) return null

        val step = if (backward) -1 else 1
        var pos = startPos
        val chain = ArrayList<Pair<GridOccupant, Int>>()
        while (pos in openIndices.indices) {
            val gridIdx = openIndices[pos]
            val occ = movableByIndex[gridIdx]
            if (occ == null) {
                val moves = LinkedHashMap<Long, HomeCell>(chain.size)
                for ((item, chainPos) in chain) {
                    val destIdx = openIndices[chainPos + step]
                    moves[item.id] = HomeCell(page, destIdx % columns, destIdx / columns)
                }
                return moves
            }
            chain += occ to pos
            pos += step
        }
        return null
    }

    private fun findNearestFreeIndex(fromIdx: Int, reserved: BooleanArray): Int? {
        for (dist in 1 until reserved.size) {
            val forward = fromIdx + dist
            if (forward < reserved.size && !reserved[forward]) return forward
            val backward = fromIdx - dist
            if (backward >= 0 && !reserved[backward]) return backward
        }
        return null
    }
}

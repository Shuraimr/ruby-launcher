// Pure one-time migration planner that converts the legacy fixed "At a glance" header into a
// 4×1 GLANCE widget on row 0 of page 0, reflowing colliding items so nothing is lost.
//
// Eski sabit "Bir bakışta" başlığını sayfa 0'ın ilk satırına 4×1 GLANCE widget'ı olarak taşıyan
// saf tek seferlik geçiş planlayıcısı; çakışan öğeleri kaybetmeden yeniden yerleştirir.
package com.shurai.ruby.core.model

/**
 * Planned atomic migration action for placing the 4×1 GLANCE widget on page 0.
 * Sayfa 0'a 4×1 GLANCE widget'ı eklemek için planlanan atomik taşıma sonucu.
 */
data class GlanceMigrationPlan(
    val shouldAdd: Boolean,
    val targetCell: HomeCell = HomeCell(page = 0, x = 0, y = 0),
    val spanX: Int = WidgetKind.GLANCE.spanX,
    val spanY: Int = WidgetKind.GLANCE.spanY,
    /** Relocated existing items (on page 0 or overflowed to later pages when page 0 is full). / Kaydırılan mevcut öğeler. */
    val moves: Map<Long, HomeCell> = emptyMap(),
)

object GlanceMigration {
    /**
     * Plans the one-time H1 migration from fixed at-a-glance header to [WidgetKind.GLANCE].
     * - Runs at most once: returns [GlanceMigrationPlan.shouldAdd] = false when [alreadyMigrated],
     *   [!glanceEnabled], or page 0 already contains a GLANCE widget ([hasExistingGlanceOnPage0]).
     * - Places GLANCE at `(page = 0, x = 0, y = 0)` with span `min(4, columns) × 1`.
     * - When row 0 is occupied, first attempts same-page reflow via [WidgetResizeMath.computeResizePlan].
     * - If page 0 is completely packed (e.g. 4×2 + 2×2 + 4 apps on a 4×5 grid), shifts page-0 items
     *   down by 1 row and moves any item pushed past the bottom row into the first free rectangle on
     *   page 1+ so no user item is ever deleted.
     *
     * Sabit "Bir bakışta" başlığından [WidgetKind.GLANCE] widget'ına tek seferlik H1 geçişini planlar.
     * Yer yoksa önce aynı sayfada reflow dener; sayfa 0 tamamen doluysa öğeleri bir satır kaydırıp
     * taşanları sonraki sayfadaki ilk boş alana taşır, hiçbir öğe silinmez.
     */
    fun plan(
        occupants: List<GridOccupant>,
        columns: Int,
        rows: Int,
        glanceEnabled: Boolean,
        alreadyMigrated: Boolean,
        hasExistingGlanceOnPage0: Boolean = false,
    ): GlanceMigrationPlan {
        if (alreadyMigrated || !glanceEnabled || hasExistingGlanceOnPage0) {
            return GlanceMigrationPlan(shouldAdd = false)
        }
        if (columns <= 0 || rows <= 0) {
            return GlanceMigrationPlan(shouldAdd = false)
        }

        val spanX = WidgetKind.GLANCE.spanX.coerceAtMost(columns)
        val spanY = WidgetKind.GLANCE.spanY.coerceAtMost(rows)
        val targetCell = HomeCell(page = 0, x = 0, y = 0)

        // 1. Try existing same-page reflow solver (handles empty row 0, 1×1 icons, and multi-cell neighbors).
        // 1. Var olan aynı sayfa reflow çözücüsünü dene (boş satır 0, 1×1 simgeler ve çok hücreli komşular).
        val samePage = WidgetResizeMath.computeResizePlan(
            occupants = occupants,
            columns = columns,
            rows = rows,
            widgetId = MIGRATION_VIRTUAL_ID,
            originCell = targetCell,
            targetSpanX = spanX,
            targetSpanY = spanY,
            allowRelocateOrigin = false,
        )
        if (samePage.fits) {
            return GlanceMigrationPlan(
                shouldAdd = true,
                targetCell = targetCell,
                spanX = spanX,
                spanY = spanY,
                moves = samePage.reflowMoves,
            )
        }

        // 2. Page 0 is full: shift all page-0 items down by 1 row; anything crossing `rows` overflows to page 1+.
        // 2. Sayfa 0 tamamen dolu: sayfa 0 öğelerini 1 satır aşağı kaydır; alta taşanları sayfa 1+'daki ilk boş yere al.
        val page0Items = occupants
            .filter { it.cell.page == 0 }
            .sortedWith(compareBy<GridOccupant> { it.cell.y }.thenBy { it.cell.x })

        val otherPagesOccupied = HashSet<Triple<Int, Int, Int>>()
        var maxExistingPage = 0
        for (occ in occupants) {
            if (occ.cell.page < 0) continue
            if (occ.cell.page > maxExistingPage) maxExistingPage = occ.cell.page
            if (occ.cell.page > 0) {
                markTriple(otherPagesOccupied, occ.cell.page, occ.cell.x, occ.cell.y, occ.spanX, occ.spanY)
            }
        }

        val moves = LinkedHashMap<Long, HomeCell>(page0Items.size)
        val overflow = ArrayList<GridOccupant>()
        for (occ in page0Items) {
            val newY = occ.cell.y + spanY
            val sy = occ.spanY.coerceAtLeast(1)
            if (newY + sy <= rows) {
                moves[occ.id] = HomeCell(page = 0, x = occ.cell.x, y = newY)
            } else {
                overflow += occ
            }
        }

        // Place larger overflowed items first on pages 1..max+2.
        // Taşan büyük öğeleri önce yerleştir (sayfa 1..).
        for (occ in overflow.sortedByDescending { it.spanX * it.spanY }) {
            val sx = occ.spanX.coerceAtLeast(1).coerceAtMost(columns)
            val sy = occ.spanY.coerceAtLeast(1).coerceAtMost(rows)
            val freeCell = findFreeOnLaterPages(
                occupied = otherPagesOccupied,
                startPage = 1,
                endPage = maxExistingPage + overflow.size + 1,
                columns = columns,
                rows = rows,
                spanX = sx,
                spanY = sy,
            )
            if (freeCell != null) {
                markTriple(otherPagesOccupied, freeCell.page, freeCell.x, freeCell.y, sx, sy)
                moves[occ.id] = freeCell
            }
        }

        return GlanceMigrationPlan(
            shouldAdd = true,
            targetCell = targetCell,
            spanX = spanX,
            spanY = spanY,
            moves = moves,
        )
    }

    private fun markTriple(
        occupied: MutableSet<Triple<Int, Int, Int>>,
        page: Int,
        x: Int,
        y: Int,
        spanX: Int,
        spanY: Int,
    ) {
        val sx = spanX.coerceAtLeast(1)
        val sy = spanY.coerceAtLeast(1)
        for (dx in 0 until sx) {
            for (dy in 0 until sy) {
                occupied += Triple(page, x + dx, y + dy)
            }
        }
    }

    private fun findFreeOnLaterPages(
        occupied: Set<Triple<Int, Int, Int>>,
        startPage: Int,
        endPage: Int,
        columns: Int,
        rows: Int,
        spanX: Int,
        spanY: Int,
    ): HomeCell? {
        for (page in startPage..endPage) {
            for (y in 0..(rows - spanY)) {
                for (x in 0..(columns - spanX)) {
                    var free = true
                    for (dx in 0 until spanX) {
                        for (dy in 0 until spanY) {
                            if (Triple(page, x + dx, y + dy) in occupied) {
                                free = false
                                break
                            }
                        }
                        if (!free) break
                    }
                    if (free) return HomeCell(page, x, y)
                }
            }
        }
        return null
    }

    private const val MIGRATION_VIRTUAL_ID = -99L
}

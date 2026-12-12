// Home screen layout model: items, the cells they sit in, and the whole layout.
// Ana ekran yerleşim modeli: öğeler, durdukları hücreler ve tüm yerleşim.
package com.shurai.ruby.core.model

/** Fixed grid facts shared by data and UI. / Veri ve arayüzün paylaştığı sabit ızgara bilgileri. */
object HomeGrid {
    const val ROWS = 4
    const val DOCK_SIZE = 4
    const val COLUMNS_DEFAULT = 4
}

/** page = DOCK_PAGE means the dock row. / page = DOCK_PAGE dock satırı demektir. */
data class HomeCell(val page: Int, val x: Int, val y: Int) {
    val isDock: Boolean get() = page == DOCK_PAGE

    companion object {
        const val DOCK_PAGE = -1
    }
}

sealed interface HomeItem {
    val id: Long

    data class App(override val id: Long, val key: AppKey) : HomeItem

    data class Folder(override val id: Long, val name: String, val apps: List<AppKey>) : HomeItem
}

data class PlacedItem(val item: HomeItem, val cell: HomeCell)

data class HomeLayout(val items: List<PlacedItem>) {
    val dock: List<PlacedItem> get() = items.filter { it.cell.isDock }

    /** At least one page, even when empty. / Boş olsa bile en az bir sayfa. */
    val pageCount: Int
        get() = (items.filter { !it.cell.isDock }.maxOfOrNull { it.cell.page } ?: 0) + 1

    fun page(index: Int): List<PlacedItem> = items.filter { it.cell.page == index }

    companion object {
        val Empty = HomeLayout(emptyList())
    }
}

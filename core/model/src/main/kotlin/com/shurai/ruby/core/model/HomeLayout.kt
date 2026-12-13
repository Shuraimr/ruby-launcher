// Home screen layout model: items, the cells they sit in, and the whole layout.
// Ana ekran yerleşim modeli: öğeler, durdukları hücreler ve tüm yerleşim.
package com.shurai.ruby.core.model

/** Fixed grid facts shared by data and UI. / Veri ve arayüzün paylaştığı sabit ızgara bilgileri. */
object HomeGrid {
    // 5 rows fit comfortably on standard screens (5×86 dp + 4×12 dp = 478 dp), leaving space for
    // widgets above the two thumb-zone app rows without overlapping the floating dock panel.
    // 5 satır standart ekranlara rahat sığar (5×86 dp + 4×12 dp = 478 dp); alttaki iki başparmak
    // uygulama satırının üstünde widget'lara yer açar ve yüzen dock paneliyle çakışmaz.
    const val ROWS = 5
    // Dock v5 (option A, user choice 2026-12-13): capless row of 5 apps. Old 4-slot layouts stay valid
    // (slots 0..3 keep their apps), slot 4 simply starts empty, so no data migration is needed.
    // Dock v5 (A seçeneği, kullanıcı seçimi 2026-12-13): kapsız 5 uygulamalık satır. Eski 4 yuvalı
    // düzenler geçerli kalır (0..3 yuvaları uygulamalarını korur), 4. yuva boş başlar; veri taşıması gerekmez.
    const val DOCK_SIZE = 5
    const val COLUMNS_DEFAULT = 4
}

/**
 * Built-in RUBY widgets and their fixed grid spans (columns × rows).
 * Yerleşik RUBY widget'ları ve sabit ızgara boyutları (sütun × satır).
 */
enum class WidgetKind(val spanX: Int, val spanY: Int) {
    MUSIC(4, 2),
    MUSIC_COMPACT(4, 1),
    AGENDA(4, 2),
    CLOCK(2, 2),
    BATTERY(2, 2),
    QUICK(4, 1),
    CONTACTS(4, 1),
    ;

    /**
     * Supported (spanX, spanY) sizes for widgets that can be resized; empty means fixed size.
     * Boyutlandırılabilen widget'ların desteklediği (spanX, spanY) boyutları; boşsa sabit boyutludur.
     */
    fun supportedSpans(): List<Pair<Int, Int>> = when (this) {
        MUSIC, MUSIC_COMPACT -> listOf(4 to 1, 4 to 2)
        AGENDA -> listOf(4 to 2, 4 to 3)
        else -> emptyList()
    }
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
    val spanX: Int get() = 1
    val spanY: Int get() = 1

    data class App(override val id: Long, val key: AppKey) : HomeItem

    data class Folder(
        override val id: Long,
        val name: String,
        val apps: List<AppKey>,
        override val spanX: Int = 1,
        override val spanY: Int = 1,
    ) : HomeItem

    data class Widget(
        override val id: Long,
        val kind: WidgetKind,
        override val spanX: Int = kind.spanX,
        override val spanY: Int = kind.spanY,
    ) : HomeItem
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

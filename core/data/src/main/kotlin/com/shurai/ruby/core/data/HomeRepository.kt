// Home layout repository: observes the Room layout, builds/resets the v0.3.0 default layout
// (widgets + category folders), handles atomic drag/reflow/folder operations, and syncs with installed apps.
//
// Ana ekran yerleşim repository'si: Room yerleşimini izler, v0.3.0 varsayılan düzenini
// (widget'lar + kategori klasörleri) kurar/sıfırlar, atomik sürükleme/yer değiştirme/klasör
// işlemlerini yönetir ve kurulu uygulamalarla eşler.
package com.shurai.ruby.core.data

import android.content.Context
import com.shurai.ruby.core.data.db.FolderEntity
import com.shurai.ruby.core.data.db.HomeItemEntity
import com.shurai.ruby.core.data.db.HomeItemEntity.Companion.IN_FOLDER
import com.shurai.ruby.core.data.db.HomeItemEntity.Companion.TYPE_APP
import com.shurai.ruby.core.data.db.HomeItemEntity.Companion.TYPE_FOLDER
import com.shurai.ruby.core.data.db.HomeItemEntity.Companion.TYPE_WIDGET
import com.shurai.ruby.core.data.db.HomeItemMove
import com.shurai.ruby.core.data.db.RubyDatabase
import com.shurai.ruby.core.model.AppCategory
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.GlanceMigration
import com.shurai.ruby.core.model.GridOccupant
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.PlacedItem
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.model.WidgetResizeMath
import org.json.JSONObject
import com.shurai.ruby.core.platform.AppsSnapshot
import com.shurai.ruby.core.platform.AppsSource
import com.shurai.ruby.core.platform.DefaultAppsResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Pure planned folder entry produced by [HomeRepository.buildDefaultLayout]. */
data class DefaultFolderPlan(
    val name: String,
    val cell: HomeCell,
    val spanX: Int,
    val spanY: Int,
    val apps: List<AppKey>,
)

/** Pure planned widget entry produced by [HomeRepository.buildDefaultLayout]. */
data class DefaultWidgetPlan(
    val kind: WidgetKind,
    val cell: HomeCell,
    val spanX: Int = kind.spanX,
    val spanY: Int = kind.spanY,
    val options: Map<String, String> = emptyMap(),
)

/** Pure output of [HomeRepository.buildDefaultLayout], testable without Room or Android context. */
data class DefaultLayoutPlan(
    val apps: List<Pair<AppKey, HomeCell>>,
    val widgets: List<DefaultWidgetPlan>,
    val folders: List<DefaultFolderPlan>,
)

class HomeRepository(
    private val context: Context,
    database: RubyDatabase,
    private val appsSource: AppsSource,
    private val defaultApps: DefaultAppsResolver,
    private val settingsRepository: SettingsRepository,
    scope: CoroutineScope,
) {
    private val dao = database.homeDao()

    // Serialises read-modify-write sequences (find free cell, then insert) so two adds never share a cell.
    // Oku-değiştir-yaz dizilerini sıraya koyar (boş hücre bul, sonra ekle); iki ekleme aynı hücreye düşmez.
    private val mutex = Mutex()

    val layout: Flow<HomeLayout> = combine(dao.observeItems(), dao.observeFolders()) { items, folders ->
        toLayout(items, folders)
    }.flowOn(Dispatchers.Default)

    init {
        scope.launch {
            appsSource.snapshots.collect { snapshot ->
                mutex.withLock {
                    seedIfNeeded(snapshot)
                    migrateGlanceIfNeeded()
                    prune(snapshot)
                }
            }
        }
        scope.launch {
            settingsRepository.settings
                .map { it.gridColumns to it.gridRows }
                .distinctUntilChanged()
                .collect { (columns, rows) ->
                    mutex.withLock { fitToGrid(columns, rows) }
                }
        }
    }

    /** Adds an app to the first free page cell; opens a new page when all are full. */
    suspend fun addToFirstFreeCell(key: AppKey, columns: Int, gridRows: Int = HomeGrid.ROWS): Boolean = mutex.withLock {
        val cell = firstFreeCell(dao.items(), columns, gridRows = gridRows) ?: return@withLock false
        dao.insert(appRow(key, cell))
        true
    }

    /**
     * Places a RUBY widget on [page] using multi-cell collision checking; returns false when no
     * free rectangle of size [kind.spanX]×[kind.spanY] exists on that page.
     *
     * [page] sayfasında çok hücreli çakışma denetimiyle RUBY widget'ı yerleştirir; o sayfada
     * [kind.spanX]×[kind.spanY] boş alan yoksa false döner.
     */
    suspend fun addWidget(kind: WidgetKind, page: Int = 0): Boolean = mutex.withLock {
        val currentSettings = settingsRepository.settings.first()
        val cell = firstFreeCell(
            rows = dao.items(),
            columns = currentSettings.gridColumns,
            gridRows = currentSettings.gridRows,
            spanX = kind.spanX,
            spanY = kind.spanY,
            pageOnly = page,
        ) ?: return@withLock false
        dao.insert(widgetRow(kind, cell))
        true
    }

    /**
     * Resizes an existing widget (e.g. Music 4×2 ↔ 4×1) using its default kind span.
     * Mevcut bir widget'ı (ör. Müzik 4×2 ↔ 4×1) varsayılan türüne göre boyutlandırır.
     */
    suspend fun resizeWidget(itemId: Long, targetKind: WidgetKind): Boolean =
        resizeWidgetSpan(itemId, targetKind, targetKind.spanX, targetKind.spanY)

    /**
     * Resizes a widget to an explicit ([targetSpanX]×[targetSpanY]) span using [WidgetResizeMath]
     * (in-place reflow of displaced neighbors first; optional relocation when [allowRelocateOrigin]).
     *
     * Widget'ı [WidgetResizeMath] ile ([targetSpanX]×[targetSpanY]) boyutuna getirir (önce yerinde
     * komşuları kaydırarak; [allowRelocateOrigin] açıksa gerekirse widget'ı aynı sayfada kaydırır).
     */
    suspend fun resizeWidgetSpan(
        itemId: Long,
        targetKind: WidgetKind,
        targetSpanX: Int,
        targetSpanY: Int,
        allowRelocateOrigin: Boolean = true,
    ): Boolean = mutex.withLock {
        val allRows = dao.items()
        val row = allRows.firstOrNull { it.id == itemId && it.type == TYPE_WIDGET } ?: return@withLock false
        val currentSettings = settingsRepository.settings.first()
        val columns = currentSettings.gridColumns
        val gridRows = currentSettings.gridRows

        val occupants = allRows
            .filter { it.page >= 0 && it.folderId == null }
            .map { r ->
                val sx = r.spanX.coerceAtLeast(1)
                val sy = r.spanY.coerceAtLeast(1)
                GridOccupant(
                    id = r.id,
                    cell = HomeCell(r.page, r.x, r.y),
                    spanX = sx,
                    spanY = sy,
                    isFixedObstacle = r.type == TYPE_WIDGET || sx > 1 || sy > 1,
                )
            }
        val plan = WidgetResizeMath.computeResizePlan(
            occupants = occupants,
            columns = columns,
            rows = gridRows,
            widgetId = itemId,
            originCell = HomeCell(row.page, row.x, row.y),
            targetSpanX = targetSpanX,
            targetSpanY = targetSpanY,
            allowRelocateOrigin = allowRelocateOrigin,
        )
        if (!plan.fits) return@withLock false
        val moves = plan.reflowMoves.map { (id, cell) -> HomeItemMove(id, cell.page, cell.x, cell.y) }
        dao.resizeWidgetWithMoves(
            id = itemId,
            widgetKind = targetKind.name,
            spanX = plan.spanX,
            spanY = plan.spanY,
            x = plan.targetCell.x,
            y = plan.targetCell.y,
            moves = moves,
        )
        true
    }

    /**
     * Persists per-widget customization options (clock style/color/date/24h, battery style, music art bg).
     * Widget başına özelleştirme ayarlarını Room'a kaydeder (saat stili/rengi/tarih/24 saat, pil stili, müzik kapak zemini).
     */
    suspend fun updateWidgetOptions(itemId: Long, options: Map<String, String>) = mutex.withLock {
        dao.updateWidgetOptions(itemId, encodeWidgetOptions(options))
    }

    /** Removes any home item (app, folder or widget). / Herhangi bir ana ekran öğesini kaldırır. */
    suspend fun removeItem(itemId: Long) = remove(itemId)

    /**
     * Removes multiple home items (apps, folders, widgets) using the same removal path as [remove]
     * and compacts any pages left empty afterwards.
     *
     * Birden çok ana ekran öğesini (uygulama, klasör, widget) [remove] ile aynı yoldan kaldırır
     * ve boşalan sayfaları temizler.
     */
    suspend fun removeItems(itemIds: Collection<Long>) = mutex.withLock {
        if (itemIds.isEmpty()) return@withLock
        val idSet = itemIds.toSet()
        val rows = dao.items().filter { it.id in idSet }
        val folderIds = rows.mapNotNull { if (it.type == TYPE_FOLDER) it.folderId else null }.distinct()
        val nonFolderIds = rows.mapNotNull { if (it.type != TYPE_FOLDER) it.id else null }
        for (folderId in folderIds) {
            dao.deleteFolder(folderId)
        }
        if (nonFolderIds.isNotEmpty()) {
            dao.deleteItems(nonFolderIds)
        }
    }

    suspend fun remove(itemId: Long) = mutex.withLock {
        val row = dao.items().firstOrNull { it.id == itemId } ?: return@withLock
        val folderId = row.folderId
        if (row.type == TYPE_FOLDER && folderId != null) {
            dao.deleteFolder(folderId)
        } else {
            dao.deleteItems(listOf(itemId))
        }
    }

    suspend fun move(itemId: Long, cell: HomeCell) = mutex.withLock {
        dao.applyMoves(listOf(HomeItemMove(itemId, cell.page, cell.x, cell.y)))
    }

    /**
     * Atomically commits a dragged item's new cell together with every reflow-displaced neighbor
     * in a single Room @Transaction, then compacts any empty pages (> 0).
     *
     * Sürüklenen öğenin yeni hücresini ve yer değiştiren tüm komşuları tek Room @Transaction içinde
     * yazar, ardından boş kalan sayfaları (> 0) temizler.
     */
    suspend fun moveWithReflow(
        itemId: Long,
        targetCell: HomeCell,
        reflowMoves: Map<Long, HomeCell>,
    ) = mutex.withLock {
        val batch = ArrayList<HomeItemMove>(reflowMoves.size + 1)
        for ((id, cell) in reflowMoves) {
            if (id != itemId) {
                batch += HomeItemMove(id, cell.page, cell.x, cell.y)
            }
        }
        batch += HomeItemMove(itemId, targetCell.page, targetCell.x, targetCell.y)
        dao.applyMoves(batch)
    }

    /**
     * Atomically places an app dragged from the drawer at [targetCell] together with any reflow moves.
     * Çekmeceden sürüklenen uygulamayı [targetCell]'e yer değiştirme hareketleriyle atomik yerleştirir.
     */
    suspend fun addExternalAppAt(
        key: AppKey,
        targetCell: HomeCell,
        reflowMoves: Map<Long, HomeCell>,
    ) = mutex.withLock {
        val batch = reflowMoves.map { (id, cell) -> HomeItemMove(id, cell.page, cell.x, cell.y) }
        dao.insertAppWithMoves(appRow(key, targetCell), batch)
    }

    /** Creates a new folder from two apps in a single @Transaction. / İki uygulamadan tek işlemde klasör oluşturur. */
    suspend fun createFolder(
        targetItemId: Long,
        draggedItemId: Long?,
        draggedApp: AppKey,
        fromFolderTileId: Long? = null,
    ) = mutex.withLock {
        val defaultName = context.getString(R.string.default_folder_name)
        dao.createFolderFromDrop(
            folderName = defaultName,
            targetItemId = targetItemId,
            draggedItemId = draggedItemId,
            draggedApp = draggedApp,
            fromFolderTileId = fromFolderTileId,
        )
    }

    /** Adds a dragged app into an existing folder atomically. / Sürüklenen uygulamayı mevcut klasöre atomik ekler. */
    suspend fun addAppToFolder(
        folderTileId: Long,
        draggedItemId: Long?,
        draggedApp: AppKey,
        fromFolderTileId: Long? = null,
    ) = mutex.withLock {
        dao.addAppToFolder(
            folderTileId = folderTileId,
            draggedItemId = draggedItemId,
            draggedApp = draggedApp,
            fromFolderTileId = fromFolderTileId,
        )
    }

    /** Renames an existing folder; blank input restores the localized default name. */
    suspend fun renameFolder(folderTileId: Long, newName: String) = mutex.withLock {
        val trimmed = newName.trim().ifBlank { context.getString(R.string.default_folder_name) }
        dao.renameFolderByTileId(folderTileId, trimmed)
    }

    /** Toggles a folder between 1×1 icon and 2×2 category box when space allows on the same page. */
    suspend fun resizeFolder(folderTileId: Long, targetSpanX: Int, targetSpanY: Int): Boolean = mutex.withLock {
        val allRows = dao.items()
        val row = allRows.firstOrNull { it.id == folderTileId && it.type == TYPE_FOLDER } ?: return@withLock false
        val currentSettings = settingsRepository.settings.first()
        val columns = currentSettings.gridColumns
        val gridRows = currentSettings.gridRows
        val others = allRows.filterNot { it.id == folderTileId }
        val occupied = occupiedCells(others)
        val sameSpotFits = fitsAt(row.page, row.x, row.y, targetSpanX, targetSpanY, columns, gridRows, occupied)
        val targetCell = if (sameSpotFits) {
            HomeCell(row.page, row.x, row.y)
        } else {
            firstFreeCell(
                rows = others,
                columns = columns,
                gridRows = gridRows,
                spanX = targetSpanX,
                spanY = targetSpanY,
                pageOnly = row.page,
            ) ?: return@withLock false
        }
        dao.updateSpanAndPosition(folderTileId, targetSpanX, targetSpanY, targetCell.x, targetCell.y)
        true
    }

    /**
     * Removes an app from a folder — placing it onto [targetCell] (with optional reflow moves) or
     * removing it from the home screen when [targetCell] is null — and dissolves single-app folders.
     *
     * Bir uygulamayı klasörden çıkarır — [targetCell] verilmişse oraya koyar, null ise ana ekrandan
     * alır — ve tek simge kalan klasörü çözer.
     */
    suspend fun removeAppFromFolder(
        folderTileId: Long,
        appKey: AppKey,
        targetCell: HomeCell?,
        reflowMoves: Map<Long, HomeCell> = emptyMap(),
    ) = mutex.withLock {
        val batch = reflowMoves.map { (id, cell) -> HomeItemMove(id, cell.page, cell.x, cell.y) }
        dao.removeAppFromFolder(folderTileId, appKey, targetCell, batch)
    }

    /**
     * Atomically wipes the current home screen layout and rebuilds the v0.3.0 default layout
     * (widgets on page 0 + 2×2 category folders on pages 1–2). Settings and hidden apps are untouched.
     *
     * Mevcut ana ekran düzenini atomik olarak silip v0.3.0 varsayılan düzenini (sayfa 0 widget'lar +
     * sayfa 1–2 kategori klasörleri) yeniden kurar. Ayarlar ve gizli uygulamalar değişmez.
     */
    suspend fun resetToDefaultLayout() = mutex.withLock {
        val snapshot = appsSource.snapshots.first()
        if (snapshot.apps.isEmpty()) return@withLock
        val currentSettings = settingsRepository.settings.first()
        applyDefaultLayoutLocked(snapshot, currentSettings)
        settingsRepository.markHomeSeeded()
        settingsRepository.markHomeFilledV2()
        settingsRepository.markHomeFilledV3()
        settingsRepository.markGlanceMigratedToWidget()
    }

    /** Returns a consistent snapshot of the current home layout for backup export. / Yedek dışa aktarımı için tutarlı anlık görüntü döner. */
    suspend fun currentLayoutSnapshot(): HomeLayout = mutex.withLock {
        toLayout(dao.items(), dao.folders())
    }

    /**
     * Replaces the entire Room home layout from a backup payload atomically.
     * Yedekten gelen içerikle Room ana ekran yerleşimini atomik olarak değiştirir.
     */
    suspend fun replaceLayoutFromBackup(
        standaloneApps: List<Pair<AppKey, HomeCell>>,
        widgets: List<DefaultWidgetPlan>,
        folders: List<DefaultFolderPlan>,
    ) = mutex.withLock {
        applyPlanLocked(DefaultLayoutPlan(standaloneApps, widgets, folders))
    }

    /**
     * First-run v0.3.0 seeding: runs ONLY when [HOME_FILLED_V3] is unset AND the home screen is
     * completely empty, so existing user installations keep their layout untouched.
     *
     * İlk açılış v0.3.0 doldurma: YALNIZCA [HOME_FILLED_V3] yokken VE ana ekran tamamen boşsa
     * çalışır; mevcut kurulumların düzenine dokunmaz.
     */
    private suspend fun seedIfNeeded(snapshot: AppsSnapshot) {
        if (snapshot.apps.isEmpty()) return
        if (settingsRepository.isHomeFilledV3()) return
        if (dao.count() == 0) {
            val currentSettings = settingsRepository.settings.first()
            applyDefaultLayoutLocked(snapshot, currentSettings)
        }
        settingsRepository.markHomeSeeded()
        settingsRepository.markHomeFilledV2()
        settingsRepository.markHomeFilledV3()
    }

    /**
     * One-time H1 migration: if the legacy "At a glance" preference was enabled on an existing
     * layout, adds a 4×1 GLANCE widget to row 0 of page 0 and reflows colliding items.
     *
     * Tek seferlik H1 taşıması: mevcut kullanıcıda eski "Bir bakışta" ayarı açıksa ilk sayfanın
     * en üst satırına 4×1 GLANCE widget'ı ekler ve çakışan öğeleri yeniden yerleştirir.
     */
    private suspend fun migrateGlanceIfNeeded() {
        if (settingsRepository.isGlanceMigratedToWidget()) return
        val allRows = dao.items()
        if (allRows.isEmpty()) return
        val currentSettings = settingsRepository.settings.first()
        val hasGlanceOnPage0 = allRows.any {
            it.type == TYPE_WIDGET && it.page == 0 && it.widgetKind == WidgetKind.GLANCE.name
        }
        val occupants = allRows
            .filter { it.page >= 0 && it.folderId == null }
            .map { r ->
                val sx = r.spanX.coerceAtLeast(1)
                val sy = r.spanY.coerceAtLeast(1)
                GridOccupant(
                    id = r.id,
                    cell = HomeCell(r.page, r.x, r.y),
                    spanX = sx,
                    spanY = sy,
                    isFixedObstacle = r.type == TYPE_WIDGET || sx > 1 || sy > 1,
                )
            }
        val plan = GlanceMigration.plan(
            occupants = occupants,
            columns = currentSettings.gridColumns,
            rows = currentSettings.gridRows,
            glanceEnabled = currentSettings.glanceEnabled,
            alreadyMigrated = false,
            hasExistingGlanceOnPage0 = hasGlanceOnPage0,
        )
        if (plan.shouldAdd) {
            val moves = plan.moves.map { (id, cell) -> HomeItemMove(id, cell.page, cell.x, cell.y) }
            dao.insertWidgetWithMoves(
                newItem = widgetRow(
                    kind = WidgetKind.GLANCE,
                    cell = plan.targetCell,
                    spanX = plan.spanX,
                    spanY = plan.spanY,
                ),
                moves = moves,
            )
        }
        settingsRepository.markGlanceMigratedToWidget()
    }

    private suspend fun applyDefaultLayoutLocked(snapshot: AppsSnapshot, settings: Settings) {
        val dockPkgs = defaultApps.dockPackages()
        val homePkgs = defaultApps.homePackages()
        val plan = buildDefaultLayout(
            snapshot = snapshot,
            columns = settings.gridColumns,
            rows = settings.gridRows,
            dockPackages = dockPkgs,
            homePackages = homePkgs,
            hiddenAppIds = settings.hiddenApps,
            categoryNames = localizedCategoryNames(),
        )
        applyPlanLocked(plan)
    }

    private suspend fun applyPlanLocked(plan: DefaultLayoutPlan) {
        val standaloneEntities = ArrayList<HomeItemEntity>(plan.apps.size + plan.widgets.size)
        for ((key, cell) in plan.apps) {
            standaloneEntities += appRow(key, cell)
        }
        for (w in plan.widgets) {
            standaloneEntities += widgetRow(w.kind, w.cell, w.spanX, w.spanY, w.options)
        }
        val folderPayloads = plan.folders.map { folder ->
            val folderTile = HomeItemEntity(
                page = folder.cell.page,
                x = folder.cell.x,
                y = folder.cell.y,
                type = TYPE_FOLDER,
                packageName = null,
                className = null,
                userSerial = null,
                folderId = null,
                position = 0,
                spanX = folder.spanX.coerceAtLeast(1),
                spanY = folder.spanY.coerceAtLeast(1),
            )
            val memberEntities = folder.apps.mapIndexed { idx, key ->
                HomeItemEntity(
                    page = IN_FOLDER,
                    x = 0,
                    y = 0,
                    type = TYPE_APP,
                    packageName = key.packageName,
                    className = key.className,
                    userSerial = key.userSerial,
                    folderId = null,
                    position = idx,
                )
            }
            folder.name to (folderTile to memberEntities)
        }
        dao.replaceLayout(standaloneEntities, folderPayloads)
    }

    private fun localizedCategoryNames(): Map<AppCategory, String> = mapOf(
        AppCategory.SOCIAL to context.getString(R.string.category_social),
        AppCategory.PRODUCTIVITY to context.getString(R.string.category_productivity),
        AppCategory.PHOTO_VIDEO to context.getString(R.string.category_photo_video),
        AppCategory.ENTERTAINMENT to context.getString(R.string.category_entertainment),
        AppCategory.MAPS_TRAVEL to context.getString(R.string.category_maps_travel),
        AppCategory.NEWS to context.getString(R.string.category_news),
        AppCategory.TOOLS to context.getString(R.string.category_tools),
    )

    /**
     * Deletes items of uninstalled apps. Only profiles that are unlocked and running are checked,
     * otherwise pausing the work profile would wipe its icons.
     *
     * Kaldırılan uygulamaların öğelerini siler. Yalnızca kilidi açık ve çalışan profillere bakılır;
     * yoksa iş profilini duraklatmak simgelerini silerdi.
     */
    private suspend fun prune(snapshot: AppsSnapshot) {
        val installed = snapshot.apps.mapTo(HashSet()) { it.key }
        val dead = dao.items().filter { row ->
            val key = row.toKey()
            row.type == TYPE_APP && key != null && key.userSerial in snapshot.availableUsers && key !in installed
        }
        dao.deleteItems(dead.map { it.id })
    }

    /** After shrinking columns or rows, moves items (including multi-cell widgets & folders) from lost cells to free cells. */
    private suspend fun fitToGrid(columns: Int, gridRows: Int) {
        val rows = dao.items()
        val outside = rows.filter {
            it.page >= 0 && (
                (it.x + it.spanX.coerceAtLeast(1)) > columns ||
                    (it.y + it.spanY.coerceAtLeast(1)) > gridRows
                )
        }
        if (outside.isEmpty()) return
        val remaining = rows.filterNot { row -> outside.any { it.id == row.id } }.toMutableList()
        for (row in outside) {
            val sx = row.spanX.coerceAtLeast(1)
            val sy = row.spanY.coerceAtLeast(1)
            if (sx > columns || sy > gridRows) continue
            val cell = firstFreeCell(remaining, columns, gridRows = gridRows, spanX = sx, spanY = sy) ?: continue
            dao.move(row.id, cell.page, cell.x, cell.y)
            remaining += row.copy(page = cell.page, x = cell.x, y = cell.y)
        }
    }

    private fun firstFreeCell(
        rows: List<HomeItemEntity>,
        columns: Int,
        gridRows: Int = HomeGrid.ROWS,
        spanX: Int = 1,
        spanY: Int = 1,
        pageOnly: Int? = null,
    ): HomeCell? {
        if (spanX > columns || spanY > gridRows) return null
        val occupied = occupiedCells(rows)
        val pages = if (pageOnly != null) {
            pageOnly..pageOnly
        } else {
            val lastPage = occupied.maxOfOrNull { it.first } ?: -1
            0..(lastPage + 1)
        }
        for (page in pages) {
            for (y in 0..(gridRows - spanY)) {
                for (x in 0..(columns - spanX)) {
                    if (fitsAt(page, x, y, spanX, spanY, columns, gridRows, occupied)) {
                        return HomeCell(page, x, y)
                    }
                }
            }
        }
        return null
    }

    private fun occupiedCells(rows: List<HomeItemEntity>): Set<Triple<Int, Int, Int>> {
        val occupied = HashSet<Triple<Int, Int, Int>>()
        for (row in rows) {
            if (row.page < 0) continue
            val sx = row.spanX.coerceAtLeast(1)
            val sy = row.spanY.coerceAtLeast(1)
            for (dx in 0 until sx) {
                for (dy in 0 until sy) {
                    occupied += Triple(row.page, row.x + dx, row.y + dy)
                }
            }
        }
        return occupied
    }

    private fun fitsAt(
        page: Int,
        x: Int,
        y: Int,
        spanX: Int,
        spanY: Int,
        columns: Int,
        gridRows: Int,
        occupied: Set<Triple<Int, Int, Int>>,
    ): Boolean {
        if (x < 0 || y < 0 || x + spanX > columns || y + spanY > gridRows) return false
        for (dx in 0 until spanX) {
            for (dy in 0 until spanY) {
                if (Triple(page, x + dx, y + dy) in occupied) return false
            }
        }
        return true
    }

    private fun toLayout(items: List<HomeItemEntity>, folders: List<FolderEntity>): HomeLayout {
        val folderNames = folders.associate { it.id to it.name }
        val folderApps = items
            .filter { it.type == TYPE_APP && it.folderId != null }
            .groupBy { it.folderId }
        val placed = items.mapNotNull { row ->
            val cell = HomeCell(row.page, row.x, row.y)
            when {
                row.type == TYPE_FOLDER -> {
                    val folderId = row.folderId ?: return@mapNotNull null
                    val apps = folderApps[folderId].orEmpty().sortedBy { it.position }.mapNotNull { it.toKey() }
                    PlacedItem(
                        HomeItem.Folder(
                            id = row.id,
                            name = folderNames[folderId].orEmpty(),
                            apps = apps,
                            spanX = row.spanX.coerceAtLeast(1),
                            spanY = row.spanY.coerceAtLeast(1),
                        ),
                        cell,
                    )
                }

                row.type == TYPE_APP && row.folderId == null ->
                    row.toKey()?.let { key -> PlacedItem(HomeItem.App(row.id, key), cell) }

                row.type == TYPE_WIDGET -> {
                    val kind = row.widgetKind?.let { name -> WidgetKind.entries.firstOrNull { it.name == name } }
                        ?: return@mapNotNull null
                    val sx = row.spanX.coerceAtLeast(1)
                    val sy = row.spanY.coerceAtLeast(1)
                    PlacedItem(HomeItem.Widget(row.id, kind, sx, sy, decodeWidgetOptions(row.widgetOptions)), cell)
                }

                else -> null
            }
        }
        return HomeLayout(placed)
    }

    private fun HomeItemEntity.toKey(): AppKey? {
        val pkg = packageName ?: return null
        val cls = className ?: return null
        val serial = userSerial ?: return null
        return AppKey(pkg, cls, serial)
    }

    private fun appRow(key: AppKey, cell: HomeCell) = HomeItemEntity(
        page = cell.page,
        x = cell.x,
        y = cell.y,
        type = TYPE_APP,
        packageName = key.packageName,
        className = key.className,
        userSerial = key.userSerial,
        folderId = null,
        position = 0,
    )

    private fun widgetRow(
        kind: WidgetKind,
        cell: HomeCell,
        spanX: Int = kind.spanX,
        spanY: Int = kind.spanY,
        options: Map<String, String> = emptyMap(),
    ) = HomeItemEntity(
        page = cell.page,
        x = cell.x,
        y = cell.y,
        type = TYPE_WIDGET,
        packageName = null,
        className = null,
        userSerial = null,
        folderId = null,
        position = 0,
        widgetKind = kind.name,
        spanX = spanX.coerceAtLeast(1),
        spanY = spanY.coerceAtLeast(1),
        widgetOptions = encodeWidgetOptions(options),
    )

    private fun encodeWidgetOptions(options: Map<String, String>): String? {
        if (options.isEmpty()) return null
        val obj = JSONObject()
        for ((k, v) in options) {
            if (k.isNotBlank()) obj.put(k, v)
        }
        return if (obj.length() == 0) null else obj.toString()
    }

    private fun decodeWidgetOptions(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            val result = LinkedHashMap<String, String>(obj.length())
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                if (!obj.isNull(key)) {
                    result[key] = obj.optString(key)
                }
            }
            result
        }.getOrDefault(emptyMap())
    }

    companion object {
        // Documented here for readers: in-folder rows use page = IN_FOLDER.
        // Okuyucu için: klasör içi satırlarda page = IN_FOLDER.
        @Suppress("unused")
        private const val FOLDER_PAGE = IN_FOLDER

        val CATEGORY_ORDER: List<AppCategory> = listOf(
            AppCategory.SOCIAL,
            AppCategory.PRODUCTIVITY,
            AppCategory.PHOTO_VIDEO,
            AppCategory.ENTERTAINMENT,
            AppCategory.MAPS_TRAVEL,
            AppCategory.NEWS,
            AppCategory.TOOLS,
        )

        val DEFAULT_CATEGORY_NAMES_TR: Map<AppCategory, String> = mapOf(
            AppCategory.SOCIAL to "Sosyal",
            AppCategory.PRODUCTIVITY to "Üretkenlik",
            AppCategory.PHOTO_VIDEO to "Fotoğraf ve video",
            AppCategory.ENTERTAINMENT to "Eğlence",
            AppCategory.MAPS_TRAVEL to "Haritalar ve seyahat",
            AppCategory.NEWS to "Haberler",
            AppCategory.TOOLS to "Araçlar",
        )

        /**
         * Pure default-layout builder (v0.3.0):
         * - Dock: up to [HomeGrid.DOCK_SIZE] apps from [dockPackages].
         * - Page 0: Music 4×2 (rows 0–1), Clock 2×2 + Battery 2×2 (rows 2–3), thumb-zone apps in
         *   any remaining rows (in [homePackages] order). Widgets that don't fit [columns]×[rows] are omitted.
         * - Pages 1+: remaining non-hidden apps grouped into 2×2 category folders (up to 4 boxes per page;
         *   extra bottom rows stay empty). Categories with fewer than 2 apps merge into Tools.
         *
         * Saf varsayılan düzen kurucu (v0.3.0):
         * - Dock: [dockPackages] listesinden en çok [HomeGrid.DOCK_SIZE] uygulama.
         * - Sayfa 0: Müzik 4×2 (satır 0–1), Saat 2×2 + Pil 2×2 (satır 2–3), kalan satır(lar)a
         *   [homePackages] sırasıyla başparmak uygulamaları. [columns]×[rows] içine sığmayan widget eklenmez.
         * - Sayfa 1+: gizli ve dock/sayfa 0 dışı kalan uygulamalar 2×2 kategori klasörlerine ayrılır
         *   (sayfa başına en çok 4 kutu; alttaki artık satır boş kalır). 2'den az uygulaması olan kategori
         *   Araçlar'a katılır.
         */
        fun buildDefaultLayout(
            snapshot: AppsSnapshot,
            columns: Int,
            rows: Int,
            dockPackages: List<String> = emptyList(),
            homePackages: List<String> = emptyList(),
            hiddenAppIds: Set<String> = emptySet(),
            categoryNames: Map<AppCategory, String> = DEFAULT_CATEGORY_NAMES_TR,
        ): DefaultLayoutPlan {
            val visibleApps = snapshot.apps.filterNot { it.key.id in hiddenAppIds }
            if (visibleApps.isEmpty()) {
                return DefaultLayoutPlan(emptyList(), emptyList(), emptyList())
            }
            val mainApps = visibleApps.filter { it.key.userSerial == snapshot.mainUserSerial }
            fun keysFor(packages: List<String>): List<AppKey> = packages
                .mapNotNull { pkg -> mainApps.firstOrNull { it.key.packageName == pkg }?.key }
                .distinct()

            val placedApps = ArrayList<Pair<AppKey, HomeCell>>()
            val placedWidgets = ArrayList<DefaultWidgetPlan>()
            val takenKeys = HashSet<AppKey>()

            // 1. Dock / Dock
            val dockKeys = keysFor(dockPackages).take(HomeGrid.DOCK_SIZE)
            dockKeys.forEachIndexed { i, key ->
                placedApps += key to HomeCell(HomeCell.DOCK_PAGE, i, 0)
                takenKeys += key
            }

            // 2. Page 0 widgets (skip any that do not fit columns × rows).
            // 2. Sayfa 0 widget'ları (columns × rows içine sığmayan eklenmez).
            var nextFreeRow = 0
            if (columns >= WidgetKind.MUSIC.spanX && rows >= WidgetKind.MUSIC.spanY) {
                placedWidgets += DefaultWidgetPlan(WidgetKind.MUSIC, HomeCell(0, 0, 0))
                nextFreeRow = 2
            }
            if (rows >= nextFreeRow + WidgetKind.CLOCK.spanY) {
                if (columns >= WidgetKind.CLOCK.spanX) {
                    placedWidgets += DefaultWidgetPlan(WidgetKind.CLOCK, HomeCell(0, 0, nextFreeRow))
                }
                if (columns >= WidgetKind.CLOCK.spanX + WidgetKind.BATTERY.spanX) {
                    placedWidgets += DefaultWidgetPlan(WidgetKind.BATTERY, HomeCell(0, 2, nextFreeRow))
                }
                nextFreeRow += WidgetKind.CLOCK.spanY
            }

            // 3. Page 0 remaining rows: thumb-zone apps.
            // 3. Sayfa 0 kalan satırlar: başparmak uygulamaları.
            val remainingRows = (rows - nextFreeRow).coerceAtLeast(0)
            val thumbCapacity = remainingRows * columns
            if (thumbCapacity > 0) {
                val thumbKeys = keysFor(homePackages)
                    .filter { it !in takenKeys }
                    .take(thumbCapacity)
                thumbKeys.forEachIndexed { idx, key ->
                    val x = idx % columns
                    val y = nextFreeRow + idx / columns
                    placedApps += key to HomeCell(0, x, y)
                    takenKeys += key
                }
            }

            // 4. Pages 1+: remaining drawer apps grouped into 2×2 category folders.
            // 4. Sayfa 1+: kalan çekmece uygulamaları 2×2 kategori klasörlerine ayrılır.
            val remainingApps = visibleApps
                .filter { it.key !in takenKeys }
                .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })

            val buckets = LinkedHashMap<AppCategory, MutableList<AppKey>>()
            for (cat in CATEGORY_ORDER) {
                buckets[cat] = ArrayList()
            }
            for (entry in remainingApps) {
                buckets.getOrPut(entry.category) { ArrayList() }.add(entry.key)
            }

            // Categories with fewer than 2 apps merge into TOOLS.
            // 2'den az uygulaması olan kategoriler Araçlar'a katılır.
            val toolsBucket = buckets.getValue(AppCategory.TOOLS)
            for (cat in CATEGORY_ORDER) {
                if (cat == AppCategory.TOOLS) continue
                val list = buckets.getValue(cat)
                if (list.size < 2) {
                    toolsBucket.addAll(list)
                    list.clear()
                }
            }

            val folderSlotCoords = buildCategoryBoxSlots(columns, rows)
            val plannedFolders = ArrayList<DefaultFolderPlan>()
            if (folderSlotCoords.isNotEmpty()) {
                val nonEmptyCategories = CATEGORY_ORDER.filter { buckets.getValue(it).isNotEmpty() }
                nonEmptyCategories.forEachIndexed { index, category ->
                    val pageIndex = 1 + index / folderSlotCoords.size
                    val (bx, by) = folderSlotCoords[index % folderSlotCoords.size]
                    val name = categoryNames[category] ?: DEFAULT_CATEGORY_NAMES_TR.getValue(category)
                    plannedFolders += DefaultFolderPlan(
                        name = name,
                        cell = HomeCell(pageIndex, bx, by),
                        spanX = 2,
                        spanY = 2,
                        apps = buckets.getValue(category).toList(),
                    )
                }
            }

            return DefaultLayoutPlan(
                apps = placedApps,
                widgets = placedWidgets,
                folders = plannedFolders,
            )
        }

        /**
         * Up to 4 2×2 box coordinates per category page (2 across × 2 down); extra bottom rows stay empty.
         * Kategori sayfası başına en çok 4 adet 2×2 kutu koordinatı; alttaki artık satırlar boş kalır.
         */
        private fun buildCategoryBoxSlots(columns: Int, rows: Int): List<Pair<Int, Int>> {
            val colsOfBoxes = (columns / 2).coerceAtMost(2)
            val rowsOfBoxes = (rows / 2).coerceAtMost(2)
            if (colsOfBoxes <= 0 || rowsOfBoxes <= 0) return emptyList()
            val slots = ArrayList<Pair<Int, Int>>(colsOfBoxes * rowsOfBoxes)
            for (ry in 0 until rowsOfBoxes) {
                for (cx in 0 until colsOfBoxes) {
                    slots += (cx * 2) to (ry * 2)
                }
            }
            return slots
        }
    }
}

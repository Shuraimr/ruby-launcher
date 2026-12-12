// Home layout repository: observes the Room layout, seeds the first-run dock and keeps items in sync with installed apps.
// Ana ekran yerleşim repository'si: Room yerleşimini izler, ilk kurulum dock'unu doldurur, öğeleri kurulu uygulamalarla eşler.
package com.shurai.ruby.core.data

import com.shurai.ruby.core.data.db.FolderEntity
import com.shurai.ruby.core.data.db.HomeItemEntity
import com.shurai.ruby.core.data.db.HomeItemEntity.Companion.IN_FOLDER
import com.shurai.ruby.core.data.db.HomeItemEntity.Companion.TYPE_APP
import com.shurai.ruby.core.data.db.HomeItemEntity.Companion.TYPE_FOLDER
import com.shurai.ruby.core.data.db.RubyDatabase
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.PlacedItem
import com.shurai.ruby.core.platform.AppsSnapshot
import com.shurai.ruby.core.platform.AppsSource
import com.shurai.ruby.core.platform.DefaultAppsResolver
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class HomeRepository(
    database: RubyDatabase,
    appsSource: AppsSource,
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
                    prune(snapshot)
                }
            }
        }
        scope.launch {
            settingsRepository.settings.map { it.gridColumns }.distinctUntilChanged().collect { columns ->
                mutex.withLock { fitToGrid(columns) }
            }
        }
    }

    /** Adds an app to the first free page cell; opens a new page when all are full. */
    suspend fun addToFirstFreeCell(key: AppKey, columns: Int): Boolean = mutex.withLock {
        val cell = firstFreeCell(dao.items(), columns) ?: return@withLock false
        dao.insert(appRow(key, cell))
        true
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
        dao.move(itemId, cell.page, cell.x, cell.y)
    }

    /**
     * Fills the home once: the dock gets phone, messaging, browser and camera in its free slots, and an
     * empty first page gets eight everyday apps in its bottom two rows (thumb zone, like the design).
     * Runs again once for v0.1.1 users whose home was left empty; never touches a page the user arranged.
     *
     * Ana ekranı bir kez doldurur: dock'un boş yuvalarına telefon, mesaj, tarayıcı, kamera; boş ilk
     * sayfanın alttaki iki satırına sekiz gündelik uygulama (başparmak bölgesi, tasarımdaki gibi).
     * Ana ekranı boş kalmış v0.1.1 kullanıcıları için bir kez daha çalışır; kullanıcının düzenlediği
     * sayfaya asla dokunmaz.
     */
    private suspend fun seedIfNeeded(snapshot: AppsSnapshot) {
        if (snapshot.apps.isEmpty()) return
        if (settingsRepository.isHomeFilledV2()) return
        val mainApps = snapshot.apps.filter { it.key.userSerial == snapshot.mainUserSerial }
        fun keysFor(packages: List<String>) = packages
            .mapNotNull { pkg -> mainApps.firstOrNull { it.key.packageName == pkg }?.key }
            .distinct()

        val rows = dao.items()
        val dockRows = rows.filter { it.page == HomeCell.DOCK_PAGE }
        val usedDockX = dockRows.mapTo(HashSet()) { it.x }
        val inDock = dockRows.mapNotNull { it.toKey() }.toSet()
        val freeDockX = (0 until HomeGrid.DOCK_SIZE).filter { it !in usedDockX }
        val dockAdds = keysFor(defaultApps.dockPackages()).filter { it !in inDock }.take(freeDockX.size)
        val newRows = dockAdds.mapIndexed { i, key -> appRow(key, HomeCell(HomeCell.DOCK_PAGE, freeDockX[i], 0)) }.toMutableList()

        val pageZeroEmpty = rows.none { it.page == 0 }
        if (pageZeroEmpty) {
            val taken = inDock + dockAdds
            val columns = HomeGrid.COLUMNS_DEFAULT
            keysFor(defaultApps.homePackages())
                .filter { it !in taken }
                .take(columns * 2)
                .forEachIndexed { i, key ->
                    newRows += appRow(key, HomeCell(0, i % columns, HomeGrid.ROWS - 2 + i / columns))
                }
        }
        if (newRows.isNotEmpty()) dao.insertAll(newRows)
        settingsRepository.markHomeSeeded()
        settingsRepository.markHomeFilledV2()
    }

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

    /** After switching 5 → 4 columns, moves items from the lost column to free cells. */
    private suspend fun fitToGrid(columns: Int) {
        val rows = dao.items()
        val outside = rows.filter { it.page >= 0 && it.x >= columns }
        if (outside.isEmpty()) return
        val remaining = rows.filterNot { row -> outside.any { it.id == row.id } }.toMutableList()
        for (row in outside) {
            val cell = firstFreeCell(remaining, columns) ?: continue
            dao.move(row.id, cell.page, cell.x, cell.y)
            remaining += row.copy(page = cell.page, x = cell.x, y = cell.y)
        }
    }

    private fun firstFreeCell(rows: List<HomeItemEntity>, columns: Int): HomeCell? {
        val occupied = rows.filter { it.page >= 0 }.mapTo(HashSet()) { Triple(it.page, it.x, it.y) }
        val lastPage = occupied.maxOfOrNull { it.first } ?: -1
        for (page in 0..lastPage + 1) {
            for (y in 0 until HomeGrid.ROWS) {
                for (x in 0 until columns) {
                    if (Triple(page, x, y) !in occupied) return HomeCell(page, x, y)
                }
            }
        }
        return null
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
                    PlacedItem(HomeItem.Folder(row.id, folderNames[folderId].orEmpty(), apps), cell)
                }

                row.type == TYPE_APP && row.folderId == null ->
                    row.toKey()?.let { key -> PlacedItem(HomeItem.App(row.id, key), cell) }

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

    @Suppress("unused")
    private companion object {
        // Documented here for readers: in-folder rows use page = IN_FOLDER.
        // Okuyucu için: klasör içi satırlarda page = IN_FOLDER.
        const val FOLDER_PAGE = IN_FOLDER
    }
}

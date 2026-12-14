// Data access for the home layout. Multi-step changes are @Transaction so a crash never leaves half a folder.
// Ana ekran yerleşimine veri erişimi. Çok adımlı değişiklikler @Transaction; çökme yarım klasör bırakmaz.
package com.shurai.ruby.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.HomeCell
import kotlinx.coroutines.flow.Flow

/** Atomic coordinate update for one placed item. / Tek yerleştirilmiş öğe için atomik konum güncellemesi. */
data class HomeItemMove(
    val id: Long,
    val page: Int,
    val x: Int,
    val y: Int,
)

@Dao
abstract class HomeDao {

    @Query("SELECT * FROM home_items ORDER BY page, y, x, position")
    abstract fun observeItems(): Flow<List<HomeItemEntity>>

    @Query("SELECT * FROM folders")
    abstract fun observeFolders(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM home_items")
    abstract suspend fun items(): List<HomeItemEntity>

    @Query("SELECT * FROM folders")
    abstract suspend fun folders(): List<FolderEntity>

    @Query("SELECT COUNT(*) FROM home_items")
    abstract suspend fun count(): Int

    @Insert
    abstract suspend fun insert(item: HomeItemEntity): Long

    @Insert
    abstract suspend fun insertAll(items: List<HomeItemEntity>)

    @Insert
    abstract suspend fun insertFolder(folder: FolderEntity): Long

    @Query("DELETE FROM home_items")
    protected abstract suspend fun deleteAllItems()

    @Query("DELETE FROM folders")
    protected abstract suspend fun deleteAllFolders()

    /**
     * Atomically replaces the entire home layout (used for default reset and backup restore).
     * Tüm ana ekran yerleşimini atomik olarak değiştirir (varsayılan sıfırlama ve yedek geri yükleme).
     */
    @Transaction
    open suspend fun replaceLayout(
        standaloneItems: List<HomeItemEntity>,
        folders: List<Pair<String, Pair<HomeItemEntity, List<HomeItemEntity>>>>,
    ) {
        deleteAllItems()
        deleteAllFolders()
        if (standaloneItems.isNotEmpty()) {
            insertAll(standaloneItems)
        }
        for ((folderName, pair) in folders) {
            val (folderTile, memberApps) = pair
            if (memberApps.isEmpty()) continue
            val newFolderId = insertFolder(FolderEntity(name = folderName))
            insert(folderTile.copy(id = 0, folderId = newFolderId))
            insertAll(memberApps.mapIndexed { idx, app -> app.copy(id = 0, folderId = newFolderId, position = idx) })
        }
    }

    @Query("UPDATE home_items SET page = :page, x = :x, y = :y WHERE id = :id")
    abstract suspend fun move(id: Long, page: Int, x: Int, y: Int)

    @Query("UPDATE home_items SET page = :page, x = :x, y = :y, folderId = :folderId, position = :position WHERE id = :id")
    protected abstract suspend fun updatePlacementAndFolder(
        id: Long,
        page: Int,
        x: Int,
        y: Int,
        folderId: Long?,
        position: Int,
    )

    @Query("UPDATE home_items SET widgetKind = :widgetKind, spanX = :spanX, spanY = :spanY, x = :x, y = :y WHERE id = :id")
    abstract suspend fun updateWidget(id: Long, widgetKind: String, spanX: Int, spanY: Int, x: Int, y: Int)

    @Query("UPDATE home_items SET widgetOptions = :optionsJson WHERE id = :id")
    abstract suspend fun updateWidgetOptions(id: Long, optionsJson: String?)

    /**
     * Atomically resizes a widget and moves any reflow-displaced neighbor items in one transaction.
     * Widget boyutlandırmasını ve yer değiştiren komşu öğelerin taşınmasını tek işlemde uygular.
     */
    @Transaction
    open suspend fun resizeWidgetWithMoves(
        id: Long,
        widgetKind: String,
        spanX: Int,
        spanY: Int,
        x: Int,
        y: Int,
        moves: List<HomeItemMove>,
    ) {
        for (m in moves) {
            move(m.id, m.page, m.x, m.y)
        }
        updateWidget(id, widgetKind, spanX, spanY, x, y)
    }

    @Query("UPDATE home_items SET spanX = :spanX, spanY = :spanY, x = :x, y = :y WHERE id = :id")
    abstract suspend fun updateSpanAndPosition(id: Long, spanX: Int, spanY: Int, x: Int, y: Int)

    @Query("UPDATE folders SET name = :name WHERE id = :folderId")
    protected abstract suspend fun updateFolderName(folderId: Long, name: String)

    @Query("UPDATE home_items SET page = :newPage WHERE page = :oldPage")
    protected abstract suspend fun remapPage(oldPage: Int, newPage: Int)

    @Query("DELETE FROM home_items WHERE id IN (:ids)")
    protected abstract suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM home_items WHERE folderId = :folderId")
    protected abstract suspend fun deleteByFolder(folderId: Long)

    @Query("DELETE FROM folders WHERE id = :folderId")
    protected abstract suspend fun deleteFolderRow(folderId: Long)

    @Query(
        "DELETE FROM home_items WHERE type = 'FOLDER' AND folderId NOT IN " +
            "(SELECT folderId FROM home_items WHERE type = 'APP' AND folderId IS NOT NULL)",
    )
    protected abstract suspend fun deleteEmptyFolderItems()

    @Query("DELETE FROM folders WHERE id NOT IN (SELECT folderId FROM home_items WHERE folderId IS NOT NULL)")
    protected abstract suspend fun deleteOrphanFolders()

    /**
     * Applies a batch of item moves atomically and removes any empty trailing/middle pages (> 0).
     * Birden fazla öğe taşımasını atomik uygular ve boş kalan sayfaları (> 0) temizler.
     */
    @Transaction
    open suspend fun applyMoves(moves: List<HomeItemMove>) {
        for (m in moves) {
            move(m.id, m.page, m.x, m.y)
        }
        compactEmptyPagesInternal()
    }

    /**
     * Atomically inserts an externally dragged app (e.g. from the drawer) and applies reflow moves.
     * Dışarıdan (ör. çekmeceden) sürüklenen uygulamayı ekler ve yer değiştirme hareketlerini atomik uygular.
     */
    @Transaction
    open suspend fun insertAppWithMoves(newItem: HomeItemEntity, moves: List<HomeItemMove>) {
        for (m in moves) {
            move(m.id, m.page, m.x, m.y)
        }
        insert(newItem)
        compactEmptyPagesInternal()
    }

    /**
     * Atomically inserts a widget (e.g. H1 GLANCE migration) together with reflow moves.
     * Bir widget'ı (ör. H1 GLANCE taşıması) yeniden yerleşim hareketleriyle tek işlemde ekler.
     */
    @Transaction
    open suspend fun insertWidgetWithMoves(newItem: HomeItemEntity, moves: List<HomeItemMove>) {
        for (m in moves) {
            move(m.id, m.page, m.x, m.y)
        }
        insert(newItem)
        compactEmptyPagesInternal()
    }

    /**
     * Atomically creates a folder at [targetItemId]'s cell containing [targetItemId] and the dragged app.
     * [targetItemId]'nin hücresinde hedef uygulama ile sürüklenen uygulamadan atomik olarak klasör kurar.
     */
    @Transaction
    open suspend fun createFolderFromDrop(
        folderName: String,
        targetItemId: Long,
        draggedItemId: Long?,
        draggedApp: AppKey,
        fromFolderTileId: Long?,
    ) {
        val all = items()
        val targetRow = all.firstOrNull { it.id == targetItemId && it.type == HomeItemEntity.TYPE_APP } ?: return
        val newFolderId = insertFolder(FolderEntity(name = folderName))
        insert(
            HomeItemEntity(
                page = targetRow.page,
                x = targetRow.x,
                y = targetRow.y,
                type = HomeItemEntity.TYPE_FOLDER,
                packageName = null,
                className = null,
                userSerial = null,
                folderId = newFolderId,
                position = 0,
                spanX = 1,
                spanY = 1,
            ),
        )
        updatePlacementAndFolder(
            id = targetRow.id,
            page = HomeItemEntity.IN_FOLDER,
            x = 0,
            y = 0,
            folderId = newFolderId,
            position = 0,
        )
        val sameApp = targetRow.packageName == draggedApp.packageName &&
            targetRow.className == draggedApp.className &&
            targetRow.userSerial == draggedApp.userSerial
        if (!sameApp) {
            if (draggedItemId != null) {
                updatePlacementAndFolder(
                    id = draggedItemId,
                    page = HomeItemEntity.IN_FOLDER,
                    x = 0,
                    y = 0,
                    folderId = newFolderId,
                    position = 1,
                )
            } else if (fromFolderTileId != null) {
                val srcTile = all.firstOrNull { it.id == fromFolderTileId && it.type == HomeItemEntity.TYPE_FOLDER }
                val srcMember = srcTile?.folderId?.let { srcFolderId ->
                    all.firstOrNull {
                        it.folderId == srcFolderId &&
                            it.type == HomeItemEntity.TYPE_APP &&
                            it.packageName == draggedApp.packageName &&
                            it.className == draggedApp.className &&
                            it.userSerial == draggedApp.userSerial
                    }
                }
                if (srcMember != null) {
                    updatePlacementAndFolder(
                        id = srcMember.id,
                        page = HomeItemEntity.IN_FOLDER,
                        x = 0,
                        y = 0,
                        folderId = newFolderId,
                        position = 1,
                    )
                    dissolveFolderIfSingleOrEmptyInternal(srcTile.id)
                } else {
                    insert(inFolderAppRow(draggedApp, newFolderId, position = 1))
                }
            } else {
                insert(inFolderAppRow(draggedApp, newFolderId, position = 1))
            }
        }
        compactEmptyPagesInternal()
    }

    /**
     * Atomically appends an app to an existing folder identified by its home tile id.
     * Mevcut bir klasöre (ana ekran karo kimliğiyle) atomik olarak uygulama ekler.
     */
    @Transaction
    open suspend fun addAppToFolder(
        folderTileId: Long,
        draggedItemId: Long?,
        draggedApp: AppKey,
        fromFolderTileId: Long?,
    ) {
        val all = items()
        val folderTile = all.firstOrNull { it.id == folderTileId && it.type == HomeItemEntity.TYPE_FOLDER } ?: return
        val targetFolderId = folderTile.folderId ?: return
        val members = all.filter { it.type == HomeItemEntity.TYPE_APP && it.folderId == targetFolderId }
        val alreadyPresent = members.any {
            it.packageName == draggedApp.packageName &&
                it.className == draggedApp.className &&
                it.userSerial == draggedApp.userSerial
        }
        if (alreadyPresent) {
            if (draggedItemId != null) {
                deleteByIds(listOf(draggedItemId))
                compactEmptyPagesInternal()
            }
            return
        }
        val nextPos = (members.maxOfOrNull { it.position } ?: -1) + 1
        if (draggedItemId != null) {
            updatePlacementAndFolder(
                id = draggedItemId,
                page = HomeItemEntity.IN_FOLDER,
                x = 0,
                y = 0,
                folderId = targetFolderId,
                position = nextPos,
            )
        } else if (fromFolderTileId != null && fromFolderTileId != folderTileId) {
            val srcTile = all.firstOrNull { it.id == fromFolderTileId && it.type == HomeItemEntity.TYPE_FOLDER }
            val srcMember = srcTile?.folderId?.let { srcFolderId ->
                all.firstOrNull {
                    it.folderId == srcFolderId &&
                        it.type == HomeItemEntity.TYPE_APP &&
                        it.packageName == draggedApp.packageName &&
                        it.className == draggedApp.className &&
                        it.userSerial == draggedApp.userSerial
                }
            }
            if (srcMember != null) {
                updatePlacementAndFolder(
                    id = srcMember.id,
                    page = HomeItemEntity.IN_FOLDER,
                    x = 0,
                    y = 0,
                    folderId = targetFolderId,
                    position = nextPos,
                )
                dissolveFolderIfSingleOrEmptyInternal(srcTile.id)
            } else {
                insert(inFolderAppRow(draggedApp, targetFolderId, position = nextPos))
            }
        } else if (fromFolderTileId == null) {
            insert(inFolderAppRow(draggedApp, targetFolderId, position = nextPos))
        }
        compactEmptyPagesInternal()
    }

    /**
     * Renames a folder identified by its home tile id.
     * Ana ekran karo kimliğiyle belirtilen klasörü yeniden adlandırır.
     */
    @Transaction
    open suspend fun renameFolderByTileId(folderTileId: Long, newName: String) {
        val tile = items().firstOrNull { it.id == folderTileId && it.type == HomeItemEntity.TYPE_FOLDER } ?: return
        val folderId = tile.folderId ?: return
        updateFolderName(folderId, newName)
    }

    /**
     * Removes an app from a folder — either placing it at [targetCell] with [moves] or deleting it
     * when [targetCell] is null — and dissolves the folder into a standalone icon if only 1 app remains.
     *
     * Bir uygulamayı klasörden çıkarır — [targetCell] doluysa [moves] ile oraya yerleştirir, boşsa
     * siler — ve klasörde tek simge kalırsa klasörü çözüp simgeyi yerine koyar.
     */
    @Transaction
    open suspend fun removeAppFromFolder(
        folderTileId: Long,
        appKey: AppKey,
        targetCell: HomeCell?,
        moves: List<HomeItemMove>,
    ) {
        val all = items()
        val folderTile = all.firstOrNull { it.id == folderTileId && it.type == HomeItemEntity.TYPE_FOLDER } ?: return
        val folderId = folderTile.folderId ?: return
        val member = all.firstOrNull {
            it.type == HomeItemEntity.TYPE_APP &&
                it.folderId == folderId &&
                it.packageName == appKey.packageName &&
                it.className == appKey.className &&
                it.userSerial == appKey.userSerial
        } ?: return

        for (m in moves) {
            move(m.id, m.page, m.x, m.y)
        }
        if (targetCell != null) {
            updatePlacementAndFolder(
                id = member.id,
                page = targetCell.page,
                x = targetCell.x,
                y = targetCell.y,
                folderId = null,
                position = 0,
            )
        } else {
            deleteByIds(listOf(member.id))
        }
        dissolveFolderIfSingleOrEmptyInternal(folderTileId)
        compactEmptyPagesInternal()
    }

    /**
     * Deletes items, any folder left empty, and compacts empty pages (> 0).
     * Öğeleri, boş kalan klasörleri ve boş kalan sayfaları (> 0) temizler.
     */
    @Transaction
    open suspend fun deleteItems(ids: List<Long>) {
        if (ids.isEmpty()) return
        deleteByIds(ids)
        deleteEmptyFolderItems()
        deleteOrphanFolders()
        compactEmptyPagesInternal()
    }

    /** Deletes a folder icon, its apps and its name row, then compacts empty pages. */
    @Transaction
    open suspend fun deleteFolder(folderId: Long) {
        deleteByFolder(folderId)
        deleteFolderRow(folderId)
        compactEmptyPagesInternal()
    }

    private suspend fun dissolveFolderIfSingleOrEmptyInternal(folderTileId: Long) {
        val all = items()
        val folderTile = all.firstOrNull { it.id == folderTileId && it.type == HomeItemEntity.TYPE_FOLDER } ?: return
        val folderId = folderTile.folderId ?: return
        val remaining = all.filter { it.type == HomeItemEntity.TYPE_APP && it.folderId == folderId }
        when (remaining.size) {
            0 -> {
                deleteByIds(listOf(folderTile.id))
                deleteFolderRow(folderId)
            }

            1 -> {
                val lone = remaining[0]
                updatePlacementAndFolder(
                    id = lone.id,
                    page = folderTile.page,
                    x = folderTile.x,
                    y = folderTile.y,
                    folderId = null,
                    position = 0,
                )
                deleteByIds(listOf(folderTile.id))
                deleteFolderRow(folderId)
            }
        }
    }

    /**
     * Keeps page 0 intact and removes any empty pages > 0 by shifting later pages down contiguously.
     * Sayfa 0'ı korur; 0'dan büyük boş sayfaları sonraki sayfaları kaydırarak temizler.
     */
    private suspend fun compactEmptyPagesInternal() {
        val nonEmptyPages = items()
            .asSequence()
            .map { it.page }
            .filter { it > 0 }
            .distinct()
            .sorted()
            .toList()
        nonEmptyPages.forEachIndexed { index, oldPage ->
            val targetPage = index + 1
            if (oldPage != targetPage) {
                remapPage(oldPage, targetPage)
            }
        }
    }

    private fun inFolderAppRow(key: AppKey, folderId: Long, position: Int) = HomeItemEntity(
        page = HomeItemEntity.IN_FOLDER,
        x = 0,
        y = 0,
        type = HomeItemEntity.TYPE_APP,
        packageName = key.packageName,
        className = key.className,
        userSerial = key.userSerial,
        folderId = folderId,
        position = position,
    )
}

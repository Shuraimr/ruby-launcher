// Data access for the home layout. Multi-step changes are @Transaction so a crash never leaves half a folder.
// Ana ekran yerleşimine veri erişimi. Çok adımlı değişiklikler @Transaction; çökme yarım klasör bırakmaz.
package com.shurai.ruby.core.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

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
     * Atomically replaces the entire home layout (used when restoring a backup).
     * Tüm ana ekran yerleşimini atomik olarak değiştirir (yedek geri yüklerken kullanılır).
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

    @Query("UPDATE home_items SET widgetKind = :widgetKind, spanX = :spanX, spanY = :spanY, x = :x, y = :y WHERE id = :id")
    abstract suspend fun updateWidget(id: Long, widgetKind: String, spanX: Int, spanY: Int, x: Int, y: Int)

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

    /** Deletes items, then any folder left empty. / Öğeleri, ardından boş kalan klasörleri siler. */
    @Transaction
    open suspend fun deleteItems(ids: List<Long>) {
        if (ids.isEmpty()) return
        deleteByIds(ids)
        deleteEmptyFolderItems()
        deleteOrphanFolders()
    }

    /** Deletes a folder icon, its apps and its name row. / Klasör simgesini, içindeki uygulamaları ve ad satırını siler. */
    @Transaction
    open suspend fun deleteFolder(folderId: Long) {
        deleteByFolder(folderId)
        deleteFolderRow(folderId)
    }
}

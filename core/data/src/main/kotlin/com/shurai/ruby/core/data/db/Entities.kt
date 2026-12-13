// Room schema: home screen items (apps and folders) and folder names.
// Room şeması: ana ekran öğeleri (uygulamalar ve klasörler) ve klasör adları.
package com.shurai.ruby.core.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One row per home item.
 * - type APP, folderId null: app on a page (page ≥ 0) or in the dock (page = -1).
 * - type FOLDER: folder icon; folderId points to [FolderEntity].
 * - type APP, folderId set: app inside that folder, ordered by position; page = IN_FOLDER.
 * - type WIDGET: built-in RUBY widget on a page, occupying [spanX]×[spanY] cells.
 *
 * Her ana ekran öğesi için bir satır.
 * - type APP, folderId null: sayfadaki (page ≥ 0) ya da dock'taki (page = -1) uygulama.
 * - type FOLDER: klasör simgesi; folderId [FolderEntity]'yi gösterir.
 * - type APP, folderId dolu: o klasörün içindeki uygulama, position'a göre sıralı; page = IN_FOLDER.
 * - type WIDGET: sayfada [spanX]×[spanY] hücre kaplayan yerleşik RUBY widget'ı.
 */
@Entity(tableName = "home_items")
data class HomeItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val page: Int,
    val x: Int,
    val y: Int,
    val type: String,
    @ColumnInfo(name = "package") val packageName: String?,
    @ColumnInfo(name = "class") val className: String?,
    val userSerial: Long?,
    val folderId: Long?,
    val position: Int,
    val widgetKind: String? = null,
    @ColumnInfo(defaultValue = "1") val spanX: Int = 1,
    @ColumnInfo(defaultValue = "1") val spanY: Int = 1,
    /** JSON-encoded per-widget options map; null uses widget defaults. / JSON kodlu widget ayarları; null varsayılanları kullanır. */
    val widgetOptions: String? = null,
) {
    companion object {
        const val TYPE_APP = "APP"
        const val TYPE_FOLDER = "FOLDER"
        const val TYPE_WIDGET = "WIDGET"
        const val IN_FOLDER = -2
    }
}

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

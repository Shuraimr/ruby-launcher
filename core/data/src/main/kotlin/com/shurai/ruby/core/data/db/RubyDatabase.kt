// RUBY's Room database. Uses manual migrations so existing user layouts survive updates.
// RUBY'nin Room veritabanı. Mevcut kullanıcı yerleşimleri güncellemelerde korunsun diye elle geçiş kullanır.
package com.shurai.ruby.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [HomeItemEntity::class, FolderEntity::class],
    version = 3,
    exportSchema = false,
)
abstract class RubyDatabase : RoomDatabase() {
    abstract fun homeDao(): HomeDao

    companion object {
        /**
         * Adds widget support columns while keeping every existing app/folder row intact.
         * Mevcut uygulama/klasör satırlarını bozmadan widget destek sütunlarını ekler.
         */
        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE home_items ADD COLUMN widgetKind TEXT")
                db.execSQL("ALTER TABLE home_items ADD COLUMN spanX INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE home_items ADD COLUMN spanY INTEGER NOT NULL DEFAULT 1")
            }
        }

        /**
         * Adds JSON-encoded per-widget customization options; existing widgets default to null.
         * Widget başına JSON ayar sütununu ekler; mevcut widget'lar null (varsayılan) kalır.
         */
        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE home_items ADD COLUMN widgetOptions TEXT")
            }
        }

        fun create(context: Context): RubyDatabase =
            Room.databaseBuilder(context, RubyDatabase::class.java, "ruby.db")
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}

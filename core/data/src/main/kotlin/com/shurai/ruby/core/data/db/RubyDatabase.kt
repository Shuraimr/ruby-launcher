// RUBY's Room database. Schema export is off until the first real migration is needed.
// RUBY'nin Room veritabanı. İlk gerçek geçiş gerekene kadar şema dışa aktarımı kapalı.
package com.shurai.ruby.core.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HomeItemEntity::class, FolderEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class RubyDatabase : RoomDatabase() {
    abstract fun homeDao(): HomeDao

    companion object {
        fun create(context: Context): RubyDatabase =
            Room.databaseBuilder(context, RubyDatabase::class.java, "ruby.db").build()
    }
}

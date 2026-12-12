// Identity and display data of a launchable app activity, per user profile.
// Kullanıcı profiline göre başlatılabilir bir uygulama etkinliğinin kimliği ve görünen bilgisi.
package com.shurai.ruby.core.model

/**
 * Unique key of a launcher activity. userSerial (not UserHandle) is used because it is stable
 * across reboots and can be stored in the database.
 *
 * Bir başlatıcı etkinliğinin benzersiz anahtarı. UserHandle yerine userSerial kullanılır çünkü
 * yeniden başlatmada değişmez ve veritabanına yazılabilir.
 */
data class AppKey(
    val packageName: String,
    val className: String,
    val userSerial: Long,
) {
    /** Flat string form, used for list keys and the hidden-apps set. / Liste anahtarı ve gizli uygulama kümesi için düz metin. */
    val id: String get() = "$packageName/$className#$userSerial"
}

/**
 * High-level app category used to group apps into default 2×2 category folders (in display order).
 * Varsayılan 2×2 kategori klasörlerinde uygulamaları gruplamak için üst düzey kategori (görünüm sırasıyla).
 */
enum class AppCategory {
    SOCIAL,
    PRODUCTIVITY,
    PHOTO_VIDEO,
    ENTERTAINMENT,
    MAPS_TRAVEL,
    NEWS,
    TOOLS,
}

data class AppEntry(
    val key: AppKey,
    val label: String,
    val isWork: Boolean,
    val category: AppCategory = AppCategory.TOOLS,
)

/** An app shortcut (long-press menu). / Uygulama kısayolu (uzun basma menüsü). */
data class AppShortcut(
    val id: String,
    val packageName: String,
    val userSerial: Long,
    val label: String,
)

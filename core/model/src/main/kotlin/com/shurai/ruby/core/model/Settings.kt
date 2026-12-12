// User settings model (stored in DataStore by core:data).
// Kullanıcı ayarları modeli (core:data DataStore'da saklar).
package com.shurai.ruby.core.model

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/** App font; the same choices as rubychat. / Uygulama yazı tipi; rubychat ile aynı seçenekler. */
enum class FontChoice { INTER, SYSTEM, ATKINSON, MAPLE_MONO }

/**
 * What RUBY draws behind the home screen. None of these touch the system wallpaper: PHOTO is a
 * copy kept in RUBY's own files, SYSTEM only lets the existing system wallpaper show through.
 *
 * RUBY'nin ana ekranın arkasına ne çizdiği. Hiçbiri sistem duvar kâğıdını değiştirmez: PHOTO,
 * RUBY'nin kendi dosyalarında tutulan bir kopyadır; SYSTEM yalnızca mevcut sistem duvar kâğıdını gösterir.
 */
enum class WallpaperKind {
    RUBY,
    SYSTEM,
    PHOTO;

    companion object {
        /** Path of the photo copy inside Context.filesDir. / Fotoğraf kopyasının Context.filesDir içindeki yolu. */
        const val PHOTO_PATH = "wallpaper/photo.jpg"
    }
}

/** New colour schemes are added here and in core:designsystem's scheme map. / Yeni renk şemaları buraya ve core:designsystem şema haritasına eklenir. */
enum class ColorSchemeId { TELA, YAKUT, GECE, LAVANTA, KEHRIBAR, DINAMIK }

/**
 * Web search engines offered in Settings and used by the web search provider.
 * Ayarlarda sunulan ve web arama sağlayıcısının kullandığı arama motorları.
 */
enum class WebSearchEngine(private val urlPrefix: String) {
    GOOGLE("https://www.google.com/search?q="),
    DUCKDUCKGO("https://duckduckgo.com/?q="),
    STARTPAGE("https://www.startpage.com/sp/search?query="),
    BING("https://www.bing.com/search?q=");

    /** Returns the full search URL with the query UTF-8 URL-encoded. / Sorgu UTF-8 URL-kodlu olarak tam arama adresini döner. */
    fun searchUrl(query: String): String =
        urlPrefix + URLEncoder.encode(query, StandardCharsets.UTF_8.name())
}

/** Stable IDs for search providers shared between Settings and Search. / Ayarlar ile Arama'nın paylaştığı sabit sağlayıcı kimlikleri. */
object SearchProviderIds {
    const val APPS = "apps"
    const val SHORTCUTS = "shortcuts"
    const val CONTACTS = "contacts"
    const val SETTINGS = "settings"
    const val CALCULATOR = "calculator"
    const val WEB = "web"

    val ALL: List<String> = listOf(APPS, SHORTCUTS, CONTACTS, SETTINGS, CALCULATOR, WEB)
}

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorScheme: ColorSchemeId = ColorSchemeId.TELA,
    val themedIcons: Boolean = true,
    val font: FontChoice = FontChoice.INTER,
    val wallpaperKind: WallpaperKind = WallpaperKind.RUBY,
    /** Bumped on every new photo so cached bitmaps reload. / Her yeni fotoğrafta artar; önbellekteki görsel yenilenir. */
    val wallpaperPhotoVersion: Long = 0L,
    val gridColumns: Int = 4,
    /** Shows date and next alarm at the top of the home screen. / Ana ekranın üstünde tarih ve sıradaki alarmı gösterir. */
    val glanceEnabled: Boolean = true,
    /** AppKey.id values. / AppKey.id değerleri. */
    val hiddenApps: Set<String> = emptySet(),
    /** Search provider IDs turned off by the user (see SearchProviderIds). / Kullanıcının kapattığı arama sağlayıcı kimlikleri. */
    val disabledSearchProviders: Set<String> = emptySet(),
    val webSearchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    /** The "make RUBY default" card was closed by the user. / "RUBY'yi varsayılan yap" kartı kullanıcı tarafından kapatıldı. */
    val defaultHomePromptDismissed: Boolean = false,
) {
    companion object {
        val GRID_COLUMN_OPTIONS = listOf(4, 5)
    }
}

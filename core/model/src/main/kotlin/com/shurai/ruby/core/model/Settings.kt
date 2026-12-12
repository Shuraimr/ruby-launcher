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

/** Mask shape applied to app icons across home, dock and drawer. / Ana ekran, dock ve çekmecedeki uygulama simge şekli. */
enum class IconShape { CIRCLE, ROUNDED_SQUARE, TEARDROP }

/** Visual diameter of app icons in dp. / Uygulama simgelerinin dp cinsinden boyutu. */
enum class IconSize(val dp: Int) {
    SMALL(48),
    MEDIUM(56),
    LARGE(64),
}

/** Where app labels are displayed. / Uygulama etiketlerinin nerede gösterileceği. */
enum class IconLabels { SHOW, HIDE, DRAWER_ONLY }

/** App ordering mode in the drawer (shared with Settings). / Çekmecedeki uygulama sıralama kipi (Ayarlar ile ortak). */
enum class DrawerSort { AZ, FREQUENT, RECENT }

/** Action triggered by swiping up on the home screen. / Ana ekranda yukarı kaydırınca çalışan eylem. */
enum class SwipeUpAction { DRAWER, SEARCH }

/** Action triggered by swiping down on the home screen. / Ana ekranda aşağı kaydırınca çalışan eylem. */
enum class SwipeDownAction { NOTIFICATIONS, QUICK_SETTINGS, SEARCH, NONE }

/** Action triggered by double-tapping empty home space. / Ana ekranda boş alana çift dokununca çalışan eylem. */
enum class DoubleTapAction { LOCK_SCREEN, NONE }

/** Launcher animation speed multiplier (system 0x always overrides to OFF). / Başlatıcı animasyon hızı çarpanı (sistem 0x ise hep kapalı). */
enum class AnimationSpeed(val multiplier: Float) {
    NORMAL(1f),
    FAST(0.6f),
    OFF(0f),
}

/** Tactile vibration intensity for launcher interactions. / Başlatıcı etkileşimleri için dokunma titreşimi düzeyi. */
enum class HapticsLevel { OFF, LIGHT, STRONG }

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
    val iconShape: IconShape = IconShape.CIRCLE,
    val iconSize: IconSize = IconSize.MEDIUM,
    val labels: IconLabels = IconLabels.SHOW,
    val gridColumns: Int = 4,
    val gridRows: Int = HomeGrid.ROWS,
    /** Shows date and next alarm at the top of the home screen. / Ana ekranın üstünde tarih ve sıradaki alarmı gösterir. */
    val glanceEnabled: Boolean = true,
    /** Prevents removing or adding home items accidentally. / Ana ekrandan yanlışlıkla öğe kaldırmayı veya eklemeyi engeller. */
    val layoutLocked: Boolean = false,
    val drawerSort: DrawerSort = DrawerSort.AZ,
    /** Shows the top 4 frequently used apps card in the drawer. / Çekmecede en sık kullanılan 4 uygulama kartını gösterir. */
    val drawerFrequent: Boolean = true,
    /** AppKey.id values. / AppKey.id değerleri. */
    val hiddenApps: Set<String> = emptySet(),
    val swipeUp: SwipeUpAction = SwipeUpAction.DRAWER,
    val swipeDown: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val doubleTap: DoubleTapAction = DoubleTapAction.NONE,
    /** Search provider IDs turned off by the user (see SearchProviderIds). / Kullanıcının kapattığı arama sağlayıcı kimlikleri. */
    val disabledSearchProviders: Set<String> = emptySet(),
    val webSearchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    /** Shows a 10 dp accent dot on app icons with active notifications. / Etkin bildirimi olan uygulama simgelerinde 10 dp vurgu nokta gösterir. */
    val notificationDots: Boolean = false,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val haptics: HapticsLevel = HapticsLevel.LIGHT,
    /** The "make RUBY default" card was closed by the user. / "RUBY'yi varsayılan yap" kartı kullanıcı tarafından kapatıldı. */
    val defaultHomePromptDismissed: Boolean = false,
) {
    companion object {
        val GRID_COLUMN_OPTIONS = listOf(4, 5)
        val GRID_ROW_OPTIONS = listOf(4, 5, 6)
    }
}

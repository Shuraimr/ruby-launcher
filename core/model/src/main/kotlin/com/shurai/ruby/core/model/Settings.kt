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

/** Visual rendering style applied to app icons. / Uygulama simgelerine uygulanan görsel stil. */
enum class IconStyle { DEPTH, TONAL, GLASS, SYSTEM, ORIGINAL }

/** Mask shape applied to app icons across home, dock and drawer. / Ana ekran, dock ve çekmecedeki uygulama simge şekli. */
enum class IconShape { ROUNDED, TEARDROP }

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
enum class WebSearchEngine(
    private val urlPrefix: String,
    private val suggestPrefix: String? = null,
) {
    GOOGLE(
        urlPrefix = "https://www.google.com/search?q=",
        suggestPrefix = "https://suggestqueries.google.com/complete/search?client=firefox&q=",
    ),
    DUCKDUCKGO(
        urlPrefix = "https://duckduckgo.com/?q=",
        suggestPrefix = "https://duckduckgo.com/ac/?q=",
    ),
    STARTPAGE(urlPrefix = "https://www.startpage.com/sp/search?query="),
    BING(urlPrefix = "https://www.bing.com/search?q=");

    /** Returns the full search URL with the query UTF-8 URL-encoded. / Sorgu UTF-8 URL-kodlu olarak tam arama adresini döner. */
    fun searchUrl(query: String): String =
        urlPrefix + URLEncoder.encode(query, StandardCharsets.UTF_8.name())

    /**
     * Returns the autocomplete endpoint URL for engines that offer suggestions, or null for
     * Startpage/Bing which only display the direct web search action.
     *
     * Öneri sunan motorlar için otomatik tamamlama adresini döner; Startpage ve Bing için null
     * döner (yalnızca doğrudan internette ara satırı gösterilir).
     */
    fun suggestUrl(query: String): String? =
        suggestPrefix?.let { it + URLEncoder.encode(query, StandardCharsets.UTF_8.name()) }
}

/** Stable IDs for search providers shared between Settings and Search. / Ayarlar ile Arama'nın paylaştığı sabit sağlayıcı kimlikleri. */
object SearchProviderIds {
    const val APPS = "apps"
    const val SHORTCUTS = "shortcuts"
    const val FILES = "files"
    const val WEB = "web"
    const val CONTACTS = "contacts"
    const val SETTINGS = "settings"
    const val CALCULATOR = "calculator"

    val DEFAULT_ORDER: List<String> = listOf(APPS, SHORTCUTS, FILES, WEB, CONTACTS, SETTINGS, CALCULATOR)
    val ALL: List<String> = DEFAULT_ORDER
}

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorScheme: ColorSchemeId = ColorSchemeId.TELA,
    val iconStyle: IconStyle = IconStyle.DEPTH,
    /** Corner radius percentage for ROUNDED app icons (0 = square, 50 = circle). / ROUNDED simgelerin köşe yüzdesi (0 = kare, 50 = daire). */
    val iconCornerPercent: Int = DEFAULT_ICON_CORNER_PERCENT,
    /** Global UI corner radius scale percentage (0 = sharp, 100 = default rounded). / Arayüz köşelerinin ölçeği (0 = keskin, 100 = varsayılan). */
    val uiCornerPercent: Int = DEFAULT_UI_CORNER_PERCENT,
    val font: FontChoice = FontChoice.INTER,
    val wallpaperKind: WallpaperKind = WallpaperKind.RUBY,
    /** Bumped on every new photo so cached bitmaps reload. / Her yeni fotoğrafta artar; önbellekteki görsel yenilenir. */
    val wallpaperPhotoVersion: Long = 0L,
    val iconShape: IconShape = IconShape.ROUNDED,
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
    /** Display order of search result sections (closest to search bar first). / Arama sonuç bölümlerinin sırası (arama alanına en yakın ilk). */
    val searchProviderOrder: List<String> = SearchProviderIds.DEFAULT_ORDER,
    val webSearchEngine: WebSearchEngine = WebSearchEngine.GOOGLE,
    /** Sends typed text to the chosen search engine for live autocomplete suggestions. / Canlı öneri için yazılanı seçili arama motoruna gönderir. */
    val searchWebSuggestions: Boolean = true,
    /** Shows recently modified files when search opens with an empty query. / Arama boş sorguyla açılınca son dosyaları gösterir. */
    val searchShowRecentFiles: Boolean = true,
    /** Automatically focuses the search field and opens the keyboard when search opens. / Arama açılınca klavyeyi kendiliğinden açar. */
    val searchAutoKeyboard: Boolean = true,
    /** Pressing keyboard Enter/Search launches the top result. / Klavyede Enter en iyi eşleşmeyi açar. */
    val searchEnterOpensTop: Boolean = true,
    /** Uses container transform spring when opening search; falls back to simple fade when off. / Arama açılışında kap dönüşümü kullanır; kapalıysa basit solma. */
    val searchLiveMotion: Boolean = true,
    /** Saves submitted queries in local DataStore history (up to 10). / Yapılan aramaları yerel DataStore geçmişine kaydeder (en çok 10). */
    val searchSaveHistory: Boolean = true,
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
        const val MIN_ICON_CORNER_PERCENT = 0
        const val MAX_ICON_CORNER_PERCENT = 50
        const val DEFAULT_ICON_CORNER_PERCENT = 32
        const val MIN_UI_CORNER_PERCENT = 0
        const val MAX_UI_CORNER_PERCENT = 100
        const val DEFAULT_UI_CORNER_PERCENT = 100
    }
}

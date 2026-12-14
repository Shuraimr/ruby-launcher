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
 * Built-in theme palettes. RUBY keeps the classic ColorSchemeId behaviour; every other palette
 * derives all RubyColors tokens (base, surfaces, borders, text, accent, tones) from its own official
 * MIT-licensed palette.
 *
 * Yerleşik tema paletleri. RUBY klasik ColorSchemeId davranışını korur; diğer her palet tüm
 * RubyColors token'larını (zemin, yüzeyler, kenar, yazı, vurgu, ton) kendi resmî MIT lisanslı
 * paletinden türetir.
 */
enum class ThemePalette {
    RUBY,
    EVERFOREST,
    CATPPUCCIN,
    GRUVBOX,
    NORD,
    ROSE_PINE,
    TOKYO_NIGHT,
}

/**
 * Dark-mode flavour for Catppuccin. Light mode always uses Catppuccin Latte.
 * Catppuccin koyu mod tadı. Açık mod her zaman Catppuccin Latte kullanır.
 */
enum class CatppuccinFlavor { FRAPPE, MACCHIATO, MOCHA }

/**
 * How the home screen wallpaper responds to horizontal page scrolling.
 * Ana ekran duvar kâğıdının yatay sayfa kaydırmasına nasıl tepki vereceği.
 */
enum class WallpaperScrollMode { FIXED, PARALLAX, PAGE }

/**
 * Visual fine-tuning parameters applied to the home wallpaper (RUBY crystal, PHOTO, and dim/scroll
 * on SYSTEM).
 *
 * Ana ekran duvar kâğıdına uygulanan ince ayar parametreleri (RUBY kristal, PHOTO ve SYSTEM'de
 * karartma/kaydırma).
 */
data class WallpaperAdjustments(
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val zoom: Float = Settings.DEFAULT_WALLPAPER_ZOOM,
    val blur: Int = Settings.DEFAULT_WALLPAPER_BLUR,
    val dim: Int = Settings.DEFAULT_WALLPAPER_DIM,
    val saturation: Int = Settings.DEFAULT_WALLPAPER_SATURATION,
    val scrollMode: WallpaperScrollMode = WallpaperScrollMode.PARALLAX,
    val autoDimDark: Boolean = true,
) {
    /**
     * Effective dim percentage (0..80): adds +35 in dark theme when [autoDimDark] is enabled.
     * Etkin karartma yüzdesi (0..80): [autoDimDark] açıksa koyu temada +%35 ekler.
     */
    fun effectiveDimPercent(dark: Boolean): Int {
        val base = dim.coerceIn(Settings.MIN_WALLPAPER_DIM, Settings.MAX_WALLPAPER_DIM)
        return if (dark && autoDimDark) {
            (base + Settings.WALLPAPER_DARK_AUTO_DIM_BONUS).coerceAtMost(Settings.MAX_WALLPAPER_DIM)
        } else {
            base
        }
    }

    companion object {
        /** Default user wallpaper settings. / Varsayılan kullanıcı duvar kâğıdı ayarları. */
        val DEFAULT = WallpaperAdjustments()

        /** Neutral adjustments (no dim, blur, zoom or auto-dim) for raw previews. / Ham önizlemeler için etkisiz ayarlar. */
        val NONE = WallpaperAdjustments(
            scrollMode = WallpaperScrollMode.FIXED,
            autoDimDark = false,
        )
    }
}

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
    SLOW(1.5f),
    NORMAL(1f),
    FAST(0.6f),
    OFF(0f),
}

/**
 * Overall visual & motion personality of the UI:
 * - EXPRESSIVE: Material 3 Expressive shapes and spring motion (RUBY default).
 * - CLASSIC: standard easing curves instead of springs and slightly more restrained corners.
 *
 * Arayüzün genel görsel ve hareket kişiliği:
 * - EXPRESSIVE: Material 3 Expressive biçimler ve yaylı hareket (RUBY varsayılanı).
 * - CLASSIC: yay yerine standart easing eğrileri ve biraz daha küçük köşeler.
 */
enum class UiStyle { EXPRESSIVE, CLASSIC }

/**
 * Global layout density multiplier applied to settings rows, menu rows, sheets and card paddings.
 * Interactive touch targets are always clamped to at least [MIN_TOUCH_TARGET_DP] (44 dp).
 *
 * Ayar satırları, menü satırları, alt sayfalar ve kart iç boşluklarına uygulanan yoğunluk çarpanı.
 * Etkileşimli dokunma hedefleri her zaman en az [MIN_TOUCH_TARGET_DP] (44 dp) olarak korunur.
 */
enum class UiDensity(val multiplier: Float) {
    SPACIOUS(1.2f),
    COMFORTABLE(1.0f),
    COMPACT(0.85f);

    /** Scales spacing or inner padding by [multiplier]. / Boşluk veya iç dolguyu [multiplier] ile ölçekler. */
    fun scaleSpacing(baseDp: Float): Float = baseDp * multiplier

    /**
     * Scales an interactive row/button height by [multiplier] while never dropping below [minDp] (44 dp).
     * Etkileşimli satır/düğme yüksekliğini [multiplier] ile ölçekler; asla [minDp] (44 dp) altına indirmez.
     */
    fun scaleTouchTarget(baseDp: Float, minDp: Float = MIN_TOUCH_TARGET_DP): Float =
        (baseDp * multiplier).coerceAtLeast(minDp)

    companion object {
        const val MIN_TOUCH_TARGET_DP = 44f
    }
}

/** Border color token for popup menus and bottom sheets. / Açılır menü ve alt sayfaların kenar rengi. */
enum class UiBorderColor { KENAR, VURGU, YAZI }

/** Light source direction for foreground surface shadows. / Ön katman gölgelerinin ışık yönü. */
enum class ShadowDirection { TOP, TOP_LEFT }

/**
 * Corner radius sizing mode:
 * - MATERIAL: component-specific Material 3 shape scale (default).
 * - FIXED: uniform corner radius across every surface.
 *
 * Köşe yuvarlaklığı kipi:
 * - MATERIAL: bileşene göre Material 3 biçim ölçeği (varsayılan).
 * - FIXED: her yüzeyde aynı köşe yarıçapı.
 */
enum class CornerStyle { MATERIAL, FIXED }

/** Fill color role for primary/filled action buttons. / Dolu eylem düğmelerinin renk rolü. */
enum class ButtonColorRole { PRIMARY, SECONDARY, TERTIARY, NEUTRAL }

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
    /** Active theme palette; RUBY preserves ColorSchemeId, others override all tokens. / Etkin tema paleti; RUBY şemayı korur, diğerleri tüm token'ları belirler. */
    val themePalette: ThemePalette = ThemePalette.RUBY,
    /** Dark-mode Catppuccin flavour (light mode always uses Latte). / Koyu mod Catppuccin tadı (açık mod hep Latte). */
    val catppuccinFlavor: CatppuccinFlavor = CatppuccinFlavor.MOCHA,
    /** Automatically picks the closest palette/scheme from the wallpaper. / Duvar kâğıdına en yakın palet/şemayı otomatik seçer. */
    val autoPaletteFromWallpaper: Boolean = false,
    /** Last manually selected palette, restored when autoPaletteFromWallpaper turns off. / Otomatik tema kapatılınca dönülecek son elle seçilen palet. */
    val manualThemePalette: ThemePalette = ThemePalette.RUBY,
    /** Last manually selected RUBY color scheme, restored when autoPaletteFromWallpaper turns off. / Otomatik tema kapatılınca dönülecek son elle seçilen RUBY şeması. */
    val manualColorScheme: ColorSchemeId = ColorSchemeId.TELA,
    /** Last manually selected Catppuccin flavour, restored when autoPaletteFromWallpaper turns off. / Otomatik tema kapatılınca dönülecek son elle seçilen Catppuccin tadı. */
    val manualCatppuccinFlavor: CatppuccinFlavor = CatppuccinFlavor.MOCHA,
    /** Dominant ARGB colors extracted from the current wallpaper (up to 4). / Mevcut duvar kâğıdından çıkarılan baskın ARGB renkler (en çok 4). */
    val extractedWallpaperColors: List<Int> = emptyList(),
    val iconStyle: IconStyle = IconStyle.DEPTH,
    /** Corner radius percentage for ROUNDED app icons (0 = square, 50 = circle). / ROUNDED simgelerin köşe yüzdesi (0 = kare, 50 = daire). */
    val iconCornerPercent: Int = DEFAULT_ICON_CORNER_PERCENT,
    /** Overall UI visual & motion style (Expressive vs Classic). / Arayüz stili (İfadeli / Klasik). */
    val uiStyle: UiStyle = UiStyle.EXPRESSIVE,
    /** Layout density multiplier (Spacious / Comfortable / Compact). / Yerleşim yoğunluğu (Ferah / Rahat / Sıkı). */
    val density: UiDensity = UiDensity.COMFORTABLE,
    /** Full-screen surface opacity (0..100) for Settings, Drawer and Search. / Tam ekran yüzey opaklığı (0..100). */
    val surfaceOpacity: Int = DEFAULT_SURFACE_OPACITY,
    /** Enables custom foreground opacity for widgets, menus and dock surfaces. / Ön katman opaklığını açar. */
    val foregroundLayersEnabled: Boolean = true,
    /** Foreground surface opacity (0..100; 94 matches default widget cards). / Ön katman opaklığı (0..100). */
    val foregroundOpacity: Int = DEFAULT_FOREGROUND_OPACITY,
    /** Adds a subtle 1 dp `yazi` 10% outline to cards, pills and widgets. / Kart, hap ve widget'lara ince kenar ekler. */
    val layerOutline: Boolean = false,
    /** Enables borders around popup menus and bottom sheets. / Açılır menü ve alt sayfa kenarlığını açar. */
    val borderEnabled: Boolean = true,
    /** Border color token for popup menus and bottom sheets. / Açılır menü ve alt sayfa kenar rengi. */
    val borderColor: UiBorderColor = UiBorderColor.KENAR,
    /** Border stroke width in dp (0.5..3.0, default 1.0). / Kenarlık kalınlığı dp (0,5..3,0; varsayılan 1,0). */
    val borderWidthDp: Float = DEFAULT_BORDER_WIDTH_DP,
    /** Enables static pre-blurred wallpaper backdrop behind translucent foreground surfaces. / Statik arka plan bulanıklığını açar. */
    val backgroundBlurEnabled: Boolean = true,
    /** Static backdrop blur amount (0..100, default 40). / Arka plan bulanıklık düzeyi (0..100, varsayılan 40). */
    val backgroundBlur: Int = DEFAULT_BACKGROUND_BLUR,
    /** Enables elevation shadows on widgets, menus and dock surfaces. / Widget, menü ve dock gölgelerini açar. */
    val shadowEnabled: Boolean = true,
    /** Shadow strength (0..100; 50 matches default elevation). / Gölge yoğunluğu (0..100; 50 = varsayılan). */
    val shadowStrength: Int = DEFAULT_SHADOW_STRENGTH,
    /** Light direction for surface shadows (Top / Top-left). / Gölge ışık yönü (Üst / Üst-sol). */
    val shadowDirection: ShadowDirection = ShadowDirection.TOP,
    /** Corner sizing mode (Material scale vs Fixed uniform radius). / Köşe stili (Material / Sabit). */
    val cornerStyle: CornerStyle = CornerStyle.MATERIAL,
    /** Global UI corner roundness strength (0 = sharp, 50 = default Material, 100 = extra round). / Köşe yuvarlaklık gücü (0..100, 50 = varsayılan). */
    val cornerStrength: Int = DEFAULT_CORNER_STRENGTH,
    /** Color role for filled buttons (Primary / Secondary / Tertiary / Neutral). / Dolu düğme rengi rolü. */
    val buttonColor: ButtonColorRole = ButtonColorRole.PRIMARY,
    /** Color saturation percentage (0..200, 100 = default) for tonal cards and badges. / Tonlu kart ve rozetlerin doygunluğu (0..200). */
    val containerSaturation: Int = DEFAULT_CONTAINER_SATURATION,
    /** Popup menu background opacity (0..100, default 100). / Açılır menü zemin opaklığı (0..100). */
    val menuOpacity: Int = DEFAULT_MENU_OPACITY,
    /** Bottom sheet background opacity (0..100, default 100). / Alt sayfa zemin opaklığı (0..100). */
    val sheetOpacity: Int = DEFAULT_SHEET_OPACITY,
    /** Enables background scrim dimming when menus or sheets are open. / Menü ve alt sayfa arkasında karartmayı açar. */
    val scrimEnabled: Boolean = true,
    /** Scrim dim amount (0..80, default 50). / Arka plan karartma düzeyi (0..80, varsayılan 50). */
    val scrimAmount: Int = DEFAULT_SCRIM_AMOUNT,
    val font: FontChoice = FontChoice.INTER,
    val wallpaperKind: WallpaperKind = WallpaperKind.RUBY,
    /** Bumped on every new photo so cached bitmaps reload. / Her yeni fotoğrafta artar; önbellekteki görsel yenilenir. */
    val wallpaperPhotoVersion: Long = 0L,
    /** Normalized horizontal pan (-1..1) for RUBY/PHOTO wallpaper. / Yatay konum kaydırması (-1..1). */
    val wallpaperOffsetX: Float = 0f,
    /** Normalized vertical pan (-1..1) for RUBY/PHOTO wallpaper. / Dikey konum kaydırması (-1..1). */
    val wallpaperOffsetY: Float = 0f,
    /** Wallpaper zoom scale (1.0..3.0). / Duvar kâğıdı yakınlaştırma (1,0..3,0). */
    val wallpaperZoom: Float = DEFAULT_WALLPAPER_ZOOM,
    /** Wallpaper blur percentage (0..100, maps up to 40 dp on API 31+). / Bulanıklık yüzdesi (0..100, API 31+ en çok 40 dp). */
    val wallpaperBlur: Int = DEFAULT_WALLPAPER_BLUR,
    /** Wallpaper dimming percentage (0..80). / Karartma yüzdesi (0..80). */
    val wallpaperDim: Int = DEFAULT_WALLPAPER_DIM,
    /** Wallpaper saturation percentage (0..200, 100 = normal). / Doygunluk yüzdesi (0..200, 100 = normal). */
    val wallpaperSaturation: Int = DEFAULT_WALLPAPER_SATURATION,
    /** Wallpaper horizontal scroll mode on home pages. / Ana ekran sayfalarında duvar kâğıdı kaydırma kipi. */
    val wallpaperScrollMode: WallpaperScrollMode = WallpaperScrollMode.PARALLAX,
    /** Automatically adds +35% dim (capped at 80%) in dark theme. / Koyu temada karartmaya +%35 ekler (üst sınır 80). */
    val wallpaperAutoDimDark: Boolean = true,
    /** Mirrors RUBY's crystal/photo wallpaper to the Android system wallpaper (home only) so Recents matches RUBY. / Son uygulamalar ekranı RUBY gibi görünsün diye sistem duvar kâğıdını eşitler. */
    val syncSystemWallpaper: Boolean = true,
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
    /** Allows weather widget and Glance weather line to query Open-Meteo (H5). / Hava widget'ı ve Bir bakışta havası için Open-Meteo erişimi (H5). */
    val networkWeatherEnabled: Boolean = false,
    /** True once the user accepted the one-time weather network notice (H5). / Kullanıcı hava internet bildirimini bir kez onayladıysa true (H5). */
    val networkWeatherNoticed: Boolean = false,
    /** True once the user accepted the one-time search web suggestions network notice (H5). / Kullanıcı arama önerisi internet bildirimini bir kez onayladıysa true (H5). */
    val networkSearchSuggestionsNoticed: Boolean = false,
    /** Allows background and manual GitHub Releases update checks (H5). / GitHub Releases güncelleme denetimine izin verir (H5). */
    val networkUpdatesEnabled: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val haptics: HapticsLevel = HapticsLevel.LIGHT,
    /** The "make RUBY default" card was closed by the user. / "RUBY'yi varsayılan yap" kartı kullanıcı tarafından kapatıldı. */
    val defaultHomePromptDismissed: Boolean = false,
) {
    fun wallpaperAdjustments(): WallpaperAdjustments = WallpaperAdjustments(
        offsetX = wallpaperOffsetX,
        offsetY = wallpaperOffsetY,
        zoom = wallpaperZoom,
        blur = wallpaperBlur,
        dim = wallpaperDim,
        saturation = wallpaperSaturation,
        scrollMode = wallpaperScrollMode,
        autoDimDark = wallpaperAutoDimDark,
    )

    companion object {
        val GRID_COLUMN_OPTIONS = listOf(4, 5)
        val GRID_ROW_OPTIONS = listOf(4, 5, 6)
        const val MIN_ICON_CORNER_PERCENT = 0
        const val MAX_ICON_CORNER_PERCENT = 50
        const val DEFAULT_ICON_CORNER_PERCENT = 32
        const val MIN_CORNER_STRENGTH = 0
        const val MAX_CORNER_STRENGTH = 100
        const val DEFAULT_CORNER_STRENGTH = 50
        const val MIN_OPACITY = 0
        const val MAX_OPACITY = 100
        const val DEFAULT_SURFACE_OPACITY = 100
        const val DEFAULT_FOREGROUND_OPACITY = 94
        const val DEFAULT_MENU_OPACITY = 100
        const val DEFAULT_SHEET_OPACITY = 100
        // Per-surface bounds alias the shared 0..100 range so each slider can diverge later.
        // Yüzey başına sınırlar ortak 0..100 aralığına bağlı; ileride ayrı ayrı değişebilsin diye.
        const val MIN_SURFACE_OPACITY = MIN_OPACITY
        const val MAX_SURFACE_OPACITY = MAX_OPACITY
        const val MIN_FOREGROUND_OPACITY = MIN_OPACITY
        const val MAX_FOREGROUND_OPACITY = MAX_OPACITY
        const val MIN_MENU_OPACITY = MIN_OPACITY
        const val MAX_MENU_OPACITY = MAX_OPACITY
        const val MIN_SHEET_OPACITY = MIN_OPACITY
        const val MAX_SHEET_OPACITY = MAX_OPACITY
        const val DEFAULT_FOREGROUND_LAYERS_ENABLED = true
        const val DEFAULT_LAYER_OUTLINE = false
        const val DEFAULT_BORDER_ENABLED = true
        const val DEFAULT_BACKGROUND_BLUR_ENABLED = true
        const val DEFAULT_SHADOW_ENABLED = true
        const val DEFAULT_SCRIM_ENABLED = true
        const val MIN_BORDER_WIDTH_DP = 0.5f
        const val MAX_BORDER_WIDTH_DP = 3.0f
        const val DEFAULT_BORDER_WIDTH_DP = 1.0f
        const val MIN_BACKGROUND_BLUR = 0
        const val MAX_BACKGROUND_BLUR = 100
        const val DEFAULT_BACKGROUND_BLUR = 40
        const val MIN_SHADOW_STRENGTH = 0
        const val MAX_SHADOW_STRENGTH = 100
        const val DEFAULT_SHADOW_STRENGTH = 50
        const val MIN_CONTAINER_SATURATION = 0
        const val MAX_CONTAINER_SATURATION = 200
        const val DEFAULT_CONTAINER_SATURATION = 100
        const val MIN_SCRIM_AMOUNT = 0
        const val MAX_SCRIM_AMOUNT = 80
        const val DEFAULT_SCRIM_AMOUNT = 50
        const val MIN_WALLPAPER_OFFSET = -1f
        const val MAX_WALLPAPER_OFFSET = 1f
        const val MIN_WALLPAPER_ZOOM = 1f
        const val MAX_WALLPAPER_ZOOM = 3f
        const val DEFAULT_WALLPAPER_ZOOM = 1f
        const val MIN_WALLPAPER_BLUR = 0
        const val MAX_WALLPAPER_BLUR = 100
        const val DEFAULT_WALLPAPER_BLUR = 0
        const val MIN_WALLPAPER_DIM = 0
        const val MAX_WALLPAPER_DIM = 80
        const val DEFAULT_WALLPAPER_DIM = 0
        const val WALLPAPER_DARK_AUTO_DIM_BONUS = 35
        const val MIN_WALLPAPER_SATURATION = 0
        const val MAX_WALLPAPER_SATURATION = 200
        const val DEFAULT_WALLPAPER_SATURATION = 100
    }
}

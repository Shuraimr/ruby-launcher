// Hand-curated Android system settings catalog (~32 entries) with TR/EN matching, filtered by device resolvability.
// Cihazda çözülebilenlerle filtrelenmiş, TR/EN eşleşmeli elle derlenmiş Android sistem ayarları kataloğu (~32 kayıt).
package com.shurai.ruby.feature.search.provider

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import com.shurai.ruby.feature.search.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale

class SettingsSearchProvider(
    private val context: Context,
    private val localeProvider: () -> Locale = { Locale.getDefault() },
) : SearchProvider {

    override val id: String = ID
    override val order: Int = ORDER
    override val sectionTitleRes: Int = R.string.search_section_settings

    private val resolveMutex = Mutex()
    private var resolvedCatalog: List<ResolvedEntry>? = null

    override fun search(query: String): Flow<List<SearchResult>> = flow {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            emit(emptyList())
            return@flow
        }
        val entries = loadResolvedCatalog()
        val isTurkish = localeProvider().language.equals("tr", ignoreCase = true)

        val matched = entries.mapNotNull { entry ->
            val titleScore = maxOf(
                AppSearchProvider.score(entry.spec.titleTr, trimmed),
                AppSearchProvider.score(entry.spec.titleEn, trimmed),
            )
            val keywordScore = entry.spec.keywords.maxOfOrNull { kw ->
                AppSearchProvider.score(kw, trimmed)
            } ?: 0

            // Prefer direct title matches over keyword-only matches.
            // Doğrudan başlık eşleşmesi yalnızca anahtar kelime eşleşmesinden önde gelir.
            val totalScore = when {
                titleScore > 0 -> titleScore + TITLE_BONUS
                keywordScore > 0 -> keywordScore
                else -> 0
            }
            if (totalScore > 0) {
                val title = if (isTurkish) entry.spec.titleTr else entry.spec.titleEn
                SearchResult.Setting(
                    key = entry.spec.key,
                    title = title,
                    action = entry.action,
                    score = totalScore,
                )
            } else {
                null
            }
        }.sortedWith(
            compareByDescending<SearchResult.Setting> { it.score }
                .thenBy { it.title.length }
                .thenBy { it.title.lowercase() },
        ).take(MAX_RESULTS)

        emit(matched)
    }.flowOn(Dispatchers.IO)

    private suspend fun loadResolvedCatalog(): List<ResolvedEntry> = resolveMutex.withLock {
        resolvedCatalog?.let { return@withLock it }
        val pm = context.packageManager
        val available = CATALOG.mapNotNull { spec ->
            val resolvedAction = spec.actions.firstOrNull { action -> canResolve(pm, action) }
                ?: return@mapNotNull null
            ResolvedEntry(spec = spec, action = resolvedAction)
        }
        resolvedCatalog = available
        available
    }

    private fun canResolve(packageManager: PackageManager, action: String): Boolean = runCatching {
        val intent = Intent(action)
        val info = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        info != null
    }.getOrDefault(false)

    private data class SettingSpec(
        val key: String,
        val titleTr: String,
        val titleEn: String,
        val keywords: List<String>,
        val actions: List<String>,
    )

    private data class ResolvedEntry(
        val spec: SettingSpec,
        val action: String,
    )

    companion object {
        const val ID = "settings"
        const val ORDER = 30
        private const val MAX_RESULTS = 3
        private const val TITLE_BONUS = 50

        private val CATALOG: List<SettingSpec> = listOf(
            SettingSpec(
                key = "wifi",
                titleTr = "Wi-Fi",
                titleEn = "Wi-Fi",
                keywords = listOf("wifi", "kablosuz", "ag", "internet", "wireless", "network", "wlan"),
                actions = listOf(Settings.ACTION_WIFI_SETTINGS),
            ),
            SettingSpec(
                key = "bluetooth",
                titleTr = "Bluetooth",
                titleEn = "Bluetooth",
                keywords = listOf("bluetooth", "kulaklik", "cihaz", "eslestirme", "baglanti", "headphone", "pair"),
                actions = listOf(Settings.ACTION_BLUETOOTH_SETTINGS),
            ),
            SettingSpec(
                key = "mobile_data",
                titleTr = "Mobil veri",
                titleEn = "Mobile data",
                keywords = listOf("mobil", "veri", "hucresel", "sim", "hat", "cellular", "mobile", "data", "roaming"),
                actions = listOf(
                    Settings.ACTION_DATA_USAGE_SETTINGS,
                    Settings.ACTION_DATA_ROAMING_SETTINGS,
                    Settings.ACTION_WIRELESS_SETTINGS,
                ),
            ),
            SettingSpec(
                key = "airplane_mode",
                titleTr = "Uçak modu",
                titleEn = "Airplane mode",
                keywords = listOf("ucak", "modu", "cevrimdisi", "airplane", "flight", "offline"),
                actions = listOf(Settings.ACTION_AIRPLANE_MODE_SETTINGS),
            ),
            SettingSpec(
                key = "display",
                titleTr = "Ekran",
                titleEn = "Display",
                keywords = listOf("ekran", "yazi tipi", "yenileme", "zaman asimi", "display", "screen", "font", "timeout"),
                actions = listOf(Settings.ACTION_DISPLAY_SETTINGS),
            ),
            SettingSpec(
                key = "brightness",
                titleTr = "Parlaklık",
                titleEn = "Brightness",
                keywords = listOf("parlaklik", "isik", "otomatik parlaklik", "brightness", "adaptive"),
                actions = listOf(Settings.ACTION_DISPLAY_SETTINGS),
            ),
            SettingSpec(
                key = "dark_theme",
                titleTr = "Karanlık tema",
                titleEn = "Dark theme",
                keywords = listOf("karanlik", "koyu", "tema", "gece", "dark", "theme", "night", "mode"),
                actions = listOf("android.settings.DARK_THEME_SETTINGS", Settings.ACTION_DISPLAY_SETTINGS),
            ),
            SettingSpec(
                key = "sound",
                titleTr = "Ses",
                titleEn = "Sound",
                keywords = listOf("ses", "zil", "medya", "ses seviyesi", "sound", "volume", "ringtone", "audio"),
                actions = listOf(Settings.ACTION_SOUND_SETTINGS),
            ),
            SettingSpec(
                key = "vibration",
                titleTr = "Titreşim",
                titleEn = "Vibration",
                keywords = listOf("titresim", "dokunsal", "haptik", "vibration", "vibrate", "haptics"),
                actions = listOf(Settings.ACTION_SOUND_SETTINGS),
            ),
            SettingSpec(
                key = "notifications",
                titleTr = "Bildirimler",
                titleEn = "Notifications",
                keywords = listOf("bildirim", "bildirimler", "uyari", "notification", "notifications", "alerts"),
                actions = listOf(
                    "android.settings.NOTIFICATION_SETTINGS",
                    Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS,
                ),
            ),
            SettingSpec(
                key = "battery",
                titleTr = "Pil",
                titleEn = "Battery",
                keywords = listOf("pil", "batarya", "sarj", "enerji", "tasarruf", "battery", "power", "charge"),
                actions = listOf(Intent.ACTION_POWER_USAGE_SUMMARY, Settings.ACTION_BATTERY_SAVER_SETTINGS),
            ),
            SettingSpec(
                key = "storage",
                titleTr = "Depolama",
                titleEn = "Storage",
                keywords = listOf("depolama", "hafiza", "alan", "bellek", "storage", "space", "memory"),
                actions = listOf(Settings.ACTION_INTERNAL_STORAGE_SETTINGS),
            ),
            SettingSpec(
                key = "apps",
                titleTr = "Uygulamalar",
                titleEn = "Apps",
                keywords = listOf("uygulamalar", "izinler", "kaldir", "apps", "applications", "permissions"),
                actions = listOf(
                    Settings.ACTION_APPLICATION_SETTINGS,
                    Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS,
                ),
            ),
            SettingSpec(
                key = "default_apps",
                titleTr = "Varsayılan uygulamalar",
                titleEn = "Default apps",
                keywords = listOf("varsayilan", "baslatici", "tarayici", "default", "launcher", "home", "browser"),
                actions = listOf(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            ),
            SettingSpec(
                key = "location",
                titleTr = "Konum",
                titleEn = "Location",
                keywords = listOf("konum", "gps", "yer", "harita", "location"),
                actions = listOf(Settings.ACTION_LOCATION_SOURCE_SETTINGS),
            ),
            SettingSpec(
                key = "privacy",
                titleTr = "Gizlilik",
                titleEn = "Privacy",
                keywords = listOf("gizlilik", "izin", "veri", "privacy", "permissions"),
                actions = listOf(Settings.ACTION_PRIVACY_SETTINGS),
            ),
            SettingSpec(
                key = "security",
                titleTr = "Güvenlik",
                titleEn = "Security",
                keywords = listOf("guvenlik", "parmak izi", "yuz tanima", "biyometrik", "security", "biometric", "fingerprint"),
                actions = listOf(Settings.ACTION_SECURITY_SETTINGS),
            ),
            SettingSpec(
                key = "screen_lock",
                titleTr = "Ekran kilidi",
                titleEn = "Screen lock",
                keywords = listOf("ekran kilidi", "kilit", "sifre", "pin", "desen", "screen lock", "lock", "password", "pattern"),
                actions = listOf("android.settings.LOCKSCREEN_SETTINGS", Settings.ACTION_SECURITY_SETTINGS),
            ),
            SettingSpec(
                key = "accounts",
                titleTr = "Hesaplar",
                titleEn = "Accounts",
                keywords = listOf("hesaplar", "senkronizasyon", "google", "accounts", "sync", "passkey"),
                actions = listOf(Settings.ACTION_SYNC_SETTINGS),
            ),
            SettingSpec(
                key = "language",
                titleTr = "Dil",
                titleEn = "Language",
                keywords = listOf("dil", "bolge", "turkce", "ingilizce", "language", "locale", "region"),
                actions = listOf(Settings.ACTION_LOCALE_SETTINGS),
            ),
            SettingSpec(
                key = "keyboard",
                titleTr = "Klavye",
                titleEn = "Keyboard",
                keywords = listOf("klavye", "giris", "yazma", "keyboard", "input", "ime"),
                actions = listOf(Settings.ACTION_INPUT_METHOD_SETTINGS),
            ),
            SettingSpec(
                key = "date_time",
                titleTr = "Tarih ve saat",
                titleEn = "Date & time",
                keywords = listOf("tarih", "saat", "saat dilimi", "date", "time", "timezone", "clock"),
                actions = listOf(Settings.ACTION_DATE_SETTINGS),
            ),
            SettingSpec(
                key = "accessibility",
                titleTr = "Erişilebilirlik",
                titleEn = "Accessibility",
                keywords = listOf("erisilebilirlik", "talkback", "buyutme", "altyazi", "accessibility", "caption"),
                actions = listOf(Settings.ACTION_ACCESSIBILITY_SETTINGS),
            ),
            SettingSpec(
                key = "developer_options",
                titleTr = "Geliştirici seçenekleri",
                titleEn = "Developer options",
                keywords = listOf("gelistirici", "adb", "usb", "hata ayiklama", "developer", "options", "debug"),
                actions = listOf(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS),
            ),
            SettingSpec(
                key = "about_phone",
                titleTr = "Telefon hakkında",
                titleEn = "About phone",
                keywords = listOf("telefon hakkinda", "cihaz", "model", "imei", "surum", "android", "about", "phone", "device", "info"),
                actions = listOf(Settings.ACTION_DEVICE_INFO_SETTINGS),
            ),
            SettingSpec(
                key = "system_update",
                titleTr = "Sistem güncellemesi",
                titleEn = "System update",
                keywords = listOf("sistem", "guncelleme", "yazilim", "ota", "system", "update", "software"),
                actions = listOf("android.settings.SYSTEM_UPDATE_SETTINGS"),
            ),
            SettingSpec(
                key = "nfc",
                titleTr = "NFC",
                titleEn = "NFC",
                keywords = listOf("nfc", "temassiz", "odeme", "contactless", "tap", "pay"),
                actions = listOf(Settings.ACTION_NFC_SETTINGS),
            ),
            SettingSpec(
                key = "data_saver",
                titleTr = "Veri tasarrufu",
                titleEn = "Data saver",
                keywords = listOf("veri tasarrufu", "kota", "arka plan", "data saver", "background"),
                actions = listOf("android.settings.DATA_SAVER_SETTINGS", Settings.ACTION_DATA_USAGE_SETTINGS),
            ),
            SettingSpec(
                key = "do_not_disturb",
                titleTr = "Rahatsız etmeyin",
                titleEn = "Do Not Disturb",
                keywords = listOf("rahatsiz etmeyin", "sessiz", "dnd", "do not disturb", "zen", "quiet"),
                actions = listOf(
                    "android.settings.ZEN_MODE_SETTINGS",
                    "android.settings.ZEN_MODE_PRIORITY_SETTINGS",
                ),
            ),
            SettingSpec(
                key = "printing",
                titleTr = "Yazdırma",
                titleEn = "Printing",
                keywords = listOf("yazdirma", "yazici", "print", "printer"),
                actions = listOf(Settings.ACTION_PRINT_SETTINGS),
            ),
            SettingSpec(
                key = "vpn",
                titleTr = "VPN",
                titleEn = "VPN",
                keywords = listOf("vpn", "ozel ag", "tunel", "proxy"),
                actions = listOf(Settings.ACTION_VPN_SETTINGS),
            ),
            SettingSpec(
                key = "hotspot",
                titleTr = "Hotspot",
                titleEn = "Hotspot",
                keywords = listOf("hotspot", "erisim noktasi", "internet paylasimi", "tethering", "paylasim"),
                actions = listOf("android.settings.TETHER_SETTINGS", Settings.ACTION_WIRELESS_SETTINGS),
            ),
        )
    }
}

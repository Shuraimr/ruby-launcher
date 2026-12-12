# Görev 03b — Arama Raporu

## Dosyalar (yalnızca `feature/search/`)

**Yeni:**
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/CalculatorEngine.kt` — özyinelemeli iniş `BigDecimal` hesap makinesi (Türkçe virgül/binlik, `+ - * / × ÷ ^ % ( )`, üs/derinlik koruması, yerel biçimlendirme).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/CalculatorSearchProvider.kt` — `calculator` (`order = -10`).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/ShortcutsSearchProvider.kt` — `shortcuts` (`order = 10`), çoklu profil 30 sn önbellek + IO simge yükleyici/LRU önbellek.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/ContactsSearchProvider.kt` — `contacts` (`order = 20`), izin satırı veya `CONTENT_FILTER_URI` (en çok 4, ilk telefon) + IO fotoğraf yükleyici/LRU önbellek.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/SettingsSearchProvider.kt` — `settings` (`order = 30`), 32 kayıtlık TR/EN katalog, IO'da `resolveActivity` ile süzülü, en çok 3.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/platform/SearchActions.kt` — IO'da intent başlatıcılar (`ACTION_VIEW`, `market://`, `ACTION_DIAL`, `ACTION_SENDTO`, ayarlar, uygulama bilgisi) ve `ClipboardManager`.
- `feature/search/src/test/kotlin/com/shurai/ruby/feature/search/provider/CalculatorEngineTest.kt` — birim testleri.

**Güncellenen:**
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/SearchProvider.kt` — yeni `SearchResult` alt tipleri (`Calculator`, `Shortcut`, `Contact`, `ContactsPermissionPrompt`, `Setting`, `PlayStore`).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/WebSearchProvider.kt` — IO'da Play Store (`market://`) çözünürlük denetimi ve `PlayStore` satırı.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/vm/SearchViewModel.kt` — `Settings.disabledSearchProviders` filtresi (`apps` kapatılamaz), `Settings.webSearchEngine.searchUrl(query)`, yeni eylemler, klavye "ara"da en alttaki ilk sonuç (hesap makinesiyse kopyalama + 1,5 sn onay).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/di/SearchModule.kt` — 6 sağlayıcı + `SearchActions` Koin bağları.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/ui/SearchOverlay.kt` — Figma 29 kart/satır düzeni, `RequestPermission` + `ON_RESUME` izin tazeleme, `key` kullanımı.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/ui/SearchIcons.kt` — yerel Material vektör simgeleri (`Call`, `Sms`, `Person`, `ContentCopy`, `Check`, `Store`, `Shortcut`).
- `feature/search/src/main/res/values/strings.xml`, `values-tr/strings.xml` — İngilizce/Türkçe metinler.

*(Dokunulmadı: `AppSearchProvider.kt`, `feature/search/build.gradle.kts` — `androidx-activity-compose` zaten convention plugin'den geliyor — ve `core/*`, `app/*`, diğer `feature/*`.)*

## Manifest ve `core/*` ihtiyaçları

**`app/src/main/AndroidManifest.xml`:**
1. `<uses-permission android:name="android.permission.READ_CONTACTS" />`
2. `<queries>` içine eklenecekler (`resolveActivity` görünürlüğü için; Android 11+):
   - Play Store tespiti: `<intent><action android:name="android.intent.action.VIEW" /><data android:scheme="market" /></intent>` (veya `<package android:name="com.android.vending" />`).
   - SMS / kişi kartı / web:
     - `<intent><action android:name="android.intent.action.SENDTO" /><data android:scheme="smsto" /></intent>`
     - `<intent><action android:name="android.intent.action.VIEW" /><data android:scheme="https" /></intent>`
   - Sistem ayarları `resolveActivity`: `<package android:name="com.android.settings" />` (bazı cihazlarda varsayılan launcher değilken `resolveActivity(Intent(Settings.ACTION_*))` paket görünürlüğü nedeniyle `null` dönebilir).

**`core/*` (03a / sonraki temizlik):**
- 03a'nın `Settings.disabledSearchProviders: Set<String>` ve `Settings.webSearchEngine: WebSearchEngine` (`fun searchUrl(query: String): String`) alanlarını eklediği varsayıldı; `searchUrl(query)`'nin URL kodlamasını kendi içinde yaptığı varsayıldı (ham kırpılmış sorgu geçiliyor).
- Sonraki temizlikte `ShortcutsSearchProvider` içindeki tüm-profil kısayol sorgusu/simge yükleme `core:platform/ShortcutsSource.kt`'ye, `SearchIcons` vektörleri `core:designsystem/RubyIcons.kt`'ye taşınabilir.

## Emin olunmayan / cihazda doğrulanacak API'ler

- **Resmî SDK sabiti olmayan ayar eylemleri** (`SettingsSearchProvider.kt`):
  - `"android.settings.DARK_THEME_SETTINGS"` (yedek: `ACTION_DISPLAY_SETTINGS`)
  - `"android.settings.NOTIFICATION_SETTINGS"` (yedek: `ACTION_ALL_APPS_NOTIFICATION_SETTINGS`)
  - `"android.settings.LOCKSCREEN_SETTINGS"` (yedek: `ACTION_SECURITY_SETTINGS`)
  - `"android.settings.DATA_SAVER_SETTINGS"` (yedek: `ACTION_DATA_USAGE_SETTINGS`)
  - `"android.settings.TETHER_SETTINGS"` (yedek: `ACTION_WIRELESS_SETTINGS`)
  - `"android.settings.SYSTEM_UPDATE_SETTINGS"` ve `"android.settings.ZEN_MODE_SETTINGS"` / `"android.settings.ZEN_MODE_PRIORITY_SETTINGS"` (yedeksiz; cihazda çözülmezse `resolveActivity` otomatik gizler).
- **`Settings.ACTION_ALL_APPS_NOTIFICATION_SETTINGS`**: API 31+ (`minSdk = 31` ile uyumlu), ama derlemede kontrol edilmeli.
- **`LocalLifecycleOwner`**: `androidx.lifecycle.compose.LocalLifecycleOwner` (`lifecycle-runtime-compose` 2.11.1) kullanıldı.
- **Kabuk/derleme kapalı** olduğundan derleme ve `CalculatorEngineTest` henüz çalıştırılmadı.

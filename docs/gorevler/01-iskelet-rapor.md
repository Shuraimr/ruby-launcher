# Görev 01b — İskelet Devam Raporu (2026-12-12)

Kabuk komutu çalıştırılmadı, derleme yapılmadı; `core/*` ve `build-logic/` değiştirilmedi. Tüm tasarım güncellemeleri (`01b-iskelet-devam.md`) uygulandı.

## Oluşturulan dosyalar

### `feature:home`
- `feature/home/build.gradle.kts`
- `feature/home/src/main/res/values/strings.xml`
- `feature/home/src/main/res/values-tr/strings.xml`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/platform/HomePlatformHelpers.kt`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/vm/HomeViewModel.kt`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeIcons.kt`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeFloatingPanel.kt`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeMenus.kt`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/di/HomeModule.kt`

### `feature:drawer`
- `feature/drawer/build.gradle.kts`
- `feature/drawer/src/main/res/values/strings.xml`
- `feature/drawer/src/main/res/values-tr/strings.xml`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/platform/DrawerPlatformHelpers.kt`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/vm/DrawerViewModel.kt`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerIcons.kt`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerAppMenu.kt`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerOverlay.kt`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/di/DrawerModule.kt`

### `feature:search` + birim test
- `feature/search/build.gradle.kts`
- `feature/search/src/main/res/values/strings.xml`
- `feature/search/src/main/res/values-tr/strings.xml`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/TurkishNormalizer.kt`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/SearchProvider.kt`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/AppSearchProvider.kt`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/WebSearchProvider.kt`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/vm/SearchViewModel.kt`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/ui/SearchIcons.kt`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/ui/SearchOverlay.kt`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/di/SearchModule.kt`
- `feature/search/src/test/kotlin/com/shurai/ruby/feature/search/provider/AppSearchProviderTest.kt`

### `feature:settings`
- `feature/settings/build.gradle.kts`
- `feature/settings/src/main/res/values/strings.xml`
- `feature/settings/src/main/res/values-tr/strings.xml`
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/vm/SettingsViewModel.kt`
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsScreen.kt`
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/di/SettingsModule.kt`

### `app`
- `app/build.gradle.kts`
- `app/proguard-rules.pro`
- `app/src/main/AndroidManifest.xml`
- `app/src/main/res/values/strings.xml`
- `app/src/main/res/values-tr/strings.xml`
- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values-night/themes.xml`
- `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml`
- `app/src/main/res/drawable/ic_launcher_background.xml`
- `app/src/main/res/drawable/ic_launcher_foreground.xml`
- `app/src/main/res/drawable/ic_launcher_monochrome.xml`
- `app/src/main/kotlin/com/shurai/ruby/PlatformAppIconLoader.kt`
- `app/src/main/kotlin/com/shurai/ruby/RubyApp.kt`
- `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt`
- `app/src/main/kotlin/com/shurai/ruby/MainActivity.kt`

## Core'a taşınmalı / eklenmeli (`core/*` dondurulduğu için yerel yazılanlar)
- **`core:designsystem` (`RubySearchBar`):** 48 dp arama hapı (salt okunur + sesli arama düğmeli, ve 44 dp temizle düğmeli yazılabilir sürüm) şu an `feature:home`, `feature:drawer`, `feature:search` içinde yerel yazıldı; core'a taşınmalı.
- **`core:designsystem` (`RubyIcons`):** `Mic`, `Disable` (block), `RemoveFromHome`, `ArrowOutward` simgeleri `RubyIcons` içine eklenmeli; şu an feature içi yerel vektörlerde.
- **`core:designsystem` (ortak uzun basma menüsü):** `HomeAppMenuOverlay` ve `DrawerAppMenuOverlay` aynı 264 dp kart + karartma üstü simge yapısını kullanıyor; ortak bileşen core'a taşınabilir.
- **`core:platform` (`ShortcutsSource`):** Kısayol simgesi yükleme (`LauncherApps.getShortcutIconDrawable`) eklenmeli; şu an `HomeSystemExtras` ve `DrawerSystemExtras` içinde yerel.
- **`core:platform` (`AppLauncher` / `AppsSource`):** Sistem uygulaması (`ApplicationInfo.FLAG_SYSTEM`) sorgusu eklenmeli; şu an yerel helper'larda.
- **`core:platform` (`SystemActions`):** Takvim (`CATEGORY_APP_CALENDAR`), alarmlar (`AlarmClock.ACTION_SHOW_ALARMS`), sesli arama çözümleme/başlatma (`RecognizerIntent.ACTION_WEB_SEARCH` / `ACTION_VOICE_COMMAND`) ve `AlarmManager.getNextAlarmClock()` + tarih yayın gözlemcisi eklenmeli.
- **`core:data` (`HomeRepository` & `HomeGrid`):** `HomeRepository.addToFirstFreeCell` şu an dolu olunca yeni sayfa (`page + 1`) açıyor; tek sayfa kuralı için `page = 0` ile sınırlandırılmalı (şimdilik `DrawerViewModel` sayfa 0 doluluk kontrolüyle koruyor). Dock üst sınırı 5 olduğundan `HomeGrid.DOCK_SIZE` gerekiyorsa 5'e çekilebilir (ilk kurulum 4 kalsa da).

## Bilinen eksikler (görev kapsamı dışı)
- Kişiler ve Ayarlar arama sağlayıcıları bu görevde yok (`SearchProvider` + Koin `bind`/`getAll` + `sectionTitleRes` mekanizması hazır).
- Klasör oluşturma / sürükle-bırak ve widget ekleme bu görevde yok.
- Release imzalama yapılandırması yok.
- `app/res/values/themes.xml` içinde `Theme.Material3.DayNight.NoActionBar` yerine framework `android:Theme.Material(.Light).NoActionBar` kullanıldı çünkü XML `com.google.android.material:material` bağımlılığı `libs.versions.toml`'da yok (Compose Material 3 kullanılıyor).

## Emin olunmayan API'ler (derlemede kontrol edilmeli)
- **Navigation 3 (`1.2.2`):** `androidx.navigation3.ui.NavDisplay(backStack, onBack = { ... }, entryProvider = { NavEntry(route) { ... } })` imzası ve `NavEntry` paket/kurucu parametreleri (`RubyRoot.kt`).
- **Compose Foundation (`2026.12.00`):** `AnchoredDraggableState(initialValue)`, `AnchoredDraggableDefaults.flingBehavior(state)`, `animateTo`/`snapTo` uzantı importları (`DrawerOverlay.kt`).
- **Koin (`4.2.2`):** `org.koin.compose.koinInject` ve `org.koin.androidx.compose.koinViewModel` importları + `single { ... } bind SearchProvider::class` ile `getAll<SearchProvider>()` çözünürlüğü (`SearchModule.kt`, `RubyRoot.kt`).
- **`feature:search` `@StringRes`:** `androidx.annotation.StringRes` geçişli bağımlılık olarak gelmezse `feature/search/build.gradle.kts`'e `libs.androidx.core.ktx` eklenmesi gerekebilir.

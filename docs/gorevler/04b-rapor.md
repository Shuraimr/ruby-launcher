# Görev 04b — Rapor (Çekmece v2)

## Değişen / Eklenen Dosyalar

- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/data/UsageCounter.kt` *(yeni)* — `SharedPreferences` tabanlı yerel açılış sayacı (`paket/sınıf → zaman damgaları`, son 14 gün, en çok 50 uygulama × 50 kayıt, tüm okuma/yazmalar `Dispatchers.IO` üzerinde).
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/platform/DrawerPlatformHelpers.kt` — `DrawerSystemExtras.loadInstallTimes(keys)` eklendi (`PackageManager.getPackageInfo(...).firstInstallTime`, iş profili uygulamaları için `LauncherApps.getActivityList(...).firstInstallTime` yedeği, `Dispatchers.IO`).
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/vm/DrawerViewModel.kt` — `DrawerSort { AZ, FREQUENT, RECENT }` (geçici, `TODO(claude)` ile), `frequentApps` (son 14 gün ilk 4), `newAppIds` (`firstInstallTime` < 3 gün ve hiç açılmamış), `hiddenApps` + `hiddenSheetOpen`, `CycleSort` / `CycleColumns` / `OpenHiddenSheet` / `DismissHiddenSheet` / `UnhideApp` olayları ve açılışta `UsageCounter.recordLaunch` kaydı.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/di/DrawerModule.kt` — `UsageCounter` Koin kaydı ve `DrawerViewModel` bağlantısı.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerOverlay.kt` — Durumsuz `DrawerContent` + `DrawerOverlay` sarmalayıcısı; `graphicsLayer` tabanlı 24 dp + saydamlık 0→1 içerik açılışı (opak `yuzey1`, karartma yok); ızgara içine alınan başlık + `yuzey2` köşe 24 "Sık kullandıkların" kartı; sabit 86 dp ve `onGloballyPositioned`'sız (yalnız tıklama/uzun basmada `onPlaced` koordinatından `boundsInRoot()` okuyan) hücreler + yeni uygulama 10 dp `vurgu` noktası; sabit çerçeveli 200 ms çapraz geçişli alt panel (arama hapı ↔ çekmece ayarları çubuğu, `AnimatedContent` yok); 44 dp dokunma alanlı harf şeridi + 72 dp `ton` damla balonu (32 sp, `TextHandleMove` dokunsal geri bildirim, bırakınca 120 ms sönme).
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerHiddenAppsSheet.kt` *(yeni)* — Ağaç içi gizli uygulamalar alt sayfası (geri gösterme düğmesi + boş durum).
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerIcons.kt` — `DrawerIcons.Sort` eklendi.
- `feature/drawer/src/main/res/values/strings.xml` & `values-tr/strings.xml` — Sık kullanılanlar, sıralama hapları, gizli hap/sayfa ve erişilebilirlik metinleri eklendi.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt` — 4 yeni ekran görüntüsü testi (`20-cekmece-acilis.png`, `21-cekmece-kaydirilmis.png`, `22-cekmece-harf.png`, `23-cekmece-gizli.png`) ve 40 uygulamalık sahte durum + düz renkli daire `DrawerFakeIconLoader`.

## Core / Ayar İhtiyaçları (Claude için)

1. **`DrawerSort` kalıcılığı** (`DrawerViewModel.kt` içinde `TODO(claude)` ile işaretlendi):
   - `core/model/.../Settings.kt`: `enum class DrawerSort { AZ, FREQUENT, RECENT }` ve `Settings` içine `val drawerSort: DrawerSort = DrawerSort.AZ`.
   - `core/data/.../SettingsRepository.kt`: `DRAWER_SORT` anahtarı + `suspend fun setDrawerSort(sort: DrawerSort)` + `toSettings()` eşlemesi.
   - Ardından `DrawerViewModel` içindeki geçici `selectedSort` kaldırılıp `repo.settings.drawerSort` ve `settingsRepository.setDrawerSort(next)` bağlanabilir.
2. **`ActivityOptions.makeClipRevealAnimation`**:
   - `feature/drawer` tıklanan hücrenin `sourceBounds: Rect?` değerini `appLauncher.launch(key, sourceBounds)` çağrısına aktarmaya devam ediyor.
   - `core/platform/.../AppLauncher.kt` şu an `launcherApps.startMainActivity(key.component(), user, sourceBounds, null)` çağrısında `opts` olarak `null` geçiyor; 04a tarafından eklenmediyse `ActivityOptions.makeClipRevealAnimation(...)` bundle'ı `AppLauncher.launch` içinde eklenmeli.
3. **İsteğe bağlı temizlik**: `DrawerIcons.Sort` ileride `core:designsystem` içindeki `RubyIcons`'a taşınabilir.

## Emin Olunmayan / Derlemede Doğrulanması Gereken API'ler

- **Derleme çalıştırılmadı** (kabuk komutları kapalı): tüm dosyalar elle gözden geçirildi, ilk `./gradlew :app:recordRoborazziDebug` ile derleme ve görsel çıktı doğrulanmalı.
- **`EkranGoruntusuTest` yöntem düzeyi `@Config(qualifiers = "tr-w390dp-h844dp-xxhdpi")`**: Robolectric'in sınıf düzeyi `@Config(sdk = [36], application = Application::class)` ile birleştirerek Türkçe kaynakları seçmesi beklenir; sınıf düzeyiyle çakışma görülürse `sdk`/`application` alanları da yöntem `@Config`'ine eklenebilir veya varsayılan dil kullanılabilir.
- **Sürükleme sırasında `anchoredDraggable` + iç `graphicsLayer { translationY }`**: Dokunma farklarında geri besleme titremesini önlemek için `anchoredDraggable` + `nestedScroll` sabit dış `Box`'a, `graphicsLayer { translationY }` iç `DrawerContent`'e verildi; telefonda kapatma sürüklemesi akıcılığı doğrulanmalı.

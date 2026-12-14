# Görev 11 Raporu — Bir Bakışta Widget'ı, Köşeler Grubu, 6 Yeni Widget, Widget Seçici ve İnternet Bildirimi (2026-12-14)

Kabuk komutları kapalı olduğundan derleme, birim test ve Roborazzi ekran görüntüsü çalıştırmaları yapılmadı; tüm değişiklikler yalnızca dosya araçlarıyla uygulanıp statik olarak gözden geçirildi. Yeni dış kütüphane eklenmedi (`gradle/libs.versions.toml` değişmedi; HTTP için `HttpURLConnection`, JSON için `org.json`, konum için `LocationManager`, EXIF için `android.media.ExifInterface` kullanıldı).

---

## 1. Değişen Dosyalar

### `core:model`
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/HomeLayout.kt`
  - `WidgetKind`'a 7 yeni tür eklendi: `GLANCE` (4×1, sınır 4×1–4×2), `WEATHER` (2×2, 2×1–4×2), `PHOTO` (2×2, 2×2–4×3), `CALENDAR_MONTH` (4×2, 4×2–4×3), `NOTE` (4×1, 2×1–4×2), `TIMER` (2×1, 2×1–2×2), `STORAGE` (2×1 sabit). `spanBounds()` güncellendi.
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/WidgetOptions.kt`
  - `GlanceDateFormat`, `GlanceWidgetOptions`, `TemperatureUnit`, `WeatherWidgetOptions`, `PhotoWidgetOptions`, `NoteWidgetOptions`, `TimerWidgetOptions` (`15/25/45/60` dk), `WidgetOptionKeys` ve harita çeviricileri eklendi.
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/Settings.kt`
  - H5 ağ gizlilik bayrakları eklendi: `networkWeatherEnabled = false`, `networkWeatherNoticed = false`, `networkSearchSuggestionsNoticed = false`, `networkUpdatesEnabled = true`. Eski `glanceEnabled` tek seferlik taşıma ve geriye dönük uyumluluk için korundu.
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/WeatherModels.kt` *(yeni)*
  - `WmoWeatherKind`, `WeatherHourlyPoint`, `WeatherData`, `WmoCodeMapper.map(code)`, `TemperatureConverter.toDisplayInt()`, `WeatherCoordinatePrivacy.roundToCoarse()` (2 ondalık basamak, ~1 km yuvarlama).
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/CalendarMonthGrid.kt` *(yeni)*
  - `CalendarMonthCell` ve `CalendarMonthGrid.build(year, month, today, eventDays)` — Pazartesi başlangıçlı 7 sütunlu hafta matrisi.
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/TimerMath.kt` *(yeni)*
  - `FocusTimerData`, `FocusTimerPhase` ve `TimerMath` (`remainingMs`, `phase`, `startOrResume`, `pause`, `reset`, `formatMmSs`, `progressFraction`).
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/GlanceMigration.kt` *(yeni)*
  - `GlanceMigrationPlan` ve `GlanceMigration.plan(...)` — tek seferlik H1 taşıması: sayfa 0 satır 0'a 4×1 `GLANCE` yerleştirir; önce `WidgetResizeMath` ile aynı sayfada reflow dener, sayfa 0 tamamen doluysa öğeleri 1 satır kaydırıp alta taşanları sayfa 1+'daki ilk boş alana taşır (hiçbir öğe silinmez).
- Birim testleri *(yeni)*:
  - `core/model/src/test/kotlin/com/shurai/ruby/core/model/WeatherModelsTest.kt`
  - `core/model/src/test/kotlin/com/shurai/ruby/core/model/TimerMathTest.kt`
  - `core/model/src/test/kotlin/com/shurai/ruby/core/model/CalendarMonthGridTest.kt`
  - `core/model/src/test/kotlin/com/shurai/ruby/core/model/GlanceMigrationTest.kt`

### `core:data` ve `core:update`
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsRepository.kt`
  - `networkWeatherEnabled`, `networkWeatherNoticed`, `networkSearchSuggestionsNoticed`, `networkUpdatesEnabled`, `glanceMigratedToWidget` DataStore anahtarları; `confirmWeatherNetworkNotice()`, `confirmSearchSuggestionsNetworkNotice()` ve H2 için `setIconCornerAndRoundShape(percent)` eklendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/BackupRepository.kt`
  - 4 yeni H5 gizlilik bayrağı yedek JSON'una eklendi (eski yedeklerde varsayılanlara düşer).
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/HomeDao.kt` & `HomeRepository.kt`
  - `@Transaction insertWidgetWithMoves(...)` eklendi; `HomeRepository.seedIfNeeded()` sonrasında `migrateGlanceIfNeeded()` tek seferlik H1 taşımasını yürütür; `resetToDefaultLayout()` taşınmış bayrağını işaretler.
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/BackupWidgetOptionsTest.kt`
  - H5 gizlilik bayrakları yedek gidiş-dönüş ve eski yedek varsayılan testleri eklendi.
- `core/update/src/main/kotlin/com/shurai/ruby/core/update/UpdateRepository.kt`
  - `isNetworkAllowed` ağ kapısı ve `setNetworkGate(...)` eklendi; güncelleme denetimi kapalıyken internete hiç çıkılmaz.

### `core:platform`
- `core/platform/build.gradle.kts`
  - Var olan katalog bağımlılıklarıyla (`junit`, `robolectric`, `kotlinx-coroutines-test`) birim test desteği eklendi.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/CalendarWidgetSource.kt`
  - `CalendarSnapshot`'a `currentYear`, `currentMonth`, `todayDayOfMonth`, `monthEventDays` eklendi; mevcut tek `CalendarContract.Instances` sorgusu geçerli ayı kapsayacak şekilde genişletildi.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/OpenMeteoParser.kt` *(yeni)*
  - `OpenMeteoParser` (`buildForecastUrl`, `parse`, `serializeCache`, `deserializeCache` — `org.json`) ve `WeatherFetcher` (enjekte edilebilir `httpGet`; `networkEnabled == false` iken `httpGet` asla çağrılmaz).
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/WeatherWidgetSource.kt` *(yeni)*
  - Yalnızca `ACCESS_COARSE_LOCATION` ile `LocationManager` (`lastKnown` + `getCurrentLocation`), 2 ondalıklı koordinat yuvarlama, `Geocoder` ilçe/şehir adı, `filesDir/weather/cache.json` önbelleği, yalnız abone varken 30 dk yenileme ve çevrimdışı önbelleğe düşüş.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/PhotoWidgetSource.kt` *(yeni)*
  - Seçilen fotoğrafları en çok 1080 px'e küçültüp (EXIF yönü düzeltilmiş) `filesDir/photo_widget/` + `manifest.json` altına kopyalar; `ExifInterface`/`MediaStore.Images.Media.DATE_TAKEN` ile çekim tarihini saklar; `PhotoDaySelector` ile "X yıl önce bugün"ü öne alarak günde bir değiştirir.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/TimerWidgetSource.kt` *(yeni)*
  - `endEpochMs` / `pausedRemainingMs` / `durationMinutes` değerlerini `SharedPreferences`'ta saklar; yalnız çalışırken ve abone varken 500 ms'de bir günceller; bitiş bildirimi için tam-zaman izni istemeyen `AlarmManager.setAndAllowWhileIdle` ile `com.shurai.ruby.action.TIMER_FINISHED` yayınlar.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/StorageWidgetSource.kt` *(yeni)*
  - `StatFs(Environment.getDataDirectory().path)` ile dahili depolama ölçümü ve sistem Depolama ayarlarını açma.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/PlatformModule.kt`
  - 4 yeni widget veri kaynağı Koin modülüne eklendi.
- Birim testi ve kaynağı *(yeni)*:
  - `core/platform/src/test/resources/open_meteo_sample.json`
  - `core/platform/src/test/kotlin/com/shurai/ruby/core/platform/widget/OpenMeteoParserTest.kt`

### `core:designsystem`
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/RubyIcons.kt`
  - `Shield`, `Cloud`, `CloudOff`, `Schedule`, `Timer`, `Storage`, `StickyNote`, `BatteryStd`, `LocationOn` eklendi.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/NetworkNoticeSheet.kt` *(yeni)*
  - `RubyBottomSheet` tabanlı ortak H5 `NetworkNoticeSheet` ve ekran görüntüsü testi (109) için durumsuz `NetworkNoticeSheetBody`.
- `core/designsystem/src/main/res/values/strings.xml` ve `values-tr/strings.xml`
  - `network_notice_*` başlık, hava/arama gövdeleri ve düğme metinleri eklendi.

### `feature:home`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/platform/HomePlatformHelpers.kt`
  - `AtAGlanceInfo`'ya `shortDate` (`"d MMM EEE"`) eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetUiModels.kt`
  - 7 yeni widget için durumlar, eylemler ve dönüştürücüler eklendi (`HomeWidgetsUiState` geriye dönük varsayılanlarla genişletildi).
- Yeni widget bileşenleri:
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/GlanceWidget.kt` (H1: zeminsiz, 26 sp SemiBold, çift katman koyu okunurluk gölgesi, isteğe bağlı alarm ve hava)
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WeatherWidget.kt` (H3: düz RUBY vektör hava simgeleri, 2×1/2×2/4×2 5 saatlik şerit, bayat önbellek, konum izni ve H5 "İnternet kapalı" durumu)
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/PhotoWidget.kt` (H3: günlük fotoğraf, kenarsız seçeneği, "Bir yıl önce bugün" etiketi, testler için `previewBitmap`)
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/CalendarMonthWidget.kt` (H3: Pazartesi başlangıçlı 4×2–4×3 ay ızgarası, bugün `vurgu` hapı, etkinlik noktaları)
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/NoteWidget.kt` (H3: tek not kartı + `+` düğmesi + `RubyBottomSheet` tabanlı `NoteEditorOverlay`)
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/TimerWidget.kt` (H3: 2×1/2×2 eş genişlikli `MM:SS`, Başlat/Duraklat, uzun basınca sıfırla, önde bitişte haptik)
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/StorageWidget.kt` (H3: 2×1 `82 / 256 GB` ve ilerleme çubuğu)
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetPickerSheet.kt`
  - H4: 13 widget belirlenen sırayla (Bir bakışta → Saat → Hava durumu → Fotoğraf → Takvim (ay) → Ajanda → Müzik → Pil → Not → Zamanlayıcı → Depolama → Hızlı → Kişiler), simge kutusu + ad + kısa açıklama + sağda boyut şeklinde yeniden düzenlendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetSettingsSheet.kt`
  - `GLANCE` (tarih biçimi, alarm, hava), `WEATHER` (`°C / °F`), `PHOTO` (fotoğraf seç, kenar boşluğu yok) ve `TIMER` (`15/25/45/60 dk`) ayar bölümleri eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeDragOverlay.kt`
  - `StaticWidgetPreview` tüm yeni `WidgetKind` türlerini kapsayacak şekilde güncellendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/di/HomeModule.kt`, `vm/HomeViewModel.kt`, `ui/HomeScreen.kt`
  - Sabit `AtAGlanceHeader` kaldırıldı (H1); 4 yeni veri kaynağı bağlandı; H5 hava internet bildirimi (Hava ekleme, Bir bakışta havayı açma, İnternet kapalı kartından açma) → `ACCESS_COARSE_LOCATION` akışı, Zamanlayıcı için `POST_NOTIFICATIONS` izni, Fotoğraf için `PickMultipleVisualMedia` ve `NoteEditorOverlay` eklendi.
- `feature/home/src/main/res/values/strings.xml` ve `values-tr/strings.xml`
  - Tüm yeni widget adları, seçici açıklamaları, WMO durumları ve ayar metinleri (İngilizce + Türkçe) eklendi.

### `feature:settings` ve `app`
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/WallpaperStyleScreen.kt` & `vm/WallpaperStyleViewModel.kt`
  - H2: "Köşeler" grubu (`CornersGroupSection`) eklendi — Arayüz köşeleri kaydırıcısı + her zaman görünür Uygulama simgesi köşeleri kaydırıcısı + 4 canlı 48 dp önizleme (`0`, `16`, `32`, `50`; en yakın olan `vurgu`) + açıklama notu. Simge kaydırıcısı hareket ettirilince otomatik `ROUNDED` şekle geçer (`setIconCornerAndRoundShape`); Simgeler bölümündeki tekrarlanan eski köşe kaydırıcısı kaldırıldı.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsScreen.kt`, `SettingsSubScreens.kt`, `SettingsComponents.kt`, `vm/SettingsViewModel.kt`
  - Eski `Bir bakışta` anahtar satırı kaldırıldı (H1).
  - Sistem bölümüne `Gizlilik` satırı ve `PrivacyScreen` / durumsuz `PrivacyContent` (H5: Hava durumu, Arama önerileri, Güncelleme denetimi) eklendi; Arama ayarlarında "Arama önerileri" ilk açılışta `NetworkNoticeSheet` gösterir.
  - Hakkında kartına `"Hava verisi: Open-Meteo.com"` atfı eklendi (H3).
  - `widgetKindLabelRes` yeni widget türleriyle güncellendi.
- `feature/settings/src/main/res/values/strings.xml` ve `values-tr/strings.xml`
  - H2 Köşeler, H3 Open-Meteo atfı, yeni widget adları ve H5 Gizlilik metinleri eklendi.
- `app/src/main/AndroidManifest.xml`, `app/src/main/res/values*/strings.xml`, `app/src/main/kotlin/com/shurai/ruby/TimerAlertReceiver.kt` *(yeni)*, `RubyRoot.kt`, `RubyApp.kt`
  - `ACCESS_COARSE_LOCATION` ve `POST_NOTIFICATIONS` eklendi (`ACCESS_FINE_LOCATION` ve `SCHEDULE_EXACT_ALARM` eklenmedi).
  - `TimerAlertReceiver` kaydedildi; `RubyRoute.Privacy` eklendi; `RubyApp` açılışta `updateRepo.setNetworkGate` ile H5 güncelleme kapısını bağladı.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`
  - 8 yeni Roborazzi ekran görüntüsü testi eklendi (`105-bir-bakista-cerceve.png` .. `112-yeni-widgetlar-acik.png`).

---

## 2. Verdiğim Kararlar

1. **`OpenMeteoParser` ve `WeatherFetcher`'ın `core:platform` modülünde konumlanması:** `core:model` saf JVM kütüphanesidir ve Android SDK (`org.json`) bağımlılığı taşımaz. Bu yüzden WMO eşleyici, sıcaklık dönüştürücü, koordinat yuvarlama, takvim ay ızgarası, zamanlayıcı matematiği ve GLANCE taşıması saf JVM olarak `core:model`'da; `org.json` kullanan `OpenMeteoParser` ve ağ kapılı `WeatherFetcher` ise Robolectric birim testiyle `core:platform`'da konumlandırıldı.
2. **H1 GLANCE taşımasında veri kaybı olmaması (`GlanceMigration`):** Kullanıcı ana ekranının 0. sayfası tamamen doluysa (ör. 4×5 varsayılan yerleşim), yalnızca aynı sayfa reflow'u başarısız olduğunda sayfa 0'daki öğeler 1 satır aşağı kaydırılır ve alta taşanlar sayfa 1+'daki ilk boş dikdörtgene taşınır. Böylece hiçbir uygulama veya widget silinmez ve geçiş yalnızca bir kez çalışır (`glanceMigratedToWidget`).
3. **Zamanlayıcı bildirimi için `POST_NOTIFICATIONS` ve `setAndAllowWhileIdle`:** Android 13+ cihazlarda bitiş bildiriminin gösterilebilmesi için manifest'e `POST_NOTIFICATIONS` eklendi; `SCHEDULE_EXACT_ALARM` ise eklenmedi (görev gereği tam-zaman izni istenmeden `AlarmManager.setAndAllowWhileIdle` kullanıldı). Kullanıcı bildirim iznini reddetse bile zamanlayıcı ana ekranda çalışmaya ve önde bittiğinde haptik vermeye devam eder.
4. **`Settings.searchWebSuggestions` varsayılanının korunması:** Mevcut `SettingsMigrationTest`, `searchWebSuggestions` varsayılanını `true` olarak doğruladığı için bu varsayılan bozulmadı; kullanıcı arama önerilerini kapatıp ilk kez tekrar açtığında veya `networkSearchSuggestionsNoticed == false` iken açtığında `NetworkNoticeSheet` gösterilir.
5. **Aralık 2026 takvim ızgarası gerçek takvim günüyle hizalandı:** 1 Aralık 2026 gerçekte **Salı** (14 Aralık 2026 **Pazartesi** — H1 `"Pazartesi, 14 Aralık"` ile uyumlu) olduğundan `CalendarMonthGrid.build(2026, 12, ...)` ilk satırda Pazartesi için 1 boşlukla 5 hafta satırı üretir.
6. **Geriye dönük test uyumluluğu:** `HomeUiState.glanceEnabled`, `WidgetPickerSheetContent`, `SettingsContent.onOpenPrivacy` ve `HomeWidgetsUiState` alanları varsayılan değerlerle korunduğu için eski `EkranGoruntusuTest` testlerinin imzaları kırılmadı.

---

## 3. Emin Olmadığım Yerler

1. **Derleme ve testler çalıştırılmadı:** Kabuk komutları kapalı olduğundan Gradle derlemesi, birim testler ve Roborazzi testleri koşulmadı. Tüm importlar, Koin bağımlılıkları, composable parametreleri ve kaynak anahtarları statik olarak kontrol edildi.
2. **`106-koseler-grubu.png` ve eski `WallpaperStyleScreen` ekran görüntülerinin kaydırma konumu:** `WallpaperStyleContent` yüksekliği H2 Köşeler grubunun eklenmesi ve eski alt simge köşe kaydırıcısının kaldırılmasıyla değişti. `106-koseler-grubu.png` için `ScrollState(initial = 3420)` teorik dp toplamıyla hesaplandı; ilk Roborazzi çalıştırmasında kadraj birkaç yüz piksel kayık çıkarsa bu değerin (ve gerekiyorsa `66-ayarlar-simge-stili.png`'nin) güncellenmesi gerekir.
3. **Gerçek cihazda (HyperOS) `LocationManager` + `Geocoder` davranışı:** `WeatherWidgetSource` önce son bilinen kaba konumu okuyup yoksa `getCurrentLocation(NETWORK_PROVIDER)` ister. Bazı HyperOS yapılandırmalarında `NETWORK_PROVIDER` kapalı veya geç yanıt veriyorsa `PASSIVE_PROVIDER` / `FUSED_PROVIDER` (API 31+) yedek olarak değerlendirilebilir.
4. **HyperOS arka plan kısıtlaması altında `TimerAlertReceiver`:** `setAndAllowWhileIdle` pil tasarrufunda birkaç saniye sapabilir ve HyperOS "Otomatik başlatma / pil kısıtlaması" kapalıysa arka planda gecikebilir; kullanıcı ana ekrana döndüğünde `endEpochMs` üzerinden kalan süre her zaman doğru hesaplanır.
5. **107 ve 112 ekran görüntülerinde 6 satırlı ızgara (`gridRows = 6`):** 6 yeni widget'ı tek sayfada onaylı tasarım (`v9-widgetlar-kose.png` H3 paneli) gibi birlikte göstermek için `107-yeni-widgetlar.png` ve `112-yeni-widgetlar-acik.png` testlerinde `gridRows = 6` kullanıldı; 4×2 Takvim (ay) ve 2×1 Zamanlayıcı/Depolama yüksekliklerinin 6 satırda sıkışmadığı görsel olarak kontrol edilmeli.

---

## 4. Claude'un Derleme Sonrası Bakması Gereken Noktalar

1. **Derleme ve tüm birim testler:**
   ```bash
   ./gradlew :core:model:test :core:data:testDebugUnitTest :core:platform:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:assembleDebug
   ```
   - `WeatherModelsTest`, `TimerMathTest`, `CalendarMonthGridTest`, `GlanceMigrationTest`, `OpenMeteoParserTest` ve `BackupWidgetOptionsTest` yeşil olmalı.
   - `OpenMeteoParserTest.weatherFetcherMakesZeroRequestsWhenNetworkFeatureIsDisabled` ağ kapalıyken 0 HTTP çağrısı yapıldığını doğrulamalı.
   - `HomeDao.insertWidgetWithMoves` Room KSP üretiminde hata/uyarı vermemeli.
2. **Roborazzi ekran görüntüleri (`105`–`112`):**
   ```bash
   ./gradlew :app:recordRoborazziDebug
   ```
   - `app/build/outputs/roborazzi/` içindeki yeni PNG'leri `docs/tasarim/v9-widgetlar-kose.png` ile karşılaştır:
     - `105-bir-bakista-cerceve.png`: Zeminsiz 4×1 `"Pazartesi, 14 Aralık"`, `"Alarm 18:00"`, `"14°"` ve G1 düzenleme çerçevesi.
     - `106-koseler-grubu.png`: `"Köşeler"` grubu tam kadrajda mı (Arayüz %70, Simge %32, 4 canlı 48 dp önizleme, 32% `vurgu`, alt not)? Gerekirse `ScrollState(initial = 3420)` değerini ayarla; `66-ayarlar-simge-stili.png` kadrajını da kontrol et.
     - `107-yeni-widgetlar.png` ve `112-yeni-widgetlar-acik.png`: Koyu ve açık temada 6 yeni widget (Hava 2×2, Fotoğraf 2×2 + `"Bir yıl önce bugün"`, Takvim Aralık 2026 + 14 `vurgu` + noktalar, Not 4×1, Zamanlayıcı `25:00`, Depolama `82 / 256 GB`) taşma veya kırpılma olmadan sığıyor mu?
     - `108-widget-ekle-v9.png`: 13 widget doğru sırada (Bir bakışta en üstte), her satırda simge, başlık, açıklama ve sağda boyut.
     - `109-hava-internet-bildirimi.png`: `"Bu özellik internet kullanır"`, Open-Meteo açıklaması, Vazgeç / Devam et.
     - `110-ayarlar-gizlilik.png`: `"Gizlilik"` üst çubuğu ve `"İnternete çıkan özellikler"` (Hava, Arama önerileri, Güncelleme denetimi).
     - `111-hava-saatlik-4x2.png`: 4×2 Hava widget'ında üst özet + altta 5 saatlik şerit (`14:00`–`18:00`).
3. **Gerçek cihazda (Xiaomi HyperOS) doğrulama:**
   - **H1:** Eski kurulumdan güncellemede `Bir bakışta` bir kez 4×1 widget olarak satır 0'a taşınır; uzun basınca kaldırılabilir ve ayarlarından tarih/alarm/hava değiştirilebilir; Ayarlar ana ekranında eski `Bir bakışta` anahtarı artık yoktur.
   - **H2:** Duvar kâğıdı ve stil › Köşeler'de simge şekli `Kare` veya `Daire` iken bile "Uygulama simgesi köşeleri" kaydırıcısı görünür, hareket ettirince canlı önizlemeler ve ana ekran simgeleri yuvarlak köşeye geçer.
   - **H3 & H5:** Hava widget'ı eklerken önce internet bildirimi çıkar → Vazgeç denirse internete çıkmaz ve widget "İnternet kapalı" gösterir → Devam et denirse kaba konum izni ister ve Open-Meteo verisini getirir; uçak modunda son önbellek soluk görünür. Ayarlar › Gizlilik'ten Hava/Arama/Güncelleme kapatılınca ağa çıkılmaz. Fotoğraf seçiciyle çoklu fotoğraf eklenip gün değişimi/EXIF etiketi, Not düzenleyici, Zamanlayıcı geri sayım + bildirim ve Depolama kısayolu kontrol edilir.

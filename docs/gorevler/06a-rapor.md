# Görev 06a Raporu — Simge Stili ve Köşe Ayarları (2026-12-13)

Kabuk komutları kapalı olduğundan derleme, birim test ve Roborazzi ekran görüntüsü çalıştırmaları yapılmadı; tüm değişiklikler dosya araçlarıyla uygulandı ve statik olarak gözden geçirildi. Yeni dış kütüphane eklenmedi (`gradle/libs.versions.toml` değişmedi).

---

## 1. Modül Modül Değişen ve Eklenen Dosyalar

### `core:model`
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/Settings.kt` *(güncellendi)*
  - `enum class IconStyle { DEPTH, TONAL, GLASS, SYSTEM, ORIGINAL }` eklendi.
  - `IconShape` sadeleştirildi: `{ ROUNDED, TEARDROP }` (varsayılan `ROUNDED`).
  - `Settings`'ten `themedIcons` kaldırıldı; `iconStyle = IconStyle.DEPTH`, `iconCornerPercent = 32` (`0..50`), `uiCornerPercent = 100` (`0..100`) alanları ve sınır/varsayılan sabitleri eklendi.

### `core:data`
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsMigration.kt` *(yeni)*
  - DataStore ve JSON yedekleri için ortak taşıma ve `coerceIn` sınırlama işlevleri (`resolveIconStyle`, `resolveIconShapeAndCorner`, `resolveUiCornerPercent`).
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsRepository.kt` *(güncellendi)*
  - `setIconStyle`, `setIconCornerPercent`, `setUiCornerPercent` eklendi; `setThemedIcons` kaldırıldı.
  - `restoreSettings` yeni alanları yazar ve eski `themed_icons` anahtarını temizler.
  - Tercih anahtarları ve `preferencesToSettings` birim testler için `internal companion object`'e taşındı.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/BackupRepository.kt` *(güncellendi)*
  - Yeni alanlar (`iconStyle`, `iconCornerPercent`, `uiCornerPercent`) JSON'a yazılır/okunur; eski yedekler `SettingsMigration` ile taşınır.
  - `serializeBackup` ve `parseAndInspectBackup` birim testler için `internal companion object` üzerinde dışa açıldı.
- `core/data/build.gradle.kts` *(güncellendi)*
  - `testOptions { unitTests.isIncludeAndroidResources = true }` ve katalogda zaten bulunan `testImplementation(libs.robolectric)` eklendi (`org.json.JSONObject` testleri için).
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/SettingsMigrationTest.kt` *(yeni)*
  - Eski `themedIcons`, `CIRCLE` / `ROUNDED_SQUARE` / `TEARDROP`, bilinmeyen enum ve `coerceIn` sınır testleri.
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/BackupMigrationTest.kt` *(yeni)*
  - Yeni alanların JSON gidiş-dönüş testi, eski yedek taşıma ve sınır dışı değerlerin kırpılması.

### `core:designsystem`
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyCorners.kt` *(yeni)*
  - `@Immutable class RubyCorners(scale: Float)` (`dp`, `shape(base)`, 4 köşeli `shape(...)`, `pill`) ve Material 3 varsayılan köşelerini ölçekleyen `toMaterialShapes()`.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyTheme.kt` *(güncellendi)*
  - `RubyTheme`'e `uiCornerPercent: Int = 100` parametresi, `RubyTheme.corners` token'ı ve `MaterialTheme(shapes = ...)` eklendi.
  - Ayarlar kaydırıcısında DataStore'a yazmadan canlı önizleme için `RubyCornersOverride` eklendi.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/IconToneExtractor.kt` *(yeni)*
  - `extractDominantHue(Bitmap / ImageBitmap / IntArray)` (~24×24 küçültme, `alpha < 128` ve HSL `saturation < 0.2` eleme, 0°..350° merkezli 36 kovalı histogram; renkli piksel yoksa `null`).
  - `tonalIconColors(hue, dark)` (koyu: zemin L 0.24 S 0.40, glif L 0.84 S 0.70; açık: zemin L 0.88 S 0.55, glif L 0.30 S 0.60; nötrde S = 0.06).
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/AppIconLoader.kt` *(güncellendi)*
  - `AppIconImage`'a `dominantHue: Float?` ve `dominantHueComputed: Boolean` eklendi.
  - `rememberAppIconImage` içinde yükleyici tonu önceden hesaplamadıysa `Dispatchers.Default` üzerinde hesaplayıp 512 öğelik `LruCache<AppKey, Float>` içinde önbellekler (ana iş parçacığını bloklamaz).
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/AppIcon.kt` *(güncellendi)*
  - `IconShape.toComposeShape(cornerPercent)` eklendi (`ROUNDED` → `RoundedCornerShape(percent = cornerPercent)`, `TEARDROP` → eski asimetrik yüzde).
  - `AppIconBadge` ve `AppIcon` `themed: Boolean` yerine `style: IconStyle` ve `cornerPercent: Int` alır.
  - Beş stil uygulandı: `DEPTH` (zemin `ton`, üst dikey beyaz gradyan `%26 → %6 → %0`, 1 dp iç kenar `%22` beyaz, yumuşak dış gölge, `tonUstu` glif), `TONAL` (uygulama baskın tonundan HSL çifti, `%18` glif iç kenar, daha hafif gölge), `GLASS` (`yuzey2` `%50`, 1 dp iç kenar koyuda beyaz `%22` / açıkta siyah `%10`, hafif gölge, `vurgu` glif), `SYSTEM` (`android.R.color.system_accent1_800/100` ve `100/700`, düz efekt yok), `ORIGINAL` (tam simge + şekil kırpması). Glif yoksa (`monochrome == null && themeMask == null`) temalı stiller `ORIGINAL` yoluna düşer.
  - Etiket `labelMedium` 12 sp Medium; hücre dokunma kırpması `RubyTheme.corners.shape(16.dp)`.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/RubyControls.kt` *(güncellendi)*
  - `RubyChip` → `corners.pill`, `RubyCard` → `corners.shape(24.dp)`.
  - `RubySlider` eklendi (Material 3 `Slider`, RUBY renkleri, `heightIn(min = 44.dp)` dokunma alanı).
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/RubySearchPill.kt` *(güncellendi)*
  - Dış arama hapı `RubyTheme.corners.pill` oldu.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/RubyBottomSheet.kt` *(güncellendi)*
  - Alt sayfa üst köşeleri `corners.shape(topStart = 28.dp, topEnd = 28.dp)`, tutamaç `corners.pill`.
- `core/designsystem/build.gradle.kts` *(güncellendi)*
  - `testOptions { unitTests.isIncludeAndroidResources = true }` ve `testImplementation(libs.robolectric)` eklendi.
- `core/designsystem/src/test/kotlin/com/shurai/ruby/core/designsystem/icon/IconToneExtractorTest.kt` *(yeni)*
  - Kırmızı/yeşil/mavi/gri/saydam/karışık bitmap testleri, 357° kırmızı sarma testi ve koyu/açık/nötr `tonalIconColors` testi (`@GraphicsMode(GraphicsMode.Mode.NATIVE)` ile).

### `feature:home`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/vm/HomeViewModel.kt` *(güncellendi)*
  - `HomeUiState`'te `themedIcons` yerine `iconStyle` ve `iconCornerPercent` taşınır.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt` *(güncellendi)*
  - Tüm `AppIcon` / `AppIconBadge` çağrıları `iconStyle` ve `iconCornerPercent` kullanır.
  - 1×1 klasör kutusu `iconShape.toComposeShape(iconCornerPercent)` izler; 2×2 kategori klasörü `corners.shape(32.dp)`, varsayılan başlatıcı kartı `corners.shape(24.dp)`, düğmesi `corners.pill`, durum çubuğu hapı `corners.pill` oldu.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeFloatingPanel.kt` *(güncellendi)*
  - Panel `corners.shape(28.dp)`; dock simgeleri `iconStyle` + `iconCornerPercent` geçirir ve dış `.clip(iconShape.toComposeShape())` kaldırıldı (böylece DEPTH/TONAL/GLASS dış gölgeleri ve sağ üst bildirim noktası kesilmez).
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeMenus.kt` *(güncellendi)*
  - Bağlam menüleri, açık klasör kartı (`corners.shape(28.dp)`), klasör yeniden adlandırma alanı (`corners.shape(12.dp)`), kısayol/eylem satırları `RubyTheme.corners` kullanır; açık klasör içi simgeler `iconStyle` + `iconCornerPercent` alır.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/FolderContainerTransform.kt` *(güncellendi)*
  - Hedef köşe `corners.dp(28.dp)`; kaynak köşe 1×1 klasör için `iconCornerPercent` (`iconShape == TEARDROP` ise `50` / `iconCornerPercent` oranından türetilmiş dp), 2×2 klasör kutusu için `corners.dp(32.dp)`.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeDragOverlay.kt` *(güncellendi)*
  - Sürüklenen simge ve 1×1 klasör `iconStyle` + `iconCornerPercent` kullanır; 2×2 klasör, widget çerçeveleri, hedef ipuçları, üst çubuk hapları, alt boyut tutamacı ve `4 × 2` boyut hapı `RubyTheme.corners` ile ölçeklenir.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetCard.kt` *(güncellendi)*
  - Widget dış çerçevesi `corners.shape(28.dp)`, izin düğmesi `corners.pill`, iç kutular `corners.shape(...)`.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/MusicWidgets.kt` *(güncellendi)*
  - Albüm kapağı ve kompakt/tam oynatıcı kart/düğme köşeleri `RubyTheme.corners` ile ölçeklenir.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/AgendaWidget.kt` *(güncellendi)*
  - Gün/etkinlik kartları `corners.shape(...)`.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/QuickWidget.kt` *(güncellendi)*
  - Hızlı ayar döşemeleri `corners.shape(20.dp)`.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/ContactsWidget.kt` *(güncellendi)*
  - Kişi hücre dokunma alanı `corners.shape(16.dp)`.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetPickerSheet.kt` *(güncellendi)*
  - Kategori hapları (`corners.pill`), widget önizleme kartları (`corners.shape(...)`), önizleme içi çubuklar ölçeklenir.

### `feature:drawer`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/vm/DrawerViewModel.kt` *(güncellendi)*
  - `DrawerUiState`'te `themedIcons` → `iconStyle` ve `iconCornerPercent`.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerOverlay.kt` *(güncellendi)*
  - Tüm `AppIcon` çağrıları güncellendi; harf dizini kapsayıcısı ve hap/çip/kart köşeleri `RubyTheme.corners` kullanır.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerAppMenu.kt` *(güncellendi)*
  - Menü yüzeyi `corners.shape(24.dp)`, satır dokunma alanları `corners.shape(12.dp)`.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerHiddenAppsSheet.kt` *(güncellendi)*
  - Gizli uygulama rozeti `iconStyle` + `iconCornerPercent` alır; satır ve "Göster" hap düğmesi `RubyTheme.corners` kullanır.

### `feature:search`
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/vm/SearchViewModel.kt` *(güncellendi)*
  - `SearchUiState`'te `themedIcons` → `iconStyle` ve `iconCornerPercent`.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/ui/SearchOverlay.kt` *(güncellendi)*
  - Uygulama sonuçları `iconStyle` + `iconCornerPercent` kullanır; arama alanı, öneri/sonuç kartları, hesap makinesi/web kartları ve hap düğmeler `RubyTheme.corners` kullanır.

### `feature:settings`
- `feature/settings/src/main/res/values/strings.xml` ve `values-tr/strings.xml` *(güncellendi)*
  - Simge stilleri (EN: Depth / Colourful / Glass / System / Original; TR: Derinlik / Renkli / Cam / Sistem / Orijinal), her stil için alt açıklama, simge şekli (Yuvarlak / Damla), simge köşe kaydırıcısı (Kare / Daire), arayüz köşeleri kaydırıcısı (Keskin / Yuvarlak) ve `%1$d%%` yüzde biçimi eklendi.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/vm/WallpaperStyleViewModel.kt` *(güncellendi)*
  - `SetIconStyle`, `SetIconCorner`, `SetUiCorner` olayları eklendi; `SetThemedIcons` kaldırıldı.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/WallpaperStyleScreen.kt` *(güncellendi)*
  - Durumsuz `WallpaperStyleContent` ayrıldı; `RubyCornersOverride(draftUiCorner)` ile arayüz köşeleri kaydırıcısı sürüklenirken ayarlar ekranının kendisi canlı değişir, değer DataStore'a parmak kalkınca (`onValueChangeFinished`) yazılır.
  - Görünüm bölümüne **Arayüz köşeleri** (0–100, adım 10, `%60` biçimi, Keskin / Yuvarlak) eklendi.
  - "Temalı simgeler" anahtarı kaldırıldı; yerine yatay kaydırılabilir 5 kutuluk **Simge stili** seçicisi (48 dp gerçek uygulama simgesi önizlemesi, seçili kutuda `ton` kenar + onay rozeti, altında seçili stile göre açıklama), 2 segmentli **Simge şekli** (Yuvarlak / Damla) ve Yuvarlak seçiliyken 0–50 (adım 2) **Köşe** kaydırıcısı (Kare / Daire; üstteki telefon önizlemesini ve 5 stil kutusunu canlı günceller) eklendi.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsComponents.kt` *(güncellendi)*
  - Grup kartları (`corners.shape(24.dp)`), satırlar, segmentli çubuklar (`corners.pill`), radyo diyalogları (`corners.shape(28.dp)`), uyarı/bilgi kartları `RubyTheme.corners` kullanır.
  - `RubySwitch`: Material 3 `Switch` iz şeklini dışarıdan özelleştirmeye izin vermediği için 52×32 dp RUBY anahtarı olarak yeniden yazıldı (iz `corners.pill`, topuz `CircleShape`, `toggleable(role = Role.Switch)`).
  - `iconStyleLabelRes`, `iconStyleDescriptionRes`, `iconShapeLabelRes` (yeni 2 değer) yardımcıları eklendi.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsScreen.kt` *(güncellendi)*
  - Ana ayar kartındaki "Duvar kâğıdı ve stil" özeti yeni `iconStyle` ve `iconShape` alanlarına uyarlandı; kart/hap köşeleri `RubyTheme.corners` kullanır.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsSubScreens.kt` *(güncellendi)*
  - Tüm alt ekran kartları, eylem düğmeleri (`corners.pill`), güncelleme/yedekleme kartları `RubyTheme.corners` kullanır (`AlertDialog` ise `RubyTheme`'in sağladığı `MaterialTheme.shapes` üzerinden ölçeklenir).

### `app`
- `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt` *(güncellendi)*
  - `RubyTheme(..., uiCornerPercent = settings.uiCornerPercent)` geçirildi.
- `app/src/main/kotlin/com/shurai/ruby/PlatformAppIconLoader.kt` *(güncellendi)*
  - `load(key)` içinde `Dispatchers.Default` üzerinde `extractDominantHue(bitmaps.full)` hesaplanıp önbelleğe yazılır (`dominantHueComputed = true`); `peek(key)` bloklamaz.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt` *(güncellendi)*
  - Var olan testler yeni `HomeUiState` / `DrawerUiState` imzalarına uyarlandı (`FakeAppIconLoader` korundu, beklenen görüntüler değiştirilmedi).
  - Yeni `StyledFakeAppIconLoader` (net monochrome glif + uygulama başına ayrı renk tonu) ve 3 yeni test fonksiyonu eklendi:
    - `simgeStilleri()` → `60-simge-derinlik.png`, `61-simge-renkli.png`, `62-simge-cam.png`, `63-simge-sistem.png`, `64-simge-orijinal.png`
    - `koselerSifir()` → `65-koseler-0.png` (simge köşesi 0 + arayüz köşeleri 0, ana ekran + açık klasör)
    - `ayarlarSimgeStili()` → `66-ayarlar-simge-stili.png` (ayarlar ekranı, arayüz köşeleri %60 + yeni Simgeler bölümü)

---

## 2. Taşıma Kuralları (`SettingsRepository` ve `BackupRepository`)

Her iki depo da `SettingsMigration` içindeki aynı kuralları uygular:

1. **`iconStyle` (eski `themedIcons` → yeni `iconStyle`)**
   - Yeni `iconStyle` anahtarı/alanı varsa: geçerli bir `IconStyle` adıysa kullanılır, bilinmeyen değerse `IconStyle.DEPTH` (varsayılan).
   - Yeni anahtar yoksa eski `themedIcons` okunur: `false` → `IconStyle.ORIGINAL`, `true` veya yok → `IconStyle.DEPTH`.
   - `restoreSettings` geri yüklemede eski `THEMED_ICONS` anahtarını DataStore'dan siler.
2. **`iconShape` ve `iconCornerPercent` (eski şekillerin görsel köşesi korunur)**
   - `iconShape`: `"ROUNDED"`, `"CIRCLE"`, `"ROUNDED_SQUARE"` → `IconShape.ROUNDED`; `"TEARDROP"` → `IconShape.TEARDROP`; bilinmeyen veya yok → `IconShape.ROUNDED`.
   - `iconCornerPercent`: yeni anahtar/alan varsa `coerceIn(0, 50)`. Yoksa eski `iconShape` değerinden türetilir:
     - `"CIRCLE"` → `50`
     - `"ROUNDED_SQUARE"` → `26`
     - `"TEARDROP"` / `"ROUNDED"` / bilinmeyen / yok → `32` (varsayılan).
3. **`uiCornerPercent`**
   - Varsa `coerceIn(0, 100)`; yoksa `100` (varsayılan).

---

## 3. Ölçeklenmeyen Bırakılan `CircleShape` Kullanımları (Gerçek Daireler)

Aşağıdaki kullanımlar tasarım gereği gerçek daire/nokta/avatar/tek-ikon düğme olduğundan `uiCornerPercent` ile ölçeklenmedi ve `CircleShape` olarak bırakıldı:

- **`core:designsystem`**
  - `component/AppIcon.kt`: 10 dp sağ üst bildirim noktası.
  - `component/RubyControls.kt`: `RubyCircleButton` (44 dp tek-ikon yuvarlak düğme).
  - `component/RubySearchPill.kt`: 44 dp sesli arama (mikrofon) düğmesi.
- **`feature:home`**
  - `ui/HomeScreen.kt`: `HomePageIndicator` (8 dp / 6 dp sayfa noktaları), `DefaultHomePromptCard` (44 dp kapat düğmesi).
  - `ui/HomeMenus.kt`: `ShortcutMenuItem` (32 dp kısayol simgesi), `HomeFolderOverlay` (44 dp klasör adı onay düğmesi).
  - `ui/HomeDragOverlay.kt`: `EmptyCellDot` (4 dp boş hücre noktası), `FolderDropRing` (klasöre bırakma hedef halkası).
  - `widget/WidgetCard.kt`: 44 dp / 40 dp izin başlangıç simge daireleri.
  - `widget/MusicWidgets.kt`: 44 dp kompakt oynat/duraklat dairesi, 18 dp kaynak uygulama rozeti, 44 dp `TransportIconButton` düğmeleri.
  - `widget/AgendaWidget.kt`: 4 dp takvim/etkinlik noktaları.
  - `widget/ContactsWidget.kt`: 40 dp boş durum simge dairesi, 44 dp kişi avatarı, 12 dp okunmamış bildirim noktası.
  - `widget/WidgetPickerSheet.kt`: 44 dp kapat düğmesi.
- **`feature:drawer`**
  - `ui/DrawerOverlay.kt`: 44 dp ayarlar düğmesi, 48 dp yuvarlak arama düğmesi.
  - `ui/DrawerAppMenu.kt`: 32 dp kısayol simgesi.
  - `ui/DrawerHiddenAppsSheet.kt`: 44 dp kapat düğmesi.
- **`feature:search`**
  - `ui/SearchOverlay.kt`: 40 dp kısayol simgesi, 40 dp kişi avatarı, 40 dp `LeadingIconCircle`, 44 dp `RowActionButton`, 44 dp temizle düğmesi.
- **`feature:settings`**
  - `ui/SettingsComponents.kt`: `SettingsTopBar` (48 dp geri düğmesi), `SettingsRow` (40 dp başlangıç simge dairesi), `RubySwitch` (yuvarlak anahtar topuzu) ve Material 3 `RadioButton`.
  - `ui/WallpaperStyleScreen.kt`: 32 dp fotoğraf değiştirme rozeti, 24 dp duvar kâğıdı onay rozeti, 20 dp simge stili onay rozeti, 48 dp `ColorSchemeCircle` renk örnekleri.

*(Uygulama simgeleri ve 1×1 klasör kutuları `uiCornerPercent`'ten bağımsız olarak `iconShape` + `iconCornerPercent` ayarını izler.)*

---

## 4. Emin Olunmayan API'ler ve Doğrulama Gereken Noktalar

1. **Robolectric altında `android.R.color.system_accent1_*` (`63-simge-sistem.png`):**
   - `AppIcon.kt`'de `colorResource(android.R.color.system_accent1_800 / 100 / 700)` kullanıldı (minSdk 31'de her zaman mevcut). Robolectric SDK 36'da bu sistem kaynaklarının dönen varsayılan tonu gerçek cihaz duvar kâğıdına göre biraz daha soluk/farklı olabilir; `63-simge-sistem.png` görsel olarak kontrol edilmeli.
2. **Yarı saydam `GLASS` stili üzerinde `Modifier.shadow(..., clip = false)`:**
   - Android donanım gölgesi ve Robolectric Skia gölgesinin `%50` saydam `yuzey2` zemin arkasında kenardan taşma veya koyulaşma yapıp yapmadığı `62-simge-cam.png` ve cihazda kontrol edilmeli (gerekirse `GLASS` gölgesi azaltılabilir veya kaldırılabilir).
3. **`core:data` ve `core:designsystem` içinde Robolectric:**
   - İki kütüphane modülüne `testImplementation(libs.robolectric)` ve `testOptions { unitTests.isIncludeAndroidResources = true }` eklendi; `IconToneExtractorTest` için `@GraphicsMode(GraphicsMode.Mode.NATIVE)` kullanıldı. Bu modüllerde Robolectric'in ekstra bağımlılık veya manifest ayarı isteyip istemediği ilk test koşusunda doğrulanmalı.
4. **`66-ayarlar-simge-stili.png` kaydırma konumu (`ScrollState(initial = 2600)`):**
   - Üstteki canlı telefon önizlemesi + duvar kâğıdı + renk + tema yüksekliği tahminen ~900 dp (~2700 px, `xxhdpi` 3×) hesaplanarak `2600` px verildi. Arayüz köşeleri kaydırıcısı + 5 simge stili kutusu + şekil + köşe kaydırıcısının kadraja tam oturup oturmadığı PNG'ye bakılarak gerekirse ince ayar yapılmalı.
5. **Özel `RubySwitch` görünüm ve erişilebilirlik eşliği:**
   - Anahtar izinin `uiCornerPercent = 0` durumunda keskinleşebilmesi için M3 `Switch` yerine 52×32 dp özel RUBY anahtarı yazıldı (`toggleable(role = Role.Switch)`). Dokunma alanı, kontrast ve köşe 0/100 görünümü kontrol edilmeli.
6. **Kullanılmayan içe aktarmalar / ktlint uyumu:**
   - Derleyici çalıştırılamadığı için dosya bazlı statik kontrol yapıldı; eski veya yeni kullanılmayan import / biçimlendirme uyarıları derleme sırasında temizlenebilir.

---

## 5. Claude'un Yapacakları

1. **Derleme ve birim testleri çalıştır:**
   ```bash
   ./gradlew :core:model:test :core:designsystem:testDebugUnitTest :core:data:testDebugUnitTest :app:assembleDebug
   ```
   - `IconToneExtractorTest`, `SettingsMigrationTest`, `BackupMigrationTest` hepsi yeşil olmalı.
   - Derleme veya imza hatası çıkarsa (özellikle `EkranGoruntusuTest.kt` ve `core:data`/`core:designsystem` Robolectric ayarları) düzelt.
2. **Roborazzi ekran görüntülerini üret ve incele:**
   ```bash
   ./gradlew :app:recordRoborazziDebug
   ```
   - `app/build/outputs/roborazzi/` altındaki yeni görüntüleri incele:
     - `60-simge-derinlik.png` (varsayılan A stili: dikey parıltı + kenar + yumuşak gölge)
     - `61-simge-renkli.png` (her uygulamanın kendi baskın tonu)
     - `62-simge-cam.png` (yarı saydam cam zemin + `vurgu` glif; gölge/kenar temiz mi)
     - `63-simge-sistem.png` (düz sistem Material You renkleri)
     - `64-simge-orijinal.png` (tam renkli simgeler, %32 köşe)
     - `65-koseler-0.png` (simge köşesi 0 + arayüz köşeleri 0; ana ekran, dock, arama hapı, widget'lar ve açık klasör tamamen keskin mi; bildirim/sayfa noktaları ve tek-ikon düğmeler hâlâ daire mi)
     - `66-ayarlar-simge-stili.png` (arayüz köşeleri %60 + 5 simge stili kutusu + şekil + köşe kaydırıcısı kadrajda mı; gerekirse `ScrollState(initial = ...)` değerini ayarla)
   - Var olan `18`..`56` görüntülerinde istenmeyen kırılma olmadığını doğrula.
3. **Cihazda doğrulama (isteğe bağlı / önerilen):**
   - 5 simge stilini canlı değiştir; `SYSTEM` stilinin cihaz duvar kâğıdı değişince güncellendiğini doğrula.
   - Simge şekli Yuvarlak ↔ Damla ve Köşe 0–50% kaydırıcısının üstteki telefon önizlemesini ve 5 stil kutusunu canlı güncellediğini kontrol et.
   - Arayüz köşeleri 0–100% kaydırıcısını sürüklerken Ayarlar ekranının takılmadan canlı değiştiğini, bırakınca DataStore'a kaydedildiğini ve klasör açılma animasyonunun (`FolderContainerTransform`) hem 1×1 hem 2×2 klasörlerde doğru köşeden başlayıp `corners.dp(28.dp)`'ye gittiğini doğrula.
   - Eski sürümden yükseltme / eski JSON yedek geri yüklemede `themedIcons` ve `CIRCLE`/`ROUNDED_SQUARE` taşımasının beklendiği gibi çalıştığını doğrula.

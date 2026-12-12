# Görev 05b Raporu — Sürükle-bırak, çok sayfa, klasörler, varsayılan düzen

## Değişen ve eklenen dosyalar

- **`core:model`**
  - `AppEntry.kt`: `AppCategory` (`SOCIAL`, `PRODUCTIVITY`, `PHOTO_VIDEO`, `ENTERTAINMENT`, `MAPS_TRAVEL`, `NEWS`, `TOOLS`) ve `AppEntry.category` eklendi.
  - `HomeLayout.kt`: `HomeItem.Folder`'a `spanX`/`spanY` (varsayılan 1) ve `WidgetKind.supportedSpans()` (Müzik 4×1/4×2, Takvim 4×2/4×3) eklendi.
  - `HomeGridReflow.kt` *(yeni)*: Saf Kotlin ızgara + dock yer değiştirme ve çakışma algoritması (okuma sırasında boşalan yöne 1×1 kaydırma, sabit widget/2×2 klasör engelleri, dock takas/sıralama).
  - `HomeGridReflowTest.kt` *(yeni)*: Reflow, engel atlama, sınır ve dock birim testleri.
- **`core:platform`**
  - `AppCategoryClassifier.kt` *(yeni)*: `ApplicationInfo.category` (API 26+) + Xiaomi/OEM `CATEGORY_UNDEFINED` için bilinen paket eşleme tablosu.
  - `AppsSource.kt`: `AppEntry.category` IO iş parçacığında dolduruluyor.
  - `CalendarWidgetSource.kt`: `MAX_UPCOMING_EVENTS` 2 → 4 (4×3 Takvim widget'ında 3 etkinlik için).
- **`core:data`**
  - `res/values/strings.xml`, `res/values-tr/strings.xml` *(yeni)*: Yerelleştirilmiş varsayılan kategori ve klasör adları.
  - `SettingsRepository.kt`: `HOME_FILLED_V3` bayrağı (`isHomeFilledV3`, `markHomeFilledV3`, `restoreSettings`).
  - `db/HomeDao.kt`: `@Transaction` toplu taşıma (`applyMoves`), dış uygulama ekleme (`insertAppWithMoves`), klasör oluşturma/ekleme/yeniden adlandırma/çıkarma+tek simgede çözme (`createFolderFromDrop`, `addAppToFolder`, `renameFolderByTileId`, `removeAppFromFolder`), boş sayfa temizleme (`compactEmptyPagesInternal`, sayfa 0 korunur).
  - `HomeRepository.kt`: Saf `buildDefaultLayout(snapshot, columns, rows, ...)`, yalnız `HOME_FILLED_V3` yokken ve boş ana ekranda ilk doldurma, atomik `resetToDefaultLayout()`, sürükleme/klasör/widget boyutlandırma işlemleri.
  - `DataModule.kt`: `HomeRepository`'ye `androidContext()` aktarımı.
  - `BackupRepository.kt`: Klasör ve widget `spanX`/`spanY` alanlarının JSON yedekleme/geri yükleme desteği.
  - `DefaultLayoutBuilderTest.kt` *(yeni)*: Kategori dağılımı, <2 uygulama birleşmesi ve satır sayısı 4/5/6 birim testleri.
- **`feature:home`**
  - `ui/HomeDragState.kt` *(yeni)*: Durumsuz `HomeDragUiState`, `DraggedItem`, `FolderDropHint`, `WidgetResizeUiState` ve ortak `HomeDragController` (`rememberHomeDragController`).
  - `ui/HomeDragOverlay.kt` *(yeni)*: Üst hedefler ("Ekrandan al", "Kaldır"/"Devre dışı"), kesik `ton`/`uyari` çerçeve, 4 dp boş hücre noktaları, 200 ms `yuzey3` klasör halkası + hap, 40×6 dp `ton` widget boyut tutamacı + "4 × 2" hapı, parmağın 24 dp üstünde `graphicsLayer` yüzen önizleme.
  - `ui/HomeScreen.kt`: Çok sayfalı `HorizontalPager` + sürüklerken geçici son boş sayfa + sayfa noktaları, kök `PointerEventPass.Initial` sürükleme devralma, `animateIntOffsetAsState` yaylı yer değiştirme, 1×1 ve 2×2 kategori klasör kutuları.
  - `ui/HomeMenus.kt`: 05a'nın `RubyScrim`, `RubyAnimatedPopup`, `rememberRetained` bileşenleriyle uygulama (×1.1 kalkma), boş alan, widget (2 dp `ton` çerçeve + alt tutamaç), klasör menüleri ve satır içi düzenlenebilir / dışarı sürüklenebilir açık klasör kartı.
  - `ui/HomeFloatingPanel.kt`: Dock'a/dock'tan sürükleme, kesik hedef çerçeve ve canlı dock yer değiştirme.
  - `vm/HomeViewModel.kt`: Çok sayfalı `HomeUiState.pages` (`gridItems` geriye uyumlu korundu), tüm sayfalarda canlı widget aboneliği, sürükleme/klasör/boyutlandırma olayları.
  - `widget/AgendaWidget.kt`: Sığan etkinlik üst sınırı 2 → 4 (4×3'te 3 etkinlik).
  - `res/values*/strings.xml`: Sürükleme, klasör ve boyutlandırma metinleri (en/tr).
- **`feature:drawer`**
  - `ui/DrawerOverlay.kt`: Uzun basma → 8 dp kaydırmada menüyü ve çekmeceyi kapatıp `onStartExternalDrag`/`onUpdateExternalDrag`/`onEndExternalDrag` ile ana ekrana kesintisiz devir (sabit konakta `PointerEventPass.Initial`).
- **`feature:settings`**
  - `ui/SettingsScreen.kt`, `vm/SettingsViewModel.kt`, `res/values*/strings.xml`: Ana ekran bölümüne "Varsayılan düzene dön" satırı ve `RubyScrim` + `RubyAnimatedPopup` onay iletişim kutusu ("Sıfırla" `uyari`, "Vazgeç").
- **`app`**
  - `RubyRoot.kt`: Ortak `HomeDragController`, `DrawerOverlay` dış sürükleme bağlantısı ve `WallpaperKind.RUBY` için `graphicsLayer` içerden paralaks (sistem duvar kâğıdına dokunulmaz).
  - `EkranGoruntusuTest.kt`: Yalnız yeni test fonksiyonu (`50-surukle.png`..`56-kategori-sayfasi-acik.png`) eklendi.

## DB sürümü / migrasyon

- **Room sürümü `2` olarak kaldı (v3 migrasyonu gerekmedi):** `home_items` tablosunda `spanX` ve `spanY` sütunları 04a'daki `MIGRATION_1_2` ile zaten mevcut. 2×2 klasörler ve 4×3 Takvim widget'ı doğrudan bu sütunları kullanır.

## 05a imzalarına bağımlılıklar

`com.shurai.ruby.core.designsystem.component` paketinden şu imzalar çağrıldı (`core/designsystem/**` ve 05a'nın diğer dosyalarına dokunulmadı):
- `rememberRetained<T : Any>(value: T?): T?` — `HomeScreen.kt`
- `RubyScrim(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, alpha: Float = 0.5f)` — `HomeMenus.kt`, `SettingsScreen.kt`
- `RubyAnimatedPopup(visible: Boolean, transformOrigin: TransformOrigin, modifier: Modifier = Modifier, onExitFinished: () -> Unit = {}, content: @Composable () -> Unit)` — `HomeMenus.kt`, `SettingsScreen.kt`

## Emin olunmayan API'ler / dikkat edilecekler

1. **`HorizontalPager` + `detectVerticalDragGestures` etkileşimi:** Yatay kaydırma ile yukarı/aşağı çekme hareketleri Compose'un eksen kilidiyle ayrışır; gerçek cihazda çapraz kaydırma hissi doğrulanmalı.
2. **Çekmeceden ana ekrana sürükleme devri:** `DrawerOverlay`, `externalDragActive` süresince ağaçta kalıp `alpha` 130 ms'de sönerken alttaki `HomeScreen`'e koordinat aktarır; gerçek cihazda çekmece kaydırma ve uzun basma slopları denenmeli.
3. **05a ile eşleşen `WidgetPickerOverlay(visible = ...)` çağrısı:** `HomeScreen.kt`'de 05a'nın eklediği `visible` parametresi bağlandı; böylece widget seçici kapanış animasyonu dış kapatmalarda da oynar.

## Claude'un yapacakları

1. 05a ile birleştirip derle ve birim testlerini çalıştır:
   - `./gradlew :core:model:test :core:data:testDebugUnitTest :app:assembleDebug`
2. Ekran görüntüsü testlerini çalıştırıp `50-surukle.png` .. `56-kategori-sayfasi-acik.png` çıktılarını Figma `Bf4YZWhL8XfzEUx6H5ErfY` pano `190:2028` ile karşılaştır:
   - `./gradlew :app:recordRoborazziDebug`
3. Telefonda uzun bas → 8 dp sürükleme, 250 ms yer değiştirme, 300 ms klasör oluşturma, 600 ms kenar sayfa geçişi, çekmeceden ana ekrana sürükleme, Müzik/Takvim alt boyut tutamacı ve Ayarlar › "Varsayılan düzene dön" akışını dene.

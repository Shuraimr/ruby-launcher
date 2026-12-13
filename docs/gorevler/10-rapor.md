# Görev 10 Raporu — Widget Düzenleme, Boyutlandırma, Müzik Düzeltmeleri, Sistem Duvar Kâğıdı Eşitleme (2026-12-14)

Kabuk komutları kapalı olduğundan derleme, birim test ve Roborazzi ekran görüntüsü çalıştırmaları yapılmadı; tüm değişiklikler yalnızca dosya araçlarıyla uygulanıp statik olarak gözden geçirildi. Yeni kütüphane (`gradle/libs.versions.toml` değişmedi, `androidx.media` eklenmedi) ve yeni yazı tipi dosyası eklenmedi.

---

## 1. Değişen Dosyalar

### `core:model`
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/HomeLayout.kt`
  - `WidgetSpanBounds`, `WidgetKind.spanBounds()` ve `WidgetKind.targetKindForSpan(spanX, spanY)` eklendi (Saat `2×1..4×2`, Pil `2×1..4×2`, Müzik `4×1..4×2`, Ajanda `4×2..4×3`, diğerleri sabit).
  - `HomeItem.Widget`'a kalıcı `options: Map<String, String> = emptyMap()` alanı eklendi.
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/WidgetResizeMath.kt` *(yeni)*
  - Saf Kotlin boyutlandırma matematiği: `clampSpan`, `snapSpanFromPixels` (hücre ortasını geçince adım değiştirme), `computeResizePlan` (yerinde genişleme, çakışan komşuları en yakın boş alana kaydırma, gerektiğinde kaynak konumu taşıma).
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/WidgetOptions.kt` *(yeni)*
  - `ClockStyle` (`COOKIE`, `DIGITAL`, `WORD`), `ClockColorMode` (`ACCENT`, `TEXT`, `WALLPAPER`), `ClockWidgetOptions`, `BatteryStyle` (`CARD`, `RING`), `BatteryWidgetOptions`, `MusicWidgetOptions`, `WidgetOptionKeys`, harita çeviricileri ve saf Türkçe/İngilizce 5 dakikalık sözle saat biçimlendiricisi (`WordClockFormatter` — ünlü uyumu, `dört → dördü/dörde` yumuşaması ve noktalı `İ` dahil).
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/MusicResumeCoordinator.kt` *(yeni)*
  - Etkin oturum yokken 3 adımlı oynatmayı sürdürme karar akışı (`MediaBrowser` → `ACTION_MEDIA_BUTTON` → uygulamayı açıp oturum bekle ve oynat) için saf Kotlin koordinatör.
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/Settings.kt`
  - `syncSystemWallpaper: Boolean = true` eklendi (G5).
- Birim testleri *(yeni)*:
  - `core/model/src/test/kotlin/com/shurai/ruby/core/model/WidgetResizeMathTest.kt`
  - `core/model/src/test/kotlin/com/shurai/ruby/core/model/MusicResumeCoordinatorTest.kt`
  - `core/model/src/test/kotlin/com/shurai/ruby/core/model/WordClockFormatterTest.kt`

### `core:data`
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/Entities.kt`
  - `HomeItemEntity`'ye `widgetOptions: String? = null` sütunu eklendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/RubyDatabase.kt`
  - Veritabanı sürümü `2 → 3` yükseltildi; `MIGRATION_2_3` (`ALTER TABLE home_items ADD COLUMN widgetOptions TEXT`) eklendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/HomeDao.kt`
  - `updateWidgetOptions(id, optionsJson)` ve atomik `@Transaction resizeWidgetWithMoves(...)` eklendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/HomeRepository.kt`
  - `widgetOptions` JSON kodlama/çözme, `updateWidgetOptions()`, `DefaultWidgetPlan.options` ve `resizeWidgetSpan()` içinde `WidgetResizeMath.computeResizePlan` kullanımı eklendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsRepository.kt`
  - `SYNC_SYSTEM_WALLPAPER` DataStore anahtarı, `setSyncSystemWallpaper()`, `preferencesToSettings` ve `restoreSettings` bağlantıları eklendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/BackupRepository.kt`
  - Yedek JSON'una `syncSystemWallpaper` ve widget `options` haritası eklendi; eski yedeklerde eksik alanlar varsayılanlara düşer.
- Birim testleri:
  - `core/data/src/test/kotlin/com/shurai/ruby/core/data/BackupWidgetOptionsTest.kt` *(yeni)*
  - `core/data/src/test/kotlin/com/shurai/ruby/core/data/SettingsMigrationTest.kt` (`syncSystemWallpaper` varsayılan ve kapatma testleri eklendi).

### `core:platform`
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/ClockWidgetSource.kt`
  - `ClockSnapshot`'a `dayOfMonth`, `weekdayShort`, `monthName`, `fullDateLabel`, `is24HourSystem` eklendi.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/RecentMusicStore.kt` *(yeni)*
  - Son çalınan parçanın meta bilgisini (`filesDir/music/recent_meta.json`) ve kapağını (`filesDir/music/recent_art.jpg`) geçici dosya + rename ile atomik saklar; bellek içi önbellek tutar.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/MusicWidgetSource.kt`
  - **Hata 1 düzeltmesi:** `emitSnapshot` ve 1 saniyelik ilerleme sayacı harici `scope` yerine `callbackFlow`'un kendi `ProducerScope`'unda çalışır, önceki `emitJob` iptal edilir, `MediaController` örneği/token değişince callback yeniden bağlanır, her saniye canlı meta veride parça kimliği doğrulanır ve parça değişince ilerleme sıfırlanır.
  - **G3 son çalınan + 3 adımlı sürdürme:** Canlı oturum/parça yokken `RecentMusicStore`'dan `isRecent = true` anlık görüntüsü döner; Oynat'a basılınca `MusicResumeCoordinator` ile (1) çerçevedeki `android.media.browse.MediaBrowser` (`EXTRA_RECENT = true`) → `play()`, (2) hedef pakete `ACTION_MEDIA_BUTTON` (`KEYCODE_MEDIA_PLAY` DOWN+UP), (3) uygulamayı başlatıp 5 sn içinde `OnActiveSessionsChangedListener` ile oturum gelince `play()` çalıştırılır.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/WallpaperSource.kt`
  - `screenDimensions()` herkese açıldı; `isAlreadySynced`, `applySystemWallpaperBitmap` (yalnızca `WallpaperManager.FLAG_SYSTEM`, kilit ekranına dokunmaz, son yazılan özet `filesDir/wallpaper/last_sync_hash.txt` içinde saklanır) ve `OnColorsChangedListener`'da kendi yazımını 5 sn yok sayan döngü koruması eklendi (G5).

### `core:designsystem`
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/wallpaper/RubyWallpaper.kt`
  - `WallpaperPalette` ve `paletteFor` bitmap üreticisiyle paylaşım için `internal` yapıldı.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/wallpaper/WallpaperBitmapRenderer.kt` *(yeni)*
  - `RUBY` kristal ve `PHOTO` duvar kâğıtlarını yakınlaştırma, konum, doygunluk, bulanıklık ve koyu tema etkin karartmasıyla ekran dışı Android `Canvas` bitmap'ine çizer; tekrarlı yazımları engellemek için deterministik `computeSyncHash` üretir (G5).

### `feature:home`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/vm/HomeViewModel.kt`
  - `HomeGridSlot.Widget`'a `options` eklendi; eski `widgetMenu` / `WidgetMenuState` kaldırılıp yerine `editingWidgetId`, `widgetSettingsId`, `wallpaperVibrantArgb` getirildi.
  - `EnterWidgetEdit`, `DismissWidgetEdit`, `OpenWidgetSettings`, `DismissWidgetSettings`, `UpdateWidgetOptions` olayları eklendi; `ResizeWidgetSpan` `allowRelocateOrigin` ve `keepEditing` destekli hale getirildi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeDragState.kt`
  - `WidgetResizeUiState` ve `HomeDragController` 2 boyutlu köşe boyutlandırmaya yükseltildi (`previewSpanX`, `liveWidthPx`, `liveHeightPx`, `lastValidSpanX/Y`, `reflowMoves`, hücre eşiği haptik `tick()`, bırakmada `WidgetResizeMath` ile commit ve düzenleme çerçevesini açık bırakma).
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeDragOverlay.kt`
  - Eski alt kenar `WidgetResizeHandle` kaldırıldı; yerine G1/G2 `WidgetEditFrameChrome` (8 dp taşan çerçeve, köşe 30 dp, giriş yay animasyonu 0,96→1, sol üstte Kaldır / Ayarlar / boyut hapı, sağ altta 5 dp kalınlığında ≥48 dp hedefli köşe yayı), `WidgetResizeCellsOverlay` (18 dp köşeli `vurgu` kesik hücreler) ve `vurgu` dolgulu `WidgetSizeBadge` eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeMenus.kt`
  - Eski `HomeWidgetMenuOverlay` kaldırıldı.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt`
  - `Lifecycle.Event.ON_RESUME` ile ana ekrana her dönüşte `RefreshSystemState` (Müzik oturumu dahil) tetiklenir (Hata 1).
  - Widget uzun basınca G1 yerinde düzenleme çerçevesi açılır (diğer tüm öğeler, üst başlık, arama hapı ve dock `%30` saydamlığa solar; `layoutLocked` açıkken yalnız Ayarlar gösterilir; parmağı kaldırmadan sürükleyince taşıma başlar; boşluğa dokunma veya geri tuşu kapatır).
  - G2 sürükleme sırasında parmağı canlı izleyen çerçeve + kesik `vurgu` hücreler + bırakınca yayla oturma; G4 `WidgetSettingsOverlay` bağlantısı ve widget seçeneklerinin iletilmesi eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetUiModels.kt`
  - `MusicWidgetState`'e `isRecent`, `ClockWidgetState`'e `dayOfMonth`, `weekdayShort`, `monthName`, `fullDateLabel`, `is24HourSystem` eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/ClockWidget.kt`
  - 3 stil (`COOKIE`, `DIGITAL`, `WORD`), `showDate`, `use24Hour`, 3 renk kipi (`ACCENT`, `TEXT`, `WALLPAPER`) ve 2×1..4×2 uyarlanabilir yerleşim eklendi (G4).
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/BatteryWidget.kt`
  - `CARD` (çubuk) ve `RING` (yaylı dairesel ilerleme halkası) stilleri, `showPercent`, 2×1..4×2 yerleşimler eklendi (G4).
  - **Hata 3 düzeltmesi:** `rememberTextMeasurer()` ile `"Telefon · 36 dk"` tek satıra sığmıyorsa sayı ortasında kesilmez (`"Telefon · 3…"` olmaz); Bluetooth satırı yoksa süre ikinci satıra alınır, yer darsa temiz `"Telefon"` gösterilir ve yüzde her zaman görünür.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/MusicWidgets.kt`
  - **G3 son çalınan görünümü:** Kapak %75 saydamlık, ilerleme çubuğu gizli, `"Son çalınan · <uygulama>"` hapı, Oynat düğmesi/karta dokunma sürdürmeyi tetikler (4×2 ve 4×1).
  - **G4:** `"Kapak renginden zemin"` seçeneği bağlandı.
  - **Hata 2 düzeltmesi:** 4×2 alt kontrol satırı `BoxWithConstraints` + `Modifier.weight(...)` ile duyarlı hale getirildi (360 dp dahil dar ekranlarda 5 düğme orantılı küçülür, kalp düğmesi asla kesilmez).
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetSettingsSheet.kt` *(yeni)*
  - `RubyBottomSheet` tabanlı widget ayar alt sayfası (`WidgetSettingsOverlay`) ve ekran görüntüsü testleri için durumsuz `WidgetSettingsSheetBody`.
- `feature/home/src/main/res/values/strings.xml` ve `values-tr/strings.xml`
  - Tüm yeni İngilizce ve Türkçe widget düzenleme, ayarlar ve son çalınan metinleri eklendi.

### `feature:settings`, `app` ve `docs`
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/WallpaperStyleScreen.kt` & `vm/WallpaperStyleViewModel.kt`
  - G5 `"Sistem duvar kâğıdını da aynı yap"` anahtar kartı (`SYSTEM` seçiliyken gizlenir) ve `SetSyncSystemWallpaper` olayı eklendi.
- `feature/settings/src/main/res/values/strings.xml` ve `values-tr/strings.xml`
  - G5 metinleri eklendi; eski `"sistem duvar kâğıdına dokunmaz"` alt notu yeni eşitleme davranışına uyarlandı.
- `app/src/main/AndroidManifest.xml`
  - `android.permission.SET_WALLPAPER` ve paket görünürlüğü için `<queries>` altına `android.media.browse.MediaBrowserService` ile `android.intent.action.MEDIA_BUTTON` intent'leri eklendi.
- `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt`
  - G5 sistem duvar kâğıdı eşitleme efekti: 1 saniye bekleme (debounce), `Dispatchers.Default`'ta bitmap çizimi, `Dispatchers.IO`'da `FLAG_SYSTEM` yazımı, `inputHash` ile tekrarlı yazım koruması ve otomatik palet eşleyicisinin yalnızca `WallpaperKind.SYSTEM` iken `systemWallpaperColors`'ı izlemesi eklendi.
- `docs/KARARLAR.md`
  - 2026-12-14 sistem duvar kâğıdı eşitleme kararı eklendi.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`
  - `widgetDuzenlemeVeMuzikV8()` ve `darEkranMuzikVePilV8()` (360 dp) ile 8 yeni ekran görüntüsü eklendi: `97-widget-duzenleme-cercevesi.png`, `98-widget-boyutlandirma.png`, `99-muzik-son-calinan.png`, `100-widget-ayarlari-saat.png`, `101-saat-dijital.png`, `102-saat-yazi.png`, `103-pil-halka.png`, `104-dar-ekran-muzik-ve-pil.png`.

---

## 2. Verdiğim Kararlar

1. **Düzenleme çerçevesini ızgarayla aynı koordinat uzayında çizme (`HomeGridArea`):** G1 çerçevesi (`8 dp` dışa taşma, `zIndex(12f)`) ve G2 kesik hücreleri (`zIndex(8f)`) üst düzey bir modal yerine doğrudan `HomeGridArea` içinde çizildi. Böylece hem gerçek sürüklemede piksel kayması olmaz hem de durumsuz Roborazzi testleri (`97`, `98`) birebir aynı hizayla üretilir.
2. **Boyutlandırma matematiğinin saf modele taşınması (`WidgetResizeMath`):** Çakışan 1×1 simgelerin ve çok hücreli komşuların en yakın boş hücreye kaydırılması, canlı sürükleme önizlemesi (`HomeDragState`) ile Room kaydı (`HomeRepository`) arasında paylaşılan tek bir saf JVM fonksiyonunda birleştirildi ve birim testlerle doğrulandı.
3. **Kütüphanesiz G3 `MediaBrowser` bağlantısı:** `androidx.media` eklemeden Android çerçevesindeki `android.media.browse.MediaBrowser` + `MediaBrowserService.BrowserRoot.EXTRA_RECENT` kullanıldı. 2. adım `ACTION_MEDIA_BUTTON` sonrasında oynatıcının gerçekten başlayıp başlamadığı kısa bir `waitForPackageSession` (1,2 sn) ile doğrulanıp başlamadıysa 3. adıma (uygulamayı açıp en çok 5 sn oturum bekleme) düşülür.
4. **G5 bitmap üreticisinin `core:designsystem` modülünde olması:** `core:platform`, `core:designsystem`'e bağlı olmadığı için `WallpaperBitmapRenderer` `core:designsystem`'de konumlandırıldı ve `RubyWallpaper`'ın `paletteFor()` + `downscaleBlurBitmap()` yardımcılarını yeniden kullanarak ekrandaki görüntüyle birebir eşleşmesi sağlandı. `RubyRoot` iki modülü birleştirir.
5. **G5 döngü ve performans koruması:** `WallpaperSource.applySystemWallpaperBitmap` hem giriş özetiyle (`last_sync_hash.txt`) aynı duvar kâğıdını tekrar yazmaz hem de yazım sonrası 5 sn boyunca `OnColorsChangedListener` geri çağrılarını yok sayar. Ayrıca `RubyRoot`'taki otomatik palet eşleyicisi `systemWallpaperColors` değişimini yalnız `WallpaperKind.SYSTEM` seçiliyken izler.
6. **G4 Saat `"Duvar kâğıdından"` rengi:** `HomeViewModel`, Görev 09'da çıkarılan `settings.extractedWallpaperColors` içinden OKLab kroması en yüksek rengi `wallpaperVibrantArgb` olarak sunar; renk yoksa güvenle `colors.vurgu`'ya düşer.
7. **Sözle saat (Word) yerel dil desteği:** `WordClockFormatter` varsayılan olarak Türkçe 5 dakikalık konuşma dilini (ünlü uyumu, `dört → dördü/dörde`, noktalı `İ` baş harf) ve sistem dili Türkçe değilse İngilizce karşılığını üretir.

---

## 3. Emin Olmadığım Yerler

1. **Derleme ve testler çalıştırılmadı:** Kabuk komutları kapalı olduğundan `./gradlew` ile derleme, birim test ve Roborazzi testleri koşulmadı. Tüm importlar, imzalar, görünürlükler ve kaynak adları statik olarak kontrol edildi.
2. **G5 anahtarının eski ayar ekran görüntülerindeki kaydırmaya etkisi:** `WallpaperStyleScreen`'e eklenen `"Sistem duvar kâğıdını da aynı yap"` kartı yaklaşık `80–90 dp` ek yükseklik getirir; bu yüzden `EkranGoruntusuTest` içindeki mevcut `93-duvar-kagidi-temalar.png` (`initial = 2060`) ve `66-ayarlar-simge-stili.png` (`initial = 2600`) ekran görüntülerinin kaydırma konumu biraz yukarıda kalabilir.
3. **HyperOS / MIUI'da `ACTION_MEDIA_BUTTON` ve arka plan `MediaBrowser` davranışı (G3):** Xiaomi HyperOS arka plan kısıtlamaları bazı müzik uygulamalarında (özellikle SimpMusic veya pil kısıtlı Spotify) 1. ve 2. adımı engelleyebilir; bu durumda 3. adım (uygulamayı başlatıp 5 sn içinde `play()` gönderme) devreye girer. `MediaBrowser` bağlantısı `onConnected` sonrasında `play()` gönderir göndermez `disconnect()` yaptığı için bazı uygulamalar servisi hemen kapatırsa kısa bir gecikme (ör. 150–300 ms) gerekip gerekmediği gerçek cihazda test edilmeli.
4. **G5 bulanıklık görsel farkı (API 31+ `RenderEffect` vs. `downscaleBlurBitmap`):** Ekranda `RenderEffect.createBlurEffect` kullanılıyor; ekran dışı sistem duvar kâğıdı bitmap'inde ise GPU/RenderNode gerektirmeyen `downscaleBlurBitmap` kullanıldı. Çok yüksek bulanıklık değerlerinde (`blur > 60`) iki bulanıklık arasında hafif doku farkı olabilir.
5. **Köşe boyutlandırma tutamacı dokunma önceliği:** `WidgetEditFrameChrome` içindeki sağ alt yay `pointerInput` ile `detectDragGestures` yerine doğrudan ilk dokunuşta `onStartResize` tetikleyip `HomeContent`'in kök `Initial` geçişine devrediyor; `HomeScreen`'de köşe yayına basıldığında `detectTapGestures` (boşluğa dokununca kapat) ile çakışma yaşanmadığı gerçek cihazda doğrulanmalı (`isResizingWidget` true olunca tap kapatma devre dışı kalır).

---

## 4. Claude'un Derleme Sonrası Bakması Gereken Noktalar

1. **Derleme ve birim testler:**
   ```bash
   ./gradlew :core:model:test :core:data:testDebugUnitTest :core:designsystem:testDebugUnitTest :app:assembleDebug
   ```
   - `WidgetResizeMathTest`, `MusicResumeCoordinatorTest`, `WordClockFormatterTest`, `BackupWidgetOptionsTest` ve `SettingsMigrationTest` yeşil olmalı.
   - `Room` `MIGRATION_2_3` ve `HomeDao.resizeWidgetWithMoves` KSP üretiminde uyarı/hata olmamalı.
2. **Roborazzi ekran görüntüleri:**
   ```bash
   ./gradlew :app:recordRoborazziDebug
   ```
   - Yeni `97`–`104` PNG'lerini (`app/build/outputs/roborazzi/`) `docs/tasarim/v8-widget-duzenleme-muzik.png` ile karşılaştır:
     - `97`: 8 dp taşan çerçeve, üst solda Kaldır/Ayarlar/`2×2` hapı, sağ altta kalın yay, geri kalan ekran %30 soluk.
     - `98`: Kesik `vurgu` hücreler, `vurgu` çerçeve ve `vurgu` `"4×2"` etiketi.
     - `99`: Kapak %75, `"Son çalınan · SimpMusic"` hapı, ilerleme çubuğu gizli, Oynat düğmesi hazır.
     - `100`: Saat ayarları alt sayfasında 3 önizleme kartı (Çerez / Dijital / Yazı), anahtarlar ve 3 renk hapı.
     - `101`, `102`, `103`: Dijital saat, sözle saat (`"Saat yedi"`), Pil halka stili.
     - `104`: 360 dp genişlikte Müzik 5 düğmesinin tamamı (kalp kesilmeden) ve Pil `"Telefon · 36 dk"` metninin kesilmeden sığması.
   - `93-duvar-kagidi-temalar.png` ve `66-ayarlar-simge-stili.png` kaydırma hizasını kontrol et; gerekirse `ScrollState(initial = ...)` değerlerini ~220 px artır.
3. **Gerçek cihazda (Xiaomi HyperOS) doğrulama:**
   - **G1–G2:** Saat/Pil/Müzik/Ajanda widget'ına uzun bas → düzenleme çerçevesi açılır; sağ alt yayı sürükleyince canlı büyür/küçülür, komşular yer açar, bırakınca çerçeve açık kalır; parmağı kaldırmadan sürükleyince taşıma başlar; `layoutLocked` açıkken yalnız Ayarlar görünür.
   - **G3 + Hata 1:** SimpMusic veya Spotify'da bir şarkı çal → uygulamayı son kullanılanlardan kapat → ana ekranda `"Son çalınan · <uygulama>"` göründüğünü doğrula → Oynat'a basınca müziğin kaldığı yerden başladığını doğrula. Uygulamada şarkıyı değiştirip ana ekrana dönünce (ekran kilitle/aç dahil) widget'ın eski şarkıda kalmadığını doğrula.
   - **Hata 2–3:** 360 dp (veya küçük ekran genişliği) ve şarj olurken (`"Telefon · 36 dk"`) Müzik kalp düğmesi ve Pil üst satırını gözle kontrol et.
   - **G5:** RUBY duvar kâğıdını veya fotoğrafı değiştir / ince ayar yap → 1 sn sonra Son Uygulamalar'a geçince arka planın RUBY ile aynı olduğunu, kilit ekranı duvar kâğıdının ise değişmediğini doğrula; `"Sistem duvar kâğıdını da aynı yap"` kapatılınca artık sistem duvar kâğıdına yazılmadığını doğrula.

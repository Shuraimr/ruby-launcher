# Görev 08 Raporu — Samsung Tarzı Klasör, Material 3 Widget'lar, Uzaklaşan Düzenleme Modu, Ara Basılı Tut-Kaydır-Bırak (2026-12-14)

Kabuk komutları kapalı olduğundan derleme, birim test ve Roborazzi ekran görüntüsü çalıştırmaları yapılmadı; tüm değişiklikler yalnızca dosya araçlarıyla uygulanıp statik olarak gözden geçirildi. Yeni kütüphane eklenmedi (`gradle/libs.versions.toml` değişmedi).

---

## 1. Değişen Dosyalar

### `core:designsystem`
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/AppIcon.kt`
  - Duvar kâğıdı üstündeki (`onWallpaper = true`) tüm simge adlarına açık ve koyu temada her zaman uygulanacak `Shadow(Color.Black %55, offset 0/1 dp, blur 4 dp)` okunurluk gölgesi eklendi (F1).

### `core:data`
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/UsageCounter.kt`
  - `UsageSnapshot.topRecent` varsayılan `limit` değeri 4'ten 5'e güncellendi (F4).
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/RecentAppsSelectionTest.kt`
  - Birim testleri 5'li sınıra göre güncellendi (`capsAtFiveAndReturnsEmptyWhenNothingEligible`).

### `core:platform`
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/ClockWidgetSource.kt`
  - Kısa tarih biçimi `"EEE d"` (ör. `"Cmt 12"`) olarak güncellendi (F1).

### `feature:home` — Widget'lar (F1)
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetCard.kt`
  - Varsayılan kart zemini `yuzey2` %94 (köşe 28 dp) yapıldı.
  - Tüm widget'lar için `PointerEventPass.Initial` üzerinden tüketmeden çalışan basma yayı `Modifier.widgetPressScale()` (0,97 ölçek, `RubyTheme.motion.springSpec()`) ve duvar kâğıdı metin gölgesi `rememberWidgetWallpaperShadow()` eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/ClockWidget.kt`
  - Kart zemini kaldırıldı; `androidx.graphics.shapes` eklemeden 144 noktalı pürüzsüz 12 dilimli çerez `Path`'i (`ton` rengi), kalın yuvarlak uçlu `tonUstu` akrep, ince `vurgu` yelkovan, ortada `vurgu` nokta ve altında gölgeli kısa tarih (`13 sp Medium yazi`) eklendi.
  - Saniye ibresi yok; dakika değişince yelkovan 59→0 sarımı gözeterek ileri doğru yayla döner. Basınca 0,97 yayla küçülür.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/BatteryWidget.kt`
  - `ton` zeminli (köşe 28) Material 3 kartına dönüştürüldü: üstte `"Telefon · 35 dk"` (`12 sp tonUstu %80`), `40 sp SemiBold` yüzde, `10 dp` yuvarlak yaylı ilerleme çubuğu (`tonUstu` %18 iz, `vurgu` dolgu; düşük düzeyde `uyari`/`kritik`), altta bağlıysa kulaklık adı + `22 sp` yüzde + aynı yaylı çubuk.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/MusicWidgets.kt`
  - 4×2 Müzik widget'ı: `yuzey2` %94 kart (köşe 28), solda 80 dp köşe-20 kapak, sağda 17 sp SemiBold başlık + 13 sp `yazi2` sanatçı + 6 dp yuvarlak ilerleme çubuğu (`yazi` %15 iz, `vurgu` dolgu), altta 48 dp `yuzey3` yan düğmeler ve oynat ↔ duraklat geçişinde genişliği (96 ↔ 78 dp) ile köşesi (20 ↔ 24 dp) yayla değişen büyük `vurgu`/`vurguUstu` oynat/duraklat düğmesi (M3 Expressive).
  - 4×1 Kompakt Müzik widget'ı aynı `yuzey2` %94 kart ve M3 Expressive oynat/duraklat diliyle güncellendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/AgendaWidget.kt`, `QuickWidget.kt`, `ContactsWidget.kt`
  - `yuzey2` %94 kart üstünde iç satır ve pasif düğme kontrastları `yuzey3` tonlarına uyarlandı; ölçüler korundu.

### `feature:home` — Ana ekran, Düzenleme Modu, Klasör, Ara Menüsü (F1–F4)
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeDragOverlay.kt`
  - `FolderPreviewIcons` 3×3'e kadar (ilk 9 uygulama, soldan sağa, yukarıdan aşağı) Samsung tarzı mini simge ızgarasına dönüştürüldü (`SAMSUNG_FOLDER_MINI_RATIO = 0.23f`, `SAMSUNG_FOLDER_GAP_RATIO = 0.055f`). Sürüklenen klasör önizlemesi `zemin` %50 + 3×3 mini simgelere eşitlendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeEditMode.kt`
  - `EditSelectionBadge` 20 dp taban boya çekildi ve `pageScale` ters ölçeği (`1f / pageScale`) eklenerek sayfa %84'e küçülse de dairenin ekranda ölçekten bağımsız 20 dp çizilmesi sağlandı (F2).
  - `EditModeCircleButton` etiket gölgesi de `Siyah %55, 0/1 dp, 4 dp` kuralına eşitlendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/FolderContainerTransform.kt`
  - 07'deki kartsız/perdesiz dönüşüm kaldırıldı; tek bir yay `progress` (0→1) animasyonu artık perde opaklığını (0→0,60 doğrusal `zemin`), kap sınırlarını (kapalı kutu → ortalı 24 dp kenarlı, en çok ekranın %70'i yüksekliğinde kart), köşe yarıçapını (rozet köşesi → 32 dp), zemin rengini (`zemin` %50 → `yuzey2` %95), çerçeveyi, 3×3 mini simge sönmesini (%0–%40) ve kart içeriğinin 0,92→1 ölçekle belirmesini (%30–%100) birlikte sürer (F3).
  - `source == null` (önizleme/yedek) yolu da aynı tek `progress` ile ortalı kart ve %60 perde çizer.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeMenus.kt`
  - 07'deki solda 36 sp perdesiz `HomeFolderOverlay` kaldırıldı; yerine Samsung tarzı ortalı kart (20 sp SemiBold ortalı başlık + satır içi ad düzenleme, kaydırılabilir 4 sütunlu gölgeli etiketli simge ızgarası, altta ortalı `+ Uygulama ekle` hapı) eklendi.
  - `FolderAppPickerOverlay` (`RubyBottomSheet` tabanlı) eklenerek açık klasörden doğrudan var olan `HomeRepository.addAppToFolder` yoluyla uygulama eklenebilmesi sağlandı.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/RecentAppsOverlay.kt`
  - 07'deki yatay 4'lü `RecentAppsOverlay` kartı tamamen kaldırıldı; yerine Ara hapının 12 dp üstünde alt-ortadan yayla büyüyen 240 dp genişliğinde dikey `RecentAppsMenuOverlay` (köşe 24, `yuzey2` %97, 1 dp `kenar` %60, 52 dp satırlar, 40 dp simge, en yeni en altta, vurguluda `ton` %90 / `tonUstu`, boş durumda `"Henüz uygulama açmadın"`) ve `RecentMenuHitMap` yazıldı (F4).
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeSearchPagePill.kt`
  - `awaitEachGesture` içinde tek pointer akışında basılı tut → parmağı kaldırmadan yukarı kaydır → bırak desteği eklendi (`onRecentHoldStart`, `onRecentHoldMove`, `onRecentHoldRelease`). Menü açıkken hap `ton` renginde kalır; kısa dokunuş aramayı açmayı sürdürür.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt`
  - F1: Tüm ana ekran uygulama/klasör etiketlerine açık ve koyu temada okunurluk gölgesi (`Shadow(Black %55, 0/1 dp, 4 dp)`), 1×1 ve 2×2 kapalı klasörlere Samsung tarzı `zemin` %50 + 1 dp `yazi` %10 + 3×3 mini simgeler uygulandı.
  - F2: `editProgress` yay animasyonuna (`motion.springSpec()`) geçirildi; `HorizontalPager` (`beyondViewportPageCount = 1`) sayfaları %84'e küçültüp hafif yukarı kaydırır, arkasında köşe 32 / `yazi` %5 / 1,5 dp `yazi` %35 kart çizer ve komşu sayfa kartlarını 14 dp aralıkla sağ/sol kenarlardan gösterir.
  - F3: Ana ekran öğelerinin klasör açılırken sönmesi kaldırıldı; `hiddenFolderId` kapanış bitene kadar kutuyu gizli tutar; `FolderAppPickerOverlay` ve `BackHandler` bağlandı.
  - F4: `RecentAppsMenuOverlay` ve `RecentMenuHitMap` bağlandı; parmak satır değiştirince `haptics.tick()` tetiklenir; satırda bırakınca uygulama açılır, menü dışında bırakınca kapanır, kıpırdamadan bırakınca menü dokunma için açık kalır; menü açıkken ana ekran içeriği VE dock %35'e solar.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/vm/HomeViewModel.kt`
  - `RECENT_APPS_LIMIT` 5'e çıkarıldı; `+ Uygulama ekle` seçicisi için `folderAddPickerForId`, `folderAddCandidates` ve `OpenFolderAddPicker` / `DismissFolderAddPicker` / `PickAppForFolder` olayları eklendi.
- `feature/home/src/main/res/values/strings.xml` ve `values-tr/strings.xml`
  - `folder_add_app`, `folder_add_app_title`, `folder_add_app_empty` İngilizce ve Türkçe metinleri eklendi.

### `app` (Testler)
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`
  - `fakeClockState()` kısa tarih (`"Cmt 12"`) olarak güncellendi.
  - 07'nin 80–86 görüntüleri yeni tasarıma göre (86'da 5 son uygulama ile) güncellendi.
  - `samsungKlasorVeMaterialWidgetV6()` testiyle 5 yeni ekran görüntüsü eklendi: `87-ana-ekran-v6.png`, `88-duzenleme-modu-v6.png`, `89-klasor-acik-v6.png`, `90-ara-menusu-vurgulu.png`, `91-klasor-acik-v6-acik.png`.

---

## 2. Verdiğim Kararlar

1. **"Sayfa ekle" kartı eklenmedi (F2):** `HomeRepository` ve `HomeDao` incelendi; boş sayfa ekleme mekanizması yok (sayfa sayısı yerleşik öğelerin en büyük `page` değerinden türetilir ve `compactEmptyPagesInternal()` boş sayfaları siler). Görevdeki *"var olan sayfa ekleme yolunu kullan, yoksa bu kartı ekleme"* kuralı gereği sahte kart eklenmedi.
2. **Yan sayfa kartlarının kenardan görünmesi (F2):** `HorizontalPager`'a negatif `pageSpacing` vermek veya `contentPadding`'i animasyon sırasında değiştirip her karede ızgarayı yeniden ölçtürmek yerine `beyondViewportPageCount = 1` + `graphicsLayer` içinde `(pageIndex - currentPage - offsetFraction)` tabanlı yatay çekme (`pullInPerPage`) kullanıldı. Böylece hem açılış/kapanış yayında sıfır yeniden yerleşim (relayout) olur hem de komşu kartlar arası tam 14 dp boşluk korunur.
3. **Klasör açılışında mini simge geçişi (F3):** Görevdeki ikinci seçenek uygulandı: 3×3 mini simgeler kapalı kutuyla birlikte büyüyüp ilk %40'ta söner, kart içeriği %30'dan itibaren 0,92 → 1 ölçekle kart içine kırpılarak belirir; perde, sınırlar, köşe ve renk aynı tek `progress` yayına bağlı olduğundan hiçbir katman sıçramaz.
4. **Pil widget'ı düşük seviye renkleri (F1):** Normal pil seviyelerinde (ör. %78, %64) dolgu tam olarak `vurgu` rengini kullanır; %20 ve altında `kritik`, %21–35 arasında `uyari` korunarak `15-pil.png`'deki düşük pil uyarısı anlamı sürdürüldü.
5. **Klasöre `+ Uygulama ekle` akışı (F3):** Var olan `HomeRepository.addAppToFolder(folderTileId, draggedItemId = null, draggedApp = key, fromFolderTileId = null)` yolu doğrudan kullanıldı; açık klasör içinden `RubyBottomSheet` tabanlı basit `FolderAppPickerOverlay` açılır, eklenen uygulama anında klasöre girip aday listesinden düşer.
6. **Basılı tut-kaydır-bırak satır algılaması (F4):** `RecentMenuHitMap` satır sınırlarını menünün açılış yay ölçeğinden bağımsız olarak yerleşik (dinlenme) koordinatlarından hesaplar; böylece kullanıcı uzun basıştan hemen sonra parmağını hızla yukarı kaydırsa bile ilk kareden itibaren satırlar doğru vurgulanır.

---

## 3. Emin Olmadığım Yerler

1. **Derleme ve test çalıştırılmadı:** Kabuk komutları kapalı olduğundan Kotlin derlemesi, birim testler ve Roborazzi çıktıları çalıştırılmadı; tüm tip ve import kontrolleri statik olarak yapıldı.
2. **`HorizontalPager` yan sayfa kırpma/çizim davranışı:** `beyondViewportPageCount = 1` ile komşu sayfalar oluşturulup `graphicsLayer { translationX }` ile görüntü alanına çekiliyor; Compose sürümüne göre `HorizontalPager` kendi içinde alt öğe kırpması yapmıyor olmalı ama gerçek cihazda ve Roborazzi'de `88-duzenleme-modu-v6.png` üzerinde sol ve sağ yan sayfa dilimlerinin göründüğü mutlaka gözle doğrulanmalı.
3. **Ara hapında basılı tut-kaydır-bırak sırasında `isRecentMenuOpen` etkileşimi:** `HomeSearchPagePill` içindeki dış `Surface`'in yatay kaydırma `pointerInput`'u `isRecentMenuOpen` anahtarına bağlı, iç "Ara" `Row`'un `pointerInput`'u ise bağlı değil. Uzun basış eşiğinde dış `Surface`'in `pointerInput`'u yeniden başlarken iç `Row`'un etkin dokunma akışını etkilemediği gerçek cihazda test edilmeli.
4. **Klasör 1×1 mini simge görünürlüğü:** 56 dp rozette `56 × 0,23 ≈ 12,9 dp` boydaki `AppIconBadge` içinde `DEPTH`/`GLASS` stilleri `1 dp` kenarlık çiziyor; ekran görüntüsünde 3×3 mini simgelerin netliği kontrol edilmeli.

---

## 4. Claude'un Derleme Sonrası Bakması Gereken Noktalar

1. **Derleme ve birim testler:**
   - `./gradlew :core:data:testDebugUnitTest :app:assembleDebug`
   - `RecentAppsSelectionTest` (5'li sınır) ve tüm `:core:data` / `:core:model` testlerinin geçtiğini doğrula.
2. **Roborazzi ekran görüntüleri (`docs/tasarim/v6-klasor-widget-duzenleme.png` ile karşılaştır):**
   - `./gradlew :app:recordRoborazziDebug`
   - Özellikle şunları incele:
     - `10-muzik.png`, `12-muzik-kompakt.png`, `14-saat.png`, `15-pil.png` (ve `-acik.png` karşılıkları): çerez saat + `"Cmt 12"` gölgeli etiket, tonlu pil çubukları, M3 Expressive büyük oynat düğmeli müzik kartı.
     - `87-ana-ekran-v6.png` ve `83-kucuk-klasorler.png`: Samsung 3×3 klasörler (`zemin` %50), Material widget'lar, en alt satır simge adlarının okunurluk gölgesi.
     - `88-duzenleme-modu-v6.png` ve `80/81/82`: %84 küçülmüş sayfa kartı (köşe 32, çerçeve `yazi` %35), sol/sağ kenarlarda 14 dp aralıklı yan sayfa dilimleri, 20 dp ölçekten bağımsız seçim daireleri.
     - `89-klasor-acik-v6.png`, `91-klasor-acik-v6-acik.png` ve `84/85`: Samsung tarzı ortalı açık klasör kartı (`yuzey2` %95, 20 sp başlık, 4 sütun, `+ Uygulama ekle` hapı, `zemin` %60 perde, arka planda sönmeyen ana ekran).
     - `90-ara-menusu-vurgulu.png` ve `86-son-kullanilanlar.png`: `ton` renkli Ara hapının 12 dp üstünde 5 satırlı dikey menü, `"Telegram"` satırı `ton` %90 / `tonUstu` vurgulu, ana ekran ve dock %35'e solmuş.
3. **Cihaz üzerinde etkileşim doğrulaması:**
   - Klasör açılış/kapanış animasyonunda çift görüntü, ani arka plan kaybı veya sıçrama olmadığını; animasyon kapalıyken anında açılıp kapandığını kontrol et.
   - Klasör içindeki `+ Uygulama ekle` hapından uygulama ekleme ve başlığa dokunup yeniden adlandırmayı dene.
   - Ara hapına kısa dokunuş (Arama), uzun basıp kıpırdamadan bırakma (menü açık kalır), uzun basıp parmağı kaldırmadan satırlar arasında gezdirip bırakma (titreşim + uygulama açılışı) ve menü dışında bırakma (kapanış) senaryolarını doğrula.
   - Düzenleme modunda sayfa kaydırma, öğe seçme, sürükle-bırak ve çıkış yayını test et.

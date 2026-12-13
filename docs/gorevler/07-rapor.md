# Görev 07 Raporu — Düzenleme Modu, Küçük Klasör, Perdesiz Açık Klasör, Ara Uzun Basış (2026-12-14)

Kabuk komutları kapalı olduğundan derleme, birim test ve Roborazzi ekran görüntüsü çalıştırmaları yapılmadı; tüm değişiklikler yalnızca dosya araçlarıyla uygulanıp statik olarak gözden geçirildi. Yeni kütüphane eklenmedi (`gradle/libs.versions.toml` değişmedi).

---

## 1. Değişen ve Eklenen Dosyalar

### `core:data`
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/UsageCounter.kt` *(güncellendi)*
  - `UsageSnapshot.topRecent(candidates, hiddenAppIds, dockKeys, ownPackageName, limit = 4)` saf seçim fonksiyonu eklendi (`lastLaunchedAt` azalan sırada; hiç açılmamışlar, gizliler, dock'takiler ve RUBY'nin kendi paketi elenir).
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/HomeRepository.kt` *(güncellendi)*
  - `removeItems(itemIds: Collection<Long>)` eklendi: düzenleme modundaki toplu kaldırma için var olan `deleteFolder` / `deleteItems` yolunu tek `mutex.withLock` altında çağırır ve boşalan sayfaları temizler.
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/RecentAppsSelectionTest.kt` *(yeni)*
  - `topRecent` birim testleri: açılış sayısına değil `lastLaunchedAt`'e göre sıralama, gizli/dock/RUBY paketlerinin düşmesi, 4 sınırı ve boş geçmiş durumu.

### `core:designsystem`
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/AppIcon.kt` *(güncellendi)*
  - `AppIcon`'a geriye uyumlu isteğe bağlı `labelShadow: Shadow? = null` parametresi eklendi (D3 açık klasörde etiketlere `siyah %35, 4 dp` okunurluk gölgesi verebilmek için).

### `feature:home`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/di/HomeModule.kt` *(güncellendi)*
  - `HomeViewModel`'e `UsageCounter` ve `ownPackageName = androidContext().packageName` bağlandı.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/vm/HomeViewModel.kt` *(güncellendi)*
  - Eski boş alan menüsü (`MenuPoint`, `emptyMenuPoint`, `OpenEmptyMenu`, `DismissEmptyMenu`, `SetLayoutLocked`) ve ana ekran hapındaki sesli arama kalıntısı (`voiceSearchAvailable`, `LaunchVoiceSearch`) temizlendi.
  - `HomeUiState`'e `editMode`, `selectedItemIds`, `recentAppsOpen`, `recentApps` ve `hasBlockingOverlay` eklendi.
  - `HomeEvent`'e `EnterEditMode`, `ExitEditMode`, `ToggleEditSelection`, `RemoveSelectedItems`, `OpenRecentApps`, `DismissRecentApps` eklendi.
  - `HomeEvent.LaunchApp` artık `usageCounter.recordLaunch(event.key)` çağırıyor ve `init`'te `usageCounter.load()` başlatılıyor; böylece ana ekrandan, klasörden ya da Son Kullanılanlar kartından açılan tüm uygulamalar kullanım kaydına işlenir.
  - Düzenleme modunda sürükleme / widget ekleme sonrası modda kalabilmek için `clearTransientOverlays(keepEditMode = true)` eklendi; `ResetOverlays` (ana ekran tuşu) düzenleme modunu ve seçimi kapatır.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeEditMode.kt` *(yeni)*
  - D1 düzenleme modu bileşenleri: sağ üst `Tamamlandı` hapı (`vurgu`/`vurguUstu`, 14 sp Medium, 20×10 dp), alt sayfa noktaları (etkin 16×6 dp `yazi`, pasif 6 dp `yazi` %40), 4 yuvarlak 60 dp düğme (`yuzey2` %88, 24 dp simge, 12 sp Medium etiket: Duvar kâğıdı / Efektler / Widget'lar / Ayarlar), aynı yükseklikte `kritik` toplu kaldırma hapı (`Ana ekrandan kaldır (n)`), boş hücre çerçevesi (`iconSize`, `iconCornerPercent`, `yazi` %5 dolgu, 1,5 dp `yazi` %30 kenar) ve 22 dp seçim dairesi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt` *(güncellendi)*
  - Boş alana uzun basma `layoutLocked` kapalıyken hafif titreşimle düzenleme modunu açar; `layoutLocked` açıkken açılmaz.
  - Düzenleme modunda dock + Ara hapı solup aşağı kayar; yerlerine sayfa noktaları ve 4 düğme (seçim varsa toplu kaldırma hapı) gelir; tüm öğelerde (uygulama, 1×1 ve 2×2 klasör, widget) sağ üstte 22 dp seçim dairesi görünür; dokunmak seçimi açıp kapatır (widget içi düğmeler engellenir), uzun basmak doğrudan sürüklemeyi başlatır; dock gizliyken `dragController.dockBounds` sıfırlanır.
  - `BackHandler` katmanlı kapatma yapar (sürükleme → widget seçici → menü → klasör → son kullanılanlar → düzenleme modu).
  - D2: `GridFolderIconCell` zemini `yuzey3` %55, kenarı `1 dp yazi %10`, 2×2 mini simge oranları `iconSize`'a bağlı (~6 dp kenar, ~4 dp ara, ~20 dp mini simge) olarak güncellendi.
  - D3: `folderOpenProgress` açık klasör sırasında ana ekran öğelerini (üst alan, ızgara, hap, dock) tamamen soldurur (`AnimationSpeed.OFF` iken eşzamanlı).
  - D4: `recentAppsOpenProgress` son kullanılanlar kartı açıkken Ara hapını gizler, üst alan + ızgarayı %35'e soldurur, dock'u parlak bırakır.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeDragOverlay.kt` *(güncellendi)*
  - 1×1 klasör sürükleme önizlemesi yeni D2 yarı saydam görünümüne ve oranlarına eşitlendi; `FolderPreviewIcons` 3 uygulamalı klasörde sütun hizasını koruyacak şekilde boş yuva koyar.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeMenus.kt` *(güncellendi)*
  - Eski `HomeEmptySpaceMenuOverlay` kaldırıldı.
  - D2: `HomeFolderMenuOverlay` içindeki tek satırlı boyut anahtarı iki seçenekli `Boyut: Küçük / Büyük` segment çubuğuna dönüştürüldü (mevcut `onResize(1, 1)` / `onResize(2, 2)` yoluna bağlı).
  - D3: `HomeFolderOverlay`'den `RubyScrim` ve kart `Surface` zemini kaldırıldı; solda 36 dp kenarlı 36 sp Regular başlık (dokununca mevcut satır içi ad düzenleme), altında 4 sütunlu her zaman etiketli simge ızgarası, koyu temada `Shadow(siyah %35, 4 dp)` okunurluk gölgesi ve boşluğa dokununca kapatma eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/FolderContainerTransform.kt` *(güncellendi)*
  - D3: kap dönüşümünde kart zemini ve kenarlık çizimi kaldırıldı; yalnızca içerik ve erken sönen 2×2 önizleme ölçeklenir; `onProgressChanged` ile ana ekran solmasını sürer.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeSearchPagePill.kt` *(güncellendi)*
  - D4: uzun basış artık sesli arama yerine `onLongPress` (son 4 uygulama kartı) tetikler; sesli arama parametreleri temizlendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/RecentAppsOverlay.kt` *(yeni)*
  - D4: `FolderContainerTransform` kalıbıyla Ara hapından dock'un hemen üstüne büyüyen son 4 uygulama kartı (genişlik ekran − 2×24 dp, köşe 28 dp, zemin `yuzey2` %94, çerçeve 1 dp `kenar` %60, "Son kullanılanlar" 13 sp Medium `yazi2`, 4 etiketli simge veya "Henüz uygulama açmadın" boş durumu).
- `feature/home/src/main/res/values/strings.xml` ve `values-tr/strings.xml` *(güncellendi)*
  - Kaldırılan boş alan menüsü (`home_menu_*`), eski klasör boyutu (`folder_action_size_large/small`) ve `home_voice_search` metinleri temizlendi; D1/D2/D4 İngilizce ve Türkçe metinleri eklendi.

### `app`
- `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt` *(güncellendi)*
  - `HomeScreen`'e `onOpenEffects = { pushRoute(RubyRoute.Settings) }` bağlandı.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt` *(güncellendi)*
  - `fakeHomeUiState()` içinden kaldırılan `voiceSearchAvailable` parametresi çıkarıldı.
  - `duzenlemeModuVeKlasorlerV5()` eklendi (7 yeni PNG: `80-duzenleme-modu.png`, `81-duzenleme-modu-secili.png`, `82-duzenleme-modu-acik.png`, `83-kucuk-klasorler.png`, `84-klasor-acik-perdesiz.png`, `85-klasor-acik-perdesiz-acik.png`, `86-son-kullanilanlar.png`).

---

## 2. Verdiğim Kararlar

1. **Efektler düğmesi hedefi:** Ayarlar'daki "Animasyon hızı" ve "Dokunma titreşimi" satırları ayrı bir alt sayfada değil, doğrudan `SettingsScreen` ana sayfasının "Hareketler ve his" bölümünde durduğu için `onOpenEffects` `RubyRoute.Settings`'e yönlendirildi (görevdeki "Ayrı bir sayfa yoksa Ayarlar ana sayfası" kuralına uyarak).
2. **Düzenleme modunda sürükleme ve seçim:** Düzenleme modundayken bir öğeye (uygulama, klasör, widget) dokunmak seçimi açıp kapatır; uzun basmak bağlam menüsü açmadan doğrudan `HomeDragController.startDrag(...)` ile sürüklemeyi başlatır ve bırakınca düzenleme modunda kalır.
3. **Toplu kaldırma hapı metin kontrastı:** `kritik` zemin üstünde yalnızca RUBY token'larıyla kontrastı korumak için koyu temada `colors.zemin`, açık temada `colors.vurguUstu` kullanıldı (`SettingsComponents.kt`'deki uyarı düğmesiyle aynı kural).
4. **D3 okunurluk gölgesi:** `Shadow(Color.Black.copy(alpha = 0.35f), blur = 4.dp)` koyu temada (`RubyTheme.isDark`) uygulandı; açık temada koyu metin (`#0E1716`) açık duvar kâğıdı üstünde zaten yüksek kontrastlı olduğundan gereksiz koyu hale oluşturmaz.
5. **Ana ekranda kullanım kaydı:** `HomeViewModel` daha önce `UsageCounter` kullanmıyordu; D4 "var olan açılış yolu, kullanım kaydı dahil" gereğini eksiksiz karşılamak için `HomeEvent.LaunchApp` içine `usageCounter.recordLaunch(event.key)` eklendi (böylece ana ekran, klasör ve Son Kullanılanlar kartı tek kayıttan beslenir).
6. **Yeni klasör varsayılanı:** `HomeDao.createFolderFromDrop` zaten `spanX = 1, spanY = 1` ile oluşturuyordu; 2×2 kategori klasörleri (`buildDefaultLayout`) korunup yalnızca el ile oluşturulan yeni klasörler 1×1 kalmaya devam etti.

---

## 3. Yapamadığım / Emin Olmadığım Yerler

1. **`docs/referans/hyperos/*.png` dosyaları okunamadı:** Kabuk komutları (`ls`/`find`) kapalı olduğu için klasör içindeki kesin dosya adları listelenemedi; görsel oran ve hizalamalar onaylı Figma tasarımı (`docs/tasarim/v5-duzenleme-klasor.png`) ve görev brifindeki kesin dp/sp/token değerlerine göre uygulandı.
2. **Derleme ve test çalıştırılmadı:** Kabuk kapalı olduğundan Kotlin derlemesi, birim testleri ve Roborazzi PNG üretimi çalıştırılamadı.
3. **Var olan açık klasör ekran görüntülerinin değişmesi:** `EkranGoruntusuTest.kt`'deki eski `53-klasor-acik.png`, `53b-klasor-kutudan.png` ve `65-koseler-0.png` testleri `HomeFolderOverlay` kullandığından D3 ile birlikte perdesiz/kartsız yeni görünümü çizecektir.
4. **Düzenleme modunda widget üstü uzun basma / dokunma:** `GridWidgetCell` düzenleme modundayken widget'ın üstüne şeffaf bir `combinedClickable` katmanı koyar; gerçek cihazda widget'a dokunup seçme ile uzun basıp sürüklemeye geçme sloplarının `PointerEventPass.Initial` ile akıcı çalıştığı doğrulanmalı.
5. **Seçim dairesi hizalaması:** `GridAppCell` ve `GridFolderIconCell`'de 22 dp seçim dairesi `iconSize / 2 - 4.dp, y = -2.dp` ofsetiyle simge karesinin sağ üst köşesine oturtuldu; farklı `IconSize` (48/56/64 dp) ve `showLabels = false` durumlarında hizası ekran görüntülerinde gözle kontrol edilmeli.

---

## 4. Claude'un Derleme Sonrası Bakması Gereken Noktalar

1. **Derleme ve birim testleri çalıştır:**
   - `./gradlew :core:data:testDebugUnitTest :app:assembleDebug`
   - `RecentAppsSelectionTest` (yeni) ve mevcut tüm `:core:data` / `:core:model` testlerinin yeşil olduğunu doğrula.
   - Kaldırılan `HomeEmptySpaceMenuOverlay`, `OpenEmptyMenu`, `SetLayoutLocked`, `voiceSearchAvailable` referanslarından başka bir dosyada kalan olup olmadığını (derleyici çıktısından) kontrol et.
2. **Roborazzi ekran görüntülerini üret ve `docs/tasarim/v5-duzenleme-klasor.png` ile karşılaştır:**
   - `./gradlew :app:recordRoborazziDebug`
   - Yeni PNG'leri incele:
     - `80-duzenleme-modu.png` (sağ üst `Tamamlandı`, boş hücre çerçeveleri, her öğede 22 dp daire, ortada sayfa noktaları, altta 4 yuvarlak düğme)
     - `81-duzenleme-modu-secili.png` (2 seçili onay rozeti + altta `Ana ekrandan kaldır (2)` kritik hapı, ızgara zıplamasız)
     - `82-duzenleme-modu-acik.png` (açık temada boş çerçeve ve seçim dairelerinin kontrastı)
     - `83-kucuk-klasorler.png` (1×1 yarı saydam klasörler, 2×2 mini simge oranları, dock ve hap)
     - `84-klasor-acik-perdesiz.png` ve `85-klasor-acik-perdesiz-acik.png` (perdesiz/kartsız, ana ekran tamamen solmuş, 36 sp Regular başlık ve etiketler okunaklı)
     - `86-son-kullanilanlar.png` (dock üstünde Son kullanılanlar 4'lü kart, hap gizli, ızgara/widget'lar %35, dock %100)
3. **Telefonda etkileşim doğrulaması:**
   - Boş alana uzun basma (`layoutLocked` açık/kapalı), düzenleme modunda sayfa kaydırma, çoklu seçip toplu kaldırma, sürükle-bırak, geri ve ana ekran tuşuyla çıkış.
   - Klasöre uzun basma menüsünde `Boyut: Küçük / Büyük` geçişi, yeni klasörün 1×1 açılması, açık klasörde başlığa dokunup yeniden adlandırma, boşluğa dokunup kapatma ve kap dönüşümü.
   - Ara hapına uzun basınca Son kullanılanlar kartının haptan açılıp kapanması, uygulama açtıktan sonra listenin en yeni başta güncellenmesi ve dock/gizli uygulamaların listede görünmemesi.

# Görev 06b Raporu — Çok Amaçlı Arama, Birleşik Hap + Sayfa Göstergesi ve Çekmece Süzgeci (2026-12-13)

Kabuk komutları kapalı olduğundan derleme, birim test ve Roborazzi ekran görüntüsü çalıştırmaları yapılmadı; tüm değişiklikler dosya araçlarıyla uygulandı ve statik olarak gözden geçirildi. Yeni dış kütüphane eklenmedi (`gradle/libs.versions.toml` değişmedi).

---

## 1. Modül Modül Değişen ve Eklenen Dosyalar

### `core:model`
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/Settings.kt` *(güncellendi)*
  - `SearchProviderIds`: `FILES = "files"` eklendi; `DEFAULT_ORDER` ve `ALL` sırası `APPS, SHORTCUTS, FILES, WEB, CONTACTS, SETTINGS, CALCULATOR` olarak güncellendi.
  - `WebSearchEngine`: `suggestUrl(query)` eklendi (`GOOGLE` → Firefox JSON uç noktası, `DUCKDUCKGO` → `ac/?q=`, `STARTPAGE`/`BING` → `null`).
  - `Settings`: 7 yeni arama ayarı eklendi (`searchProviderOrder`, `searchWebSuggestions`, `searchShowRecentFiles`, `searchAutoKeyboard`, `searchEnterOpensTop`, `searchLiveMotion`, `searchSaveHistory`).
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/SearchTextMatcher.kt` *(yeni)*
  - `feature:search` ve `feature:drawer` arasında paylaşılan `TurkishNormalizer` ve `AppMatcher` (`SCORE_EXACT`, `SCORE_PREFIX`, `SCORE_WORD_START`, `SCORE_INITIALS = 150`, `SCORE_CONTAINS`).
  - CamelCase ve çok kelimeli baş harf çıkarımı (`"tt" → TikTok`, `"gm" → Google Maps`, `"sr"/"şr" → Şehir Rehberi`).

### `core:platform`
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/SystemActions.kt` *(güncellendi)*
  - `FilePermissionState(hasMediaPermission, hasAllFilesAccess)`, `checkFilePermissions()`, `requiredMediaPermissions()`, `openAllFilesAccessSettings()` eklendi.

### `core:data`
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsMigration.kt` *(güncellendi)*
  - `resolveSearchProviderOrder(rawOrder)`: geçerli kayıtlı sırayı korur, bilinmeyen/tekrarlı kimlikleri atar ve eksik yeni sağlayıcıları (ör. `"files"`) varsayılan sırada sona ekler.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsRepository.kt` *(güncellendi)*
  - Yeni 7 arama ayarı anahtarı, yazıcı metotlar, `preferencesToSettings` ve `restoreSettings` güncellendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/BackupRepository.kt` *(güncellendi)*
  - Yeni 7 arama ayarı JSON yedeğine yazılır/okunur; eski yedeklerde eksik olanlar varsayılan değerlere ve `resolveSearchProviderOrder`'a taşınır.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/RecentSearchesRepository.kt` *(yeni)*
  - DataStore (`recent_searches`) içinde en çok 10, büyük/küçük harf duyarsız tekrarsız, en yeni başta son arama sorguları (`add`, `remove`, `clear`, saf birim test yardımcıları).
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/UsageCounter.kt` *(yeni — `feature:drawer`'dan paylaşıma taşındı)*
  - Aynı `"ruby_drawer_usage"` SharedPreferences dosyasını kullanarak Çekmece ve Arama boş sorgu ("Sık açılan 4 uygulama") arasında uygulama kullanım geçmişini paylaşır.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/DataModule.kt` *(güncellendi)*
  - `RecentSearchesRepository` ve `UsageCounter` tekil olarak kaydedildi.
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/RecentSearchesTest.kt` *(yeni)*
  - En çok 10 sınırı, tekrarsızlık, silme ve kodlama/çözme gidiş-dönüş testleri.
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/SettingsMigrationTest.kt` ve `BackupMigrationTest.kt` *(güncellendi)*
  - Yeni arama ayarları varsayılanları, kısmi kaynak sırası taşıması ve JSON yedek gidiş-dönüş testleri eklendi.

### `core:designsystem`
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/RubyIcons.kt` *(güncellendi)*
  - 24×24 Material vektörleri eklendi: `DragIndicator`, `Folder`, `InsertDriveFile`, `Description`, `Download`, `History`, `Share`.

### `feature:home`
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeSearchPagePill.kt` *(yeni)*
  - Dock'un hemen üstünde ortalı, 40 dp hug-width birleşik hap (dış yuva 44 dp sabit, dikey zıplama yok):
    - Sol: 18 dp `vurgu` büyüteç + "Ara" (`bodyMedium` 15 sp Medium `yazi`) + çok sayfada 1×16 dp `kenar` ayraç + sağda niri/DMS sayfa noktaları (`5 dp` pasif `yazi2` %50, `5 dp` aralık, etkin `14×5 dp` `vurgu`).
    - Basılı: "Ara" tarafına basınca 40 → 44 dp yay, `ton`/`tonUstu`, `rememberRubyHaptics().tick()`. Uzun bas = sesli arama.
    - Sayfa kaydırırken: "Ara" ve ayraç genişlik+alfa ile içeri çekilir; noktalar `6 dp` / `7 dp` aralık, etkin hap `20 dp` → `42 dp` (niri gibi önce ön kenar ilerler, sonra arka kenar yetişir). Kaydırma bitince ~350 ms sonra "Ara" geri açılır.
    - Noktalara dokunmak sonraki sayfaya geçer (son sayfada 0'a sarar); hapı yatay kaydırmak sayfa değiştirir.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeFloatingPanel.kt` *(güncellendi)*
  - Dock altındaki `RubySearchPill` tamamen kaldırıldı; panel artık yalnız dock satırını çizer.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt` *(güncellendi)*
  - Ayrı `HomePageIndicator` kaldırıldı; dock üstüne `HomeSearchPagePill` yerleştirildi.
  - `onSearchPillBoundsChanged`, `searchOpenProgress` (arama açılırken ızgara + dock geri çekilip söner, sabit hap gizlenir) ve ekran görüntüsü testleri için `previewPageOffsetFraction` eklendi.
- `feature/home/src/main/res/values/strings.xml` ve `values-tr/strings.xml` *(güncellendi)*
  - `home_search_pill_label` ("Search" / "Ara") ve `home_page_indicator_cd` eklendi.

### `feature:search`
- `feature/search/build.gradle.kts` *(güncellendi)*
  - `org.json` birim testleri için `testOptions { unitTests.isIncludeAndroidResources = true }` ve katalogda zaten bulunan `testImplementation(libs.robolectric)` eklendi.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/TurkishNormalizer.kt` *(güncellendi)*
  - `core:model`'deki `TurkishNormalizer`'a yönlendirildi.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/AppSearchProvider.kt` *(güncellendi)*
  - Puanlama `core:model`'deki `AppMatcher`'a bağlandı (baş harf eşleşmesi eklendi).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/SearchProvider.kt` *(güncellendi)*
  - `FileCategory` enum'u ve `SearchResult.FileItem`, `FilesPermissionPrompt`, `WebSuggestion` türleri eklendi.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/FileSearchProvider.kt` *(yeni)*
  - `MediaStore.Files` sorgusu (`DISPLAY_NAME LIKE ?` yer tutuculu, Türkçe katlanabilir harfler için `_` ön-jokeri + `TurkishNormalizer`/`AppMatcher` kesin süzmesi, en çok 30, `DATE_MODIFIED DESC`), kategori alt süzgeci ve boş sorgu için `loadRecentFiles(3)`. İzin yoksa tek satır `FilesPermissionPrompt`.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/WebSuggestionParser.kt` *(yeni)*
  - Google (Firefox istemcisi) ve DuckDuckGo JSON ayrıştırma (en çok 4, tekrarsız, hatalı JSON'da boş liste).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/provider/WebSearchProvider.kt` *(güncellendi)*
  - `HttpURLConnection` (`1,5 sn` bağlanma/okuma zaman aşımı, `UpdateChecker.kt` kalıbı), öneriler kapalıyken hiç ağ isteği yapmaz; önce "… için internette ara" satırını anında yayar, ardından en çok 4 öneri ekler.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/platform/SearchActions.kt` *(güncellendi)*
  - `openFile(uri, mimeType)` (`ACTION_VIEW` + `FLAG_GRANT_READ_URI_PERMISSION`) ve `shareFile(uri, mimeType)` (`ACTION_SEND` + `createChooser`) eklendi.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/vm/SearchAggregator.kt` *(yeni)*
  - Eski `combine(perProvider)` bekletme hatasını giderir: her sağlayıcı bağımsız olarak `streams.merge()` üzerinden akar; Uygulamalar `0 ms`, diğer sağlayıcılar `80 ms` gecikmeli, `flatMapLatest` ile eski sorgunun işleri iptal olur ve bölümler `Settings.searchProviderOrder`'a göre sıralanır.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/vm/SearchViewModel.kt` *(güncellendi)*
  - `SearchAggregator`, `SearchScope`, `FileCategory`, `TopAppMatch` (uygulama + en çok 4 kısayol), son aramalar (en çok 6 çip), sık açılan 4 uygulama, son 3 dosya, dosya/kişi izin yenileme ve sesli arama bağlandı.
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/ui/SearchContainerTransform.kt` *(yeni)*
  - `FolderContainerTransform` kalıbında arama kap dönüşümü (köşe hap → `corners.dp(28.dp)`, eşit içerik ölçeği, açılış yay `0.82 / 380`, kapanış `1.0 / 520`, açılışta "Ara" → "Her yerde ara" ve internet/dosya/mikrofon simgelerinin sıralı belirişi; canlı hareket kapalıyken basit solma).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/ui/SearchOverlay.kt` *(güncellendi)*
  - Durumsuz `SearchContent` ayrıldı; klavyeye yaslı alt giriş alanı (`windowInsets.ime`), üstünde yatay kayan kapsam çipleri (`Tümü · Uygulamalar · Dosyalar · İnternet · Kişiler · Ayarlar`), Dosyalar kapsamında alt çipler (`Görsel · Video · Ses · Belge · İndirilenler`) ve zengin dosya satırları (tür · klasör · boyut · tarih, dokun = aç, uzun bas = paylaş), boş sorgu görünümü, En İyi Eşleşme büyük kartı, aşağı çekip kapatma (`NestedScrollConnection`), satır belirişi (120 ms solma + 8 dp kayma).
- `feature/search/src/main/kotlin/com/shurai/ruby/feature/search/di/SearchModule.kt` *(güncellendi)*
  - `FileSearchProvider` ve güncellenen `WebSearchProvider`/`SearchViewModel` bağlandı.
- `feature/search/src/main/res/values/strings.xml` ve `values-tr/strings.xml` *(güncellendi)*
- `feature/search/src/test/kotlin/com/shurai/ruby/feature/search/provider/AppSearchProviderTest.kt` *(güncellendi)*
- `feature/search/src/test/kotlin/com/shurai/ruby/feature/search/provider/WebSuggestionParserTest.kt` *(yeni)*
- `feature/search/src/test/kotlin/com/shurai/ruby/feature/search/vm/SearchAggregatorTest.kt` *(yeni)*

### `feature:drawer`
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/data/UsageCounter.kt` *(güncellendi)*
  - `core:data`'daki ortak `UsageCounter`/`UsageSnapshot`'a typealias yapıldı.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/di/DrawerModule.kt` *(güncellendi)*
  - Çift `UsageCounter` kaydı kaldırıldı (artık `dataModule`'den gelir).
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/vm/DrawerViewModel.kt` *(güncellendi)*
  - Yerinde uygulama süzgeci durumu (`filterQuery`, `isFilterActive`) ve olayları (`ActivateFilter`, `FilterQueryChanged`, `ClearFilter`, `LaunchFirstFilteredApp`) eklendi; `AppMatcher` ile Türkçe katlama + kelime başı + baş harf eşleşmesi.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerOverlay.kt` *(güncellendi)*
  - Çekmece arama hapı artık genel aramayı açmaz; yerinde `BasicTextField` süzgecine döner, Enter ilk eşleşmeyi açar, sonuç yoksa "Uygulama bulunamadı" + "Her yerde ara" düğmesi genel aramayı o sorguyla açar. Çekmece görünümü korundu.
- `feature/drawer/src/main/res/values/strings.xml` ve `values-tr/strings.xml` *(güncellendi)*

### `feature:settings`
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/vm/SettingsViewModel.kt` *(güncellendi)*
  - `RecentSearchesRepository` eklendi; `filePermission`, `recentSearchCount` ve yeni arama ayar olayları eklendi.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/di/SettingsModule.kt` *(güncellendi)*
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsComponents.kt` *(güncellendi)*
  - `searchProviderLabelRes` içine `SearchProviderIds.FILES` eklendi.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsSubScreens.kt` *(güncellendi)*
  - `SearchSettingsScreen` + durumsuz `SearchSettingsContent` 5 bölüme genişletildi: Kaynaklar (tutamaçla sürükle-sırala + anahtarlar + Dosyalar izin durumu), İnternet (motor seçimi + Arama önerileri), Dosyalar (Tüm dosyalara erişim + Son açılan dosyaları göster), Davranış (Klavye kendiliğinden açılsın, Enter en iyi eşleşmeyi açsın, Canlı hareket), Geçmiş (Son aramaları kaydet + onay iletişim kutulu Geçmişi temizle).
- `feature/settings/src/main/res/values/strings.xml` ve `values-tr/strings.xml` *(güncellendi)*

### `app`
- `app/src/main/AndroidManifest.xml` *(güncellendi)*
- `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt` *(güncellendi)*
  - `searchPillBounds`, `searchOpenProgress`, `searchInitialQuery` bağlandı (`HomeScreen` ↔ `DrawerOverlay` ↔ `SearchOverlay`); `SearchSettingsScreen`'e `refreshSystemSignal` geçirildi.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt` *(güncellendi)*
  - Yeni 5 test fonksiyonu ile 9 yeni ekran görüntüsü eklendi: `70-hap-bosta.png`, `71-hap-kaydirirken.png`, `72-arama-bos.png`, `73-arama-sonuc.png`, `74-arama-dosyalar.png`, `75-cekmece-suzgec.png`, `76-ayarlar-arama.png`, `77-ayarlar-arama-alt.png`, `78-arama-acilis-yarim.png`.

---

## 2. Yeni İzinler ve Gerekçeleri (`AndroidManifest.xml`)

| İzin | Kapsam / Koşul | Gerekçe |
|---|---|---|
| `android.permission.READ_MEDIA_IMAGES` | API 33+, çalışma anı (yalnız kullanıcı "İzin ver"e dokununca) | `MediaStore.Files` üzerinden görsel dosyalarını aramak ve son dosyaları göstermek. |
| `android.permission.READ_MEDIA_VIDEO` | API 33+, çalışma anı (yalnız kullanıcı "İzin ver"e dokununca) | `MediaStore.Files` üzerinden video dosyalarını aramak. |
| `android.permission.READ_MEDIA_AUDIO` | API 33+, çalışma anı (yalnız kullanıcı "İzin ver"e dokununca) | `MediaStore.Files` üzerinden ses/müzik dosyalarını aramak. |
| `android.permission.READ_EXTERNAL_STORAGE` (`maxSdkVersion="32"`) | Yalnız Android 12 (API 31–32), çalışma anı | Ayrıntılı medya izinleri öncesi Android 12 cihazlarda `MediaStore.Files` araması için yedek izin. |
| `android.permission.MANAGE_EXTERNAL_STORAGE` | İsteğe bağlı; yalnız sistem ayarları ekranından | PDF/belge ve İndirilenler klasöründeki medya dışı dosyaların tamamını arayabilmek için (izin yoksa uygulama yalnızca medya aramasıyla ya da izin isteme satırıyla düzgün çalışır). |

---

## 3. Yeni Ayar Anahtarları ve Varsayılanlar

### `SettingsRepository` (`settings` DataStore) ve `BackupRepository` (JSON `settings`)

| `Settings` alanı | DataStore anahtarı | JSON alanı | Varsayılan |
|---|---|---|---|
| `searchProviderOrder` | `search_provider_order` (virgülle ayrılmış) | `searchProviderOrder` (dizi) | `["apps","shortcuts","files","web","contacts","settings","calculator"]` |
| `searchWebSuggestions` | `search_web_suggestions` | `searchWebSuggestions` | `true` |
| `searchShowRecentFiles` | `search_show_recent_files` | `searchShowRecentFiles` | `true` |
| `searchAutoKeyboard` | `search_auto_keyboard` | `searchAutoKeyboard` | `true` |
| `searchEnterOpensTop` | `search_enter_opens_top` | `searchEnterOpensTop` | `true` |
| `searchLiveMotion` | `search_live_motion` | `searchLiveMotion` | `true` |
| `searchSaveHistory` | `search_save_history` | `searchSaveHistory` | `true` |

### `RecentSearchesRepository` (`recent_searches` DataStore)
- Anahtar: `recent_queries` (ASCII `\u001F` ayırıcılı, en çok 10 kayıt, büyük/küçük harf duyarsız tekrarsız, en yeni en başta).

---

## 4. Dock Altı Çubuğun Kalkmasıyla Görseli Değişen Eski Ekran Görüntüsü Testleri

Var olan testlerin imzaları korundu (`HomeContent` ve `DrawerContent` yeni parametreleri varsayılanlı) ve beklenen görüntüleri değiştirilmedi; ancak dock altındaki arama çubuğu kalkıp dock üstüne birleşik 40 dp hap geldiği için aşağıdaki mevcut testlerin yeniden kayıt/doğrulama çıktısında ana ekran alt bölgesi yeni düzene göre çizilecektir:

- `anaEkranWidgetli()` → `18-ana-ekran-widgetli.png`, `18-ana-ekran-widgetli-acik.png`
- `hareketAltSayfaVeSurukleme()` → `41-alt-sayfa.png`, `42-alt-sayfa-surukleniyor.png`
- `surukleBirakVeKlasorler()` → `50-surukle.png` .. `56-kategori-sayfasi-acik.png`
- `simgeStilleri()` → `60-simge-derinlik.png` .. `64-simge-orijinal.png`
- `koselerSifir()` → `65-koseler-0.png`
- `cekmece()` → `20-cekmece-acilis.png`, `20-cekmece-acilis-acik.png` (arama hapı yer tutucusu artık "Uygulama ara").
- `ayarlarUstVeAcik()` / `ayarlarAlt()` → `30-ayarlar-ust.png`, `34-ayarlar-acik.png` (Arama satırı özeti artık 7 kaynağı sayar; `fakeSettingsUiState` 1 kapalı kaynakla `6 kaynak · DuckDuckGo` gösterir).

---

## 5. Emin Olunmayan API'ler ve Doğrulama Gereken Noktalar

1. **Birim testlerde Turbine yerine `kotlinx-coroutines-test`:**
   - `gradle/libs.versions.toml` içinde Turbine bulunmadığından ve görev yeni kütüphane eklemeyi kesin olarak yasakladığından, `SearchAggregatorTest` akış doğrulaması katalogda zaten bulunan `kotlinx-coroutines-test` (`runTest`, `backgroundScope.launch`, `advanceTimeBy`, `runCurrent`, `CompletableDeferred`) ile yazıldı.
2. **`78-arama-acilis-yarim.png` içinde el ile `createComposeRule()` çalıştırma:**
   - Diğer testlerdeki `captureRoboImage(path) { ... }` çağrılarıyla `ComponentActivity` çakışması yaşamamak için `aramaAcilisYarim()` içinde `createComposeRule().apply(Statement, Description).evaluate()` ile yalnız o teste özel `mainClock.autoAdvance = false` kullanıldı. Roborazzi 1.81.0 + Compose 2026.12.00 altında `rule.onRoot().captureRoboImage(...)` ve `80 ms` yay ilerletmesinin (0.82 / 380 yayında ~%51) beklendiği gibi çalıştığı ilk test koşusunda doğrulanmalı.
3. **`77-ayarlar-arama-alt.png` kaydırma konumu (`ScrollState(initial = 2600)`):**
   - 7 kaynak satırı + 4 arama motoru + öneriler + Dosyalar + Davranış + Geçmiş yüksekliği tahmin edilerek `2600` px verildi; alt bölümlerin kadraja tam oturması PNG'ye bakılarak gerekirse ayarlanabilir.
4. **Ayarlar › Kaynaklar tutamaç sürüklemesi ile dikey kaydırma etkileşimi:**
   - Tutamaç kutusundaki `detectVerticalDragGestures` sürükleme başladığında `verticalScroll(enabled = draggedId == null)` ile sayfa kaymasını kilitler. Bazı Android sürümlerinde üst `verticalScroll` dokunma eğimini önce yakalarsa `detectDragGesturesAfterLongPress` ya da `awaitEachGesture` ile ince ayar gerekebilir.
5. **Android 13+ `MediaStore.Files` üzerinde medya dışı belgeler:**
   - Yalnız `READ_MEDIA_*` izni varken Android 13+ `MediaStore.Files` yalnız görsel/video/ses döndürür; PDF ve diğer belgeler/indirilenler kullanıcının Ayarlar'dan "Tüm dosyalara erişim" (`MANAGE_EXTERNAL_STORAGE`) vermesiyle görünür. Dosyalar kapsamında bu yüzden alt ipucu satırı eklendi.
6. **Kullanılmayan içe aktarma / ktlint:**
   - Derleyici çalıştırılamadığı için dosya bazlı statik kontrol yapıldı; derlemede çıkabilecek küçük import/biçimlendirme uyarıları temizlenebilir.

---

## 6. Telefonda Denenmesi Gerekenler

1. **Birleşik hap ve sayfa göstergesi:**
   - Tek sayfa vs çok sayfada (2–3 sayfa) ayraç ve noktaların gizlenip görünmesi.
   - "Ara" tarafına basılı tutma (40 → 44 dp yay + `ton`/`tonUstu` + hafif titreşim; uzun basmada sesli arama).
   - Sayfa kaydırırken "Ara"nın içeri çekilmesi, etkin hapın parmak hareketiyle niri gibi uzayıp yeni sayfaya akması ve kaydırma bitince ~350 ms sonra "Ara"nın dikey zıplama olmadan geri açılması.
   - Noktalara dokunarak sayfa ilerletme (son sayfada 0'a sarma) ve hap üzerinde yatay kaydırarak sayfa değiştirme.
2. **Kap dönüşümü ve arama yüzeyi:**
   - Hapa dokunma, yukarı/aşağı kaydırma hareketi (`SwipeUpAction.SEARCH` / `SwipeDownAction.SEARCH`) ile kap dönüşümünün haptan açılıp kapanması; ızgara ve dock'un geri çekilip sönmesi; "Canlı hareket" kapalıyken basit solmaya dönmesi.
   - Klavye (`windowInsets.ime`) açıldığında alanın ve kapsam çiplerinin klavye üstüne düzgün oturması; liste en üstteyken aşağı çekince kapanması.
   - Boş sorguda son aramalar (en çok 6 çip, uzun bas = sil), sık 4 uygulama, son 3 dosya.
   - Sorgu varken: En iyi eşleşme kartında uygulama + kısayolları; Enter tuşunun en iyi eşleşmeyi açması; canlı Google/DuckDuckGo önerilerinin 1,5 sn içinde gelmesi ve "Arama önerileri" kapalıyken ağ isteği yapılmaması.
3. **Dosya araması ve izin akışı:**
   - İlk kurulumda izin istemeden yalnız "Dosyaları aramak için izin ver" satırının görünmesi; dokununca çalışma anı medya izinlerinin açılması; Ayarlar'dan "Tüm dosyalara erişim" verince PDF/belge ve İndirilenler'in de gelmesi.
   - Dosya satırına dokununca uygun uygulamayla açılması (`ACTION_VIEW` + `FLAG_GRANT_READ_URI_PERMISSION`), uzun basınca paylaşım sayfasının açılması.
4. **Çekmece süzgeci:**
   - Çekmecedeki arama hapına dokununca genel aramanın açılmayıp yerinde metin alanına dönmesi, `"tt"` → TikTok / `"gm"` → Google Maps / Türkçe `ş-s` eşleşmesi, Enter ile ilk uygulamanın açılması, eşleşme yoksa "Her yerde ara"nın genel aramayı o sorguyla açması.
5. **Ayarlar › Arama:**
   - Kaynak sırasını tutamaçtan sürükleyip değiştirdikten sonra arama sonuç bölümlerinin yeni sırada gelmesi, tüm anahtarların (klavye, Enter, canlı hareket, öneriler, son dosyalar, geçmiş) ve onaylı "Geçmişi temizle" işleminin çalışması, JSON yedek dışa/içe aktarımında korunması.

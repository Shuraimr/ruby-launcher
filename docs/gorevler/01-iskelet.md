# Görev 01 — Proje iskeleti (v0.1, 2026-12-12)

**Kabuk komutları KAPALI.** Komut çalıştırma, derleme yapma, dosya indirme. Yalnızca dosya oku/yaz. Gradle wrapper'ı (gradlew, gradle-wrapper.jar) yazma; onu Claude üretecek. Yalnızca `gradle/wrapper/gradle-wrapper.properties` dosyasını yaz.

Önce şunları oku: `CLAUDE.md`, `docs/KARARLAR.md`, `docs/MIMARI.md`. Bu brif onlarla çelişirse bu brif geçerli.

## Hedef

Telefonda kurulup varsayılan launcher yapılabilen, **derlenen ve çalışan** bir taban. Özellik sayısı değil sağlamlık önemli: kullanıcı önce hataları test edecek. Yarım özellik koyma. Yapılmayan şey arayüzde görünmesin.

## Sabitler

- Paket / namespace kökü: `com.shurai.ruby` (modüller `com.shurai.ruby.core.model`, `com.shurai.ruby.feature.home` …). applicationId `com.shurai.ruby`, debug için `.debug` soneki.
- minSdk 31, targetSdk 36, compileSdk 37. JDK 21 toolchain.
- Lisans GPL-3.0 (kaynak dosyalarına başlık yazma, yeter).

## Sürümler (`gradle/libs.versions.toml`, başka kütüphane EKLEME)

| | sürüm |
|---|---|
| Gradle (wrapper properties) | 9.9.4 |
| Android Gradle Plugin | 9.5.3 (**yerleşik Kotlin**: `org.jetbrains.kotlin.android` eklentisini uygulama) |
| Kotlin (KGP + `org.jetbrains.kotlin.plugin.compose`) | 2.5.0 |
| KSP | 2.3.15 |
| Compose BOM | 2026.12.00 (material3, material-icons yok, ui, ui-tooling-preview, foundation) |
| activity-compose | 1.13.0 |
| core-ktx | 1.19.1 |
| lifecycle (runtime-compose, viewmodel-compose) | 2.11.1 |
| navigation3 (runtime, ui) | 1.2.2 |
| room (runtime, ktx, compiler) | 2.8.5 |
| datastore-preferences | 1.3.0 |
| koin (android, androidx-compose) | 4.2.2 (koin-bom ile) |
| coil3 (coil-compose) | 3.7.0 |
| kotlinx-coroutines-android | 1.11.0 |
| profileinstaller | 1.4.1 |
| Test: junit 4.13.2, kotlinx-coroutines-test 1.11.0 | |

Material simgeleri kütüphanesi YOK: gereken birkaç simgeyi `core:designsystem` içinde `ImageVector` olarak tanımla (Material Symbols path verileri: search, apps, settings, add, edit, info, delete, visibility_off, wallpaper, widgets, close, arrow_back).

## Gradle

- `settings.gradle.kts`: `includeBuild("build-logic")`, repolar google + mavenCentral, `TYPESAFE_PROJECT_ACCESSORS`.
- `build-logic/convention`: `ruby.android.application`, `ruby.android.library`, `ruby.android.compose`, `ruby.android.feature` (library + compose + koin + lifecycle + `core:designsystem`, `core:model` bağımlılığı). Ortak ayarlar (SDK, JDK 21, Kotlin seçenekleri) burada, modüllerde tekrar etme.
- `gradle.properties` (makine 7,7 GB RAM): `org.gradle.jvmargs=-Xmx1536m -XX:MaxMetaspaceSize=512m -Dfile.encoding=UTF-8`, `org.gradle.workers.max=2`, `org.gradle.parallel=false`, `org.gradle.caching=true`, `kotlin.daemon.jvmargs=-Xmx1024m`, `android.useAndroidX=true`, `org.gradle.configuration-cache=true`.
- Release: R8 açık (`isMinifyEnabled = true`, `isShrinkResources = true`), imzalama yok (sonra).

## Modüller

```
app/  core/model  core/designsystem  core/data  core/platform
feature/home  feature/drawer  feature/search  feature/settings
build-logic/
```
Kurallar `docs/MIMARI.md`'de: feature modülleri birbirini görmez. Çekmece ve arama ana ekranın üstünde açılan katmanlardır; bunları `app` birleştirir (feature'lar birbirini import etmez, `app` composable'ları yan yana koyar ve durumları bağlar).

## core:model
`AppEntry(key: AppKey, label: String, isWork: Boolean)`, `AppKey(packageName, className, userSerial: Long)`, `HomeItem` (sealed: `App(key)`, `Folder(id, name, apps)`), `HomeCell(page, x, y)`, ayar tipleri (`ThemeMode { SYSTEM, DARK, LIGHT }`, `ColorSchemeId { TELA }`, `Settings` veri sınıfı). Saf Kotlin, Android bağımlılığı yok.

## core:designsystem
- **Token'lar** Figma `Renk` değişkenleriyle aynı adlar (Kotlin'de camelCase): `RubyColors(zemin, yuzey1, yuzey2, yuzey3, kenar, yazi, yazi2, ton, tonUstu, vurgu, vurguUstu)`, `CompositionLocal` ile verilir (`RubyTheme.colors`). Ayrıca Material3 `ColorScheme`'e eşlenir (background=zemin, surface=yuzey2, surfaceContainer=yuzey1, surfaceContainerHigh=yuzey3, outline=kenar, onSurface=yazi, onSurfaceVariant=yazi2, primary=vurgu, onPrimary=vurguUstu, primaryContainer=ton, onPrimaryContainer=tonUstu, secondaryContainer=ton, onSecondaryContainer=tonUstu).
- Tela şeması:

| token | Koyu | Açık |
|---|---|---|
| zemin | #101414 | #EEF4F3 |
| yuzey1 | #161B1B | #F6FAF9 |
| yuzey2 | #1C2222 | #FFFFFF |
| yuzey3 | #242B2B | #E3ECEA |
| kenar | #34403F | #C3D1CE |
| yazi | #E6EDEC | #0E1716 |
| yazi2 | #9DAAA8 | #4B5B59 |
| ton | #12403C | #C9EEE7 |
| tonUstu | #B5F0E6 | #00332D |
| vurgu | #5ED8C6 | #006B5F |
| vurguUstu | #00201C | #FFFFFF |

  Şemalar bir `Map<ColorSchemeId, Pair<RubyColors, RubyColors>>` içinde dursun ki yeni şema tek satır eklemek olsun.
- `RubyTheme(themeMode, scheme)`: sistem/koyu/açık. Süreler ve eğriler de token: `RubyMotion` (`hizli=150ms`, `orta=250ms`, `yavas=400ms`, eğri `FastOutSlowIn` + yaylar için `spring(dampingRatio=0.85f, stiffness=StiffnessMediumLow)`). Sistem "animasyonları kapat" ayarına (`ANIMATOR_DURATION_SCALE == 0`) uyulur.
- **Varsayılan duvar kâğıdı `RubyWallpaper(dark: Boolean)`**: Canvas ile prosedürel çizim (Figma'daki tasarımın aynısı, tasarım birimi 412×915). Ölçek: sx = w/412, sy = h/915; x koordinatları sx, y koordinatları sy ile, yarıçaplar `min(sx, sy)` ile çarpılır.
  - Zemin: koyu `#0A1212`, açık `#EAF4F2`.
  - Işıma: radyal gradyan, merkez (0.8w, 0.82h), yarıçap 0.7×max(w,h); renk koyu `#1E8C7E` / açık `#5ED8C6`, merkezde alfa 0.35, kenarda 0.
  - İki kristal: `gem(cx=338, cy=800, R=250, rot=0.2)` ve `gem(cx=352, cy=268, R=30, rot=-0.25)` (koordinatlar 412×915 tasarım biriminde).
  - `gem`: n=8. i=0..7 için a = rot + i·2π/8; tabla noktası T[i] = c + 0.5R·(cos a, sin a); kuşak noktası G[i] = c + R·(cos(a+π/8), sin(a+π/8)). Yüzler: her i için yıldız üçgeni (T[i], T[i+1], G[i]) ton = sh(üçgen, 0); uçurtma üçgeni (G[i-1], T[i], G[i]) ton = sh(üçgen, −0.18); tabla sekizgeni (T[0..7]) ton = 0.62.
  - `sh(pts, off)`: d = ağırlık merkezi − c, normalize; L = (−0.6, −0.8); t = 0.5 + 0.5·(d·L) + off; [0,1]'e kırp.
  - Renk = palette(t), parçalı doğrusal: koyu `0:#051615, 0.5:#0A3934, 0.8:#146A60, 1:#3EBFAB`; açık `0:#7DC4B8, 0.5:#A9DED5, 0.8:#CFEEE8, 1:#F7FCFB`.
  - Her yüzün kenarı 1 px çizgi: koyu `#9BEADC` alfa 0.12, açık `#0F5A52` alfa 0.10.
  - Path'ler boyut değişince yeniden hesaplanır (`remember(size)`), her karede değil.
- Ortak bileşenler: `AppIcon` (aşağıda), `RubySearchBar` (56 dp hap, yuzey3 %92, solda arama simgesi, metin alanı, sağda isteğe bağlı 44 dp `ton` daire düğme), `RubyChip`, `RubySheet` gibi gereken kadar.
- **AppIcon**: 56 dp daire, altında 12 sp etiket (1 satır, sonu `…`), genişlik 80 dp. Temalı kip açıkken: daire `ton`, ortada uygulamanın monochrome katmanı `tonUstu` ile boyanmış (API 33+ `AdaptiveIconDrawable.monochrome`). Monochrome yoksa ya da temalı kip kapalıysa: uygulamanın kendi simgesi daireye kırpılmış. Duvar kâğıdı üstündeki etiket `yazi` + hafif gölge (sadece koyu temada).

## core:platform
- `AppsSource`: `LauncherApps.getActivityList(null, user)` tüm profiller için (`UserManager.getUserProfiles()`), `LauncherApps.Callback` ile kurulma/kaldırılma/güncelleme → `Flow<List<AppEntry>>` (callbackFlow, `Dispatchers.IO`). Kendi paketimizi listeden çıkar. İş profili: `UserManager.isManagedProfile` yerine `LauncherApps.getLauncherUserInfo` (API 35+) varsa onu, yoksa ana kullanıcı değilse iş say.
- `IconProvider`: `LauncherActivityInfo.getIcon(density)`, `LruCache` (bellek sınırlı, ~1/16 maxMemory), IO'da yükleme, Compose için `ImageBitmap` + monochrome ayrı. Paket güncellenince o paketin önbelleği silinir.
- `ShortcutsSource`: `LauncherApps.getShortcuts` (yalnızca `hasShortcutHostPermission()` true ise; değilse boş liste), kısayolu başlatma `startShortcut`.
- `AppLauncher`: `LauncherApps.startMainActivity(component, user, sourceBounds, opts)`; uygulama bilgisi `startAppDetailsActivity`; kaldır `Intent.ACTION_DELETE` (`package:` uri; iş profili için `Intent.EXTRA_USER`).
- `SystemActions`: bildirim panelini aç (`StatusBarManager` → reflection `expandNotificationsPanel`, izin `android.permission.EXPAND_STATUS_BAR`; başarısızsa sessizce hiçbir şey yapma), web araması (`Intent.ACTION_WEB_SEARCH`), varsayılan launcher isteği (`RoleManager.createRequestRoleIntent(ROLE_HOME)`), varsayılan launcher mı kontrolü.

## core:data
- Room `RubyDatabase`: `home_items` (id, page, x, y, type[APP|FOLDER], package, class, userSerial, folderId nullable, position), `folders` (id, name). `HomeRepository`: `Flow<HomeLayout>`, ekle/sil/taşı, ilk kurulum düzeni.
- İlk kurulumda (veritabanı boşsa) dock'a varsayılan 4 uygulama: telefon (`ACTION_DIAL`), mesajlar (`Intent.makeMainSelectorActivity(ACTION_MAIN, CATEGORY_APP_MESSAGING)`), tarayıcı (`CATEGORY_APP_BROWSER`), kamera (`MediaStore.ACTION_IMAGE_CAPTURE` çözümü); bulunamayan atlanır. Sayfa 0'a başka bir şey koyma.
- Kaldırılan uygulamanın öğeleri `AppsSource` güncellemesiyle temizlenir.
- DataStore `SettingsRepository`: themeMode, colorScheme, themedIcons (varsayılan true), rubyWallpaper (varsayılan true), gridColumns (4/5, varsayılan 4), hiddenApps (Set<String>).

## feature:home
- Ekran düzeni Figma "Ana ekran" (`docs/KARARLAR.md`'deki Figma düğümleri): durum çubuğu boşluğu; saat widget'ı (sol üst: saat 76 sp ince, altında tarih `EEEE, d MMMM` yerel dilde, `tonUstu`; dakika değişince güncellenir); ızgara (gridColumns sütun, 4 satır sabit yükseklik); sayfa göstergesi; dock (4 simge, etiketsiz); altta `RubySearchBar` (metin "Uygulama, kişi, ayar ara", sağda çekmece düğmesi). Gezinme çubuğu boşluğu (edge-to-edge, `WindowInsets`).
- `HorizontalPager` ile sayfalar. Sayfa yoksa tek boş sayfa.
- Hareketler: **yukarı kaydır → çekmece**, **aşağı kaydır → bildirim paneli**, simgeye dokun → aç, **simgeye uzun bas → kısayol menüsü** (Figma "Kısayol menüsü": uygulama kısayolları + Bilgi / Kaldır / Ana ekrandan kaldır; "Düzenle" ve "Gizle" bu görevde YOK), **boşluğa uzun bas → düzenleme sayfası** (alttan sayfa: Duvar kâğıdı [sistem duvar kâğıdı seçicisi `Intent.ACTION_SET_WALLPAPER`], Ayarlar). Widget düğmesi YOK (sonraki görev).
- Klasör: veri modeli ve açık klasör kartı (Figma "Klasör açık": ortada kart, başlık, 4 sütun simge, dışarı dokununca kapanır). Klasör oluşturma (sürükle bırak) bu görevde yok; klasör kartının çizilmesi ve açılması yeterli.
- Ana ekran tuşu: `MainActivity.onNewIntent` → açık katman varsa (çekmece, arama, klasör, menü) kapat; yoksa ve sayfa ≠ 0 ise sayfa 0'a kaydır.
- Geri tuşu ana ekranda hiçbir şey yapmaz; katman açıksa onu kapatır (öngörülü geri: `PredictiveBackHandler`/`BackHandler`).
- Duvar kâğıdı: ayar `rubyWallpaper` açıksa `RubyWallpaper` en altta çizilir; kapalıysa pencere sistem duvar kâğıdını gösterir (`android:windowShowWallpaper=true`, pencere arka planı şeffaf).

## feature:drawer
- Figma "Çekmece": ana ekranın üstünde, parmağı takip eden alttan sayfa (`AnchoredDraggable`, aşağı kaydırınca kapanır, kaydırma listenin en üstündeyken). Üstte sekmeler: Tümü / İş (yalnızca iş profili varsa görünür). Izgara gridColumns sütun, Türkçe sıralama (`java.text.Collator` locale `tr`), sağda harf kaydırıcı (dokun/sürükle → o harfe kaydır). Altta `RubySearchBar` ("Uygulamalarda ara"); yazınca ızgara süzülür.
- Simgeye uzun bas → "Ana ekrana ekle" (ilk boş hücreye) + Bilgi + Kaldır.
- Gizli uygulamalar (hiddenApps) listede görünmez.

## feature:search
- `interface SearchProvider { val id: String; val order: Int; fun search(query: String): Flow<List<SearchResult>> }`, `SearchResult` (sealed: `App(entry)`, `Web(query)`).
- Sağlayıcılar: `AppSearchProvider` (Türkçe büyük/küçük harf ve aksan duyarsız: İ/ı/i, ş/s, ğ/g, ü/u, ö/o, ç/c eşlenir; puan: tam eşleşme > baş > kelime başı > içerir), `WebSearchProvider` (her zaman son satır). Koin ile `getAll<SearchProvider>()`; yeni sağlayıcı = yeni sınıf + Koin satırı.
- Ekran Figma "Arama": arama çubuğuna dokununca açılır, arka plan `zemin` %93, alan klavyenin hemen üstünde (`imePadding`), sonuçlar alanın üstünde gruplu kartlar, **en iyi eşleşme en altta** (başparmağa yakın). Klavyede "Git" → ilk uygulamayı aç. Boş sorguda sonuç yok.
- Sorgu 100 ms debounce; sağlayıcılar paralel, `combine`.

## feature:settings
- Tek ekran, gruplu kartlar: Görünüm (Tema: Sistem/Koyu/Açık; Renk şeması: Tela; Temalı simgeler; RUBY duvar kâğıdı; Izgara sütunu 4/5), Ana ekran (Varsayılan launcher yap: değilse görünür), Hakkında (sürüm).
- Ayarlar ana ekrandan Navigation 3 ile ayrı hedef olarak açılır.

## app
- `MainActivity`: `HOME` + `DEFAULT` + `LAUNCHER` intent filtresi, `launchMode="singleTask"`, `stateNotNeeded="true"`, `excludeFromRecents="true"`, `resizeableActivity`, `windowSoftInputMode="adjustResize"`, `screenOrientation` serbest. Edge-to-edge, şeffaf sistem çubukları. Tema `Theme.Ruby` (Material3 DayNight NoActionBar, `windowShowWallpaper=true`, şeffaf arka plan).
- İzinler: `QUERY_ALL_PACKAGES` YOK (LauncherApps yeterli), `EXPAND_STATUS_BAR`, `SET_WALLPAPER` gerekmez.
- `RubyApp : Application` Koin başlatır. Navigation 3 `NavDisplay`: `Home`, `Settings`.
- İlk açılışta ve varsayılan launcher değilsek ana ekranın üstünde kapatılabilir tek bir kart: "RUBY'yi varsayılan ana ekran yap" (RoleManager isteği). Kapatılınca tekrar gösterilmez (ayara yaz).

## Metinler
`values/strings.xml` İngilizce, `values-tr/strings.xml` Türkçe. Arayüzde sabit metin yok.

## Kod kalitesi
- Her ekranda `UiState` + ViewModel + tek yönlü olaylar. Compose ekranı durum tutmaz (yalnız saf UI durumu: kaydırma, animasyon).
- Ana iş parçacığında IO yok. Listelerde `key` ve `contentType`. Simge bitmap'leri `remember` ile tekrar dönüştürülmez.
- Yorumlar: önce İngilizce, sonra Türkçe, "neden"i anlatır. Her dosyanın başında 1–2 satır ne yaptığını söyleyen yorum.
- Birim test: `AppSearchProvider` puanlaması ve Türkçe normalleştirme için JUnit testi.

## Bitince
`docs/gorevler/01-iskelet-rapor.md` yaz: oluşturulan dosyaların listesi, bilinen eksikler, emin olmadığın API'ler (Claude derleyip düzeltecek). Kısa tut.

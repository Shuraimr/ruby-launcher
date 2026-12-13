# Görev 10: Widget'a basılı tutma, tutamaçla boyutlandırma, widget stilleri, son çalınan müzik (2026-12-14)

**Kurallar:**
- **Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls, find, grep, gradle dahil). Dosyaları yalnızca dosya araçlarınla oku ve yaz. Derleme, test ve ekran görüntülerini Claude çalıştırır.
- **Yeni kütüphane YOK.** `androidx.media` da yok; çerçevedeki `android.media.browse.MediaBrowser` ve `android.media.session.*` kullanılır. Yeni yazı tipi dosyası da eklenmez.
- **Yorumlar:** Önce İngilizce, sonra Türkçe; "neden"i anlatır.
- **Metinler:** `values` (en) ve `values-tr` dosyalarına.
- **Görsel dil:** RUBY token'ları (`RubyTheme.colors/corners/motion`). Neon, parlama, gradyan yok. Animasyonlar `RubyTheme.motion` üzerinden; animasyon kapalıysa geçişler anında.

**Onaylı tasarım:** `docs/tasarim/v8-widget-duzenleme-muzik.png` (G1–G4).

**Önce oku:**
- `docs/KARARLAR.md`
- `feature/home/ui/HomeScreen.kt`, `HomeMenus.kt`, `HomeDragState.kt`, `HomeDragOverlay.kt`
- `feature/home/vm/HomeViewModel.kt`
- `feature/home/widget/*` (özellikle `WidgetCard.kt`, `ClockWidget.kt`, `BatteryWidget.kt`, `MusicWidgets.kt`, `WidgetUiModels.kt`, `WidgetHosts.kt`)
- `core/model/HomeLayout.kt` (`WidgetKind`, `HomeItem.Widget`), `core/data/HomeRepository.kt`
- `core/platform/widget/MusicWidgetSource.kt`, `app/.../RubyNotificationListener.kt`
- `core/data/SettingsRepository.kt`, `BackupRepository.kt`
- `app/src/test/.../EkranGoruntusuTest.kt`

## G1. Widget'a basılı tut = widget düzenleme
Bugün widget'a uzun basınca açılan menü (`HomeMenus.kt` içindeki widget menüsü) kalkar; yerine widget'ın kendisi düzenleme durumuna geçer.

- **Görünüm:**
  - Widget yerinde kalır; etrafında 8 dp dışarıda bir çerçeve çıkar: köşe 30 dp, 2 dp `yazi` %85, zemin `yazi` %6.
  - Sağ alt köşede kalın yay biçimli tutamaç bulunur: 5 dp çizgi, yuvarlak uç. Dokunma hedefi en az 48 dp olur.
  - Çerçevenin sol üstünün hemen üstünde bir hap yer alır: zemin `yuzey2` %96, 1 dp `yazi` %18 çerçeve, köşe tam yuvarlak.
    - Hapın içinde sırasıyla: Kaldır (36 dp, `kritik` renkli Close simgesi), ince ayraç, Ayarla (36 dp Tune/Settings simgesi), boyut metni ("2×2", 13 sp `yazi` %75).
  - Diğer bütün ana ekran öğeleri, Ara hapı ve dock %30'a solar.
- **Giriş:** Hafif titreşim olur. Çerçeve ve hap `motion` yayıyla ölçek 0,96'dan 1'e ve solarak belirir.
- **Çıkış:** Dışarı dokunmak, geri tuşu ya da ana ekran tuşu kapatır.
- **Taşıma:** Uzun basıp parmağı kaldırmadan sürüklemek bugünkü gibi taşımayı başlatır (var olan `HomeDragState`); bu durumda düzenleme çerçevesi kapanır.
- **Kaldır:** Var olan widget kaldırma yolunu kullanır.
- **Kilit:** `layoutLocked` açıkken yalnızca Ayarla görünür; Kaldır ve tutamaç gizlenir.
- **Kapsam:** Bu durum yalnızca widget'lar için. Uygulama ve klasör uzun basma menüleri değişmez.

## G2. Tutamaçtan çek = boyutlandır
Var olan widget boyutlandırma altyapısını (`widgetResize`, `HomeDragState`, `HomeViewModel`) kullan; yeni bir mekanizma yazma, var olanı bu arayüze bağla.

- **Sürükleme sırasında:**
  - Tutamaçtan sürükleyince çerçeve parmağı canlı izler. Sol üst köşe sabit kalır.
  - Çerçevenin kapsadığı ızgara hücreleri kesik çizgiyle gösterilir: `vurgu` %55, 1,5 dp, zemin `vurgu` %10, köşe 18.
  - Çerçeve çizgisi `vurgu` olur.
  - Tutamacın yanında boyut etiketi çıkar: "4×2", zemin `vurgu`, yazı `vurguUstu`, 13 sp.
  - Boyut her değiştiğinde `haptics.tick()` çalışır.
  - Widget içeriği yeni boyuta canlı uyar ya da en azından ortalanır.
- **Bırakınca:**
  - Çerçeve en yakın geçerli boyuta yayla oturur.
  - Yer yoksa var olan yeniden yerleşim (reflow) kuralı uygulanır. Hiç sığmıyorsa son geçerli boyutta kalır.
  - Bırakınca düzenleme çerçevesi açık kalır; dışarı dokununca kapanır.
- **Sınırlar:** Her `WidgetKind` için en küçük ve en büyük boyut, var olan kurallardan gelir. Yoksa makul bir tablo yaz:
  - Saat: 2×1 – 4×2
  - Pil: 2×1 – 4×2
  - Müzik: 4×1 – 4×2
  - Diğerleri: var olan boyutları kalır

## G4. Ayarla = sade widget ayarları (alt sayfa)
- **Açılış:** Ayarla, `RubyBottomSheet` tabanlı bir alt sayfa açar.
  - Başlıkta widget'ın adı yazar.
  - Değişiklikler widget'a canlı uygulanır ve kalıcıdır (widget başına saklanır).
- **Model:** Widget başına ayarlar `HomeItem.Widget`'a eklenir. Önerim: `options: Map<String, String>` ya da widget türüne göre küçük data class'lar.
  - Ayarlar `HomeRepository` üzerinden kalıcı olur ve yedeğe (`BackupRepository`) girer.
  - Eski kayıtlarda alan yoksa varsayılanlar kullanılır.
- **Ayarlar (şimdilik az, karmaşıklaşmasın):**
  - **Saat:**
    - **Stil:** Çerez (bugünkü, varsayılan) / Dijital / Yazı. 3 önizleme kartı; kart 106×112, köşe 20, seçili kartta 2,5 dp `vurgu` çerçeve.
      - Dijital: büyük kalın rakamlarla saat ("7:00"), sağında gün sayısı ve altında gün ile ay adı.
      - Yazı: saat sözle yazılır ("Saat yedi", "Yediyi on geçiyor" gibi; Türkçede saati 5 dakikalık adımlarla söyle). Altında tam tarih yer alır.
      - Yazı tipi: sistem yazı tipinin Bold/Black ağırlığı.
    - **Tarihi göster:** Anahtar, varsayılan açık.
    - **24 saat:** Anahtar. Varsayılanı sistem ayarından gelir.
    - **Renk:** Segment: Vurgu / Yazı / Duvar kâğıdından. "Duvar kâğıdından" seçilirse görev 09'un çıkardığı en canlı renk kullanılır; yoksa vurgu.
  - **Pil:**
    - Stil: Kart (bugünkü) / Halka (dairesel ilerleme).
    - Yüzde göster: anahtar.
  - **Müzik:**
    - Stil: Büyük (4×2) / Kompakt (4×1). Bu seçim boyutu da değiştirir.
    - Kapak renginden zemin: anahtar.
  - **Diğer widget'lar:** Yalnızca başlık ve "Bu widget için ayar yok" satırı.

## G3. Müzik: son çalınan + hatalar
- **Son çalınanı göster:**
  - Etkin oturum yokken ya da oturumda parça yokken widget boşalmaz. Son parçanın başlığı, sanatçısı, kapağı (küçültülmüş, %75 opaklık), kaynak paketi ve son konumu gösterilir.
  - Bu bilgiler kalıcı saklanır (DataStore ya da `filesDir` içine küçük JPEG). Telefon yeniden başlasa da hatırlanır.
  - Başlığın altında "Son çalınan · <uygulama adı>" etiketi yer alır: 12 dp uygulama simgesi, 11 sp, zemin `yazi` %10.
  - İlerleme çubuğu gizlenir. Ortadaki düğme Oynat simgesi olur.
- **Oynat ya da karta dokunma (sırayla dene):**
  1. Kaynak paketin `MediaBrowserService`'ine bağlan: çerçevedeki `android.media.browse.MediaBrowser`, root hints'te `MediaBrowserService.BrowserRoot.EXTRA_RECENT = true`. Bağlanınca `MediaController(context, browser.sessionToken).transportControls.play()` çağır.
  2. Olmazsa paketin `ACTION_MEDIA_BUTTON` alıcısına `KEYCODE_MEDIA_PLAY` gönder: `Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(pkg)`, DOWN ve UP olayları `sendBroadcast` ile.
  3. O da olmazsa uygulamayı aç (`getLaunchIntentForPackage`). Oturum belirince `play()` gönder: en çok 5 saniye bekle, `OnActiveSessionsChangedListener` ile izle.
  - Bu mantığı saf bir sınıf ya da fonksiyonlara ayır ve birim testle (karar sırası).
- **Hata 1 (telefonda görüldü): Widget eski parçada takılı kalıyor.**
  - Sistemde "My Kind of Woman" (SimpMusic) çalarken widget hâlâ önceki parçayı ("Mrs Magic") gösteriyor; ilerleme çubuğu dolu.
  - Muhtemel nedenler:
    - Ana ekrandan çıkıp dönünce `WhileSubscribed` yeniden abone oluyor ama `MediaController.Callback` doğru controller'a bağlanmıyor.
    - `selectController` token karşılaştırması aynı oturumda yeni metadata'yı kaçırıyor.
    - `emitSnapshot` dış `scope`'ta çalıştığı için kapanmış bir kanala yazıyor.
  - Bul ve düzelt:
    - Abonelik her başladığında güncel oturumlar yeniden okunsun.
    - Ana ekran `ON_RESUME`'da `refresh()` çağrılsın.
    - `emitSnapshot` callbackFlow'un kendi kapsamında çalışsın.
    - Parça değişince ilerleme sıfırlansın.
- **Hata 2:** 4×2 müzik widget'ında 5 düğmelik kontrol satırı dar ekranda taşıyor: kalp düğmesi sağ kenarda kesiliyor. Satır her genişliğe sığmalı (ağırlıklı düzen, gerekirse daha küçük düğmeler).
- **Hata 3:** Pil widget'ında "Telefon · 36 dk" gibi üst satır kesiliyor ("Telefon · 3…"). Sığmıyorsa süreyi alt satıra al ya da kısalt ("Telefon"). Yüzde her zaman görünsün.

## G5. Sistem duvar kâğıdını RUBY ile eşitle (kullanıcı kararı)
HyperOS'ta kare tuşu sistemin kendi son uygulamalar ekranını açıyor; root olmadan bu ekran değiştirilemiyor. O ekranın arkasında sistem duvar kâğıdı göründüğü için RUBY'den çıkılmış gibi duruyor. Kullanıcı, sistem duvar kâğıdının RUBY'ninkiyle aynı olmasını istedi. Bu, eski "RUBY sistem duvar kâğıdını değiştirmez" kararının yerini alır; `docs/KARARLAR.md`'ye yaz.

- **Ayar:** Duvar kâğıdı ve stil sayfasına bir anahtar eklenir: "Sistem duvar kâğıdını da aynı yap". Alt satırda "Son uygulamalar ekranı RUBY gibi görünsün" yazar.
  - Yeni alan `syncSystemWallpaper`, varsayılanı **açık**. Settings, SettingsRepository ve BackupRepository'ye eklenir.
- **Ne zaman çalışır:** Anahtar açıkken duvar kâğıdı türü PHOTO ya da RUBY (kristal) ise ve duvar kâğıdı, görev 09'daki konum/yakınlaştırma ayarları ya da koyu/açık tema değişince.
  - Ekran boyutunda bir bitmap üretilir: fotoğrafta konum ve yakınlaştırma uygulanmış kırpım; kristalde o anki renklerle `RubyWallpaper` çizimi.
  - Bulanıklık, karartma ve doygunluk da uygulanır; görüntü RUBY'de ne görünüyorsa o olsun.
  - Üretilen bitmap `WallpaperManager.setBitmap(bmp, null, true, WallpaperManager.FLAG_SYSTEM)` ile yazılır. Kilit ekranına DOKUNULMAZ.
  - İş `Dispatchers.Default`/`IO` üzerinde yapılır. Art arda değişikliklerde 1 sn bekleyip yalnızca sonuncusu yazılır.
  - Aynı içerik tekrar yazılmasın: girdilerin özeti (hash) saklanır.
- **SYSTEM duvar kâğıdı türünde:** Hiçbir şey yazılmaz, çünkü zaten sistemin kendisi.
- **İzin:** `android.permission.SET_WALLPAPER` (normal izin, sorulmaz) manifeste eklenir.
- **Kapatınca:** Sistem duvar kâğıdı olduğu gibi kalır; eski hâline döndürmeye çalışma.
- **Döngü riski:** RUBY'nin kendi SYSTEM kaynağı (`WallpaperSource`) bu değişikliği "duvar kâğıdı değişti" diye algılayıp görev 09'un otomatik palet eşleyicisini tekrar tetiklememeli. RUBY'nin kendi yazdığı değişikliği tanı (hash ya da zaman damgası) ve yok say.

## Testler ve ekran görüntüleri
- **Birim testleri:**
  - Boyutlandırma sınırları ve hücreye yuvarlama (saf fonksiyon).
  - Müzik devam ettirme karar sırası.
  - Saatin sözle söylenişi: 07:00 → "Saat yedi", 07:10 → "Yediyi on geçiyor", 07:30 → "Yedi buçuk", 07:45 → "Sekize çeyrek var". Kuralı kendin kur; Türkçe doğru olsun.
  - Widget ayarlarının yedekten dönüşü.
- **Ekran görüntüleri** (`EkranGoruntusuTest.kt`; numaralandırmayı sürdür, 97'den başla):
  - 97: G1 düzenleme çerçevesi
  - 98: G2 boyutlandırma (4×2 hedef)
  - 99: G3 son çalınan müzik
  - 100: G4 saat ayarları
  - 101: Dijital saat 4×2 ana ekranda
  - 102: Yazı saat
  - 103: Halka pil
  - 104: Dar ekranda (360 dp) müzik ve pil widget'ı; taşma olmamalı

## Bitince
`docs/gorevler/10-rapor.md` dosyasına kısa bir rapor yaz:
- değişen dosyalar
- verdiğin kararlar
- emin olmadığın yerler
- Claude'un derleme sonrası bakması gereken noktalar

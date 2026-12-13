# RUBY Launcher — kararlar

<!-- Güncel tutulur: karar değişince eskisinin üstüne yazılır. Tarih ve gerekçe korunur. -->

## Temel (2026-12-12)

- **Yerel Android, Kotlin.** Tauri/WebView yok.
  **Neden:** launcher hep bellekte durur ve ana ekran tuşunda anında açılmalı. WebView 80–150 MB ekler ve bellek baskısında öldürülme ihtimalini artırır. Gereken API'ler (`LauncherApps`, `AppWidgetHost`, kısayollar, iş profili, Private Space, duvar kâğıdı renkleri) Kotlin tarafında. 120 Hz hareket ve animasyon Compose ile daha sağlam olur.
- **Sıfırdan yazılır, Lawnchair/Launcher3 fork'u alınmaz.**
  **Neden:** fork Quickstep'i (son uygulamalar, gezinme animasyonları) yine vermez, çünkü bu sistem imzası ya da root ister. Buna karşılık on binlerce satır eski Java/View kodu yükler. Compose ile sıfırdan yazmak daha modern ve kodu okuyarak öğrenmeye uygun.
- **Arayüz: Jetpack Compose + Material 3 Expressive.** Material You hissi ve dinamik renk var. RUBY token'ları rubyyard dilinden türetilir.
- **SDK: minSdk 31 (Android 12), targetSdk 36, compileSdk 37** (güncel AndroidX 37 ister).
  **Neden:** dinamik renk, SplashScreen ve modern widget API'si tabanda hazır olur. Hedef cihaz Android 16.
- **DI: Koin** (Hilt değil).
  **Neden:** kod üretmez (KSP yok). 7,7 GB RAM'li makinede derleme daha hafif kalır.
- **Durum yönetimi: UDF/MVI.** ViewModel + tek `UiState` + `StateFlow`.
- **Veri:** Room (uygulama meta verisi, klasörler, yerleşim, kullanım) + DataStore (ayarlar).
- **Gezinme:** Navigation 3, öngörülü geri ile.
- **Hız ölçülür:** Baseline Profiles + Macrobenchmark. Açılış ve çekmece kaydırması her büyük aşamada ölçülür.
- **Arama sağlayıcı arayüzüyle kurulur.** Uygulama, kişi, ayar ve web aramaları ayrı sağlayıcılardır. İleride rubychat/rubyyard ve eklentiler aynı arayüzle bağlanır.

## Bilgi mimarisi (2026-12-12)

- Aşağı kaydır = bildirim paneli.
- Arama çubuğu altta, dock'un altında.
- Çekmece: şimdilik A–Z kaba taslak. Kullanıma göre sonra değişecek, çok şey değişebilir.
- Özet/akış sayfası yok. Ana launcher oturduktan sonra aşama aşama eklenir (dosya gezgini, takvim…).

## Renk (2026-12-12)

- Varsayılan renk şeması **tela** (mavimsi yeşil). Ruby adına bakılmaz.
- Başka renk şemaları da olacak. Açık/koyu tema ve renk değiştirme baştan desteklenir.
- Figma'da `Renk` değişken koleksiyonu (Koyu / Açık modları): `zemin`, `yuzey-1..3`, `kenar`, `yazi`, `yazi-2`, `ton`, `ton-ustu`, `vurgu`, `vurgu-ustu`. Kodda aynı adlarla token olacak.
- Kullanıcı (2026-12-12): tasarım fazla eleştirilmeyecek, önce taban otursun ve hatalar test edilsin.

- Varsayılan duvar kâğıdı (2026-12-12): koyu zemin üzerinde düz renkli fasetli kristal (sağ altta büyük, sağ üstte küçük), hafif tela ışıma. Gradyan duvar kâğıdı kaldırıldı. Figma bileşen seti `9:691` (Tema=Koyu `9:689` / Açık `9:690`). Kodda SVG/VectorDrawable olarak gömülür.

## Dock (2026-12-13)

- **Güncel: Dock v5 = A "kapsız beşli" (kullanıcı, 2026-12-13; pano `243:3675`).** Kap yok, 5 etiketsiz 60 dp simge doğrudan duvar kâğıdında, kenarlardan 20 dp; Ara hapı üstünde. Eski 4'lü düzenler geçerli kalır, 5. yuva boş başlar. Aşağıdaki eski dock kararları (4'lü, B yüzey kabı) geçersiz.
- (eski) Dock 4 uygulama; seçenek panosu `193:2582`.

## Arama (2026-12-13, kullanıcı)

- Dock altındaki "Uygulama, kişi, ayar ara" çubuğu tamamen kalkar (kullanıcı: berbat). Dock panosundaki (`193:2582`) arama çubukları bu yüzden geçersiz; dock stili seçimi aramasız yapılacak.
- Yerine dock'un ÜSTÜNDE çok amaçlı arama: internet + dosyalar + uygulamalar (+ kişi, ayar, kısayol, hesap makinesi), sağlam ve animasyonlu. Ayarlar'da buna geniş yer ayrılır (kendi sayfası).
- Uygulama çekmecesinde arama yalnız uygulama arar, listeyi yerinde süzer; genel aramayı açmaz.
- Çekmecenin görünümü beğeniliyor ("kafası güzel"); sorun bulunabilirlik.
- Taslak pano `194:2792` (S0–S7), onay bekliyor.
- Hap kaba bulundu (2026-12-13): daha küçük olacak, dokununca büyüyecek. Yeni taslak `197:3028` (A1–A4): 40 dp "Ara" hapı → basılı 44 dp → genişleyen "Her yerde ara" → açık arama. S0/S1 (`194:2792`) bunun yerine geçer.
- Sayfa göstergesi niri/DMS çalışma alanı tarzı (kullanıcının görseli): kapsül içinde noktalar, etkin sayfa uzun hap; kaydırırken hap uzayıp yeni sayfaya akar. Taslak `197:3028` B1–B4.
- Gösterge ayrı satırda dikeyde çok yer kaplıyordu (2026-12-13, kullanıcı): arama hapının **içine** alındı. Tek 40 dp hap: solda "Ara", ince ayraç, sağda sayfa noktaları. Kaydırırken "Ara" ve ayraç içeri çekilir, hapın tamamı göstergeye döner; bırakınca "Ara" geri açılır. "Ara"ya dokunmak aramayı, noktalara dokunmak/yana kaydırmak sayfa seçimini açar.

## Kabul edilen sınırlar

- Son uygulamalar ekranı ve gezinme hareketi animasyonları (Quickstep) yapılamaz: üçüncü taraf launcher'lara kapalı.
- Çift dokunup kilitleme Erişilebilirlik Servisi ister. Dağıtım GitHub/F-Droid olduğu için sorun değil.

## Dağıtım ve ortam

- APK GitHub sürümlerinden dağıtılır, uygulama içi güncelleme rubychat'teki gibi çalışır. F-Droid ileride.
- **Her push = yeni sürüm (kullanıcı, 2026-12-13):** `.github/workflows/surum.yml` main'e her push'ta (yalnız belge değişikliği hariç) test eder, release APK'yı aynı debug anahtarıyla imzalar (secret `RUBY_KEYSTORE_B64`) ve `v<VERSION>.<çalıştırma no>` ön sürümü yayımlar. Büyük adımda `VERSION` dosyası (major.minor) elle artırılır. Klavye de aynı düzeni kullanır.
- Telefona yükleme yerel http sunucusundan indirerek yapılır. **`adb install`, `adb kill-server` ve `adb reconnect` yasak:** PC interneti telefonun USB paylaşımından geliyor.
- Derleme kullanıcının onayıyla başlar, `nice -n 19 ionice -c3` ile çalışır, aynı anda tek derleme olur. Gradle: `Xmx1536m`, `workers.max=2`.
- Geliştirme kabuğu `flake.nix` (JDK 21, Android SDK, Gradle). Eksik araç flake'e eklenir.

## Süreç

- Yeni ekran için önce Figma (bilgi mimarisi → tasarım), onay, sonra kod.
- İskeleti agy + Claude Opus yazar, sonrasını ve ara mimari danışmayı Gemini Neon yapar. Tasarım, brif ve son doğrulama Claude'da.
- Kod yorumları önce İngilizce, sonra Türkçe yazılır ve "neden"i anlatır. Arayüz metinleri Türkçe ve İngilizce (i18n).

## v0.3.0 kararları (2026-12-12, kullanıcı)

- Kapsam: rubychat hareket dili (menüler dokunulan noktadan büyür, alt sayfalar parmağa bağlı sürüklenir) + sürükle-bırak (uygulama ve widget) + klasörler. Başka uygulamaların widget'ları ve kısıtlı izin rehberi bu sürümden sonra, kullanıcıya yeniden sorulacak.
- Ana ekran artık çok sayfalı (eski "tek sayfa" kararının yerine). Varsayılan ilk açılış: sayfa 1 widget'lar + başparmak satırları, sayfa 2–3 Android uygulama kategorisine göre 2×2 kategori klasörleri (iOS Uygulama Arşivi gibi). Hepsi normal klasör; kullanıcı düzenler.
- Mevcut kurulumlar düzeni kendiliğinden değiştirmez: Ayarlar › Ana ekran › "Varsayılan düzene dön" (onaylı).
- Figma: pano `190:2028` (A sürükleme, B yer değiştirme, C klasör oluşturma, D klasör açık, E widget taşıma, F kategori sayfası, G hareket tablosu).

## Açık sorular

- ~~Paket adı~~ → `com.shurai.ruby` (2026-12-12)
- ~~Lisans~~ → GPL-3.0 (2026-12-12)
- RUBY marka/simge: rubyyard yakutundan mı türeyecek?

## Figma

- **Tek kaynak (2026-12-13, kullanıcı):** Dosya `Bf4YZWhL8XfzEUx6H5ErfY`, sayfa "30 · RUBY · tek kaynak (tüm ekranlar)" (`206:2`), kullanıcı onayladı (2026-12-13). Her UI değişikliği önce burada çizilir, onaydan sonra kodlanır; kodla Figma ayrışırsa ikisi eşitlenir, tek eksik ya da uyumsuzluk kalmaz. Aşağıdaki eski sayfa ve panolar (174:2, 193:2582, 194:2792, 197:3028, 200:3444) yalnız geçmiş.
  - B1 Simgeler (`ikon/<Ad>`, koddaki Material yolları), B2 Bileşenler (Simge set 207:29, Arama hapı 207:54, Dock 207:56, Ayar satırı 207:133, Üst çubuk 207:135, Segment 207:141, Çip 207:154, Kaydırıcı kartı 207:156, widget'lar, klasörler, Klavye 213:1166), değişkenler koleksiyonu 174:3 (Koyu 174:0 / Açık 174:1, koddaki RubyColors ile aynı).
  - Ekranlar `209:50`: E01–E08 ana ekran, E10–E13 çekmece, E14–E17 arama, E20–E27 ayarlar, alt satırda açık tema kopyaları (E01L…E24L).
- **Dock = A "kapsız beşli" (kullanıcı, 2026-12-13, B'nin yerine):** 5 etiketsiz 60 dp simge, kap yok.
- Arama yüzeyinde bölüm başlıkları cümle düzeninde (Ayarlar'daki grup başlıklarıyla aynı ses), BÜYÜK HARF değil.

- **Güncel tasarım (2026-12-12, onaylı):** rubychat dilinde baştan çizildi. Dosya `Bf4YZWhL8XfzEUx6H5ErfY`, sayfa "29 · RUBY başlatıcı (rubychat dili)" (`174:2`): bilgi mimarisi `178:894`, ana ekran `176:36`, çekmece `177:132`, arama `177:396`, simgeye uzun basma `177:596`, boş alana uzun basma `177:703`. Ana ekran tek sayfa; dock + arama tek yüzen panelde; dock etiketsiz. Aşağıdaki eski taslaklar geçersiz.

- Dosya: `0uLL0I6jKKZy6IdRjMD0bH`
- 01 · Bilgi mimarisi: düğüm `1:2` (2026-12-12, onay bekliyor)
- 02 · Telefon (sayfa `3:2`, kaba taslak, onay bekliyor): Ana ekran `5:5`, Çekmece `5:106`, Arama `5:252`, Klasör `7:167`, Kısayol menüsü `7:239`, Düzenleme kipi `7:310`, Açık tema kopyaları y=1000 (`8:393`, `8:426`, `8:474`), Bileşenler `3:3` (simge `3:88`, arama çubuğu `3:102`)

## Uygulama görünümü (2026-12-13)

- Kullanıcı: ızgaradaki uygulamaların "duruşu gelişebilir". Seçenek panosu `200:3444`: A derinlik (tema tonu + ışık/gölge, yuvarlak kare), B her uygulamanın kendi tonu (Material You tonal), C cam (bulanık yarı saydam daire). Etiket üçünde de 12 sp Medium + gölge.
- **Seçim (kullanıcı, 2026-12-13): A varsayılan.** Ayarlar › Duvar kâğıdı ve stil'de simge stili seçilebilir: A Derinlik, B Renkli (uygulamanın kendi tonu), C Cam, Sistem (Android temalı simgeleri, sistemin Material You renkleriyle), Orijinal (uygulamanın kendi simgesi). Eski "Temalı simgeler" anahtarı bunun içine girer.
- Simge köşesi kaydırıcıyla 0–%50 (50 = daire, 0 = keskin kare); A'nın varsayılanı %32. Damla şekli ayrı seçenek olarak kalır.
- Arayüzün genel köşe yuvarlaklığı da ayarlanabilir: %0–100 (0 = tamamen keskin köşe). Kartlar, paneller, haplar, düğmeler ölçeklenir; bildirim noktası, radyo düğmesi gibi gerçek daireler daire kalır.
- C'de gerçek arka plan bulanıklığı yeni kütüphane ister (Haze); şimdilik yarı saydam yüzey + parlak kenar, bulanıklık sonra.

## Ayarlar v3 (2026-12-13) — reddedildi

- Üç yeni yön (kategori kutuları, ifadeli liste, canlı stüdyo; pano silindi) reddedildi: "orijinali daha iyi". Ayarlar bugünkü yapısında kalır (`188:1750` dili).
- Yalnız simge kısmı alınır: stil kartları (her stilde gerçek simge önizlemesi) + köşe kaydırıcısı (Kare ↔ Daire, değer çipi). Mevcut "Simgeler" bölümüne girer (görev 06a zaten böyle).
- "Daha güzel yap" isteğinde neon, parlama, gradyan, renkli kategori daireleri yok; var olanı inceltmek.

## Sistem duvar kâğıdı eşitleme (2026-12-14, kullanıcı)

- **Güncel:** Duvar kâğıdı ve stil sayfasında "Sistem duvar kâğıdını da aynı yap" anahtarı varsayılan olarak **açık** gelir (`syncSystemWallpaper = true`). Açıkken ve RUBY duvar kâğıdı türü `RUBY` (kristal) ya da `PHOTO` iken, RUBY'de görünen görüntü (konum, yakınlaştırma, bulanıklık, karartma ve doygunluk uygulanmış hâli) `WallpaperManager.FLAG_SYSTEM` ile yalnızca ana ekran sistem duvar kâğıdına yazılır; kilit ekranına dokunulmaz.
  **Neden:** HyperOS'ta son uygulamalar ekranı root olmadan değiştirilemiyor ve arkasında sistem duvar kâğıdı göründüğü için RUBY'den çıkılmış hissi oluşuyordu. Bu karar eski "RUBY sistem duvar kâğıdını değiştirmez" kuralının yerini alır. Anahtar kapatıldığında ya da `SYSTEM` duvar kâğıdı seçiliyken sistem duvar kâğıdına yazılmaz.

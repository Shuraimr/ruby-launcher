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

## Kabul edilen sınırlar

- Son uygulamalar ekranı ve gezinme hareketi animasyonları (Quickstep) yapılamaz: üçüncü taraf launcher'lara kapalı.
- Çift dokunup kilitleme Erişilebilirlik Servisi ister. Dağıtım GitHub/F-Droid olduğu için sorun değil.

## Dağıtım ve ortam

- APK GitHub sürümlerinden dağıtılır, uygulama içi güncelleme rubychat'teki gibi çalışır. F-Droid ileride.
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

- **Güncel tasarım (2026-12-12, onaylı):** rubychat dilinde baştan çizildi. Dosya `Bf4YZWhL8XfzEUx6H5ErfY`, sayfa "29 · RUBY başlatıcı (rubychat dili)" (`174:2`): bilgi mimarisi `178:894`, ana ekran `176:36`, çekmece `177:132`, arama `177:396`, simgeye uzun basma `177:596`, boş alana uzun basma `177:703`. Ana ekran tek sayfa; dock + arama tek yüzen panelde; dock etiketsiz. Aşağıdaki eski taslaklar geçersiz.

- Dosya: `0uLL0I6jKKZy6IdRjMD0bH`
- 01 · Bilgi mimarisi: düğüm `1:2` (2026-12-12, onay bekliyor)
- 02 · Telefon (sayfa `3:2`, kaba taslak, onay bekliyor): Ana ekran `5:5`, Çekmece `5:106`, Arama `5:252`, Klasör `7:167`, Kısayol menüsü `7:239`, Düzenleme kipi `7:310`, Açık tema kopyaları y=1000 (`8:393`, `8:426`, `8:474`), Bileşenler `3:3` (simge `3:88`, arama çubuğu `3:102`)

# Görev 09 Raporu — Duvar Kâğıdı İnce Ayar, Duvar Kâğıdından Tema, Ek Paletler (2026-12-14)

Kabuk komutları kapalı olduğundan derleme, birim test ve Roborazzi ekran görüntüsü çalıştırmaları yapılmadı; tüm değişiklikler yalnızca dosya araçlarıyla uygulanıp statik olarak gözden geçirildi. Yeni kütüphane eklenmedi (`gradle/libs.versions.toml` değişmedi).

---

## 1. Değişen Dosyalar

### `core:model`
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/Settings.kt`
  - `ThemePalette` (`RUBY`, `EVERFOREST`, `CATPPUCCIN`, `GRUVBOX`, `NORD`, `ROSE_PINE`, `TOKYO_NIGHT`), `CatppuccinFlavor` (`FRAPPE`, `MACCHIATO`, `MOCHA`), `WallpaperScrollMode` (`FIXED`, `PARALLAX`, `PAGE`) ve `WallpaperAdjustments` (koyu temada +%35, üst sınır %80 etkin karartma hesabıyla) eklendi.
  - `Settings`'e palet, Catppuccin tadı, `autoPaletteFromWallpaper` (varsayılan `false`), son elle seçimi saklayan `manual*` alanları, çıkarılan baskın renkler (`extractedWallpaperColors`) ve duvar kâğıdı ince ayar alanları (`offsetX/Y`, `zoom`, `blur`, `dim`, `saturation`, `scrollMode`, `autoDimDark`) eklendi.

### `core:data`
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsRepository.kt`
  - Yeni DataStore anahtarları, sınır denetimleri (`coerceIn`), otomatik palet aç/kapa sırasında elle seçimi yedekleme ve geri yükleme (`setAutoPaletteFromWallpaper`), `ThemeMode`'u değiştirmeden otomatik eşleşme yazma (`applyAutoMatchedPalette`) ve toplu duvar kâğıdı ince ayar kaydı (`setWallpaperAdjustments`) eklendi.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/BackupRepository.kt`
  - Yeni palet ve duvar kâğıdı ince ayar alanları JSON yedekleme/geri yüklemeye eklendi; eski yedeklerde eksik alanlar varsayılanlara düşer.
- `core/data/src/test/kotlin/com/shurai/ruby/core/data/SettingsMigrationTest.kt`
  - Yeni alanların varsayılanları, bilinmeyen palet yedeği ve sınır kırpması (`coerceIn`) testleri eklendi.

### `core:platform`
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/WallpaperSource.kt`
  - Fotoğraf duvar kâğıdını bellek dostu 48×48 ARGB piksel dizisine örnekleyen `readPhotoSamplePixels` ve `SYSTEM` duvar kâğıdında `FIXED`/`PARALLAX`/`PAGE` kaydırmasını ileten `updateSystemWallpaperOffset` eklendi.

### `core:designsystem`
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyColors.kt`
  - Var olan RUBY şemaları (`Tela`, `Yakut`, `Gece`, `Lavanta`, `Kehribar`, `Dinamik`) korunarak 6 resmî MIT lisanslı paletin koyu ve açık sürümleri eklendi: Everforest (dark/light medium), Catppuccin (Mocha, Macchiato, Frappé + açıkta her zaman Latte), Gruvbox (dark/light), Nord (Polar Night / Snow Storm + Frost), Rosé Pine (main / Dawn), Tokyo Night (Night / Day).
  - Tüm `RubyColors` token'ları (`zemin`, `yuzey1..3`, `kenar`, `yazi`, `yazi2`, `vurgu`, `vurguUstu`, `ton` = %25 karışım, `tonUstu`, `uyari`, `kritik`, `durumTamam`, `durumBekliyor`) paletten türetildi; WCAG AA (≥ 4,5:1) için gereken yerlerde soluk metin ve açık vurgu tonları ayarlandı.
  - `paletteRubyColors` ve 300 ms geçiş için `lerpRubyColors` eklendi.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyTheme.kt`
  - `palette` ve `catppuccinFlavor` parametreleri eklendi. Palet/tema değişince tek bir `Animatable` + `lerpRubyColors` ile 300 ms animasyonlu geçiş yapılır; animasyon kapalıyken geçiş anındadır.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/WallpaperColorMatcher.kt` *(yeni)*
  - Kütüphanesiz saf Kotlin OKLab dönüşümü ve sabit tohumlu k-means++ (k=4, 8 yineleme) uygulaması.
  - Ortalama renk ↔ zemin (×0,4) + en canlı baskın renk ↔ vurgu (×0,6) OKLab uzaklığıyla bütün paletlerin koyu/açık sürümleri ve RUBY sabit şemaları (`DINAMIK` hariç) arasından en yakın adayı seçer.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/wallpaper/WallpaperEffects.kt` *(yeni)*, `RubyWallpaper.kt`, `PhotoWallpaper.kt`
  - Yakınlaştırma (1,0–3,0), normalleştirilmiş konum (`-1..1`), kaydırma kipi (`FIXED`, `PARALLAX` %15, `PAGE` sayfa adımı), bulanıklık (`0..100`, API 31+ `RenderEffect.createBlurEffect` en çok 40 dp, altında küçültüp büyütme), doygunluk (`0..200`, `ColorMatrix.setToSaturation`) ve karartma (`0..80`, koyuda +%35) hem `RubyWallpaper` hem `PhotoWallpaper`'a eklendi.
- `core/designsystem/src/test/kotlin/com/shurai/ruby/core/designsystem/theme/WallpaperColorMatcherTest.kt` *(yeni)*
  - Piksel dizileriyle yeşil-gri → Everforest, mor-koyu → Catppuccin Mocha/Tokyo Night, turuncu-kahve → Gruvbox, koyu teal → RUBY Tela ve sabit tohum determinizm testleri.
- `core/designsystem/src/test/kotlin/com/shurai/ruby/core/designsystem/theme/PaletteContrastTest.kt` *(yeni)*
  - Tüm paletler, sürümler, Catppuccin tatları ve RUBY şemaları için WCAG AA (≥ 4,5:1) kontrast testi.

### `feature:settings` & `feature:home` & `app`
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/WallpaperAdjustScreen.kt` *(yeni)*
  - W1 ekranı: 300 dp telefon oranlı kesik `vurgu` çerçeveli etkileşimli önizleme (tek parmak sürükleme, iki parmak yakınlaştırma, `"Sürükle · yakınlaştır"` ipucu), Bulanıklık/Karartma/Doygunluk kaydırıcı kartları, Sabit/Paralaks/Sayfa segmenti, `"Koyu temada otomatik karart"` anahtarı, altta `Sıfırla` ve `Uygula` düğmeleri; geri tuşu değişiklikleri atar. `SYSTEM` duvar kâğıdında yalnız karartma ve kaydırma etkin.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/WallpaperStyleScreen.kt` & `SettingsComponents.kt` & `SettingsScreen.kt`
  - Seçili duvar kâğıdı kartına tekrar dokununca W1 açılır (fotoğraf kutusunda küçük galeri rozetine dokunmak yeni fotoğraf seçer).
  - W2 üst: `"Duvar kâğıdından"` bölümü, `"Duvar kâğıdına uyan temayı seç"` anahtarı, `"En yakın: <ad>"` alt satırı ve `"Çıkarılan renkler"` 4×22 dp renk noktası satırı.
  - RUBY dışı palet seçiliyken renk şeridi soluklaşır (`%38` saydamlık) ve altında `"Palet seçiliyken kullanılmaz"` yazar.
  - Renk grubunun altında 2 sütunlu, 96 dp yükseklikte, köşesi 20 dp `"Temalar"` ızgarası (taban zemini, üstte 3 nokta + vurgu hapı, alt yüzey şeridi + ad, seçilide 2,5 dp `vurgu` çerçeve ve Check simgesi); Catppuccin seçiliyken altında `"Catppuccin tadı"` (`Frappé` / `Macchiato` / `Mocha`) segmenti çıkar.
  - Ana ayarlar kartı (`AppearanceHeroCard`) harici palet seçiliyken palet adını ve duvar kâğıdı ince ayarlarını gösterir.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/vm/WallpaperStyleViewModel.kt`
  - Palet, Catppuccin tadı, otomatik tema aç/kapa ve ince ayar kayıt olayları eklendi; renk eşlemesi `Dispatchers.Default` üzerinde çalışır.
- `feature/settings/src/main/res/values/strings.xml` ve `values-tr/strings.xml`
  - Tüm yeni İngilizce ve Türkçe arayüz metinleri eklendi.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt`
  - `onPagerPageState(progress, currentPage, pageCount)` geri çağrısı eklendi.
- `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt`
  - `RubyRoute.WallpaperAdjust` rotası, `RubyTheme`'e `palette`/`catppuccinFlavor` bağlantısı, ana ekran duvar kâğıdında ince ayar + sayfa kaydırma uygulaması ve duvar kâğıdı değişiminde arka planda (`Dispatchers.Default`) otomatik palet eşleyici eklendi.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`
  - `duvarKagidiVePaletlerV7()` testiyle 5 yeni ekran görüntüsü eklendi: `92-duvar-kagidi-ayarlari.png`, `93-duvar-kagidi-temalar.png`, `94-ana-ekran-everforest.png`, `95-ana-ekran-catppuccin-latte.png`, `96-cekmece-gruvbox.png`.

---

## 2. Verdiğim Kararlar

1. **K-means++ sabit tohumlu başlangıç (`WallpaperColorMatcher`):** Rastgele 4 piksel seçmek yerine sabit tohumlu (`0x52554259L`) k-means++ başlangıcı kullanıldı. Böylece duvar kâğıdının küçük bir kısmını kaplayan canlı vurgu renkleri bile 8 yinelemede tutarlı biçimde ayrı küme olarak yakalanıyor ve sonuçlar tamamen deterministik kalıyor.
2. **İzin istemeden `SYSTEM` duvar kâğıdı renk eşlemesi:** Sistem duvar kâğıdı bitmap'ini okumak depolama izni gerektirdiğinden, var olan `WallpaperSource.colors` (`WallpaperManager.getWallpaperColors`) renklerinden 48×48 örnek dizi üretilip aynı `WallpaperColorMatcher` hattından geçirildi.
3. **1× yakınlaştırmada sürükleme ve boş kenar koruması (`WallpaperEffects`):** Kullanıcı yakınlaştırmadan (`zoom = 1f`) konum kaydırdığında boş siyah kenar görünmemesi için `offset` oranında küçük bir ek ölçek rezervi (`max(|offsetX|, |offsetY|) * 0.25f`) ve `translationX/Y` sıkıştırması uygulandı; `zoom = 1f, offset = 0` durumunda ek ölçek sıfırdır.
4. **Tek `Animatable` ile 300 ms palet geçişi (`RubyTheme`):** 15 ayrı `animateColorAsState` yerine tek bir `Animatable` + `lerpRubyColors` kullanıldı; tüm token'lar eşzamanlı geçer ve animasyon kapalıyken sıfır maliyetle anında uygulanır.
5. **Açık Nord ve Tokyo Night Day kontrast uyarlaması:** Nord açık modda resmî `nord8` (`#88C0D0`) açık zemin ve `vurguUstu` için AA altında kaldığından daha koyu Frost (`#3F6C94` + beyaz `vurguUstu`), Tokyo Night Day'de ise `yazi` için derin çivit (`#343B58`) ve `vurgu` için resmî `#3760BF` seçilerek tüm paletlerde WCAG AA ≥ 4,5:1 güvenceye alındı.
6. **Fotoğraf kutusunda çift eylem (`WallpaperStyleScreen`):** Fotoğraf duvar kâğıdı seçiliyken kutunun kendisine dokunmak W1 Duvar kâğıdı ayarlarını açar, ortadaki 32 dp galeri rozetine dokunmak ise yeni fotoğraf seçiciyi açar.

---

## 3. Emin Olmadığım Yerler

1. **Derleme ve testler çalıştırılmadı:** Kabuk komutları kapalı olduğundan `./gradlew :core:designsystem:testDebugUnitTest :core:data:testDebugUnitTest :app:recordRoborazziDebug` çalıştırılmadı; tüm importlar, kaynak adları ve kontrast hesapları statik olarak doğrulandı.
2. **Ekran görüntüsü `93` kaydırma konumu (`scrollState = ScrollState(initial = 2060)`):** `WallpaperStyleContent` üstündeki telefon önizlemesi ve duvar kâğıdı satırının toplam yüksekliği ~696 dp (`xxhdpi`'de ~2088 px) olarak hesaplandı; Roborazzi çıktısında `"Duvar kâğıdından"` başlığı ile `"Temalar"` ızgarasının tamamının tek ekrana oturup oturmadığı gözle kontrol edilmeli. Ayrıca eski `66-ayarlar-simge-stili.png` testindeki `initial = 2600` kaydırması yeni bölümler üstüne eklendiği için artık simgeler yerine daha yukarıya denk gelebilir.
3. **Koyu temada varsayılan `wallpaperAutoDimDark = true` etkisi:** Görev gereği `wallpaperAutoDimDark` varsayılan olarak açık ve koyu temada karartmaya +%35 ekliyor. `RubyWallpaper` üzerinde koyu temada varsayılan görünümü belirgin biçimde koyulaştıracağı için, bunun yalnızca fotoğraf/sistem duvar kâğıdında mı yoksa RUBY kristalde de mi istendiği cihazda gözle kontrol edilmeli (`EkranGoruntusuTest` içindeki eski testler `WallpaperAdjustments.NONE` varsayılanıyla etkilenmez, aynen korunur).
4. **W1 önizlemesinde dikey kaydırma vs. sürükleme etkileşimi:** `WallpaperAdjustPreviewFrame` içindeki `detectTransformGestures` dokunmayı tükettiği için çerçeve içinde sürükleme/yakınlaştırma, dışında sayfa kaydırma beklenir; gerçek cihazda 1 parmak sürükleme ve 2 parmak yakınlaştırma hissiyatı doğrulanmalı.

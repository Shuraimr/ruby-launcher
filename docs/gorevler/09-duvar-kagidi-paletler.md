# Görev 09: Duvar kâğıdı ince ayar, duvar kâğıdından tema, ek paletler (2026-12-14)

**Kurallar:**
- **Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls, find, grep, gradle dahil). Dosyaları yalnızca dosya araçlarınla oku ve yaz.
- **Yeni kütüphane YOK.** `androidx.palette` de dahil. Renk çıkarmayı kendin yaz.
- **Yorumlar:** Önce İngilizce, sonra Türkçe; "neden"i anlatır.
- **Metinler:** `values` (en) ve `values-tr` dosyalarına.

**Onaylı tasarım:** `docs/tasarim/v7-duvar-kagidi-tema.png` (W1–W3).

**Önce oku:**
- `docs/KARARLAR.md`
- `core/model/Settings.kt` (`ColorSchemeId`, `WallpaperKind`, `ThemeMode`)
- `core/data/SettingsRepository.kt`, `BackupRepository.kt`
- `core/designsystem/theme/RubyColors.kt`, `RubyTheme.kt`
- `core/designsystem/wallpaper/*`
- `core/platform/WallpaperSource.kt`
- `feature/settings/ui/WallpaperStyleScreen.kt`, `SettingsComponents.kt`
- `feature/settings/vm/WallpaperStyleViewModel.kt`
- `app/.../RubyRoot.kt`
- `app/src/test/.../EkranGoruntusuTest.kt`

## Kullanıcı kararı (değişmez)
- RUBY'nin kendi renkleri ve var olan `ColorSchemeId` seçenekleri (Tela, Yakut, Gece, Lavanta, Kehribar, Dinamik) AYNEN kalır.
- Varsayılan RUBY'dir. Yeni paletler yalnızca ek seçenektir.
- "Duvar kâğıdına uyan temayı seç" varsayılan olarak KAPALI.

## 1. Paletler (W2)
- **Model:** `Settings`'e `themePalette: ThemePalette = RUBY` ve `catppuccinFlavor: CatppuccinFlavor = MOCHA` eklenir.
  - `ThemePalette`: RUBY, EVERFOREST, CATPPUCCIN, GRUVBOX, NORD, ROSE_PINE, TOKYO_NIGHT.
  - `CatppuccinFlavor`: FRAPPE, MACCHIATO, MOCHA.
- **RUBY seçiliyken:** Bugünkü davranış hiç değişmez (`ColorSchemeId` + `ThemeMode`).
- **Diğer paletler:** `RubyColors`'ın BÜTÜN alanları paletten türetilir: zemin, yuzey1–3, kenar, kenar-ince, yazi, yazi2, vurgu, vurguUstu, ton, tonUstu, uyari, kritik ve diğerleri.
  - Hem koyu hem açık sürüm vardır; `ThemeMode` (Sistem/Koyu/Açık) seçer.
  - Bu durumda `ColorSchemeId` göz ardı edilir. Arayüzde renk şeridi soluk görünür ve altında "Palet seçiliyken kullanılmaz" notu yer alır.
- **Resmî renkleri kullan** (MIT lisanslı paletler; kaynağı yorum olarak yaz):

  | Palet | Koyu sürüm | Açık sürüm |
  |---|---|---|
  | Everforest | dark medium (bg0 #2D353B, bg1 #343F44, bg2 #3D484D, fg #D3C6AA, green #A7C080, aqua #83C092, red #E67E80, yellow #DBBC7F) | light medium (bg0 #FDF6E3, fg #5C6A72, green #8DA101 …) |
  | Catppuccin | Mocha / Macchiato / Frappé resmî değerleri | Latte (açık modda her zaman Latte) |
  | Gruvbox | dark (#282828, #3C3836, #504945, fg #EBDBB2, yellow #FABD2F, aqua #8EC07C, red #FB4934) | light (#FBF1C7 …) |
  | Nord | Polar Night | Snow Storm, Frost vurgu |
  | Rosé Pine | main | Dawn |
  | Tokyo Night | Night | Day |

- **Eşleme kuralı:**
  - zemin = en koyu taban
  - yuzey1/2/3 = sıradaki yüzeyler
  - yazi = ana metin; yazi2 = soluk metin
  - vurgu = paletin imza rengi (Everforest green, Catppuccin mauve, Gruvbox yellow, Nord frost #88C0D0, Rosé Pine rose, Tokyo blue)
  - ton = vurgunun zemine %25 karışımı; tonUstu = vurgunun açık tonu
  - kenar = yuzey3'ten bir kademe açık
  - Kontrast WCAG AA (metin ≥ 4,5:1). Gerekirse yazi2'yi ayarla.
- **Arayüz (Duvar kâğıdı ve stil sayfası):**
  - Renk grubunun altına "Temalar" ızgarası gelir. 2 sütun, kart 96 dp, köşe 20.
    - Kart zemini paletin tabanıdır; alt şeritte yüzey rengi ve paletin adı yer alır.
    - Üstte 3 renk noktası ve vurgu hapı bulunur.
    - Seçili kart 2,5 dp `vurgu` çerçeve ve Check simgesi taşır.
  - Catppuccin seçiliyse altında "Catppuccin tadı" segmenti çıkar: Frappé / Macchiato / Mocha. Bu seçim koyu modu etkiler; açık mod her zaman Latte'dir.
- **Geçiş:** Palet değişince renkler 300 ms'de animasyonla geçer (`animateColorAsState` ya da RubyColors lerp). Animasyon kapalıysa geçiş anında olur.

## 2. Duvar kâğıdından otomatik tema (W2 üst)
- **Anahtar:** "Duvar kâğıdına uyan temayı seç" (`autoPaletteFromWallpaper`, varsayılan false). Alt satırda "En yakın: <ad>" yazar.
- **Renk çıkarma** (yeni `core/designsystem/theme/WallpaperColorMatcher.kt`, saf Kotlin, birim testli):
  - Duvar kâğıdı bitmap'i 48×48'e küçültülür.
  - Pikseller OKLab'a çevrilir.
  - k-means (k=4, 8 yineleme, sabit tohum) uygulanır; ortalama renk ve 4 baskın renk bulunur.
- **Eşleme:**
  - Her aday için skor = (duvar kâğıdının ortalama rengi ile adayın zemini arasındaki OKLab uzaklığı × 0,4) + (en canlı baskın renk ile adayın vurgusu arasındaki uzaklık × 0,6).
  - Adaylar: bütün paletlerin koyu ve açık sürümleri ile RUBY'nin `ColorSchemeId` seçenekleri (Dinamik hariç).
  - En düşük skor seçilir.
  - Seçilen sürüm açık ya da koyuysa `ThemeMode` DEĞİŞMEZ. Yalnızca palet veya şema değişir, açık/koyu kullanıcının ayarında kalır.
- **Ne zaman çalışır:** Anahtar açılınca ve duvar kâğıdı değişince. Arka planda (`Dispatchers.Default`) çalışır, sonuç Settings'e yazılır.
- **Arayüz:** Anahtarın altında "Çıkarılan renkler" satırında 4 renk noktası (22 dp) gösterilir.
- **Kapatınca:** Anahtar kapatılınca kullanıcının son elle seçtiği palete ve şemaya dönülür. Bunlar ayrı alanlarda saklanır.

## 3. Duvar kâğıdı ayarları sayfası (W1)
- **Giriş:** Duvar kâğıdı ve stil sayfasında seçili duvar kâğıdı kartına dokununca açılır. Yeni rota.
  - Hem PHOTO hem RUBY (kristal) duvar kâğıdında çalışır. SYSTEM duvar kâğıdında yalnızca karartma ve kaydırma kullanılabilir.
- **Önizleme:**
  - Telefon oranında, 300 dp yüksekliğinde, köşesi 24 olan bir çerçeve.
  - Tek parmakla sürükleme konumu (`offsetX`, `offsetY`: normalleştirilmiş, -1..1) değiştirir. İki parmak yakınlaştırır (`zoom` 1,0–3,0).
  - Kesik çizgili `vurgu` çerçeve ve "Sürükle · yakınlaştır" ipucu vardır.
  - Ayarlar canlı uygulanır.
- **Görünüm (kaydırıcı kartları):**
  - Bulanıklık 0–100 (API 31+ `RenderEffect.createBlurEffect`, en çok 40 dp; altında küçültüp büyütme yöntemi)
  - Karartma 0–80
  - Doygunluk 0–200 (`ColorMatrix.setToSaturation`)
- **Kaydırma:** Segment: Sabit / Paralaks (sayfa kaydırınca duvar kâğıdı içerik hızının %15'iyle kayar) / Sayfa (her sayfada bir adım). Varsayılan Paralaks.
- **Anahtar:** "Koyu temada otomatik karart" (koyu temada karartmaya +%35, üst sınır 80). Varsayılan açık.
- **Düğmeler:** Altta "Sıfırla" (varsayılanlar) ve "Uygula" (kaydeder ve geri döner). Geri tuşu değişiklikleri atar.
- **Uygulama:** Bütün ayarlar ana ekran duvar kâğıdı çiziminde (`PhotoWallpaper` ve RUBY kristal) uygulanır.
- **Kalıcılık:** Yeni alanlar `Settings` + `SettingsRepository` + `BackupRepository`'ye eklenir. Taşıma: alan yoksa varsayılan kullanılır.

## Testler
- `WallpaperColorMatcherTest`:
  - Yeşil-gri görsel → Everforest.
  - Mor-koyu görsel → Catppuccin Mocha ya da Tokyo Night.
  - Turuncu-kahve görsel → Gruvbox.
  - Teal koyu görsel → RUBY Tela.
  - Sentetik bitmap yerine piksel dizisi kullan.
- Palet kontrast testi: her palet ve sürüm için yazi/zemin oranı ≥ 4,5.
- Ekran görüntüleri:
  - 92: W1
  - 93: W2, temalar
  - 94: Everforest koyu ana ekran
  - 95: Catppuccin Latte açık ana ekran
  - 96: Gruvbox çekmece

## Bitince
`docs/gorevler/09-rapor.md` dosyasına kısa bir rapor yaz:
- değişen dosyalar
- verdiğin kararlar
- emin olmadığın yerler

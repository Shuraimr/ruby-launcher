# Görev 12: Arayüz stili sayfası: saydamlık, bulanıklık, katmanlar, kenar, gölge, köşe gücü, renk (2026-12-14)

**Kurallar:**
- **Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls, find, grep, gradle dahil). Dosyaları yalnızca dosya araçlarınla oku ve yaz. Derleme, test ve ekran görüntülerini Claude çalıştırır.
- **Yeni kütüphane YOK.** Haze da yok. Bulanıklığı aşağıdaki "statik arka plan" yöntemiyle kendin yaz.
- **Yorumlar:** Önce İngilizce, sonra Türkçe; "neden"i anlatır.
- **Metinler:** `values` (en) ve `values-tr` dosyalarına.
- **Görsel dil:**
  - Neon, parlama ve gradyan yok.
  - Bütün yeni değerler `RubyTheme` üzerinden token olarak dağıtılır; bileşenlere sabit sayı gömülmez.
  - Animasyon kapalıyken geçişler anında olur.

**Onaylı tasarım:** `docs/tasarim/v10-arayuz-stili.png` (I1–I4).

**Önce oku:**
- `docs/KARARLAR.md`
- `docs/gorevler/09-rapor.md`, `10-rapor.md`, `11-rapor.md` (duvar kâğıdı efektleri, widget'lar, köşeler grubu)
- `core/designsystem/theme/*`: `RubyTheme.kt`, `RubyColors.kt`, `RubyCorners.kt`, `RubyMotion.kt`
- `core/designsystem/wallpaper/*`: `WallpaperEffects.kt`, `WallpaperBitmapRenderer.kt`, `PhotoWallpaper.kt`, `RubyWallpaper.kt`
- `core/designsystem/component/*`: menü, alt sayfa, kart ve `RubyBottomSheet`
- `core/model/Settings.kt`, `core/data/SettingsRepository.kt`, `BackupRepository.kt`
- `feature/settings/ui/*`: `SettingsScreen.kt`, `WallpaperStyleScreen.kt`, `SettingsComponents.kt` ve hareket/animasyon ayarının bulunduğu yer
- `feature/home/ui/HomeScreen.kt`, `HomeMenus.kt`, `HomeFloatingPanel.kt`, `widget/WidgetCard.kt`
- `app/.../RubyRoot.kt`
- `app/src/test/.../EkranGoruntusuTest.kt`

## Kullanıcı kararı
- Kullanıcı, DankMaterialShell'in (DMS) "Arayüz stili" ayarlarını örnek gösterdi; zevk olarak buna çok yakın.
- Hem şık hem optimize olmalı.
- Varsayılan değerlerle bugünkü görünüm neredeyse aynı kalır. Yeni ayarlar ek seçenektir; kimse güncelledi diye farklı bir arayüzle karşılaşmaz.

## Yeni ayarlar (Settings + SettingsRepository + BackupRepository; alan yoksa varsayılan)

| Alan | Tür / aralık | Varsayılan | Etkisi |
|---|---|---|---|
| `uiStyle` | EXPRESSIVE / CLASSIC | EXPRESSIVE | Expressive: yaylı hareket ve M3 Expressive biçimler (bugünkü). Classic: daha düz eğriler, yay yerine standart easing, biraz daha küçük köşeler. |
| `density` | SPACIOUS / COMFORTABLE / COMPACT | COMFORTABLE | Ayar satırları, menü satırları, alt sayfa ve kart iç boşlukları: ×1,2 / ×1,0 / ×0,85. Dokunma hedefi asla 44 dp altına inmez. |
| `surfaceOpacity` | 0–100 | bugünkü değere eşit | Ayarlar, çekmece ve arama gibi tam ekran yüzeylerin zemin opaklığı. |
| `foregroundLayersEnabled` | açık/kapalı | açık | Kapalıysa widget, menü ve dock yüzeyleri bugünkü opaklıkta kalır. |
| `foregroundOpacity` | 0–100 | bugünkü değere eşit | Widget, menü ve dock yüzeyleri. |
| `layerOutline` | açık/kapalı | kapalı | Kart, hap ve widget'lara 1 dp `yazi` %10 ince kenar. |
| `borderEnabled`, `borderColor`, `borderWidth` | açık/kapalı; KENAR / VURGU / YAZI; 0,5–3 dp | açık, KENAR, 1 dp | Açılır menü ve alt sayfaların çevresi. |
| `backgroundBlurEnabled`, `backgroundBlur` | açık/kapalı; 0–100 | açık, 40 | Aşağıdaki "statik arka plan bulanıklığı". |
| `shadowEnabled`, `shadowStrength` | açık/kapalı; 0–100 | açık, 50 | Widget, menü ve dock gölgesi. 50 = bugünkü. |
| `cornerStyle` | MATERIAL / FIXED | MATERIAL | FIXED: her yüzeyde aynı köşe yarıçapı. MATERIAL: bileşene göre M3 biçim ölçeği (bugünkü). |
| `cornerStrength` | 0–100 | 50 | 50 = bugünkü Material biçimleri; azaldıkça keskin, arttıkça yuvarlak. Var olan `uiCornerPercent` bununla birleşir: taşı ve tek alan yap, eski değeri karşılığına çevir. |
| `buttonColor` | PRIMARY / SECONDARY / TERTIARY / NEUTRAL | PRIMARY | Dolu düğmelerin rengi: vurgu, ton, üçüncül ton ya da nötr yüzey. |
| `containerSaturation` | 0–200 | 100 | Tonlu kart ve rozetlerin renk doygunluğu (ton/tonUstu türetilirken). |
| `menuOpacity`, `sheetOpacity` | 0–100 | bugünkü | Menü ve alt sayfa zemini. |
| `scrimEnabled`, `scrimAmount` | açık/kapalı; 0–80 | açık, bugünkü | Menü ya da alt sayfa açıkken ana ekranı karartma. |

- **Uygulama simgesi köşeleri:** Görev 11'deki `iconCornerPercent` kaydırıcısı bu sayfadaki Köşeler grubuna taşınır.
- **Animasyon hızı:** Var olan ayar bu sayfadaki Hareket grubuna taşınır. Eski yerinden kaldır; tekrar etmesin.
- **Duvar kâğıdı ve stil sayfası:** Köşe ayarları oradan kalkar. Yerine "Arayüz stili ›" satırı gelir.

## Statik arka plan bulanıklığı (performansın kalbi)
Bulanıklık her karede yeniden hesaplanmaz. RUBY duvar kâğıdını kendisi çizdiği için şu yöntem kullanılır:

1. **Bulanık kopya:** Duvar kâğıdı, efektleri ya da tema değişince arka planda (`Dispatchers.Default`) bir kez küçültülmüş (ekranın 1/4'ü) ve bulanıklaştırılmış bir kopya üretilir.
   - Var olan `downscaleBlurBitmap` mantığı kullanılır; bulanıklık değeri `backgroundBlur`'dan gelir.
   - Kopya, duvar kâğıdının o an ekranda göründüğü hâliyle üretilir: konum, yakınlaştırma, karartma ve doygunluk uygulanmış olur.
   - Kopya bir `CompositionLocal` ile (`LocalBackdrop`) dağıtılır.
2. **Yüzeyin arkası:** Bulanıklık açıksa her ön katman yüzeyi (widget kartları, dock, Ara hapı, menüler, klasör kartı, alt sayfalar) zeminini şöyle çizer:
   - `Modifier.backdrop()` gibi tek bir yardımcı, yüzeyin ekrandaki konumunu (`onGloballyPositioned` / `boundsInRoot`) bulur.
   - Bulanık kopyanın o bölgeye düşen kısmı, şekle kırpılarak ölçeklenmiş hâlde çizilir.
   - Üstüne yüzey rengi `foregroundOpacity` ile biner.
3. **Paralaks/sayfa kaydırma:** Duvar kâğıdı kayıyorsa aynı kaydırma bulanık kopyaya da uygulanır, böylece arka plan yüzeyin arkasında doğru yerde kalır.
4. **Bulanıklık kullanılmayan durumlar:** Pil tasarrufu açıkken (`PowerManager.isPowerSaveMode`), bulanıklık kapalıyken ya da SYSTEM duvar kâğıdında (bitmap'e erişim yoksa), yüzey düz yarı saydam çizilir.
5. **Bellek:** Tek bitmap (ARGB_8888, 1/4 boyut) yeterli; eskisi `recycle` edilir.

Bu, Haze gibi gerçek zamanlı bulanıklık değildir. Yüzeyin arkasında başka içerik varsa (ör. widget üstündeki menü), alttaki içerik değil duvar kâğıdı bulanık görünür. Ana ekran için doğru ve ucuzdur. Bunu yorumda açıkça yaz.

## Sayfa (I1–I3)
- **Giriş:** Ayarlar ana sayfasında "Duvar kâğıdı ve stil"in hemen altına "Arayüz stili" satırı eklenir. Yeni rota `RubyRoute.UiStyle`.
- **Canlı önizleme:** Sayfanın en üstünde 150 dp yüksekliğinde, köşesi 24 dp olan bir kart.
  - Gerçek duvar kâğıdının küçültülmüş kopyası üstünde, gerçek bileşenlerle çizilmiş bir menü ve bir widget gösterilir. Sahte görsel değil.
  - Her ayar değişikliğinde anında güncellenir.
  - Önizleme sayfayla birlikte kayar; yapışkan değildir.
- **Gruplar:**
  - Görünüm
  - Yüzeyler
  - Kenarlık ve bulanıklık ve gölge
  - Köşeler
  - Renkler
  - Menüler ve alt sayfalar
  - Hareket
- **Kart dili:**
  - Kart köşesi 24 dp, satırlar arası 2 dp zemin ayraç.
  - Segmentli seçicide seçili olan `vurgu` zemin ve ✓ taşır.
  - Kaydırıcı: solda − ve sağda + düğmesi (her biri 44 dp hedef, 5'er adım); ortada kalın dolu iz ve dikey tutamaç.
  - Varsayılandan farklıysa izin sağ ucunda ↺ çıkar ve varsayılana döndürür.
  - Bunlar ortak bileşen olarak `SettingsComponents.kt`'ye eklenir ve başka sayfalarda da kullanılabilir.
- **Gölge satırı:** "›" ile basit bir alt sayfa açar: yoğunluk kaydırıcısı ve ışık yönü (Üst / Üst-sol). Şimdilik yalnızca bu ikisi.
- **Sayfanın altında:** "Varsayılanlara dön" düğmesi.

## Token dağıtımı
- **`RubyTheme`'e yeni bir `RubySurfaces` nesnesi eklenir:** opaklıklar, kenar, gölge, bulanıklık açık/kapalı, yoğunluk çarpanı ve düğme rengi rolü.
  - `RubyCorners`, `cornerStyle` + `cornerStrength` ile hesaplanır.
  - `RubyMotion`, `uiStyle` ile (yay ya da easing) hesaplanır.
- **Ortak yüzey bileşeni:** Bütün ilgili bileşenler sabit `alpha` yerine bu token'ları kullanır: widget kartı, dock, hap, menü, alt sayfa, klasör kartı, ayar kartı, çekmece ve arama zemini.
  - Tek bir `RubySurface(...)` bileşeni yaz: zemin + backdrop + kenar + gölge.
  - Var olan yüzeyleri ona geçir.

## Testler ve ekran görüntüleri
- **Birim testleri:**
  - `cornerStrength` → yarıçap eşlemesi (0, 50, 100; FIXED ve MATERIAL)
  - `uiCornerPercent` taşıması
  - Yoğunluk çarpanı ve en küçük dokunma hedefi
  - Backdrop kırpma dikdörtgeni hesabı (saf fonksiyon: yüzey sınırları + kaydırma + ölçek → kaynak dikdörtgen)
  - `containerSaturation` ile ton türetme
  - Yedekten dönüş
- **Ekran görüntüleri:** Numaralandırmayı sürdür; görev 11 son numarasından sonra başla.
  - I1 üst
  - I2 orta
  - I3 alt
  - Ana ekran: bulanıklık açık, ön katman %55
  - Ana ekran: bulanıklık kapalı
  - Menü açık: bulanık
  - Classic + Sıkı
  - Açık tema
- **Varsayılan değerler testi:** Eski ekran görüntüleri varsayılan değerlerle neredeyse değişmemeli. Bunu kontrol et ve raporda belirt.

## Bitince
`docs/gorevler/12-rapor.md` dosyasına kısa bir rapor yaz:
- değişen dosyalar
- verdiğin kararlar
- emin olmadığın yerler
- Claude'un derleme sonrası bakması gereken noktalar

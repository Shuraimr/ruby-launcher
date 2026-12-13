# Görev 06a — Simge stili ve köşe ayarları (2026-12-13)

**Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls/find/grep/gradle dahil); dosyaları yalnız dosya araçlarınla oku/yaz. Claude derler, testleri ve ekran görüntülerini çalıştırır. Çalışma alanı dışına çıkma.
**Yeni kütüphane YOK.** Kod yorumları önce İngilizce sonra Türkçe, "neden"i anlatır (projedeki mevcut üslup). Arayüz metinleri `values` (en) + `values-tr` (tr).

Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `docs/KARARLAR.md` ("Uygulama görünümü" bölümü), `core/model/.../Settings.kt`, `core/data/.../SettingsRepository.kt`, `core/data/.../BackupRepository.kt`, `core/designsystem/.../theme/RubyTheme.kt`, `RubyColors.kt`, `component/AppIcon.kt`, `icon/` (rememberAppIconImage), `feature/settings/ui/WallpaperStyleScreen.kt`, `SettingsComponents.kt`, `vm/WallpaperStyleViewModel.kt`, `app/.../RubyRoot.kt` (RubyTheme çağrısı), `EkranGoruntusuTest.kt`.

## Neden
Kullanıcı ızgaradaki uygulamaların "duruşunu" yavan buldu (hepsi aynı düz ton dairesi). Figma panosu `200:3444`'te A seçildi. Kullanıcı: "A ile gelsin, ayarlardan seçilebilsin diğer türler ve border radius de; hatta genel border radius düşürülebilsin, 0 px'e bile destekleyelim; istersem uygulamaları sistem temasıyla da görüntüleyebileyim."

## 1. Model (`core:model`)
```kotlin
enum class IconStyle { DEPTH, TONAL, GLASS, SYSTEM, ORIGINAL }
```
`Settings`'e ekle:
- `iconStyle: IconStyle = IconStyle.DEPTH`
- `iconCornerPercent: Int = 32` (0..50; 50 = daire)
- `uiCornerPercent: Int = 100` (0..100; arayüz köşelerinin ölçeği)
- `IconShape` sadeleşir: `{ ROUNDED, TEARDROP }`. ROUNDED köşesi `iconCornerPercent`'ten gelir. Varsayılan ROUNDED.
- `themedIcons` alanını kaldır; her kullanım `iconStyle`'a geçer.

**Taşıma (`SettingsRepository`):** yeni anahtar yoksa eskiden türet: eski `themedIcons == false` → `ORIGINAL`, aksi halde `DEPTH`. Eski `iconShape` CIRCLE → ROUNDED + `iconCornerPercent = 50` (eski kullanıcının dairesi korunur); ROUNDED_SQUARE → ROUNDED + 26; TEARDROP → TEARDROP. Bilinmeyen değer → varsayılan. Değerleri `coerceIn` ile sınırla. `BackupRepository` yeni alanları yazar/okur, eski yedekleri aynı kuralla taşır.

## 2. Simge çizimi (`AppIcon.kt`)
`AppIconBadge(key, style: IconStyle, cornerPercent: Int, iconShape, size, badge)` — `themed: Boolean` parametresi gider; bütün çağıranlar (home, dock, klasör önizleme, çekmece, arama, ayar önizlemeleri, sürükleme katmanı) güncellenir. Şekil: ROUNDED → `RoundedCornerShape(percent = cornerPercent)`, TEARDROP eskisi gibi.

Glif = monochrome katman, yoksa `themeMask` (bugünkü mantık). Glif yoksa (image null değil ama ikisi de null) DEPTH/TONAL/GLASS/SYSTEM tam simgeye düşer (ORIGINAL gibi).
- **DEPTH (A, varsayılan):** zemin `ton`; üstüne dikey gradyan beyaz %26 → %6 (orta) → %0 (alt); 1 dp iç kenar beyaz %22 (şekle göre `border`); dış gölge yumuşak (`Modifier.shadow(elevation ≈ 6.dp, shape, ambient/spot siyah %30)` — açık temada daha hafif); glif `tonUstu`. Glif biraz daha belirgin dursun: monochrome katman zaten adaptive ölçekte, değiştirme.
- **TONAL (B):** her uygulamanın tam simgesinden baskın renk tonu (hue) çıkar — `core:designsystem/icon` içinde küçük saf fonksiyon: bitmap'i ~24×24'e küçült, saydam ve çok gri (doygunluk < 0.2) pikselleri at, hue histogramı (36 kova) en kalabalık kova; hiç renkli piksel yoksa nötr. Sonuç (ikon başına) önbelleğe; ilk çizimde hesaplanabilir ama ana iş parçacığını bloklamasın (rememberAppIconImage'ın yükleme yoluna ekle). Renkler HSL'den: koyu tema zemin L 0.24 S 0.40, glif L 0.84 S 0.70; açık tema zemin L 0.88 S 0.55, glif L 0.30 S 0.60. Nötrde S = 0.06. 1 dp iç kenar glif rengi %18; gölge DEPTH'ten hafif.
- **GLASS (C):** her zaman daire değil, `cornerPercent`'i izler. Zemin `yuzey2` %50, 1 dp iç kenar beyaz %22 (açık temada siyah %10), hafif gölge, glif `vurgu`. Gerçek arka plan bulanıklığı YOK (kütüphane gerekiyor, sonraya).
- **SYSTEM:** Android'in temalı simgeleri, sistemin (duvar kâğıdından türeyen) Material You renkleriyle: RUBY renk şemasından bağımsız. Koyu: zemin `system_accent1_800`, glif `system_accent1_100`; açık: zemin `system_accent1_100`, glif `system_accent1_700` (`android.R.color.*`, minSdk 31 olduğu için her zaman var). Efekt yok, düz (Pixel gibi).
- **ORIGINAL:** uygulamanın kendi tam simgesi, şekle kırpılır (bugünkü themed=false yolu).
- Bildirim noktası değişmez. Etiket: `labelMedium` 12 sp Medium; gölge şimdiki gibi yalnız duvar kâğıdında ve koyu temada.

## 3. Arayüz köşeleri (`core:designsystem`)
- `RubyTheme`'e `uiCornerPercent: Int = 100` parametresi ve `RubyTheme.corners: RubyCorners` ekle:
  ```kotlin
  @Immutable class RubyCorners(val scale: Float) {
      fun dp(base: Dp): Dp            // base * scale
      fun shape(base: Dp): Shape      // RoundedCornerShape(dp(base))
      val pill: Shape                 // RoundedCornerShape(percent = (50 * scale).roundToInt())
  }
  ```
  `MaterialTheme(shapes = …)` da aynı ölçekle (Material varsayılan köşeleri × scale).
- `RubyRoot.kt` ayarı RubyTheme'e geçirir.
- Projedeki **bütün** `RoundedCornerShape(x.dp)` kullanımları (yaklaşık 20 dosya: widget'lar, menüler, alt sayfa, klasör kartı, ayar kartları, arama, çekmece, kontroller, `RubySearchPill`, sürükleme çerçeveleri…) `RubyTheme.corners.shape(x.dp)`'ye geçer. Hap şeklindeki `CircleShape` kullanımları (yüksekliği genişliğinden farklı haplar, düğmeler, arama hapı, segment çubukları, anahtar izleri) `RubyTheme.corners.pill`'e geçer.
- **Ölçeklenmeyenler (daire kalır):** bildirim noktası, sayfa noktaları, radyo/seçim noktası, anahtarın topuzu, renk örneği daireleri, tek-ikonluk yuvarlak düğmeler gibi gerçek daireler. Uygulama simgeleri ayrı ayardan (`iconCornerPercent`) gelir, `uiCornerPercent`'ten etkilenmez.
- `FolderContainerTransform.kt`: hedef köşe 28 dp → `corners.dp(28.dp)`; kaynak köşe 1×1 klasör için simge köşesini izler (`iconCornerPercent`), 2×2 kutuda `corners.dp(32.dp)`.

## 4. Ayarlar (`WallpaperStyleScreen.kt`, "Simgeler" bölümü)
"Temalı simgeler" anahtarının yerine:
1. **Simge stili** — yatay kaydırılabilir 5 kutu (her biri gerçek bir uygulamanın simgesini o stilde gösteren 48 dp önizleme + ad): "Derinlik", "Renkli", "Cam", "Sistem", "Orijinal" (en: Depth, Colourful, Glass, System, Original). Seçili kutu `ton` kenar + onay. Alt satır açıklaması seçili stile göre (ör. Sistem: "Android'in temalı simgeleri, duvar kâğıdı renkleriyle").
2. **Simge şekli** — iki segment: "Yuvarlak" / "Damla". Yuvarlak seçiliyken altında **Köşe** kaydırıcısı 0–50 (adım 2), solda "Kare", sağda "Daire", sürüklerken üstteki önizleme canlı değişir.
3. Mevcut boyut ve etiket seçimleri aynen.
4. Görünüm bölümüne (tema/renk şemasının yanına) **Arayüz köşeleri** kaydırıcısı 0–100 (adım 10), solda "Keskin", sağda "Yuvarlak"; değer etiketi "%60". Sürüklerken ayarlar ekranının kendisi canlı değişir (ayar DataStore'a bırakınca yazılsın; sürükleme sırasında yerel durum).
- Var olan kaydırıcı bileşeni varsa onu kullan (`RubyControls.kt`); yoksa `RubySlider` olarak designsystem'e ekle (Material3 `Slider`, RUBY renkleri, 44 dp dokunma yüksekliği).
- `WallpaperStyleViewModel` olayları: `SetIconStyle`, `SetIconCorner`, `SetUiCorner`; `SetThemedIcons` kalkar. `SettingsScreen.kt`'deki simge önizlemesi (`iconShapeHeroRes` vb.) yeni alanlara uyarlanır.

## 5. Test (zorunlu)
- Birim test: hue çıkarma (tek renkli kırmızı bitmap → kırmızı kova; gri bitmap → nötr), ayar taşıma (eski themedIcons/iconShape → yeni alanlar), yedek taşıma.
- `EkranGoruntusuTest.kt`'e yalnız **yeni test fonksiyonları**: `60-simge-derinlik.png` (ana ekran, varsayılan), `61-simge-renkli.png`, `62-simge-cam.png`, `63-simge-sistem.png`, `64-simge-orijinal.png`, `65-koseler-0.png` (simge köşesi 0 + arayüz köşeleri 0, ana ekran + açık klasör), `66-ayarlar-simge-stili.png` (ayarlar ekranı, yeni bölüm). Var olan testler yeni imzalara göre derlenir hale getirilir, beklenen görüntüleri değiştirme.

## Rapor
`docs/gorevler/06a-rapor.md`: değişen dosyalar (modül modül), taşıma kuralları, ölçeklenmeyen bıraktığın `CircleShape`'lerin listesi, emin olmadığın API'ler, Claude'un yapacakları.

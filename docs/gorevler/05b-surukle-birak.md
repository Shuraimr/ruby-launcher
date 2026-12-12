# Görev 05b — Sürükle-bırak, çok sayfa, klasörler, varsayılan düzen (v0.3.0, 2026-12-12)

**Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls/find/grep/gradle dahil); dosyaları yalnız dosya araçlarınla oku/yaz. Claude derler ve ekran görüntüsü testlerini çalıştırır. Çalışma alanı dışına çıkma.
Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `docs/KARARLAR.md` (v0.3.0 kararları), `core/model/HomeLayout.kt`, `core/data/HomeRepository.kt` + `db/*`, `feature/home/` (tamamı), `feature/drawer/ui/DrawerOverlay.kt`, `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt`, `feature/settings/ui/SettingsScreen.kt`, `docs/gorevler/04a-rapor.md`, `docs/gorevler/04c-rapor.md`, `EkranGoruntusuTest.kt`.
Yeni kütüphane YOK.

**Aynı anda 05a çalışıyor** (menü/alt sayfa animasyonları). Dosya sahipliği kesin:
- **05a'nın dosyaları, dokunma:** `core/designsystem/**`, `DrawerAppMenu.kt`, `DrawerHiddenAppsSheet.kt`, `WidgetPickerSheet.kt`, `SettingsComponents.kt`.
- **05a'nın sağlayacağı bileşenler** (paket `com.shurai.ruby.core.designsystem.component`; henüz yoksa bile bu imzalarla çağır, Claude birleştirir):
  ```kotlin
  @Composable fun <T : Any> rememberRetained(value: T?): T?
  @Composable fun RubyScrim(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, alpha: Float = 0.5f)
  @Composable fun RubyAnimatedPopup(visible: Boolean, transformOrigin: TransformOrigin, modifier: Modifier = Modifier, onExitFinished: () -> Unit = {}, content: @Composable () -> Unit)
  @Composable fun RubyBottomSheet(visible: Boolean, onDismissRequest: () -> Unit, modifier: Modifier = Modifier, scrimAlpha: Float = 0.5f, dragHandle: Boolean = true, content: @Composable ColumnScope.() -> Unit)
  ```
  Ana ekran menülerini (`HomeMenus.kt`: uygulama, widget, boş alan menüsü) ve klasör kartını bunlarla yap: menü dokunulan noktadan açılır, perde solar, kapanış animasyonu oynar (`rememberRetained`).
- `EkranGoruntusuTest.kt`'e yalnız **yeni test fonksiyonları ekle**.

## Neden
Kullanıcı: "widget ekledikten sonra sürükleyemiyoruz, uygulamaları sürükleyemiyoruz". Ayrıca: "widget'larla dolu, 2–3 uygulamaları iOS tarzı kategorize edilmiş sayfa şeklinde başlasın launcher; varsayılan, sonrasını kullanıcı ayarlar".

## Tasarım: Figma `Bf4YZWhL8XfzEUx6H5ErfY`, pano `190:2028` — A sürüklerken, B yer değiştirme, C klasör oluşturma, D klasör açık, E widget taşıma, F kategori sayfası, G hareket tablosu. Kartların altındaki notları aynen uygula.

## 1. Çok sayfalı ana ekran
- `HorizontalPager` (sayfalar `HomeLayout.pageCount`); dock ve arama paneli sabit, sayfalar kayar. Dock'un üstünde sayfa noktaları (etkin 8 dp `yazi`, diğerleri 6 dp `yazi2` %60; tek sayfada gizli).
- Duvar kâğıdı kaydırmayla hafif kayar (RUBY duvar kâğıdı için içerden parallax; sistem duvar kâğıdına dokunma).
- Sürükleme sırasında sonda geçici boş sayfa belirir (yeni sayfaya bırakılabilsin); bırakınca boş sayfalar silinir (sayfa 0 hariç).
- Hareketler (yukarı/aşağı kaydırma, çift dokunma) yatay kaydırmayla çakışmamalı: yön kilidi var olan mantıkla.

## 2. Sürükle-bırak (A, B, E)
- Uzun bas (var olan menü açılır, simge ×1.1 kalkar + gölge) → parmak 8 dp kayınca menü 130 ms'de kapanır, sürükleme başlar. Hafif titreşim (`rememberRubyHaptics`) başlangıçta, hücre değişiminde ve bırakınca.
- Sürüklenen öğe üst katmanda parmağın 24 dp üstünde çizilir (`graphicsLayer`, yeniden düzen yok). Eski yeri ve hedef hücre `ton` kesik çerçeve (köşe 22, dolgu `ton` %18). Boş hücrelerde 4 dp `yazi` %28 nokta.
- **Hedef hesabı:** parmak konumu → (sayfa, x, y); öğe sığmıyorsa (widget, ızgara dışı) çerçeve `uyari` rengine döner ve bırakınca eski yerine yayla döner.
- **Yer değiştirme (B):** dolu hücre üstünde 250 ms durunca: 1×1 öğeler okuma sırasında boşalan yöne kayar (aynı sayfada, widget'lar sabit engel); komşular 250 ms yayla kayar (`animateIntOffsetAsState` ya da `Modifier.animatePlacement` benzeri, yalnız offset). Parmak çekilirse eski yerlerine döner. Bırakınca yeni düzen tek işlemde (`@Transaction`) yazılır.
- **Kenar:** sağ/sol 24 dp'de 600 ms bekleyince sayfa değişir.
- **Üst hedefler (A):** sürükleme boyunca üstte iki hap: "Ekrandan al" (öğe kalkar) ve uygulamalarda "Kaldır" (var olan kaldır/devre dışı akışı; sistem uygulamasında "Devre dışı"). Üstüne gelince hap dolu renge döner (`ton` / `uyari`), titreşim.
- **Dock:** dock'a ve dock'tan sürüklenebilir (dock = `HomeCell.DOCK_PAGE`, `DOCK_SIZE` dolu ise yer değiştirme kuralı).
- **Widget (E):** aynı akış; uzun basınca çerçeve `ton` 2 dp. Birden çok boyutu olanlarda alt kenarda boyut tutamacı (40×6 dp `ton`): Müzik 4×2 ↔ 4×1 (MUSIC ↔ MUSIC_COMPACT), Takvim 4×2 ↔ 4×3 (AGENDA spanY 2/3; 3 satırda 3 etkinlik gösterir — AgendaWidget'taki sığan kadar gösterme mantığı zaten var). Tutamaç sürüklenirken boyut hapı "4 × 2".
- **Çekmeceden ana ekrana:** çekmecede uzun bas → menü açılır; 8 dp kayınca menü kapanır, çekmece aşağı kayarak kapanır (var olan `DrawerController`), sürükleme ana ekranda aynı katmanla sürer. Bunun için ortak bir sürükleme durumu (`HomeDragController`, `feature/home`) `RubyRoot`'ta tutulup çekmeceye bir `onStartExternalDrag(entry, pointerPosition)` geri çağrısıyla verilir.
- `layoutLocked` açıkken sürükleme yok (yalnız menü).

## 3. Klasörler (C, D)
- Bir uygulamayı başka bir uygulamanın iç %60'ına getirip 300 ms tutunca: hedefin altında `yuzey3` daire 0.8 → 1 (200 ms) + `ton` kenar, üstte "Klasör oluştur" hapı. Bırakınca klasör (ad "Klasör" / en: "Folder"). Var olan klasörün üstüne bırakmak ekler (hap: "Klasöre ekle").
- Klasör simgesi 1×1: `yuzey3` daire içinde 2×2 küçük simge. **2×2 klasör kutusu** (F): `spanX=2, spanY=2` olabilen klasör; köşe 32 `yuzey2` %92, 4 simge 2×2, altında ad. Klasör öğesine `spanX/spanY` ver (DB'de sütunlar 04a'da var; gerekiyorsa Room v3 migrasyonu).
- Klasör açık (D): `RubyScrim` + `RubyAnimatedPopup` (kök = klasör simgesinin merkezi). Kart `yuzey2` köşe 28, başlıkta ad (dokun → satır içi düzenleme, klavye Tamam'da kaydet), 4 sütun simge, uzun klasörde kendi içinde kayar. Karttan dışarı sürüklenen simge klasörden çıkıp ana ekranda bırakılır. Tek simge kalınca klasör çözülür (simge klasörün yerine geçer). Klasör içinde uzun bas = uygulama menüsü.

## 4. Varsayılan düzen (F) + sıfırlama
- `HomeRepository.buildDefaultLayout(snapshot, columns, rows)` (saf mantık, birim testli):
  - **Sayfa 0:** Müzik 4×2 (satır 0–1), Saat 2×2 + Pil 2×2 (satır 2–3), kalan satır(lar)a başparmak uygulamaları (var olan `DefaultAppsResolver.homePackages()` sırası). Satır sayısı ayardan (`gridRows`), sığmayan widget eklenmez.
  - **Dock:** var olan dock doldurma.
  - **Sayfa 1–2:** kalan bütün çekmece uygulamaları (gizliler hariç, dock/sayfa 0'dakiler hariç) kategorilere ayrılır, her kategori **2×2 klasör**, sayfa başına 4 kutu + kalan satırda varsa 1×1 klasör/uygulama yok (boş kalsın). Kategori: `ApplicationInfo.category` (API 26+): SOCIAL → "Sosyal", PRODUCTIVITY → "Üretkenlik", IMAGE + VIDEO → "Fotoğraf ve video", GAME + AUDIO → "Eğlence", MAPS → "Haritalar ve seyahat", NEWS → "Haberler", geri kalan/UNDEFINED → "Araçlar". Xiaomi'de birçok uygulama UNDEFINED döner: bilinen paketler için küçük bir eşleme tablosu ekle (whatsapp, telegram, instagram, twitter/x, discord, signal, tiktok → Sosyal; youtube, spotify, netflix → Eğlence; google maps, yandex navi → Haritalar; gmail, docs, drive, notion, obsidian → Üretkenlik; camera, gallery, photos → Fotoğraf ve video). 2'den az uygulaması olan kategori "Araçlar"a katılır. Kategori sırası: Sosyal, Üretkenlik, Fotoğraf ve video, Eğlence, Haritalar ve seyahat, Haberler, Araçlar. Kategori bilgisi `core/platform` (AppsRepository / snapshot) üzerinden gelir.
  - Klasör adları kullanıcının diline göre (`values-tr`), sonra düz metin olarak saklanır.
- İlk açılış: yeni anahtar `HOME_FILLED_V3` yoksa **ve ana ekran boşsa** varsayılan düzeni kur. Mevcut kurulumlarda düzeni değiştirme.
- **Ayarlar › Ana ekran › "Varsayılan düzene dön"** (alt satır "Widget'lar ve kategori klasörleri"): onay iletişim kutusu ("Ana ekran düzenin silinip varsayılan düzen kurulacak. Gizli uygulamalar ve ayarlar değişmez."; "Sıfırla" `uyari`, "Vazgeç"). `SettingsScreen.kt` + `SettingsViewModel`'e yalnız bu satır/olay. İletişim kutusu için `RubyScrim` + `RubyAnimatedPopup`.

## 5. Mimari ve test (zorunlu)
- Sürükleme durumu durumsuz çizilebilir olsun: `HomeContent(..., dragState: HomeDragUiState?)` (sürüklenen öğe, konum, hedef hücre, geçerli mi, klasör ipucu, kayan öğelerin hedef offsetleri, üst hedeflerden hangisi etkin).
- Birim test: `buildDefaultLayout` (kategori dağılımı, 2'den az uygulama birleşmesi, satır sayısı 4/5/6), yer değiştirme reflow fonksiyonu.
- `EkranGoruntusuTest.kt`'e: `50-surukle.png` (A), `51-yer-degistir.png` (B), `52-klasor-olustur.png` (C), `53-klasor-acik.png` (D), `54-widget-tasi.png` (E), `55-kategori-sayfasi.png` (F), `56-kategori-sayfasi-acik.png` (F, açık tema).

## Kurallar
Yorumlar önce İngilizce sonra Türkçe ("neden"). Metinler `values(-tr)`. ≥ 44 dp. Taşma/çakışma yok. Animasyonlar `RubyTheme.motion` (hız ayarı, kapalıyken anında). Sistem ayarlarına / duvar kâğıdına dokunma. Silme yerine soft delete yoksa da veri kaybı olmasın: sıfırlama tek `@Transaction`.

## Rapor
`docs/gorevler/05b-rapor.md`: değişen dosyalar, DB sürümü/migrasyon, 05a imzalarına bağımlılıklar, emin olmadığın API'ler, Claude'un yapacakları. Kısa.

# Görev 04b — Çekmece v2 (v0.2.0, 2026-12-12)

**Kabuk komutları KAPALI.** Derleme yapma; yalnız dosya oku/yaz.
Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `feature/drawer/` (tamamı), `core/designsystem` (AppIcon, RubySearchBar, RubyIcons, tema), `core/model/Settings.kt`, `core/data/SettingsRepository.kt`, `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt`, `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`.
**Yalnız `feature/drawer/` içinde çalış** (+ `EkranGoruntusuTest.kt`'e kendi testlerini ayrı fonksiyonlar olarak ekle). Aynı anda 04a `core/*`, `feature/home`, `app/` üzerinde çalışıyor. Ayar alanı ya da core değişikliği gerekirse raporda yaz, Claude ekler. Yeni kütüphane YOK.

Kullanıcı: "uygulama çekmecesi bok gibi, animasyonlar berbat, hantal". Kaydırınca arama yerinin çekmece ayarlarına dönmesini istedi.

## Tasarım: Figma `Bf4YZWhL8XfzEUx6H5ErfY`, pano "Çekmece v2" `187:1292` (A açılış `187:1294`, B kaydırılmış `187:1408`, C harf sürükleme `187:1648`). Notları aynen uygula.
- **A**: başlık "Uygulamalar" + sağda ayar düğmesi; altında `yuzey2` köşe 24 kart "Sık kullandıkların": en çok açılan 4 uygulama (son 14 gün). Sayım cihazda: `DrawerViewModel` içinde açılışları DataStore'a yazmak yerine `feature/drawer` içinde küçük bir `UsageCounter` (SharedPreferences, `paket/sınıf → zaman damgaları` son 14 gün, en çok 50 kayıt). Veri yoksa kart gizli. Yeni kurulan uygulama (`firstInstallTime` < 3 gün ve hiç açılmamış): simgenin sağ üstünde 10 dp `vurgu` nokta.
- **B**: ızgara aşağı kaydırılınca (ilk görünen öğe > 0 ya da kaydırma > 24 dp) başlık ve "Sık kullandıkların" içerikle birlikte kayar; alt panel **aynı çerçevede** arama hapından "çekmece ayarları çubuğuna" dönüşür: [ara simgesi 48 dp, `ton`] [sıralama hapı: A–Z / Sık / Yeni, dokununca sırayla değişir] [sütun hapı: 4 / 5] [gizli hapı "Gizli N": dokununca gizli uygulamalar listesi alttan sayfa, oradan geri gösterilebilir]. Yukarı kaydırma ya da en üste dönüş → yeniden arama hapı. Geçiş 200 ms, `AnimatedContent` değil: aynı yüzey, içerik çapraz geçişi + genişlik sabit, yükseklik sabit (zıplama yok). Ara simgesi ya da hapa dokunmak aramayı açar (`onOpenSearch`).
  Sıralama/sütun/gizli kalıcı olmalı: sütun için var olan `Settings.gridColumns`, gizli için `hiddenApps` (repo'da setter'lar var). Sıralama için yeni ayar gerekiyor: `DrawerSort { AZ, FREQUENT, RECENT }` → raporda yaz, Claude core'a ekler; sen `feature/drawer` içinde geçici olarak ViewModel'de tut ve bir `TODO(claude)` yorumu bırak.
- **C**: harf şeridinde sürüklerken parmağın solunda 72 dp `ton` balon (sağ üst köşe 8, diğerleri 36), büyük harf 32 sp; ızgara o harfe animasyonsuz atlar; her harf değişiminde `HapticFeedbackType.TextHandleMove` (ya da CLOCK_TICK eşdeğeri); bırakınca balon 120 ms'de söner. Şeridin dokunma alanı 44 dp genişlik.

## Hareket ve hafiflik (asıl şikâyet)
- Çekmece açılışı `DrawerController` ile parmağı izliyor (dokunma: bu mantık doğru, koru). Açılırken içerik: ızgara 24 dp aşağıdan yukarı + saydamlık 0→1, açılma ilerlemesine bağlı (`graphicsLayer` içinde oku, kompozisyonda değil). Kapanırken tersi. Arka plan karartma yok; çekmece opak `yuzey1`.
- Izgara: `LazyVerticalGrid` hücreleri hafif olmalı: her hücrede `onGloballyPositioned` YOK (uzun basma çapası gerekirse yalnız uzun basınca `LayoutCoordinates` oku); simge yükleme var olan önbellekten; `contentType` ve `key` var. Satır yüksekliği sabit (86 dp) ki kaydırma ölçümü ucuz olsun.
- Uygulama açılışı: `ActivityOptions.makeClipRevealAnimation` (var olan bounds ile) korunur.
- Kaydırma sırasında hiçbir şey yeniden boyutlanmaz; morph yalnız alt panel içeriğinde.

## Mimari ve test (zorunlu)
- Durumsuz `DrawerContent(state: DrawerUiState, scrollState..., onEvent)` + ViewModel'e bağlı sarmalayıcı (`DrawerOverlay`).
- `EkranGoruntusuTest.kt`'e: `20-cekmece-acilis.png` (A), `21-cekmece-kaydirilmis.png` (B, `rememberLazyGridState(initialFirstVisibleItemIndex = 12)`), `22-cekmece-harf.png` (C, balon görünür), `23-cekmece-gizli.png` (gizli uygulamalar sayfası); sahte 40 uygulamalık liste, sahte `AppIconLoader` (düz renkli daireler).

## Kurallar
Yorumlar önce İngilizce sonra Türkçe ("neden"). Arayüz metinleri `feature/drawer/src/main/res/values(-tr)/strings.xml`. ≥ 44 dp, taşma yok, açık tema, `animationsEnabled` false iken animasyonsuz, boşta sürekli animasyon yok.

## Rapor
`docs/gorevler/04b-rapor.md`: dosyalar, core/ayar ihtiyaçları, emin olmadığın API'ler. Kısa.

# RUBY Launcher — yapılacaklar

Ertelenen işler buraya. Kodlanınca değil, doğrulanınca tikle.

## İskelet (v0.1)
- [ ] İskelet kodu (agy, 01 + 01b) — derleniyor, telefonda doğrulanmadı
- [ ] İlk derleme + telefonda deneme

## Sıradaki sürüm (kodlandı, telefonda doğrulanmadı)
- [ ] Sonradan yüklenen uygulamalar (TikTok, Reddit…) çekmecede ve aramada görünüyor mu: manifest'e MAIN/LAUNCHER `<queries>` eklendi (Android 11+ paket görünürlüğü onları gizliyordu)

## Simge stili ve köşeler (görev 06a, 2026-12-13)

- [x] `IconStyle` (DEPTH varsayılan, TONAL, GLASS, SYSTEM, ORIGINAL); `themedIcons` taşınır (false → ORIGINAL)
- [x] Simge köşesi kaydırıcısı 0–%50 + Damla; Arayüz köşeleri %0–100 (`RubyTheme.corners`)
- [x] Ayarlar › Duvar kâğıdı ve stil: stil seçici (canlı önizleme), iki kaydırıcı; yedekleme yeni alanları taşır
- [ ] Telefonda dene: 5 stil, köşe 0 ve %50, arayüz köşesi 0
- [ ] C için gerçek bulanıklık (Haze? yeni kütüphane, kullanıcıya sor)

## v0.4.13: performans, çekmece, yeni klasör (2026-12-14, telefonda doğrulanmadı)
- [ ] Sayfa kaydırmada FPS düzeldi (önce medyan 18 ms/kare; hedef ≤8,3 ms, `dumpsys gfxinfo` ile ölç)
- [ ] Çekmece alt paneli tüm ekranı kaplamıyor, arama alanı altta
- [ ] Klasör camı: kapalı ve açık aynı malzeme, temiz renk; başlık + "N uygulama"
- [ ] Kalem düğmesi → düzenleme modu: ad değiştirme ve "+ Ekle" hücresi; onayla çıkış

## v0.4.12: düzeltmeler (2026-12-14, telefonda doğrulanmadı)
- [ ] Düzenleme modu yuvarlak düğmelerinde simge ortada
- [ ] Katman kenarı açıkken ayar grubu köşelerinde kenar kesintisiz
- [ ] Bulanıklık sayfa kaydırma ve klasör açılışında titremiyor
- [ ] Bulanıklık açıkken açık klasör, kapalı klasörle aynı zeminde; kapalıyken dolu karta geçiyor

## v0.4.11: Arayüz stili sayfası (görev 12, 2026-12-14, telefonda doğrulanmadı)
- [ ] Ayarlar › Arayüz stili açılıyor; canlı önizleme ayarla birlikte değişiyor
- [ ] Bulanıklık: widget, dock, menü arkasında duvar kâğıdı bulanık; paralaksta hizalı; pil tasarrufunda düz yüzey
- [ ] Varsayılanlarla eski görünüm korunuyor; eski köşe ayarı doğru taşındı
- [ ] Klasik + Sıkı, kenarlık rengi, gölge yönü, düğme rengi

## v0.4.10: Bir bakışta widget, simge köşesi, yeni widget'lar, internet bildirimi (görev 11, 2026-12-14, telefonda doğrulanmadı)
- [ ] Bir bakışta: eski başlık kalktı, ilk sayfaya widget olarak eklendi, kaldırılabiliyor
- [ ] Hava: bildirim → konum izni → veri geliyor (HyperOS'ta NETWORK_PROVIDER kapalıysa yedek sağlayıcı gerekebilir)
- [ ] Fotoğraf seçici, takvim noktaları, not düzenleme, zamanlayıcı bitince bildirim (HyperOS arka plan kısıtı), depolama
- [ ] Ayarlar › Gizlilik: kapatılan özellik internete çıkmıyor

## v0.4.8: widget düzenleme, widget stilleri, son çalınan müzik, sistem duvar kâğıdı (görev 10, 2026-12-14, telefonda doğrulanmadı)
- [ ] Widget'a basılı tut → çerçeve + hap (Kaldır / Ayarla / boyut); tutamaçla boyutlandırma ve komşuların kayması
- [ ] Saat stilleri (Çerez / Dijital / Yazı), pil halkası, ayarların yeniden başlatınca kalması (Room 2→3 göçü: eski düzen korunuyor mu)
- [ ] Müzik: parça değişince widget güncelleniyor mu (SimpMusic); çalmıyorken son çalınan; Oynat ile devam (HyperOS arka plan kısıtı: MediaBrowser → MEDIA_BUTTON → uygulamayı aç sırası)
- [ ] Sistem duvar kâğıdı RUBY ile aynı (yalnız FLAG_SYSTEM, kilit ekranı değişmiyor); otomatik palet döngüye girmiyor
- [ ] Ara'ya basılı tut menüsü (v0.4.7 düzeltmesi) telefonda açılıyor mu
- Not: HyperOS 3'te üçüncü parti launcher ile tam ekran hareketleri ve son uygulamalar ekranı root olmadan değiştirilemiyor (`force_fsg_nav_bar` denendi, çalışmadı, geri alındı).

## Sonraki geliştirme: v0.5 (plan, 2026-12-13)
Sıra kullanıcının onayıyla kesinleşir. Her madde önce Figma (`206:2`), onay, sonra brif ve kod. Her push otomatik sürüm olur.
1. [ ] **Dock v5 = A (seçildi 2026-12-13, Figma tek kaynağa işlendi, kodlandı, telefonda doğrulanmadı):** kullanıcı mevcut dock'u beğenmedi (düz kutu Material değil, az uygulama, sönük). Seçenek panosu Figma `243:3675` (A kapsız 5'li, B Expressive araç çubuğu + FAB, C kapsız 5'li + altta arama çubuğu). Seçimden sonra tek kaynağa işlenip kodlanacak; dock 4 → 5 uygulama, yedek/taşıma dahil.
2. [ ] v0.4.0 telefon denemesinden gelen hatalar (kullanıcının listesi).
   - [x] Çekmece arama alanı: hızlı yazımda ilk harf sona kayıyordu ("ygulamau"); filtre metni eşzamanlı Compose durumuna alındı, X önce metni siler (derlendi, telefonda doğrulanmadı)
2a. [ ] **HyperOS esinli düzenleme modu ve klasörler** (onaylandı ve kodlandı 2026-12-14, görev 07; ekran görüntüleri 80–86 Figma ile uyumlu; telefonda doğrulanmadı) (kullanıcı isteği, 2026-12-13, referans `docs/referans/hyperos/`): Figma seçenek panosu `247:4021` (D1 düzenleme modu, D2 küçük 1×1 klasör, D3 perdesiz açık klasör, D4 Ara uzun basış). Onay bekliyor; onaydan sonra tek kaynağa (E04/E06 + açık satır) işlenip kodlanacak. Büyük 2×2 klasör seçenek olarak kalır.
2c. [ ] **v6 (görev 08, 2026-12-14):** Samsung tarzı klasör + tek ilerlemeli açılış, Material widget'lar, uzaklaşan düzenleme modu, Ara basılı tut-kaydır-bırak. Ekran görüntüleri 87–91 Figma `251:4505` ile uyumlu; telefonda doğrulanmadı.
2d. [ ] **v7 duvar kâğıdı ince ayar + paletler** (Figma `256:4837`, onay bekliyor): RUBY renkleri varsayılan kalır, paletler ek seçenek, duvar kâğıdından otomatik varsayılan kapalı.
2e. [ ] Son uygulamalar (recents) ekranı launcher'dan değiştirilemez; yalnız root + QuickSwitch ile. Kullanıcı kararı bekliyor.
2b. [ ] (görev 07'de kodlandı, telefonda doğrulanmadı) **Ara hapına uzun basış = son 4 uygulama** (kullanıcı isteği, 2026-12-13): klasör benzeri açılır kart, son kullanılan 4 uygulama. Dock A seçildi: uzun basış Ara hapında. Önce Figma, onay, sonra kod.
3. [ ] Başka uygulamaların widget'ları (AppWidgetHost) ve kısıtlı izin rehberi (Play dışı kurulumda bildirim/erişilebilirlik izni).
4. [ ] Cam simge stilinde gerçek bulanıklık: Haze kütüphanesi (yeni bağımlılık, kullanıcı onayı gerekli).
5. [ ] Simge paketleri (ADW/Nova) ve Özel alan (Private Space, Android 15+).
6. [ ] Baseline Profile + açılış ölçümü (akıcılık).

## Arama (görev 06b, Figma `206:2` E14–E17 ve E24–E25, 2026-12-13, telefonda doğrulanmadı)
- [x] Derleme, birim testleri ve ekran görüntüleri 70–78 Figma ile karşılaştırıldı (dock B ve cümle düzeni başlıklar sonradan eşitlendi)
- [ ] Telefonda: hap → kap dönüşümüyle açılış/kapanış, kaydırırken hap yalnız noktalar, klavye üstündeki alan
- [ ] Telefonda: dosya izinleri (medya + isteğe bağlı tüm dosyalar), internet önerileri (Google/DDG), son aramalar ve geçmişi temizle
- [ ] Telefonda: çekmece süzgeci baş harf eşleşmesi ("tt" → TikTok), Ayarlar › Arama kaynak sıralaması sürükleme

## v0.3.2 (2026-12-13, telefonda doğrulanmadı)
- [ ] Klasör açılışı kap dönüşümü: dokunulan kutu büyüyüp açık klasöre dönüşüyor, kapanınca geri küçülüyor (Robolectric karelerinde doğru)

## v0.3.1 (2026-12-12, telefonda doğrulanmadı)
- [ ] Ayarlar › Ana ekran uygulaması: RUBY varsayılanken sistem seçicisi açılıyor, başka launcher'a dönülebiliyor

## v0.3.0 (2026-12-12, telefonda doğrulanmadı)
- [ ] Menü/alt sayfa animasyonları telefonda akıcı mı
- [ ] Sürükle-bırak: yer değiştirme, kenarda sayfa değişimi, dock, çekmeceden ana ekrana
- [ ] Klasör oluşturma/açma/ad değiştirme/çözülme
- [ ] Varsayılan düzene dön: Xiaomi'de kategori dağılımı mantıklı mı
- [ ] Sayfa kaydırma ile yukarı/aşağı hareketleri karışıyor mu

## v0.2.0 (2026-12-12, telefonda doğrulanmadı)
- [ ] Widget'lar (müzik, takvim, saat, pil, hızlı ayarlar, kişiler) telefonda: bildirim erişimi, takvim ve Bluetooth izinleri
- [ ] Çekmece v2: sık kullanılanlar, kaydırınca ayar çubuğu, harf balonu, gizli uygulamalar
- [ ] Ayarlar v2: çift dokun kilitle (erişilebilirlik), bildirim noktaları, yedekle/geri yükle, geri hareketi animasyonu
- [ ] Hantallık: telefonda nerede takıldığını öğren, ölç (Baseline Profile)
- [ ] "Uygulama seçici facia" sözünün neyi kastettiğini netleştir

## v0.1.2 (2026-12-12, telefonda doğrulanmadı)
- [ ] Glif çıkarma ile bütün simgeler temalı (ekran görüntüsündeki simgelerle bilgisayarda denendi), telefonda dene
- [ ] Ana ekran ilk sayfa + dock doldurma (Xiaomi iki mesaj uygulaması), telefonda dene
- [ ] Yazı tipi: telefonun sistem yazı tipi (eğik/mono) kullanılıyor; tasarım Inter, kullanıcıya soruldu

## v0.1.1 (2026-12-12, telefonda doğrulanmadı)
- [ ] Çekmece parmağı izliyor (eşik %30, fiske 1200 px/sn), telefonda dene
- [ ] Duvar kâğıdı yalnız RUBY içinde (RUBY / Sistem / Fotoğraf), telefonda dene: asıl launcher'ın duvar kâğıdı değişmemeli
- [ ] Temalı simgeler (zorunlu, iki tonlu), yeni Ayarlar ve Duvar kâğıdı ve stil ekranı, telefonda dene
- [ ] Arama: hesap makinesi, kısayollar, kişiler, ayarlar, web motoru + Play Store, telefonda dene
- [ ] Widget v2 tasarımı Figma'da (sayfa 29, pano 183:1360); kullanıcı geliştirecek, koda girmedi

## v0.1 sürümü
- [x] Uygulama içi güncelleyici kodlandı ve derlendi; telefonda denenmedi (GitHub sürümleri, SHA-256 doğrulama; `docs/gorevler/02-guncelleyici.md`)
- [x] Release APK hep aynı anahtarla imzalı: `araclar/surum-apk.sh <sürüm>` (sürüm kodu `app/build.gradle.kts`'te her sürümde +1)
- [ ] Telefonda deneme (kullanıcı, spor salonunda): varsayılan launcher yapma, çekmece, arama, uzun basma, ayarlar, güncelleyici

## Temizlik (01b raporundan)
- [x] Arama hapı (`RubySearchPill`) ve ortak simgeler (Mic, Disable, RemoveFromHome, ArrowOutward) core:designsystem'de; kullanılmayan `RubySearchBar` silindi
- [x] Kısayol simgesi, sistem uygulaması sorgusu, takvim/alarm/sesli arama, kurulum zamanları → core:platform `AppSystemExtras`
- [x] `runCatching` uyarıları: açılamayan etkinlik artık logcat'e yazılıyor (`RubyExtras`), sessiz yutma yok
- [ ] Uzun basma menüsü home ve drawer'da hâlâ ayrı (içerikleri farklı: dock/klasör/widget satırları); ortak kabuk çıkarılabilir mi bak
- [ ] Eski `BasicTextField(value, onValueChange)` → `TextFieldState` (klasör adı, arama alanı); yalnız kullanımdan kalkma uyarısı

## Sonraki aşama: v0.2 (plan, 2026-12-12)
Sıra: önce v0.1 deneme hataları, sonra aşağıdakiler. Her madde ayrı brif (`docs/gorevler/03-…`), Neon yazar, Claude derler.
1. v0.1 deneme hataları (kullanıcının listesi).
2. Sürükle bırak: ana ekranda simge taşıma, çekmeceden ana ekrana/dock'a sürükleme, üst üste bırakınca klasör. Figma'da önce çizilecek.
3. Arama sağlayıcıları: kişiler (izinle; izin yoksa tek satır "izin ver"), ayarlar (Settings intent listesi), uygulama kısayolları.
4. Bildirim rozetleri (NotificationListenerService, izinle).
5. Widget'lar (`feature:widgets`, AppWidgetHost): boş alana uzun basma menüsüne "Widget ekle" satırı ancak o zaman girer.
6. Baseline Profile + açılış ölçümü.

## Sonra
- [ ] Hareketler modülü (`feature:gestures`: çift dokun kilitle)
- [ ] Özel alan (Private Space, Android 15+)
- [ ] Simge paketleri (ADW/Nova)
- [ ] Başka renk şemaları
- [x] LICENSE dosyası (GPL-3.0 metni)

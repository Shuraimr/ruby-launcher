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

## v0.3.0 sonrası (kullanıcıya yeniden sor)
- [ ] Başka uygulamaların widget'ları (AppWidgetHost)
- [ ] Kısıtlı izin rehberi (Play dışı kurulumda bildirim/erişilebilirlik izni engelleniyor)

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

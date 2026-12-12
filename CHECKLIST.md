# RUBY Launcher — yapılacaklar

Ertelenen işler buraya. Kodlanınca değil, doğrulanınca tikle.

## İskelet (v0.1)
- [ ] İskelet kodu (agy, 01 + 01b) — derleniyor, telefonda doğrulanmadı
- [ ] İlk derleme + telefonda deneme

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
- [ ] 48 dp arama hapı, uzun basma menüsü ve eksik simgeler (Mic, Disable, RemoveFromHome, ArrowOutward) üç feature'da yerel → core:designsystem'e taşı
- [ ] Kısayol simgesi, sistem uygulaması sorgusu, takvim/alarm/sesli arama → core:platform'a taşı
- [ ] HomeRepository.addToFirstFreeCell tek sayfa (page 0) kuralına uymalı; DOCK_SIZE 5
- [ ] `runCatching` dönüş değeri uyarıları (başarısızlık sessizce yutuluyor)

## Sonraki aşama: v0.2 (plan, 2026-12-12)
Sıra: önce v0.1 deneme hataları, sonra aşağıdakiler. Her madde ayrı brif (`docs/gorevler/03-…`), Neon yazar, Claude derler.
1. v0.1 deneme hataları (kullanıcının listesi).
2. Sürükle bırak: ana ekranda simge taşıma, çekmeceden ana ekrana/dock'a sürükleme, üst üste bırakınca klasör. Figma'da önce çizilecek.
3. Arama sağlayıcıları: kişiler (izinle; izin yoksa tek satır "izin ver"), ayarlar (Settings intent listesi), uygulama kısayolları.
4. Bildirim rozetleri (NotificationListenerService, izinle).
5. Widget'lar (`feature:widgets`, AppWidgetHost): boş alana uzun basma menüsüne "Widget ekle" satırı ancak o zaman girer.
6. Baseline Profile + açılış ölçümü.

## Temizlik (01b raporundan)
- [ ] 48 dp arama hapı, uzun basma menüsü ve eksik simgeler (Mic, Disable, RemoveFromHome, ArrowOutward) üç feature'da yerel → core:designsystem'e taşı
- [ ] Kısayol simgesi, sistem uygulaması sorgusu, takvim/alarm/sesli arama → core:platform'a taşı
- [ ] HomeRepository.addToFirstFreeCell tek sayfa (page 0) kuralına uymalı; DOCK_SIZE 5
- [ ] `runCatching` dönüş değeri uyarıları (başarısızlık sessizce yutuluyor)

## Sonra
- [ ] Hareketler modülü (`feature:gestures`: çift dokun kilitle)
- [ ] Özel alan (Private Space, Android 15+)
- [ ] Simge paketleri (ADW/Nova)
- [ ] Başka renk şemaları
- [x] LICENSE dosyası (GPL-3.0 metni)

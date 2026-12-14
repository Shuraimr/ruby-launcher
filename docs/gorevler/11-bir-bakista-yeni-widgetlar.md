# Görev 11: "Bir bakışta" widget olur, simge köşesi ayarı, yeni widget'lar, internet bildirimi (2026-12-14)

**Kurallar:**
- **Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls, find, grep, gradle dahil). Dosyaları yalnızca dosya araçlarınla oku ve yaz. Derleme, test ve ekran görüntülerini Claude çalıştırır.
- **Yeni kütüphane YOK.**
  - HTTP için `HttpURLConnection`, JSON için `org.json` kullanılır.
  - Konum için `LocationManager` kullanılır (Play Services yok).
- **Yorumlar** önce İngilizce, sonra Türkçe yazılır ve "neden"i anlatır.
- **Metinler** `values` (en) ve `values-tr` dosyalarına girer.
- **Görsel dil:**
  - RUBY token'ları kullanılır.
  - Neon, parlama, gradyan yok.
  - Animasyonlar `RubyTheme.motion` üzerinden gider; animasyon kapalıysa geçişler anında olur.
- **Var olanı kullan:**
  - Widget çerçevesi ve ⚙ ayar alt sayfası (görev 10)
  - `WidgetKind.spanBounds()`
  - widget seçenekleri (`widgetOptions`)
  - yedekleme
  - widget ekleme yolu

**Onaylı tasarım:** `docs/tasarim/v9-widgetlar-kose.png` (H1–H4).

**Önce oku:**
- `docs/KARARLAR.md`
- `docs/gorevler/10-rapor.md`: widget çerçevesi, ayar alt sayfası ve seçeneklerin nasıl yapıldığı.
- `core/model/HomeLayout.kt`, `Settings.kt`
- `core/data/HomeRepository.kt`, `SettingsRepository.kt`, `BackupRepository.kt`, `db/*`
- `feature/home/widget/*`
- `feature/home/ui/HomeScreen.kt`, `HomeMenus.kt`
- `feature/home/vm/HomeViewModel.kt`, `feature/home/platform/HomePlatformHelpers.kt`, `feature/home/di/HomeModule.kt`
- `feature/settings/ui/SettingsScreen.kt`, `WallpaperStyleScreen.kt`, `feature/settings/vm/SettingsViewModel.kt`
- `feature/search/provider/WebSearchProvider.kt`: internet önerileri
- `app/src/main/AndroidManifest.xml`
- `app/src/test/.../EkranGoruntusuTest.kt`

## H1. "Bir bakışta" widget olur
- **Bugünkü durum:**
  - Ana ekranın en üstündeki sabit "Pazartesi, 14 Aralık / Alarm 18:00" başlığı bir widget değil, `Settings` içindeki "Bir bakışta" anahtarına bağlı.
  - Bu yüzden kullanıcı onu kaldıramıyor.
  - Başlık ve anahtar kalkar.
- **Yeni widget:** `WidgetKind.GLANCE`, varsayılan boyut 4×1, sınırlar 4×1 – 4×2.
  - Büyük tarih: 26 sp SemiBold.
  - Altında tek satır: alarm ("⏰ 18:00") ve isteğe bağlı hava ("14°").
  - Duvar kâğıdı üstünde zemin yoktur, etiket gölgesi kuralı geçerlidir.
  - Okunurluk için `WallpaperLabel` benzeri iki katmanlı gölge kullanılır.
- **⚙ ayarları:**
  - Alarmı göster (açık)
  - Havayı göster (kapalı; açarken H5 bildirimi çıkar)
  - Tarih biçimi: "Pazartesi, 14 Aralık" / "14 Ara Pzt"
- **Taşıma (migration):** Mevcut kullanıcıda "Bir bakışta" açıksa, ilk açılışta ilk sayfanın en üst satırına 4×1 GLANCE widget'ı eklenir.
  - Yer yoksa var olan yeniden yerleşim (reflow) kuralı uygulanır.
  - Bu bir kez çalışır (bir bayrakla).
  - Settings alanı okunmaya devam edebilir ama arayüzden kalkar.

## H2. Simge köşesi ayarı, arayüz köşesinin altında
- "Duvar kâğıdı ve stil" sayfasında bir "Köşeler" grubu olur.
  - Önce var olan "Arayüz köşeleri" kaydırıcısı gelir.
  - Hemen altında "Uygulama simgesi köşeleri" kaydırıcısı gelir: var olan `iconCornerPercent`, Kare – Daire.
- **Bugünkü sorun:** Simge köşesi kaydırıcısı yalnızca `iconShape == ROUNDED` iken görünüyor.
  - **Yeni kural:** Kaydırıcı her zaman görünür.
  - Şekil ROUNDED değilken kaydırıcıya dokunulursa şekil ROUNDED'a geçer ve değer uygulanır.
- **Önizleme:** Kaydırıcının altında 4 canlı simge önizlemesi (48 dp) yer alır.
  - Değerler 0, 16, 32, 50.
  - Seçili değere en yakın olan `vurgu` renkli olur.
- Simge stili bölümündeki eski köşe satırı kalkar; tekrar etmesin.

## H3. Yeni widget'lar
Hepsi widget çerçevesi, ⚙ ayarları ve boyutlandırmayla çalışır. Ayarlar şimdilik az olsun.

| Widget | `WidgetKind` | Varsayılan boyut | Sınırlar | İçerik | ⚙ ayarları |
|---|---|---|---|---|---|
| Hava durumu | `WEATHER` | 2×2 | 2×1 – 4×2 | Büyük sıcaklık, durum simgesi, durum metni, en yüksek/düşük, şehir; 4×2'de 5 saatlik şerit | Birim °C/°F |
| Fotoğraf | `PHOTO` | 2×2 | 2×2 – 4×3 | Seçilen fotoğraflardan biri; günde bir değişir. Mümkünse "Bir yıl önce bugün" etiketi (EXIF/MediaStore tarihi) | "Fotoğrafları seç" (sistem fotoğraf seçici, çoklu seçim; kopyaları `filesDir`'e küçültülerek alınır), Kenar boşluğu yok / var |
| Takvim ay | `CALENDAR_MONTH` | 4×2 | 4×2 – 4×3 | Ay adı ve yıl, Pzt ile başlayan hafta, bugün `vurgu` hapında, etkinlik olan günlerde nokta (var olan takvim izni ve kaynağı) | Yok |
| Not | `NOTE` | 4×1 | 2×1 – 4×2 | Tek not. Dokununca yerinde düzenleme ya da küçük alt sayfa. Sağda + düğmesi | Yok |
| Zamanlayıcı | `TIMER` | 2×1 | 2×1 – 2×2 | Odak sayacı (varsayılan 25 dk). Oynat/duraklat, uzun basınca sıfırla | Süre: 15 / 25 / 45 / 60 dk |
| Depolama | `STORAGE` | 2×1 | 2×1 – 2×1 | `StatFs` ile kullanılan/toplam ve ilerleme çubuğu | Yok |

- **Takvim izni:** Takvim izni yoksa widget içinde "İzin ver" düğmesi çıkar.
- **Zamanlayıcı bitince:**
  - Kısa titreşim olur ve bir bildirim gösterilir.
  - Bildirim izni yoksa izin istenir.
  - Süre `AlarmManager` ile değil, bitiş anı saklanarak hesaplanır. Böylece uygulama kapansa da ekrana dönünce doğru kalan süre gösterilir.
  - Bildirim için `AlarmManager.setExactAndAllowWhileIdle` gerekmiyorsa `setAndAllowWhileIdle` yeterli; yeni izin ekleme.

### Hava durumu ayrıntısı
- **Kaynak:** Open-Meteo `https://api.open-meteo.com/v1/forecast`.
  - Anahtar gerekmez.
  - İstenen alanlar: `latitude`, `longitude`, `current=temperature_2m,weather_code`, `daily=temperature_2m_max,temperature_2m_min`, `hourly=temperature_2m,weather_code`, `forecast_days=1`, `timezone=auto`.
  - Veri lisansı CC BY 4.0. Ayarlar › Hakkında'ya "Hava verisi: Open-Meteo.com" atfı eklenir.
- **Şehir adı:** `Geocoder` ile alınır. Başarısızsa boş kalır.
- **Konum:**
  - `ACCESS_COARSE_LOCATION` kullanılır.
  - Son bilinen konum alınır; yoksa tek seferlik bir güncelleme istenir.
  - Koordinat 2 ondalık basamağa yuvarlanır (gizlilik).
- **Yenileme:**
  - En çok 30 dakikada bir, yalnızca widget görünürken.
  - Son veri `filesDir`'de önbelleğe alınır.
  - Çevrimdışıyken son veri soluk gösterilir ve altında "Güncellenemedi" yazar.
- **Kod yapısı:**
  - Ayrıştırma (parse) saf fonksiyonla yapılır ve birim testlidir.
  - WMO hava kodları Türkçe/İngilizce metne ve simgeye eşlenir. Simgeler var olan ikon setinden seçilir; yoksa basit vektör çizilir.

## H5. İnternete çıkan özellikler kullanıcıya haber verir (kullanıcı isteği)
Kullanıcı, internete çıkan her özelliğin önceden haber vermesini istedi.

- **Ortak bileşen:** `NetworkNoticeSheet`, RubyBottomSheet tabanlı bir alt sayfa.
  - Başlık: "Bu özellik internete çıkar".
  - Gövde, özelliğe göre değişir. Hava için: "Hava durumu için yaklaşık konumun (yaklaşık 1 km) Open-Meteo'ya gönderilir. Hesap ya da kimlik gönderilmez. Bu ayarı istediğin zaman kapatabilirsin."
  - Düğmeler: "Vazgeç" ve "Devam et".
  - "Devam et"ten sonra gerekiyorsa sistem izni (konum) istenir.
- **Ne zaman çıkar:**
  - Hava durumu widget'ı eklenirken.
  - "Bir bakışta"da "Havayı göster" açılırken.
  - Aramada internet önerileri ilk kez açılırken: "Yazdıkların öneri için Google/DuckDuckGo'ya gönderilir." Bu var olan özellik; şu an haber vermiyorsa ekle.
  - Her özellik için bir kez onaylanır ve onay `Settings`'te saklanır.
- **Ayarlar › Gizlilik:**
  - Yeni "İnternete çıkan özellikler" listesi: Hava durumu, Arama önerileri, Güncelleme denetimi (var olan GitHub sürüm denetimi).
  - Her satırda kısa açıklama ve aç/kapa anahtarı yer alır.
  - Kapatılan özellik internete hiç çıkmaz. Hava widget'ı bu durumda "İnternet kapalı" boş durumunu gösterir.
- **Manifest:** İnternet izni zaten var. `ACCESS_COARSE_LOCATION` eklenir; FINE eklenmez.

## H4. Widget ekle listesi
- Var olan widget seçiciye (`WidgetPickerSheet.kt`) yeni widget'lar eklenir.
  - Her satırda simge, ad, kısa açıklama ve sağda boyut yer alır.
- Sıralama:
  1. Bir bakışta
  2. Saat
  3. Hava durumu
  4. Fotoğraf
  5. Takvim (ay)
  6. Ajanda
  7. Müzik
  8. Pil
  9. Not
  10. Zamanlayıcı
  11. Depolama
  12. Hızlı
  13. Kişiler
- Dokununca ilk boş yere eklenir (var olan yol). Hava için önce H5 bildirimi çıkar.

## Testler ve ekran görüntüleri
- **Birim testleri:**
  - Open-Meteo JSON ayrıştırma (örnek JSON'u test kaynağı olarak ekle)
  - WMO kod eşleme
  - Zamanlayıcının kalan süre hesabı
  - Ay ızgarası üretimi: Aralık 2026, Pzt başlangıç, 31 gün
  - GLANCE taşıması (bir kez, yer yoksa kayma)
  - Ağ özelliği kapalıyken hava kaynağının istek atmaması
- **Ekran görüntüleri:** Numaralandırma 105'ten başlar.

  | No | Ekran |
  |---|---|
  | 105 | H1, Bir bakışta widget'ı ve çerçeve |
  | 106 | H2, köşeler grubu |
  | 107 | H3, yeni widget'lar ana ekranda (sahte verilerle) |
  | 108 | H4, widget ekle |
  | 109 | H5, hava internet bildirimi |
  | 110 | Ayarlar › Gizlilik › İnternete çıkan özellikler |
  | 111 | Hava 4×2 saatlik şerit |
  | 112 | Açık temada yeni widget'lar |

## Bitince
`docs/gorevler/11-rapor.md` dosyasına kısa bir rapor yaz:
- değişen dosyalar
- verdiğin kararlar
- emin olmadığın yerler
- Claude'un derleme sonrası bakması gereken noktalar

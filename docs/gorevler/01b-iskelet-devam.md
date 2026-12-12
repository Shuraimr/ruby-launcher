# Görev 01b — İskeletin devamı (2026-12-12)

**Kabuk komutları KAPALI.** Komut çalıştırma, derleme yapma. Yalnızca dosya oku/yaz.

Görev 01'i (`docs/gorevler/01-iskelet.md`) önceki ajan yarıda bıraktı (kota). Şunlar **bitti, Claude derliyor**:
`build-logic/`, `settings.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`, `core/model`, `core/designsystem`, `core/platform`, `core/data`.

## Senin işin
Brifin kalan bölümlerini yaz: **feature:home, feature:drawer, feature:search, feature:settings, app, metinler (strings.xml), birim testi (search puanlama)** ve sonunda `docs/gorevler/01-iskelet-rapor.md`.

## Kurallar
- Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `docs/gorevler/01-iskelet.md` (tasarım ve davranış ayrıntıları orada), sonra core modüllerinin **public API'lerini** (sınıf/fonksiyon imzaları). Var olan API'yi kullan, aynısını yeniden yazma.
- `core/*` ve `build-logic/` dosyalarını **değiştirme** (Claude orada derleme hatası düzeltiyor). Bir core API'si eksikse yeni dosyada ekleme yapmak yerine raporda "core'a eklenmeli: ..." diye yaz ve feature tarafında geçici olarak yerel bir çözüm kullan.
- Modül derleme dosyaları build-logic eklentilerini kullanır (`ruby.android.feature`, `ruby.android.application`). Eklenti adları `gradle/libs.versions.toml` `[plugins]` bölümünde.
- Feature modülleri birbirini import etmez; birleştirme `app` içinde.
- Yeni kütüphane yok. Yorumlar önce İngilizce sonra Türkçe, "neden"i anlatır.
- Arayüz metinleri `strings.xml` (varsayılan İngilizce, `values-tr` Türkçe); her feature kendi `res/values` dosyasını tutar.

## Tasarım güncellemesi (2026-12-12, onaylı; 01-iskelet.md ile çelişirse BU geçerli)

Yeni tasarım: Figma `Bf4YZWhL8XfzEUx6H5ErfY`, sayfa "29 · RUBY başlatıcı (rubychat dili)". Ekran görüntüleri yok; ölçüler aşağıda.
Renk token'ları ve duvar kâğıdı **core'daki hâliyle kalır** (değiştirme).

### Ortak: tek yüzen alt panel (`feature:home` içinde ya da app'te; core'a dokunma)
- Ekranın altında, kenarlardan 12 dp içeride, gezinme çubuğu boşluğunun (WindowInsets.navigationBars) 8 dp üstünde.
- Zemin `yuzey1`, köşe 28 dp, 1 dp `kenar` çizgisi (alfa ~0.6), düz gölge (elevation ~6 dp). Bulanıklık ve gradyan YOK.
- İç boşluk 12 dp, katlar arası 10 dp. **Üst kat: dock** (en çok 5 uygulama, 56 dp simge, ETİKETSİZ, `SpaceBetween`, yatay iç boşluk 6 dp). **Alt kat: arama hapı** 48 dp, `yuzey3`, solda arama simgesi, metin "Uygulama, kişi, ayar ara" (`yazi2`), sağda sesli arama simgesi yalnız `RecognizerIntent.ACTION_WEB_SEARCH` ya da `ACTION_VOICE_COMMAND` çözülebiliyorsa (yoksa hiç görünmez).
- Var olan `RubySearchBar` 56 dp ise ona yeni parametre ekleme; panel içinde kendi 48 dp hapını yerelde yaz (raporda "core'a taşınmalı" de).

### feature:home (01'deki "Ana ekran" yerine)
- **Tek sayfa.** `HorizontalPager` ve sayfa göstergesi YOK. Veri modelindeki `page` alanı 0 kullanılır.
- Üst sol (durum çubuğunun altı + 36 dp, sol 24 dp): **bir bakışta**: tarih `EEEE, d MMMM` 24 sp SemiBold `yazi`; altında sıradaki alarm `AlarmManager.getNextAlarmClock()` varsa "Alarm 07:30" 14 sp `yazi2` (yoksa satır yok). Tarihe dokun → takvim uygulaması (`CATEGORY_APP_CALENDAR`), alarma dokun → `AlarmClock.ACTION_SHOW_ALARMS`. Dakikada bir değil, gün/alarm değişince güncelle (`ACTION_DATE_CHANGED`, `ACTION_NEXT_ALARM_CLOCK_CHANGED`). 76 sp saat widget'ı YOK.
- **Izgara:** `gridColumns` sütun, en çok 4 satır, panelin 20 dp üstünden yukarı doğru dizilir (başparmak bölgesi; boş satırlar üstte kalır). Hücre 80×86 dp (`AppIcon`).
- **Dock = veritabanındaki dock öğeleri**; ızgarada dock'taki bir uygulama tekrar gösterilmez.
- İlk kurulum dock'u: core'daki varsayılan 4 uygulama aynen (5. yer boş kalabilir).
- **Simgeye uzun bas** → simge karartmanın üstünde kalır, menü simgenin üstünde açılır (yer yoksa altında), ekrana sığar: genişlik 264 dp, `yuzey2`, köşe 20 dp, 1 dp `kenar`. Üstte uygulama kısayolları (her biri 48 dp satır: 32 dp kısayol simgesi + 15 sp metin; en çok 4). Ayraç (1 dp `kenar`). Altta 3 eşit düğme (60 dp yükseklik, simge + 12 sp `yazi2` etiket): **Bilgi**, **Ekrandan al**, **Kaldır** (sistem uygulamasıysa `FLAG_SYSTEM` → "Kaldır" yerine "Devre dışı" ve uygulama bilgisine gider). Karartma: `zemin` rengi alfa 0.72, düz.
- **Boş alana uzun bas** → dokunulan yerde aynı menü stili (248 dp): **Duvar kâğıdı ve renk** (`Intent.ACTION_SET_WALLPAPER` seçici), **Başlatıcı ayarları**. Widget satırı YOK (henüz yok; yarım özellik koyma). Karartma alfa 0.5. Bu, 01'deki "düzenleme sayfası"nın yerine geçer.
- Klasör kartı: 01'deki gibi (veri modelinde klasör varsa açılır). Hareketler, ana ekran tuşu ve geri davranışı 01'deki gibi.

### feature:drawer (01'deki "Çekmece" yerine)
- Ana ekranın üstünde parmağı takip eden tam ekran katman (`AnchoredDraggable`), zemin `yuzey1` (opak). Aşağı kaydırınca (liste en üstteyken) kapanır.
- Üstte başlık satırı 52 dp: "Uygulamalar" 20 sp SemiBold, sağda 44 dp ayarlar düğmesi (→ Ayarlar). İş profili varsa başlığın altında "Kişisel · İş" sekmesi, yoksa hiç görünmez.
- A–Z ızgara (Türkçe `Collator`), sol 12 dp; sağda **harf kaydırıcı** 44 dp genişlik: yalnız listede bulunan harfler, 26 dp satır, etkin harf `ton` hap + `tonUstu` SemiBold, diğerleri `yazi2`. Kaydırıcının alanına `Modifier.systemGestureExclusion()` ver ki sistem geri hareketi onu yutmasın.
- **Çekmecede ayrı süzme alanı YOK.** Altta ana ekrandaki panelin yalnız arama katı aynı yerde durur (zemin `yuzey2`); dokununca birleşik arama açılır (tek arama ilkesi).
- Simgeye uzun bas → aynı menü; "Ekrandan al" yerine **"Ana ekrana ekle"** (ilk boş hücre; doluysa düğme pasif değil, gizli).

### feature:search (01'deki "Arama"ya ek)
- Arama katmanı zemini `yuzey1` (opak). Panel yalnız arama katıyla klavyenin 8 dp üstünde (`imePadding`); arama hapında yazı `yazi`, sağda temizle (×) düğmesi 44 dp.
- Sonuçlar panelin 12 dp üstünden **yukarı doğru** dizilir (`LazyColumn(reverseLayout = true)` ya da `Arrangement.Bottom`): en altta **UYGULAMALAR** (yatay satır, `AppIcon`; ilk sonuç `yuzey3` 16 dp köşeli zeminle vurgulu = klavyede "ara" bunu açar), üstünde **WEB** kartı ("“sorgu” için web’de ara" + dışarı ok simgesi). Bölüm başlıkları 12 sp SemiBold `yazi2`, harf aralığı %4, kartlar `yuzey2` köşe 20 dp, satır 56 dp.
- Kişiler ve Ayarlar sağlayıcıları bu görevde YOK (CHECKLIST'te sonra); arayüzleri ve bölüm başlığı mekanizması yeni sağlayıcıyı tek sınıf + Koin satırıyla eklemeye hazır olsun.
- Sonuç yoksa yalnız Web kartı kalır.

### Değişmeyenler
Ayarlar ekranı, app, metinler, birim test ve rapor 01'deki gibi. Ayarlara ek satır gerekmez.

# Görev 07: Düzenleme modu, küçük klasör, perdesiz açık klasör, Ara'ya uzun basma (2026-12-14)

**Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls, find, grep, gradle dahil); dosyaları yalnızca dosya araçlarınla oku ve yaz. Derlemeyi, testleri ve ekran görüntülerini Claude çalıştırır. Çalışma alanının dışına çıkma.
**Yeni kütüphane YOK.** Kod yorumları önce İngilizce sonra Türkçe yazılır ve "neden"i anlatır. Arayüz metinleri `values` (en) ve `values-tr` dosyalarına girer.
**Görsel dil:** Var olan RUBY token'larını (`RubyTheme.colors/corners/motion`) ve bileşenlerini kullan. Neon, parlama, gradyan ya da yeni renk EKLEME (kullanıcı yasakladı). Animasyonlar `RubyTheme.motion` üzerinden gider; animasyon kapalıysa geçişler anında olur.

Önce oku:
- `CLAUDE.md`, `docs/MIMARI.md`, `docs/KARARLAR.md`
- `docs/referans/hyperos/*.png`: kullanıcının referans ekran görüntüleri. Birebir kopyalama, RUBY diline uyarla.
- `docs/tasarim/v5-duzenleme-klasor.png`: onaylı Figma tasarımı (D1–D4).
- `feature/home/ui/HomeScreen.kt`, `HomeMenus.kt`, `HomeFloatingPanel.kt`, `HomeSearchPagePill.kt`, `FolderContainerTransform.kt`, `HomeDragState.kt`, `HomeDragOverlay.kt`
- `feature/home/vm/HomeViewModel.kt`, `core/data/HomeRepository.kt`, `core/data/UsageCounter.kt`, `core/model/HomeLayout.kt`, `core/model/Settings.kt`, `core/data/SettingsRepository.kt`, `core/data/BackupRepository.kt`
- `app/.../RubyRoot.kt` (ayar sayfalarına gidiş)
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`

## Neden
Kullanıcı telefonundaki HyperOS'ta gördüğü düzenleme modunu ve klasörleri istiyor. Kendi sözleri:
- "basılı tutunca o menünün bu şekilde açılmasını istiyorum"
- "klasörleride bu görüntüdekine benzer tasarla eski büyük klasörlerinde bu şekil hallerini desteklicen tabi ama normal klasörler daha küçük olabilmeli"

Ayrıca "Ara" hapına basılı tutunca son kullanılan 4 uygulama klasör gibi açılsın istiyor. Dock artık kapsız ve 5'li (v5 A, kodda hazır); ona dokunma.

## D1. Boş alana uzun basma = düzenleme modu
Bugünkü `HomeEmptySpaceMenuOverlay` açılır menüsü kalkar; yerine tam ekran düzenleme modu gelir.

- **Giriş ve çıkış:** Boş alana uzun basınca hafif titreşim olur ve mod açılır. "Tamamlandı" düğmesi, geri tuşu ya da ana ekran tuşu modu kapatır.
  - `layoutLocked` açıksa mod açılmaz; bugünkü kilit davranışı neyse o kalır.
- **Gizlenenler:** Dock ve "Ara" hapı solup aşağı kayarak gizlenir.
  - Yerlerine ortada sayfa noktaları gelir: etkin nokta 16×6 dp `yazi`, diğerleri 6 dp `yazi` %40.
  - Altta 4 yuvarlak düğme vardır: 60 dp daire, `yuzey2` %88, 24 dp simge; altında 12 sp Medium `yazi` etiket.
- **Altı düğmenin işlevi:**

  | Düğme | Simge | Ne açar |
  |---|---|---|
  | Duvar kâğıdı | Wallpaper | Bugünkü `onWallpaper` |
  | Efektler | Speed | Ayarlar'daki animasyon ve hareket hissi ayarları (Animasyon hızı satırının bulunduğu sayfa). Ayrı bir sayfa yoksa Ayarlar ana sayfası. |
  | Widget'lar | Widgets | Bugünkü `onAddWidget` alt sayfası |
  | Ayarlar | Settings | Bugünkü `onSettings` |

- **Sağ üst:** "Tamamlandı" hap düğmesi vardır: zemin `vurgu`, yazı `vurguUstu`, 14 sp Medium, iç boşluk 20×10 dp, durum çubuğunun altında.
- **Izgara:** Her boş hücre çerçeveli gösterilir.
  - Çerçeve simge rozeti boyunda, `iconCornerPercent` köşeli, zemin `yazi` %5, 1,5 dp `yazi` %30.
  - Hücreler mod açılırken kısa bir solmayla belirir.
- **Seçim:** Her öğenin sağ üst köşesinde 22 dp seçim dairesi bulunur. Bu kural uygulamalar, klasörler ve widget'lar için geçerlidir.
  - Seçili değilken: zemin `yazi` %20, 1,5 dp `yazi` %80 çerçeve.
  - Seçiliyken: zemin `vurgu` ve içinde `vurguUstu` renkli Check simgesi.
  - Öğeye dokunmak seçimi açıp kapatır; düzenleme modunda uygulama açılmaz.
- **Toplu kaldırma:** En az bir öğe seçiliyken alttaki 4 düğmenin yerine (aynı yükseklikte) tek bir hap gelir: "Ana ekrandan kaldır (n)" (`kritik` renk).
  - Hap seçilenleri var olan kaldırma yoluyla kaldırır, sonra seçimi temizler.
  - Toplu taşıma bu görevde YOK.
- **Sürükleme:** Düzenleme modunda da uzun basıp sürükleme çalışır (var olan `HomeDragState`).
- **Kaldırılan menü satırları:** Eski menüdeki "Düzeni kilitle" satırı kalkar; bu ayar Ayarlar › Ana ekran'da zaten var. Artık kullanılmayan string ve parametreleri temizle.

## D2. Küçük (1×1) klasör görünümü
Klasör boyutlandırma (`resizeFolder`, `GridFolderIconCell` / `GridFolderBoxCell`) zaten var. Bu bölümde yalnızca 1×1 görünümü değişir; büyük klasör olduğu gibi kalır.

- **Görünüm:** 1×1 klasör simge rozeti boyunda, `iconCornerPercent` köşeli bir karedir.
  - Zemin `yuzey3` %55, 1 dp `yazi` %10 çerçeve; arkadaki duvar kâğıdı yarı saydam görünür.
  - İçinde 2×2 mini simge vardır (ilk 4 uygulama). Kenar ve ara boşlukları HyperOS görüntüsü 2'deki oranlara benzer; altında klasör adı yer alır.
- **Boyut seçimi:** Klasöre uzun basınca açılan menüde (`HomeFolderMenuOverlay`) iki seçenekli bir segment olur: "Boyut: Küçük / Büyük".
  - Bugün boyut başka bir yoldan değişiyorsa ona bağla, tekrar etme.
  - Yeni klasörün varsayılanı Küçük (1×1) olur.

## D3. Açık klasör: perdesiz
- **Kaldırılanlar:** Arka plan karartması (perde) ve kart zemini kalkar; duvar kâğıdı olduğu gibi görünür.
  - Ana ekran öğeleri (ızgara, dock, hap) tamamen solar; yalnızca klasör içeriği kalır.
- **Yerleşim:** Solda büyük başlık (36 sp Regular `yazi`, sol kenar 36 dp) ve altında 4 sütunlu simge ızgarası vardır.
  - Simgeler ana ekranla aynı stil ve boyutta, etiketlidir.
  - Ana ekranda etiket kapalı olsa bile burada etiket gösterilir.
  - Ekranın dikey ortasına yakın konum, HyperOS görüntüsü 3'teki gibidir.
- **Etkileşim:** Başlığa dokununca var olan ad düzenleme açılır. Boşluğa dokunmak ya da geri tuşu klasörü kapatır.
- **Animasyon:** Açılış ve kapanış var olan `FolderContainerTransform` kap dönüşümüyle olur: küçük kareden büyür, kapanırken ona geri küçülür. Dönüşüm sırasında kartın zemini yok, yalnızca içerik ölçeklenir.
- **Okunurluk:** Açık duvar kâğıtlarında yazı okunmayabilir. Bu durumda başlık ve etiketlere çok hafif bir gölge ekle (`Shadow`, siyah %35, 4 dp bulanıklık). Parlama değil, yalnızca okunurluk için.

## D4. "Ara" hapına uzun basma = son 4 uygulama
Bugün uzun basış sesli aramayı açıyor; artık son kullanılan 4 uygulamayı gösteren kartı açacak. Sesli arama, arama yüzeyindeki mikrofon simgesinden açılmaya devam eder.

- **Açılış:** Hap, kap dönüşümüyle (`FolderContainerTransform` kalıbı) hapın tam üstüne açılan bir karta büyür; hafif titreşim olur.
  - Kart genişliği ekran eksi 2×24 dp, köşesi 28 dp, zemini `yuzey2` %94, çerçevesi 1 dp `kenar` %60.
  - Kartın tepesinde "Son kullanılanlar" başlığı (13 sp Medium `yazi2`), altında 4 etiketli simge vardır.
- **İçerik:** Liste `UsageCounter.lastLaunchedAt` değerine göre en yeniden eskiye sıralanır.
  - Gizli uygulamalar, RUBY'nin kendisi ve dock'taki uygulamalar listeye girmez.
  - 4'ten az uygulama varsa olanlar gösterilir; hiç yoksa "Henüz uygulama açmadın" satırı çıkar.
- **Kart açıkken:** Hap gizlenir; ızgara ve widget'lar %35'e solar.
- **Etkileşim:** Simgeye dokunmak uygulamayı açar (var olan açılış yolu, kullanım kaydı dahil) ve kartı kapatır. Dışarı dokunmak ya da geri tuşu kartı haptan geri küçülterek kapatır.

## Testler ve ekran görüntüleri
- **Birim testi:** "Son kullanılan 4" seçim mantığını saf bir fonksiyona çıkar ve test et: sıralama, gizli ve dock'taki uygulamaların düşmesi, 4 sınırı.
- **Ekran görüntüleri:** `EkranGoruntusuTest.kt`'ye şunları ekle:
  - D1 düzenleme modu (seçim yok ve 2 öğe seçili)
  - D2 küçük klasörlü ana ekran
  - D3 açık klasör
  - D4 son kullanılanlar kartı
  - D1 ve D3'ün açık tema hâlleri
  - Var olan ekran görüntüsü numaralandırmasını sürdür.
- **Düzeltilecek testler:** Kaldırılan menü yüzünden kırılan testleri güncelle.

## Bitince
`docs/gorevler/07-rapor.md` dosyasına kısa bir rapor yaz. Raporda şunlar olsun:
- değişen dosyalar
- verdiğin kararlar
- yapamadığın ya da emin olmadığın yerler
- Claude'un derleme sonrası bakması gereken noktalar

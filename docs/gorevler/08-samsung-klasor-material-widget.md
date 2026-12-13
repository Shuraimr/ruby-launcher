# Görev 08: Samsung tarzı klasör, Material widget'lar, uzaklaşan düzenleme modu, Ara'ya basılı tut-kaydır-bırak (2026-12-14)

**Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls/find/grep/gradle dahil). Dosyaları yalnızca dosya araçlarınla oku ve yaz. Derlemeyi, testleri ve ekran görüntülerini Claude çalıştırır.
**Yeni kütüphane YOK.**
**Yorum ve metin dili:** Kod yorumları önce İngilizce, sonra Türkçe yazılır ve "neden"i anlatır. Arayüz metinleri `values` (en) ve `values-tr` dosyalarına girer.
**Görsel dil:**
- Var olan RUBY token'larını kullan (`RubyTheme.colors/corners/motion`).
- Neon, parlama, gradyan ve yeni renk YOK.
- Animasyonlar `RubyTheme.motion` yaylarıyla yapılır; animasyon kapalıysa geçişler anında olur.

## Önce oku
- `docs/tasarim/v6-klasor-widget-duzenleme.png`: ONAYLI tasarım, F1–F4. Kullanıcı onayladı; buna birebir uy.
- `docs/gorevler/07-duzenleme-klasor.md` ve `07-rapor.md`: bir önceki tur. Bu görev 07'nin üstüne düzeltmedir.
- Ana ekran arayüzü: `feature/home/ui/HomeScreen.kt`, `HomeEditMode.kt`, `HomeMenus.kt` (`HomeFolderOverlay`, `HomeFolderMenuOverlay`), `FolderContainerTransform.kt`, `RecentAppsOverlay.kt`, `HomeSearchPagePill.kt`, `HomeDragOverlay.kt`, `HomeFloatingPanel.kt`.
- Widget'lar: `feature/home/widget/*.kt`.
- Durum ve veri: `feature/home/vm/HomeViewModel.kt`, `core/designsystem/component/AppIcon.kt`.
- Testler: `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`.

## Kullanıcının şikâyetleri (kendi sözleri)
- "klasör ve uzaktan bakışlı düzenleme modu boktan kodlanmış; düzenleme modunda biraz uzaklaşsın uygulamalar"
- "hem düzenleme hem normal modda en alt satırdaki uygulamaların yazıları okunmuyor"
- "klasör açılışını oldukça yanlış anlamışsın; klasörlerin duruşu da berbat ötesi; samsunga benzetebilirsin"
- "şu anki klasör açılışı neredeyse buglu: açılmadan önce arka planı var, açılırken bir anda arka planı yok oluyor ve uygulamalar bir anda büyüyor"
- "widget'ları da Material yap, daha çok Material animasyonu"
- "ara tuşuna basılı tutunca üste doğru menü çıkacak; parmağımı bırakmadan en son kullandığım uygulamalar; açmak istediğim uygulamanın üzerinde parmağımı bırakınca açılacak"

## F1. Ana ekran
- **Simge adları:** Ana ekrandaki BÜTÜN simge ve klasör adlarına okunurluk gölgesi ekle: `Shadow(siyah %55, offset 0/1 dp, blur 4 dp)`.
  - Bu kural ızgara, klasör ve düzenleme modu için geçerlidir; açık ve koyu temada her zaman uygulanır.
  - Dock etiketsizdir, ona dokunma.
  - 07'de yalnızca koyu temada açık klasöre eklenmişti; artık her yerde geçerli.
- **Kapalı klasör (Samsung tarzı)**, 1×1 ve 2×2 için:
  - Kutu simge rozeti boyundadır, `iconCornerPercent` köşelidir.
  - Zemin `zemin` %50, çerçeve 1 dp `yazi` %10.
  - İçinde 3×3'e kadar mini simge vardır (ilk 9 uygulama, soldan sağa, yukarıdan aşağı).
    - Mini simge boyu ≈ rozet × 0,23, aralığı ≈ rozet × 0,055, ızgara kutunun içinde ortalı.
    - Mini simgeler gerçek uygulama simgeleridir (`AppIconBadge`, küçük boy).
  - 2×2 (büyük) klasör aynı dili büyük kutuda kullanır: 3×3 mini simge, daha büyük boyda. Altında ad yer alır.
- **Widget'lar (Material 3):**

  | Widget | Görünüm |
  |---|---|
  | **Saat 2×2** | Kart zemini yok. 12 dilimli "çerez" biçimi; `RoundedPolygon` yoksa yuvarlatılmış yıldız `Path` ile çiz. Biçim `ton` renginde, hücreye sığar. Akrep `tonUstu` kalın yuvarlak uçlu, yelkovan `vurgu` ince, ortada `vurgu` nokta. Altında "Cmt 12" gibi kısa tarih (13 sp Medium `yazi`, gölgeli). Saniye yok; dakika değişince yelkovan yayla döner. |
  | **Pil 2×2** | Zemin `ton`, köşe 28. Üstte "Telefon · 35 dk" (12 sp `tonUstu` %80), büyük yüzde (40 sp SemiBold `tonUstu`). Altında 10 dp kalın yuvarlak çubuk: iz `tonUstu` %18, dolgu `vurgu`. Altta varsa kulaklık: ad, 22 sp yüzde, aynı çubuk. Değer değişince çubuk yayla akar. |
  | **Müzik 4×2** | Zemin `yuzey2` %94, köşe 28. Solda 80 dp, köşesi 20 olan kapak. Sağda başlık (17 sp SemiBold) ve sanatçı (13 sp `yazi2`). Altında 6 dp yuvarlak ilerleme çubuğu (iz `yazi` %15, dolgu `vurgu`). Alt sırada düğmeler: karıştır, önceki, BÜYÜK oynat/duraklat (96×48 dp, köşe 20, zemin `vurgu`, simge `vurguUstu`), sonraki, beğen; yan düğmeler 48 dp, zemin `yuzey3`. Oynat ↔ duraklat geçişinde düğme genişliği ve köşesi yayla değişir (M3 Expressive). |

  - Diğer widget'lar (Ajanda, Hızlı, Kişiler, Kompakt müzik) aynı dili kullanır: `yuzey2` %94 kart, köşe 28, tonlu düğmeler. Ölçüleri koru.
  - Basınca widget hafifçe küçülür (0,97, yay).

## F2. Düzenleme modu: sayfa uzaklaşır
07'deki düzenleme modu kalır, ancak şu değişiklikler yapılır:
- **Sayfa küçülmesi:** Mod açılırken o sayfanın bütün içeriği (widget'lar, simgeler, klasörler) yay animasyonuyla %84'e küçülür ve hafif yukarı kayar (graphicsLayer scale + translation, merkez sabit).
  - Sayfanın arkasında kart belirir: köşe 32, zemin `yazi` %5, çerçeve 1,5 dp `yazi` %35.
  - Kart sayfa içeriğini sarar ve küçülmeyle eşzamanlı solarak gelir.
- **Yan sayfalar:** Komşu sayfaların kartları kenarlarda görünür: kart arası 14 dp, solda ve sağda birer dilim. Yatay kaydırınca sayfalar arasında geçilir.
  - Son sayfanın sağında "+" bulunan boş bir kart ("Sayfa ekle") gösterilir; var olan sayfa ekleme yolunu kullan, yoksa bu kartı ekleme.
- **Boş hücre çerçeveleri:** 07'deki çerçeveler küçülen sayfanın içinde kalır.
- **Seçim daireleri:** Küçülen öğelerin köşesinde, ölçekten bağımsız olarak 20 dp boyda çizilir.
- **Kalan öğeler:** "Tamamlandı" ve alttaki 4 düğme 07'deki gibi kalır.
- **Çıkış:** Ters yay animasyonuyla %100'e dönülür.

## F3. Açık klasör: Samsung tarzı kart
07'deki perdesiz "solda büyük başlık" düzeni KALDIRILIR.
- **Kart:**
  - Ekranın ortasında yer alır; yatay kenar boşluğu 24 dp, köşe 32, zemin `yuzey2` %95.
  - Kartın içinde:
    - üstte ortalı başlık: 20 sp SemiBold `yazi`; dokununca ad düzenleme açılır.
    - altında 4 sütunlu, etiketli simge ızgarası.
    - en altta ortalı "+ Uygulama ekle" hapı: zemin `yuzey3`, 14 sp Medium. Var olan klasöre uygulama ekleme yolunu kullan; yoksa çekmeceden seçici açan basit bir yol ekle.
  - Simge çoksa kart içi kaydırılır; kartın en çok yüksekliği ekranın %70'idir.
- **Arka plan:** `zemin` %60 perde. Perdenin opaklığı açılış ilerlemesiyle 0'dan 0,6'ya DOĞRUSAL bağlıdır.
- **Açılış animasyonu:** Bu bölüm hatanın asıl düzeltmesidir.
  - Kapalı klasör kutusundan karta tek bir kap dönüşümü yapılır. Tek bir `progress` (0→1, yay) şunların hepsini sürer:
    - kartın sınırları kutudan karta enterpolasyonla geçer.
    - köşe rozet köşesinden 32'ye geçer.
    - zemin rengi kutu zemininden (`zemin` %50) kart zeminine (`yuzey2` %95) geçer.
    - perde opaklığı 0'dan 0,6'ya çıkar.
    - kapalı kutudaki 3×3 mini simgeler, kart içindeki gerçek simge konumlarına doğru büyüyerek kayar (paylaşılan öğe hissi). Bu zorsa mini simgeler ilk %40'ta söner, kart içeriği %30'dan itibaren 0,92 → 1 ölçekle belirir.
  - Hiçbir katman bir anda görünmez ya da kaybolmaz; her şey aynı `progress`'e bağlıdır.
  - Kapanış aynı yolun tersidir: kart kutuya küçülür, perde kalkar.
  - Kapanış bitene kadar ızgaradaki klasör kutusu gizli kalır (çift görüntü olmaz). Bitince kutu görünür.
  - Ana ekran öğeleri açılırken SÖNMEZ; yalnızca perdenin altında kalırlar.
  - Animasyon kapalıysa kart anında açılıp kapanır.
- **Kapatma:** Dışarı dokunmak ya da geri tuşu klasörü kapatır.

## F4. Ara hapı: basılı tut, kaydır, bırak
07'deki "Son kullanılanlar" kartı (`RecentAppsOverlay`) KALDIRILIR. Yerine aynı veriyle (`UsageSnapshot.topRecent`, 5 uygulama) dikey bir menü gelir.
- **Kısa dokunuş:** Aramayı açar; bu davranış değişmez.
- **Basılı tutma (uzun basış eşiği):** Hafif titreşim olur, hap `ton` rengine geçer ve hapın üstünde menü yayla büyüyerek açılır.
  - Menünün alt kenarı hapın 12 dp üstündedir; menü haptan yukarı doğru açılır (transformOrigin alt-orta).
  - Menü 240 dp genişlikte ve yatayda hapla ortalıdır; köşe 24, zemin `yuzey2` %97, çerçeve 1 dp `kenar` %60.
  - Tepede "Son kullanılanlar" (12 sp Medium `yazi2`) yer alır. Altında 5 satır vardır: 40 dp simge ve ad (15 sp Medium). Satır yüksekliği 52 dp, köşe 16.
  - Satırlar en yeni en altta olacak şekilde dizilir: en yeni uygulama parmağa, yani hapa en yakın satırdadır.
- **Parmak kalkmadan kaydırma:**
  - Hareket, aynı pointer olayında izlenir (`awaitPointerEventScope`, uzun basıştan sonra sürüklemeyi bırakma).
  - Parmağın altındaki satır vurgulanır: zemin `ton` %90, yazı `tonUstu`.
  - Satır değişince hafif titreşim olur (`rememberRubyHaptics`).
- **Bırakma:**
  - Parmak bir satırın üstündeyken bırakılırsa o uygulama var olan açılış yoluyla (kullanım kaydı dahil) açılır.
  - Menünün dışında bırakılırsa menü kapanır.
  - Parmak hiç kıpırdamadan bırakılırsa menü açık kalır; ardından bir satıra dokunmak uygulamayı açar, dışarı dokunmak menüyü kapatır.
- **Menü açıkken:** Ana ekran içeriği ve dock %35'e söner.
- **Boş durum:** Hiç kullanım yoksa tek satır gösterilir: "Henüz uygulama açmadın".

## Testler ve ekran görüntüleri
- `EkranGoruntusuTest.kt`'yi güncelle:
  - 07'nin 80–86 numaralı görüntülerini yeni tasarıma göre yeniden üret; adlar aynı kalabilir, içerik değişir.
  - Şu görüntüleri ekle:
    - 87: Samsung klasörlü ve Material widget'lı ana ekran
    - 88: düzenleme modu, uzaklaşmış
    - 89: açık klasör kartı
    - 90: Ara menüsü, bir satır vurgulu
    - 91: açık klasör kartı, açık tema
- Kaldırılan bileşenler yüzünden kırılan testleri düzelt.
- `RecentAppsSelectionTest` 5'li sınıra göre güncellenir.

## Bitince
`docs/gorevler/08-rapor.md` dosyasına kısa bir rapor yaz:
- değişen dosyalar
- verdiğin kararlar
- emin olmadığın yerler
- Claude'un derleme sonrası bakması gereken noktalar

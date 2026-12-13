# Görev 06b — Çok amaçlı arama, arama hapı + sayfa göstergesi, çekmece süzgeci (2026-12-13)

**Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls/find/grep/gradle dahil); dosyaları yalnız dosya araçlarınla oku/yaz. Claude derler, testleri ve ekran görüntülerini çalıştırır. Çalışma alanı dışına çıkma.
**Yeni kütüphane YOK.** Ağ isteği `HttpURLConnection` ile (`core/update/UpdateChecker.kt`'deki kalıp). Kod yorumları önce İngilizce sonra Türkçe, "neden"i anlatır. Arayüz metinleri `values` (en) + `values-tr`.
**Görsel dil:** var olan RUBY token'ları ve bileşenleri. Neon, parlama, gradyan, yeni renkler EKLEME (kullanıcı açıkça yasakladı). Köşeler `RubyTheme.corners` (06a), simgeler `AppIcon` (06a'daki `iconStyle`/`iconCornerPercent`).

Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `docs/KARARLAR.md` ("Arama (2026-12-13, kullanıcı)" bölümü), `docs/gorevler/06a-rapor.md`, `feature/search/**`, `feature/home/ui/HomeScreen.kt`, `HomeFloatingPanel.kt`, `FolderContainerTransform.kt` (kap dönüşümü örneği), `feature/home/vm/HomeViewModel.kt`, `feature/drawer/ui/DrawerOverlay.kt`, `feature/drawer/vm/DrawerViewModel.kt`, `feature/settings/ui/SettingsScreen.kt`, `SettingsSubScreens.kt` (var olan arama kaynakları alt sayfası), `vm/SettingsViewModel.kt`, `core/model/Settings.kt`, `core/data/SettingsRepository.kt`, `BackupRepository.kt`, `core/designsystem/component/RubySearchPill.kt`, `app/.../RubyRoot.kt`, `app/src/main/AndroidManifest.xml`, `EkranGoruntusuTest.kt`.

## Neden
Kullanıcı: dock altındaki "Uygulama, kişi, ayar ara" çubuğu "berbat", tamamen kalksın. Yerine dock'un üstünde internette, dosyalarda ve uygulamalarda arayan, çok sağlam ve animasyonlu bir arama. Ayarlarda buna geniş yer. Çekmecede yalnız uygulama aransın. Hap küçük olsun, dokununca büyüsün; sayfa göstergesi niri/DMS tarzı ve hapın İÇİNDE (ayrı satır dikeyde çok yer kaplıyordu).

## 1. Ana ekran: birleşik hap (Figma `197:3028`)
- Dock altındaki arama çubuğu (`RubySearchPill` kullanımı ana ekranda) ve ayrı sayfa noktaları satırı **kalkar**.
- Dock'un hemen üstünde, ortalı tek hap, yükseklik 40 dp, genişlik içeriğe göre (hug). Zemin `yuzey2` %88, 1 dp `kenar` %70, yumuşak gölge, şekil `corners.pill`.
  İçerik soldan: arama simgesi 18 dp `vurgu` · "Ara" (bodyMedium/Medium 15 sp, `yazi`) · 1×16 dp ayraç `kenar` · sayfa noktaları (5 dp, aralık 5 dp, pasif `yazi2` %50, etkin 14×5 dp `vurgu`). Tek sayfada noktalar ve ayraç gizli.
- **Basılı:** "Ara" tarafına parmak değince hap yerinde 40 → 44 dp (yay), zemin `ton`, içerik `tonUstu`, hafif titreşim (`rememberRubyHaptics`).
- **Dokununca:** kap dönüşümüyle tam ekran aramaya açılır (`FolderContainerTransform` kalıbı: arka plan ara dikdörtgende çizilir, köşe hap → `corners.dp(28.dp)`, içerik eşit ölçek; yay sönüm 0.82 sertlik 380, kapanış sönüm 1 sertlik 520). Açılışta "Ara" → "Her yerde ara" ve sağda internet / dosya / mikrofon simgeleri sırayla belirir; ızgara ve dock geri çekilip söner. Kapanış aynı yoldan hapa küçülür. Uzun bas = sesli arama (`AppSystemExtras.launchVoiceSearch`).
- **Sayfa kaydırırken:** "Ara" ve ayraç içeri çekilir (genişlik ve alfa animasyonu), hapın tamamı göstergeye döner: noktalar 6 dp, aralık 7 dp, etkin hap 20 dp ve sürükleme ilerlemesiyle uzayıp (en çok 42 dp) yeni sayfaya akar (niri gibi: önce ön kenar ilerler, sonra arka kenar yetişir; `pagerState.currentPageOffsetFraction`'dan türet). Kaydırma bitince ~350 ms sonra "Ara" geri açılır. Hap boyu dikeyde değişmez, ekran zıplamaz.
- Noktalar bölümüne dokunmak sonraki sayfaya geçer (son sayfada ilk sayfaya), hapı yatay kaydırmak sayfa değiştirir.
- `SwipeUpAction.SEARCH` / `SwipeDownAction.SEARCH` aynı arama yüzeyini (kap dönüşümüyle, haptan) açar.

## 2. Arama yüzeyi (Figma `194:2792` S2–S4)
- Alan altta, klavyenin hemen üstünde (başparmağa yakın); sonuçlar aşağıdan yukarı dizilir (en iyi eşleşme alana en yakın). `windowInsets.ime` ile alan klavyeyle yükselir.
- Alanın üstünde kapsam çipleri, yatay kayar: Tümü · Uygulamalar · Dosyalar · İnternet · Kişiler · Ayarlar. Seçili `ton`/`tonUstu`, diğerleri `kenar` çerçeve.
- **Boş sorgu:** son aramalar (çip, en çok 6, uzun bas = sil), sık açılan 4 uygulama, son dosyalar (izin varsa, 3).
- **Sorgu varken (Tümü):** en iyi eşleşme büyük kart (uygulama + en çok 4 kısayolu); sonra Uygulamalar, Dosyalar, İnternet önerileri, Kişiler, Ayarlar, Hesap makinesi (sıra Ayarlar'dan). Klavyede Enter = en iyi eşleşmeyi aç.
- **Kapsam çipi seçilince:** yalnız o kaynak, daha zengin. Dosyalar'da alt çipler (Görsel, Video, Ses, Belge, İndirilenler) ve satırda tür · klasör · boyut · tarih. Satıra dokun = aç (`ACTION_VIEW` + uygun MIME, `FLAG_GRANT_READ_URI_PERMISSION`), uzun bas = paylaş.
- Aşağı çekince (alan dışında, liste en üstteyken) kapanır, hap dock'a geri küçülür. Geri tuşu da kapatır.
- Sonuçların belirişi: bölümler kendi hızında gelir, yeni satırlar 120 ms solarak ve 8 dp kayarak (animasyon kapalıysa anında).

## 3. Sağlayıcılar (`feature:search`)
- **SearchViewModel düzeltmesi:** bugünkü `combine(perProvider)` bütün sağlayıcıların ilk değerini bekliyor; biri geç kalırsa hiçbir sonuç çıkmıyor. Her sağlayıcı bölümü bağımsız aksın (ör. her akışa `onStart { emit(Section.Loading/empty) }` ya da `merge` + bölüm haritası). Sorgu `debounce` 80 ms (uygulamalar için 0: anında), önceki sorgunun işleri iptal olur.
- **Dosya sağlayıcısı (yeni):** `MediaStore.Files` (`DISPLAY_NAME LIKE ?`, `?` yer tutucusu, Türkçe katlama için sonuçları ayrıca `TurkishNormalizer` ile süz), en çok 30, `DATE_MODIFIED` azalan. İzinler: API 33+ `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`, `READ_MEDIA_AUDIO` (çalışma anında, yalnız kullanıcı Dosyalar çipinde ya da Ayarlar'da "İzin ver"e dokununca). Belgeler/indirilenlerin tamamı için isteğe bağlı `MANAGE_EXTERNAL_STORAGE` (Ayarlar'daki satır sistem ekranına götürür). İzin yoksa Dosyalar bölümü tek satır "Dosyaları aramak için izin ver" gösterir. Manifest'e izinleri ekle (EN+TR yorum, neden).
- **İnternet önerileri sağlayıcısı (yeni):** seçili motorun öneri uç noktası (Google `https://suggestqueries.google.com/complete/search?client=firefox&q=`, DuckDuckGo `https://duckduckgo.com/ac/?q=`, Startpage ve Bing için öneri yoksa yalnız "… için internette ara" satırı). Sorgu URL-kodlu, 1,5 sn zaman aşımı, hata sessizce boş. En çok 4 öneri + en üstte "…'yi internette ara". Ayardan kapatılabilir; kapalıyken ağ isteği hiç yapılmaz.
- **Son aramalar:** DataStore'da en çok 10, ayardan kapatılabilir ve "Geçmişi temizle".
- Var olan uygulama/kısayol/kişi/ayar/hesap makinesi sağlayıcıları kalır.

## 4. Çekmece: yalnız uygulama (S5)
- Çekmecenin üstündeki arama hapı genel aramayı **açmaz**; dokununca yerinde metin alanına döner ve listeyi süzer. Eşleşme: Türkçe katlama, kelime başı, baş harfler ("tt" → TikTok, "gm" → Google Maps). Enter = ilk sonucu aç. Sonuç yoksa "Uygulama bulunamadı" + "Her yerde ara" satırı (genel aramayı bu sorguyla açar).
- Çekmecenin görünümüne başka dokunma (kullanıcı beğeniyor).

## 5. Ayarlar › Arama sayfası (S6–S7)
Var olan "Arama kaynakları" alt sayfası genişler (Ayarlar ana listesindeki "Arama" satırı buraya gider; ana listeyi yeniden tasarlama):
1. **Kaynaklar:** satırlar tutamaçla sürüklenip sıralanır (sıra = sonuç bölüm sırası), her biri anahtar (Uygulamalar her zaman açık). Dosyalar satırı izin durumunu söyler ("Medya izni var · Tüm dosyalar için izin ver").
2. **İnternet:** arama motoru (var olan seçim), "Arama önerileri" anahtarı (alt satır "Yazdıkların öneri için arama motoruna gider").
3. **Dosyalar:** "Tüm dosyalara erişim" satırı (durum + sistem ekranı), "Son açılan dosyaları göster".
4. **Davranış:** "Klavye kendiliğinden açılsın", "Enter en iyi eşleşmeyi açsın", "Canlı hareket" (kapalıyken açılış basit solma).
5. **Geçmiş:** "Son aramaları kaydet", "Geçmişi temizle" (onay).
Yeni ayarlar `Settings` + `SettingsRepository` + `BackupRepository` (taşıma: yoksa varsayılan). Varsayılanlar: öneriler açık, son dosyalar açık, klavye açık, Enter açık, canlı hareket açık, geçmiş açık; kaynak sırası Uygulamalar, Kısayollar, Dosyalar, İnternet, Kişiler, Ayarlar, Hesap makinesi.

## 6. Test (zorunlu)
- Birim: baş harf eşleşmesi ("tt" → TikTok, "gm" → Google Maps, Türkçe "ş/s"), SearchViewModel'de geciken sağlayıcı diğerlerini bekletmiyor (Turbine), öneri JSON ayrıştırma (Google ve DDG örnek gövdeleri), son aramalar en çok 10 ve tekrarsız.
- `EkranGoruntusuTest.kt`'e yalnız yeni fonksiyonlar: `70-hap-bosta.png`, `71-hap-kaydirirken.png` (sayfa geçişinin ortası), `72-arama-bos.png`, `73-arama-sonuc.png` ("ti"), `74-arama-dosyalar.png`, `75-cekmece-suzgec.png` ("tt"), `76-ayarlar-arama.png`, `77-ayarlar-arama-alt.png`, `78-arama-acilis-yarim.png` (kap dönüşümü %50, `mainClock.autoAdvance=false`). Var olan testlerin beklenen görüntülerini değiştirme; dock altı çubuğun kalkmasıyla bozulan eski testleri yeni düzene uyarla ve raporda listele.

## Rapor
`docs/gorevler/06b-rapor.md`: değişen dosyalar (modül modül), yeni izinler ve gerekçeleri, ayar anahtarları ve varsayılanlar, emin olmadığın API'ler, telefonda denenmesi gerekenler.

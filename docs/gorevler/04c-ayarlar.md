# Görev 04c — Ayarlar v2, rubychat dilinde (v0.2.0, 2026-12-12)

**Kabuk komutları KAPALI.** Hiçbir komut çalıştırma (ls/find/grep/gradle dahil); dosyaları yalnız dosya araçlarınla oku/yaz. Claude derler ve ekran görüntüsü testlerini çalıştırır.
Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `feature/settings/` (tamamı), `core/model/Settings.kt`, `core/data/SettingsRepository.kt`, `core/designsystem`, `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt`, `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`, `docs/gorevler/04a-rapor.md`, `docs/gorevler/04b-rapor.md`.
Örnek alınacak dil: `docs/gorevler/04c-ornek/` içindeki rubychat dosyaları (Ben, Gorunum, BildirimAyarlari; çalışma alanı dışına çıkma) — kopyalanacak olan düzen ve davranış, Svelte kodu değil.
Yeni kütüphane YOK.

## Tasarım: Figma `Bf4YZWhL8XfzEUx6H5ErfY` sayfa 29, pano "Ayarlar v2" `188:1750` (A üst, B alt, C Hareketler alt sayfası, D geri hareketi). Notları aynen uygula.

### Ayarlar ana listesi (sırayla)
1. **Görünüm kartı** (canlı önizleme 64×112 + "Kristal · Tela · Koyu" / "Maple Mono · daire simgeler") → var olan Duvar kâğıdı ve stil ekranı. Bu ekrana yeni iki bölüm: **Simge şekli** (Daire / Yuvarlak kare / Damla) ve **Simge boyutu** (Küçük 48 / Orta 56 / Büyük 64 dp), **Etiketler** (Göster / Gizle / Yalnız çekmecede).
2. **Ana ekran**: Izgara (alt sayfa: sütun 4/5, satır 4/5/6), Widget'lar (sayı + adlar; dokununca ana ekrana dön ve widget ekleme sayfasını aç — 04a'daki giriş noktasını kullan), Bir bakışta (anahtar, var), Düzeni kilitle (anahtar: açıkken uzun basma menüsünde Kaldır/Taşı yok, boş alan menüsünde yalnız Duvar kâğıdı ve Ayarlar).
3. **Çekmece**: Sıralama (A–Z / Sık / Yeni; 04b'nin `DrawerSort`'u — core'a ekleyeceğin ayar budur), Sık kullandıkların (anahtar), Gizli uygulamalar (sayı; var olan alt sayfa).
4. **Hareketler** (alt sayfa, C): Yukarı kaydır: Çekmece / Arama. Aşağı kaydır: Bildirimler / Hızlı ayarlar / Arama / Hiçbiri. Çift dokun: Ekranı kilitle / Hiçbiri. Kilitleme `AccessibilityService.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)` ister: `app` içinde `RubyLockService : AccessibilityService` (yalnız kilit, `accessibilityEventTypes` boş, `canRetrieveWindowContent=false`, açıklama metni dürüstçe "yalnız ekranı kilitlemek için"). İzin yoksa seçenek seçilebilir ama altta sarı izin şeridi + "Aç" → `Settings.ACTION_ACCESSIBILITY_SETTINGS`. `HomeScreen` hareketleri bu ayarları okur (yukarı = Arama seçiliyse çekmece yerine arama açılır; çift dokunma `detectTapGestures(onDoubleTap)`).
5. **Arama ve bildirimler**: Arama (alt satır "5 kaynak · DuckDuckGo"; var olan alt sayfaları birleştir: kaynaklar + motor tek alt sayfa), Bildirim noktaları (anahtar + durum: listener izni varsa yeşil "Açık", yoksa sarı "İzin gerekli"; açıkken uygulama simgelerinde bildirim noktası: `RubyNotificationListener` (04a ekledi) aktif bildirimleri paket bazında sayar → `StateFlow<Set<String>>`; AppIcon'a `badge: Boolean` parametresi, sağ üstte 10 dp vurgu nokta).
6. **His**: Animasyon hızı (Normal / Hızlı = süreler ×0.6 / Kapalı) → `RubyMotion`'a çarpan; sistemin animasyon ölçeği 0 ise her zaman kapalı. Dokunma titreşimi (Kapalı / Hafif / Belirgin) → ortak `rememberRubyHaptics()` yardımcı (designsystem), uygulamadaki bütün `performHapticFeedback` çağrıları buna geçer.
7. **Sistem**: Güncellemeler (durum: yeni sürüm varsa vurgu "0.2.1 hazır · indir"; var olan alt sayfa), Yedekle ve geri yükle (alt sayfa: "Yedekle" → `ACTION_CREATE_DOCUMENT` ile `ruby-yedek-<tarih>.json`: ayarlar + ana ekran öğeleri (paket/sınıf/hücre, klasörler, widget'lar) + gizli uygulamalar; "Geri yükle" → `ACTION_OPEN_DOCUMENT`, sürüm alanı denetlenir, kurulu olmayan uygulamalar atlanır ve sayısı söylenir, onay sorusu "Mevcut düzen değişecek"), Varsayılan ana ekran (yalnız bilgi: "Değil · uygulama gibi kullanıyorsun" / "Evet"; dokununca sistem ayarı; ısrar yok).
8. **Hakkında kartı**: 48 dp kutuda maskot yeri (şimdilik uygulama simgesi), "RUBY 0.2.0" + "Açık kaynak Android başlatıcı", düğmeler: "Sürüm notları" (`ton`, GitHub release sayfası) ve "GitHub" (çizgili).

### Ortak bileşenler (feature/settings `ui/SettingsComponents.kt`'te topla)
- `SettingsSection(title)`: başlık 13 sp SemiBold `vurgu`, altında kart `yuzey2` köşe 24, iç dikey 4.
- `SettingsRow(icon, title, subtitle, status: RowStatus = NEUTRAL|OK|PENDING|ACCENT, trailing)`: 40 dp `yuzey3` daire simge (nötr `yazi`), başlık 15 SemiBold, alt satır 13 (`yazi2`; OK `#7fd8a8`-benzeri yeşil, PENDING sarı, ACCENT `vurgu` → bu renkleri `RubyColors`'a `durumTamam`, `durumBekliyor` olarak ekle, koyu/açık değerleriyle), sağda chevron/anahtar/değer. Satır min 64 dp, dalga (ripple) var.
- `RadioGroupCard`: C'deki gibi.
- Alt sayfa geçişi (D): alt sayfa sağdan kayar (320 ms `RubyTheme.motion` eğrisi), ana liste −%25 X ve 0.4 saydamlık; geri: Android 14+ `PredictiveBackHandler` ile parmağı izler, daha eskide normal geri. Navigation 3 `NavDisplay`'in `transitionSpec`/`popTransitionSpec`/`predictivePopTransitionSpec`'ini `app/RubyRoot.kt`'te bu değerlere ayarla (ayarlar yığını için).
- Ayar alanları: `Settings`/`SettingsRepository`'ye eklenecek her yeni alan (iconShape, iconSize, labels, gridRows, layoutLocked, drawerSort, drawerFrequent, swipeUp, swipeDown, doubleTap, notificationDots, animationSpeed, haptics) enum ya da sayı, varsayılanlarla, eski kayıtlarla uyumlu.

### Mimari ve test (zorunlu)
Durumsuz `SettingsContent(state, onEvent)`, `GesturesContent(...)`, `BackupContent(...)`; `EkranGoruntusuTest.kt`'e `30-ayarlar-ust.png`, `31-ayarlar-alt.png` (kaydırılmış), `32-hareketler.png`, `33-yedek.png`, açık tema `34-ayarlar-acik.png`.

## Kurallar
Yorumlar önce İngilizce sonra Türkçe ("neden"). Metinler `values(-tr)`. ≥ 44 dp, taşma yok (uzun Türkçe metinde ellipsis), açık tema doğru, boşta sürekli animasyon yok, aynı ayar iki yerde değil (çekmece ayarlarının çekmecedeki çubukla aynı depoyu kullanması tekrar sayılmaz: aynı değer).

## Rapor
`docs/gorevler/04c-rapor.md`: dosyalar, manifest, emin olmadığın API'ler, Claude'un yapacakları. Kısa.

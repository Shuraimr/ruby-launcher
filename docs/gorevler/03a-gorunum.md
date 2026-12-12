# Görev 03a — Simgeler, Ayarlar, Duvar kâğıdı ve stil (v0.1.1, 2026-12-12)

**Kabuk komutları KAPALI.** Komut çalıştırma, derleme yapma. Yalnızca dosya oku/yaz.
Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `core/model`, `core/designsystem`, `core/data`, `core/platform` (tamamı), `feature/settings`, `feature/home/.../ui/HomeMenus.kt`, `app/src/main/kotlin/.../RubyRoot.kt`.
Aynı anda **03b (arama)** çalışıyor: `feature/search/` klasörüne DOKUNMA. Yeni kütüphane YOK (activity-compose zaten var).

## Kullanıcının tepkisi (v0.1.0'ı telefonda denedi)
"Duvar kâğıdı seçme facia, uygulama seçici facia, ayarlar keza öyle; uygulama simgelerinin hepsini temaya uydurmalısın."
- "Uygulama seçici": `SystemActions` duvar kâğıdı için `Intent.createChooser(ACTION_SET_WALLPAPER)` açıyor → Android'in "uygulama seç" penceresi. **Seçici pencere hiçbir yerde açılmayacak.**
- Tasarım: Figma `Bf4YZWhL8XfzEUx6H5ErfY`, sayfa 29, "Ayarlar · koyu" (`180:894`) ve "Duvar kâğıdı ve stil · koyu" (`181:945`). Ölçüler aşağıda.

## 1. Bütün simgeler temaya uyar
- `Settings.themedIcons` (var olan) artık **bütün** simgeler için geçerli. Ayar metni "Tüm simgeleri temaya uydur".
- Monochrome katmanı olan simge: bugünkü gibi (ton daire + tonUstu tek renk).
- **Monochrome yoksa** (çoğu uygulama): `IconProvider` simgeden bir "tema maskesi" üretir: uyarlanabilir simgede yalnız **ön plan** katmanı (arka plan atılır), değilse tam simge; %66 ölçekle ortalanır. Compose tarafında bu bitmap `ColorFilter.colorMatrix` ile **çift ton** boyanır: parlaklık L = 0.299R+0.587G+0.114B; çıktı rengi = ton + L·(tonUstu − ton) (her kanal için matris satırı), alfa korunur. Zemin `ton` daire. Sonuç: her simge aynı iki renkte, tanınabilir şekilde.
- Ön plan katmanı çok açık/boşsa (ortalama alfa < %8) tam simgeyi kullan.
- Bitmap'ler önbellekte (var olan `LruCache`), dönüşüm her karede değil. Tema değişince yeniden boyama yalnız renk filtresidir, bitmap yeniden üretilmez.

## 2. Renk şemaları
`ColorSchemeId`: `TELA, YAKUT, GECE, LAVANTA, KEHRIBAR, DINAMIK`. Nötrler (zemin, yuzey1–3, kenar, yazi, yazi2) bütün şemalarda TELA ile aynı; yalnız vurgu ailesi değişir:

| şema | vurgu K/A | vurguUstu K/A | ton K/A | tonUstu K/A |
|---|---|---|---|---|
| YAKUT | #FF8A9A / #B4233F | #3A0010 / #FFFFFF | #4A1824 / #FFDDE2 | #FFD9DF / #5C0A1F |
| GECE | #9DB4FF / #2F55D4 | #0A1433 / #FFFFFF | #1F2A4D / #DCE5FF | #D6DFFF / #14306E |
| LAVANTA | #D2BEFF / #6A45C8 | #24104F / #FFFFFF | #352659 / #EBE0FF | #EBDDFF / #2E1468 |
| KEHRIBAR | #FFD77A / #8A5A00 | #3B2800 / #FFFFFF | #3F300D / #FFEBC2 | #FFE3A6 / #4A3000 |

**DINAMIK** (Android 12+ Material You, duvar kâğıdından): `dynamicDarkColorScheme(context)` / `dynamicLightColorScheme(context)` → RubyColors: zemin=surface, yuzey1=surfaceContainerLow, yuzey2=surfaceContainer, yuzey3=surfaceContainerHighest, kenar=outlineVariant, yazi=onSurface, yazi2=onSurfaceVariant, vurgu=primary, vurguUstu=onPrimary, ton=primaryContainer, tonUstu=onPrimaryContainer. Duvar kâğıdı değişince Android uygulamayı yeniden yapılandırır; ek dinleyici gerekmez.
**RUBY kristal duvar kâğıdı şemayı izler:** `RubyWallpaper` paleti sabit tela yerine o anki `vurgu`'dan türetilir (koyu: zemin→vurgu arası 4 durak, açık: vurgu→beyaz). Işıma rengi de `vurgu`.

## 3. Ayarlar ekranı (yeniden, Figma `180:894`)
Zemin `yuzey1`. Üst çubuk 56 dp: 48 dp geri düğmesi + "Ayarlar" 22 sp SemiBold. İçerik yan boşluk 12 dp, gruplar arası 20 dp. Grup başlığı 13 sp SemiBold `vurgu`, sol 16 dp. Kartlar `yuzey2`, köşe 24 dp, satırlar arası 1 dp `kenar-ince` (`kenar` %60). Satır: sol 24 dp nötr simge (`yazi`), 16 dp boşluk, başlık 16 sp `yazi` + alt satır 13 sp `yazi2`, sağda öğe; dikey iç boşluk 12 dp (en az 64 dp). Simgesiz satırlar da 24 dp boşlukla hizalanır.
1. **Kahraman kart** (başlıksız): 64×112 dp yuvarlak (14 dp) küçük önizleme (o anki duvar kâğıdı) + "Duvar kâğıdı ve stil" 17 sp Medium + alt satır "<duvar> · <renk> · <tema>" + ileri oku → 4. bölümdeki ekran.
2. **Ana ekran:** Izgara (alt: "Satırdaki uygulama sayısı", sağda 4 | 5 bölmeli seçici, seçili `ton`/`tonUstu`, her bölme 48×36, dokunma alanı 48) · Bir bakışta (yeni ayar `glanceEnabled`, varsayılan açık; kapalıysa ana ekrandaki tarih/alarm gizlenir) · Gizli uygulamalar (alt: "Yok" ya da "3 uygulama" → yeni ekran: A–Z liste, her satırda simge + ad + anahtar; aynı stil).
3. **Arama:** Arama kaynakları (alt: açık olanların adları → yeni ekran: Uygulamalar, Kısayollar, Kişiler, Ayarlar, Hesap makinesi, Web için birer anahtar; Uygulamalar kapatılamaz) · Web araması (alt: motor adı → seçim ekranı: Google, DuckDuckGo, Startpage, Bing; seçili satırda onay işareti).
   Yeni ayarlar (03b bunları okuyacak, ADLARI AYNEN): `Settings.disabledSearchProviders: Set<String>` (kimlikler: `apps`, `shortcuts`, `contacts`, `settings`, `calculator`, `web`), `Settings.webSearchEngine: WebSearchEngine` (`core:model`, enum `GOOGLE, DUCKDUCKGO, STARTPAGE, BING`, `fun searchUrl(query: String): String`, URL-kodlu sorgu; varsayılan GOOGLE). Repository'ye setter'lar.
4. **Varsayılan ana ekran** satırı yalnız RUBY varsayılan değilse, Ana ekran grubunun en üstünde.
5. **Güncellemeler:** var olan güncelleyici kartı bu satır diline uyarlanır (Sürüm satırı + sağda `ton` hap düğme; "Deneme sürümlerini de al" anahtarı). Davranış değişmez.
Anahtar (switch): M3 `Switch`, renkleri token'lardan (açık: iz `vurgu`, düğme `vurguUstu`).

## 4. Duvar kâğıdı ve stil ekranı (yeni, Figma `181:945`)
`feature:settings` içinde ikinci hedef; `app/RubyRoot.kt` Navigation 3 grafiğine `WallpaperStyle` rotası eklenir. **Ana ekranda boş alana uzun basma → "Duvar kâğıdı ve renk" artık bu ekranı açar** (seçici pencere YOK). Home bunu bir geri çağırma ile `app`'e bildirir.
Zemin `yuzey1`, üst çubuk Ayarlar'daki gibi ("Duvar kâğıdı ve stil").
- **Canlı önizleme:** ortada 184×398 dp, köşe 28 dp, 2 dp `kenar` çerçeveli telefon. İçinde GERÇEK bileşenlerle küçültülmüş ana ekran: o anki duvar kâğıdı (RUBY ise `RubyWallpaper`, sistem ise aşağıdaki renk blokları), dock'taki ilk 4 uygulamanın simgesi (`AppIconBadge`, temalı ayar uygulanmış) ve arama hapı. Ayar değişince anında güncellenir.
- **Duvar kâğıdı** (13 sp `vurgu` başlık, yatay kayan satır, kutu 84×148 dp köşe 16, altında 12 sp etiket; seçili kutu 3 dp `vurgu` çerçeve + sağ üstte 24 dp `vurgu` daire içinde onay):
  1. **RUBY kristal** → `rubyWallpaper = true`.
  2. **Şu anki sistem** → `rubyWallpaper = false`. Kutu içi: `WallpaperManager.getWallpaperColors(FLAG_SYSTEM)` birincil/ikincil/üçüncül renkleriyle düz bloklar (izin gerektirmez; resmi okumaya ÇALIŞMA).
  3. **Fotoğraflarım** → Android **Fotoğraf Seçici** (`ActivityResultContracts.PickVisualMedia(ImageOnly)`, izin gerektirmez). Seçilince önce `WallpaperManager.getCropAndSetWallpaperIntent(uri)` (sistemin kırpma ekranı) dene; `IllegalArgumentException` ya da çözülemezse IO'da ekran oranına ortadan kırpıp `WallpaperManager.setStream(…, FLAG_SYSTEM or FLAG_LOCK)`. Başarıda `rubyWallpaper = false`. Manifest: `android.permission.SET_WALLPAPER` (normal izin) → raporda yaz, Claude ekler.
  4. **Diğer** → Android'in kendi duvar kâğıdı uygulaması, **seçicisiz**: `ACTION_SET_WALLPAPER` çözümlerinden önce bilinen paketler (`com.google.android.apps.wallpaper`, `com.android.wallpaper`, `com.android.wallpaperpicker`, `com.samsung.android.wallpaper.res`), yoksa ilk `FLAG_SYSTEM` uygulama; `setComponent` ile açılır. Hiçbiri yoksa kutu gösterilmez. `SystemActions`'daki chooser kodunu kaldır.
- **Renk:** 48 dp daireler, aralık 10 dp: Duvar kâğıdından (DINAMIK; daire içinde `WallpaperColors` renklerinden 3 dilim), Tela, Yakut, Gece, Lavanta, Kehribar (her biri kendi koyu `vurgu`'su). Seçili: 3 dp `yazi` iç çerçeve + ortada onay. Altında 13 sp `yazi2` tek satır: seçili adın kendisi; DINAMIK seçiliyse "renkler duvar kâğıdından gelir".
- **Tema:** tam genişlik 44 dp bölmeli seçici Sistem / Koyu / Açık (seçili `ton`).
- **Simgeler:** kart içinde "Tüm simgeleri temaya uydur" + alt "Tek renk katmanı olmayan simgeler de renk şemasına boyanır" + anahtar.

## Kurallar
Renkler yalnız token'lardan (renk örnek daireleri hariç: onlar şemanın kendi `vurgu`'sunu çizer). ≥44 dp dokunma, metinler `strings.xml` EN + `values-tr`. Yorumlar önce İngilizce sonra Türkçe, "neden"i anlatır. Ayarlar ekranından eski Görünüm grubunu kaldır (tekrar olmasın: tema, renk, temalı simge, duvar kâğıdı artık yalnız Duvar kâğıdı ve stil ekranında).

## Rapor
`docs/gorevler/03a-rapor.md`: değişen/yeni dosyalar, Claude'un manifest/bağlama işleri, emin olmadığın API'ler. Kısa.

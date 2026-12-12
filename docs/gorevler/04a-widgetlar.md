# Görev 04a — RUBY widget'ları + widget'lı ana ekran (v0.2.0, 2026-12-12)

**Kabuk komutları KAPALI.** Derleme yapma; yalnız dosya oku/yaz. Claude derler, ekran görüntüsü testlerini çalıştırır, düzeltir.
Önce oku: `CLAUDE.md`, `docs/MIMARI.md`, `docs/KARARLAR.md`, `core/model`, `core/data` (tamamı), `feature/home` (tamamı), `app/src/main`, `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`, `core/designsystem` (tema, AppIcon, RubyIcons).
**Aynı anda 04b çalışıyor: `feature/drawer/` dosyalarına DOKUNMA.** Senin alanın: `core/*`, `feature/home/`, `app/`, `feature/settings/` (yalnız izin satırları gerekirse).
Yeni kütüphane YOK. Kullanıcı ana ekranın "AI slop" ve "elle tutulur bir şeyi yok" göründüğünü söyledi: bu görev ana ekranı gerçek, canlı veriyle dolu ve özenli yapmak.

## Tasarım (Figma `Bf4YZWhL8XfzEUx6H5ErfY`, sayfa 29)
- Widget panosu v2 `183:1360`: Müzik 4×2 ve 4×1, Takvim 4×2 ajanda, Saat 2×2 (analog), Pil 2×2 (halkalar), Hızlı 4×1, Kişiler 4×1, Müzik "izin gerekli" hâli. Her widget'ın altındaki not davranışı anlatır: aynen uygula.
- Widget'lı ana ekran `182:1221`; widget ekleme alttan sayfası `182:1334` (yalnız "RUBY" bölümü; "Uygulamalar" bölümü = üçüncü taraf widget'lar bu görevde YOK, bölümü hiç çizme).
- Ölçüler: hücre 86 dp yükseklik, 4 sütun; 2×2 = 168×184 dp, 4×2 = 344×184, 4×1 = 344×86; köşe 28; zemin `yuzey1`, kenar `kenarInce`; iç boşluk 16. Renkler yalnız `RubyTheme.colors`. Müzik widget'ı istisna: zemin ve vurgu albüm kapağından `androidx.palette` YOK → kapak bitmap'inden kendin hesapla (küçültülmüş bitmap'in koyu baskın rengi zemin, canlı açık rengi vurgu; kapak yoksa `ton`/`vurgu`).

## Model ve veri
- `core:model`: `HomeItem.Widget(id: Long, kind: WidgetKind, spanX: Int, spanY: Int)`; `enum class WidgetKind { MUSIC, MUSIC_COMPACT, AGENDA, CLOCK, BATTERY, QUICK, CONTACTS }` ve her birinin sabit boyutu.
- `core:data`: Room `version = 2`, elle `Migration(1, 2)` (yeni sütunlar `widgetKind TEXT`, `spanX INTEGER NOT NULL DEFAULT 1`, `spanY INTEGER NOT NULL DEFAULT 1`; mevcut satırlar korunur). `HomeRepository.addWidget(kind, page)`: sayfada yer arar (çok hücreli çakışma denetimi), yoksa false döner. `removeItem` widget için de çalışır. Izgara mantığı (firstFreeCell, fitToGrid) çok hücreli öğeleri bilmeli.
- İlk doldurmaya (`seedIfNeeded`) DOKUNMA.

## Veri kaynakları (`core:platform`, her biri `StateFlow`, yalnız widget ekrandayken dinler)
1. **Müzik**: `MediaSessionManager.getActiveSessions(ComponentName(context, RubyNotificationListener::class))` + `addOnActiveSessionsChangedListener`; ilk oynayan oturum: başlık, sanatçı, albüm, kapak (`METADATA_KEY_ART`/`ALBUM_ART`), süre, konum (`PlaybackState.position` + geçen süre; ilerleme çubuğu widget görünürken saniyede bir), durum, kaynak uygulama adı/simgesi; denetimler `transportControls` (önceki/oynat-duraklat/sonraki, karıştır `setShuffleMode`, kalp = `customActions` içinde varsa). Çıkış aygıtı: `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` içinde Bluetooth A2DP/kablolu kulaklık varsa adı; dokununca `MediaRouter2`/`Settings.Panel` yerine `Intent("com.android.settings.panel.action.MEDIA_OUTPUT")` (çözülemezse `ACTION_BLUETOOTH_SETTINGS`).
   - `app` içinde boş `RubyNotificationListener : NotificationListenerService` + manifest (`BIND_NOTIFICATION_LISTENER_SERVICE`). İzin yoksa widget "izin gerekli" hâli: açıklama + "İzin ver" → `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS` (yoksa `ACTION_NOTIFICATION_LISTENER_SETTINGS`). Çalan yoksa: "Çalan bir şey yok" + son oturumun uygulaması.
2. **Takvim**: `READ_CALENDAR` (çalışma anında, widget'taki "İzin ver" ile). `CalendarContract.Instances` bugünden 7 gün: haftalık şerit (bugün `ton`, nokta = o günün etkinlik sayısı ≤3), sıradaki 2 etkinlik (takvim rengi şeridi, saat aralığı, konum, "45 dk sonra" rozeti ≤ 2 sa; görüntülü bağlantı `description`/`location` içinde meet/zoom/teams URL'si → "Katıl" düğmesi `ACTION_VIEW`). Güne dokun → takvim o günde (`content://com.android.calendar/time/<ms>`). `ContentObserver` ile güncellenir.
3. **Saat**: analog kadran Canvas (saniye ibresi YOK, dakikada bir yeniden çizim: `ACTION_TIME_TICK` yayını). Gün + sıradaki alarm (`AlarmManager.nextAlarmClock`). Saat widget'ı ana ekrandaysa üstteki "bir bakışta" başlığı gizlenir (tekrar yok).
4. **Pil**: `ACTION_BATTERY_CHANGED` yapışkan yayın; şarjda `BatteryManager.computeChargeTimeRemaining()` → "35 dk'da dolar". Bluetooth aygıt pili: `BluetoothDevice` `getBatteryLevel` gizli API'si; `BLUETOOTH_CONNECT` izni varsa yansımayla dene, olmazsa yalnız telefon halkası (tek halka ortada, daha büyük). %20 altı halka `uyari` yerine kırmızı ton: tasarımdaki sarı→kırmızı.
5. **Hızlı**: Fener `CameraManager.setTorchMode` + `registerTorchCallback` (izin gerekmez); Wi-Fi `Settings.Panel.ACTION_WIFI`, Bluetooth `ACTION_BLUETOOTH_SETTINGS` (uygulamalar doğrudan değiştiremez, alt etikette durum: bağlı ağ adı yoksa "Kapalı"), Rahatsız etme `NotificationManager.isNotificationPolicyAccessGranted` ise `setInterruptionFilter`, değilse izin ekranı (`ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS`).
6. **Kişiler**: `READ_CONTACTS` (zaten var) yıldızlı kişiler (`STARRED=1`) en çok 4; baş harf dairesi kişi başına sabit renk (kimlikten), fotoğraf varsa o. Dokun → küçük menü: Ara (`ACTION_DIAL`), Mesaj (`ACTION_SENDTO smsto:`). Okunmamış nokta: listener izni varsa o kişinin adını içeren bildirim.

## Arayüz
- **Mimari kural (zorunlu):** her widget ve ana ekran içeriği iki katman: durumsuz `XxxWidget(state: XxxWidgetState, onAction: (XxxAction) -> Unit, modifier)` ve ViewModel'e bağlı sarmalayıcı. `HomeScreen` içeriğini durumsuz `HomeContent(state: HomeUiState, ...)` olarak ayır. Böylece Claude ekran görüntüsü testleriyle bakabilir.
- **Ekran görüntüsü testleri (zorunlu):** `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`'e (var olan desenle, sahte durumla) şunları ekle: her widget tek tek (koyu ve açık), widget'lı ana ekran (`HomeContent` + sahte uygulama listesi, simgeler için sahte `AppIconLoader` düz renkli daireler), widget ekleme sayfası. Dosya adları `10-muzik.png` gibi.
- Ana ekran: widget'lar ızgaranın içinde hücre kaplar. Uzun bas → menü: "Kaldır" (ve Müzik için "Boyut: 4×2 / 4×1"). Boş alana uzun bas menüsüne "Widget ekle" satırı → alttan sayfa (`182:1334`): önizlemeler gerçek bileşenlerin 0.62 ölçekli hâli (sahte değil, mevcut veriyle), dokununca ilk boş yere eklenir, yer yoksa kısa uyarı.
- Hareket: widget eklenince 200 ms ölçek 0.92→1 + saydamlık; kaldırılınca tersi. `RubyTheme.motion.animationsEnabled` false ise animasyonsuz. Boşta sürekli animasyon YOK (müzik ilerleme çubuğu saniyede bir adım, kayan animasyon değil).
- Dokunma hedefleri ≥ 44 dp, metin taşması yok (`maxLines` + ellipsis), açık temada da doğru.
- Performans: veri akışları `WhileSubscribed(5000)`; kapak bitmap'i IO'da küçültülür (en çok 256 px); recomposition'ı sınırla (lambda'ları `remember`, liste `key`).

## Yorumlar ve metinler
Yorumlar önce İngilizce sonra Türkçe, "neden"i anlatır. Arayüz metinleri `values-tr` + `values` strings.

## Rapor
`docs/gorevler/04a-rapor.md`: değişen/eklenen dosyalar, manifest değişiklikleri, emin olmadığın API'ler, Claude'un yapması gerekenler. Kısa.

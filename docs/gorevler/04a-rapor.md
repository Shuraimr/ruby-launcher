# Görev 04a Raporu — RUBY widget'ları + widget'lı ana ekran

## Değişen ve eklenen dosyalar

- **`core:model`**
  - `core/model/src/main/kotlin/com/shurai/ruby/core/model/HomeLayout.kt`: `WidgetKind` (`MUSIC`, `MUSIC_COMPACT`, `AGENDA`, `CLOCK`, `BATTERY`, `QUICK`, `CONTACTS`), `HomeItem.Widget`, ortak `spanX`/`spanY` ve `HomeGrid.ROWS = 5` (üst 3 satır widget'lar, alt 2 satır başparmak uygulamaları; 5×86 + 4×12 = 478 dp).
- **`core:designsystem`**
  - `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyColors.kt`: `kenarInce` (computed `kenar.copy(alpha = 0.6f)`), `uyari` (sarı) ve `kritik` (kırmızı, <%20 pil halkası için) token'ları eklendi.
  - `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/RubyIcons.kt`: Widget'lar için 24×24 Material simge yolları eklendi (yeni kütüphane yok).
- **`core:data`**
  - `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/Entities.kt`: `HomeItemEntity`'ye `widgetKind`, `spanX`, `spanY`, `TYPE_WIDGET` eklendi.
  - `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/RubyDatabase.kt`: `version = 2` ve elle `MIGRATION_1_2` eklendi.
  - `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/HomeDao.kt`: `updateWidget` eklendi.
  - `core/data/src/main/kotlin/com/shurai/ruby/core/data/HomeRepository.kt`: Çok hücreli çakışma denetimli `addWidget(kind, page)`, `resizeWidget`, `removeItem`, çok hücreli `firstFreeCell` ve `fitToGrid`. `seedIfNeeded` değiştirilmedi.
- **`core:platform`**
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/NotificationBridge.kt`: `NotificationListenerComponent` + okunmamış kişi bildirimi köprüsü.
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/AlbumArtPalette.kt`: `androidx.palette` olmadan IO'da 256 px küçültme + 32×32 HSV histogramıyla koyu baskın zemin ve canlı açık vurgu çıkarıcı.
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/MusicWidgetSource.kt`
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/CalendarWidgetSource.kt`
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/ClockWidgetSource.kt`
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/BatteryWidgetSource.kt`
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/QuickWidgetSource.kt`
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/ContactsWidgetSource.kt`
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/PlatformModule.kt`: 6 kaynak + `NotificationBridge` Koin'e bağlandı.
- **`app`**
  - `app/src/main/kotlin/com/shurai/ruby/RubyNotificationListener.kt`: Boş/ince `NotificationListenerService` (`NotificationBridge` günceller).
  - `app/src/main/kotlin/com/shurai/ruby/RubyApp.kt`: `NotificationListenerComponent` Koin'e eklendi.
  - `app/src/main/AndroidManifest.xml` + `app/src/main/res/values*/strings.xml`.
  - `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`: Tüm widget'lar (koyu/açık), widget'lı `HomeContent` + `FakeAppIconLoader` ve widget ekleme sayfası ekran görüntüsü testleri eklendi (`10-muzik.png`..`19-widget-ekle-acik.png`).
- **`feature:home`**
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/`: `WidgetUiModels.kt`, `WidgetCard.kt`, `MusicWidgets.kt`, `AgendaWidget.kt`, `ClockWidget.kt`, `BatteryWidget.kt`, `QuickWidget.kt`, `ContactsWidget.kt`, `WidgetPickerSheet.kt`, `WidgetHosts.kt`.
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/vm/HomeViewModel.kt` + `di/HomeModule.kt`: Yalnız ekrandaki widget'ların (veya seçici açıkken tümünün) veri kaynaklarını `flatMapLatest` + `WhileSubscribed(5000)` ile dinler; Saat widget'ı varken "bir bakışta" başlığını gizler.
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt`: `HomeScreen` + durumsuz `HomeContent`, çok hücreli ızgara, 200 ms ölçek+saydamlık ekleme/kaldırma hareketi, `READ_CALENDAR`/`READ_CONTACTS` çalışma anı izinleri.
  - `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeMenus.kt`: Boş alan menüsüne "Widget ekle" + widget uzun basma menüsü ("Kaldır" ve Müzik için "Boyut: 4×1 / 4×2").
  - `feature/home/src/main/res/values/strings.xml` + `values-tr/strings.xml`: İngilizce ve Türkçe tüm widget metinleri.
  - `feature/drawer/` ve `feature/settings/` dosyalarına dokunulmadı (tüm izinler bağlamsal olarak widget içinden isteniyor).

## Manifest değişiklikleri

- İzinler eklendi: `READ_CALENDAR`, `BLUETOOTH_CONNECT`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`.
- `<queries>` eklendi: `APP_CONTACTS`, `com.android.settings.panel.action.MEDIA_OUTPUT`, `com.android.settings.panel.action.WIFI`.
- Servis eklendi: `.RubyNotificationListener` (`android:exported="true"`, `android:permission="android.permission.BIND_NOTIFICATION_LISTENER_SERVICE"`).

## Emin olunmayan API'ler / dikkat edilecekler

1. **`TransportControls.setShuffleMode`**: Framework `android.media.session.MediaController.TransportControls` sınıfında `setShuffleMode` yok (o yöntem `androidx.media` / `MediaControllerCompat` içinde; yeni kütüphane eklenmedi). `MusicWidgetSource`, oynatıcının `PlaybackState.customActions` içinde sunduğu karıştırma/beğenme eylemlerini eşleştirip `sendCustomAction` çağırır.
2. **Bluetooth gizli API'leri**: `BluetoothDevice.isConnected()` ve `getBatteryLevel()` yansımayla (`runCatching`) deneniyor; Android 16 (API 36) non-SDK kısıtlamalarında engellenirse temizce yalnız telefon halkasına düşer.
3. **`Settings.Panel.ACTION_WIFI`**: Yeni SDK'larda kullanımdan kaldırılma uyarısı verebilir (`@Suppress("DEPRECATION")` eklendi); açılamazsa `ACTION_WIFI_SETTINGS`'e düşer.
4. **`HomeGridArea` dikey yönü**: `y = 0` üst satır, `y = ROWS - 1` alt satır olarak düzenlendi; böylece `seedIfNeeded`'ın `ROWS - 2` ve `ROWS - 1`'e koyduğu 8 uygulama tasarımdaki gibi altta (başparmak bölgesinde) kalır, yeni eklenen widget'lar üstten yerleşir.

## Claude'un yapması gerekenler

1. Derleme ve birim/ekran görüntüsü testlerini çalıştır:
   - `./gradlew :app:assembleDebug`
   - `./gradlew :app:recordRoborazziDebug`
2. `app/build/outputs/roborazzi/10-*.png` .. `19-*.png` çıktılarını Figma (`Bf4YZWhL8XfzEUx6H5ErfY`, pano `183:1360`, `182:1221`, `182:1334`) ile görsel karşılaştır ve gerekirse boşluk/tipografi ince ayarı yap.
3. `04b` ile birleştirirken çakışma olmadığını doğrula (04a `feature/drawer/`'a dokunmadı).
4. Gerçek telefonda `RubyDatabase` v1→v2 geçişini, bildirim erişimiyle Müzik denetimlerini, Takvim/Kişiler çalışma anı izinlerini ve Bluetooth pil halkasını dene.

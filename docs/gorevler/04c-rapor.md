# Görev 04c Raporu — Ayarlar v2 (rubychat dilinde)

## Değişen ve eklenen dosyalar

- **`core:model`**
  - `core/model/src/main/kotlin/com/shurai/ruby/core/model/Settings.kt`: Yeni enum'lar (`IconShape`, `IconSize`, `IconLabels`, `DrawerSort`, `SwipeUpAction`, `SwipeDownAction`, `DoubleTapAction`, `AnimationSpeed`, `HapticsLevel`) ve 13 yeni `Settings` alanı (`iconShape`, `iconSize`, `labels`, `gridRows`, `layoutLocked`, `drawerSort`, `drawerFrequent`, `swipeUp`, `swipeDown`, `doubleTap`, `notificationDots`, `animationSpeed`, `haptics`), tümü geriye uyumlu varsayılanlarla.
- **`core:designsystem`**
  - `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyColors.kt`: Koyu/açık `durumTamam` (`#7FD8A8` / `#1B7A4A`) ve `durumBekliyor` (`#F2C14E` / `#B87800`) token'ları eklendi.
  - `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyMotion.kt` & `RubyTheme.kt`: `speedMultiplier` (`1f` / `0.6f` / `0f`), `duration()`, `EKRAN = 320` ms; sistem animasyon ölçeği `0` ise her zaman kapalı; `LocalRubyHapticsLevel` ve `LocalRubySystemAnimationsEnabled` eklendi.
  - `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyHaptics.kt` *(yeni)*: `rememberRubyHaptics()` yardımcısı (Kapalı / Hafif / Belirgin).
  - `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/AppIcon.kt`: `IconShape.toComposeShape()`, `iconShape`, `iconSize`, sağ üst 10 dp `vurgu` bildirim noktası (`badge: Boolean`), ve `rememberRubyHaptics()` geçişi.
  - `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/RubyIcons.kt`: `Lock`, `Sort`, `Star`, `TouchApp`, `Notifications`, `Speed`, `Vibration`, `Backup`, `Restore`, `Warning`, `Diamond` eklendi.
- **`core:data`**
  - `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsRepository.kt`: 13 yeni DataStore anahtarı/setter ve atomik `restoreSettings()`.
  - `core/data/src/main/kotlin/com/shurai/ruby/core/data/db/HomeDao.kt` & `HomeRepository.kt`: `gridRows` takibi (`fitToGrid(columns, gridRows)`, `addToFirstFreeCell`, `addWidget`, `resizeWidget`) ve yedekleme için `currentLayoutSnapshot()` / `@Transaction replaceLayout()`.
  - `core/data/src/main/kotlin/com/shurai/ruby/core/data/BackupRepository.kt` *(yeni)* & `DataModule.kt`: `org.json` ile sürüm denetimli JSON yedekleme (`ruby-yedek-<tarih>.json`) ve kurulu olmayan uygulamaları atlayıp sayan geri yükleme.
- **`core:platform`**
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/LockActionBridge.kt` *(yeni)* & `PlatformModule.kt`: `LockServiceComponent` + `LockActionBridge`.
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/widget/NotificationBridge.kt`: `activePackages: StateFlow<Set<String>>` eklendi.
  - `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/SystemActions.kt`: `expandQuickSettings()`, `openUrl()`, `isNotificationListenerEnabled()`, `openNotificationListenerSettings()`, `isAccessibilityServiceEnabled()`, `openAccessibilitySettings()`.
- **`app`**
  - `app/src/main/kotlin/com/shurai/ruby/RubyLockService.kt` *(yeni)* & `app/src/main/res/xml/lock_service_config.xml` *(yeni)*: Yalnız `GLOBAL_ACTION_LOCK_SCREEN`, olay türü yok, `canRetrieveWindowContent="false"`.
  - `app/src/main/AndroidManifest.xml`, `app/src/main/res/values*/strings.xml`, `RubyApp.kt`, `RubyNotificationListener.kt`.
  - `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt`: Yeni ayar rotaları, `openWidgetPickerSignal`, `RubyTheme` animasyon/titreşim aktarımı ve Navigation 3 `transitionSpec` / `popTransitionSpec` / `predictivePopTransitionSpec` (320 ms sağdan kayma + `-%25 X` + `0.4` saydamlık).
  - `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt`: `30-ayarlar-ust.png`, `31-ayarlar-alt.png`, `32-hareketler.png`, `33-yedek.png`, `34-ayarlar-acik.png` eklendi.
- **`feature:home`, `feature:drawer`, `feature:search`**
  - `HomeViewModel.kt`, `HomeModule.kt`, `HomeScreen.kt`, `HomeMenus.kt`, `HomeFloatingPanel.kt`: `gridRows`, `layoutLocked` (menülerde Kaldır/Widget ekle gizli), yukarı/aşağı/çift dokunma hareketleri, simge şekli/boyutu/etiketleri, bildirim noktaları, `openWidgetPickerSignal`, `rememberRubyHaptics()`.
  - `DrawerViewModel.kt`, `DrawerModule.kt`, `DrawerOverlay.kt`, `DrawerAppMenu.kt`, `DrawerHiddenAppsSheet.kt`: `DrawerSort` artık `core:model` + `SettingsRepository` üzerinden kalıcı; `drawerFrequent`, `iconShape`, `iconSize`, `labels`, `layoutLocked`, bildirim noktaları ve `rememberRubyHaptics()` bağlandı.
  - `SearchViewModel.kt`, `SearchOverlay.kt`: `iconShape` aktarımı.
- **`feature:settings`**
  - `ui/SettingsComponents.kt`: `RowStatus`, `SettingsSection`, `SettingsRow` (40 dp `yuzey3` daire simge, 15 sp SemiBold, 64 dp min, ripple + titreşim), `RadioGroupCard`, `SettingsPermissionBanner`, `SegmentedOptionBar`, `SettingsPickerSheet`.
  - `ui/SettingsScreen.kt`: Durumsuz `SettingsContent(state, onEvent)` — 8 bölüm (Görünüm hero kartı, Ana ekran, Çekmece, Hareketler, Arama ve bildirimler, His, Sistem, Hakkında kartı).
  - `ui/SettingsSubScreens.kt`: `GridSettingsScreen`, `GesturesScreen` + durumsuz `GesturesContent`, birleşik `SearchSettingsScreen`, `UpdatesScreen`, `BackupScreen` + durumsuz `BackupContent` (`ACTION_CREATE_DOCUMENT` / `ACTION_OPEN_DOCUMENT` + onay iletişim kutusu), `HiddenAppsScreen`.
  - `ui/WallpaperStyleScreen.kt` & `vm/WallpaperStyleViewModel.kt`: Simge şekli, Simge boyutu ve Etiketler eklendi; canlı önizleme güncellendi.
  - `vm/SettingsViewModel.kt`, `di/SettingsModule.kt`, `res/values/strings.xml`, `res/values-tr/strings.xml`.

## Manifest değişiklikleri

- `app/src/main/AndroidManifest.xml` içine `.RubyLockService` (`android:exported="true"`, `android:permission="android.permission.BIND_ACCESSIBILITY_SERVICE"`, `@xml/lock_service_config`) eklendi.
- `RubyNotificationListener` açıklaması medya ve bildirim noktalarını kapsayacak şekilde güncellendi.

## Emin olunmayan API'ler

1. **Navigation 3 `1.2.2` `predictivePopTransitionSpec` imzası**: `RubyRoot.kt` içinde `predictivePopTransitionSpec = { _ -> popTransition }` ve `ContentTransform(targetContentEnter = ..., initialContentExit = ..., targetContentZIndex = ...)` kullanıldı; `navigation3-ui:1.2.2` imzası derlemede doğrulanmalı.
2. **`StatusBarManager.expandSettingsPanel`**: Aşağı kaydır → Hızlı ayarlar eylemi için yansımayla çağrılıyor (`expandNotificationsPanel` ile aynı yaklaşım); üretici ROM'larında engellenirse sessizce atlanır.
3. **`HapticFeedbackConstants.CONFIRM` / `CONTEXT_CLICK`**: API 31+ (`minSdk = 31`) cihazlarda mevcut; bazı cihazlarda dokunsal geri bildirim motoruna göre şiddet farkı ince ayar isteyebilir.
4. **Hakkında kartı maskot kutusu**: Robolectric uyumluluğu için 48 dp kutuda şimdilik `RubyIcons.Diamond` vektörü kullanıldı; maskot görseli hazır olunca doğrudan değiştirilebilir.

## Claude'un yapacakları

1. Derleme ve testleri çalıştır:
   - `./gradlew :app:assembleDebug`
   - `./gradlew :app:recordRoborazziDebug`
2. `app/build/outputs/roborazzi/30-ayarlar-ust.png` .. `34-ayarlar-acik.png` çıktılarını Figma `Bf4YZWhL8XfzEUx6H5ErfY` pano `188:1750` ile görsel karşılaştır (özellikle `31-ayarlar-alt.png` kaydırma konumu, uzun Türkçe metinlerde taşma/ellipsis ve açık tema kontrastı).
3. `04b`'nin çekmece ekran görüntüsü testleriyle birleştirirken `EkranGoruntusuTest.kt` içinde `DrawerSort` importunun `com.shurai.ruby.core.model.DrawerSort` olduğunu doğrula.
4. Telefonda `RubyLockService` erişilebilirlik akışını, `RubyNotificationListener` bildirim noktalarını, SAF JSON yedekleme/geri yüklemeyi ve Android 14+ öngörülü geri hareketini test et.

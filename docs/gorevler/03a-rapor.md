# Görev 03a — Rapor (2026-12-12)

Kabuk komutu çalıştırılmadı, derleme yapılmadı. `feature/search/` klasörüne dokunulmadı; yeni kütüphane eklenmedi.

## Yeni dosyalar
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/WallpaperSource.kt` — `WallpaperColors` gözlemcisi (izin gerektirmez), Photo Picker sonrası `getCropAndSetWallpaperIntent` + IO ortadan kırpma `setStream` yedeği, seçicisiz sistem duvar kâğıdı uygulaması çözümü (`setComponent`).
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/vm/WallpaperStyleViewModel.kt` — Duvar kâğıdı ve stil ekranı ViewModel'i, canlı dock önizleme anahtarları ve fotoğraf uygulama akışı.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsComponents.kt` — Figma `180:894` / `181:945` ortak bileşenleri (`SettingsTopBar`, `SettingsGroupTitle`, `SettingsGroupCard`, `SettingsRow`, `RubySwitch`, `SystemWallpaperSwatch`).
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsSubScreens.kt` — `HiddenAppsScreen` (A–Z `LazyColumn`), `SearchSourcesScreen` (6 kaynak, `apps` kilitli açık), `WebSearchEngineScreen` (4 motor, seçili onay işaretli).
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/WallpaperStyleScreen.kt` — Canlı `184×398 dp` önizleme, duvar kâğıdı satırı, 6 renk dairesi, tema seçici ve "Tüm simgeleri temaya uydur" kartı.

## Değişen dosyalar
- `core/model/src/main/kotlin/com/shurai/ruby/core/model/Settings.kt` — `ColorSchemeId` (`TELA, YAKUT, GECE, LAVANTA, KEHRIBAR, DINAMIK`), `WebSearchEngine` (`searchUrl`), `SearchProviderIds`, `Settings.glanceEnabled`, `Settings.disabledSearchProviders`, `Settings.webSearchEngine`.
- `core/data/src/main/kotlin/com/shurai/ruby/core/data/SettingsRepository.kt` — Yeni DataStore anahtarları ve setter'lar (`setGlanceEnabled`, `setSearchProviderEnabled`, `setDisabledSearchProviders`, `setWebSearchEngine`; `apps` kapatılamaz).
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/IconProvider.kt` — Monochrome olmayan simgeler için `themeMask` (%66 ölçekli ortalanmış ön plan; ortalama alfa < %8 ise tam simge yedeği; `LruCache` içinde önbellekli).
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/SystemActions.kt` — `openWallpaperPicker` (`Intent.createChooser`) kaldırıldı.
- `core/platform/src/main/kotlin/com/shurai/ruby/core/platform/PlatformModule.kt` — `WallpaperSource` singleton olarak eklendi.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyColors.kt` — `Yakut`, `Gece`, `Lavanta`, `Kehribar` paletleri ve Android 12+ `dynamicRubyColors`.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyTheme.kt` — `ColorSchemeId.DINAMIK` desteği (`LocalConfiguration` ile yeniden hesaplanır).
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/wallpaper/RubyWallpaper.kt` — Sabit tela yerine etkin `RubyTheme.colors`'tan (`zemin`/`vurgu`) türetilen 4 duraklı palet ve `vurgu` ışıma.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/AppIconLoader.kt` — `AppIconImage.themeMask` alanı eklendi.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/AppIcon.kt` — `AppIconBadge` içinde `themeMask` için `ColorFilter.colorMatrix` çift ton (`ton` → `tonUstu`, alfa korunur).
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/icon/RubyIcons.kt` — `ChevronRight`, `Check`, `Home`, `GridView`, `CalendarToday`, `Public`, `SystemUpdate`, `PhotoLibrary`, `OpenInNew` vektörleri.
- `app/src/main/kotlin/com/shurai/ruby/PlatformAppIconLoader.kt` — `themeMask` `ImageBitmap` köprüsü.
- `app/src/main/kotlin/com/shurai/ruby/RubyRoot.kt` — Navigation 3 grafiğine `WallpaperStyle`, `HiddenApps`, `SearchSources`, `WebSearchEngine` rotaları ve `HomeScreen.onOpenWallpaperStyle` bağlandı.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/vm/HomeViewModel.kt` — `glanceEnabled` eklendi, `OpenWallpaperPicker` kaldırıldı.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/ui/HomeScreen.kt` — `glanceEnabled` kapalıyken `AtAGlanceHeader` gizlenir; boş alan menüsü → "Duvar kâğıdı ve renk" artık `onOpenWallpaperStyle` çağırır.
- `feature/home/src/main/res/values/strings.xml` ve `values-tr/strings.xml` — Artık kullanılmayan `home_wallpaper_chooser` kaldırıldı.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/vm/SettingsViewModel.kt` — `AppsRepository`, `WallpaperSource` ve yeni ayar olayları.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/di/SettingsModule.kt` — `SettingsViewModel` ve `WallpaperStyleViewModel` bağlandı.
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsScreen.kt` — Figma `180:894` düzeniyle yeniden yazıldı; eski Görünüm grubu kaldırıldı.
- `feature/settings/src/main/res/values/strings.xml` ve `values-tr/strings.xml` — Tüm yeni EN/TR metinler ve `settings_hidden_apps_count` plurals.

## Claude'un manifest / bağlama işleri
1. **`app/src/main/AndroidManifest.xml` içine eklenmeli:**
   - Normal izin (yedek `WallpaperManager.setStream` yolu için):
     ```xml
     <uses-permission android:name="android.permission.SET_WALLPAPER" />
     ```
   - `<queries>` bloğuna (Android 11+ paket görünürlüğü; "Diğer" kutusunun `queryIntentActivities(ACTION_SET_WALLPAPER)` ile sistem duvar kâğıdı uygulamasını görebilmesi için):
     ```xml
     <intent>
         <action android:name="android.intent.action.SET_WALLPAPER" />
     </intent>
     ```
2. **03b entegrasyonu:** `Settings.disabledSearchProviders` (`apps`, `shortcuts`, `contacts`, `settings`, `calculator`, `web`) ve `Settings.webSearchEngine` (`WebSearchEngine.searchUrl`) hazır; 03b birleştirildiğinde doğrudan çalışır.

## Emin olunmayan API'ler (derleme ve telefonda kontrol edilmeli)
- **`WallpaperManager.addOnColorsChangedListener` + `getCropAndSetWallpaperIntent`:** SAM lambda uyumu ve Photo Picker URI'sinin (`content://media/picker/...`) hedef cihazda sistem kırpma ekranınca kabul edilip edilmediği (reddedilirse `setWallpaperFromUri` IO yedeği devreye girer).
- **Compose `ColorMatrix` 5. sütun (0..255) ve `AppIconBadge` çift ton sonucu:** Monochrome olmayan farklı simgelerde (açık/koyu/dolu) okunaklılık ve ön plan alfa eşiği (`%8`) telefonda doğrulanmalı.
- **Material 3 dinamik renk alanları (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHighest`):** Compose BOM `2026.12.00` ile derlemede doğrulanmalı.
- **`ActivityResultContracts.PickVisualMedia`:** `ruby.android.feature` içindeki `androidx-activity-compose` üzerinden geçişli gelir; `feature:settings` derlenirken doğrudan çözümlendiği kontrol edilmeli.

# Görev 05a Raporu — Hareket dili: menüler ve alt sayfalar

## Değişen ve eklenen dosyalar
- `core/designsystem/build.gradle.kts` — `RubyBottomSheet` içinde `BackHandler` kullanmak için mevcut katalogdaki `libs.androidx.activity.compose` eklendi (yeni kütüphane yok).
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/theme/RubyMotion.kt` — `MENU = 180`, `CIKIS = 130`, `SAYFA = 280`, `SAYFA_CIKIS = 182`, `POP = 300`, `MENU_PRESS = 120`, eğriler (`EaseCikis`, `EaseGiris`, `EaseAc`, `EaseYay`) ve yardımcılar (`menuEnter`, `menuExit`, `sheetEnter`, `sheetExit`, `scrimEnter`, `scrimExit`, `popSpec`, varsayılan parametreli `tweenSpec(durationMillis, easing)`).
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/RubyOverlays.kt` — `rememberRetained`, `RubyScrim`, `RubyAnimatedPopup`, `Modifier.rubyMenuPressHighlight` (120 ms `yuzey3` nötr basma dolgusu), `blockTouchesWhen`, ayrıca ekran görüntüsü testleri için durumsuz `RubyScrimFrame` ve `RubyPopupFrame`.
- `core/designsystem/src/main/kotlin/com/shurai/ruby/core/designsystem/component/RubyBottomSheet.kt` — `RubyBottomSheet` (280 ms `EaseAc` açılış, 182 ms `EaseGiris` kapanış, 1:1 sürükleme + orantılı perde, `nestedScroll` en üst devri, %30 / >0.5 px/ms + ≥24 dp kapanış eşiği, 100–200 ms hızlı kapanış, yayla geri oturma, `BackHandler`, 28 dp üst köşe `yuzey1`, 32×4 dp `kenar` tutamaç, içeride `navigationBars`), `LocalRubyBottomSheetDismiss` ve testler için durumsuz `RubyBottomSheetFrame`.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerAppMenu.kt` — `RubyScrim` + `RubyAnimatedPopup` (basılan simgenin merkezini kök alır), `rememberRetained` + `state: DrawerAppMenuState?`, `BackHandler`, 120 ms `yuzey3` basma vurgusu, testler için `DrawerAppMenuPreview`.
- `feature/drawer/src/main/kotlin/com/shurai/ruby/feature/drawer/ui/DrawerHiddenAppsSheet.kt` — `RubyBottomSheet`'e geçirildi (`visible: Boolean = true` eklendi), 44 dp düğmelere `rubyMenuPressHighlight`.
- `feature/home/src/main/kotlin/com/shurai/ruby/feature/home/widget/WidgetPickerSheet.kt` — `WidgetPickerOverlay` `RubyBottomSheet`'e geçirildi (`visible: Boolean = true`), ortak `WidgetPickerSheetBody` ayrıldı (`WidgetPickerSheetContent` mevcut `19-widget-ekle.png` testi için korundu).
- `feature/settings/src/main/kotlin/com/shurai/ruby/feature/settings/ui/SettingsComponents.kt` — `SettingsPickerSheet` `RubyBottomSheet`'e geçirildi (`visible: Boolean = true`); `RubyScrim` + merkez köklü `RubyAnimatedPopup` kullanan `SettingsConfirmDialog` eklendi.
- `app/src/test/kotlin/com/shurai/ruby/EkranGoruntusuTest.kt` — yalnızca iki yeni test fonksiyonu eklendi: `hareketMenuAcilisYarim` (`40-menu-acilis-yarim.png`) ve `hareketAltSayfaVeSurukleme` (`41-alt-sayfa.png`, `42-alt-sayfa-surukleniyor.png`). Var olan testlere dokunulmadı.
- `feature/search/**` — incelendi; `SearchOverlay` tam ekran arama katmanı, içinde açılır menü/alt sayfa/iletişim kutusu yok, değişiklik gerekmedi.

## İmzalar (05b ile birebir uyum)
Paket: `com.shurai.ruby.core.designsystem.component`
```kotlin
@Composable fun <T : Any> rememberRetained(value: T?): T?
@Composable fun RubyScrim(visible: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, alpha: Float = 0.5f)
@Composable fun RubyAnimatedPopup(
    visible: Boolean,
    transformOrigin: TransformOrigin,
    modifier: Modifier = Modifier,
    onExitFinished: () -> Unit = {},
    content: @Composable () -> Unit,
)
@Composable fun RubyBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    scrimAlpha: Float = 0.5f,
    dragHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
)
```
Ek yardımcılar (isteğe bağlı, 05b de kullanabilir):
- `Modifier.rubyMenuPressHighlight(onClick: () -> Unit, enabled: Boolean = true, role: Role = Role.Button): Modifier`
- `LocalRubyBottomSheetDismiss` (`staticCompositionLocalOf<(() -> Unit)?>`)
- Testler için durumsuz: `RubyScrimFrame`, `RubyPopupFrame`, `RubyBottomSheetFrame`

## Emin olunmayan API / çalışma zamanı noktaları
- Kabuk/Gradle kapalı olduğu için derleme ve Roborazzi çıktısı bu oturumda doğrulanmadı.
- `RubyBottomSheet` içinde `scope.launch(start = CoroutineStart.UNDISPATCHED) { openProgress.snapTo(...) }` ile 1:1 sürükleme güncelleniyor; aynı anda hem `nestedScroll` hem `draggable` bir `LazyColumn` içinde hızlı yön değiştirmelerde cihazda elle test edilmeli.
- `RubyBottomSheet` iç `requestClose` akışı perde/geri/sürükleme kapanışında önce animasyonu bitirip sonra `onDismissRequest()` çağırır; bu sayede `DrawerOverlay.kt`, `HomeScreen.kt` ve `SettingsScreen.kt`'ye dokunmadan bile kapanış animasyonu oynar. Ancak dışarıdan gelen kapatmalarda (`ResetOverlays`, Ana ekran tuşu, `WidgetPicker`'da seçim sonrası VM'in kapatması) aşağıdaki çağırıcı sadeleştirmeleri gerekir.

## Claude'un yapacakları
1. Derleme ve testler:
   - `./gradlew :app:assembleDebug`
   - `./gradlew :app:recordRoborazziDebug` ve üretilen `40-menu-acilis-yarim.png`, `41-alt-sayfa.png`, `42-alt-sayfa-surukleniyor.png` ile mevcut `23-cekmece-gizli.png` ve `19-widget-ekle.png` görsellerini incele.
2. Sahiplik dışı dosyalarda kapanış animasyonu için küçük çağırıcı güncellemeleri (05b birleştirmesiyle birlikte):
   - `feature/drawer/.../ui/DrawerOverlay.kt`: `state.appMenu?.let` ve `if (state.hiddenSheetOpen)` sarmalayıcılarını kaldırıp doğrudan `state = state.appMenu` ve `visible = state.hiddenSheetOpen` geçir.
   - `feature/home/.../ui/HomeScreen.kt`: `if (state.widgetPickerOpen)` sarmalayıcısını kaldırıp `WidgetPickerOverlay(..., visible = state.widgetPickerOpen)` geçir.
   - `feature/settings/.../ui/SettingsScreen.kt`: `when (activePicker)` yerine `rememberRetained(activePicker)` + `visible = activePicker != null` kullan.
   - `feature/settings/.../ui/SettingsSubScreens.kt`: `BackupContent` içindeki `AlertDialog` (satır 896–942) yerine `rememberRetained(backupState.pendingRestore)` + `SettingsConfirmDialog` kullan.

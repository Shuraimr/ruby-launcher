// Screenshot tests: render screens and widgets on the PC (Robolectric) so they can be inspected without a phone.
// Run: ./gradlew :app:recordRoborazziDebug → PNGs in app/build/outputs/roborazzi/.
// Ekran görüntüsü testleri: ekranları ve widget'ları bilgisayarda (Robolectric) çizer; telefonsuz bakılabilir.
// Çalıştır: ./gradlew :app:recordRoborazziDebug → PNG'ler app/build/outputs/roborazzi/ içinde.
package com.shurai.ruby

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect as ComposeRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.NetworkNoticeSheetBody
import com.shurai.ruby.core.designsystem.component.RubyBottomSheetFrame
import com.shurai.ruby.core.designsystem.icon.AppIconImage
import com.shurai.ruby.core.designsystem.icon.AppIconLoader
import com.shurai.ruby.core.designsystem.icon.LocalAppIconLoader
import com.shurai.ruby.core.designsystem.icon.extractDominantHue
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.wallpaper.LocalBackdrop
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.createStaticBackdropState
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.BatteryStyle
import com.shurai.ruby.core.model.BatteryWidgetOptions
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ClockColorMode
import com.shurai.ruby.core.model.ClockStyle
import com.shurai.ruby.core.model.ClockWidgetOptions
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.FocusTimerPhase
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.GlanceWidgetOptions
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.NoteWidgetOptions
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.model.WallpaperScrollMode
import com.shurai.ruby.core.model.WeatherData
import com.shurai.ruby.core.model.WeatherHourlyPoint
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.model.WmoWeatherKind
import com.shurai.ruby.core.model.toOptionsMap
import com.shurai.ruby.core.platform.FilePermissionState
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.platform.widget.extractAlbumArtColors
import com.shurai.ruby.core.update.UpdateUiModel
import com.shurai.ruby.core.update.Version
import com.shurai.ruby.feature.search.R as SearchR
import com.shurai.ruby.feature.search.provider.FileCategory
import com.shurai.ruby.feature.search.provider.SearchResult
import com.shurai.ruby.feature.search.ui.SearchContainerTransform
import com.shurai.ruby.feature.search.ui.SearchContent
import com.shurai.ruby.feature.search.vm.SearchScope
import com.shurai.ruby.feature.search.vm.SearchSection
import com.shurai.ruby.feature.search.vm.SearchUiState
import com.shurai.ruby.feature.search.vm.TopAppMatch
import com.shurai.ruby.feature.search.vm.TopMatchShortcut
import com.shurai.ruby.feature.settings.ui.BackupContent
import com.shurai.ruby.feature.settings.ui.GesturesContent
import com.shurai.ruby.feature.settings.ui.PrivacyContent
import com.shurai.ruby.feature.settings.ui.SearchSettingsContent
import com.shurai.ruby.feature.settings.ui.SettingsContent
import com.shurai.ruby.feature.settings.ui.UiStyleContent
import com.shurai.ruby.feature.settings.ui.WallpaperAdjustContent
import com.shurai.ruby.feature.settings.ui.WallpaperStyleContent
import com.shurai.ruby.feature.settings.vm.BackupStatus
import com.shurai.ruby.feature.settings.vm.BackupUiState
import com.shurai.ruby.feature.settings.vm.SettingsUiState
import com.shurai.ruby.feature.settings.vm.UiStyleUiState
import com.shurai.ruby.feature.settings.vm.WallpaperStyleUiState
import com.shurai.ruby.feature.home.platform.AtAGlanceInfo
import com.shurai.ruby.feature.drawer.ui.DrawerAppMenuPreview
import com.shurai.ruby.feature.drawer.ui.DrawerContent
import com.shurai.ruby.feature.drawer.vm.DrawerAppMenuState
import com.shurai.ruby.feature.drawer.vm.DrawerLetter
import com.shurai.ruby.feature.drawer.vm.DrawerMenuAnchor
import com.shurai.ruby.feature.drawer.vm.DrawerShortcutRow
import com.shurai.ruby.feature.drawer.vm.DrawerUiState
import com.shurai.ruby.feature.home.ui.DraggedItem
import com.shurai.ruby.feature.home.ui.FolderDropHint
import com.shurai.ruby.feature.home.ui.FolderDropKind
import com.shurai.ruby.feature.home.ui.HomeContent
import com.shurai.ruby.feature.home.ui.HomeDragUiState
import com.shurai.ruby.feature.home.ui.WidgetResizeUiState
import com.shurai.ruby.feature.home.vm.AppMenuState
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import com.shurai.ruby.feature.home.vm.HomeUiState
import com.shurai.ruby.feature.home.vm.MenuAnchor
import com.shurai.ruby.feature.home.vm.OpenFolderState
import com.shurai.ruby.feature.home.vm.ShortcutRow
import com.shurai.ruby.feature.home.widget.AgendaDayItem
import com.shurai.ruby.feature.home.widget.AgendaEventItem
import com.shurai.ruby.feature.home.widget.AgendaWidget
import com.shurai.ruby.feature.home.widget.AgendaWidgetState
import com.shurai.ruby.feature.home.widget.BatteryWidget
import com.shurai.ruby.feature.home.widget.BatteryWidgetState
import com.shurai.ruby.feature.home.widget.BluetoothBatteryUi
import com.shurai.ruby.feature.home.widget.CalendarMonthWidgetState
import com.shurai.ruby.feature.home.widget.ClockWidget
import com.shurai.ruby.feature.home.widget.ClockWidgetState
import com.shurai.ruby.feature.home.widget.ContactsWidget
import com.shurai.ruby.feature.home.widget.ContactsWidgetState
import com.shurai.ruby.feature.home.widget.GlanceWidgetState
import com.shurai.ruby.feature.home.widget.HomeWidgetsUiState
import com.shurai.ruby.feature.home.widget.MusicCompactWidget
import com.shurai.ruby.feature.home.widget.MusicWidget
import com.shurai.ruby.feature.home.widget.MusicWidgetState
import com.shurai.ruby.feature.home.widget.PhotoWidgetState
import com.shurai.ruby.feature.home.widget.QuickWidget
import com.shurai.ruby.feature.home.widget.QuickWidgetState
import com.shurai.ruby.feature.home.widget.StarredContactUi
import com.shurai.ruby.feature.home.widget.StorageWidgetState
import com.shurai.ruby.feature.home.widget.TimerWidgetState
import com.shurai.ruby.feature.home.widget.WeatherWidgetState
import com.shurai.ruby.feature.home.widget.WidgetDimensions
import com.shurai.ruby.feature.home.widget.WidgetPickerSheetBody
import com.shurai.ruby.feature.home.widget.WidgetPickerSheetContent
import com.shurai.ruby.feature.home.widget.WidgetSettingsSheetBody
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Test
import org.junit.runner.Description
import org.junit.runner.RunWith
import org.junit.runners.model.Statement
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// Plain Application: RubyApp would start Koin with real platform services.
// Düz Application: RubyApp gerçek platform servisleriyle Koin başlatırdı.
@Config(sdk = [36], qualifiers = "tr-w390dp-h844dp-xxhdpi", application = Application::class)
class EkranGoruntusuTest {

    @Test
    fun yaziTipleriVeDuvar() {
        captureRoboImage("build/outputs/roborazzi/00-yazi-tipleri.png") {
            Column {
                FontChoice.entries.forEach { font ->
                    RubyTheme(themeMode = ThemeMode.DARK, font = font) {
                        Box(Modifier.background(RubyTheme.colors.zemin).padding(12.dp)) {
                            Text(
                                "${font.name}: Çekmece ğüşıöç İ 0123",
                                style = MaterialTheme.typography.titleLarge,
                                color = RubyTheme.colors.yazi,
                            )
                        }
                    }
                }
                RubyTheme(themeMode = ThemeMode.DARK) {
                    RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                }
            }
        }
    }

    @Test
    fun widgetMuzik() {
        val state = fakeMusicState()
        captureDarkAndLight("10-muzik") {
            MusicWidget(
                state = state,
                onAction = {},
                modifier = Modifier.size(WidgetDimensions.Width4x, WidgetDimensions.Height2Rows),
            )
        }
    }

    @Test
    fun widgetMuzikIzin() {
        val state = MusicWidgetState(hasPermission = false)
        captureDarkAndLight("11-muzik-izin") {
            MusicWidget(
                state = state,
                onAction = {},
                modifier = Modifier.size(WidgetDimensions.Width4x, WidgetDimensions.Height2Rows),
            )
        }
    }

    @Test
    fun widgetMuzikKompakt() {
        val state = fakeMusicState()
        captureDarkAndLight("12-muzik-kompakt") {
            MusicCompactWidget(
                state = state,
                onAction = {},
                modifier = Modifier.size(WidgetDimensions.Width4x, WidgetDimensions.Height1Row),
            )
        }
    }

    @Test
    fun widgetTakvim() {
        val state = fakeAgendaState()
        captureDarkAndLight("13-takvim") {
            AgendaWidget(
                state = state,
                onAction = {},
                modifier = Modifier.size(WidgetDimensions.Width4x, WidgetDimensions.Height2Rows),
            )
        }
    }

    @Test
    fun widgetSaat() {
        val state = fakeClockState()
        captureDarkAndLight("14-saat") {
            ClockWidget(
                state = state,
                onAction = {},
                modifier = Modifier.size(WidgetDimensions.Width2x2, WidgetDimensions.Height2Rows),
            )
        }
    }

    @Test
    fun widgetPil() {
        val dualState = fakeBatteryDualState()
        val lowSingleState = BatteryWidgetState(
            phoneLevel = 16,
            isCharging = false,
            chargeRemainingMinutes = null,
            bluetoothDevice = null,
        )
        captureDarkAndLight("15-pil") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BatteryWidget(
                    state = dualState,
                    onAction = {},
                    modifier = Modifier.size(WidgetDimensions.Width2x2, WidgetDimensions.Height2Rows),
                )
                BatteryWidget(
                    state = lowSingleState,
                    onAction = {},
                    modifier = Modifier.size(WidgetDimensions.Width2x2, WidgetDimensions.Height2Rows),
                )
            }
        }
    }

    @Test
    fun widgetHizli() {
        val state = fakeQuickState()
        captureDarkAndLight("16-hizli") {
            QuickWidget(
                state = state,
                onAction = {},
                modifier = Modifier.size(WidgetDimensions.Width4x, WidgetDimensions.Height1Row),
            )
        }
    }

    @Test
    fun widgetKisiler() {
        val state = fakeContactsState()
        captureDarkAndLight("17-kisiler") {
            ContactsWidget(
                state = state,
                onAction = {},
                modifier = Modifier.size(WidgetDimensions.Width4x, WidgetDimensions.Height1Row),
            )
        }
    }

    @Test
    fun anaEkranWidgetli() {
        val iconLoader = FakeAppIconLoader()
        val homeState = fakeHomeUiState()
        val widgets = fakeAllWidgetsState()

        captureRoboImage("build/outputs/roborazzi/18-ana-ekran-widgetli.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = homeState,
                            widgetStates = widgets,
                            onWallpaper = true,
                            onEvent = {},
                        )
                    }
                }
            }
        }

        captureRoboImage("build/outputs/roborazzi/18-ana-ekran-widgetli-acik.png") {
            RubyTheme(themeMode = ThemeMode.LIGHT) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = false, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = homeState,
                            widgetStates = widgets,
                            onWallpaper = true,
                            onEvent = {},
                        )
                    }
                }
            }
        }
    }

    @Test
    fun widgetEkleSayfasi() {
        val widgets = fakeAllWidgetsState()

        captureRoboImage("build/outputs/roborazzi/19-widget-ekle.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(RubyTheme.colors.zemin),
                ) {
                    WidgetPickerSheetContent(
                        widgetStates = widgets,
                        errorMessage = null,
                        onSelect = {},
                        onDismiss = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        captureRoboImage("build/outputs/roborazzi/19-widget-ekle-acik.png") {
            RubyTheme(themeMode = ThemeMode.LIGHT) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(RubyTheme.colors.zemin),
                ) {
                    WidgetPickerSheetContent(
                        widgetStates = widgets,
                        errorMessage = null,
                        onSelect = {},
                        onDismiss = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-w390dp-h844dp-xxhdpi", application = Application::class)
    fun ayarlarUstVeAcik() {
        val state = fakeSettingsUiState()

        captureRoboImage("build/outputs/roborazzi/30-ayarlar-ust.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                SettingsContent(
                    state = state,
                    onEvent = {},
                    scrollState = ScrollState(initial = 0),
                )
            }
        }

        captureRoboImage("build/outputs/roborazzi/34-ayarlar-acik.png") {
            RubyTheme(themeMode = ThemeMode.LIGHT) {
                SettingsContent(
                    state = state.copy(
                        settings = state.settings.copy(themeMode = ThemeMode.LIGHT),
                    ),
                    onEvent = {},
                    scrollState = ScrollState(initial = 0),
                )
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-w390dp-h844dp-xxhdpi", application = Application::class)
    fun ayarlarAlt() {
        val state = fakeSettingsUiState()

        captureRoboImage("build/outputs/roborazzi/31-ayarlar-alt.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                SettingsContent(
                    state = state,
                    onEvent = {},
                    // Large initial offset clamps to the bottom so lower sections + About card are captured.
                    // Büyük başlangıç kaydırması en alta yaslanır; alt bölümler ve Hakkında kartı görünür.
                    scrollState = ScrollState(initial = 2400),
                )
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-w390dp-h844dp-xxhdpi", application = Application::class)
    fun ayarlarHareketler() {
        val state = fakeSettingsUiState().copy(
            settings = fakeSettingsUiState().settings.copy(
                doubleTap = DoubleTapAction.LOCK_SCREEN,
            ),
            lockServiceEnabled = false,
        )

        captureRoboImage("build/outputs/roborazzi/32-hareketler.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                GesturesContent(
                    state = state,
                    onEvent = {},
                )
            }
        }
    }

    @Test
    @Config(sdk = [36], qualifiers = "tr-w390dp-h844dp-xxhdpi", application = Application::class)
    fun ayarlarYedek() {
        val backupState = BackupUiState(
            busy = false,
            status = BackupStatus.Restored(skippedAppsCount = 2),
        )

        captureRoboImage("build/outputs/roborazzi/33-yedek.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                BackupContent(
                    backupState = backupState,
                )
            }
        }
    }

    private fun fakeSettingsUiState(): SettingsUiState {
        val hiddenA = AppEntry(AppKey("com.fake.hidden1", "com.fake.hidden1.Main", 0L), "Gizli 1", false)
        val hiddenB = AppEntry(AppKey("com.fake.hidden2", "com.fake.hidden2.Main", 0L), "Gizli 2", false)
        return SettingsUiState(
            settings = Settings(
                themeMode = ThemeMode.DARK,
                colorScheme = ColorSchemeId.TELA,
                font = FontChoice.MAPLE_MONO,
                iconShape = IconShape.ROUNDED,
                iconCornerPercent = 50,
                gridColumns = 4,
                gridRows = 5,
                glanceEnabled = true,
                layoutLocked = false,
                hiddenApps = setOf(hiddenA.key.id, hiddenB.key.id),
                disabledSearchProviders = setOf(SearchProviderIds.CONTACTS),
                webSearchEngine = WebSearchEngine.DUCKDUCKGO,
                notificationDots = true,
            ),
            allApps = listOf(hiddenA, hiddenB),
            placedWidgets = listOf(WidgetKind.CLOCK, WidgetKind.BATTERY, WidgetKind.MUSIC),
            isDefaultHome = false,
            notificationListenerGranted = true,
            lockServiceEnabled = false,
            versionName = "0.2.0",
            updateState = UpdateUiModel.Available(
                version = Version(0, 2, 1),
                notes = "Ayarlar v2 ve hareketler.",
                apkUrl = "https://github.com/Shuraimr/ruby-launcher/releases/download/v0.2.1/ruby.apk",
                apkName = "ruby.apk",
                sizeBytes = 4_200_000L,
                sha256 = "0".repeat(64),
            ),
        )
    }

    private fun captureDarkAndLight(baseName: String, content: @Composable () -> Unit) {
        captureRoboImage("build/outputs/roborazzi/$baseName.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                Box(
                    modifier = Modifier
                        .background(RubyTheme.colors.zemin)
                        .padding(16.dp),
                ) {
                    content()
                }
            }
        }
        captureRoboImage("build/outputs/roborazzi/$baseName-acik.png") {
            RubyTheme(themeMode = ThemeMode.LIGHT) {
                Box(
                    modifier = Modifier
                        .background(RubyTheme.colors.zemin)
                        .padding(16.dp),
                ) {
                    content()
                }
            }
        }
    }

    private fun fakeMusicState(): MusicWidgetState {
        val artBmp = createFakeAlbumArt()
        val palette = extractAlbumArtColors(artBmp)
        return MusicWidgetState(
            hasPermission = true,
            hasActiveTrack = true,
            title = "Gecenin Rengi",
            artist = "Kaan Boşnak",
            album = "Yüzyüzeyken",
            artwork = artBmp.asImageBitmap(),
            artSurfaceColor = Color(palette.surfaceArgb),
            artAccentColor = Color(palette.accentArgb),
            artOnSurfaceColor = Color(palette.onSurfaceArgb),
            artOnAccentColor = Color(palette.onAccentArgb),
            durationMs = 234_000L,
            positionMs = 102_000L,
            isPlaying = true,
            sourceAppLabel = "Spotify",
            outputDeviceName = "Buds Pro",
            isExternalOutput = true,
            canShuffle = true,
            isShuffleOn = true,
            hasLikeAction = true,
            isLiked = true,
        )
    }

    private fun fakeAgendaState(): AgendaWidgetState = AgendaWidgetState(
        hasPermission = true,
        days = listOf(
            AgendaDayItem("Cmt", 12, isToday = true, eventCount = 2, dayStartMillis = 1L),
            AgendaDayItem("Paz", 13, isToday = false, eventCount = 1, dayStartMillis = 2L),
            AgendaDayItem("Pzt", 14, isToday = false, eventCount = 3, dayStartMillis = 3L),
            AgendaDayItem("Sal", 15, isToday = false, eventCount = 0, dayStartMillis = 4L),
            AgendaDayItem("Çar", 16, isToday = false, eventCount = 2, dayStartMillis = 5L),
            AgendaDayItem("Per", 17, isToday = false, eventCount = 1, dayStartMillis = 6L),
            AgendaDayItem("Cum", 18, isToday = false, eventCount = 0, dayStartMillis = 7L),
        ),
        upcomingEvents = listOf(
            AgendaEventItem(
                eventId = 10L,
                title = "Tasarım gözden geçirme",
                timeRangeText = "14:00 – 15:00",
                allDay = false,
                location = "Google Meet",
                calendarColor = Color(0xFF5ED8C6),
                startsInMinutes = 45,
                meetingUrl = "https://meet.google.com/abc-defg-hij",
            ),
            AgendaEventItem(
                eventId = 11L,
                title = "Spor salonu",
                timeRangeText = "18:30 – 19:45",
                allDay = false,
                location = "Kadıköy",
                calendarColor = Color(0xFFFFB74D),
                startsInMinutes = 90,
                meetingUrl = null,
            ),
        ),
    )

    private fun fakeClockState(): ClockWidgetState = ClockWidgetState(
        hour = 10,
        minute = 10,
        dayLabel = "Cmt 12",
        nextAlarmText = "07:30",
    )

    private fun fakeBatteryDualState(): BatteryWidgetState = BatteryWidgetState(
        phoneLevel = 78,
        isCharging = true,
        chargeRemainingMinutes = 35,
        bluetoothDevice = BluetoothBatteryUi(name = "Buds Pro", level = 64),
    )

    private fun fakeQuickState(): QuickWidgetState = QuickWidgetState(
        torchAvailable = true,
        torchOn = true,
        wifiEnabled = true,
        wifiConnected = true,
        wifiSsid = "Ev-5G",
        bluetoothEnabled = true,
        bluetoothDeviceName = "Buds Pro",
        dndPolicyGranted = true,
        dndOn = false,
    )

    private fun fakeContactsState(): ContactsWidgetState = ContactsWidgetState(
        hasPermission = true,
        contacts = listOf(
            StarredContactUi(1L, "k1", "Ayşe Demir", "+905551112233", hasUnread = true),
            StarredContactUi(2L, "k2", "Mehmet Kaya", "+905551112244", hasUnread = false),
            StarredContactUi(3L, "k3", "Zeynep Ak", "+905551112255", hasUnread = false),
            StarredContactUi(4L, "k4", "Can Yılmaz", "+905551112266", hasUnread = true),
        ),
    )

    private fun fakeAllWidgetsState(): HomeWidgetsUiState = HomeWidgetsUiState(
        music = fakeMusicState(),
        agenda = fakeAgendaState(),
        clock = fakeClockState(),
        battery = fakeBatteryDualState(),
        quick = fakeQuickState(),
        contacts = fakeContactsState(),
    )

    private fun fakeHomeUiState(): HomeUiState {
        fun app(id: Long, pkg: String, label: String, x: Int, y: Int) = HomeGridSlot.App(
            placedItemId = id,
            entry = AppEntry(AppKey(pkg, "$pkg.Main", 0L), label, isWork = false),
            x = x,
            y = y,
        )

        val dock = listOf(
            app(1L, "com.fake.phone", "Telefon", 0, 0),
            app(2L, "com.fake.sms", "Mesajlar", 1, 0),
            app(3L, "com.fake.browser", "Tarayıcı", 2, 0),
            app(4L, "com.fake.camera", "Kamera", 3, 0),
        )
        val grid = listOf(
            HomeGridSlot.Widget(100L, WidgetKind.CLOCK, x = 0, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(101L, WidgetKind.BATTERY, x = 2, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(102L, WidgetKind.MUSIC, x = 0, y = 2, spanX = 4, spanY = 2),
            app(10L, "com.fake.calendar", "Takvim", 0, 4),
            app(11L, "com.fake.gallery", "Galeri", 1, 4),
            app(12L, "com.fake.maps", "Haritalar", 2, 4),
            app(13L, "com.fake.notes", "Notlar", 3, 4),
        )
        return HomeUiState(
            atAGlance = AtAGlanceInfo("Cumartesi, 12 Aralık", "07:30"),
            // Clock widget is on the screen, so at-a-glance is hidden automatically.
            // Saat widget'ı ekranda olduğu için bir bakışta başlığı otomatik gizlenir.
            glanceEnabled = false,
            gridColumns = 4,
            iconStyle = IconStyle.ORIGINAL,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = 50,
            dockItems = dock,
            gridItems = grid,
        )
    }

    private fun createFakeAlbumArt(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                size.toFloat(),
                size.toFloat(),
                intArrayOf(0xFF1A2847.toInt(), 0xFF4C2B6B.toInt(), 0xFFE66B8A.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFB86C.toInt() }
        canvas.drawCircle(size * 0.68f, size * 0.34f, size * 0.18f, discPaint)
        return bmp
    }

    // Drawer v2: open, scrolled (search pill → settings bar), letter scrubber bubble, hidden apps sheet.
    // Çekmece v2: açık, kaydırılmış (arama hapı → ayar çubuğu), harf balonu, gizli uygulamalar sayfası.
    @Test
    fun cekmece() {
        val base = fakeDrawerState()
        drawerShot("20-cekmece-acilis", base)
        drawerShot("21-cekmece-kaydirilmis", base, firstItem = 14)
        drawerShot("22-cekmece-harf", base, scrubLetter = "M")
        drawerShot("23-cekmece-gizli", base.copy(hiddenSheetOpen = true))
    }

    private fun drawerShot(
        name: String,
        state: DrawerUiState,
        firstItem: Int = 0,
        scrubLetter: String? = null,
    ) {
        val iconLoader = FakeAppIconLoader()
        for (dark in listOf(true, false)) {
            val file = if (dark) name else "$name-acik"
            captureRoboImage("build/outputs/roborazzi/$file.png") {
                RubyTheme(themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT) {
                    CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                        // Scroll after the first frame, like a finger would, so the search pill → settings bar morph runs.
                        // İlk kareden sonra parmak gibi kaydır ki arama hapı → ayar çubuğu dönüşümü çalışsın.
                        val gridState = rememberLazyGridState()
                        LaunchedEffect(firstItem) {
                            if (firstItem > 0) {
                                withFrameNanos { }
                                gridState.scrollToItem(firstItem)
                            }
                        }
                        DrawerContent(
                            state = state,
                            gridState = gridState,
                            onEvent = {},
                            onOpenSearch = {},
                            onOpenSettings = {},
                            modifier = Modifier.fillMaxSize(),
                            initialScrubLetter = scrubLetter,
                        )
                    }
                }
            }
        }
    }

    private fun fakeDrawerState(): DrawerUiState {
        val names = listOf(
            "Ajanda", "Alarm", "Banka", "Bilet", "Çeviri", "Dosyalar", "Drive", "E-posta", "Fener",
            "Fotoğraflar", "Galeri", "Haritalar", "Hava", "İndirilenler", "Kamera", "Kişiler", "Kitaplar",
            "Mesajlar", "Metro", "Müzik", "Notlar", "Oyunlar", "Ödeme", "Pasaport", "Podcast", "rubychat",
            "Saat", "Sağlık", "Spotify", "Şifreler", "Takvim", "Tarayıcı", "Telefon", "Termux", "Üniversite",
            "Video", "VPN", "Yemek", "YouTube", "Zamanlayıcı",
        )
        val apps = names.map { AppEntry(AppKey("com.fake.${it.lowercase()}", "Main", 0L), it, isWork = false) }
        val letters = ArrayList<DrawerLetter>()
        val itemLetters = apps.mapIndexed { i, a ->
            val l = a.label.first().uppercase(java.util.Locale.forLanguageTag("tr"))
            if (letters.none { it.label == l }) letters.add(DrawerLetter(l, i))
            l
        }
        return DrawerUiState(
            apps = apps,
            frequentApps = listOf(apps[25], apps[28], apps[14], apps[17]),
            newAppIds = setOf(apps[33].key.id),
            hiddenApps = listOf(apps[22], apps[2]),
            letters = letters,
            itemLetters = itemLetters,
        )
    }

    // Motion language v0.3.0: mid-open context menu (scale ~0.96, alpha ~0.5) rooted at the pressed icon.
    // Hareket dili v0.3.0: açılış ortasında bağlam menüsü (ölçek ~0.96, saydamlık ~0.5), basılan simge köklü.
    @Test
    fun hareketMenuAcilisYarim() {
        val iconLoader = FakeAppIconLoader()
        val drawerState = fakeDrawerState()
        val targetApp = drawerState.apps[25] // rubychat

        captureRoboImage("build/outputs/roborazzi/40-menu-acilis-yarim.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    val density = LocalDensity.current
                    val anchor = with(density) {
                        DrawerMenuAnchor(
                            left = 110.dp.toPx(),
                            top = 380.dp.toPx(),
                            right = 190.dp.toPx(),
                            bottom = 466.dp.toPx(),
                        )
                    }
                    val menuState = DrawerAppMenuState(
                        entry = targetApp,
                        anchor = anchor,
                        shortcuts = listOf(
                            DrawerShortcutRow(
                                shortcut = AppShortcut(
                                    id = "new_chat",
                                    packageName = targetApp.key.packageName,
                                    userSerial = 0L,
                                    label = "Yeni sohbet",
                                ),
                            ),
                            DrawerShortcutRow(
                                shortcut = AppShortcut(
                                    id = "search_chat",
                                    packageName = targetApp.key.packageName,
                                    userSerial = 0L,
                                    label = "Mesajlarda ara",
                                ),
                            ),
                        ),
                        isSystemApp = false,
                    )
                    Box(Modifier.fillMaxSize()) {
                        DrawerContent(
                            state = drawerState,
                            gridState = rememberLazyGridState(),
                            onEvent = {},
                            onOpenSearch = {},
                            onOpenSettings = {},
                            modifier = Modifier.fillMaxSize(),
                        )
                        DrawerAppMenuPreview(
                            state = menuState,
                            progress = 0.5f,
                            iconStyle = drawerState.iconStyle,
                            iconShape = drawerState.iconShape,
                            iconCornerPercent = drawerState.iconCornerPercent,
                            iconSize = drawerState.iconSize.dp.dp,
                            showLabels = drawerState.showLabels,
                            canAddToHome = true,
                        )
                    }
                }
            }
        }
    }

    // Motion language v0.3.0: widget picker bottom sheet fully open and dragged 40% down with faded scrim.
    // Hareket dili v0.3.0: widget ekle alt sayfası tam açık ve %40 aşağı çekilmiş (perde solmuş).
    @Test
    fun hareketAltSayfaVeSurukleme() {
        val iconLoader = FakeAppIconLoader()
        val homeState = fakeHomeUiState()
        val widgets = fakeAllWidgetsState()

        captureRoboImage("build/outputs/roborazzi/41-alt-sayfa.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = homeState,
                            widgetStates = widgets,
                            onWallpaper = true,
                            onEvent = {},
                        )
                        RubyBottomSheetFrame(openProgress = 1f) {
                            WidgetPickerSheetBody(
                                widgetStates = widgets,
                                errorMessage = null,
                                onSelect = {},
                                onDismiss = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.82f),
                            )
                        }
                    }
                }
            }
        }

        captureRoboImage("build/outputs/roborazzi/42-alt-sayfa-surukleniyor.png") {
            RubyTheme(themeMode = ThemeMode.DARK) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = homeState,
                            widgetStates = widgets,
                            onWallpaper = true,
                            onEvent = {},
                        )
                        RubyBottomSheetFrame(openProgress = 0.6f) {
                            WidgetPickerSheetBody(
                                widgetStates = widgets,
                                errorMessage = null,
                                onSelect = {},
                                onDismiss = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.82f),
                            )
                        }
                    }
                }
            }
        }
    }

    // Drag-and-drop, reflow, folder creation, open folder, widget resize/move, and 2×2 category pages.
    // Sürükle-bırak, yer değiştirme, klasör oluşturma, açık klasör, widget düzenleme ve 2×2 kategori sayfaları.
    @Test
    fun surukleBirakVeKlasorler() {
        val iconLoader = FakeAppIconLoader()
        val widgets = fakeAllWidgetsState()
        val baseHome = fakeHomeUiState()
        val draggedSlot = baseHome.gridItems.filterIsInstance<HomeGridSlot.App>().first()
        val targetSlot = baseHome.gridItems.filterIsInstance<HomeGridSlot.App>()[2]

        // 50 (A): dragging an app with top target pills, empty cell dots, dashed frames and floating icon.
        // 50 (A): üst hedef hapları, boş hücre noktaları, kesik çerçeveler ve yüzen simgeyle sürükleme.
        val dragA = HomeDragUiState(
            item = DraggedItem.App(draggedSlot.placedItemId, draggedSlot.entry),
            originCell = HomeCell(0, draggedSlot.x, draggedSlot.y),
            pointerPosition = Offset(585f, 1680f),
            targetCell = HomeCell(0, 1, 3),
            isTargetValid = true,
            activeTopTarget = null,
        )
        captureHomeShot("50-surukle", baseHome, widgets, iconLoader, dark = true, dragState = dragA)

        // 51 (B): reflow after 250 ms hover over an occupied cell (neighbors shifted in reading order).
        // 51 (B): dolu hücrede 250 ms bekleme sonrası okuma sırasında kayan komşularla yer değiştirme.
        val reflowB = HomeDragUiState(
            item = DraggedItem.App(draggedSlot.placedItemId, draggedSlot.entry),
            originCell = HomeCell(0, 0, 4),
            pointerPosition = Offset(720f, 1880f),
            targetCell = HomeCell(0, 2, 4),
            isTargetValid = true,
            reflowOffsets = mapOf(
                11L to HomeCell(0, 0, 4),
                12L to HomeCell(0, 1, 4),
            ),
        )
        captureHomeShot("51-yer-degistir", baseHome, widgets, iconLoader, dark = true, dragState = reflowB)

        // 52 (C): folder creation hint (yuzey3 ring + ton border + "Klasör oluştur" pill).
        // 52 (C): klasör oluşturma ipucu (yuzey3 daire + ton kenar + "Klasör oluştur" hapı).
        val folderC = HomeDragUiState(
            item = DraggedItem.App(draggedSlot.placedItemId, draggedSlot.entry),
            originCell = HomeCell(0, 0, 4),
            pointerPosition = Offset(720f, 1860f),
            targetCell = HomeCell(0, targetSlot.x, targetSlot.y),
            isTargetValid = true,
            folderHint = FolderDropHint(
                targetItemId = targetSlot.placedItemId,
                targetCell = HomeCell(0, targetSlot.x, targetSlot.y),
                kind = FolderDropKind.CREATE,
            ),
        )
        captureHomeShot("52-klasor-olustur", baseHome, widgets, iconLoader, dark = true, dragState = folderC)

        // 53 (D): open folder overlay with RubyScrim + RubyAnimatedPopup + 4-column grid.
        // 53 (D): RubyScrim + RubyAnimatedPopup + 4 sütunlu simge ızgarasıyla açık klasör kartı.
        val folderApps = listOf(
            "WhatsApp", "Telegram", "Instagram", "Discord",
            "Signal", "X", "Reddit", "LinkedIn",
        ).mapIndexed { i, label ->
            AppEntry(AppKey("com.fake.social$i", "Main", 0L), label, isWork = false)
        }
        val openFolderHome = baseHome.copy(
            openFolder = OpenFolderState(
                placedItemId = 500L,
                name = "Sosyal",
                apps = folderApps,
            ),
        )
        captureHomeShot("53-klasor-acik", openFolderHome, widgets, iconLoader, dark = true)

        // 53b: same folder opened from a tile (container transform, settled state).
        // 53b: aynı klasör bir kutudan açılmış hâli (kap dönüşümü, oturmuş durum).
        val openFromTile = openFolderHome.copy(
            openFolder = openFolderHome.openFolder!!.copy(anchor = MenuAnchor(120f, 1500f, 267f, 1647f)),
        )
        captureHomeShot("53b-klasor-kutudan", openFromTile, widgets, iconLoader, dark = true)

        // 54 (E): widget resize/move preview with 2 dp ton border, bottom 40×6 dp handle & "4 × 2" pill.
        // 54 (E): 2 dp ton çerçeve, alt 40×6 dp tutamaç ve "4 × 2" boyut hapıyla widget düzenleme.
        val widgetResizeE = HomeDragUiState(
            item = DraggedItem.Widget(102L, WidgetKind.MUSIC, spanX = 4, spanY = 2),
            originCell = HomeCell(0, 0, 2),
            pointerPosition = Offset(585f, 1560f),
            targetCell = HomeCell(0, 0, 2),
            isTargetValid = true,
            widgetResize = WidgetResizeUiState(
                placedItemId = 102L,
                kind = WidgetKind.MUSIC,
                cell = HomeCell(0, 0, 2),
                spanX = 4,
                previewSpanY = 2,
                fits = true,
            ),
        )
        captureHomeShot("54-widget-tasi", baseHome, widgets, iconLoader, dark = true, dragState = widgetResizeE)

        // 55 & 56 (F): 2×2 category folder page (dark & light) with page indicator dots above dock.
        // 55 ve 56 (F): dock üstünde sayfa noktalarıyla 2×2 kategori klasörü sayfası (koyu ve açık).
        val categoryHome = fakeCategoryPageHomeState(baseHome)
        captureHomeShot("55-kategori-sayfasi", categoryHome, widgets, iconLoader, dark = true)
        captureHomeShot("56-kategori-sayfasi-acik", categoryHome, widgets, iconLoader, dark = false)
    }

    // Icon styles (06a): Depth (default), Tonal (per-app hue), Glass, System Material You, Original.
    // Simge stilleri (06a): Derinlik (varsayılan), Renkli (uygulama tonu), Cam, Sistem, Orijinal.
    @Test
    fun simgeStilleri() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()
        val baseHome = fakeHomeUiState().copy(
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
        )

        captureHomeShot("60-simge-derinlik", baseHome.copy(iconStyle = IconStyle.DEPTH), widgets, iconLoader, dark = true)
        captureHomeShot("61-simge-renkli", baseHome.copy(iconStyle = IconStyle.TONAL), widgets, iconLoader, dark = true)
        captureHomeShot("62-simge-cam", baseHome.copy(iconStyle = IconStyle.GLASS), widgets, iconLoader, dark = true)
        captureHomeShot("63-simge-sistem", baseHome.copy(iconStyle = IconStyle.SYSTEM), widgets, iconLoader, dark = true)
        captureHomeShot("64-simge-orijinal", baseHome.copy(iconStyle = IconStyle.ORIGINAL), widgets, iconLoader, dark = true)
    }

    // Zero-radius corners (06a): iconCornerPercent = 0 and uiCornerPercent = 0 on home + open folder.
    // Sıfır köşe (06a): simge köşesi 0 + arayüz köşeleri 0, ana ekran + açık klasör.
    @Test
    fun koselerSifir() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()
        val folderApps = listOf(
            "WhatsApp", "Telegram", "Instagram", "Discord",
            "Signal", "X", "Reddit", "LinkedIn",
        ).mapIndexed { i, label ->
            AppEntry(AppKey("com.fake.sharp$i", "Main", 0L), label, isWork = false)
        }
        val sharpHome = fakeHomeUiState().copy(
            iconStyle = IconStyle.DEPTH,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = 0,
            openFolder = OpenFolderState(
                placedItemId = 700L,
                name = "Sosyal",
                apps = folderApps,
            ),
        )
        captureHomeShot(
            name = "65-koseler-0",
            state = sharpHome,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
            cornerStrength = 0,
        )
    }

    // Settings › Wallpaper & style (06a): UI style entry + Icons section (5 styles, shape, size).
    // Ayarlar › Duvar kâğıdı ve stil (06a): Arayüz stili satırı + Simgeler bölümü.
    @Test
    fun ayarlarSimgeStili() {
        val iconLoader = StyledFakeAppIconLoader()
        val dockKeys = listOf(
            AppKey("com.fake.phone", "com.fake.phone.Main", 0L),
            AppKey("com.fake.sms", "com.fake.sms.Main", 0L),
            AppKey("com.fake.browser", "com.fake.browser.Main", 0L),
            AppKey("com.fake.camera", "com.fake.camera.Main", 0L),
        )
        val state = WallpaperStyleUiState(
            settings = Settings(
                themeMode = ThemeMode.DARK,
                colorScheme = ColorSchemeId.TELA,
                iconStyle = IconStyle.DEPTH,
                iconShape = IconShape.ROUNDED,
                iconCornerPercent = 32,
                cornerStrength = 30,
            ),
            previewDockKeys = dockKeys,
            systemWallpaperColors = SystemWallpaperColors(),
        )
        captureRoboImage("build/outputs/roborazzi/66-ayarlar-simge-stili.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                cornerStrength = state.settings.cornerStrength,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    WallpaperStyleContent(
                        state = state,
                        onEvent = {},
                        // Scroll past the top wallpaper phone preview so UI corners + Icon style + Corner slider are framed.
                        // Üstteki telefon önizlemesini geçip arayüz köşeleri + simge stili + köşe kaydırıcısını kadraja al.
                        scrollState = ScrollState(initial = 2600),
                    )
                }
            }
        }
    }

    // 06b: Unified home search pill + niri/DMS page indicator (idle & mid-page-swipe).
    // 06b: Birleşik ana ekran arama hapı + niri/DMS sayfa göstergesi (boşta ve sayfa geçişinin ortası).
    @Test
    fun aramaHapiBostaVeKaydirirken() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()
        val multiPageHome = fakeCategoryPageHomeState(
            fakeHomeUiState().copy(
                iconStyle = IconStyle.DEPTH,
                iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
            ),
        ).copy(initialPage = 0)

        captureHomeShot(
            name = "70-hap-bosta",
            state = multiPageHome,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
        )

        captureRoboImage("build/outputs/roborazzi/71-hap-kaydirirken.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = multiPageHome,
                            widgetStates = widgets,
                            onWallpaper = true,
                            onEvent = {},
                            previewPageOffsetFraction = 0.5f,
                        )
                    }
                }
            }
        }
    }

    // 06b: Search surface — empty state (recents, frequent apps, recent files), query "ti" results, and Files scope.
    // 06b: Arama yüzeyi — boş sorgu (son aramalar, sık uygulamalar, son dosyalar), "ti" sonuçları ve Dosyalar kapsamı.
    @Test
    fun aramaYuzeyiDurumlari() {
        val iconLoader = StyledFakeAppIconLoader()
        val sampleFiles = fakeSearchFiles()

        val frequentApps = listOf(
            AppEntry(AppKey("com.fake.whatsapp", "Main", 0L), "WhatsApp", false),
            AppEntry(AppKey("com.fake.spotify", "Main", 0L), "Spotify", false),
            AppEntry(AppKey("com.fake.tiktok", "Main", 0L), "TikTok", false),
            AppEntry(AppKey("com.fake.maps", "Main", 0L), "Haritalar", false),
        )

        // 72: Empty query state with recent searches, 4 frequent apps, 3 recent files.
        val emptyState = SearchUiState(
            query = "",
            scope = SearchScope.ALL,
            recentSearches = listOf("hava durumu", "fatura.pdf", "TikTok", "Bluetooth", "240 * 18%", "Kadıköy"),
            frequentApps = frequentApps,
            recentFiles = sampleFiles.take(3),
            voiceSearchAvailable = true,
            filePermission = FilePermissionState(hasMediaPermission = true, hasAllFilesAccess = true),
        )
        captureRoboImage("build/outputs/roborazzi/72-arama-bos.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    SearchContent(state = emptyState, onEvent = {})
                }
            }
        }

        // 73: Query "ti" with Best Match card (TikTok + shortcuts), Apps, Files, Web suggestions, Contacts, Settings.
        val tiktok = AppEntry(AppKey("com.zhiliaoapp.musically", "Main", 0L), "TikTok", false)
        val queryState = SearchUiState(
            query = "ti",
            scope = SearchScope.ALL,
            topMatch = TopAppMatch(
                app = SearchResult.App(tiktok, score = 300),
                shortcuts = listOf(
                    TopMatchShortcut(AppShortcut("s1", tiktok.key.packageName, 0L, "Keşfet")),
                    TopMatchShortcut(AppShortcut("s2", tiktok.key.packageName, 0L, "Mesajlar")),
                    TopMatchShortcut(AppShortcut("s3", tiktok.key.packageName, 0L, "Video çek")),
                    TopMatchShortcut(AppShortcut("s4", tiktok.key.packageName, 0L, "Bildirimler")),
                ),
            ),
            sections = listOf(
                SearchSection(
                    providerId = SearchProviderIds.APPS,
                    order = 0,
                    titleRes = SearchR.string.search_section_apps,
                    results = listOf(
                        SearchResult.App(AppEntry(AppKey("com.fake.timer", "Main", 0L), "Tidal", false), 300),
                        SearchResult.App(AppEntry(AppKey("com.fake.ticket", "Main", 0L), "Biletix", false), 100),
                    ),
                ),
                SearchSection(
                    providerId = SearchProviderIds.FILES,
                    order = 2,
                    titleRes = SearchR.string.search_section_files,
                    results = sampleFiles.take(2),
                ),
                SearchSection(
                    providerId = SearchProviderIds.WEB,
                    order = 3,
                    titleRes = SearchR.string.search_section_web,
                    results = listOf(
                        SearchResult.Web("ti"),
                        SearchResult.WebSuggestion("tiyatro biletleri", 4),
                        SearchResult.WebSuggestion("tiktok indir", 3),
                        SearchResult.WebSuggestion("timelapse nedir", 2),
                    ),
                ),
                SearchSection(
                    providerId = SearchProviderIds.CONTACTS,
                    order = 4,
                    titleRes = SearchR.string.search_section_contacts,
                    results = listOf(
                        SearchResult.Contact(1L, "Timur Kaya", "+90 555 123 45 67", "content://c/1", null, 4),
                    ),
                ),
                SearchSection(
                    providerId = SearchProviderIds.SETTINGS,
                    order = 5,
                    titleRes = SearchR.string.search_section_settings,
                    results = listOf(
                        SearchResult.Setting("vibration", "Titreşim", "android.settings.SOUND_SETTINGS", 350),
                    ),
                ),
            ),
            voiceSearchAvailable = true,
            filePermission = FilePermissionState(hasMediaPermission = true, hasAllFilesAccess = true),
        )
        captureRoboImage("build/outputs/roborazzi/73-arama-sonuc.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    SearchContent(state = queryState, onEvent = {})
                }
            }
        }

        // 74: Files scope with category sub-chips and rich file rows (type · folder · size · date).
        val filesState = SearchUiState(
            query = "",
            scope = SearchScope.FILES,
            fileCategory = FileCategory.DOCUMENTS,
            sections = listOf(
                SearchSection(
                    providerId = SearchProviderIds.FILES,
                    order = 0,
                    titleRes = SearchR.string.search_section_files,
                    results = sampleFiles,
                ),
            ),
            voiceSearchAvailable = true,
            filePermission = FilePermissionState(hasMediaPermission = true, hasAllFilesAccess = false),
        )
        captureRoboImage("build/outputs/roborazzi/74-arama-dosyalar.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    SearchContent(state = filesState, onEvent = {})
                }
            }
        }
    }

    // 06b: Drawer inline app-only filter ("tt" -> TikTok, Türk Telekom).
    // 06b: Çekmece yerinde yalnız uygulama süzgeci ("tt" -> TikTok, Türk Telekom).
    @Test
    fun cekmeceSuzgec() {
        val iconLoader = StyledFakeAppIconLoader()
        val matchedApps = listOf(
            AppEntry(AppKey("com.zhiliaoapp.musically", "Main", 0L), "TikTok", false),
            AppEntry(AppKey("com.fake.turktelekom", "Main", 0L), "Türk Telekom", false),
        )
        val filteredState = DrawerUiState(
            apps = matchedApps,
            frequentApps = emptyList(),
            letters = emptyList(),
            itemLetters = emptyList(),
            filterQuery = "tt",
            isFilterActive = true,
            iconStyle = IconStyle.DEPTH,
        )
        captureRoboImage("build/outputs/roborazzi/75-cekmece-suzgec.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    DrawerContent(
                        state = filteredState,
                        gridState = rememberLazyGridState(),
                        onEvent = {},
                        onOpenSearch = {},
                        onOpenSettings = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    // 06b: Settings › Search sub-page (top: Sources + Web; bottom: Files + Behaviour + History).
    // 06b: Ayarlar › Arama alt sayfası (üst: Kaynaklar + İnternet; alt: Dosyalar + Davranış + Geçmiş).
    @Test
    fun ayarlarArama() {
        val state = fakeSettingsUiState().copy(
            settings = Settings(
                themeMode = ThemeMode.DARK,
                webSearchEngine = WebSearchEngine.GOOGLE,
                searchWebSuggestions = true,
                searchShowRecentFiles = true,
                searchAutoKeyboard = true,
                searchEnterOpensTop = true,
                searchLiveMotion = true,
                searchSaveHistory = true,
            ),
            filePermission = FilePermissionState(hasMediaPermission = true, hasAllFilesAccess = false),
            recentSearchCount = 6,
        )

        captureRoboImage("build/outputs/roborazzi/76-ayarlar-arama.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                SearchSettingsContent(
                    state = state,
                    onEvent = {},
                    scrollState = ScrollState(initial = 0),
                )
            }
        }

        captureRoboImage("build/outputs/roborazzi/77-ayarlar-arama-alt.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                SearchSettingsContent(
                    state = state,
                    onEvent = {},
                    scrollState = ScrollState(initial = 2600),
                )
            }
        }
    }

    // 06b: Search container transform captured mid-flight (~50%) with manual Compose clock (autoAdvance = false).
    // 06b: Arama kap dönüşümü açılış ortası (~%50), elle saat ilerletmeli (mainClock.autoAdvance = false).
    @Test
    fun aramaAcilisYarim() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()
        val multiPageHome = fakeCategoryPageHomeState(
            fakeHomeUiState().copy(
                iconStyle = IconStyle.DEPTH,
                iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
            ),
        ).copy(initialPage = 0)
        val searchState = SearchUiState(
            query = "",
            scope = SearchScope.ALL,
            recentSearches = listOf("hava durumu", "fatura.pdf", "TikTok"),
            frequentApps = listOf(
                AppEntry(AppKey("com.fake.whatsapp", "Main", 0L), "WhatsApp", false),
                AppEntry(AppKey("com.fake.spotify", "Main", 0L), "Spotify", false),
                AppEntry(AppKey("com.fake.tiktok", "Main", 0L), "TikTok", false),
                AppEntry(AppKey("com.fake.maps", "Main", 0L), "Haritalar", false),
            ),
            recentFiles = fakeSearchFiles().take(3),
            voiceSearchAvailable = true,
            liveMotion = true,
            filePermission = FilePermissionState(hasMediaPermission = true, hasAllFilesAccess = true),
        )

        val rule = createComposeRule()
        rule.apply(
            object : Statement() {
                override fun evaluate() {
                    rule.mainClock.autoAdvance = false
                    rule.setContent {
                        RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.NORMAL) {
                            CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                                val density = LocalDensity.current
                                val pillRect = with(density) {
                                    ComposeRect(
                                        left = 110.dp.toPx(),
                                        top = 696.dp.toPx(),
                                        right = 280.dp.toPx(),
                                        bottom = 736.dp.toPx(),
                                    )
                                }
                                val openProgress = remember { mutableFloatStateOf(0f) }
                                Box(Modifier.fillMaxSize()) {
                                    RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                                    HomeContent(
                                        state = multiPageHome,
                                        widgetStates = widgets,
                                        onWallpaper = true,
                                        onEvent = {},
                                        searchOpenProgress = { openProgress.floatValue },
                                    )
                                    SearchContainerTransform(
                                        visible = true,
                                        sourceBounds = pillRect,
                                        liveMotion = true,
                                        voiceSearchAvailable = true,
                                        onProgressChanged = { openProgress.floatValue = it },
                                        onExitFinished = {},
                                    ) {
                                        SearchContent(
                                            state = searchState,
                                            onEvent = {},
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Advance one frame to kick off LaunchedEffect, then 80 ms (~51% of 0.82/380 spring).
                    // LaunchedEffect'i başlatmak için bir kare, sonra 80 ms (0.82/380 yayının ~%51'i) ilerlet.
                    rule.mainClock.advanceTimeByFrame()
                    rule.mainClock.advanceTimeBy(80L)
                    rule.mainClock.advanceTimeByFrame()
                    rule.onRoot().captureRoboImage("build/outputs/roborazzi/78-arama-acilis-yarim.png")
                }
            },
            Description.createTestDescription(EkranGoruntusuTest::class.java, "aramaAcilisYarim"),
        ).evaluate()
    }

    // 07 (v5 D1–D4): edit mode (idle, 2 selected, light), 1×1 small folders home,
    // scrimless open folder (dark & light), and Search-pill long-press Recent 4 apps card.
    // 07 (v5 D1–D4): düzenleme modu (boşta, 2 seçili, açık tema), 1×1 küçük klasörlü ana ekran,
    // perdesiz açık klasör (koyu ve açık) ve Ara hapı uzun basış Son 4 uygulama kartı.
    @Test
    fun duzenlemeModuVeKlasorlerV5() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()

        fun appEntry(pkg: String, label: String) =
            AppEntry(AppKey("com.fake.$pkg", "com.fake.$pkg.Main", 0L), label, isWork = false)

        fun appSlot(id: Long, pkg: String, label: String, x: Int, y: Int) = HomeGridSlot.App(
            placedItemId = id,
            entry = appEntry(pkg, label),
            x = x,
            y = y,
        )

        val socialApps = listOf(
            appEntry("wa", "WhatsApp"),
            appEntry("tg", "Telegram"),
            appEntry("ig", "Instagram"),
            appEntry("dc", "Discord"),
            appEntry("sig", "Signal"),
            appEntry("x", "X"),
            appEntry("red", "Reddit"),
            appEntry("li", "LinkedIn"),
        )
        val prodApps = listOf(
            appEntry("gmail", "Gmail"),
            appEntry("drive", "Drive"),
            appEntry("notion", "Notion"),
            appEntry("obs", "Obsidian"),
        )
        val photoApps = listOf(
            appEntry("photos", "Fotoğraflar"),
            appEntry("gal", "Galeri"),
            appEntry("cam", "Kamera"),
            appEntry("snap", "Snapseed"),
        )

        val dock5 = listOf(
            appSlot(1L, "phone", "Telefon", 0, 0),
            appSlot(2L, "sms", "Mesajlar", 1, 0),
            appSlot(3L, "browser", "Tarayıcı", 2, 0),
            appSlot(4L, "gallery", "Galeri", 3, 0),
            appSlot(5L, "music", "Müzik", 4, 0),
        )

        // D1 layout: Clock + Battery widgets, 1×1 small folder + apps with several empty cells visible.
        // D1 düzeni: Saat + Pil widget'ları, 1×1 küçük klasör + uygulamalar ve görünür boş hücreler.
        val editPage = listOf(
            HomeGridSlot.Widget(801L, WidgetKind.CLOCK, x = 0, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(802L, WidgetKind.BATTERY, x = 2, y = 0, spanX = 2, spanY = 2),
            appSlot(810L, "calendar", "Takvim", 0, 2),
            HomeGridSlot.Folder(
                placedItemId = 811L,
                name = "Sosyal",
                apps = socialApps,
                x = 1,
                y = 2,
                spanX = 1,
                spanY = 1,
            ),
            appSlot(812L, "notes", "Notlar", 0, 4),
            appSlot(813L, "musicapp", "Müzik", 2, 4),
            appSlot(814L, "clockapp", "Saat", 3, 4),
        )
        val extraPage = listOf(appSlot(820L, "maps", "Haritalar", 0, 4))
        val editBase = HomeUiState(
            atAGlance = AtAGlanceInfo("Cumartesi, 12 Aralık", "07:30"),
            glanceEnabled = false,
            gridColumns = 4,
            iconStyle = IconStyle.DEPTH,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
            dockItems = dock5,
            gridItems = editPage,
            pages = listOf(editPage, extraPage, extraPage),
            initialPage = 0,
            editMode = true,
        )

        // 80: D1 edit mode (no selection, dark).
        captureHomeShot("80-duzenleme-modu", editBase, widgets, iconLoader, dark = true)

        // 81: D1 edit mode with 2 items selected -> "Ana ekrandan kaldır (2)" kritik pill.
        captureHomeShot(
            name = "81-duzenleme-modu-secili",
            state = editBase.copy(selectedItemIds = setOf(810L, 811L)),
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 82: D1 edit mode (light theme).
        captureHomeShot("82-duzenleme-modu-acik", editBase, widgets, iconLoader, dark = false)

        // 83: D2 home screen with translucent 1×1 small folders alongside apps, widgets and 5-icon dock.
        val smallFoldersPage = listOf(
            HomeGridSlot.Widget(831L, WidgetKind.CLOCK, x = 0, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(832L, WidgetKind.BATTERY, x = 2, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Folder(833L, "Sosyal", socialApps, x = 0, y = 2, spanX = 1, spanY = 1),
            HomeGridSlot.Folder(834L, "Üretkenlik", prodApps, x = 1, y = 2, spanX = 1, spanY = 1),
            appSlot(835L, "calendar", "Takvim", 2, 2),
            HomeGridSlot.Folder(836L, "Fotoğraf", photoApps, x = 0, y = 3, spanX = 1, spanY = 1),
            appSlot(837L, "calendar2", "Takvim", 0, 4),
            appSlot(838L, "clockapp", "Saat", 1, 4),
            appSlot(839L, "notes", "Notlar", 2, 4),
            appSlot(840L, "musicapp", "Müzik", 3, 4),
        )
        val smallFoldersHome = editBase.copy(
            editMode = false,
            gridItems = smallFoldersPage,
            pages = listOf(smallFoldersPage, extraPage, extraPage),
        )
        captureHomeShot("83-kucuk-klasorler", smallFoldersHome, widgets, iconLoader, dark = true)

        // 84 & 85: D3 scrimless & cardless open folder (dark & light); labels forced on even if home hides them.
        val scrimlessOpenFolderHome = smallFoldersHome.copy(
            showLabels = false,
            openFolder = OpenFolderState(
                placedItemId = 833L,
                name = "Sosyal",
                apps = socialApps,
            ),
        )
        captureHomeShot("84-klasor-acik-perdesiz", scrimlessOpenFolderHome, widgets, iconLoader, dark = true)
        captureHomeShot("85-klasor-acik-perdesiz-acik", scrimlessOpenFolderHome, widgets, iconLoader, dark = false)

        // 86: Search-pill vertical Recent 5 apps menu (updated for F4).
        val recentCardPage = listOf(
            HomeGridSlot.Widget(851L, WidgetKind.CLOCK, x = 0, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(852L, WidgetKind.BATTERY, x = 2, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(853L, WidgetKind.MUSIC, x = 0, y = 2, spanX = 4, spanY = 2),
            appSlot(854L, "calendar", "Takvim", 0, 4),
            appSlot(855L, "notes", "Notlar", 1, 4),
        )
        val recentCardHome = smallFoldersHome.copy(
            gridItems = recentCardPage,
            pages = listOf(recentCardPage, extraPage),
            recentAppsOpen = true,
            recentApps = socialApps.take(5),
        )
        captureHomeShot("86-son-kullanilanlar", recentCardHome, widgets, iconLoader, dark = true)
    }

    // 08 (v6 F1–F4): Samsung 3×3 folders + Material 3 widgets home, zoomed-out card edit mode with
    // neighbor page slices, Samsung open folder card (dark & light), and Search pill Recent 5 menu
    // with one row highlighted.
    //
    // 08 (v6 F1–F4): Samsung 3×3 klasör + Material 3 widget'lı ana ekran, yan sayfa dilimli
    // uzaklaşmış düzenleme modu, Samsung açık klasör kartı (koyu ve açık) ve bir satırı vurgulu
    // Ara hapı Son 5 uygulama menüsü.
    @Test
    fun samsungKlasorVeMaterialWidgetV6() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()

        fun appEntry(pkg: String, label: String) =
            AppEntry(AppKey("com.fake.$pkg", "com.fake.$pkg.Main", 0L), label, isWork = false)

        fun appSlot(id: Long, pkg: String, label: String, x: Int, y: Int) = HomeGridSlot.App(
            placedItemId = id,
            entry = appEntry(pkg, label),
            x = x,
            y = y,
        )

        val googleApps = listOf(
            appEntry("wa", "WhatsApp"),
            appEntry("tg", "Telegram"),
            appEntry("ig", "Instagram"),
            appEntry("dc", "Discord"),
            appEntry("sig", "Signal"),
            appEntry("x", "X"),
            appEntry("red", "Reddit"),
            appEntry("li", "LinkedIn"),
        )
        val socialApps = listOf(
            appEntry("mail", "E-posta"),
            appEntry("drive", "Drive"),
            appEntry("docs", "Belgeler"),
            appEntry("maps", "Haritalar"),
        )
        val dock5 = listOf(
            appSlot(901L, "phone", "Telefon", 0, 0),
            appSlot(902L, "sms", "Mesajlar", 1, 0),
            appSlot(903L, "browser", "Tarayıcı", 2, 0),
            appSlot(904L, "gallery", "Galeri", 3, 0),
            appSlot(905L, "music", "Müzik", 4, 0),
        )
        val mainPage = listOf(
            HomeGridSlot.Widget(910L, WidgetKind.CLOCK, x = 0, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(911L, WidgetKind.BATTERY, x = 2, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(912L, WidgetKind.MUSIC, x = 0, y = 2, spanX = 4, spanY = 2),
            HomeGridSlot.Folder(913L, "Google", googleApps, x = 0, y = 4, spanX = 1, spanY = 1),
            HomeGridSlot.Folder(914L, "Sosyal", socialApps, x = 1, y = 4, spanX = 1, spanY = 1),
            appSlot(915L, "notes", "Notlar", 2, 4),
            appSlot(916L, "musicapp", "Müzik", 3, 4),
        )
        val sidePage = listOf(
            HomeGridSlot.Folder(920L, "Üretkenlik", googleApps.take(6), x = 0, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Folder(921L, "Fotoğraf", socialApps, x = 2, y = 0, spanX = 2, spanY = 2),
            appSlot(922L, "calendar", "Takvim", 0, 4),
        )

        val homeV6 = HomeUiState(
            atAGlance = AtAGlanceInfo("Cumartesi, 12 Aralık", "07:30"),
            glanceEnabled = false,
            gridColumns = 4,
            iconStyle = IconStyle.DEPTH,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
            dockItems = dock5,
            gridItems = mainPage,
            pages = listOf(mainPage, sidePage, sidePage),
            initialPage = 0,
        )

        // 87: F1 — home screen with Samsung 3×3 folders and Material 3 widgets.
        captureHomeShot("87-ana-ekran-v6", homeV6, widgets, iconLoader, dark = true)

        // 88: F2 — zoomed-out edit mode (84% scale inside 32 dp card + left & right neighbor page slices).
        val editV6 = homeV6.copy(
            pages = listOf(sidePage, mainPage, sidePage),
            initialPage = 1,
            editMode = true,
        )
        captureHomeShot("88-duzenleme-modu-v6", editV6, widgets, iconLoader, dark = true)

        // 89: F3 — Samsung open folder card (dark theme) over 60% scrim.
        val openFolderV6 = homeV6.copy(
            openFolder = OpenFolderState(
                placedItemId = 913L,
                name = "Google",
                apps = googleApps,
            ),
        )
        captureHomeShot("89-klasor-acik-v6", openFolderV6, widgets, iconLoader, dark = true)

        // 90: F4 — Search pill Recent 5 vertical menu with one row highlighted ("Telegram").
        // Newest-first input -> reversed in UI so Takvim sits at bottom (closest to pill) and Telegram is index 1.
        val recentFiveNewestFirst = listOf(
            appEntry("calendar", "Takvim"),
            appEntry("dc", "Discord"),
            appEntry("ig", "Instagram"),
            appEntry("tg", "Telegram"),
            appEntry("wa", "WhatsApp"),
        )
        val recentMenuV6 = homeV6.copy(
            recentAppsOpen = true,
            recentApps = recentFiveNewestFirst,
        )
        captureHomeShot(
            name = "90-ara-menusu-vurgulu",
            state = recentMenuV6,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
            previewRecentHighlightedIndex = 1,
        )

        // 91: F3 — Samsung open folder card (light theme).
        captureHomeShot("91-klasor-acik-v6-acik", openFolderV6, widgets, iconLoader, dark = false)
    }

    // 09 (v7 W1–W3): Wallpaper adjust (W1), Themes & auto-palette (W2), Everforest dark home,
    // Catppuccin Latte light home, and Gruvbox dark drawer.
    //
    // 09 (v7 W1–W3): Duvar kâğıdı ayarları (W1), Temalar ve duvar kâğıdından tema (W2),
    // Everforest koyu ana ekran, Catppuccin Latte açık ana ekran ve Gruvbox koyu çekmece.
    @Test
    fun duvarKagidiVePaletlerV7() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()

        // 92: W1 — Wallpaper adjust screen (RUBY crystal, blur 0%, dim 20%, saturation 100%, Parallax).
        captureRoboImage("build/outputs/roborazzi/92-duvar-kagidi-ayarlari.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                WallpaperAdjustContent(
                    wallpaperKind = WallpaperKind.RUBY,
                    photoVersion = 0L,
                    systemWallpaperColors = SystemWallpaperColors(),
                    adjustments = WallpaperAdjustments(
                        blur = 0,
                        dim = 20,
                        saturation = 100,
                        scrollMode = WallpaperScrollMode.PARALLAX,
                        autoDimDark = true,
                    ),
                    onAdjustmentsChange = {},
                    onReset = {},
                    onApply = {},
                )
            }
        }

        // 93: W2 — Wallpaper & style scrolled to auto-palette toggle, extracted dots, dimmed color strip & Themes grid.
        val dockKeys = listOf(
            AppKey("com.fake.phone", "com.fake.phone.Main", 0L),
            AppKey("com.fake.sms", "com.fake.sms.Main", 0L),
            AppKey("com.fake.browser", "com.fake.browser.Main", 0L),
            AppKey("com.fake.camera", "com.fake.camera.Main", 0L),
        )
        val extractedSwatches = listOf(
            0xFF2D353B.toInt(),
            0xFF5ED8C6.toInt(),
            0xFF343F44.toInt(),
            0xFFD3C6AA.toInt(),
        )
        val themesState = WallpaperStyleUiState(
            settings = Settings(
                themeMode = ThemeMode.DARK,
                colorScheme = ColorSchemeId.TELA,
                themePalette = ThemePalette.EVERFOREST,
                autoPaletteFromWallpaper = true,
                extractedWallpaperColors = extractedSwatches,
            ),
            previewDockKeys = dockKeys,
            systemWallpaperColors = SystemWallpaperColors(),
            matchedPalette = ThemePalette.EVERFOREST,
            extractedColors = extractedSwatches,
        )
        captureRoboImage("build/outputs/roborazzi/93-duvar-kagidi-temalar.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                palette = ThemePalette.EVERFOREST,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    WallpaperStyleContent(
                        state = themesState,
                        onEvent = {},
                        scrollState = ScrollState(initial = 2060),
                    )
                }
            }
        }

        val styledHome = fakeHomeUiState().copy(
            iconStyle = IconStyle.DEPTH,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
        )

        // 94: Everforest dark home screen.
        captureHomeShot(
            name = "94-ana-ekran-everforest",
            state = styledHome,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
            palette = ThemePalette.EVERFOREST,
        )

        // 95: Catppuccin Latte light home screen.
        captureHomeShot(
            name = "95-ana-ekran-catppuccin-latte",
            state = styledHome,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = false,
            palette = ThemePalette.CATPPUCCIN,
            catppuccinFlavor = CatppuccinFlavor.MOCHA,
        )

        // 96: Gruvbox dark drawer.
        val drawerState = fakeDrawerState().copy(
            iconStyle = IconStyle.DEPTH,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
        )
        captureRoboImage("build/outputs/roborazzi/96-cekmece-gruvbox.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                palette = ThemePalette.GRUVBOX,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    DrawerContent(
                        state = drawerState,
                        gridState = rememberLazyGridState(),
                        onEvent = {},
                        onOpenSearch = {},
                        onOpenSettings = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }

    // 10 (v8 G1–G4): Widget editing frame (97), corner-handle resize to 4×2 (98), recently-played
    // Music widget (99), Clock settings bottom sheet (100), Digital 4×2 clock (101), Spoken Word
    // clock (102), and Ring battery style (103).
    //
    // 10 (v8 G1–G4): Widget düzenleme çerçevesi (97), 4×2 boyutlandırma (98), son çalınan müzik (99),
    // Saat ayarları alt sayfası (100), 4×2 dijital saat (101), yazı saat (102) ve halka pil (103).
    @Test
    fun widgetDuzenlemeVeMuzikV8() {
        val iconLoader = StyledFakeAppIconLoader()
        val baseWidgets = fakeAllWidgetsState()
        val styledHome = fakeHomeUiState().copy(
            iconStyle = IconStyle.DEPTH,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
        )

        // 97: G1 — In-place widget edit frame around 2×2 Clock (8 dp outset, top-left pill, corner arc handle, others 30%).
        captureHomeShot(
            name = "97-widget-duzenleme",
            state = styledHome.copy(editingWidgetId = 100L),
            widgets = baseWidgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 98: G2 — Corner-handle resizing Clock to 4×2 target (dashed vurgu cells, vurgu frame, "4×2" badge).
        val resizeTo4x2 = HomeDragUiState(
            item = DraggedItem.Widget(100L, WidgetKind.CLOCK, spanX = 2, spanY = 2),
            originCell = HomeCell(0, 0, 0),
            pointerPosition = Offset(980f, 760f),
            targetCell = HomeCell(0, 0, 0),
            isTargetValid = true,
            widgetResize = WidgetResizeUiState(
                placedItemId = 100L,
                kind = WidgetKind.CLOCK,
                cell = HomeCell(0, 0, 0),
                spanX = 2,
                previewSpanY = 2,
                fits = true,
                previewSpanX = 4,
            ),
        )
        captureHomeShot(
            name = "98-widget-boyutlandirma",
            state = styledHome.copy(editingWidgetId = 100L),
            widgets = baseWidgets,
            iconLoader = iconLoader,
            dark = true,
            dragState = resizeTo4x2,
        )

        // 99: G3 — Music widget showing persisted last-played track (75% art, "Son çalınan · Spotify", no progress bar, Play).
        val recentMusicWidgets = baseWidgets.copy(
            music = baseWidgets.music.copy(
                hasActiveTrack = false,
                isRecent = true,
                isPlaying = false,
                sourceAppLabel = "Spotify",
            ),
        )
        captureHomeShot(
            name = "99-muzik-son-calinan",
            state = styledHome,
            widgets = recentMusicWidgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 100: G4 — Clock settings bottom sheet (Cookie / Digital / Word preview cards, switches, color pills).
        val digitalClockSlot = HomeGridSlot.Widget(
            placedItemId = 100L,
            kind = WidgetKind.CLOCK,
            x = 0,
            y = 0,
            spanX = 2,
            spanY = 2,
            options = ClockWidgetOptions(
                style = ClockStyle.DIGITAL,
                showDate = true,
                use24Hour = true,
                colorMode = ClockColorMode.ACCENT,
            ).toOptionsMap(),
        )
        captureRoboImage("build/outputs/roborazzi/100-saat-ayarlari.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = styledHome,
                            widgetStates = baseWidgets,
                            onWallpaper = true,
                            onEvent = {},
                        )
                        RubyBottomSheetFrame(openProgress = 1f) {
                            WidgetSettingsSheetBody(
                                slot = digitalClockSlot,
                                systemIs24Hour = true,
                            )
                        }
                    }
                }
            }
        }

        // 101: Digital Clock 4×2 on home screen.
        val digitalClockPage = listOf(
            HomeGridSlot.Widget(
                placedItemId = 100L,
                kind = WidgetKind.CLOCK,
                x = 0,
                y = 0,
                spanX = 4,
                spanY = 2,
                options = ClockWidgetOptions(
                    style = ClockStyle.DIGITAL,
                    showDate = true,
                    use24Hour = true,
                    colorMode = ClockColorMode.ACCENT,
                ).toOptionsMap(),
            ),
            HomeGridSlot.Widget(102L, WidgetKind.MUSIC, x = 0, y = 2, spanX = 4, spanY = 2),
        ) + styledHome.gridItems.filterIsInstance<HomeGridSlot.App>()
        val digitalWidgets = baseWidgets.copy(
            clock = ClockWidgetState(
                hour = 7,
                minute = 0,
                dayLabel = "Per 13",
                dayOfMonth = 13,
                weekdayShort = "PERŞ",
                monthName = "Ekim",
                fullDateLabel = "13 Ekim Perşembe",
                is24HourSystem = true,
            ),
        )
        captureHomeShot(
            name = "101-dijital-saat-4x2",
            state = styledHome.copy(gridItems = digitalClockPage, pages = listOf(digitalClockPage)),
            widgets = digitalWidgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 102: Spoken Word Clock ("Yediyi on geçiyor" + "13 Ekim Perşembe") on home screen.
        val wordClockPage = listOf(
            HomeGridSlot.Widget(
                placedItemId = 100L,
                kind = WidgetKind.CLOCK,
                x = 0,
                y = 0,
                spanX = 4,
                spanY = 2,
                options = ClockWidgetOptions(
                    style = ClockStyle.WORD,
                    showDate = true,
                    colorMode = ClockColorMode.TEXT,
                ).toOptionsMap(),
            ),
            HomeGridSlot.Widget(102L, WidgetKind.MUSIC, x = 0, y = 2, spanX = 4, spanY = 2),
        ) + styledHome.gridItems.filterIsInstance<HomeGridSlot.App>()
        val wordWidgets = baseWidgets.copy(
            clock = ClockWidgetState(
                hour = 7,
                minute = 10,
                dayLabel = "Per 13",
                dayOfMonth = 13,
                weekdayShort = "PERŞ",
                monthName = "Ekim",
                fullDateLabel = "13 Ekim Perşembe",
                is24HourSystem = true,
            ),
        )
        captureHomeShot(
            name = "102-yazi-saat",
            state = styledHome.copy(gridItems = wordClockPage, pages = listOf(wordClockPage)),
            widgets = wordWidgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 103: Ring style Battery widget on home screen.
        val ringBatteryPage = styledHome.gridItems.map { slot ->
            if (slot is HomeGridSlot.Widget && slot.kind == WidgetKind.BATTERY) {
                slot.copy(
                    options = BatteryWidgetOptions(
                        style = BatteryStyle.RING,
                        showPercent = true,
                    ).toOptionsMap(),
                )
            } else {
                slot
            }
        }
        captureHomeShot(
            name = "103-halka-pil",
            state = styledHome.copy(gridItems = ringBatteryPage, pages = listOf(ringBatteryPage)),
            widgets = baseWidgets,
            iconLoader = iconLoader,
            dark = true,
        )
    }

    // 104: Narrow 360 dp screen with Battery ("Telefon · 36 dk") + 5-button Music widget; no clipping.
    // 104: Dar 360 dp ekranda Pil ("Telefon · 36 dk") ve 5 düğmeli Müzik widget'ı; taşma olmamalı.
    @Test
    @Config(sdk = [36], qualifiers = "tr-w360dp-h800dp-xxhdpi", application = Application::class)
    fun darEkranMuzikVePilV8() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState().copy(
            battery = BatteryWidgetState(
                phoneLevel = 78,
                isCharging = true,
                chargeRemainingMinutes = 36,
                bluetoothDevice = BluetoothBatteryUi(name = "Buds Pro", level = 64),
            ),
        )
        val narrowHome = fakeHomeUiState().copy(
            iconStyle = IconStyle.DEPTH,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
        )
        captureHomeShot(
            name = "104-dar-ekran-muzik-pil",
            state = narrowHome,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
        )
    }

    // 11 (v9 H1–H5): Removable 4×1 Glance widget with edit frame (105), Corners group (106),
    // 6 new widgets on dark home (107), Widget picker v9 list (108), Weather internet notice (109),
    // Settings › Privacy screen (110), Weather 4×2 5-hour strip (111), and new widgets in light theme (112).
    //
    // 11 (v9 H1–H5): Çerçeveli 4×1 Bir bakışta widget'ı (105), Köşeler grubu (106), koyu ana ekranda
    // 6 yeni widget (107), v9 Widget ekle listesi (108), Hava internet bildirimi (109),
    // Ayarlar › Gizlilik ekranı (110), 4×2 saatlik Hava (111) ve açık temada yeni widget'lar (112).
    @Test
    fun birBakistaVeYeniWidgetlarV9() {
        val iconLoader = StyledFakeAppIconLoader()
        val sampleWeatherData = WeatherData(
            temperatureC = 14.2,
            weatherCode = 2,
            highC = 17.0,
            lowC = 9.0,
            hourly = listOf(
                WeatherHourlyPoint("14:00", 14.2, 2),
                WeatherHourlyPoint("15:00", 15.1, 1),
                WeatherHourlyPoint("16:00", 16.0, 0),
                WeatherHourlyPoint("17:00", 14.5, 3),
                WeatherHourlyPoint("18:00", 12.8, 61),
            ),
            cityName = "İstanbul",
            fetchedAtEpochMs = 1_765_720_800_000L,
        )
        val v9Widgets = fakeAllWidgetsState().copy(
            glance = GlanceWidgetState(
                longDate = "Pazartesi, 14 Aralık",
                shortDate = "14 Ara Pzt",
                nextAlarmText = "18:00",
                weatherTempC = 14.2,
                weatherKind = WmoWeatherKind.PARTLY_CLOUDY,
            ),
            weather = WeatherWidgetState(
                networkEnabled = true,
                hasLocationPermission = true,
                data = sampleWeatherData,
                isStale = false,
            ),
            photo = PhotoWidgetState(
                photoPath = null,
                photoVersion = 1L,
                totalCount = 12,
                yearsAgoToday = 1,
                previewBitmap = fakeScenicPhotoBitmap(),
            ),
            calendarMonth = CalendarMonthWidgetState(
                hasPermission = true,
                year = 2026,
                month = 12,
                todayDayOfMonth = 14,
                eventDays = setOf(3, 9, 14, 18, 25),
            ),
            timer = TimerWidgetState(
                durationMinutes = 25,
                remainingMs = 25 * 60_000L,
                phase = FocusTimerPhase.IDLE,
                progress = 0f,
            ),
            storage = StorageWidgetState(
                usedBytes = 82_000_000_000L,
                totalBytes = 256_000_000_000L,
            ),
        )

        val baseStyledHome = fakeHomeUiState().copy(
            iconStyle = IconStyle.DEPTH,
            iconShape = IconShape.ROUNDED,
            iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
        )

        // 105: H1 — 4×1 wallpaper-native Glance widget at (0,0) wrapped in the G1 edit frame.
        val glancePage = listOf(
            HomeGridSlot.Widget(
                placedItemId = 1050L,
                kind = WidgetKind.GLANCE,
                x = 0,
                y = 0,
                spanX = 4,
                spanY = 1,
                options = GlanceWidgetOptions(
                    showAlarm = true,
                    showWeather = true,
                ).toOptionsMap(),
            ),
            HomeGridSlot.Widget(1051L, WidgetKind.CLOCK, x = 0, y = 1, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(1052L, WidgetKind.BATTERY, x = 2, y = 1, spanX = 2, spanY = 2),
        ) + baseStyledHome.gridItems.filterIsInstance<HomeGridSlot.App>()
        captureHomeShot(
            name = "105-bir-bakista-cerceve",
            state = baseStyledHome.copy(
                gridItems = glancePage,
                pages = listOf(glancePage),
                editingWidgetId = 1050L,
            ),
            widgets = v9Widgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 106: H2 — Wallpaper & style scrolled to the Corners group (UI 70%, App icon 32%, 4 live 48 dp previews).
        val dockKeys = listOf(
            AppKey("com.fake.phone", "com.fake.phone.Main", 0L),
            AppKey("com.fake.sms", "com.fake.sms.Main", 0L),
            AppKey("com.fake.browser", "com.fake.browser.Main", 0L),
            AppKey("com.fake.camera", "com.fake.camera.Main", 0L),
        )
        val cornersStyleState = WallpaperStyleUiState(
            settings = Settings(
                themeMode = ThemeMode.DARK,
                colorScheme = ColorSchemeId.TELA,
                iconStyle = IconStyle.DEPTH,
                iconShape = IconShape.ROUNDED,
                iconCornerPercent = 32,
                cornerStrength = 35,
            ),
            previewDockKeys = dockKeys,
            systemWallpaperColors = SystemWallpaperColors(),
        )
        captureRoboImage("build/outputs/roborazzi/106-koseler-grubu.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                cornerStrength = 35,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    WallpaperStyleContent(
                        state = cornersStyleState,
                        onEvent = {},
                        scrollState = ScrollState(initial = 3420),
                    )
                }
            }
        }

        // 107: H3 — All 6 new widgets showcased on a 4×6 dark home screen.
        val newWidgetsPage = listOf(
            HomeGridSlot.Widget(1070L, WidgetKind.WEATHER, x = 0, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(1071L, WidgetKind.PHOTO, x = 2, y = 0, spanX = 2, spanY = 2),
            HomeGridSlot.Widget(1072L, WidgetKind.CALENDAR_MONTH, x = 0, y = 2, spanX = 4, spanY = 2),
            HomeGridSlot.Widget(
                placedItemId = 1073L,
                kind = WidgetKind.NOTE,
                x = 0,
                y = 4,
                spanX = 4,
                spanY = 1,
                options = NoteWidgetOptions(
                    text = "Süt al · faturayı öde · Recep'i ara",
                ).toOptionsMap(),
            ),
            HomeGridSlot.Widget(1074L, WidgetKind.TIMER, x = 0, y = 5, spanX = 2, spanY = 1),
            HomeGridSlot.Widget(1075L, WidgetKind.STORAGE, x = 2, y = 5, spanX = 2, spanY = 1),
        )
        val newWidgetsHome = baseStyledHome.copy(
            gridRows = 6,
            gridItems = newWidgetsPage,
            pages = listOf(newWidgetsPage),
        )
        captureHomeShot(
            name = "107-yeni-widgetlar",
            state = newWidgetsHome,
            widgets = v9Widgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 108: H4 — Reordered 13-widget picker sheet over Home screen.
        captureRoboImage("build/outputs/roborazzi/108-widget-ekle-v9.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = baseStyledHome,
                            widgetStates = v9Widgets,
                            onWallpaper = true,
                            onEvent = {},
                        )
                        RubyBottomSheetFrame(openProgress = 1f) {
                            WidgetPickerSheetBody(
                                widgetStates = v9Widgets,
                                errorMessage = null,
                                onSelect = {},
                                onDismiss = {},
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.82f),
                            )
                        }
                    }
                }
            }
        }

        // 109: H5 — One-time weather internet consent bottom sheet over Home screen.
        captureRoboImage("build/outputs/roborazzi/109-hava-internet-bildirimi.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = true, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = baseStyledHome,
                            widgetStates = v9Widgets,
                            onWallpaper = true,
                            onEvent = {},
                        )
                        RubyBottomSheetFrame(openProgress = 1f) {
                            NetworkNoticeSheetBody(
                                bodyText = stringResource(DesignR.string.network_notice_weather_body),
                            )
                        }
                    }
                }
            }
        }

        // 110: H5 — Settings › Privacy › Features using the internet.
        val privacyState = fakeSettingsUiState().copy(
            settings = Settings(
                themeMode = ThemeMode.DARK,
                networkWeatherEnabled = false,
                searchWebSuggestions = true,
                networkUpdatesEnabled = true,
            ),
        )
        captureRoboImage("build/outputs/roborazzi/110-ayarlar-gizlilik.png") {
            RubyTheme(themeMode = ThemeMode.DARK, animationSpeed = AnimationSpeed.OFF) {
                PrivacyContent(
                    state = privacyState,
                    onEvent = {},
                )
            }
        }

        // 111: H3 — Weather 4×2 showing current summary + 5-hour forecast strip.
        val hourlyWeatherPage = listOf(
            HomeGridSlot.Widget(1110L, WidgetKind.WEATHER, x = 0, y = 0, spanX = 4, spanY = 2),
            HomeGridSlot.Widget(1111L, WidgetKind.CALENDAR_MONTH, x = 0, y = 2, spanX = 4, spanY = 2),
            HomeGridSlot.Widget(1112L, WidgetKind.TIMER, x = 0, y = 4, spanX = 2, spanY = 1),
            HomeGridSlot.Widget(1113L, WidgetKind.STORAGE, x = 2, y = 4, spanX = 2, spanY = 1),
        )
        captureHomeShot(
            name = "111-hava-saatlik-4x2",
            state = baseStyledHome.copy(
                gridItems = hourlyWeatherPage,
                pages = listOf(hourlyWeatherPage),
            ),
            widgets = v9Widgets,
            iconLoader = iconLoader,
            dark = true,
        )

        // 112: H3 — All 6 new widgets on a 4×6 light-theme home screen.
        captureHomeShot(
            name = "112-yeni-widgetlar-acik",
            state = newWidgetsHome,
            widgets = v9Widgets,
            iconLoader = iconLoader,
            dark = false,
        )
    }

    // Task 12 (v10): UI Style screen (I1 top, I2 mid, I3 bottom), translucent blurred & unblurred home,
    // blurred open app menu, Classic + Compact style, and light theme UI Style screen.
    // Görev 12 (v10): Arayüz stili ekranı (I1 üst, I2 orta, I3 alt), bulanık/bulanıksız ana ekran,
    // bulanık açık menü, Klasik + Sıkı görünüm ve açık tema Arayüz stili ekranı.
    @Test
    fun arayuzStiliV10() {
        val iconLoader = StyledFakeAppIconLoader()
        val widgets = fakeAllWidgetsState()
        val uiStyleSettings = Settings(
            themeMode = ThemeMode.DARK,
            colorScheme = ColorSchemeId.TELA,
            uiStyle = UiStyle.EXPRESSIVE,
            density = UiDensity.COMFORTABLE,
            surfaceOpacity = 100,
            foregroundLayersEnabled = true,
            foregroundOpacity = 65,
            layerOutline = false,
            borderEnabled = true,
            borderColor = UiBorderColor.KENAR,
            borderWidthDp = 1.0f,
            backgroundBlurEnabled = true,
            backgroundBlur = 40,
            shadowEnabled = true,
            shadowStrength = 50,
            shadowDirection = ShadowDirection.TOP,
            cornerStyle = CornerStyle.MATERIAL,
            cornerStrength = 50,
            iconCornerPercent = 32,
            buttonColor = ButtonColorRole.PRIMARY,
            containerSaturation = 100,
            menuOpacity = 85,
            sheetOpacity = 90,
            scrimEnabled = true,
            scrimAmount = 50,
            animationSpeed = AnimationSpeed.NORMAL,
        )
        val uiStyleState = UiStyleUiState(
            settings = uiStyleSettings,
            systemWallpaperColors = SystemWallpaperColors(),
        )

        // 113: I1 top — 150 dp live preview + Görünüm + Yüzeyler
        captureRoboImage("build/outputs/roborazzi/113-arayuz-stili-ust.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                UiStyleContent(
                    state = uiStyleState,
                    onEvent = {},
                    scrollState = ScrollState(initial = 0),
                )
            }
        }

        // 121: Katman kenarı açık — grup satırlarının kenarı dış köşeleri kesintisiz izlemeli
        captureRoboImage("build/outputs/roborazzi/121-arayuz-stili-katman-kenari.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                animationSpeed = AnimationSpeed.OFF,
                layerOutline = true,
            ) {
                UiStyleContent(
                    state = uiStyleState.copy(settings = uiStyleSettings.copy(layerOutline = true)),
                    onEvent = {},
                    scrollState = ScrollState(initial = 0),
                )
            }
        }

        // 114: I2 mid — Kenarlık + Bulanıklık + Gölge + Köşeler + Renkler
        captureRoboImage("build/outputs/roborazzi/114-arayuz-stili-orta.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                UiStyleContent(
                    state = uiStyleState,
                    onEvent = {},
                    scrollState = ScrollState(initial = 1550),
                )
            }
        }

        // 115: I3 bottom — Menüler ve alt sayfalar + Hareket + Varsayılanlara dön
        captureRoboImage("build/outputs/roborazzi/115-arayuz-stili-alt.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                UiStyleContent(
                    state = uiStyleState,
                    onEvent = {},
                    scrollState = ScrollState(initial = 3800),
                )
            }
        }

        val homePage = fakeCategoryPageHomeState(
            fakeHomeUiState().copy(
                iconStyle = IconStyle.DEPTH,
                iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
            ),
        ).copy(initialPage = 0)

        // 116: Home screen — static backdrop blur ON (40), foreground opacity 55% (I4)
        val blurOnHomeSettings = Settings(
            themeMode = ThemeMode.DARK,
            foregroundLayersEnabled = true,
            foregroundOpacity = 55,
            layerOutline = true,
            backgroundBlurEnabled = true,
            backgroundBlur = 40,
        )
        captureHomeShot(
            name = "116-ana-ekran-bulanik",
            state = homePage,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
            uiStyleSettings = blurOnHomeSettings,
        )

        // 117: Home screen — backdrop blur OFF, foreground opacity 55%
        captureHomeShot(
            name = "117-ana-ekran-bulanik-kapali",
            state = homePage,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
            uiStyleSettings = blurOnHomeSettings.copy(backgroundBlurEnabled = false),
        )

        // 118: Home screen with open app menu — backdrop blur ON, menu opacity 70%
        val menuTarget = AppEntry(
            key = AppKey("com.fake.browser", "com.fake.browser.Main", 0L),
            label = "Tarayıcı",
            isWork = false,
        )
        val menuOpenHome = homePage.copy(
            appMenu = AppMenuState(
                placedItemId = 99L,
                entry = menuTarget,
                isDock = false,
                anchor = MenuAnchor(left = 340f, top = 1220f, right = 520f, bottom = 1420f),
                shortcuts = listOf(
                    ShortcutRow(AppShortcut("s1", "com.fake.browser", 0L, "Yeni sekme")),
                    ShortcutRow(AppShortcut("s2", "com.fake.browser", 0L, "Gizli sekme")),
                ),
                isSystemApp = false,
            ),
        )
        captureHomeShot(
            name = "118-menu-acik-bulanik",
            state = menuOpenHome,
            widgets = widgets,
            iconLoader = iconLoader,
            dark = true,
            uiStyleSettings = blurOnHomeSettings.copy(
                menuOpacity = 70,
                borderEnabled = true,
                borderColor = UiBorderColor.KENAR,
                borderWidthDp = 1.0f,
            ),
        )

        // 119: Classic style + Compact density on UI Style screen
        val classicCompactState = UiStyleUiState(
            settings = uiStyleSettings.copy(
                uiStyle = UiStyle.CLASSIC,
                density = UiDensity.COMPACT,
                cornerStyle = CornerStyle.FIXED,
                cornerStrength = 40,
                layerOutline = true,
            ),
            systemWallpaperColors = SystemWallpaperColors(),
        )
        captureRoboImage("build/outputs/roborazzi/119-klasik-siki.png") {
            RubyTheme(
                themeMode = ThemeMode.DARK,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                UiStyleContent(
                    state = classicCompactState,
                    onEvent = {},
                    scrollState = ScrollState(initial = 0),
                )
            }
        }

        // 120: Light theme UI Style screen
        val lightUiStyleState = UiStyleUiState(
            settings = uiStyleSettings.copy(
                themeMode = ThemeMode.LIGHT,
                foregroundOpacity = 65,
            ),
            systemWallpaperColors = SystemWallpaperColors(),
        )
        captureRoboImage("build/outputs/roborazzi/120-arayuz-stili-acik.png") {
            RubyTheme(
                themeMode = ThemeMode.LIGHT,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                UiStyleContent(
                    state = lightUiStyleState,
                    onEvent = {},
                    scrollState = ScrollState(initial = 0),
                )
            }
        }
    }

    private fun fakeScenicPhotoBitmap(): ImageBitmap {
        val width = 360
        val height = 360
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // Warm sunset sky + twilight mountain silhouettes (pure local synthetic photo for Robolectric).
        // Robolectric için sentetik gün batımı gökyüzü ve dağ silüeti.
        val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                0f,
                height * 0.72f,
                intArrayOf(0xFF2B2E4A.toInt(), 0xFF8C4A5E.toInt(), 0xFFE89A68.toInt()),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), skyPaint)

        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFE1B3.toInt() }
        canvas.drawCircle(width * 0.68f, height * 0.38f, 34f, sunPaint)

        val farHill = android.graphics.Path().apply {
            moveTo(0f, height * 0.64f)
            lineTo(width * 0.28f, height * 0.48f)
            lineTo(width * 0.58f, height * 0.60f)
            lineTo(width * 0.85f, height * 0.46f)
            lineTo(width.toFloat(), height * 0.56f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        canvas.drawPath(farHill, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF42324A.toInt() })

        val nearHill = android.graphics.Path().apply {
            moveTo(0f, height * 0.76f)
            lineTo(width * 0.35f, height * 0.62f)
            lineTo(width * 0.74f, height * 0.74f)
            lineTo(width.toFloat(), height * 0.64f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        canvas.drawPath(nearHill, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1E1B29.toInt() })
        return bmp.asImageBitmap()
    }

    private fun fakeSearchFiles(): List<SearchResult.FileItem> = listOf(
        SearchResult.FileItem(
            fileId = 101L,
            name = "Tiyatro_Bilet_2026.pdf",
            mimeType = "application/pdf",
            sizeBytes = 420_000L,
            dateModifiedSeconds = 1_765_400_000L,
            relativePath = "Download",
            contentUri = "content://media/external/file/101",
            category = FileCategory.DOCUMENTS,
            score = 300,
        ),
        SearchResult.FileItem(
            fileId = 102L,
            name = "Tatil_Kadikoy_Gunbatimi.jpg",
            mimeType = "image/jpeg",
            sizeBytes = 3_450_000L,
            dateModifiedSeconds = 1_765_310_000L,
            relativePath = "DCIM/Camera",
            contentUri = "content://media/external/images/media/102",
            category = FileCategory.IMAGES,
            score = 200,
        ),
        SearchResult.FileItem(
            fileId = 103L,
            name = "Toplanti_Notlari.md",
            mimeType = "text/markdown",
            sizeBytes = 18_400L,
            dateModifiedSeconds = 1_765_220_000L,
            relativePath = "Documents",
            contentUri = "content://media/external/file/103",
            category = FileCategory.DOCUMENTS,
            score = 180,
        ),
        SearchResult.FileItem(
            fileId = 104L,
            name = "Ses_Kaydi_04.m4a",
            mimeType = "audio/mp4",
            sizeBytes = 1_820_000L,
            dateModifiedSeconds = 1_765_100_000L,
            relativePath = "Recordings",
            contentUri = "content://media/external/audio/media/104",
            category = FileCategory.AUDIO,
            score = 150,
        ),
    )

    private fun captureHomeShot(
        name: String,
        state: HomeUiState,
        widgets: HomeWidgetsUiState,
        iconLoader: AppIconLoader,
        dark: Boolean,
        dragState: HomeDragUiState? = null,
        cornerStrength: Int = Settings.DEFAULT_CORNER_STRENGTH,
        previewRecentHighlightedIndex: Int? = null,
        palette: ThemePalette = ThemePalette.RUBY,
        catppuccinFlavor: CatppuccinFlavor = CatppuccinFlavor.MOCHA,
        uiStyleSettings: Settings? = null,
    ) {
        val style = uiStyleSettings ?: Settings(cornerStrength = cornerStrength)
        captureRoboImage("build/outputs/roborazzi/$name.png") {
            RubyTheme(
                themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT,
                palette = palette,
                catppuccinFlavor = catppuccinFlavor,
                animationSpeed = AnimationSpeed.OFF,
                uiStyle = style.uiStyle,
                density = style.density,
                surfaceOpacity = style.surfaceOpacity,
                foregroundLayersEnabled = style.foregroundLayersEnabled,
                foregroundOpacity = style.foregroundOpacity,
                layerOutline = style.layerOutline,
                borderEnabled = style.borderEnabled,
                borderColor = style.borderColor,
                borderWidthDp = style.borderWidthDp,
                backgroundBlurEnabled = style.backgroundBlurEnabled,
                backgroundBlur = style.backgroundBlur,
                shadowEnabled = style.shadowEnabled,
                shadowStrength = style.shadowStrength,
                shadowDirection = style.shadowDirection,
                cornerStyle = style.cornerStyle,
                cornerStrength = style.cornerStrength,
                buttonColor = style.buttonColor,
                containerSaturation = style.containerSaturation,
                menuOpacity = style.menuOpacity,
                sheetOpacity = style.sheetOpacity,
                scrimEnabled = style.scrimEnabled,
                scrimAmount = style.scrimAmount,
            ) {
                val themeColors = RubyTheme.colors
                val density = LocalDensity.current
                val rootW = with(density) { 412.dp.toPx() }.toInt()
                val rootH = with(density) { 915.dp.toPx() }.toInt()
                val renderedBackdrop = remember(
                    dark,
                    themeColors,
                    style.backgroundBlurEnabled,
                    style.backgroundBlur,
                    uiStyleSettings,
                ) {
                    if (uiStyleSettings != null && style.backgroundBlurEnabled && style.backgroundBlur > 0) {
                        createStaticBackdropState(
                            wallpaperKind = WallpaperKind.RUBY,
                            photoFile = null,
                            rootWidthPx = rootW,
                            rootHeightPx = rootH,
                            dark = dark,
                            colors = themeColors,
                            adjustments = style.wallpaperAdjustments(),
                            backgroundBlur = style.backgroundBlur,
                        )
                    } else {
                        null
                    }
                }
                DisposableEffect(renderedBackdrop) {
                    onDispose { renderedBackdrop?.first?.recycle() }
                }
                CompositionLocalProvider(
                    LocalAppIconLoader provides iconLoader,
                    LocalBackdrop provides renderedBackdrop?.second,
                ) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = dark, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = state,
                            widgetStates = widgets,
                            onWallpaper = true,
                            onEvent = {},
                            dragState = dragState,
                            previewRecentHighlightedIndex = previewRecentHighlightedIndex,
                        )
                    }
                }
            }
        }
    }

    private fun fakeCategoryPageHomeState(baseHome: HomeUiState): HomeUiState {
        fun entries(prefix: String, labels: List<String>) = labels.mapIndexed { i, label ->
            AppEntry(AppKey("com.fake.$prefix$i", "Main", 0L), label, isWork = false)
        }
        val categoryPage = listOf(
            HomeGridSlot.Folder(
                placedItemId = 601L,
                name = "Sosyal",
                apps = entries("soc", listOf("WhatsApp", "Telegram", "Instagram", "Discord")),
                x = 0,
                y = 0,
                spanX = 2,
                spanY = 2,
            ),
            HomeGridSlot.Folder(
                placedItemId = 602L,
                name = "Üretkenlik",
                apps = entries("prod", listOf("Gmail", "Drive", "Notion", "Obsidian")),
                x = 2,
                y = 0,
                spanX = 2,
                spanY = 2,
            ),
            HomeGridSlot.Folder(
                placedItemId = 603L,
                name = "Fotoğraf ve video",
                apps = entries("photo", listOf("Fotoğraflar", "Galeri", "Kamera", "Snapseed")),
                x = 0,
                y = 2,
                spanX = 2,
                spanY = 2,
            ),
            HomeGridSlot.Folder(
                placedItemId = 604L,
                name = "Eğlence",
                apps = entries("ent", listOf("YouTube", "Spotify", "Netflix", "Podcast")),
                x = 2,
                y = 2,
                spanX = 2,
                spanY = 2,
            ),
        )
        return baseHome.copy(
            pages = listOf(baseHome.gridItems, categoryPage),
            initialPage = 1,
        )
    }
}

/**
 * Solid-colored circle icons for deterministic screenshot tests without PackageManager.
 * PackageManager olmadan kararlı ekran görüntüsü testleri için düz renkli daire simgeler.
 */
private class FakeAppIconLoader : AppIconLoader {
    override val changes: Flow<String> = emptyFlow()

    private val palette = intArrayOf(
        0xFF2B8A7E.toInt(),
        0xFF3E6AE1.toInt(),
        0xFFD65A6E.toInt(),
        0xFFD9912E.toInt(),
        0xFF7B5AC8.toInt(),
        0xFF2E9E6B.toInt(),
        0xFF4C7C9B.toInt(),
        0xFFC96548.toInt(),
    )

    private val cache = HashMap<AppKey, AppIconImage>()

    override fun peek(key: AppKey): AppIconImage = cache.getOrPut(key) { buildIcon(key) }

    override suspend fun load(key: AppKey): AppIconImage = peek(key)

    private fun buildIcon(key: AppKey): AppIconImage {
        val size = 112
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val color = palette[kotlin.math.abs(key.packageName.hashCode()) % palette.size]
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0x55FFFFFF }
        canvas.drawCircle(size / 2f, size / 2f, size * 0.22f, innerPaint)
        val image: ImageBitmap = bmp.asImageBitmap()
        return AppIconImage(full = image, monochrome = null, themeMask = null)
    }
}

/**
 * Icon loader with crisp monochrome glyphs and distinct per-app hues so 06a style screenshots
 * showcase DEPTH, TONAL, GLASS, SYSTEM and ORIGINAL distinctly.
 *
 * 06a stil ekran görüntülerinin DEPTH, TONAL, GLASS, SYSTEM ve ORIGINAL stillerini belirgin
 * göstermesi için tek renk glifli ve uygulama başına farklı renk tonlu sahte simge yükleyici.
 */
private class StyledFakeAppIconLoader : AppIconLoader {
    override val changes: Flow<String> = emptyFlow()

    private val palette = intArrayOf(
        0xFFE53935.toInt(), // red
        0xFF1E88E5.toInt(), // blue
        0xFF43A047.toInt(), // green
        0xFFFB8C00.toInt(), // orange
        0xFF8E24AA.toInt(), // purple
        0xFF00ACC1.toInt(), // cyan
        0xFFD81B60.toInt(), // pink
        0xFFFDD835.toInt(), // yellow
    )

    private val cache = HashMap<AppKey, AppIconImage>()

    override fun peek(key: AppKey): AppIconImage = cache.getOrPut(key) { buildIcon(key) }

    override suspend fun load(key: AppKey): AppIconImage = peek(key)

    private fun buildIcon(key: AppKey): AppIconImage {
        val size = 112
        val idx = kotlin.math.abs(key.packageName.hashCode()) % palette.size
        val color = palette[idx]

        val fullBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val fullCanvas = Canvas(fullBmp)
        fullCanvas.drawColor(color)
        val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = 0xFFFFFFFF.toInt() }
        drawGlyph(fullCanvas, size, idx, glyphPaint)

        val monoBmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val monoCanvas = Canvas(monoBmp)
        drawGlyph(monoCanvas, size, idx, glyphPaint)

        return AppIconImage(
            full = fullBmp.asImageBitmap(),
            monochrome = monoBmp.asImageBitmap(),
            themeMask = null,
            dominantHue = extractDominantHue(fullBmp),
            dominantHueComputed = true,
        )
    }

    private fun drawGlyph(canvas: Canvas, size: Int, variant: Int, paint: Paint) {
        val c = size / 2f
        val r = size * 0.24f
        when (variant % 4) {
            0 -> canvas.drawCircle(c, c, r, paint)
            1 -> canvas.drawRoundRect(c - r, c - r, c + r, c + r, r * 0.35f, r * 0.35f, paint)
            2 -> {
                val bar = r * 0.36f
                canvas.drawRoundRect(c - r, c - bar, c + r, c + bar, bar, bar, paint)
                canvas.drawRoundRect(c - bar, c - r, c + bar, c + r, bar, bar, paint)
            }
            else -> {
                val strokePaint = Paint(paint).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = size * 0.08f
                }
                canvas.drawCircle(c, c, r * 0.85f, strokePaint)
            }
        }
    }
}

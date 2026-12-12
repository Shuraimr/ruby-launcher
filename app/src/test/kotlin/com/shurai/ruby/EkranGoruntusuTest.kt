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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.shurai.ruby.core.designsystem.component.RubyBottomSheetFrame
import com.shurai.ruby.core.designsystem.icon.AppIconImage
import com.shurai.ruby.core.designsystem.icon.AppIconLoader
import com.shurai.ruby.core.designsystem.icon.LocalAppIconLoader
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.AppShortcut
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.platform.widget.extractAlbumArtColors
import com.shurai.ruby.core.update.UpdateUiModel
import com.shurai.ruby.core.update.Version
import com.shurai.ruby.feature.settings.ui.BackupContent
import com.shurai.ruby.feature.settings.ui.GesturesContent
import com.shurai.ruby.feature.settings.ui.SettingsContent
import com.shurai.ruby.feature.settings.vm.BackupStatus
import com.shurai.ruby.feature.settings.vm.BackupUiState
import com.shurai.ruby.feature.settings.vm.SettingsUiState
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
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import com.shurai.ruby.feature.home.vm.HomeUiState
import com.shurai.ruby.feature.home.vm.MenuAnchor
import com.shurai.ruby.feature.home.vm.OpenFolderState
import com.shurai.ruby.feature.home.widget.AgendaDayItem
import com.shurai.ruby.feature.home.widget.AgendaEventItem
import com.shurai.ruby.feature.home.widget.AgendaWidget
import com.shurai.ruby.feature.home.widget.AgendaWidgetState
import com.shurai.ruby.feature.home.widget.BatteryWidget
import com.shurai.ruby.feature.home.widget.BatteryWidgetState
import com.shurai.ruby.feature.home.widget.BluetoothBatteryUi
import com.shurai.ruby.feature.home.widget.ClockWidget
import com.shurai.ruby.feature.home.widget.ClockWidgetState
import com.shurai.ruby.feature.home.widget.ContactsWidget
import com.shurai.ruby.feature.home.widget.ContactsWidgetState
import com.shurai.ruby.feature.home.widget.HomeWidgetsUiState
import com.shurai.ruby.feature.home.widget.MusicCompactWidget
import com.shurai.ruby.feature.home.widget.MusicWidget
import com.shurai.ruby.feature.home.widget.MusicWidgetState
import com.shurai.ruby.feature.home.widget.QuickWidget
import com.shurai.ruby.feature.home.widget.QuickWidgetState
import com.shurai.ruby.feature.home.widget.StarredContactUi
import com.shurai.ruby.feature.home.widget.WidgetDimensions
import com.shurai.ruby.feature.home.widget.WidgetPickerSheetBody
import com.shurai.ruby.feature.home.widget.WidgetPickerSheetContent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import org.junit.Test
import org.junit.runner.RunWith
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
                iconShape = IconShape.CIRCLE,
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
        dayLabel = "Cmt, 12 Ara",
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
            themedIcons = false,
            dockItems = dock,
            gridItems = grid,
            voiceSearchAvailable = true,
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
                            themedIcons = drawerState.themedIcons,
                            iconShape = drawerState.iconShape,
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

    private fun captureHomeShot(
        name: String,
        state: HomeUiState,
        widgets: HomeWidgetsUiState,
        iconLoader: AppIconLoader,
        dark: Boolean,
        dragState: HomeDragUiState? = null,
    ) {
        captureRoboImage("build/outputs/roborazzi/$name.png") {
            RubyTheme(
                themeMode = if (dark) ThemeMode.DARK else ThemeMode.LIGHT,
                animationSpeed = AnimationSpeed.OFF,
            ) {
                CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
                    Box(Modifier.fillMaxSize()) {
                        RubyWallpaper(dark = dark, modifier = Modifier.fillMaxSize())
                        HomeContent(
                            state = state,
                            widgetStates = widgets,
                            onWallpaper = true,
                            onEvent = {},
                            dragState = dragState,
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

// Root Compose tree: applies RubyTheme, provides AppIconLoader, runs Navigation 3 with rubychat-style
// slide/parallax transitions & predictive back, and layers Home/Drawer/Search.
// Why wired here: feature modules stay decoupled and never import each other.
//
// Kök Compose ağacı: RubyTheme'i uygular, AppIconLoader'ı verir, rubychat tarzı kayma/paralaks
// geçişleri ve öngörülü geri ile Navigation 3'ü çalıştırır ve Ana ekran/Çekmece/Arama'yı katmanlar.
// Neden burada birleştirilir: özellik modülleri ayrık kalır ve birbirini import etmez.
package com.shurai.ruby

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.designsystem.icon.AppIconLoader
import com.shurai.ruby.core.designsystem.icon.LocalAppIconLoader
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.WallpaperColorMatcher
import com.shurai.ruby.core.designsystem.theme.paletteRubyColors
import com.shurai.ruby.core.designsystem.wallpaper.LocalBackdrop
import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.WallpaperBitmapRenderer
import com.shurai.ruby.core.designsystem.wallpaper.WallpaperDimScrim
import com.shurai.ruby.core.designsystem.wallpaper.rememberWallpaperBackdrop
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.platform.WallpaperSource
import com.shurai.ruby.feature.drawer.ui.DrawerOverlay
import com.shurai.ruby.feature.drawer.ui.rememberDrawerController
import com.shurai.ruby.feature.home.ui.HomeScreen
import com.shurai.ruby.feature.home.ui.rememberHomeDragController
import com.shurai.ruby.feature.search.ui.SearchOverlay
import com.shurai.ruby.feature.settings.ui.BackupScreen
import com.shurai.ruby.feature.settings.ui.GesturesScreen
import com.shurai.ruby.feature.settings.ui.GridSettingsScreen
import com.shurai.ruby.feature.settings.ui.HiddenAppsScreen
import com.shurai.ruby.feature.settings.ui.PrivacyScreen
import com.shurai.ruby.feature.settings.ui.SearchSettingsScreen
import com.shurai.ruby.feature.settings.ui.SettingsScreen
import com.shurai.ruby.feature.settings.ui.UiStyleScreen
import com.shurai.ruby.feature.settings.ui.UpdatesScreen
import com.shurai.ruby.feature.settings.ui.WallpaperAdjustScreen
import com.shurai.ruby.feature.settings.ui.WallpaperStyleScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import java.io.File
import kotlin.math.roundToInt

sealed interface RubyRoute {
    data object Home : RubyRoute
    data object Settings : RubyRoute
    data object WallpaperStyle : RubyRoute
    data object WallpaperAdjust : RubyRoute
    data object UiStyle : RubyRoute
    data object GridSettings : RubyRoute
    data object HiddenApps : RubyRoute
    data object Gestures : RubyRoute
    data object SearchSettings : RubyRoute
    data object Privacy : RubyRoute
    data object Updates : RubyRoute
    data object Backup : RubyRoute
}

@Composable
fun RubyRoot(
    homeResetSignal: Int,
    refreshSystemSignal: Int,
    onRequestDefaultHome: () -> Unit,
    onDarkThemeChanged: (Boolean) -> Unit,
) {
    val settingsRepository: SettingsRepository = koinInject()
    val iconLoader: AppIconLoader = koinInject()
    val wallpaperSource: WallpaperSource = koinInject()
    val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = Settings())
    val systemWallpaperColors by wallpaperSource.colors.collectAsStateWithLifecycle()

    RubyTheme(
        themeMode = settings.themeMode,
        scheme = settings.colorScheme,
        palette = settings.themePalette,
        catppuccinFlavor = settings.catppuccinFlavor,
        font = settings.font,
        animationSpeed = settings.animationSpeed,
        hapticsLevel = settings.haptics,
        uiStyle = settings.uiStyle,
        density = settings.density,
        surfaceOpacity = settings.surfaceOpacity,
        foregroundLayersEnabled = settings.foregroundLayersEnabled,
        foregroundOpacity = settings.foregroundOpacity,
        layerOutline = settings.layerOutline,
        borderEnabled = settings.borderEnabled,
        borderColor = settings.borderColor,
        borderWidthDp = settings.borderWidthDp,
        backgroundBlurEnabled = settings.backgroundBlurEnabled,
        backgroundBlur = settings.backgroundBlur,
        shadowEnabled = settings.shadowEnabled,
        shadowStrength = settings.shadowStrength,
        shadowDirection = settings.shadowDirection,
        cornerStyle = settings.cornerStyle,
        cornerStrength = settings.cornerStrength,
        buttonColor = settings.buttonColor,
        containerSaturation = settings.containerSaturation,
        menuOpacity = settings.menuOpacity,
        sheetOpacity = settings.sheetOpacity,
        scrimEnabled = settings.scrimEnabled,
        scrimAmount = settings.scrimAmount,
    ) {
        val isDark = RubyTheme.isDark
        val motion = RubyTheme.motion
        val hostView = LocalView.current
        val appContext = LocalContext.current.applicationContext
        val latestColors by rememberUpdatedState(RubyTheme.colors)
        LaunchedEffect(isDark) {
            onDarkThemeChanged(isDark)
        }

        // Re-match wallpaper colors in the background whenever auto-palette is enabled and the
        // wallpaper changes (including external system wallpaper changes). Never alters ThemeMode.
        // Only observe systemWallpaperColors when wallpaperKind == SYSTEM so G5's system sync write
        // can never re-trigger auto-palette matching.
        //
        // Otomatik palet açıkken duvar kâğıdı değiştiğinde arka planda renk eşlemesi yapar.
        // systemWallpaperColors yalnızca SYSTEM türünde izlenir; G5 eşitlemesi döngü oluşturmaz.
        val systemColorsKey = if (settings.wallpaperKind == WallpaperKind.SYSTEM) systemWallpaperColors else null
        LaunchedEffect(
            settings.autoPaletteFromWallpaper,
            settings.wallpaperKind,
            settings.wallpaperPhotoVersion,
            systemColorsKey,
        ) {
            if (!settings.autoPaletteFromWallpaper) return@LaunchedEffect
            val pixels = when (settings.wallpaperKind) {
                WallpaperKind.PHOTO -> wallpaperSource.readPhotoSamplePixels(WallpaperColorMatcher.SAMPLE_SIZE)
                    ?: WallpaperColorMatcher.pixelsForRubyCrystal(isDark)

                WallpaperKind.SYSTEM -> WallpaperColorMatcher.pixelsFromSwatches(
                    listOfNotNull(
                        systemWallpaperColors.primary,
                        systemWallpaperColors.secondary,
                        systemWallpaperColors.tertiary,
                    ),
                )

                WallpaperKind.RUBY -> WallpaperColorMatcher.pixelsForRubyCrystal(isDark)
            }
            val match = withContext(Dispatchers.Default) {
                WallpaperColorMatcher.matchPixels(pixels)
            }
            val alreadyApplied = settings.themePalette == match.palette &&
                (match.palette != com.shurai.ruby.core.model.ThemePalette.RUBY || settings.colorScheme == match.colorScheme) &&
                (match.palette != com.shurai.ruby.core.model.ThemePalette.CATPPUCCIN || settings.catppuccinFlavor == match.catppuccinFlavor) &&
                settings.extractedWallpaperColors == match.dominantColorsArgb
            if (!alreadyApplied) {
                settingsRepository.applyAutoMatchedPalette(
                    palette = match.palette,
                    colorScheme = match.colorScheme,
                    catppuccinFlavor = match.catppuccinFlavor,
                    extractedColors = match.dominantColorsArgb,
                )
            }
        }

        // G5: Mirror RUBY's crystal or photo wallpaper (with all fine adjustments) to Android's
        // system home wallpaper (FLAG_SYSTEM only, lock screen untouched). Debounced 1 s and
        // deduplicated via input hash so rapid tweaks only write the final bitmap once.
        //
        // G5: RUBY kristal veya fotoğraf duvar kâğıdını (tüm ince ayarlarla) yalnızca ana ekran
        // sistem duvar kâğıdına (FLAG_SYSTEM) yansıtır; 1 sn bekleyip yalnız son değişikliği yazar.
        val syncAdjustments = settings.wallpaperAdjustments()
        LaunchedEffect(
            settings.syncSystemWallpaper,
            settings.wallpaperKind,
            settings.wallpaperPhotoVersion,
            syncAdjustments,
            isDark,
            settings.themePalette,
            settings.colorScheme,
            settings.catppuccinFlavor,
        ) {
            if (!settings.syncSystemWallpaper || settings.wallpaperKind == WallpaperKind.SYSTEM) {
                return@LaunchedEffect
            }
            delay(1_000L)
            val (screenW, screenH) = wallpaperSource.screenDimensions()
            val settledColors = if (
                settings.themePalette == com.shurai.ruby.core.model.ThemePalette.RUBY &&
                settings.colorScheme == com.shurai.ruby.core.model.ColorSchemeId.DINAMIK
            ) {
                latestColors
            } else {
                paletteRubyColors(
                    palette = settings.themePalette,
                    dark = isDark,
                    catppuccinFlavor = settings.catppuccinFlavor,
                    rubyScheme = settings.colorScheme,
                )
            }
            val inputHash = WallpaperBitmapRenderer.computeSyncHash(
                kind = settings.wallpaperKind,
                photoVersion = settings.wallpaperPhotoVersion,
                dark = isDark,
                colors = settledColors,
                adjustments = syncAdjustments,
                width = screenW,
                height = screenH,
            )
            if (wallpaperSource.isAlreadySynced(inputHash)) return@LaunchedEffect

            val bitmap = withContext(Dispatchers.Default) {
                when (settings.wallpaperKind) {
                    WallpaperKind.RUBY -> WallpaperBitmapRenderer.renderRubyCrystalBitmap(
                        width = screenW,
                        height = screenH,
                        dark = isDark,
                        colors = settledColors,
                        adjustments = syncAdjustments,
                    )

                    WallpaperKind.PHOTO -> WallpaperBitmapRenderer.renderPhotoBitmap(
                        photoFile = File(appContext.filesDir, WallpaperKind.PHOTO_PATH),
                        width = screenW,
                        height = screenH,
                        dark = isDark,
                        adjustments = syncAdjustments,
                    )

                    WallpaperKind.SYSTEM -> null
                }
            } ?: return@LaunchedEffect

            try {
                wallpaperSource.applySystemWallpaperBitmap(bitmap, inputHash)
            } finally {
                bitmap.recycle()
            }
        }

        val wallpaperParallax = remember { mutableFloatStateOf(0.5f) }
        var wallpaperCurrentPage by remember { mutableIntStateOf(0) }
        var wallpaperPageCount by remember { mutableIntStateOf(1) }
        var rootSize by remember { mutableStateOf(IntSize.Zero) }

        val backdropPhotoFile = remember(appContext) {
            File(appContext.filesDir, WallpaperKind.PHOTO_PATH)
        }
        val staticBackdrop = rememberWallpaperBackdrop(
            wallpaperKind = settings.wallpaperKind,
            photoFile = backdropPhotoFile,
            photoVersion = settings.wallpaperPhotoVersion,
            dark = isDark,
            colors = RubyTheme.colors,
            adjustments = syncAdjustments,
            backgroundBlurEnabled = settings.backgroundBlurEnabled,
            backgroundBlur = settings.backgroundBlur,
            rootWidthPx = rootSize.width,
            rootHeightPx = rootSize.height,
            // Lambda: read at draw time only, so swiping does not recompose the whole app.
            // Lambda: yalnızca çizim anında okunur; kaydırma bütün uygulamayı yeniden oluşturmaz.
            scrollProgress = { wallpaperParallax.floatValue },
            currentPage = wallpaperCurrentPage,
            pageCount = wallpaperPageCount,
        )

        CompositionLocalProvider(
            LocalAppIconLoader provides iconLoader,
            LocalBackdrop provides staticBackdrop,
        ) {
            val backStack = remember { mutableStateListOf<RubyRoute>(RubyRoute.Home) }
            var drawerOpen by remember { mutableStateOf(false) }
            val drawerController = rememberDrawerController()
            val homeDragController = rememberHomeDragController()
            val gestureScope = rememberCoroutineScope()
            var searchOpen by remember { mutableStateOf(false) }
            var searchInitialQuery by remember { mutableStateOf<String?>(null) }
            var searchPillBounds by remember { mutableStateOf<Rect?>(null) }
            val searchOpenProgress = remember { mutableFloatStateOf(0f) }
            var openWidgetPickerSignal by remember { mutableIntStateOf(0) }

            fun pushRoute(route: RubyRoute) {
                if (backStack.lastOrNull() != route) {
                    backStack.add(route)
                }
            }

            fun popRoute() {
                if (backStack.size > 1) {
                    backStack.removeAt(backStack.lastIndex)
                }
            }

            fun popToHome() {
                while (backStack.size > 1) {
                    backStack.removeAt(backStack.lastIndex)
                }
            }

            // Pressing the Home button resets Settings, Search, Drawer and any home menus/folders.
            // Ana ekran tuşuna basmak Ayarlar, Arama, Çekmece ve ana ekran menü/klasörlerini kapatır.
            LaunchedEffect(homeResetSignal) {
                if (homeResetSignal > 0) {
                    searchOpen = false
                    searchInitialQuery = null
                    drawerOpen = false
                    popToHome()
                }
            }

            // Figma D / rubychat Ben.svelte transition: sub-page slides in from right (320 ms),
            // parent list shifts -25% X and dims to 0.4 alpha; pop & predictive back reverse it.
            // Figma D / rubychat Ben.svelte geçişi: alt sayfa sağdan kayar (320 ms), ana liste
            // -%25 X kayar ve 0.4 saydamlığa iner; geri ve öngörülü geri bunu tersine çevirir.
            val pushTransition: ContentTransform = if (motion.animationsEnabled) {
                val enter = slideInHorizontally(
                    animationSpec = motion.tweenSpec(RubyMotion.EKRAN),
                ) { fullWidth -> fullWidth }
                val exit = slideOutHorizontally(
                    animationSpec = motion.tweenSpec(RubyMotion.EKRAN),
                ) { fullWidth -> -(fullWidth * 0.25f).roundToInt() } +
                    fadeOut(
                        animationSpec = motion.tweenSpec(RubyMotion.EKRAN),
                        targetAlpha = 0.4f,
                    )
                ContentTransform(
                    targetContentEnter = enter,
                    initialContentExit = exit,
                    targetContentZIndex = 1f,
                )
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }

            val popTransition: ContentTransform = if (motion.animationsEnabled) {
                val enter = slideInHorizontally(
                    animationSpec = motion.tweenSpec(RubyMotion.EKRAN),
                ) { fullWidth -> -(fullWidth * 0.25f).roundToInt() } +
                    fadeIn(
                        animationSpec = motion.tweenSpec(RubyMotion.EKRAN),
                        initialAlpha = 0.4f,
                    )
                val exit = slideOutHorizontally(
                    animationSpec = motion.tweenSpec(RubyMotion.EKRAN),
                ) { fullWidth -> fullWidth }
                // Negative zIndex keeps the exiting sub-page sliding over the returning parent list.
                // Negatif zIndex çıkan alt sayfayı geri gelen ana listenin üstünde tutar.
                ContentTransform(
                    targetContentEnter = enter,
                    initialContentExit = exit,
                    targetContentZIndex = -1f,
                )
            } else {
                EnterTransition.None togetherWith ExitTransition.None
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { rootSize = it },
            ) {
                NavDisplay(
                    backStack = backStack,
                    onBack = ::popRoute,
                    transitionSpec = { pushTransition },
                    popTransitionSpec = { popTransition },
                    predictivePopTransitionSpec = { _ -> popTransition },
                    entryProvider = { route ->
                    when (route) {
                        RubyRoute.Home -> NavEntry(route) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                // Apply user fine-tuning adjustments (pan/zoom, blur, dim, saturation, scroll mode)
                                // to RUBY crystal and PHOTO; SYSTEM applies dim scrim and WallpaperManager offsets.
                                // İnce ayarları (konum/yakınlaştırma, bulanıklık, karartma, doygunluk, kaydırma)
                                // RUBY kristal ve PHOTO'ya uygula; SYSTEM karartma ve WallpaperManager kaydırması alır.
                                val wallpaperAdjustments = settings.wallpaperAdjustments()
                                when (settings.wallpaperKind) {
                                    WallpaperKind.RUBY -> RubyWallpaper(
                                        dark = isDark,
                                        adjustments = wallpaperAdjustments,
                                        scrollProgress = wallpaperParallax.floatValue,
                                        currentPage = wallpaperCurrentPage,
                                        pageCount = wallpaperPageCount,
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    WallpaperKind.PHOTO -> PhotoWallpaper(
                                        version = settings.wallpaperPhotoVersion,
                                        dark = isDark,
                                        adjustments = wallpaperAdjustments,
                                        scrollProgress = wallpaperParallax.floatValue,
                                        currentPage = wallpaperCurrentPage,
                                        pageCount = wallpaperPageCount,
                                        modifier = Modifier.fillMaxSize(),
                                    )

                                    WallpaperKind.SYSTEM -> WallpaperDimScrim(
                                        dimPercent = wallpaperAdjustments.effectiveDimPercent(isDark),
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }

                                HomeScreen(
                                    onDrawerDragStart = drawerController::startDrag,
                                    onDrawerDrag = drawerController::drag,
                                    onDrawerRelease = { velocityY ->
                                        gestureScope.launch {
                                            if (drawerController.release(velocityY)) drawerOpen = true
                                        }
                                    },
                                    onOpenSearch = {
                                        searchInitialQuery = null
                                        searchOpen = true
                                    },
                                    onOpenSettings = { pushRoute(RubyRoute.Settings) },
                                    onOpenWallpaperStyle = { pushRoute(RubyRoute.WallpaperStyle) },
                                    onOpenEffects = { pushRoute(RubyRoute.UiStyle) },
                                    onRequestDefaultHome = onRequestDefaultHome,
                                    homeResetSignal = homeResetSignal,
                                    refreshSystemSignal = refreshSystemSignal,
                                    onWallpaper = true,
                                    openWidgetPickerSignal = openWidgetPickerSignal,
                                    dragController = homeDragController,
                                    onPagerScrollProgress = { wallpaperParallax.floatValue = it },
                                    onPagerPageState = { progress, currentPage, pageCount ->
                                        wallpaperParallax.floatValue = progress
                                        wallpaperCurrentPage = currentPage
                                        wallpaperPageCount = pageCount
                                        if (settings.wallpaperKind == WallpaperKind.SYSTEM) {
                                            wallpaperSource.updateSystemWallpaperOffset(
                                                windowToken = hostView.windowToken,
                                                scrollProgress = progress,
                                                currentPage = currentPage,
                                                pageCount = pageCount,
                                                scrollMode = settings.wallpaperScrollMode,
                                            )
                                        }
                                    },
                                    onSearchPillBoundsChanged = { searchPillBounds = it },
                                    searchOpenProgress = { searchOpenProgress.floatValue },
                                )

                                DrawerOverlay(
                                    isOpen = drawerOpen,
                                    controller = drawerController,
                                    onDismiss = { drawerOpen = false },
                                    onOpenSearch = {
                                        searchInitialQuery = null
                                        searchOpen = true
                                    },
                                    onSearchEverywhere = { query ->
                                        drawerOpen = false
                                        searchInitialQuery = query
                                        searchOpen = true
                                    },
                                    onOpenSettings = {
                                        drawerOpen = false
                                        pushRoute(RubyRoute.Settings)
                                    },
                                    onStartExternalDrag = { entry, pointerPosition ->
                                        drawerOpen = false
                                        homeDragController.startExternalDrag(entry, pointerPosition)
                                    },
                                    onUpdateExternalDrag = homeDragController::updatePointer,
                                    onEndExternalDrag = homeDragController::endDrag,
                                )

                                SearchOverlay(
                                    isOpen = searchOpen,
                                    onDismiss = {
                                        searchOpen = false
                                        searchInitialQuery = null
                                    },
                                    sourceBounds = searchPillBounds,
                                    initialQuery = searchInitialQuery,
                                    onOpenProgressChanged = { searchOpenProgress.floatValue = it },
                                )
                            }
                        }

                        RubyRoute.Settings -> NavEntry(route) {
                            SettingsScreen(
                                onBack = ::popRoute,
                                onOpenWallpaperStyle = { pushRoute(RubyRoute.WallpaperStyle) },
                                onOpenUiStyle = { pushRoute(RubyRoute.UiStyle) },
                                onOpenGrid = { pushRoute(RubyRoute.GridSettings) },
                                onOpenWidgets = {
                                    popToHome()
                                    openWidgetPickerSignal++
                                },
                                onOpenHiddenApps = { pushRoute(RubyRoute.HiddenApps) },
                                onOpenGestures = { pushRoute(RubyRoute.Gestures) },
                                onOpenSearch = { pushRoute(RubyRoute.SearchSettings) },
                                onOpenPrivacy = { pushRoute(RubyRoute.Privacy) },
                                onOpenUpdates = { pushRoute(RubyRoute.Updates) },
                                onOpenBackup = { pushRoute(RubyRoute.Backup) },
                                onRequestDefaultHome = onRequestDefaultHome,
                                refreshDefaultHomeSignal = refreshSystemSignal,
                            )
                        }

                        RubyRoute.WallpaperStyle -> NavEntry(route) {
                            WallpaperStyleScreen(
                                onBack = ::popRoute,
                                onOpenWallpaperAdjust = { pushRoute(RubyRoute.WallpaperAdjust) },
                                onOpenUiStyle = { pushRoute(RubyRoute.UiStyle) },
                                refreshSignal = refreshSystemSignal,
                            )
                        }

                        RubyRoute.WallpaperAdjust -> NavEntry(route) {
                            WallpaperAdjustScreen(onBack = ::popRoute)
                        }

                        RubyRoute.UiStyle -> NavEntry(route) {
                            UiStyleScreen(onBack = ::popRoute)
                        }

                        RubyRoute.GridSettings -> NavEntry(route) {
                            GridSettingsScreen(onBack = ::popRoute)
                        }

                        RubyRoute.HiddenApps -> NavEntry(route) {
                            HiddenAppsScreen(onBack = ::popRoute)
                        }

                        RubyRoute.Gestures -> NavEntry(route) {
                            GesturesScreen(
                                onBack = ::popRoute,
                                refreshSignal = refreshSystemSignal,
                            )
                        }

                        RubyRoute.SearchSettings -> NavEntry(route) {
                            SearchSettingsScreen(
                                onBack = ::popRoute,
                                refreshSignal = refreshSystemSignal,
                            )
                        }

                        RubyRoute.Privacy -> NavEntry(route) {
                            PrivacyScreen(onBack = ::popRoute)
                        }

                        RubyRoute.Updates -> NavEntry(route) {
                            UpdatesScreen(onBack = ::popRoute)
                        }

                        RubyRoute.Backup -> NavEntry(route) {
                            BackupScreen(onBack = ::popRoute)
                        }
                    }
                },
            )
            }
        }
    }
}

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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.designsystem.icon.AppIconLoader
import com.shurai.ruby.core.designsystem.icon.LocalAppIconLoader
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.feature.drawer.ui.DrawerOverlay
import com.shurai.ruby.feature.drawer.ui.rememberDrawerController
import com.shurai.ruby.feature.home.ui.HomeScreen
import com.shurai.ruby.feature.home.ui.rememberHomeDragController
import com.shurai.ruby.feature.search.ui.SearchOverlay
import com.shurai.ruby.feature.settings.ui.BackupScreen
import com.shurai.ruby.feature.settings.ui.GesturesScreen
import com.shurai.ruby.feature.settings.ui.GridSettingsScreen
import com.shurai.ruby.feature.settings.ui.HiddenAppsScreen
import com.shurai.ruby.feature.settings.ui.SearchSettingsScreen
import com.shurai.ruby.feature.settings.ui.SettingsScreen
import com.shurai.ruby.feature.settings.ui.UpdatesScreen
import com.shurai.ruby.feature.settings.ui.WallpaperStyleScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import kotlin.math.roundToInt

sealed interface RubyRoute {
    data object Home : RubyRoute
    data object Settings : RubyRoute
    data object WallpaperStyle : RubyRoute
    data object GridSettings : RubyRoute
    data object HiddenApps : RubyRoute
    data object Gestures : RubyRoute
    data object SearchSettings : RubyRoute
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
    val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = Settings())

    RubyTheme(
        themeMode = settings.themeMode,
        scheme = settings.colorScheme,
        font = settings.font,
        animationSpeed = settings.animationSpeed,
        hapticsLevel = settings.haptics,
        uiCornerPercent = settings.uiCornerPercent,
    ) {
        val isDark = RubyTheme.isDark
        val motion = RubyTheme.motion
        LaunchedEffect(isDark) {
            onDarkThemeChanged(isDark)
        }

        CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
            val backStack = remember { mutableStateListOf<RubyRoute>(RubyRoute.Home) }
            var drawerOpen by remember { mutableStateOf(false) }
            val drawerController = rememberDrawerController()
            val homeDragController = rememberHomeDragController()
            val wallpaperParallax = remember { mutableFloatStateOf(0.5f) }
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
                                // SYSTEM draws nothing, so the transparent window shows the system wallpaper.
                                // RUBY crystal gets subtle internal horizontal parallax on page scroll (draw phase only).
                                // SYSTEM hiçbir şey çizmez; şeffaf pencere sistem duvar kâğıdını gösterir.
                                // RUBY kristali sayfa kaydırmasıyla hafif yatay paralaks alır (yalnız çizim aşaması).
                                when (settings.wallpaperKind) {
                                    WallpaperKind.RUBY -> RubyWallpaper(
                                        dark = isDark,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                val p = wallpaperParallax.floatValue
                                                if (p != 0.5f) {
                                                    val shiftRange = size.width * 0.04f
                                                    scaleX = 1.08f
                                                    scaleY = 1.04f
                                                    translationX = (0.5f - p) * shiftRange * 2f
                                                }
                                            },
                                    )
                                    WallpaperKind.PHOTO -> PhotoWallpaper(
                                        version = settings.wallpaperPhotoVersion,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    WallpaperKind.SYSTEM -> Unit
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
                                    onOpenEffects = { pushRoute(RubyRoute.Settings) },
                                    onRequestDefaultHome = onRequestDefaultHome,
                                    homeResetSignal = homeResetSignal,
                                    refreshSystemSignal = refreshSystemSignal,
                                    onWallpaper = true,
                                    openWidgetPickerSignal = openWidgetPickerSignal,
                                    dragController = homeDragController,
                                    onPagerScrollProgress = { wallpaperParallax.floatValue = it },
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
                                onOpenGrid = { pushRoute(RubyRoute.GridSettings) },
                                onOpenWidgets = {
                                    popToHome()
                                    openWidgetPickerSignal++
                                },
                                onOpenHiddenApps = { pushRoute(RubyRoute.HiddenApps) },
                                onOpenGestures = { pushRoute(RubyRoute.Gestures) },
                                onOpenSearch = { pushRoute(RubyRoute.SearchSettings) },
                                onOpenUpdates = { pushRoute(RubyRoute.Updates) },
                                onOpenBackup = { pushRoute(RubyRoute.Backup) },
                                onRequestDefaultHome = onRequestDefaultHome,
                                refreshDefaultHomeSignal = refreshSystemSignal,
                            )
                        }

                        RubyRoute.WallpaperStyle -> NavEntry(route) {
                            WallpaperStyleScreen(
                                onBack = ::popRoute,
                                refreshSignal = refreshSystemSignal,
                            )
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

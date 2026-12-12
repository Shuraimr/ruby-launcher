// Root Compose tree: applies RubyTheme, provides AppIconLoader, runs Navigation 3 and layers Home/Drawer/Search.
// Why wired here: feature modules stay decoupled and never import each other.
// Kök Compose ağacı: RubyTheme'i uygular, AppIconLoader'ı verir, Navigation 3'ü çalıştırır ve Ana ekran/Çekmece/Arama'yı katmanlar.
// Neden burada birleştirilir: özellik modülleri ayrık kalır ve birbirini import etmez.
package com.shurai.ruby

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.ui.NavDisplay
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.designsystem.icon.AppIconLoader
import com.shurai.ruby.core.designsystem.icon.LocalAppIconLoader
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.model.Settings
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.feature.drawer.ui.DrawerOverlay
import com.shurai.ruby.feature.drawer.ui.rememberDrawerController
import com.shurai.ruby.feature.home.ui.HomeScreen
import com.shurai.ruby.feature.search.ui.SearchOverlay
import com.shurai.ruby.feature.settings.ui.HiddenAppsScreen
import com.shurai.ruby.feature.settings.ui.SearchSourcesScreen
import com.shurai.ruby.feature.settings.ui.SettingsScreen
import com.shurai.ruby.feature.settings.ui.WallpaperStyleScreen
import com.shurai.ruby.feature.settings.ui.WebSearchEngineScreen
import org.koin.compose.koinInject

sealed interface RubyRoute {
    data object Home : RubyRoute
    data object Settings : RubyRoute
    data object WallpaperStyle : RubyRoute
    data object HiddenApps : RubyRoute
    data object SearchSources : RubyRoute
    data object WebSearchEngine : RubyRoute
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
    ) {
        val isDark = RubyTheme.isDark
        LaunchedEffect(isDark) {
            onDarkThemeChanged(isDark)
        }

        CompositionLocalProvider(LocalAppIconLoader provides iconLoader) {
            val backStack = remember { mutableStateListOf<RubyRoute>(RubyRoute.Home) }
            var drawerOpen by remember { mutableStateOf(false) }
            val drawerController = rememberDrawerController()
            val gestureScope = rememberCoroutineScope()
            var searchOpen by remember { mutableStateOf(false) }

            // Pressing the Home button resets Settings, Search, Drawer and any home menus/folders.
            // Ana ekran tuşuna basmak Ayarlar, Arama, Çekmece ve ana ekran menü/klasörlerini kapatır.
            LaunchedEffect(homeResetSignal) {
                if (homeResetSignal > 0) {
                    searchOpen = false
                    drawerOpen = false
                    while (backStack.size > 1) {
                        backStack.removeAt(backStack.lastIndex)
                    }
                }
            }

            NavDisplay(
                backStack = backStack,
                onBack = {
                    if (backStack.size > 1) {
                        backStack.removeAt(backStack.lastIndex)
                    }
                },
                entryProvider = { route ->
                    when (route) {
                        RubyRoute.Home -> NavEntry(route) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                // SYSTEM draws nothing, so the transparent window shows the system wallpaper.
                                // SYSTEM hiçbir şey çizmez; şeffaf pencere sistem duvar kâğıdını gösterir.
                                when (settings.wallpaperKind) {
                                    WallpaperKind.RUBY -> RubyWallpaper(dark = isDark, modifier = Modifier.fillMaxSize())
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
                                    onOpenSearch = { searchOpen = true },
                                    onOpenSettings = {
                                        if (backStack.lastOrNull() != RubyRoute.Settings) {
                                            backStack.add(RubyRoute.Settings)
                                        }
                                    },
                                    onOpenWallpaperStyle = {
                                        if (backStack.lastOrNull() != RubyRoute.WallpaperStyle) {
                                            backStack.add(RubyRoute.WallpaperStyle)
                                        }
                                    },
                                    onRequestDefaultHome = onRequestDefaultHome,
                                    homeResetSignal = homeResetSignal,
                                    refreshSystemSignal = refreshSystemSignal,
                                    onWallpaper = true,
                                )

                                DrawerOverlay(
                                    isOpen = drawerOpen,
                                    controller = drawerController,
                                    onDismiss = { drawerOpen = false },
                                    onOpenSearch = { searchOpen = true },
                                    onOpenSettings = {
                                        drawerOpen = false
                                        if (backStack.lastOrNull() != RubyRoute.Settings) {
                                            backStack.add(RubyRoute.Settings)
                                        }
                                    },
                                )

                                SearchOverlay(
                                    isOpen = searchOpen,
                                    onDismiss = { searchOpen = false },
                                )
                            }
                        }

                        RubyRoute.Settings -> NavEntry(route) {
                            SettingsScreen(
                                onBack = {
                                    if (backStack.size > 1) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                },
                                onOpenWallpaperStyle = {
                                    if (backStack.lastOrNull() != RubyRoute.WallpaperStyle) {
                                        backStack.add(RubyRoute.WallpaperStyle)
                                    }
                                },
                                onOpenHiddenApps = {
                                    if (backStack.lastOrNull() != RubyRoute.HiddenApps) {
                                        backStack.add(RubyRoute.HiddenApps)
                                    }
                                },
                                onOpenSearchSources = {
                                    if (backStack.lastOrNull() != RubyRoute.SearchSources) {
                                        backStack.add(RubyRoute.SearchSources)
                                    }
                                },
                                onOpenWebSearchEngine = {
                                    if (backStack.lastOrNull() != RubyRoute.WebSearchEngine) {
                                        backStack.add(RubyRoute.WebSearchEngine)
                                    }
                                },
                                onRequestDefaultHome = onRequestDefaultHome,
                                refreshDefaultHomeSignal = refreshSystemSignal,
                            )
                        }

                        RubyRoute.WallpaperStyle -> NavEntry(route) {
                            WallpaperStyleScreen(
                                onBack = {
                                    if (backStack.size > 1) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                },
                                refreshSignal = refreshSystemSignal,
                            )
                        }

                        RubyRoute.HiddenApps -> NavEntry(route) {
                            HiddenAppsScreen(
                                onBack = {
                                    if (backStack.size > 1) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                },
                            )
                        }

                        RubyRoute.SearchSources -> NavEntry(route) {
                            SearchSourcesScreen(
                                onBack = {
                                    if (backStack.size > 1) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                },
                            )
                        }

                        RubyRoute.WebSearchEngine -> NavEntry(route) {
                            WebSearchEngineScreen(
                                onBack = {
                                    if (backStack.size > 1) {
                                        backStack.removeAt(backStack.lastIndex)
                                    }
                                },
                            )
                        }
                    }
                },
            )
        }
    }
}

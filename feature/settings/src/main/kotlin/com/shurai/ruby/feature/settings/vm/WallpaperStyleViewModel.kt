// WallpaperStyleViewModel: drives the Wallpaper & style screen, live dock preview,
// wallpaper color matching (OKLab + k-means on Dispatchers.Default), palettes and fine adjustments.
//
// WallpaperStyleViewModel: Duvar kâğıdı ve stil ekranını, canlı dock önizlemesini, duvar kâğıdından
// renk eşlemeyi (Dispatchers.Default üzerinde OKLab + k-means), paletleri ve ince ayarları yönetir.
package com.shurai.ruby.feature.settings.vm

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.HomeRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.designsystem.theme.WallpaperColorMatcher
import com.shurai.ruby.core.designsystem.theme.WallpaperMatchResult
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.platform.WallpaperSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class WallpaperStyleUiState(
    val settings: Settings = Settings(),
    val previewDockKeys: List<AppKey> = emptyList(),
    val systemWallpaperColors: SystemWallpaperColors = SystemWallpaperColors(),
    /** Latest wallpaper match result (for "Closest: <name>" and 4 color dots). / Son duvar kâğıdı eşleşme sonucu. */
    val matchedPalette: ThemePalette? = null,
    val matchedColorScheme: ColorSchemeId? = null,
    val matchedCatppuccinFlavor: CatppuccinFlavor? = null,
    val extractedColors: List<Int> = emptyList(),
    /** The last photo import failed (unreadable file). / Son fotoğraf kopyalama başarısız (okunamayan dosya). */
    val photoFailed: Boolean = false,
    val applyingPhoto: Boolean = false,
)

sealed interface WallpaperStyleEvent {
    data class SetWallpaperKind(val kind: WallpaperKind) : WallpaperStyleEvent
    data class SetColorScheme(val id: ColorSchemeId) : WallpaperStyleEvent
    data class SetThemePalette(val palette: ThemePalette) : WallpaperStyleEvent
    data class SetCatppuccinFlavor(val flavor: CatppuccinFlavor) : WallpaperStyleEvent
    data class SetAutoPaletteFromWallpaper(val enabled: Boolean) : WallpaperStyleEvent
    data class SetSyncSystemWallpaper(val enabled: Boolean) : WallpaperStyleEvent
    data class SaveWallpaperAdjustments(val adjustments: WallpaperAdjustments) : WallpaperStyleEvent
    data class SetThemeMode(val mode: ThemeMode) : WallpaperStyleEvent
    data class SetIconStyle(val style: IconStyle) : WallpaperStyleEvent
    data class SetIconCorner(val percent: Int) : WallpaperStyleEvent
    data class SetUiCorner(val percent: Int) : WallpaperStyleEvent
    data class SetFont(val font: FontChoice) : WallpaperStyleEvent
    data class SetIconShape(val shape: IconShape) : WallpaperStyleEvent
    data class SetIconSize(val size: IconSize) : WallpaperStyleEvent
    data class SetIconLabels(val labels: IconLabels) : WallpaperStyleEvent
    data class ApplyPickedPhoto(val uri: Uri) : WallpaperStyleEvent
    data object RefreshSystemState : WallpaperStyleEvent
}

private data class MatchPreview(
    val palette: ThemePalette? = null,
    val colorScheme: ColorSchemeId? = null,
    val catppuccinFlavor: CatppuccinFlavor? = null,
    val extractedColors: List<Int> = emptyList(),
)

class WallpaperStyleViewModel(
    private val settingsRepository: SettingsRepository,
    homeRepository: HomeRepository,
    appsRepository: AppsRepository,
    private val wallpaperSource: WallpaperSource,
) : ViewModel() {

    private val photoFailed = MutableStateFlow(false)
    private val applyingPhoto = MutableStateFlow(false)
    private val matchPreview = MutableStateFlow(MatchPreview())

    private val previewDockKeys: Flow<List<AppKey>> = combine(
        homeRepository.layout,
        appsRepository.allApps,
    ) { layout, allApps ->
        val installed = allApps.mapTo(HashSet()) { it.key }
        val dockKeys = layout.dock
            .sortedBy { it.cell.x }
            .mapNotNull { placed -> (placed.item as? HomeItem.App)?.key }
            .filter { it in installed }
            .take(PREVIEW_DOCK_COUNT)
        // Fall back to the first 4 installed apps if the dock is empty so the live preview stays populated.
        // Dock boşsa canlı önizlemenin boş kalmaması için ilk 4 kurulu uygulamayı göster.
        dockKeys.ifEmpty { allApps.take(PREVIEW_DOCK_COUNT).map { it.key } }
    }

    private val photoStatus: Flow<Pair<Boolean, Boolean>> = combine(
        photoFailed,
        applyingPhoto,
    ) { failed, busy -> failed to busy }

    val uiState: StateFlow<WallpaperStyleUiState> = combine(
        settingsRepository.settings,
        previewDockKeys,
        wallpaperSource.colors,
        matchPreview,
        photoStatus,
    ) { settings, dockKeys, wallpaperColors, preview, (failed, busy) ->
        WallpaperStyleUiState(
            settings = settings,
            previewDockKeys = dockKeys,
            systemWallpaperColors = wallpaperColors,
            matchedPalette = preview.palette,
            matchedColorScheme = preview.colorScheme,
            matchedCatppuccinFlavor = preview.catppuccinFlavor,
            extractedColors = preview.extractedColors.ifEmpty { settings.extractedWallpaperColors },
            photoFailed = failed,
            applyingPhoto = busy,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WallpaperStyleUiState(),
    )

    init {
        refreshSystemState()
    }

    fun onEvent(event: WallpaperStyleEvent) {
        when (event) {
            is WallpaperStyleEvent.SetWallpaperKind -> viewModelScope.launch {
                settingsRepository.setWallpaperKind(event.kind)
                analyzeCurrentWallpaper(applyIfAutoEnabled = true, overrideKind = event.kind)
            }

            is WallpaperStyleEvent.SetColorScheme -> viewModelScope.launch {
                settingsRepository.setColorScheme(event.id)
            }

            is WallpaperStyleEvent.SetThemePalette -> viewModelScope.launch {
                settingsRepository.setThemePalette(event.palette)
            }

            is WallpaperStyleEvent.SetCatppuccinFlavor -> viewModelScope.launch {
                settingsRepository.setCatppuccinFlavor(event.flavor)
            }

            is WallpaperStyleEvent.SetAutoPaletteFromWallpaper -> viewModelScope.launch {
                settingsRepository.setAutoPaletteFromWallpaper(event.enabled)
                if (event.enabled) {
                    analyzeCurrentWallpaper(applyIfAutoEnabled = true)
                }
            }

            is WallpaperStyleEvent.SetSyncSystemWallpaper -> viewModelScope.launch {
                settingsRepository.setSyncSystemWallpaper(event.enabled)
            }

            is WallpaperStyleEvent.SaveWallpaperAdjustments -> viewModelScope.launch {
                settingsRepository.setWallpaperAdjustments(event.adjustments)
            }

            is WallpaperStyleEvent.SetThemeMode -> viewModelScope.launch {
                settingsRepository.setThemeMode(event.mode)
            }

            is WallpaperStyleEvent.SetFont -> viewModelScope.launch {
                settingsRepository.setFont(event.font)
            }

            is WallpaperStyleEvent.SetIconStyle -> viewModelScope.launch {
                settingsRepository.setIconStyle(event.style)
            }

            is WallpaperStyleEvent.SetIconCorner -> viewModelScope.launch {
                // H2: touching the icon corner slider always switches shape to ROUNDED and applies value.
                // H2: simge köşesi kaydırıcısına dokununca şekil her zaman ROUNDED'a geçer ve değer uygulanır.
                settingsRepository.setIconCornerAndRoundShape(event.percent)
            }

            is WallpaperStyleEvent.SetUiCorner -> viewModelScope.launch {
                settingsRepository.setUiCornerPercent(event.percent)
            }

            is WallpaperStyleEvent.SetIconShape -> viewModelScope.launch {
                settingsRepository.setIconShape(event.shape)
            }

            is WallpaperStyleEvent.SetIconSize -> viewModelScope.launch {
                settingsRepository.setIconSize(event.size)
            }

            is WallpaperStyleEvent.SetIconLabels -> viewModelScope.launch {
                settingsRepository.setIconLabels(event.labels)
            }

            is WallpaperStyleEvent.ApplyPickedPhoto -> importPhoto(event.uri)

            WallpaperStyleEvent.RefreshSystemState -> refreshSystemState()
        }
    }

    private fun importPhoto(uri: Uri) {
        if (applyingPhoto.value) return
        viewModelScope.launch {
            applyingPhoto.value = true
            photoFailed.value = false
            try {
                if (wallpaperSource.importPhoto(uri)) {
                    settingsRepository.setPhotoWallpaper(System.currentTimeMillis())
                    analyzeCurrentWallpaper(applyIfAutoEnabled = true, overrideKind = WallpaperKind.PHOTO)
                } else {
                    photoFailed.value = true
                }
            } finally {
                applyingPhoto.value = false
            }
        }
    }

    private fun refreshSystemState() {
        viewModelScope.launch {
            wallpaperSource.refreshColors()
            analyzeCurrentWallpaper(applyIfAutoEnabled = true)
        }
    }

    /**
     * Runs OKLab + k-means color matching on [Dispatchers.Default] for the current wallpaper.
     * Always updates the preview swatch row; writes the matched palette/scheme to Settings when
     * auto-palette is enabled. Never changes [ThemeMode].
     *
     * Mevcut duvar kâğıdı için [Dispatchers.Default] üzerinde OKLab + k-means renk eşlemesi yapar.
     * Önizleme noktalarını her zaman günceller; otomatik tema açıksa eşleşen paleti/şemayı
     * Settings'e yazar. [ThemeMode]'u asla değiştirmez.
     */
    private suspend fun analyzeCurrentWallpaper(
        applyIfAutoEnabled: Boolean,
        overrideKind: WallpaperKind? = null,
    ) {
        val current = settingsRepository.settings.first()
        val kind = overrideKind ?: current.wallpaperKind
        val preferDark = current.themeMode != ThemeMode.LIGHT
        val systemColors = wallpaperSource.colors.value

        val result: WallpaperMatchResult = extractAndMatch(kind, systemColors, preferDark)
        matchPreview.value = MatchPreview(
            palette = result.palette,
            colorScheme = result.colorScheme,
            catppuccinFlavor = result.catppuccinFlavor,
            extractedColors = result.dominantColorsArgb,
        )

        if (applyIfAutoEnabled && current.autoPaletteFromWallpaper) {
            settingsRepository.applyAutoMatchedPalette(
                palette = result.palette,
                colorScheme = result.colorScheme,
                catppuccinFlavor = result.catppuccinFlavor,
                extractedColors = result.dominantColorsArgb,
            )
        } else if (result.dominantColorsArgb != current.extractedWallpaperColors) {
            settingsRepository.setExtractedWallpaperColors(result.dominantColorsArgb)
        }
    }

    private suspend fun extractAndMatch(
        kind: WallpaperKind,
        systemColors: SystemWallpaperColors,
        preferDark: Boolean,
    ): WallpaperMatchResult {
        val pixels: IntArray = when (kind) {
            WallpaperKind.PHOTO -> wallpaperSource.readPhotoSamplePixels(WallpaperColorMatcher.SAMPLE_SIZE)
                ?: WallpaperColorMatcher.pixelsForRubyCrystal(preferDark)

            WallpaperKind.SYSTEM -> WallpaperColorMatcher.pixelsFromSwatches(
                listOfNotNull(systemColors.primary, systemColors.secondary, systemColors.tertiary),
            )

            WallpaperKind.RUBY -> WallpaperColorMatcher.pixelsForRubyCrystal(preferDark)
        }
        return withContext(Dispatchers.Default) {
            WallpaperColorMatcher.matchPixels(pixels)
        }
    }

    private companion object {
        const val PREVIEW_DOCK_COUNT = 4
    }
}

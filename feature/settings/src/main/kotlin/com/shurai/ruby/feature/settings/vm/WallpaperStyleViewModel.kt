// WallpaperStyleViewModel: drives the Wallpaper & style screen, live dock preview and the in-app photo wallpaper.
// WallpaperStyleViewModel: Duvar kâğıdı ve stil ekranını, canlı dock önizlemesini ve uygulama içi fotoğraf duvar kâğıdını yönetir.
package com.shurai.ruby.feature.settings.vm

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.HomeRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.platform.WallpaperSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class WallpaperStyleUiState(
    val settings: Settings = Settings(),
    val previewDockKeys: List<AppKey> = emptyList(),
    val systemWallpaperColors: SystemWallpaperColors = SystemWallpaperColors(),
    /** The last photo import failed (unreadable file). / Son fotoğraf kopyalama başarısız (okunamayan dosya). */
    val photoFailed: Boolean = false,
    val applyingPhoto: Boolean = false,
)

sealed interface WallpaperStyleEvent {
    data class SetWallpaperKind(val kind: WallpaperKind) : WallpaperStyleEvent
    data class SetColorScheme(val id: ColorSchemeId) : WallpaperStyleEvent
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

class WallpaperStyleViewModel(
    private val settingsRepository: SettingsRepository,
    homeRepository: HomeRepository,
    appsRepository: AppsRepository,
    private val wallpaperSource: WallpaperSource,
) : ViewModel() {

    private val photoFailed = MutableStateFlow(false)
    private val applyingPhoto = MutableStateFlow(false)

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

    val uiState: StateFlow<WallpaperStyleUiState> = combine(
        settingsRepository.settings,
        previewDockKeys,
        wallpaperSource.colors,
        photoFailed,
        applyingPhoto,
    ) { settings, dockKeys, wallpaperColors, failed, busy ->
        WallpaperStyleUiState(
            settings = settings,
            previewDockKeys = dockKeys,
            systemWallpaperColors = wallpaperColors,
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
            }

            is WallpaperStyleEvent.SetColorScheme -> viewModelScope.launch {
                settingsRepository.setColorScheme(event.id)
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
                settingsRepository.setIconCornerPercent(event.percent)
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
                } else {
                    photoFailed.value = true
                }
            } finally {
                applyingPhoto.value = false
            }
        }
    }

    private fun refreshSystemState() {
        viewModelScope.launch { wallpaperSource.refreshColors() }
    }

    private companion object {
        const val PREVIEW_DOCK_COUNT = 4
    }
}

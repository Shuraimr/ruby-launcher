// SettingsViewModel: exposes launcher preferences, installed apps, wallpaper colors, default-home status and updater state.
// SettingsViewModel: başlatıcı tercihlerini, uygulamaları, duvar kâğıdı renklerini, varsayılan ana ekranı ve güncelleyiciyi sunar.
package com.shurai.ruby.feature.settings.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.platform.WallpaperSource
import com.shurai.ruby.core.update.UpdateRepository
import com.shurai.ruby.core.update.UpdateUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class SettingsUiState(
    val settings: Settings = Settings(),
    val allApps: List<AppEntry> = emptyList(),
    val systemWallpaperColors: SystemWallpaperColors = SystemWallpaperColors(),
    val isDefaultHome: Boolean = true,
    val versionName: String = "",
    val updateState: UpdateUiModel = UpdateUiModel.Idle,
    val includePrerelease: Boolean = true,
) {
    /** Count of currently installed apps marked hidden. / Gizli işaretli kurulu uygulama sayısı. */
    val hiddenInstalledCount: Int
        get() = if (settings.hiddenApps.isEmpty()) 0 else allApps.count { it.key.id in settings.hiddenApps }
}

sealed interface SettingsEvent {
    data class SetGridColumns(val columns: Int) : SettingsEvent
    data class SetGlanceEnabled(val enabled: Boolean) : SettingsEvent
    data class SetAppHidden(val appId: String, val hidden: Boolean) : SettingsEvent
    data class SetSearchProviderEnabled(val providerId: String, val enabled: Boolean) : SettingsEvent
    data class SetWebSearchEngine(val engine: WebSearchEngine) : SettingsEvent
    data object RefreshDefaultHome : SettingsEvent
    data object AutoCheckUpdates : SettingsEvent
    data object CheckForUpdates : SettingsEvent
    data object DownloadUpdate : SettingsEvent
    data object CancelUpdateDownload : SettingsEvent
    data object InstallUpdate : SettingsEvent
    data class SetIncludePrerelease(val enabled: Boolean) : SettingsEvent
}

private data class SystemAndUpdateState(
    val isDefaultHome: Boolean,
    val versionName: String,
    val updateState: UpdateUiModel,
    val includePrerelease: Boolean,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    appsRepository: AppsRepository,
    private val wallpaperSource: WallpaperSource,
    private val systemActions: SystemActions,
    private val updateRepository: UpdateRepository,
) : ViewModel() {

    private val isDefaultHome = MutableStateFlow(true)
    private val versionName = MutableStateFlow("")

    private val systemAndUpdate = combine(
        isDefaultHome,
        versionName,
        updateRepository.state,
        updateRepository.includePrerelease,
    ) { defaultHome, version, updateState, includePrerelease ->
        SystemAndUpdateState(defaultHome, version, updateState, includePrerelease)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        appsRepository.allApps,
        wallpaperSource.colors,
        systemAndUpdate,
    ) { settings, apps, wallpaperColors, sys ->
        SettingsUiState(
            settings = settings,
            allApps = apps,
            systemWallpaperColors = wallpaperColors,
            isDefaultHome = sys.isDefaultHome,
            versionName = sys.versionName,
            updateState = sys.updateState,
            includePrerelease = sys.includePrerelease,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        refreshSystemInfo()
    }

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetGridColumns -> viewModelScope.launch {
                settingsRepository.setGridColumns(event.columns)
            }

            is SettingsEvent.SetGlanceEnabled -> viewModelScope.launch {
                settingsRepository.setGlanceEnabled(event.enabled)
            }

            is SettingsEvent.SetAppHidden -> viewModelScope.launch {
                settingsRepository.setAppHidden(event.appId, event.hidden)
            }

            is SettingsEvent.SetSearchProviderEnabled -> viewModelScope.launch {
                settingsRepository.setSearchProviderEnabled(event.providerId, event.enabled)
            }

            is SettingsEvent.SetWebSearchEngine -> viewModelScope.launch {
                settingsRepository.setWebSearchEngine(event.engine)
            }

            SettingsEvent.RefreshDefaultHome -> viewModelScope.launch {
                isDefaultHome.value = systemActions.isDefaultHome()
                wallpaperSource.refreshColors()
            }

            SettingsEvent.AutoCheckUpdates -> updateRepository.check(force = false)

            SettingsEvent.CheckForUpdates -> updateRepository.check(force = true)

            SettingsEvent.DownloadUpdate -> updateRepository.download()

            SettingsEvent.CancelUpdateDownload -> updateRepository.cancel()

            SettingsEvent.InstallUpdate -> updateRepository.install()

            is SettingsEvent.SetIncludePrerelease -> viewModelScope.launch {
                updateRepository.setIncludePrerelease(event.enabled)
            }
        }
    }

    private fun refreshSystemInfo() {
        viewModelScope.launch {
            isDefaultHome.value = systemActions.isDefaultHome()
            versionName.value = systemActions.versionName()
        }
    }
}

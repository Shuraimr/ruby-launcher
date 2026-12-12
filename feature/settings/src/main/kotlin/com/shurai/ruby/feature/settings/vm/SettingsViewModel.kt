// SettingsViewModel: exposes launcher preferences, default-home status, app version and updater state.
// SettingsViewModel: başlatıcı tercihlerini, varsayılan ana ekran durumunu, sürümü ve güncelleyici durumunu sunar.
package com.shurai.ruby.feature.settings.vm

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.platform.SystemActions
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
    val isDefaultHome: Boolean = true,
    val versionName: String = "",
    val updateState: UpdateUiModel = UpdateUiModel.Idle,
    val includePrerelease: Boolean = true,
)

sealed interface SettingsEvent {
    data class SetThemeMode(val mode: ThemeMode) : SettingsEvent
    data class SetColorScheme(val id: ColorSchemeId) : SettingsEvent
    data class SetThemedIcons(val enabled: Boolean) : SettingsEvent
    data class SetRubyWallpaper(val enabled: Boolean) : SettingsEvent
    data class SetGridColumns(val columns: Int) : SettingsEvent
    data object RefreshDefaultHome : SettingsEvent
    data object AutoCheckUpdates : SettingsEvent
    data object CheckForUpdates : SettingsEvent
    data object DownloadUpdate : SettingsEvent
    data object CancelUpdateDownload : SettingsEvent
    data object InstallUpdate : SettingsEvent
    data class SetIncludePrerelease(val enabled: Boolean) : SettingsEvent
}

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val systemActions: SystemActions,
    private val updateRepository: UpdateRepository,
) : ViewModel() {

    private val isDefaultHome = MutableStateFlow(true)
    private val versionName = MutableStateFlow("")

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        isDefaultHome,
        versionName,
        updateRepository.state,
        updateRepository.includePrerelease,
    ) { settings, defaultHome, version, updateState, includePrerelease ->
        SettingsUiState(
            settings = settings,
            isDefaultHome = defaultHome,
            versionName = version,
            updateState = updateState,
            includePrerelease = includePrerelease,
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
            is SettingsEvent.SetThemeMode -> viewModelScope.launch {
                settingsRepository.setThemeMode(event.mode)
            }

            is SettingsEvent.SetColorScheme -> viewModelScope.launch {
                settingsRepository.setColorScheme(event.id)
            }

            is SettingsEvent.SetThemedIcons -> viewModelScope.launch {
                settingsRepository.setThemedIcons(event.enabled)
            }

            is SettingsEvent.SetRubyWallpaper -> viewModelScope.launch {
                settingsRepository.setRubyWallpaper(event.enabled)
            }

            is SettingsEvent.SetGridColumns -> viewModelScope.launch {
                settingsRepository.setGridColumns(event.columns)
            }

            SettingsEvent.RefreshDefaultHome -> viewModelScope.launch {
                isDefaultHome.value = systemActions.isDefaultHome()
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

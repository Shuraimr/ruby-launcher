// SettingsViewModel: exposes launcher preferences, installed apps, placed widgets, wallpaper colors,
// system permission states (default home, notification listener, accessibility lock), updater & backup state.
// SettingsViewModel: başlatıcı tercihlerini, kurulu uygulamaları, yerleştirilmiş widget'ları, duvar kâğıdı
// renklerini, sistem izin durumlarını (varsayılan ana ekran, bildirim dinleyici, erişilebilirlik), güncelleyici ve yedek durumunu sunar.
package com.shurai.ruby.feature.settings.vm

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shurai.ruby.core.data.AppsRepository
import com.shurai.ruby.core.data.BackupExportResult
import com.shurai.ruby.core.data.BackupInspectResult
import com.shurai.ruby.core.data.BackupRepository
import com.shurai.ruby.core.data.BackupRestoreResult
import com.shurai.ruby.core.data.HomeRepository
import com.shurai.ruby.core.data.ParsedBackup
import com.shurai.ruby.core.data.RecentSearchesRepository
import com.shurai.ruby.core.data.SettingsRepository
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.DrawerSort
import com.shurai.ruby.core.model.HapticsLevel
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.platform.FilePermissionState
import com.shurai.ruby.core.platform.LockServiceComponent
import com.shurai.ruby.core.platform.SystemActions
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.platform.WallpaperSource
import com.shurai.ruby.core.platform.widget.NotificationListenerComponent
import com.shurai.ruby.core.update.UpdateRepository
import com.shurai.ruby.core.update.UpdateUiModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
data class PendingRestoreSummary(
    val appsCount: Int,
    val widgetsCount: Int,
    val skippedAppsCount: Int,
)

sealed interface BackupStatus {
    data object Idle : BackupStatus
    data object Exported : BackupStatus
    data class Restored(val skippedAppsCount: Int) : BackupStatus
    data object InvalidFile : BackupStatus
    data class UnsupportedVersion(val version: Int) : BackupStatus
    data object IoError : BackupStatus
}

@Immutable
data class BackupUiState(
    val busy: Boolean = false,
    val status: BackupStatus = BackupStatus.Idle,
    val pendingRestore: PendingRestoreSummary? = null,
)

@Immutable
data class SettingsUiState(
    val settings: Settings = Settings(),
    val allApps: List<AppEntry> = emptyList(),
    val placedWidgets: List<WidgetKind> = emptyList(),
    val systemWallpaperColors: SystemWallpaperColors = SystemWallpaperColors(),
    val isDefaultHome: Boolean = true,
    val notificationListenerGranted: Boolean = false,
    val lockServiceEnabled: Boolean = false,
    val filePermission: FilePermissionState = FilePermissionState(),
    val recentSearchCount: Int = 0,
    val versionName: String = "",
    val updateState: UpdateUiModel = UpdateUiModel.Idle,
    val includePrerelease: Boolean = true,
    val backup: BackupUiState = BackupUiState(),
) {
    /** Count of currently installed apps marked hidden. / Gizli işaretli kurulu uygulama sayısı. */
    val hiddenInstalledCount: Int
        get() = if (settings.hiddenApps.isEmpty()) 0 else allApps.count { it.key.id in settings.hiddenApps }
}

sealed interface SettingsEvent {
    data class SetGridColumns(val columns: Int) : SettingsEvent
    data class SetGridRows(val rows: Int) : SettingsEvent
    data class SetGlanceEnabled(val enabled: Boolean) : SettingsEvent
    data class SetLayoutLocked(val locked: Boolean) : SettingsEvent
    data object ResetHomeLayout : SettingsEvent
    data class SetDrawerSort(val sort: DrawerSort) : SettingsEvent
    data class SetDrawerFrequent(val enabled: Boolean) : SettingsEvent
    data class SetAppHidden(val appId: String, val hidden: Boolean) : SettingsEvent
    data class SetSwipeUp(val action: SwipeUpAction) : SettingsEvent
    data class SetSwipeDown(val action: SwipeDownAction) : SettingsEvent
    data class SetDoubleTap(val action: DoubleTapAction) : SettingsEvent
    data class SetSearchProviderEnabled(val providerId: String, val enabled: Boolean) : SettingsEvent
    data class SetSearchProviderOrder(val order: List<String>) : SettingsEvent
    data class SetWebSearchEngine(val engine: WebSearchEngine) : SettingsEvent
    data class SetSearchWebSuggestions(val enabled: Boolean) : SettingsEvent
    data object ConfirmSearchSuggestionsNotice : SettingsEvent
    data class SetNetworkWeatherEnabled(val enabled: Boolean) : SettingsEvent
    data object ConfirmWeatherNotice : SettingsEvent
    data class SetNetworkUpdatesEnabled(val enabled: Boolean) : SettingsEvent
    data class SetSearchShowRecentFiles(val enabled: Boolean) : SettingsEvent
    data class SetSearchAutoKeyboard(val enabled: Boolean) : SettingsEvent
    data class SetSearchEnterOpensTop(val enabled: Boolean) : SettingsEvent
    data class SetSearchLiveMotion(val enabled: Boolean) : SettingsEvent
    data class SetSearchSaveHistory(val enabled: Boolean) : SettingsEvent
    data object ClearSearchHistory : SettingsEvent
    data object OpenAllFilesAccessSettings : SettingsEvent
    data object RefreshFilePermissions : SettingsEvent
    data class SetNotificationDots(val enabled: Boolean) : SettingsEvent
    data class SetAnimationSpeed(val speed: AnimationSpeed) : SettingsEvent
    data class SetHaptics(val level: HapticsLevel) : SettingsEvent
    data object OpenNotificationListenerSettings : SettingsEvent
    data object OpenAccessibilitySettings : SettingsEvent
    data class OpenUrl(val url: String) : SettingsEvent
    data object RefreshDefaultHome : SettingsEvent
    data object AutoCheckUpdates : SettingsEvent
    data object CheckForUpdates : SettingsEvent
    data object DownloadUpdate : SettingsEvent
    data object CancelUpdateDownload : SettingsEvent
    data object InstallUpdate : SettingsEvent
    data class SetIncludePrerelease(val enabled: Boolean) : SettingsEvent
    data class ExportBackup(val uri: Uri) : SettingsEvent
    data class InspectBackup(val uri: Uri) : SettingsEvent
    data object ConfirmRestoreBackup : SettingsEvent
    data object CancelRestoreBackup : SettingsEvent
}

private data class SystemFlags(
    val isDefaultHome: Boolean = true,
    val notificationListenerGranted: Boolean = false,
    val lockServiceEnabled: Boolean = false,
    val filePermission: FilePermissionState = FilePermissionState(),
    val versionName: String = "",
)

private data class RepoBundle(
    val settings: Settings,
    val allApps: List<AppEntry>,
    val placedWidgets: List<WidgetKind>,
    val wallpaperColors: SystemWallpaperColors,
    val recentSearchCount: Int,
)

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    appsRepository: AppsRepository,
    private val homeRepository: HomeRepository,
    private val recentSearchesRepository: RecentSearchesRepository,
    private val wallpaperSource: WallpaperSource,
    private val systemActions: SystemActions,
    private val updateRepository: UpdateRepository,
    private val backupRepository: BackupRepository,
    private val notificationListenerComponent: NotificationListenerComponent,
    private val lockServiceComponent: LockServiceComponent,
) : ViewModel() {

    private val systemFlags = MutableStateFlow(SystemFlags())
    private val backupUiState = MutableStateFlow(BackupUiState())
    private var pendingParsedBackup: ParsedBackup? = null

    private val placedWidgetsFlow = homeRepository.layout.map { layout ->
        layout.items.mapNotNull { (it.item as? HomeItem.Widget)?.kind }
    }

    private val repoBundle = combine(
        settingsRepository.settings,
        appsRepository.allApps,
        placedWidgetsFlow,
        wallpaperSource.colors,
        recentSearchesRepository.recentSearches.map { it.size },
    ) { settings, apps, widgets, wallpaperColors, recentCount ->
        RepoBundle(settings, apps, widgets, wallpaperColors, recentCount)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        repoBundle,
        systemFlags,
        updateRepository.state,
        updateRepository.includePrerelease,
        backupUiState,
    ) { repo, sys, updateState, includePre, backup ->
        SettingsUiState(
            settings = repo.settings,
            allApps = repo.allApps,
            placedWidgets = repo.placedWidgets,
            systemWallpaperColors = repo.wallpaperColors,
            isDefaultHome = sys.isDefaultHome,
            notificationListenerGranted = sys.notificationListenerGranted,
            lockServiceEnabled = sys.lockServiceEnabled,
            filePermission = sys.filePermission,
            recentSearchCount = repo.recentSearchCount,
            versionName = sys.versionName,
            updateState = updateState,
            includePrerelease = includePre,
            backup = backup,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        refreshSystemInfo()
    }

    fun suggestedBackupFileName(): String = backupRepository.suggestedFileName()

    fun requiredMediaPermissions(): Array<String> = systemActions.requiredMediaPermissions()

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.SetGridColumns -> viewModelScope.launch {
                settingsRepository.setGridColumns(event.columns)
            }

            is SettingsEvent.SetGridRows -> viewModelScope.launch {
                settingsRepository.setGridRows(event.rows)
            }

            is SettingsEvent.SetGlanceEnabled -> viewModelScope.launch {
                settingsRepository.setGlanceEnabled(event.enabled)
            }

            is SettingsEvent.SetLayoutLocked -> viewModelScope.launch {
                settingsRepository.setLayoutLocked(event.locked)
            }

            SettingsEvent.ResetHomeLayout -> viewModelScope.launch {
                homeRepository.resetToDefaultLayout()
            }

            is SettingsEvent.SetDrawerSort -> viewModelScope.launch {
                settingsRepository.setDrawerSort(event.sort)
            }

            is SettingsEvent.SetDrawerFrequent -> viewModelScope.launch {
                settingsRepository.setDrawerFrequent(event.enabled)
            }

            is SettingsEvent.SetAppHidden -> viewModelScope.launch {
                settingsRepository.setAppHidden(event.appId, event.hidden)
            }

            is SettingsEvent.SetSwipeUp -> viewModelScope.launch {
                settingsRepository.setSwipeUp(event.action)
            }

            is SettingsEvent.SetSwipeDown -> viewModelScope.launch {
                settingsRepository.setSwipeDown(event.action)
            }

            is SettingsEvent.SetDoubleTap -> viewModelScope.launch {
                settingsRepository.setDoubleTap(event.action)
            }

            is SettingsEvent.SetSearchProviderEnabled -> viewModelScope.launch {
                settingsRepository.setSearchProviderEnabled(event.providerId, event.enabled)
            }

            is SettingsEvent.SetSearchProviderOrder -> viewModelScope.launch {
                settingsRepository.setSearchProviderOrder(event.order)
            }

            is SettingsEvent.SetWebSearchEngine -> viewModelScope.launch {
                settingsRepository.setWebSearchEngine(event.engine)
            }

            is SettingsEvent.SetSearchWebSuggestions -> viewModelScope.launch {
                settingsRepository.setSearchWebSuggestions(event.enabled)
            }

            SettingsEvent.ConfirmSearchSuggestionsNotice -> viewModelScope.launch {
                settingsRepository.confirmSearchSuggestionsNetworkNotice()
            }

            is SettingsEvent.SetNetworkWeatherEnabled -> viewModelScope.launch {
                settingsRepository.setNetworkWeatherEnabled(event.enabled)
            }

            SettingsEvent.ConfirmWeatherNotice -> viewModelScope.launch {
                settingsRepository.confirmWeatherNetworkNotice()
            }

            is SettingsEvent.SetNetworkUpdatesEnabled -> viewModelScope.launch {
                settingsRepository.setNetworkUpdatesEnabled(event.enabled)
            }

            is SettingsEvent.SetSearchShowRecentFiles -> viewModelScope.launch {
                settingsRepository.setSearchShowRecentFiles(event.enabled)
            }

            is SettingsEvent.SetSearchAutoKeyboard -> viewModelScope.launch {
                settingsRepository.setSearchAutoKeyboard(event.enabled)
            }

            is SettingsEvent.SetSearchEnterOpensTop -> viewModelScope.launch {
                settingsRepository.setSearchEnterOpensTop(event.enabled)
            }

            is SettingsEvent.SetSearchLiveMotion -> viewModelScope.launch {
                settingsRepository.setSearchLiveMotion(event.enabled)
            }

            is SettingsEvent.SetSearchSaveHistory -> viewModelScope.launch {
                settingsRepository.setSearchSaveHistory(event.enabled)
            }

            SettingsEvent.ClearSearchHistory -> viewModelScope.launch {
                recentSearchesRepository.clear()
            }

            SettingsEvent.OpenAllFilesAccessSettings -> viewModelScope.launch {
                systemActions.openAllFilesAccessSettings()
            }

            SettingsEvent.RefreshFilePermissions -> {
                systemFlags.value = systemFlags.value.copy(
                    filePermission = systemActions.checkFilePermissions(),
                )
            }

            is SettingsEvent.SetNotificationDots -> viewModelScope.launch {
                settingsRepository.setNotificationDots(event.enabled)
                if (event.enabled && !systemFlags.value.notificationListenerGranted) {
                    systemActions.openNotificationListenerSettings(notificationListenerComponent.componentName)
                }
            }

            is SettingsEvent.SetAnimationSpeed -> viewModelScope.launch {
                settingsRepository.setAnimationSpeed(event.speed)
            }

            is SettingsEvent.SetHaptics -> viewModelScope.launch {
                settingsRepository.setHaptics(event.level)
            }

            SettingsEvent.OpenNotificationListenerSettings -> viewModelScope.launch {
                systemActions.openNotificationListenerSettings(notificationListenerComponent.componentName)
            }

            SettingsEvent.OpenAccessibilitySettings -> viewModelScope.launch {
                systemActions.openAccessibilitySettings()
            }

            is SettingsEvent.OpenUrl -> viewModelScope.launch {
                systemActions.openUrl(event.url)
            }

            SettingsEvent.RefreshDefaultHome -> refreshSystemInfo(refreshWallpaper = true)

            SettingsEvent.AutoCheckUpdates -> {
                if (uiState.value.settings.networkUpdatesEnabled) {
                    updateRepository.check(force = false)
                }
            }

            SettingsEvent.CheckForUpdates -> {
                if (uiState.value.settings.networkUpdatesEnabled) {
                    updateRepository.check(force = true)
                }
            }

            SettingsEvent.DownloadUpdate -> updateRepository.download()

            SettingsEvent.CancelUpdateDownload -> updateRepository.cancel()

            SettingsEvent.InstallUpdate -> updateRepository.install()

            is SettingsEvent.SetIncludePrerelease -> viewModelScope.launch {
                updateRepository.setIncludePrerelease(event.enabled)
            }

            is SettingsEvent.ExportBackup -> exportBackup(event.uri)

            is SettingsEvent.InspectBackup -> inspectBackup(event.uri)

            SettingsEvent.ConfirmRestoreBackup -> confirmRestore()

            SettingsEvent.CancelRestoreBackup -> {
                pendingParsedBackup = null
                backupUiState.value = backupUiState.value.copy(pendingRestore = null)
            }
        }
    }

    private fun exportBackup(uri: Uri) {
        if (backupUiState.value.busy) return
        viewModelScope.launch {
            backupUiState.value = BackupUiState(busy = true)
            val result = backupRepository.exportToUri(uri, systemFlags.value.versionName)
            backupUiState.value = BackupUiState(
                busy = false,
                status = when (result) {
                    BackupExportResult.Success -> BackupStatus.Exported
                    BackupExportResult.WriteError -> BackupStatus.IoError
                },
            )
        }
    }

    private fun inspectBackup(uri: Uri) {
        if (backupUiState.value.busy) return
        viewModelScope.launch {
            backupUiState.value = BackupUiState(busy = true)
            when (val result = backupRepository.inspectFromUri(uri)) {
                is BackupInspectResult.Valid -> {
                    pendingParsedBackup = result.backup
                    backupUiState.value = BackupUiState(
                        busy = false,
                        pendingRestore = PendingRestoreSummary(
                            appsCount = result.backup.installedMatchCount,
                            widgetsCount = result.backup.widgets.size,
                            skippedAppsCount = result.backup.skippedAppsCount,
                        ),
                    )
                }

                is BackupInspectResult.UnsupportedVersion -> {
                    pendingParsedBackup = null
                    backupUiState.value = BackupUiState(
                        busy = false,
                        status = BackupStatus.UnsupportedVersion(result.foundVersion),
                    )
                }

                BackupInspectResult.InvalidFormat -> {
                    pendingParsedBackup = null
                    backupUiState.value = BackupUiState(
                        busy = false,
                        status = BackupStatus.InvalidFile,
                    )
                }

                BackupInspectResult.ReadError -> {
                    pendingParsedBackup = null
                    backupUiState.value = BackupUiState(
                        busy = false,
                        status = BackupStatus.IoError,
                    )
                }
            }
        }
    }

    private fun confirmRestore() {
        val parsed = pendingParsedBackup ?: return
        if (backupUiState.value.busy) return
        viewModelScope.launch {
            backupUiState.value = BackupUiState(busy = true)
            val result = backupRepository.restore(parsed)
            pendingParsedBackup = null
            backupUiState.value = BackupUiState(
                busy = false,
                status = when (result) {
                    is BackupRestoreResult.Success -> BackupStatus.Restored(result.skippedAppsCount)
                    BackupRestoreResult.Failed -> BackupStatus.IoError
                },
            )
        }
    }

    private fun refreshSystemInfo(refreshWallpaper: Boolean = false) {
        viewModelScope.launch {
            val defaultHome = systemActions.isDefaultHome()
            val notifGranted = systemActions.isNotificationListenerEnabled(notificationListenerComponent.componentName)
            val lockEnabled = systemActions.isAccessibilityServiceEnabled(lockServiceComponent.componentName)
            val filePermission = systemActions.checkFilePermissions()
            val version = systemFlags.value.versionName.ifEmpty { systemActions.versionName() }
            systemFlags.value = SystemFlags(
                isDefaultHome = defaultHome,
                notificationListenerGranted = notifGranted,
                lockServiceEnabled = lockEnabled,
                filePermission = filePermission,
                versionName = version,
            )
            if (refreshWallpaper) {
                wallpaperSource.refreshColors()
            }
        }
    }
}

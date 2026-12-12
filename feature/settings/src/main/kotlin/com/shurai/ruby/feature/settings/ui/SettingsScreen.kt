// SettingsScreen: redesigned settings screen matching Figma 180:894 (hero card, Home screen, Search, Updates).
// SettingsScreen: Figma 180:894 ile uyumlu yenilenmiş ayarlar ekranı (kahraman kart, Ana ekran, Arama, Güncellemeler).
package com.shurai.ruby.feature.settings.ui

import com.shurai.ruby.core.model.WallpaperKind
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.update.UpdateError
import com.shurai.ruby.core.update.UpdateUiModel
import com.shurai.ruby.feature.settings.R
import com.shurai.ruby.feature.settings.vm.SettingsEvent
import com.shurai.ruby.feature.settings.vm.SettingsViewModel
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenWallpaperStyle: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenSearchSources: () -> Unit,
    onOpenWebSearchEngine: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    refreshDefaultHomeSignal: Int,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors

    LaunchedEffect(Unit) {
        viewModel.onEvent(SettingsEvent.AutoCheckUpdates)
    }

    LaunchedEffect(refreshDefaultHomeSignal) {
        if (refreshDefaultHomeSignal > 0) {
            viewModel.onEvent(SettingsEvent.RefreshDefaultHome)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_title),
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 1. Hero card: Wallpaper & style (no group header). / Kahraman kart: Duvar kâğıdı ve stil (başlıksız).
            WallpaperStyleHeroCard(
                settings = state.settings,
                systemWallpaperColors = state.systemWallpaperColors,
                onClick = onOpenWallpaperStyle,
            )

            // 2. Home screen group. / Ana ekran grubu.
            Column {
                SettingsGroupTitle(text = stringResource(R.string.settings_section_home))
                SettingsGroupCard {
                    if (!state.isDefaultHome) {
                        SettingsRow(
                            icon = RubyIcons.Home,
                            iconTint = colors.vurgu,
                            title = stringResource(R.string.settings_default_home),
                            titleColor = colors.vurgu,
                            subtitle = stringResource(R.string.settings_default_home_summary),
                            onClick = onRequestDefaultHome,
                            trailing = {
                                Icon(
                                    imageVector = RubyIcons.ChevronRight,
                                    contentDescription = null,
                                    tint = colors.yazi2,
                                    modifier = Modifier.size(24.dp),
                                )
                            },
                        )
                        SettingsRowDivider()
                    }

                    SettingsRow(
                        icon = RubyIcons.GridView,
                        title = stringResource(R.string.settings_grid),
                        subtitle = stringResource(R.string.settings_grid_summary),
                        trailing = {
                            GridColumnsSegmentedSelector(
                                selected = state.settings.gridColumns,
                                onSelect = { viewModel.onEvent(SettingsEvent.SetGridColumns(it)) },
                            )
                        },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.CalendarToday,
                        title = stringResource(R.string.settings_glance),
                        subtitle = stringResource(R.string.settings_glance_summary),
                        role = Role.Switch,
                        onClick = { viewModel.onEvent(SettingsEvent.SetGlanceEnabled(!state.settings.glanceEnabled)) },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.glanceEnabled,
                                onCheckedChange = { viewModel.onEvent(SettingsEvent.SetGlanceEnabled(it)) },
                            )
                        },
                    )
                    SettingsRowDivider()

                    val hiddenSummary = if (state.hiddenInstalledCount == 0) {
                        stringResource(R.string.settings_hidden_apps_none)
                    } else {
                        pluralStringResource(
                            R.plurals.settings_hidden_apps_count,
                            state.hiddenInstalledCount,
                            state.hiddenInstalledCount,
                        )
                    }
                    SettingsRow(
                        icon = RubyIcons.VisibilityOff,
                        title = stringResource(R.string.settings_hidden_apps),
                        subtitle = hiddenSummary,
                        onClick = onOpenHiddenApps,
                        trailing = {
                            Icon(
                                imageVector = RubyIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.yazi2,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                    )
                }
            }

            // 3. Search group. / Arama grubu.
            Column {
                SettingsGroupTitle(text = stringResource(R.string.settings_section_search))
                SettingsGroupCard {
                    val enabledSources = SearchProviderIds.ALL
                        .filter { it == SearchProviderIds.APPS || it !in state.settings.disabledSearchProviders }
                        .map { stringResource(searchProviderLabelRes(it)) }
                        .joinToString(", ")

                    SettingsRow(
                        icon = RubyIcons.Search,
                        title = stringResource(R.string.settings_search_sources),
                        subtitle = enabledSources,
                        onClick = onOpenSearchSources,
                        trailing = {
                            Icon(
                                imageVector = RubyIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.yazi2,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.Public,
                        title = stringResource(R.string.settings_web_search),
                        subtitle = stringResource(webSearchEngineLabelRes(state.settings.webSearchEngine)),
                        onClick = onOpenWebSearchEngine,
                        trailing = {
                            Icon(
                                imageVector = RubyIcons.ChevronRight,
                                contentDescription = null,
                                tint = colors.yazi2,
                                modifier = Modifier.size(24.dp),
                            )
                        },
                    )
                }
            }

            // 4. Updates group. / Güncellemeler grubu.
            UpdatesSection(
                versionName = state.versionName,
                updateState = state.updateState,
                includePrerelease = state.includePrerelease,
                onCheck = { viewModel.onEvent(SettingsEvent.CheckForUpdates) },
                onDownload = { viewModel.onEvent(SettingsEvent.DownloadUpdate) },
                onCancelDownload = { viewModel.onEvent(SettingsEvent.CancelUpdateDownload) },
                onInstall = { viewModel.onEvent(SettingsEvent.InstallUpdate) },
                onIncludePrereleaseChange = { viewModel.onEvent(SettingsEvent.SetIncludePrerelease(it)) },
            )

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WallpaperStyleHeroCard(
    settings: Settings,
    systemWallpaperColors: SystemWallpaperColors,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val wallpaperLabel = stringResource(
        when (settings.wallpaperKind) {
            WallpaperKind.RUBY -> R.string.settings_wallpaper_summary_ruby
            WallpaperKind.SYSTEM -> R.string.settings_wallpaper_summary_system
            WallpaperKind.PHOTO -> R.string.settings_wallpaper_summary_photo
        },
    )
    val colorLabel = stringResource(colorSchemeLabelRes(settings.colorScheme))
    val themeLabel = stringResource(themeModeLabelRes(settings.themeMode))
    val summary = stringResource(R.string.settings_hero_summary, wallpaperLabel, colorLabel, themeLabel)

    SettingsGroupCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 112.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(BorderStroke(1.dp, colors.kenar), RoundedCornerShape(14.dp)),
            ) {
                WallpaperKindPreview(
                    kind = settings.wallpaperKind,
                    photoVersion = settings.wallpaperPhotoVersion,
                    systemWallpaperColors = systemWallpaperColors,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_wallpaper_style),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = summary,
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = RubyIcons.ChevronRight,
                contentDescription = null,
                tint = colors.yazi2,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/**
 * 4 | 5 segmented grid column picker: each visual segment is 48×36 dp inside a 48 dp touch height.
 * 4 | 5 bölmeli ızgara sütun seçici: her görsel bölme 48×36 dp, dokunma yüksekliği 48 dp.
 */
@Composable
private fun GridColumnsSegmentedSelector(
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .height(48.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Settings.GRID_COLUMN_OPTIONS.forEachIndexed { index, option ->
            val isSelected = selected == option
            val isFirst = index == 0
            val isLast = index == Settings.GRID_COLUMN_OPTIONS.lastIndex
            val shape = when {
                isFirst -> RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
                isLast -> RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
                else -> RoundedCornerShape(0.dp)
            }
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(48.dp)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(option) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 36.dp)
                        .clip(shape)
                        .background(if (isSelected) colors.ton else colors.yuzey3)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) colors.ton else colors.kenar.copy(alpha = 0.6f),
                            shape = shape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.toString(),
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) colors.tonUstu else colors.yazi2,
                    )
                }
            }
        }
    }
}

@Composable
private fun UpdatesSection(
    versionName: String,
    updateState: UpdateUiModel,
    includePrerelease: Boolean,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
    onIncludePrereleaseChange: (Boolean) -> Unit,
) {
    val colors = RubyTheme.colors
    val versionTitle = if (versionName.isNotEmpty()) {
        stringResource(R.string.settings_version_value, versionName)
    } else {
        stringResource(R.string.settings_version)
    }
    val statusText = updateStatusText(updateState)
    val emphasizeStatus = updateState is UpdateUiModel.Available || updateState is UpdateUiModel.Ready
    val availableInfo = availableInfoOf(updateState)
    val releaseNotes = availableInfo?.notes.orEmpty()

    Column {
        SettingsGroupTitle(text = stringResource(R.string.settings_section_updates))
        SettingsGroupCard {
            SettingsRow(
                icon = RubyIcons.SystemUpdate,
                title = versionTitle,
                subtitle = statusText,
                subtitleColor = if (emphasizeStatus) colors.vurgu else colors.yazi2,
                trailing = {
                    UpdateActionSlot(
                        updateState = updateState,
                        onCheck = onCheck,
                        onDownload = onDownload,
                        onCancelDownload = onCancelDownload,
                        onInstall = onInstall,
                    )
                },
            )

            if (updateState is UpdateUiModel.Downloading) {
                val percent = updateState.progressPercent
                if (percent != null && !updateState.verifying) {
                    LinearProgressIndicator(
                        progress = { (percent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 56.dp, end = 16.dp, bottom = 12.dp),
                        color = colors.vurgu,
                        trackColor = colors.yuzey3,
                    )
                } else {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 56.dp, end = 16.dp, bottom = 12.dp),
                        color = colors.vurgu,
                        trackColor = colors.yuzey3,
                    )
                }
            }

            SettingsRowDivider()
            SettingsRow(
                icon = null,
                title = stringResource(R.string.settings_include_prerelease),
                subtitle = stringResource(R.string.settings_include_prerelease_summary),
                role = Role.Switch,
                onClick = { onIncludePrereleaseChange(!includePrerelease) },
                trailing = {
                    RubySwitch(
                        checked = includePrerelease,
                        onCheckedChange = onIncludePrereleaseChange,
                    )
                },
            )

            if (releaseNotes.isNotBlank()) {
                val releaseKey = availableInfo?.version?.toString().orEmpty()
                var notesExpanded by rememberSaveable(releaseKey) { mutableStateOf(false) }

                SettingsRowDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.Button) { notesExpanded = !notesExpanded }
                        .padding(start = 56.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_update_whats_new),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.yazi,
                        )
                        Text(
                            text = stringResource(
                                if (notesExpanded) R.string.settings_update_hide else R.string.settings_update_show,
                            ),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.vurgu,
                        )
                    }
                    if (notesExpanded) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = releaseNotes,
                            fontSize = 13.sp,
                            color = colors.yazi2,
                            maxLines = 8,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpdateActionSlot(
    updateState: UpdateUiModel,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstall: () -> Unit,
) {
    val colors = RubyTheme.colors
    when (updateState) {
        UpdateUiModel.Idle,
        UpdateUiModel.UpToDate,
        -> UpdateActionButton(
            label = stringResource(R.string.settings_update_action_check),
            primary = false,
            onClick = onCheck,
        )

        UpdateUiModel.Checking -> Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = colors.vurgu,
                trackColor = colors.yuzey3,
                strokeWidth = 2.5.dp,
            )
        }

        is UpdateUiModel.Available -> UpdateActionButton(
            label = downloadButtonLabel(updateState.sizeBytes),
            primary = true,
            onClick = onDownload,
        )

        is UpdateUiModel.Downloading -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Local copy: smart casts do not work on properties from another module.
            // Yerel kopya: başka modüldeki özelliklerde akıllı tür dönüşümü çalışmaz.
            val percent = updateState.progressPercent
            if (percent != null && !updateState.verifying) {
                Text(
                    text = stringResource(R.string.settings_update_percent, percent),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.vurgu,
                )
            }
            UpdateActionButton(
                label = stringResource(R.string.settings_update_action_cancel),
                primary = false,
                onClick = onCancelDownload,
            )
        }

        is UpdateUiModel.Ready -> UpdateActionButton(
            label = stringResource(R.string.settings_update_action_install),
            primary = true,
            onClick = onInstall,
        )

        is UpdateUiModel.Error -> {
            val previous = updateState.previousAvailable
            if (previous != null) {
                UpdateActionButton(
                    label = downloadButtonLabel(previous.sizeBytes),
                    primary = true,
                    onClick = onDownload,
                )
            } else {
                UpdateActionButton(
                    label = stringResource(R.string.settings_update_action_check),
                    primary = false,
                    onClick = onCheck,
                )
            }
        }
    }
}

@Composable
private fun UpdateActionButton(
    label: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(CircleShape)
            .background(if (primary) colors.vurgu else colors.ton)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (primary) colors.vurguUstu else colors.tonUstu,
            maxLines = 1,
        )
    }
}

@Composable
private fun downloadButtonLabel(sizeBytes: Long): String {
    if (sizeBytes <= 0L) return stringResource(R.string.settings_update_action_download)
    return stringResource(R.string.settings_update_action_download_size, formatDownloadSize(sizeBytes))
}

@Composable
private fun formatDownloadSize(sizeBytes: Long): String {
    if (sizeBytes < 1024L * 1024L) {
        val kb = (sizeBytes / 1024L).coerceAtLeast(1L)
        return stringResource(R.string.settings_update_size_kb, kb)
    }
    val mb = sizeBytes / (1024.0 * 1024.0)
    val formatted = if (mb >= 10.0) {
        String.format(Locale.getDefault(), "%.0f", mb)
    } else {
        String.format(Locale.getDefault(), "%.1f", mb)
    }
    return stringResource(R.string.settings_update_size_mb, formatted)
}

@Composable
private fun updateStatusText(state: UpdateUiModel): String? = when (state) {
    UpdateUiModel.Idle -> null
    UpdateUiModel.Checking -> stringResource(R.string.settings_update_checking)
    UpdateUiModel.UpToDate -> stringResource(R.string.settings_update_up_to_date)
    is UpdateUiModel.Available -> stringResource(R.string.settings_update_available, state.version.toString())
    is UpdateUiModel.Downloading -> when {
        state.verifying -> stringResource(R.string.settings_update_verifying)
        state.progressPercent != null -> stringResource(R.string.settings_update_downloading_percent, state.progressPercent ?: 0)
        else -> stringResource(R.string.settings_update_downloading)
    }

    is UpdateUiModel.Ready -> if (state.needsInstallPermission) {
        stringResource(R.string.settings_update_needs_permission)
    } else {
        stringResource(R.string.settings_update_ready, state.available.version.toString())
    }

    is UpdateUiModel.Error -> stringResource(R.string.settings_update_error, updateErrorText(state.reason))
}

@Composable
private fun updateErrorText(reason: UpdateError): String = when (reason) {
    UpdateError.Network -> stringResource(R.string.settings_update_error_network)
    UpdateError.RateLimited -> stringResource(R.string.settings_update_error_rate_limited)
    is UpdateError.Http -> stringResource(R.string.settings_update_error_http, reason.code)
    UpdateError.InvalidResponse -> stringResource(R.string.settings_update_error_invalid_response)
    UpdateError.MissingChecksum -> stringResource(R.string.settings_update_error_missing_checksum)
    UpdateError.ChecksumMismatch -> stringResource(R.string.settings_update_error_checksum_mismatch)
    UpdateError.UntrustedUrl -> stringResource(R.string.settings_update_error_untrusted_url)
    UpdateError.Storage -> stringResource(R.string.settings_update_error_storage)
    UpdateError.VersionUnknown -> stringResource(R.string.settings_update_error_version_unknown)
    UpdateError.InstallerUnavailable -> stringResource(R.string.settings_update_error_installer_unavailable)
}

private fun availableInfoOf(state: UpdateUiModel): UpdateUiModel.Available? = when (state) {
    is UpdateUiModel.Available -> state
    is UpdateUiModel.Downloading -> state.available
    is UpdateUiModel.Ready -> state.available
    is UpdateUiModel.Error -> state.previousAvailable
    UpdateUiModel.Idle, UpdateUiModel.Checking, UpdateUiModel.UpToDate -> null
}

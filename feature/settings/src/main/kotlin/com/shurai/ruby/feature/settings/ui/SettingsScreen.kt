// SettingsScreen: grouped-card launcher preferences screen opened via Navigation 3.
// SettingsScreen: Navigation 3 ile açılan gruplu kartlı başlatıcı ayarları ekranı.
package com.shurai.ruby.feature.settings.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.RubyCard
import com.shurai.ruby.core.designsystem.component.RubyChip
import com.shurai.ruby.core.designsystem.component.RubySectionTitle
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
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
            .background(colors.zemin)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.ArrowBack,
                    contentDescription = stringResource(DesignR.string.back),
                    tint = colors.yazi,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            RubySectionTitle(text = stringResource(R.string.settings_section_appearance))
            RubyCard {
                ChoiceRow(
                    title = stringResource(R.string.settings_theme),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        RubyChip(
                            label = stringResource(themeModeLabelRes(mode)),
                            selected = state.settings.themeMode == mode,
                            onClick = { viewModel.onEvent(SettingsEvent.SetThemeMode(mode)) },
                        )
                    }
                }
                SettingsDivider()
                ChoiceRow(
                    title = stringResource(R.string.settings_color_scheme),
                ) {
                    ColorSchemeId.entries.forEach { scheme ->
                        RubyChip(
                            label = stringResource(colorSchemeLabelRes(scheme)),
                            selected = state.settings.colorScheme == scheme,
                            onClick = { viewModel.onEvent(SettingsEvent.SetColorScheme(scheme)) },
                        )
                    }
                }
                SettingsDivider()
                ToggleRow(
                    title = stringResource(R.string.settings_themed_icons),
                    summary = stringResource(R.string.settings_themed_icons_summary),
                    checked = state.settings.themedIcons,
                    onCheckedChange = { viewModel.onEvent(SettingsEvent.SetThemedIcons(it)) },
                )
                SettingsDivider()
                ToggleRow(
                    title = stringResource(R.string.settings_ruby_wallpaper),
                    summary = stringResource(R.string.settings_ruby_wallpaper_summary),
                    checked = state.settings.rubyWallpaper,
                    onCheckedChange = { viewModel.onEvent(SettingsEvent.SetRubyWallpaper(it)) },
                )
                SettingsDivider()
                ChoiceRow(
                    title = stringResource(R.string.settings_grid_columns),
                ) {
                    Settings.GRID_COLUMN_OPTIONS.forEach { columns ->
                        RubyChip(
                            label = columns.toString(),
                            selected = state.settings.gridColumns == columns,
                            onClick = { viewModel.onEvent(SettingsEvent.SetGridColumns(columns)) },
                        )
                    }
                }
            }

            if (!state.isDefaultHome) {
                Spacer(Modifier.height(16.dp))
                RubySectionTitle(text = stringResource(R.string.settings_section_home))
                RubyCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.Button, onClick = onRequestDefaultHome)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.settings_default_home),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.vurgu,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.settings_default_home_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.yazi2,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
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
            Spacer(Modifier.height(24.dp))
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

    RubySectionTitle(text = stringResource(R.string.settings_section_updates))
    RubyCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = versionTitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.yazi,
                )
                if (statusText != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (emphasizeStatus) colors.vurgu else colors.yazi2,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            UpdateActionSlot(
                updateState = updateState,
                onCheck = onCheck,
                onDownload = onDownload,
                onCancelDownload = onCancelDownload,
                onInstall = onInstall,
            )
        }

        if (updateState is UpdateUiModel.Downloading) {
            val percent = updateState.progressPercent
            if (percent != null && !updateState.verifying) {
                LinearProgressIndicator(
                    progress = { (percent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    color = colors.vurgu,
                    trackColor = colors.yuzey3,
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                    color = colors.vurgu,
                    trackColor = colors.yuzey3,
                )
            }
        }

        SettingsDivider()
        ToggleRow(
            title = stringResource(R.string.settings_include_prerelease),
            summary = stringResource(R.string.settings_include_prerelease_summary),
            checked = includePrerelease,
            onCheckedChange = onIncludePrereleaseChange,
        )

        if (releaseNotes.isNotBlank()) {
            val releaseKey = availableInfo?.version?.toString().orEmpty()
            var notesExpanded by rememberSaveable(releaseKey) { mutableStateOf(false) }

            SettingsDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clickable(role = Role.Button) { notesExpanded = !notesExpanded }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.settings_update_whats_new),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi,
                    )
                    Text(
                        text = stringResource(
                            if (notesExpanded) R.string.settings_update_hide else R.string.settings_update_show,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.vurgu,
                    )
                }
                if (notesExpanded) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = releaseNotes,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.yazi2,
                        maxLines = 8,
                        overflow = TextOverflow.Ellipsis,
                    )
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

@Composable
private fun ChoiceRow(
    title: String,
    chips: @Composable () -> Unit,
) {
    val colors = RubyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.yazi,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            chips()
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch, onClick = { onCheckedChange(!checked) })
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.yazi,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.yazi2,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.vurguUstu,
                checkedTrackColor = colors.vurgu,
                uncheckedThumbColor = colors.yazi2,
                uncheckedTrackColor = colors.yuzey3,
                uncheckedBorderColor = colors.kenar,
            ),
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
        color = RubyTheme.colors.kenar.copy(alpha = 0.5f),
    )
}

private fun themeModeLabelRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.DARK -> R.string.settings_theme_dark
    ThemeMode.LIGHT -> R.string.settings_theme_light
}

private fun colorSchemeLabelRes(scheme: ColorSchemeId): Int = when (scheme) {
    ColorSchemeId.TELA -> R.string.settings_scheme_tela
}

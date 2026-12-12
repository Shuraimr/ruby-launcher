// Settings v2 sub-screens: Grid, Gestures (+ stateless GesturesContent), Search (merged sources + engine),
// Updates, Backup & restore (+ stateless BackupContent), and Hidden apps.
// Ayarlar v2 alt ekranları: Izgara, Hareketler (+ durumsuz GesturesContent), Arama (birleşik kaynaklar + motor),
// Güncellemeler, Yedekle ve geri yükle (+ durumsuz BackupContent) ve Gizli uygulamalar.
package com.shurai.ruby.feature.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.update.UpdateError
import com.shurai.ruby.core.update.UpdateUiModel
import com.shurai.ruby.feature.settings.R
import com.shurai.ruby.feature.settings.vm.BackupStatus
import com.shurai.ruby.feature.settings.vm.BackupUiState
import com.shurai.ruby.feature.settings.vm.SettingsEvent
import com.shurai.ruby.feature.settings.vm.SettingsUiState
import com.shurai.ruby.feature.settings.vm.SettingsViewModel
import org.koin.androidx.compose.koinViewModel
import java.util.Locale

// ---------------------------------------------------------------------------
// 1. Grid sub-page (columns 4/5, rows 4/5/6) / Izgara alt sayfası
// ---------------------------------------------------------------------------

@Composable
fun GridSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_grid),
            onBack = onBack,
            showDivider = scrollState.value > 0,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            GridSchematicPreview(
                columns = state.settings.gridColumns,
                rows = state.settings.gridRows,
                iconShape = state.settings.iconShape,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupTitle(text = stringResource(R.string.settings_grid_columns))
                RadioGroupCard(
                    options = Settings.GRID_COLUMN_OPTIONS.map { count ->
                        RadioOption(
                            value = count,
                            title = stringResource(R.string.settings_grid_columns_option, count),
                        )
                    },
                    selected = state.settings.gridColumns,
                    onSelect = { viewModel.onEvent(SettingsEvent.SetGridColumns(it)) },
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupTitle(text = stringResource(R.string.settings_grid_rows))
                RadioGroupCard(
                    options = Settings.GRID_ROW_OPTIONS.map { count ->
                        RadioOption(
                            value = count,
                            title = stringResource(R.string.settings_grid_rows_option, count),
                        )
                    },
                    selected = state.settings.gridRows,
                    onSelect = { viewModel.onEvent(SettingsEvent.SetGridRows(it)) },
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun GridSchematicPreview(
    columns: Int,
    rows: Int,
    iconShape: IconShape,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val shape = RoundedCornerShape(22.dp)
    val cellShape = iconShape.toComposeShape()

    Column(
        modifier = modifier
            .size(width = 160.dp, height = 220.dp)
            .clip(shape)
            .background(colors.yuzey2)
            .border(BorderStroke(1.dp, colors.kenar), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            repeat(rows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(columns) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(cellShape)
                                .background(colors.ton),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(20.dp)
                .clip(CircleShape)
                .background(colors.yuzey3),
        )
    }
}

// ---------------------------------------------------------------------------
// 2. Gestures sub-page (Figma C) / Hareketler alt sayfası
// ---------------------------------------------------------------------------

@Composable
fun GesturesScreen(
    onBack: () -> Unit,
    refreshSignal: Int = 0,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(refreshSignal) {
        if (refreshSignal > 0) {
            viewModel.onEvent(SettingsEvent.RefreshDefaultHome)
        }
    }

    GesturesContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Pure stateless Gestures sub-page (Figma C) for direct screenshot testing.
 * Doğrudan ekran görüntüsü testleri için saf durumsuz Hareketler alt sayfası (Figma C).
 */
@Composable
fun GesturesContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_gestures),
            onBack = onBack,
            showDivider = scrollState.value > 0,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupTitle(text = stringResource(R.string.settings_gestures_swipe_up))
                RadioGroupCard(
                    options = SwipeUpAction.entries.map { action ->
                        RadioOption(value = action, title = stringResource(swipeUpLabelRes(action)))
                    },
                    selected = state.settings.swipeUp,
                    onSelect = { onEvent(SettingsEvent.SetSwipeUp(it)) },
                )
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupTitle(text = stringResource(R.string.settings_gestures_swipe_down))
                RadioGroupCard(
                    options = SwipeDownAction.entries.map { action ->
                        RadioOption(value = action, title = stringResource(swipeDownLabelRes(action)))
                    },
                    selected = state.settings.swipeDown,
                    onSelect = { onEvent(SettingsEvent.SetSwipeDown(it)) },
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_gestures_double_tap))
                    RadioGroupCard(
                        options = DoubleTapAction.entries.map { action ->
                            RadioOption(value = action, title = stringResource(doubleTapLabelRes(action)))
                        },
                        selected = state.settings.doubleTap,
                        onSelect = { onEvent(SettingsEvent.SetDoubleTap(it)) },
                    )
                }

                // Option stays selectable without permission; yellow banner offers a direct shortcut.
                // İzin yokken de seçenek seçilebilir; alttaki sarı şerit doğrudan erişilebilirlik ayarını açar.
                if (state.settings.doubleTap == DoubleTapAction.LOCK_SCREEN && !state.lockServiceEnabled) {
                    SettingsPermissionBanner(
                        message = stringResource(R.string.settings_gestures_lock_banner),
                        actionLabel = stringResource(R.string.settings_action_open),
                        onAction = { onEvent(SettingsEvent.OpenAccessibilitySettings) },
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// 3. Search sub-page (merged sources + web engine) / Arama alt sayfası (birleşik)
// ---------------------------------------------------------------------------

@Composable
fun SearchSettingsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_search),
            onBack = onBack,
            showDivider = scrollState.value > 0,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsSection(title = stringResource(R.string.settings_search_sources)) {
                SearchProviderIds.ALL.forEachIndexed { index, providerId ->
                    val isApps = providerId == SearchProviderIds.APPS
                    val enabled = isApps || providerId !in state.settings.disabledSearchProviders
                    SettingsRow(
                        icon = null,
                        title = stringResource(searchProviderLabelRes(providerId)),
                        subtitle = if (isApps) stringResource(R.string.settings_search_source_apps_always_on) else null,
                        role = Role.Switch,
                        onClick = if (isApps) {
                            null
                        } else {
                            { viewModel.onEvent(SettingsEvent.SetSearchProviderEnabled(providerId, !enabled)) }
                        },
                        trailing = {
                            RubySwitch(
                                checked = enabled,
                                enabled = !isApps,
                                onCheckedChange = if (isApps) {
                                    null
                                } else {
                                    { checked ->
                                        viewModel.onEvent(SettingsEvent.SetSearchProviderEnabled(providerId, checked))
                                    }
                                },
                            )
                        },
                    )
                    if (index < SearchProviderIds.ALL.lastIndex) {
                        SettingsRowDivider(insetStart = false)
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsGroupTitle(text = stringResource(R.string.settings_web_search))
                RadioGroupCard(
                    options = WebSearchEngine.entries.map { engine ->
                        RadioOption(value = engine, title = stringResource(webSearchEngineLabelRes(engine)))
                    },
                    selected = state.settings.webSearchEngine,
                    onSelect = { viewModel.onEvent(SettingsEvent.SetWebSearchEngine(it)) },
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Updates sub-page / Güncellemeler alt sayfası
// ---------------------------------------------------------------------------

@Composable
fun UpdatesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors
    val scrollState = rememberScrollState()

    val versionTitle = if (state.versionName.isNotEmpty()) {
        stringResource(R.string.settings_version_value, state.versionName)
    } else {
        stringResource(R.string.settings_version)
    }
    val statusText = updateDetailStatusText(state.updateState)
    val statusTone = when (state.updateState) {
        is UpdateUiModel.Available, is UpdateUiModel.Ready, is UpdateUiModel.Downloading -> RowStatus.ACCENT
        UpdateUiModel.UpToDate -> RowStatus.OK
        is UpdateUiModel.Error -> RowStatus.PENDING
        UpdateUiModel.Idle, UpdateUiModel.Checking -> RowStatus.NEUTRAL
    }
    val availableInfo = availableInfoOf(state.updateState)
    val releaseNotes = availableInfo?.notes.orEmpty()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_updates),
            onBack = onBack,
            showDivider = scrollState.value > 0,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            SettingsSection(title = stringResource(R.string.settings_section_updates)) {
                SettingsRow(
                    icon = RubyIcons.SystemUpdate,
                    title = versionTitle,
                    subtitle = statusText,
                    status = statusTone,
                    trailing = {
                        UpdateActionSlot(
                            updateState = state.updateState,
                            onCheck = { viewModel.onEvent(SettingsEvent.CheckForUpdates) },
                            onDownload = { viewModel.onEvent(SettingsEvent.DownloadUpdate) },
                            onCancelDownload = { viewModel.onEvent(SettingsEvent.CancelUpdateDownload) },
                            onInstall = { viewModel.onEvent(SettingsEvent.InstallUpdate) },
                        )
                    },
                )

                val currentUpdate = state.updateState
                if (currentUpdate is UpdateUiModel.Downloading) {
                    val percent = currentUpdate.progressPercent
                    if (percent != null && !currentUpdate.verifying) {
                        LinearProgressIndicator(
                            progress = { (percent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 70.dp, end = 16.dp, bottom = 12.dp),
                            color = colors.vurgu,
                            trackColor = colors.yuzey3,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 70.dp, end = 16.dp, bottom = 12.dp),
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
                    onClick = { viewModel.onEvent(SettingsEvent.SetIncludePrerelease(!state.includePrerelease)) },
                    trailing = {
                        RubySwitch(
                            checked = state.includePrerelease,
                            onCheckedChange = { viewModel.onEvent(SettingsEvent.SetIncludePrerelease(it)) },
                        )
                    },
                )

                if (releaseNotes.isNotBlank()) {
                    val releaseKey = availableInfo?.version?.toString().orEmpty()
                    var notesExpanded by rememberSaveable(releaseKey) { mutableStateOf(true) }

                    SettingsRowDivider(insetStart = false)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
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
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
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
                                maxLines = 12,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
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
    val haptics = rememberRubyHaptics()
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(CircleShape)
            .background(if (primary) colors.vurgu else colors.ton)
            .clickable(role = Role.Button) {
                haptics.tick()
                onClick()
            }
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
private fun updateDetailStatusText(state: UpdateUiModel): String? = when (state) {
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

    is UpdateUiModel.Error -> stringResource(R.string.settings_update_error, updateErrorLabel(state.reason))
}

@Composable
internal fun updateErrorLabel(reason: UpdateError): String = when (reason) {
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

// ---------------------------------------------------------------------------
// 5. Backup & restore sub-page (+ stateless BackupContent) / Yedekle ve geri yükle
// ---------------------------------------------------------------------------

@Composable
fun BackupScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val createDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(SettingsEvent.ExportBackup(uri))
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(SettingsEvent.InspectBackup(uri))
        }
    }

    BackupContent(
        backupState = state.backup,
        onExportClick = { createDocLauncher.launch(viewModel.suggestedBackupFileName()) },
        onImportClick = { openDocLauncher.launch(arrayOf("application/json", "*/*")) },
        onConfirmRestore = { viewModel.onEvent(SettingsEvent.ConfirmRestoreBackup) },
        onCancelRestore = { viewModel.onEvent(SettingsEvent.CancelRestoreBackup) },
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Pure stateless Backup & restore sub-page for direct screenshot testing.
 * Doğrudan ekran görüntüsü testleri için saf durumsuz Yedekle ve geri yükle alt sayfası.
 */
@Composable
fun BackupContent(
    backupState: BackupUiState,
    onExportClick: () -> Unit = {},
    onImportClick: () -> Unit = {},
    onConfirmRestore: () -> Unit = {},
    onCancelRestore: () -> Unit = {},
    onBack: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_backup),
            onBack = onBack,
            showDivider = scrollState.value > 0,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_backup_note),
                fontSize = 13.sp,
                color = colors.yazi2,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )

            SettingsGroupCard {
                SettingsRow(
                    icon = RubyIcons.Backup,
                    title = stringResource(R.string.settings_backup_export),
                    subtitle = stringResource(R.string.settings_backup_export_summary),
                    onClick = if (backupState.busy) null else onExportClick,
                    trailing = {
                        if (backupState.busy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = colors.vurgu,
                                trackColor = colors.yuzey3,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            SettingsChevron()
                        }
                    },
                )
                SettingsRowDivider()
                SettingsRow(
                    icon = RubyIcons.Restore,
                    title = stringResource(R.string.settings_backup_import),
                    subtitle = stringResource(R.string.settings_backup_import_summary),
                    onClick = if (backupState.busy) null else onImportClick,
                    trailing = { SettingsChevron() },
                )
            }

            when (val status = backupState.status) {
                BackupStatus.Idle -> Unit

                BackupStatus.Exported -> BackupStatusChip(
                    message = stringResource(R.string.settings_backup_status_exported),
                    isOk = true,
                )

                is BackupStatus.Restored -> {
                    val msg = if (status.skippedAppsCount > 0) {
                        pluralStringResource(
                            R.plurals.settings_backup_status_restored_skipped,
                            status.skippedAppsCount,
                            status.skippedAppsCount,
                        )
                    } else {
                        stringResource(R.string.settings_backup_status_restored)
                    }
                    BackupStatusChip(message = msg, isOk = true)
                }

                BackupStatus.InvalidFile -> BackupStatusChip(
                    message = stringResource(R.string.settings_backup_error_invalid),
                    isOk = false,
                )

                is BackupStatus.UnsupportedVersion -> BackupStatusChip(
                    message = stringResource(R.string.settings_backup_error_version, status.version),
                    isOk = false,
                )

                BackupStatus.IoError -> BackupStatusChip(
                    message = stringResource(R.string.settings_backup_error_io),
                    isOk = false,
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }

    backupState.pendingRestore?.let { summary ->
        val baseBody = stringResource(
            R.string.settings_backup_confirm_body,
            summary.appsCount,
            summary.widgetsCount,
        )
        val fullBody = if (summary.skippedAppsCount > 0) {
            baseBody + "\n\n" + pluralStringResource(
                R.plurals.settings_backup_confirm_skipped,
                summary.skippedAppsCount,
                summary.skippedAppsCount,
            )
        } else {
            baseBody
        }

        AlertDialog(
            onDismissRequest = onCancelRestore,
            containerColor = colors.yuzey2,
            titleContentColor = colors.yazi,
            textContentColor = colors.yazi2,
            title = {
                Text(
                    text = stringResource(R.string.settings_backup_confirm_title),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = { Text(text = fullBody) },
            confirmButton = {
                TextButton(onClick = onConfirmRestore) {
                    Text(
                        text = stringResource(R.string.settings_backup_confirm_action),
                        color = colors.vurgu,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRestore) {
                    Text(
                        text = stringResource(R.string.settings_cancel),
                        color = colors.yazi2,
                    )
                }
            },
        )
    }
}

@Composable
private fun BackupStatusChip(
    message: String,
    isOk: Boolean,
) {
    val colors = RubyTheme.colors
    val tint = if (isOk) colors.durumTamam else colors.durumBekliyor
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tint.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, tint.copy(alpha = 0.4f)), shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = if (isOk) RubyIcons.Check else RubyIcons.Warning,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = message,
            fontSize = 13.sp,
            color = colors.yazi,
            modifier = Modifier.weight(1f),
        )
    }
}

// ---------------------------------------------------------------------------
// 6. Hidden apps sub-page / Gizli uygulamalar alt sayfası
// ---------------------------------------------------------------------------

/**
 * A–Z list of every installed app with icon, name and switch to hide from drawer and search.
 * Uses LazyColumn with grouped card corners so large app lists scroll smoothly at 120 Hz.
 *
 * Çekmeceden ve aramadan gizlemek için tüm kurulu uygulamaların A–Z listesi (simge + ad + anahtar).
 * Büyük listelerin 120 Hz'de akıcı kayması için gruplu kart köşeli LazyColumn kullanır.
 */
@Composable
fun HiddenAppsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_hidden_apps),
            onBack = onBack,
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = 8.dp,
                bottom = 24.dp + navBottom,
            ),
        ) {
            itemsIndexed(
                items = state.allApps,
                key = { _, entry -> entry.key.id },
                contentType = { _, _ -> "hidden_app_row" },
            ) { index, entry ->
                val isFirst = index == 0
                val isLast = index == state.allApps.lastIndex
                val shape = RoundedCornerShape(
                    topStart = if (isFirst) 24.dp else 0.dp,
                    topEnd = if (isFirst) 24.dp else 0.dp,
                    bottomStart = if (isLast) 24.dp else 0.dp,
                    bottomEnd = if (isLast) 24.dp else 0.dp,
                )
                val isHidden = entry.key.id in state.settings.hiddenApps

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .background(colors.yuzey2),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .clickable(role = Role.Switch) {
                                haptics.tick()
                                viewModel.onEvent(SettingsEvent.SetAppHidden(entry.key.id, !isHidden))
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIconBadge(
                            key = entry.key,
                            themed = state.settings.themedIcons,
                            size = 40.dp,
                            iconShape = state.settings.iconShape,
                        )
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = entry.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.yazi,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(12.dp))
                        RubySwitch(
                            checked = isHidden,
                            onCheckedChange = { checked ->
                                viewModel.onEvent(SettingsEvent.SetAppHidden(entry.key.id, checked))
                            },
                        )
                    }
                    if (!isLast) {
                        SettingsRowDivider()
                    }
                }
            }
        }
    }
}

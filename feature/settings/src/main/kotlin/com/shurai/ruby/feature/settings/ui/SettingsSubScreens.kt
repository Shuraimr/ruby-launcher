// Settings v2 sub-screens: Grid, Gestures (+ stateless GesturesContent), Search (merged sources + engine),
// Updates, Backup & restore (+ stateless BackupContent), and Hidden apps.
// Ayarlar v2 alt ekranları: Izgara, Hareketler (+ durumsuz GesturesContent), Arama (birleşik kaynaklar + motor),
// Güncellemeler, Yedekle ve geri yükle (+ durumsuz BackupContent) ve Gizli uygulamalar.
package com.shurai.ruby.feature.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.NetworkNoticeSheet
import com.shurai.ruby.core.designsystem.component.RubySwitch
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
                iconCornerPercent = state.settings.iconCornerPercent,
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
    iconCornerPercent: Int,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val shape = corners.shape(22.dp)
    val cellShape = iconShape.toComposeShape(iconCornerPercent)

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
                .clip(corners.pill)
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
// 3. Search sub-page (Sources w/ drag reorder, Web, Files, Behaviour, History)
//    Arama alt sayfası (Sürüklenebilir kaynaklar, İnternet, Dosyalar, Davranış, Geçmiş)
// ---------------------------------------------------------------------------

@Composable
fun SearchSettingsScreen(
    onBack: () -> Unit,
    refreshSignal: Int = 0,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val mediaPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        viewModel.onEvent(SettingsEvent.RefreshFilePermissions)
    }

    LaunchedEffect(refreshSignal) {
        if (refreshSignal > 0) {
            viewModel.onEvent(SettingsEvent.RefreshFilePermissions)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onEvent(SettingsEvent.RefreshFilePermissions)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    SearchSettingsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onRequestMediaPermissions = {
            mediaPermissionLauncher.launch(viewModel.requiredMediaPermissions())
        },
        modifier = modifier,
    )
}

/**
 * Pure stateless Search settings page for preview and screenshot testing (Figma S6–S7).
 * Önizleme ve ekran görüntüsü testleri için saf durumsuz Arama ayarları sayfası (Figma S6–S7).
 */
@Composable
fun SearchSettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit = {},
    onRequestMediaPermissions: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val density = LocalDensity.current
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showSuggestionsNotice by remember { mutableStateOf(false) }

    // Draft order held locally while dragging a handle so swaps stay 60/120 Hz and commit once on drop.
    // Tutamaç sürüklenirken taslak sıra yerelde tutulur; bırakınca DataStore'a tek seferde yazılır.
    var draftOrder by remember(state.settings.searchProviderOrder) {
        mutableStateOf(state.settings.searchProviderOrder)
    }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val rowStepPx = with(density) { 64.dp.toPx() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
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
                    .verticalScroll(scrollState, enabled = draggedId == null)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // 1. Sources (drag handle to reorder, toggle switch; Apps always on; Files shows permission status).
                // 1. Kaynaklar (tutamaçla sürükle-sırala, anahtar; Uygulamalar hep açık; Dosyalar izin durumunu söyler).
                Column(modifier = Modifier.fillMaxWidth()) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_search_sources))
                    SettingsGroupCard {
                        draftOrder.forEachIndexed { index, providerId ->
                            key(providerId) {
                                val isApps = providerId == SearchProviderIds.APPS
                                val isFiles = providerId == SearchProviderIds.FILES
                                val enabled = isApps || providerId !in state.settings.disabledSearchProviders
                                val isDragged = draggedId == providerId
                                val providerLabel = stringResource(searchProviderLabelRes(providerId))

                                val subtitle: String? = when {
                                    isApps -> stringResource(R.string.settings_search_source_apps_always_on)
                                    isFiles && state.filePermission.hasAllFilesAccess ->
                                        stringResource(R.string.settings_search_files_status_all)
                                    isFiles && state.filePermission.hasMediaPermission ->
                                        stringResource(R.string.settings_search_files_status_media)
                                    isFiles -> stringResource(R.string.settings_search_files_status_none)
                                    else -> null
                                }
                                val subtitleStatus = when {
                                    !isFiles -> RowStatus.NEUTRAL
                                    state.filePermission.hasAllFilesAccess -> RowStatus.OK
                                    else -> RowStatus.PENDING
                                }
                                val rowClick: (() -> Unit)? = when {
                                    isApps -> null
                                    isFiles && !state.filePermission.hasAnyFileAccess -> onRequestMediaPermissions
                                    isFiles && !state.filePermission.hasAllFilesAccess -> {
                                        { onEvent(SettingsEvent.OpenAllFilesAccessSettings) }
                                    }
                                    else -> {
                                        { onEvent(SettingsEvent.SetSearchProviderEnabled(providerId, !enabled)) }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 64.dp)
                                        .zIndex(if (isDragged) 2f else 0f)
                                        .graphicsLayer {
                                            if (isDragged) {
                                                translationY = dragOffsetY
                                                scaleX = 1.015f
                                                scaleY = 1.015f
                                            }
                                        }
                                        .background(if (isDragged) colors.yuzey3 else Color.Transparent)
                                        .then(
                                            if (rowClick != null) {
                                                Modifier.clickable(role = Role.Button) {
                                                    haptics.tick()
                                                    rowClick()
                                                }
                                            } else {
                                                Modifier
                                            },
                                        )
                                        .padding(start = 6.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .pointerInput(providerId, rowStepPx) {
                                                detectVerticalDragGestures(
                                                    onDragStart = {
                                                        draggedId = providerId
                                                        dragOffsetY = 0f
                                                        haptics.tick()
                                                    },
                                                    onVerticalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragOffsetY += dragAmount
                                                        val currentIdx = draftOrder.indexOf(providerId)
                                                        if (currentIdx >= 0) {
                                                            if (dragOffsetY > rowStepPx * 0.55f && currentIdx < draftOrder.lastIndex) {
                                                                val updated = draftOrder.toMutableList()
                                                                val moved = updated.removeAt(currentIdx)
                                                                updated.add(currentIdx + 1, moved)
                                                                draftOrder = updated
                                                                dragOffsetY -= rowStepPx
                                                                haptics.tick()
                                                            } else if (dragOffsetY < -rowStepPx * 0.55f && currentIdx > 0) {
                                                                val updated = draftOrder.toMutableList()
                                                                val moved = updated.removeAt(currentIdx)
                                                                updated.add(currentIdx - 1, moved)
                                                                draftOrder = updated
                                                                dragOffsetY += rowStepPx
                                                                haptics.tick()
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        val finalOrder = draftOrder
                                                        draggedId = null
                                                        dragOffsetY = 0f
                                                        onEvent(SettingsEvent.SetSearchProviderOrder(finalOrder))
                                                    },
                                                    onDragCancel = {
                                                        draftOrder = state.settings.searchProviderOrder
                                                        draggedId = null
                                                        dragOffsetY = 0f
                                                    },
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = RubyIcons.DragIndicator,
                                            contentDescription = stringResource(
                                                R.string.settings_search_drag_handle_cd,
                                                providerLabel,
                                            ),
                                            tint = if (isDragged) colors.vurgu else colors.yazi2,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = providerLabel,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.yazi,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (subtitle != null) {
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = subtitle,
                                                fontSize = 13.sp,
                                                color = when (subtitleStatus) {
                                                    RowStatus.OK -> colors.durumTamam
                                                    RowStatus.PENDING -> colors.durumBekliyor
                                                    RowStatus.ACCENT -> colors.vurgu
                                                    RowStatus.NEUTRAL -> colors.yazi2
                                                },
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    RubySwitch(
                                        checked = enabled,
                                        enabled = !isApps,
                                        onCheckedChange = if (isApps) {
                                            null
                                        } else {
                                            { checked ->
                                                onEvent(SettingsEvent.SetSearchProviderEnabled(providerId, checked))
                                            }
                                        },
                                    )
                                }
                                if (index < draftOrder.lastIndex) {
                                    SettingsRowDivider(insetStart = false)
                                }
                            }
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_search_sources_hint),
                        fontSize = 12.sp,
                        color = colors.yazi2,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp),
                    )
                }

                // 2. Web: engine radio selection + search suggestions toggle.
                // 2. İnternet: arama motoru seçimi + arama önerileri anahtarı.
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_search_section_web))
                    RadioGroupCard(
                        options = WebSearchEngine.entries.map { engine ->
                            RadioOption(value = engine, title = stringResource(webSearchEngineLabelRes(engine)))
                        },
                        selected = state.settings.webSearchEngine,
                        onSelect = { onEvent(SettingsEvent.SetWebSearchEngine(it)) },
                    )
                    SettingsGroupCard {
                        val toggleSuggestions = { desired: Boolean ->
                            if (desired && !state.settings.networkSearchSuggestionsNoticed) {
                                showSuggestionsNotice = true
                            } else {
                                onEvent(SettingsEvent.SetSearchWebSuggestions(desired))
                            }
                        }
                        SettingsRow(
                            icon = RubyIcons.Public,
                            title = stringResource(R.string.settings_search_web_suggestions),
                            subtitle = stringResource(R.string.settings_search_web_suggestions_sub),
                            role = Role.Switch,
                            onClick = { toggleSuggestions(!state.settings.searchWebSuggestions) },
                            trailing = {
                                RubySwitch(
                                    checked = state.settings.searchWebSuggestions,
                                    onCheckedChange = toggleSuggestions,
                                )
                            },
                        )
                    }
                }

                // 3. Files: All files access row + Show recent files switch.
                // 3. Dosyalar: Tüm dosyalara erişim satırı + Son açılan dosyaları göster anahtarı.
                SettingsSection(title = stringResource(R.string.settings_search_section_files)) {
                    SettingsRow(
                        icon = RubyIcons.Folder,
                        title = stringResource(R.string.settings_search_all_files_access),
                        subtitle = stringResource(
                            if (state.filePermission.hasAllFilesAccess) {
                                R.string.settings_search_all_files_on
                            } else {
                                R.string.settings_search_all_files_off
                            },
                        ),
                        status = if (state.filePermission.hasAllFilesAccess) RowStatus.OK else RowStatus.PENDING,
                        onClick = { onEvent(SettingsEvent.OpenAllFilesAccessSettings) },
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()
                    SettingsRow(
                        icon = RubyIcons.InsertDriveFile,
                        title = stringResource(R.string.settings_search_recent_files),
                        subtitle = stringResource(R.string.settings_search_recent_files_sub),
                        role = Role.Switch,
                        onClick = {
                            onEvent(SettingsEvent.SetSearchShowRecentFiles(!state.settings.searchShowRecentFiles))
                        },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.searchShowRecentFiles,
                                onCheckedChange = { onEvent(SettingsEvent.SetSearchShowRecentFiles(it)) },
                            )
                        },
                    )
                }

                // 4. Behaviour: auto keyboard, Enter opens best match, live motion.
                // 4. Davranış: klavye kendiliğinden açılsın, Enter en iyi eşleşmeyi açsın, canlı hareket.
                SettingsSection(title = stringResource(R.string.settings_search_section_behavior)) {
                    SettingsRow(
                        icon = null,
                        title = stringResource(R.string.settings_search_auto_keyboard),
                        role = Role.Switch,
                        onClick = {
                            onEvent(SettingsEvent.SetSearchAutoKeyboard(!state.settings.searchAutoKeyboard))
                        },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.searchAutoKeyboard,
                                onCheckedChange = { onEvent(SettingsEvent.SetSearchAutoKeyboard(it)) },
                            )
                        },
                    )
                    SettingsRowDivider(insetStart = false)
                    SettingsRow(
                        icon = null,
                        title = stringResource(R.string.settings_search_enter_opens_top),
                        role = Role.Switch,
                        onClick = {
                            onEvent(SettingsEvent.SetSearchEnterOpensTop(!state.settings.searchEnterOpensTop))
                        },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.searchEnterOpensTop,
                                onCheckedChange = { onEvent(SettingsEvent.SetSearchEnterOpensTop(it)) },
                            )
                        },
                    )
                    SettingsRowDivider(insetStart = false)
                    SettingsRow(
                        icon = null,
                        title = stringResource(R.string.settings_search_live_motion),
                        subtitle = stringResource(R.string.settings_search_live_motion_sub),
                        role = Role.Switch,
                        onClick = {
                            onEvent(SettingsEvent.SetSearchLiveMotion(!state.settings.searchLiveMotion))
                        },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.searchLiveMotion,
                                onCheckedChange = { onEvent(SettingsEvent.SetSearchLiveMotion(it)) },
                            )
                        },
                    )
                }

                // 5. History: save recent searches + clear history with confirmation dialog.
                // 5. Geçmiş: son aramaları kaydet + onaylı geçmişi temizle.
                SettingsSection(title = stringResource(R.string.settings_search_section_history)) {
                    SettingsRow(
                        icon = RubyIcons.History,
                        title = stringResource(R.string.settings_search_save_history),
                        role = Role.Switch,
                        onClick = {
                            onEvent(SettingsEvent.SetSearchSaveHistory(!state.settings.searchSaveHistory))
                        },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.searchSaveHistory,
                                onCheckedChange = { onEvent(SettingsEvent.SetSearchSaveHistory(it)) },
                            )
                        },
                    )
                    SettingsRowDivider()
                    val historySub = if (state.recentSearchCount == 0) {
                        stringResource(R.string.settings_search_history_empty)
                    } else {
                        pluralStringResource(
                            R.plurals.settings_search_history_count,
                            state.recentSearchCount,
                            state.recentSearchCount,
                        )
                    }
                    SettingsRow(
                        icon = RubyIcons.Delete,
                        title = stringResource(R.string.settings_search_clear_history),
                        subtitle = historySub,
                        titleColor = if (state.recentSearchCount > 0) colors.kritik else colors.yazi2,
                        iconTint = if (state.recentSearchCount > 0) colors.kritik else colors.yazi2,
                        onClick = if (state.recentSearchCount > 0) {
                            { showClearHistoryDialog = true }
                        } else {
                            null
                        },
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }

        if (showClearHistoryDialog) {
            SettingsConfirmDialog(
                visible = true,
                title = stringResource(R.string.settings_search_clear_dialog_title),
                body = stringResource(R.string.settings_search_clear_dialog_body),
                confirmLabel = stringResource(R.string.settings_search_clear_dialog_confirm),
                dismissLabel = stringResource(R.string.settings_cancel),
                destructive = true,
                onConfirm = {
                    showClearHistoryDialog = false
                    onEvent(SettingsEvent.ClearSearchHistory)
                },
                onDismiss = { showClearHistoryDialog = false },
            )
        }

        // H5: one-time notice before enabling web search autocomplete suggestions.
        // H5: arama önerilerini ilk kez açarken internet bildirimi göster.
        NetworkNoticeSheet(
            visible = showSuggestionsNotice,
            bodyText = stringResource(DesignR.string.network_notice_search_body),
            onContinue = {
                showSuggestionsNotice = false
                onEvent(SettingsEvent.ConfirmSearchSuggestionsNotice)
            },
            onDismiss = { showSuggestionsNotice = false },
        )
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
            .clip(RubyTheme.corners.pill)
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
    val shape = RubyTheme.corners.shape(18.dp)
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
                val shape = RubyTheme.corners.shape(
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
                            style = state.settings.iconStyle,
                            cornerPercent = state.settings.iconCornerPercent,
                            iconShape = state.settings.iconShape,
                            size = 40.dp,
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

// ---------------------------------------------------------------------------
// 7. Privacy sub-page (H5: Features using the internet)
//    Gizlilik alt sayfası (H5: İnternete çıkan özellikler)
// ---------------------------------------------------------------------------

private enum class PrivacyNoticeFeature {
    WEATHER,
    SEARCH_SUGGESTIONS,
}

@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    PrivacyContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Stateless Privacy settings screen (H5) exposed publicly for deterministic screenshot testing (110).
 * Kararlı ekran görüntüsü testleri (110) için herkese açık durumsuz Gizlilik ayarları ekranı (H5).
 */
@Composable
fun PrivacyContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    var pendingNotice by remember { mutableStateOf<PrivacyNoticeFeature?>(null) }

    val toggleWeather = { desired: Boolean ->
        if (desired && !state.settings.networkWeatherNoticed) {
            pendingNotice = PrivacyNoticeFeature.WEATHER
        } else {
            onEvent(SettingsEvent.SetNetworkWeatherEnabled(desired))
        }
    }
    val toggleSuggestions = { desired: Boolean ->
        if (desired && !state.settings.networkSearchSuggestionsNoticed) {
            pendingNotice = PrivacyNoticeFeature.SEARCH_SUGGESTIONS
        } else {
            onEvent(SettingsEvent.SetSearchWebSuggestions(desired))
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            SettingsTopBar(
                title = stringResource(R.string.settings_privacy),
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
                SettingsSection(title = stringResource(R.string.settings_privacy_network_section)) {
                    SettingsRow(
                        icon = RubyIcons.Cloud,
                        title = stringResource(R.string.settings_privacy_weather),
                        subtitle = stringResource(R.string.settings_privacy_weather_sub),
                        role = Role.Switch,
                        onClick = { toggleWeather(!state.settings.networkWeatherEnabled) },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.networkWeatherEnabled,
                                onCheckedChange = toggleWeather,
                            )
                        },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.Public,
                        title = stringResource(R.string.settings_privacy_search_suggestions),
                        subtitle = stringResource(R.string.settings_privacy_search_suggestions_sub),
                        role = Role.Switch,
                        onClick = { toggleSuggestions(!state.settings.searchWebSuggestions) },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.searchWebSuggestions,
                                onCheckedChange = toggleSuggestions,
                            )
                        },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.SystemUpdate,
                        title = stringResource(R.string.settings_privacy_updates),
                        subtitle = stringResource(R.string.settings_privacy_updates_sub),
                        role = Role.Switch,
                        onClick = {
                            onEvent(SettingsEvent.SetNetworkUpdatesEnabled(!state.settings.networkUpdatesEnabled))
                        },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.networkUpdatesEnabled,
                                onCheckedChange = { onEvent(SettingsEvent.SetNetworkUpdatesEnabled(it)) },
                            )
                        },
                    )
                }

                Text(
                    text = stringResource(R.string.settings_privacy_footer),
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )

                Spacer(Modifier.height(12.dp))
            }
        }

        val noticeBody = when (pendingNotice) {
            PrivacyNoticeFeature.WEATHER -> stringResource(DesignR.string.network_notice_weather_body)
            PrivacyNoticeFeature.SEARCH_SUGGESTIONS -> stringResource(DesignR.string.network_notice_search_body)
            null -> ""
        }
        NetworkNoticeSheet(
            visible = pendingNotice != null,
            bodyText = noticeBody,
            onContinue = {
                when (pendingNotice) {
                    PrivacyNoticeFeature.WEATHER -> onEvent(SettingsEvent.ConfirmWeatherNotice)
                    PrivacyNoticeFeature.SEARCH_SUGGESTIONS -> onEvent(SettingsEvent.ConfirmSearchSuggestionsNotice)
                    null -> Unit
                }
                pendingNotice = null
            },
            onDismiss = { pendingNotice = null },
        )
    }
}

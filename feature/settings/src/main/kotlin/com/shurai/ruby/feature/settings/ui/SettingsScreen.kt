// SettingsScreen (ViewModel wrapper) + stateless SettingsContent matching Figma "Ayarlar v2" (188:1750)
// and rubychat's Ben.svelte visual language.
// SettingsScreen (ViewModel sarmalayıcı) + Figma "Ayarlar v2" (188:1750) ve rubychat Ben.svelte
// dilinde durumsuz SettingsContent.
package com.shurai.ruby.feature.settings.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.RubyAnimatedPopup
import com.shurai.ruby.core.designsystem.component.RubyScrim
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.RubySwitch
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.DrawerSort
import com.shurai.ruby.core.model.HapticsLevel
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.core.update.UpdateUiModel
import com.shurai.ruby.feature.settings.R
import com.shurai.ruby.feature.settings.vm.SettingsEvent
import com.shurai.ruby.feature.settings.vm.SettingsUiState
import com.shurai.ruby.feature.settings.vm.SettingsViewModel
import org.koin.androidx.compose.koinViewModel

private const val GITHUB_REPO_URL = "https://github.com/Shuraimr/ruby-launcher"
private const val GITHUB_RELEASES_URL = "https://github.com/Shuraimr/ruby-launcher/releases"

private enum class ActivePickerSheet {
    DRAWER_SORT,
    HAPTICS,
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenWallpaperStyle: () -> Unit,
    onOpenGrid: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenHiddenApps: () -> Unit,
    onOpenGestures: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenBackup: () -> Unit,
    onRequestDefaultHome: () -> Unit,
    refreshDefaultHomeSignal: Int,
    modifier: Modifier = Modifier,
    onOpenUiStyle: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    viewModel: SettingsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.onEvent(SettingsEvent.AutoCheckUpdates)
    }

    LaunchedEffect(refreshDefaultHomeSignal) {
        if (refreshDefaultHomeSignal > 0) {
            viewModel.onEvent(SettingsEvent.RefreshDefaultHome)
        }
    }

    SettingsContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        onOpenWallpaperStyle = onOpenWallpaperStyle,
        onOpenUiStyle = onOpenUiStyle,
        onOpenGrid = onOpenGrid,
        onOpenWidgets = onOpenWidgets,
        onOpenHiddenApps = onOpenHiddenApps,
        onOpenGestures = onOpenGestures,
        onOpenSearch = onOpenSearch,
        onOpenPrivacy = onOpenPrivacy,
        onOpenUpdates = onOpenUpdates,
        onOpenBackup = onOpenBackup,
        onRequestDefaultHome = onRequestDefaultHome,
        modifier = modifier,
    )
}

/**
 * Pure stateless Settings v2 screen for direct preview and deterministic screenshot testing.
 * Doğrudan önizleme ve kararlı ekran görüntüsü testleri için saf durumsuz Ayarlar v2 ekranı.
 */
@Composable
fun SettingsContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit = {},
    onOpenWallpaperStyle: () -> Unit = {},
    onOpenUiStyle: () -> Unit = {},
    onOpenGrid: () -> Unit = {},
    onOpenWidgets: () -> Unit = {},
    onOpenHiddenApps: () -> Unit = {},
    onOpenGestures: () -> Unit = {},
    onOpenSearch: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenUpdates: () -> Unit = {},
    onOpenBackup: () -> Unit = {},
    onRequestDefaultHome: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    var activePicker by remember { mutableStateOf<ActivePickerSheet?>(null) }
    var showResetLayoutDialog by remember { mutableStateOf(false) }
    var resetDialogMounted by remember { mutableStateOf(false) }
    if (showResetLayoutDialog) resetDialogMounted = true

    BackHandler(enabled = activePicker != null || showResetLayoutDialog) {
        if (showResetLayoutDialog) {
            showResetLayoutDialog = false
        } else {
            activePicker = null
        }
    }

    RubySurface(
        modifier = modifier.fillMaxSize(),
        role = SurfaceRole.FULL_SCREEN,
        shape = RectangleShape,
        color = colors.yuzey1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            SettingsTopBar(
                title = stringResource(R.string.settings_title),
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
                // 1. Hero card: Appearance (live preview 64×112 + two summary lines) + UI style entry row.
                // 1. Görünüm kartı (canlı önizleme 64×112 + iki özet satırı) ve hemen altında Arayüz stili.
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppearanceHeroCard(
                        settings = state.settings,
                        systemWallpaperColors = state.systemWallpaperColors,
                        onClick = onOpenWallpaperStyle,
                    )
                    val uiStyleSummary = stringResource(
                        R.string.settings_ui_style_summary,
                        stringResource(uiStyleLabelRes(state.settings.uiStyle)),
                        stringResource(uiDensityLabelRes(state.settings.density)),
                        stringResource(
                            if (state.settings.backgroundBlurEnabled && state.settings.backgroundBlur > 0) {
                                R.string.settings_ui_style_blur_on
                            } else {
                                R.string.settings_ui_style_blur_off
                            },
                        ),
                    )
                    SettingsGroupCard {
                        SettingsRow(
                            icon = RubyIcons.Tune,
                            title = stringResource(R.string.settings_ui_style),
                            subtitle = uiStyleSummary,
                            onClick = onOpenUiStyle,
                            trailing = { SettingsChevron() },
                        )
                    }
                }

                // 2. Home screen / Ana ekran
                SettingsSection(title = stringResource(R.string.settings_section_home)) {
                    SettingsRow(
                        icon = RubyIcons.GridView,
                        title = stringResource(R.string.settings_grid),
                        subtitle = stringResource(
                            R.string.settings_grid_value,
                            state.settings.gridColumns,
                            state.settings.gridRows,
                        ),
                        onClick = onOpenGrid,
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    val widgetsSummary = if (state.placedWidgets.isEmpty()) {
                        stringResource(R.string.settings_widgets_none)
                    } else {
                        val names = state.placedWidgets
                            .map { stringResource(widgetKindLabelRes(it)) }
                            .distinct()
                            .joinToString(", ")
                        stringResource(R.string.settings_widgets_summary, state.placedWidgets.size, names)
                    }
                    SettingsRow(
                        icon = RubyIcons.Widgets,
                        title = stringResource(R.string.settings_widgets),
                        subtitle = widgetsSummary,
                        onClick = onOpenWidgets,
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.Lock,
                        title = stringResource(R.string.settings_lock_layout),
                        subtitle = stringResource(R.string.settings_lock_layout_summary),
                        role = Role.Switch,
                        onClick = { onEvent(SettingsEvent.SetLayoutLocked(!state.settings.layoutLocked)) },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.layoutLocked,
                                onCheckedChange = { onEvent(SettingsEvent.SetLayoutLocked(it)) },
                            )
                        },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.Restore,
                        title = stringResource(R.string.settings_reset_default_layout),
                        subtitle = stringResource(R.string.settings_reset_default_layout_summary),
                        onClick = { showResetLayoutDialog = true },
                        trailing = { SettingsChevron() },
                    )
                }

                // 3. Drawer / Çekmece
                SettingsSection(title = stringResource(R.string.settings_section_drawer)) {
                    SettingsRow(
                        icon = RubyIcons.Sort,
                        title = stringResource(R.string.settings_drawer_sort),
                        subtitle = stringResource(drawerSortLabelRes(state.settings.drawerSort)),
                        onClick = { activePicker = ActivePickerSheet.DRAWER_SORT },
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.Star,
                        title = stringResource(R.string.settings_drawer_frequent),
                        subtitle = stringResource(R.string.settings_drawer_frequent_summary),
                        role = Role.Switch,
                        onClick = { onEvent(SettingsEvent.SetDrawerFrequent(!state.settings.drawerFrequent)) },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.drawerFrequent,
                                onCheckedChange = { onEvent(SettingsEvent.SetDrawerFrequent(it)) },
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
                        trailing = { SettingsChevron() },
                    )
                }

                // 4. Search & notifications / Arama ve bildirimler
                SettingsSection(title = stringResource(R.string.settings_section_search_notifications)) {
                    val enabledSourcesCount = SearchProviderIds.ALL.count {
                        it == SearchProviderIds.APPS || it !in state.settings.disabledSearchProviders
                    }
                    val engineLabel = stringResource(webSearchEngineLabelRes(state.settings.webSearchEngine))
                    SettingsRow(
                        icon = RubyIcons.Search,
                        title = stringResource(R.string.settings_search),
                        subtitle = stringResource(R.string.settings_search_summary, enabledSourcesCount, engineLabel),
                        onClick = onOpenSearch,
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    val notifDotsStatus = when {
                        !state.settings.notificationDots -> RowStatus.NEUTRAL
                        state.notificationListenerGranted -> RowStatus.OK
                        else -> RowStatus.PENDING
                    }
                    val notifDotsSubtitle = when {
                        !state.settings.notificationDots -> stringResource(R.string.settings_status_off)
                        state.notificationListenerGranted -> stringResource(R.string.settings_status_on)
                        else -> stringResource(R.string.settings_status_permission_needed)
                    }
                    SettingsRow(
                        icon = RubyIcons.Notifications,
                        title = stringResource(R.string.settings_notification_dots),
                        subtitle = notifDotsSubtitle,
                        status = notifDotsStatus,
                        role = Role.Switch,
                        onClick = {
                            if (state.settings.notificationDots && !state.notificationListenerGranted) {
                                onEvent(SettingsEvent.OpenNotificationListenerSettings)
                            } else {
                                onEvent(SettingsEvent.SetNotificationDots(!state.settings.notificationDots))
                            }
                        },
                        trailing = {
                            RubySwitch(
                                checked = state.settings.notificationDots,
                                onCheckedChange = { onEvent(SettingsEvent.SetNotificationDots(it)) },
                            )
                        },
                    )
                }

                // 5. Gestures & feel: one section, since a lone "Gestures" row under a "Gestures" header repeated itself.
                // Hareketler ve his: tek bölüm; "Hareketler" başlığı altında tek "Hareketler" satırı kendini tekrarlıyordu.
                SettingsSection(title = stringResource(R.string.settings_section_feel)) {
                    val lockNeedsPerm = state.settings.doubleTap == DoubleTapAction.LOCK_SCREEN &&
                        !state.lockServiceEnabled
                    val gesturesSubtitle = if (lockNeedsPerm) {
                        stringResource(R.string.settings_gestures_permission_needed)
                    } else {
                        stringResource(
                            R.string.settings_gestures_summary,
                            stringResource(swipeUpLabelRes(state.settings.swipeUp)),
                            stringResource(swipeDownLabelRes(state.settings.swipeDown)),
                        )
                    }
                    SettingsRow(
                        icon = RubyIcons.TouchApp,
                        title = stringResource(R.string.settings_gestures),
                        subtitle = gesturesSubtitle,
                        status = if (lockNeedsPerm) RowStatus.PENDING else RowStatus.NEUTRAL,
                        onClick = onOpenGestures,
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    // Animation speed moved to UI Style › Motion (Task 12) so it is not duplicated.
                    // Animasyon hızı tekrar etmemesi için Arayüz stili › Hareket grubuna taşındı (Görev 12).
                    SettingsRow(
                        icon = RubyIcons.Vibration,
                        title = stringResource(R.string.settings_haptics),
                        subtitle = stringResource(hapticsLevelLabelRes(state.settings.haptics)),
                        onClick = { activePicker = ActivePickerSheet.HAPTICS },
                        trailing = { SettingsChevron() },
                    )
                }

                // 7. System / Sistem
                SettingsSection(title = stringResource(R.string.settings_section_system)) {
                    val activeOnlineCount = listOf(
                        state.settings.networkWeatherEnabled,
                        state.settings.searchWebSuggestions,
                        state.settings.networkUpdatesEnabled,
                    ).count { it }
                    SettingsRow(
                        icon = RubyIcons.Shield,
                        title = stringResource(R.string.settings_privacy),
                        subtitle = stringResource(R.string.settings_privacy_summary, activeOnlineCount),
                        onClick = onOpenPrivacy,
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    val (updateSubtitle, updateStatus) = updateRowSummary(state.updateState, state.versionName)
                    SettingsRow(
                        icon = RubyIcons.SystemUpdate,
                        title = stringResource(R.string.settings_updates),
                        subtitle = updateSubtitle,
                        status = updateStatus,
                        onClick = onOpenUpdates,
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.Backup,
                        title = stringResource(R.string.settings_backup),
                        subtitle = stringResource(R.string.settings_backup_summary),
                        onClick = onOpenBackup,
                        trailing = { SettingsChevron() },
                    )
                    SettingsRowDivider()

                    SettingsRow(
                        icon = RubyIcons.Home,
                        title = stringResource(R.string.settings_default_home),
                        subtitle = stringResource(
                            if (state.isDefaultHome) {
                                R.string.settings_default_home_yes
                            } else {
                                R.string.settings_default_home_no
                            },
                        ),
                        status = if (state.isDefaultHome) RowStatus.OK else RowStatus.NEUTRAL,
                        onClick = onRequestDefaultHome,
                        trailing = { SettingsChevron() },
                    )
                }

                // 8. About card (rubychat Ben.svelte style) / Hakkında kartı
                AboutRubyCard(
                    versionName = state.versionName,
                    onReleaseNotes = { onEvent(SettingsEvent.OpenUrl(GITHUB_RELEASES_URL)) },
                    onGitHub = { onEvent(SettingsEvent.OpenUrl(GITHUB_REPO_URL)) },
                )

                Spacer(Modifier.height(12.dp))
            }
        }

        // In-tree radio picker sheets for 3-option settings. / 3 seçenekli ayarlar için ağaç içi radyo sayfaları.
        when (activePicker) {
            ActivePickerSheet.DRAWER_SORT -> SettingsPickerSheet(
                title = stringResource(R.string.settings_drawer_sort),
                options = DrawerSort.entries.map { sort ->
                    RadioOption(value = sort, title = stringResource(drawerSortLabelRes(sort)))
                },
                selected = state.settings.drawerSort,
                onSelect = { onEvent(SettingsEvent.SetDrawerSort(it)) },
                onDismiss = { activePicker = null },
            )

            ActivePickerSheet.HAPTICS -> SettingsPickerSheet(
                title = stringResource(R.string.settings_haptics),
                options = HapticsLevel.entries.map { level ->
                    RadioOption(value = level, title = stringResource(hapticsLevelLabelRes(level)))
                },
                selected = state.settings.haptics,
                onSelect = { level ->
                    // Preview the chosen feedback intensity immediately so the user feels the change.
                    // Kullanıcının farkı hemen hissetmesi için seçilen titreşim düzeyini anında dene.
                    haptics.confirm(overrideLevel = level)
                    onEvent(SettingsEvent.SetHaptics(level))
                },
                onDismiss = { activePicker = null },
            )

            null -> Unit
        }

        // Confirmation dialog for resetting home layout using 05a's RubyScrim + RubyAnimatedPopup.
        // 05a'nın RubyScrim + RubyAnimatedPopup bileşenleriyle varsayılan düzene dön onay iletişim kutusu.
        if (resetDialogMounted) {
            Box(modifier = Modifier.fillMaxSize()) {
                RubyScrim(
                    visible = showResetLayoutDialog,
                    onClick = { showResetLayoutDialog = false },
                    alpha = 0.55f,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    RubyAnimatedPopup(
                        visible = showResetLayoutDialog,
                        transformOrigin = TransformOrigin.Center,
                        onExitFinished = { if (!showResetLayoutDialog) resetDialogMounted = false },
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 340.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                            shape = RubyTheme.corners.shape(24.dp),
                            color = colors.yuzey2,
                            border = BorderStroke(1.dp, colors.kenar),
                            shadowElevation = 8.dp,
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = stringResource(R.string.settings_reset_default_layout),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.yazi,
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.settings_reset_default_dialog_body),
                                    fontSize = 14.sp,
                                    color = colors.yazi2,
                                )
                                Spacer(Modifier.height(20.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                                            .clip(RubyTheme.corners.pill)
                                            .clickable(role = Role.Button) {
                                                haptics.tick()
                                                showResetLayoutDialog = false
                                            }
                                            .padding(horizontal = 16.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_reset_default_dismiss),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.yazi2,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .defaultMinSize(minWidth = 72.dp, minHeight = 44.dp)
                                            .clip(RubyTheme.corners.pill)
                                            .background(colors.uyari.copy(alpha = 0.18f))
                                            .clickable(role = Role.Button) {
                                                haptics.confirm()
                                                showResetLayoutDialog = false
                                                onEvent(SettingsEvent.ResetHomeLayout)
                                            }
                                            .padding(horizontal = 18.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.settings_reset_default_confirm),
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.uyari,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppearanceHeroCard(
    settings: Settings,
    systemWallpaperColors: SystemWallpaperColors,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val wallpaperLabel = stringResource(
        when (settings.wallpaperKind) {
            WallpaperKind.RUBY -> R.string.settings_wallpaper_summary_ruby
            WallpaperKind.SYSTEM -> R.string.settings_wallpaper_summary_system
            WallpaperKind.PHOTO -> R.string.settings_wallpaper_summary_photo
        },
    )
    val colorLabel = if (settings.themePalette == ThemePalette.RUBY) {
        stringResource(colorSchemeLabelRes(settings.colorScheme))
    } else {
        stringResource(themePaletteLabelRes(settings.themePalette))
    }
    val themeLabel = stringResource(themeModeLabelRes(settings.themeMode))
    val primarySummary = stringResource(R.string.settings_hero_summary, wallpaperLabel, colorLabel, themeLabel)
    val secondarySummary = stringResource(
        R.string.settings_hero_summary_secondary,
        stringResource(fontLabelRes(settings.font)),
        stringResource(iconShapeHeroRes(settings.iconShape, settings.iconCornerPercent)),
    )
    val iconShape = settings.iconShape.toComposeShape(settings.iconCornerPercent)
    val previewFrameShape = corners.shape(14.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(corners.shape(24.dp))
            .background(colors.yuzey2)
            .clickable(role = Role.Button) {
                haptics.tick()
                onClick()
            }
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 64×112 live preview showing wallpaper + mini icon strip in the chosen icon shape.
            // Seçilen duvar kâğıdını ve simge şeklini gösteren 64×112 canlı önizleme.
            Box(
                modifier = Modifier
                    .size(width = 64.dp, height = 112.dp)
                    .clip(previewFrameShape)
                    .border(BorderStroke(1.dp, colors.kenar), previewFrameShape),
            ) {
                WallpaperKindPreview(
                    kind = settings.wallpaperKind,
                    photoVersion = settings.wallpaperPhotoVersion,
                    systemWallpaperColors = systemWallpaperColors,
                    adjustments = settings.wallpaperAdjustments(),
                    modifier = Modifier.fillMaxSize(),
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 7.dp)
                        .clip(corners.shape(8.dp))
                        .background(colors.yuzey1.copy(alpha = 0.92f))
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(iconShape)
                                .background(
                                    if (settings.iconStyle == IconStyle.ORIGINAL) colors.vurgu else colors.ton,
                                ),
                        )
                    }
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_wallpaper_style),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = primarySummary,
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = secondarySummary,
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            SettingsChevron()
        }
    }
}

@Composable
private fun AboutRubyCard(
    versionName: String,
    onReleaseNotes: () -> Unit,
    onGitHub: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val displayVersion = versionName.ifBlank { "0.2.0" }

    Column(modifier = Modifier.fillMaxWidth()) {
        SettingsGroupTitle(text = stringResource(R.string.settings_section_about))
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(corners.shape(24.dp))
                .background(colors.yuzey2)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // 48 dp mascot slot (currently renders the RUBY emblem inside a rounded yuzey1 tile).
                // 48 dp maskot yeri (şimdilik yuzey1 kutusunda RUBY simgesini gösterir).
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(corners.shape(12.dp))
                        .background(colors.yuzey1),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RubyIcons.Diamond,
                        contentDescription = null,
                        tint = colors.vurgu,
                        modifier = Modifier.size(28.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_about_title, displayVersion),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_about_subtitle),
                        fontSize = 13.sp,
                        color = colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.settings_about_weather_attribution),
                        fontSize = 12.sp,
                        color = colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Tonal "Release notes" button. / Tonlu "Sürüm notları" düğmesi.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(corners.pill)
                        .background(colors.ton)
                        .clickable(role = Role.Button) {
                            haptics.tick()
                            onReleaseNotes()
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.settings_about_release_notes),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.tonUstu,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Outlined "GitHub" button. / Çizgili "GitHub" düğmesi.
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 44.dp)
                        .clip(corners.pill)
                        .border(BorderStroke(1.dp, colors.kenar), corners.pill)
                        .clickable(role = Role.Button) {
                            haptics.tick()
                            onGitHub()
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.settings_about_github),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun updateRowSummary(
    updateState: UpdateUiModel,
    versionName: String,
): Pair<String, RowStatus> = when (updateState) {
    is UpdateUiModel.Available ->
        stringResource(R.string.settings_update_row_available, updateState.version.toString()) to RowStatus.ACCENT

    is UpdateUiModel.Ready ->
        stringResource(R.string.settings_update_row_ready, updateState.available.version.toString()) to RowStatus.ACCENT

    is UpdateUiModel.Downloading -> {
        val percent = updateState.progressPercent
        val text = when {
            updateState.verifying -> stringResource(R.string.settings_update_verifying)
            percent != null -> stringResource(R.string.settings_update_downloading_percent, percent)
            else -> stringResource(R.string.settings_update_downloading)
        }
        text to RowStatus.ACCENT
    }

    UpdateUiModel.UpToDate -> {
        val v = versionName.ifBlank { "0.2.0" }
        stringResource(R.string.settings_update_row_up_to_date, v) to RowStatus.OK
    }

    UpdateUiModel.Checking -> stringResource(R.string.settings_update_checking) to RowStatus.NEUTRAL

    is UpdateUiModel.Error -> stringResource(R.string.settings_update_error, updateErrorLabel(updateState.reason)) to RowStatus.PENDING

    UpdateUiModel.Idle -> versionName.ifBlank { stringResource(R.string.settings_update_action_check) } to RowStatus.NEUTRAL
}

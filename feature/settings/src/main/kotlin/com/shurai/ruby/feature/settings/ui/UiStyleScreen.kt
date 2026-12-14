// UiStyleScreen (ViewModel wrapper) + stateless UiStyleContent implementing the v10 DMS-inspired
// UI Style settings page (I1–I3): 150 dp scrolling live preview over real wallpaper with real
// RubySurface menu & widget, 7 grouped cards, shadow sheet, and reset-to-defaults button.
//
// UiStyleScreen (ViewModel sarmalayıcı) + v10 DMS tarzı Arayüz stili ayar sayfasını (I1–I3)
// uygulayan durumsuz UiStyleContent: gerçek duvar kâğıdı üstünde gerçek RubySurface menü ve widget
// gösteren 150 dp canlı önizleme, 7 grup, gölge alt sayfası ve varsayılanlara dön düğmesi.
package com.shurai.ruby.feature.settings.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.RubyBottomSheet
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.RubySwitch
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.RubyUiStyleOverride
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.designsystem.theme.resolveButtonColors
import com.shurai.ruby.core.designsystem.wallpaper.LocalBackdrop
import com.shurai.ruby.core.designsystem.wallpaper.createStaticBackdropState
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.feature.settings.R
import com.shurai.ruby.feature.settings.vm.UiStyleEvent
import com.shurai.ruby.feature.settings.vm.UiStyleUiState
import com.shurai.ruby.feature.settings.vm.UiStyleViewModel
import org.koin.androidx.compose.koinViewModel
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private enum class UiStyleSheet {
    SHADOW,
    BORDER_COLOR,
    BUTTON_COLOR,
}

@Composable
fun UiStyleScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: UiStyleViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    UiStyleContent(
        state = state,
        onEvent = viewModel::onEvent,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Stateless UI Style screen (I1–I3) for direct preview and deterministic Roborazzi screenshot tests.
 * Keeps a local draft [Settings] during slider drags so the 150 dp live preview and the page itself
 * update at 120 Hz without hitting DataStore until the finger lifts.
 *
 * Doğrudan önizleme ve kararlı Roborazzi ekran görüntüsü testleri için durumsuz Arayüz stili ekranı (I1–I3).
 * Kaydırıcı sürüklenirken DataStore'a yazmadan 150 dp canlı önizlemeyi ve sayfayı anında güncellemek
 * için yerel taslak [Settings] tutar; parmak kalkınca kaydeder.
 */
@Composable
fun UiStyleContent(
    state: UiStyleUiState,
    onEvent: (UiStyleEvent) -> Unit,
    onBack: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
) {
    var draft by remember(state.settings) { mutableStateOf(state.settings) }
    var activeSheet by remember { mutableStateOf<UiStyleSheet?>(null) }

    BackHandler(enabled = activeSheet != null) {
        activeSheet = null
    }

    RubyUiStyleOverride(settings = draft) {
        val colors = RubyTheme.colors
        val corners = RubyTheme.corners
        val surfaces = RubyTheme.surfaces
        val systemAnimEnabled = RubyTheme.systemAnimationsEnabled
        val haptics = rememberRubyHaptics()

        RubySurface(
            modifier = modifier.fillMaxSize(),
            role = SurfaceRole.FULL_SCREEN,
            shape = RectangleShape,
            color = colors.yuzey1,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.statusBars),
                ) {
                    SettingsTopBar(
                        title = stringResource(R.string.settings_ui_style),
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
                        // Top 150 dp live preview card (scrolls with page, never sticky).
                        // Sayfanın en üstünde 150 dp canlı önizleme kartı (sayfayla birlikte kayar).
                        UiStyleLivePreviewCard(
                            settings = draft,
                            systemWallpaperColors = state.systemWallpaperColors,
                        )

                        // 1. Görünüm / Appearance
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupTitle(text = stringResource(R.string.settings_ui_style_group_appearance))
                            DmsCardGroup {
                                DmsCardRow {
                                    RowHeader(title = stringResource(R.string.settings_ui_style_style))
                                    Spacer(Modifier.height(10.dp))
                                    DmsSegmentedSelector(
                                        options = UiStyle.entries.map { style ->
                                            style to stringResource(uiStyleLabelRes(style))
                                        },
                                        selected = draft.uiStyle,
                                        onSelect = { style ->
                                            draft = draft.copy(uiStyle = style)
                                            onEvent(UiStyleEvent.SetUiStyle(style))
                                        },
                                    )
                                }
                                DmsCardRow {
                                    RowHeader(title = stringResource(R.string.settings_ui_style_density))
                                    Spacer(Modifier.height(10.dp))
                                    DmsSegmentedSelector(
                                        options = UiDensity.entries.map { d ->
                                            d to stringResource(uiDensityLabelRes(d))
                                        },
                                        selected = draft.density,
                                        onSelect = { density ->
                                            draft = draft.copy(density = density)
                                            onEvent(UiStyleEvent.SetDensity(density))
                                        },
                                    )
                                }
                            }
                        }

                        // 2. Yüzeyler / Surfaces
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupTitle(text = stringResource(R.string.settings_ui_style_group_surfaces))
                            DmsCardGroup {
                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_surface_opacity),
                                        valuePill = stringResource(R.string.settings_percent_value, draft.surfaceOpacity),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.surfaceOpacity.toFloat(),
                                        defaultValue = Settings.DEFAULT_SURFACE_OPACITY.toFloat(),
                                        valueRange = Settings.MIN_SURFACE_OPACITY.toFloat()..Settings.MAX_SURFACE_OPACITY.toFloat(),
                                        step = 5f,
                                        onValueChange = { v -> draft = draft.copy(surfaceOpacity = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetSurfaceOpacity(draft.surfaceOpacity)) },
                                        onReset = {
                                            draft = draft.copy(surfaceOpacity = Settings.DEFAULT_SURFACE_OPACITY)
                                            onEvent(UiStyleEvent.SetSurfaceOpacity(Settings.DEFAULT_SURFACE_OPACITY))
                                        },
                                    )
                                }

                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_foreground_layers),
                                        subtitle = stringResource(R.string.settings_ui_style_foreground_layers_sub),
                                        valuePill = stringResource(R.string.settings_percent_value, draft.foregroundOpacity),
                                        trailing = {
                                            RubySwitch(
                                                checked = draft.foregroundLayersEnabled,
                                                onCheckedChange = { checked ->
                                                    draft = draft.copy(foregroundLayersEnabled = checked)
                                                    onEvent(UiStyleEvent.SetForegroundLayersEnabled(checked))
                                                },
                                            )
                                        },
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.foregroundOpacity.toFloat(),
                                        defaultValue = Settings.DEFAULT_FOREGROUND_OPACITY.toFloat(),
                                        valueRange = Settings.MIN_FOREGROUND_OPACITY.toFloat()..Settings.MAX_FOREGROUND_OPACITY.toFloat(),
                                        step = 5f,
                                        enabled = draft.foregroundLayersEnabled,
                                        onValueChange = { v -> draft = draft.copy(foregroundOpacity = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetForegroundOpacity(draft.foregroundOpacity)) },
                                        onReset = {
                                            draft = draft.copy(foregroundOpacity = Settings.DEFAULT_FOREGROUND_OPACITY)
                                            onEvent(UiStyleEvent.SetForegroundOpacity(Settings.DEFAULT_FOREGROUND_OPACITY))
                                        },
                                    )
                                }

                                DmsCardRow(
                                    onClick = {
                                        val next = !draft.layerOutline
                                        draft = draft.copy(layerOutline = next)
                                        onEvent(UiStyleEvent.SetLayerOutline(next))
                                    },
                                ) {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_layer_outline),
                                        subtitle = stringResource(R.string.settings_ui_style_layer_outline_sub),
                                        trailing = {
                                            RubySwitch(
                                                checked = draft.layerOutline,
                                                onCheckedChange = { checked ->
                                                    draft = draft.copy(layerOutline = checked)
                                                    onEvent(UiStyleEvent.SetLayerOutline(checked))
                                                },
                                            )
                                        },
                                    )
                                }
                            }
                        }

                        // 3. Kenarlık, bulanıklık ve gölge / Borders, blur & shadow
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupTitle(text = stringResource(R.string.settings_ui_style_group_effects))
                            DmsCardGroup {
                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_border),
                                        valuePill = String.format(Locale.getDefault(), "%.1f dp", draft.borderWidthDp),
                                        trailing = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                DmsDropdownPill(
                                                    dotColor = borderColorSwatch(draft.borderColor, colors),
                                                    enabled = draft.borderEnabled,
                                                    onClick = { activeSheet = UiStyleSheet.BORDER_COLOR },
                                                )
                                                RubySwitch(
                                                    checked = draft.borderEnabled,
                                                    onCheckedChange = { checked ->
                                                        draft = draft.copy(borderEnabled = checked)
                                                        onEvent(UiStyleEvent.SetBorderEnabled(checked))
                                                    },
                                                )
                                            }
                                        },
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.borderWidthDp,
                                        defaultValue = Settings.DEFAULT_BORDER_WIDTH_DP,
                                        valueRange = Settings.MIN_BORDER_WIDTH_DP..Settings.MAX_BORDER_WIDTH_DP,
                                        step = 0.5f,
                                        enabled = draft.borderEnabled,
                                        onValueChange = { v ->
                                            val snapped = (v * 2f).roundToInt() / 2f
                                            draft = draft.copy(borderWidthDp = snapped)
                                        },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetBorderWidthDp(draft.borderWidthDp)) },
                                        onReset = {
                                            draft = draft.copy(borderWidthDp = Settings.DEFAULT_BORDER_WIDTH_DP)
                                            onEvent(UiStyleEvent.SetBorderWidthDp(Settings.DEFAULT_BORDER_WIDTH_DP))
                                        },
                                    )
                                }

                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_background_blur),
                                        valuePill = draft.backgroundBlur.toString(),
                                        trailing = {
                                            RubySwitch(
                                                checked = draft.backgroundBlurEnabled,
                                                onCheckedChange = { checked ->
                                                    draft = draft.copy(backgroundBlurEnabled = checked)
                                                    onEvent(UiStyleEvent.SetBackgroundBlurEnabled(checked))
                                                },
                                            )
                                        },
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.backgroundBlur.toFloat(),
                                        defaultValue = Settings.DEFAULT_BACKGROUND_BLUR.toFloat(),
                                        valueRange = Settings.MIN_BACKGROUND_BLUR.toFloat()..Settings.MAX_BACKGROUND_BLUR.toFloat(),
                                        step = 5f,
                                        enabled = draft.backgroundBlurEnabled,
                                        onValueChange = { v -> draft = draft.copy(backgroundBlur = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetBackgroundBlur(draft.backgroundBlur)) },
                                        onReset = {
                                            draft = draft.copy(backgroundBlur = Settings.DEFAULT_BACKGROUND_BLUR)
                                            onEvent(UiStyleEvent.SetBackgroundBlur(Settings.DEFAULT_BACKGROUND_BLUR))
                                        },
                                    )
                                }

                                // Shadow row: tap opens simple sheet (strength + Top/Top-left light direction).
                                // Gölge satırı: dokununca yoğunluk ve ışık yönü alt sayfasını açar.
                                DmsCardRow(onClick = { activeSheet = UiStyleSheet.SHADOW }) {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_shadow),
                                        subtitle = stringResource(R.string.settings_ui_style_shadow_sub),
                                        trailing = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                RubySwitch(
                                                    checked = draft.shadowEnabled,
                                                    onCheckedChange = { checked ->
                                                        draft = draft.copy(shadowEnabled = checked)
                                                        onEvent(UiStyleEvent.SetShadowEnabled(checked))
                                                    },
                                                )
                                                SettingsChevron()
                                            }
                                        },
                                    )
                                }
                            }
                        }

                        // 4. Köşeler / Corners (includes migrated App Icon Corners from Task 11).
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupTitle(text = stringResource(R.string.settings_ui_style_group_corners))
                            DmsCardGroup {
                                DmsCardRow {
                                    RowHeader(title = stringResource(R.string.settings_ui_style_corner_style))
                                    Spacer(Modifier.height(10.dp))
                                    DmsSegmentedSelector(
                                        options = CornerStyle.entries.map { style ->
                                            style to stringResource(cornerStyleLabelRes(style))
                                        },
                                        selected = draft.cornerStyle,
                                        onSelect = { style ->
                                            draft = draft.copy(cornerStyle = style)
                                            onEvent(UiStyleEvent.SetCornerStyle(style))
                                        },
                                    )
                                }

                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_corner_strength),
                                        subtitle = stringResource(R.string.settings_ui_style_corner_strength_sub),
                                        valuePill = draft.cornerStrength.toString(),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.cornerStrength.toFloat(),
                                        defaultValue = Settings.DEFAULT_CORNER_STRENGTH.toFloat(),
                                        valueRange = Settings.MIN_CORNER_STRENGTH.toFloat()..Settings.MAX_CORNER_STRENGTH.toFloat(),
                                        step = 5f,
                                        onValueChange = { v -> draft = draft.copy(cornerStrength = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetCornerStrength(draft.cornerStrength)) },
                                        onReset = {
                                            draft = draft.copy(cornerStrength = Settings.DEFAULT_CORNER_STRENGTH)
                                            onEvent(UiStyleEvent.SetCornerStrength(Settings.DEFAULT_CORNER_STRENGTH))
                                        },
                                    )
                                }

                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_icon_corners_title),
                                        subtitle = stringResource(R.string.settings_ui_style_icon_corners_sub),
                                        valuePill = stringResource(R.string.settings_percent_value, draft.iconCornerPercent),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.iconCornerPercent.toFloat(),
                                        defaultValue = Settings.DEFAULT_ICON_CORNER_PERCENT.toFloat(),
                                        valueRange = Settings.MIN_ICON_CORNER_PERCENT.toFloat()..Settings.MAX_ICON_CORNER_PERCENT.toFloat(),
                                        step = 2f,
                                        onValueChange = { v -> draft = draft.copy(iconCornerPercent = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetIconCornerPercent(draft.iconCornerPercent)) },
                                        onReset = {
                                            draft = draft.copy(iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT)
                                            onEvent(UiStyleEvent.SetIconCornerPercent(Settings.DEFAULT_ICON_CORNER_PERCENT))
                                        },
                                    )
                                }
                            }
                        }

                        // 5. Renkler / Colors
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupTitle(text = stringResource(R.string.settings_ui_style_group_colors))
                            DmsCardGroup {
                                DmsCardRow(onClick = { activeSheet = UiStyleSheet.BUTTON_COLOR }) {
                                    val (btnSwatch, _) = resolveButtonColors(colors, draft.buttonColor)
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_button_color),
                                        trailing = {
                                            DmsDropdownPill(
                                                dotColor = btnSwatch,
                                                label = stringResource(buttonColorRoleLabelRes(draft.buttonColor)),
                                                onClick = { activeSheet = UiStyleSheet.BUTTON_COLOR },
                                            )
                                        },
                                    )
                                }

                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_container_saturation),
                                        subtitle = stringResource(R.string.settings_ui_style_container_saturation_sub),
                                        valuePill = stringResource(R.string.settings_percent_value, draft.containerSaturation),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.containerSaturation.toFloat(),
                                        defaultValue = Settings.DEFAULT_CONTAINER_SATURATION.toFloat(),
                                        valueRange = Settings.MIN_CONTAINER_SATURATION.toFloat()..Settings.MAX_CONTAINER_SATURATION.toFloat(),
                                        step = 10f,
                                        onValueChange = { v -> draft = draft.copy(containerSaturation = v.roundToInt()) },
                                        onValueChangeFinished = {
                                            onEvent(UiStyleEvent.SetContainerSaturation(draft.containerSaturation))
                                        },
                                        onReset = {
                                            draft = draft.copy(containerSaturation = Settings.DEFAULT_CONTAINER_SATURATION)
                                            onEvent(UiStyleEvent.SetContainerSaturation(Settings.DEFAULT_CONTAINER_SATURATION))
                                        },
                                    )
                                }
                            }
                        }

                        // 6. Menüler ve alt sayfalar / Menus & bottom sheets
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupTitle(text = stringResource(R.string.settings_ui_style_group_overlays))
                            DmsCardGroup {
                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_menu_opacity),
                                        valuePill = stringResource(R.string.settings_percent_value, draft.menuOpacity),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.menuOpacity.toFloat(),
                                        defaultValue = Settings.DEFAULT_MENU_OPACITY.toFloat(),
                                        valueRange = Settings.MIN_MENU_OPACITY.toFloat()..Settings.MAX_MENU_OPACITY.toFloat(),
                                        step = 5f,
                                        onValueChange = { v -> draft = draft.copy(menuOpacity = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetMenuOpacity(draft.menuOpacity)) },
                                        onReset = {
                                            draft = draft.copy(menuOpacity = Settings.DEFAULT_MENU_OPACITY)
                                            onEvent(UiStyleEvent.SetMenuOpacity(Settings.DEFAULT_MENU_OPACITY))
                                        },
                                    )
                                }

                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_sheet_opacity),
                                        valuePill = stringResource(R.string.settings_percent_value, draft.sheetOpacity),
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.sheetOpacity.toFloat(),
                                        defaultValue = Settings.DEFAULT_SHEET_OPACITY.toFloat(),
                                        valueRange = Settings.MIN_SHEET_OPACITY.toFloat()..Settings.MAX_SHEET_OPACITY.toFloat(),
                                        step = 5f,
                                        onValueChange = { v -> draft = draft.copy(sheetOpacity = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetSheetOpacity(draft.sheetOpacity)) },
                                        onReset = {
                                            draft = draft.copy(sheetOpacity = Settings.DEFAULT_SHEET_OPACITY)
                                            onEvent(UiStyleEvent.SetSheetOpacity(Settings.DEFAULT_SHEET_OPACITY))
                                        },
                                    )
                                }

                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_ui_style_scrim),
                                        valuePill = stringResource(R.string.settings_percent_value, draft.scrimAmount),
                                        trailing = {
                                            RubySwitch(
                                                checked = draft.scrimEnabled,
                                                onCheckedChange = { checked ->
                                                    draft = draft.copy(scrimEnabled = checked)
                                                    onEvent(UiStyleEvent.SetScrimEnabled(checked))
                                                },
                                            )
                                        },
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    DmsStepperSlider(
                                        value = draft.scrimAmount.toFloat(),
                                        defaultValue = Settings.DEFAULT_SCRIM_AMOUNT.toFloat(),
                                        valueRange = Settings.MIN_SCRIM_AMOUNT.toFloat()..Settings.MAX_SCRIM_AMOUNT.toFloat(),
                                        step = 5f,
                                        enabled = draft.scrimEnabled,
                                        onValueChange = { v -> draft = draft.copy(scrimAmount = v.roundToInt()) },
                                        onValueChangeFinished = { onEvent(UiStyleEvent.SetScrimAmount(draft.scrimAmount)) },
                                        onReset = {
                                            draft = draft.copy(scrimAmount = Settings.DEFAULT_SCRIM_AMOUNT)
                                            onEvent(UiStyleEvent.SetScrimAmount(Settings.DEFAULT_SCRIM_AMOUNT))
                                        },
                                    )
                                }
                            }
                        }

                        // 7. Hareket / Motion (moved here from Gestures & feel).
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SettingsGroupTitle(text = stringResource(R.string.settings_ui_style_group_motion))
                            DmsCardGroup {
                                DmsCardRow {
                                    RowHeader(
                                        title = stringResource(R.string.settings_animation_speed),
                                        subtitle = if (!systemAnimEnabled) {
                                            stringResource(R.string.settings_animation_system_off)
                                        } else {
                                            null
                                        },
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    DmsSegmentedSelector(
                                        options = AnimationSpeed.entries.map { speed ->
                                            speed to stringResource(animationSpeedLabelRes(speed))
                                        },
                                        selected = draft.animationSpeed,
                                        enabled = systemAnimEnabled,
                                        onSelect = { speed ->
                                            draft = draft.copy(animationSpeed = speed)
                                            onEvent(UiStyleEvent.SetAnimationSpeed(speed))
                                        },
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.settings_ui_style_perf_note),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = colors.yazi2,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                            )
                        }

                        // Bottom "Reset to defaults" button. / Sayfanın altında "Varsayılanlara dön" düğmesi.
                        val resetShape = corners.pill
                        val (resetBg, resetFg) = surfaces.buttonColors(colors)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp)
                                .defaultMinSize(minHeight = surfaces.rowMinHeight(48.dp))
                                .clip(resetShape)
                                .background(resetBg)
                                .clickable(role = Role.Button) {
                                    haptics.confirm()
                                    draft = draft.copy(
                                        uiStyle = UiStyle.EXPRESSIVE,
                                        density = UiDensity.COMFORTABLE,
                                        surfaceOpacity = Settings.DEFAULT_SURFACE_OPACITY,
                                        foregroundLayersEnabled = Settings.DEFAULT_FOREGROUND_LAYERS_ENABLED,
                                        foregroundOpacity = Settings.DEFAULT_FOREGROUND_OPACITY,
                                        layerOutline = Settings.DEFAULT_LAYER_OUTLINE,
                                        borderEnabled = Settings.DEFAULT_BORDER_ENABLED,
                                        borderColor = UiBorderColor.KENAR,
                                        borderWidthDp = Settings.DEFAULT_BORDER_WIDTH_DP,
                                        backgroundBlurEnabled = Settings.DEFAULT_BACKGROUND_BLUR_ENABLED,
                                        backgroundBlur = Settings.DEFAULT_BACKGROUND_BLUR,
                                        shadowEnabled = Settings.DEFAULT_SHADOW_ENABLED,
                                        shadowStrength = Settings.DEFAULT_SHADOW_STRENGTH,
                                        shadowDirection = ShadowDirection.TOP,
                                        cornerStyle = CornerStyle.MATERIAL,
                                        cornerStrength = Settings.DEFAULT_CORNER_STRENGTH,
                                        iconCornerPercent = Settings.DEFAULT_ICON_CORNER_PERCENT,
                                        buttonColor = ButtonColorRole.PRIMARY,
                                        containerSaturation = Settings.DEFAULT_CONTAINER_SATURATION,
                                        menuOpacity = Settings.DEFAULT_MENU_OPACITY,
                                        sheetOpacity = Settings.DEFAULT_SHEET_OPACITY,
                                        scrimEnabled = Settings.DEFAULT_SCRIM_ENABLED,
                                        scrimAmount = Settings.DEFAULT_SCRIM_AMOUNT,
                                        animationSpeed = AnimationSpeed.NORMAL,
                                    )
                                    onEvent(UiStyleEvent.ResetDefaults)
                                }
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_ui_style_reset_defaults),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = resetFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                    }
                }

                // Sheets for Shadow details, Border color, and Button color.
                // Gölge ayrıntıları, Kenarlık rengi ve Düğme rengi için alt sayfalar.
                when (activeSheet) {
                    UiStyleSheet.SHADOW -> ShadowSettingsSheet(
                        strength = draft.shadowStrength,
                        direction = draft.shadowDirection,
                        onStrengthChange = { v -> draft = draft.copy(shadowStrength = v) },
                        onStrengthCommit = { onEvent(UiStyleEvent.SetShadowStrength(draft.shadowStrength)) },
                        onDirectionSelect = { dir ->
                            draft = draft.copy(shadowDirection = dir)
                            onEvent(UiStyleEvent.SetShadowDirection(dir))
                        },
                        onDismiss = { activeSheet = null },
                    )

                    UiStyleSheet.BORDER_COLOR -> SettingsPickerSheet(
                        title = stringResource(R.string.settings_ui_style_border_color),
                        options = UiBorderColor.entries.map { bc ->
                            RadioOption(value = bc, title = stringResource(uiBorderColorLabelRes(bc)))
                        },
                        selected = draft.borderColor,
                        onSelect = { bc ->
                            draft = draft.copy(borderColor = bc)
                            onEvent(UiStyleEvent.SetBorderColor(bc))
                        },
                        onDismiss = { activeSheet = null },
                    )

                    UiStyleSheet.BUTTON_COLOR -> SettingsPickerSheet(
                        title = stringResource(R.string.settings_ui_style_button_color),
                        options = ButtonColorRole.entries.map { role ->
                            RadioOption(value = role, title = stringResource(buttonColorRoleLabelRes(role)))
                        },
                        selected = draft.buttonColor,
                        onSelect = { role ->
                            draft = draft.copy(buttonColor = role)
                            onEvent(UiStyleEvent.SetButtonColor(role))
                        },
                        onDismiss = { activeSheet = null },
                    )

                    null -> Unit
                }
            }
        }
    }
}

/**
 * 150 dp live preview card at the top of UI Style (I1): miniature copy of the real active wallpaper
 * with a real [RubySurface] menu and a real [RubySurface] widget rendered over its live pre-blurred
 * static backdrop so every slider updates it immediately.
 *
 * Arayüz stili üstündeki 150 dp canlı önizleme kartı (I1): etkin duvar kâğıdının küçültülmüş kopyası
 * üstünde canlı statik bulanıklıkla çizilen gerçek bir [RubySurface] menü ve gerçek bir [RubySurface] widget.
 */
@Composable
private fun UiStyleLivePreviewCard(
    settings: Settings,
    systemWallpaperColors: SystemWallpaperColors,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val surfaces = RubyTheme.surfaces
    val isDark = RubyTheme.isDark
    val context = LocalContext.current
    val photoFile = remember(context) { File(context.filesDir, WallpaperKind.PHOTO_PATH) }
    val adjustments = remember(settings) { settings.wallpaperAdjustments() }

    var previewBounds by remember { mutableStateOf(Rect.Zero) }
    val previewW = previewBounds.width.roundToInt()
    val previewH = previewBounds.height.roundToInt()

    val renderedPair = remember(
        settings.wallpaperKind,
        settings.wallpaperPhotoVersion,
        isDark,
        colors.zemin,
        colors.vurgu,
        adjustments,
        settings.backgroundBlurEnabled,
        settings.backgroundBlur,
        previewW,
        previewH,
    ) {
        if (!settings.backgroundBlurEnabled || settings.backgroundBlur <= 0 || previewW <= 0 || previewH <= 0) {
            null
        } else {
            createStaticBackdropState(
                wallpaperKind = settings.wallpaperKind,
                photoFile = photoFile,
                rootWidthPx = previewW,
                rootHeightPx = previewH,
                dark = isDark,
                colors = colors,
                adjustments = adjustments,
                backgroundBlur = settings.backgroundBlur,
            )
        }
    }

    DisposableEffect(renderedPair) {
        onDispose { renderedPair?.first?.recycle() }
    }

    val liveBackdrop = renderedPair?.second?.copy(
        rootOriginX = previewBounds.left,
        rootOriginY = previewBounds.top,
    )
    val frameShape = corners.shape(24.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp)
            .onGloballyPositioned { coords -> previewBounds = coords.boundsInRoot() }
            .clip(frameShape)
            .border(BorderStroke(1.dp, colors.kenarInce), frameShape),
    ) {
        WallpaperKindPreview(
            kind = settings.wallpaperKind,
            photoVersion = settings.wallpaperPhotoVersion,
            systemWallpaperColors = systemWallpaperColors,
            adjustments = adjustments,
            modifier = Modifier.fillMaxSize(),
        )

        CompositionLocalProvider(LocalBackdrop provides liveBackdrop) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Real mini menu using RubySurface(SurfaceRole.MENU)
                // RubySurface(SurfaceRole.MENU) ile çizilen gerçek mini menü
                RubySurface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    role = SurfaceRole.MENU,
                    shape = corners.shape(18.dp),
                    baseShadowElevation = 6.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_ui_style_preview_menu),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.yazi2,
                            maxLines = 1,
                        )
                        HorizontalDivider(thickness = 1.dp, color = colors.kenarInce)
                        PreviewMenuRow(RubyIcons.Info, stringResource(R.string.settings_ui_style_preview_info))
                        PreviewMenuRow(RubyIcons.Edit, stringResource(R.string.settings_ui_style_preview_edit))
                        PreviewMenuRow(RubyIcons.Delete, stringResource(R.string.settings_ui_style_preview_remove))
                    }
                }

                // Real mini widget using RubySurface(SurfaceRole.FOREGROUND)
                // RubySurface(SurfaceRole.FOREGROUND) ile çizilen gerçek mini widget
                RubySurface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    role = SurfaceRole.FOREGROUND,
                    shape = corners.shape(22.dp),
                    baseAlpha = 0.94f,
                    borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.kenarInce),
                    baseShadowElevation = 2.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "14°",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.yazi,
                                maxLines = 1,
                            )
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(colors.ton),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = RubyIcons.Cloud,
                                    contentDescription = null,
                                    tint = colors.tonUstu,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.settings_ui_style_preview_widget),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.yazi2,
                                maxLines = 1,
                            )
                            val (btnBg, btnFg) = surfaces.buttonColors(colors)
                            Box(
                                modifier = Modifier
                                    .clip(corners.pill)
                                    .background(btnBg)
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_ui_style_preview_action),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = btnFg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewMenuRow(
    icon: ImageVector,
    label: String,
) {
    val colors = RubyTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RowHeader(
    title: String,
    subtitle: String? = null,
    valuePill: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (valuePill != null) {
                    DmsValuePill(text = valuePill)
                }
            }
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = colors.yazi2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        trailing?.invoke()
    }
}

/**
 * Simple shadow settings bottom sheet: shadow strength slider and Top / Top-left light direction.
 * Basit gölge ayarları alt sayfası: gölge yoğunluğu kaydırıcısı ve Üst / Üst-sol ışık yönü.
 */
@Composable
private fun ShadowSettingsSheet(
    strength: Int,
    direction: ShadowDirection,
    onStrengthChange: (Int) -> Unit,
    onStrengthCommit: () -> Unit,
    onDirectionSelect: (ShadowDirection) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = RubyTheme.colors
    RubyBottomSheet(
        visible = true,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_ui_style_shadow),
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            DmsCardGroup {
                DmsCardRow {
                    RowHeader(
                        title = stringResource(R.string.settings_ui_style_shadow_strength),
                        valuePill = strength.toString(),
                    )
                    Spacer(Modifier.height(4.dp))
                    DmsStepperSlider(
                        value = strength.toFloat(),
                        defaultValue = Settings.DEFAULT_SHADOW_STRENGTH.toFloat(),
                        valueRange = Settings.MIN_SHADOW_STRENGTH.toFloat()..Settings.MAX_SHADOW_STRENGTH.toFloat(),
                        step = 5f,
                        onValueChange = { onStrengthChange(it.roundToInt()) },
                        onValueChangeFinished = onStrengthCommit,
                        onReset = {
                            onStrengthChange(Settings.DEFAULT_SHADOW_STRENGTH)
                            onStrengthCommit()
                        },
                    )
                }
                DmsCardRow {
                    RowHeader(title = stringResource(R.string.settings_ui_style_shadow_direction))
                    Spacer(Modifier.height(10.dp))
                    DmsSegmentedSelector(
                        options = ShadowDirection.entries.map { dir ->
                            dir to stringResource(shadowDirectionLabelRes(dir))
                        },
                        selected = direction,
                        onSelect = onDirectionSelect,
                    )
                }
            }
        }
    }
}

private fun borderColorSwatch(
    borderColor: UiBorderColor,
    colors: com.shurai.ruby.core.designsystem.theme.RubyColors,
): Color = when (borderColor) {
    UiBorderColor.KENAR -> colors.kenar
    UiBorderColor.VURGU -> colors.vurgu
    UiBorderColor.YAZI -> colors.yazi
}

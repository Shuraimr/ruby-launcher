// WallpaperAdjustScreen (W1): live phone preview with pan/zoom gestures, blur/dim/saturation
// sliders, Fixed/Parallax/Page scroll selector, dark auto-dim switch, and Reset/Apply footer.
//
// WallpaperAdjustScreen (W1): sürükle/yakınlaştır hareketli canlı telefon önizlemesi,
// bulanıklık/karartma/doygunluk kaydırıcıları, Sabit/Paralaks/Sayfa seçicisi, koyu temada
// otomatik karartma anahtarı ve Sıfırla/Uygula alt çubuğu.
package com.shurai.ruby.feature.settings.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.RubySwitch
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.WallpaperDimScrim
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.model.WallpaperScrollMode
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.feature.settings.R
import com.shurai.ruby.feature.settings.vm.WallpaperStyleEvent
import com.shurai.ruby.feature.settings.vm.WallpaperStyleViewModel
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

@Composable
fun WallpaperAdjustScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WallpaperStyleViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var draft by remember { mutableStateOf(state.settings.wallpaperAdjustments()) }
    var dirty by remember { mutableStateOf(false) }

    // Sync initial persisted settings when DataStore emits before the user edits the draft.
    // Kullanıcı taslağa dokunmadan önce DataStore kayıtlı ayarları gönderince taslağı eşitle.
    LaunchedEffect(state.settings) {
        if (!dirty) {
            draft = state.settings.wallpaperAdjustments()
        }
    }

    // Back always discards unsaved adjustments. / Geri tuşu kaydedilmemiş değişiklikleri atar.
    BackHandler(onBack = onBack)

    WallpaperAdjustContent(
        wallpaperKind = state.settings.wallpaperKind,
        photoVersion = state.settings.wallpaperPhotoVersion,
        systemWallpaperColors = state.systemWallpaperColors,
        adjustments = draft,
        onAdjustmentsChange = { next ->
            dirty = true
            draft = next
        },
        onReset = {
            dirty = true
            draft = WallpaperAdjustments.DEFAULT
        },
        onApply = {
            viewModel.onEvent(WallpaperStyleEvent.SaveWallpaperAdjustments(draft))
            onBack()
        },
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Pure stateless Wallpaper Adjustments screen (W1) for direct previews and screenshot tests.
 * Doğrudan önizleme ve ekran görüntüsü testleri için saf durumsuz Duvar kâğıdı ayarları ekranı (W1).
 */
@Composable
fun WallpaperAdjustContent(
    wallpaperKind: WallpaperKind,
    photoVersion: Long,
    systemWallpaperColors: SystemWallpaperColors,
    adjustments: WallpaperAdjustments,
    onAdjustmentsChange: (WallpaperAdjustments) -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit,
    onBack: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val isSystem = wallpaperKind == WallpaperKind.SYSTEM

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars),
    ) {
        SettingsTopBar(
            title = stringResource(R.string.settings_wallpaper_adjust_title),
            onBack = onBack,
            showDivider = scrollState.value > 0,
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(scrollState)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Interactive phone-ratio preview frame (300 dp tall, corner 24 dp, dashed vurgu frame).
            // Etkileşimli telefon oranlı önizleme çerçevesi (300 dp yükseklik, köşe 24 dp, kesik vurgu çerçeve).
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                WallpaperAdjustPreviewFrame(
                    wallpaperKind = wallpaperKind,
                    photoVersion = photoVersion,
                    systemWallpaperColors = systemWallpaperColors,
                    adjustments = adjustments,
                    onTransform = { nextOffsetX, nextOffsetY, nextZoom ->
                        onAdjustmentsChange(
                            adjustments.copy(
                                offsetX = nextOffsetX,
                                offsetY = nextOffsetY,
                                zoom = nextZoom,
                            ),
                        )
                    },
                )
            }

            // Appearance sliders: Blur (0..100), Dim (0..80), Saturation (0..200).
            // Görünüm kaydırıcıları: Bulanıklık (0..100), Karartma (0..80), Doygunluk (0..200).
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SettingsGroupTitle(text = stringResource(R.string.settings_wallpaper_adjust_appearance))

                SettingsSliderCard(
                    title = stringResource(R.string.settings_wallpaper_blur),
                    valueLabel = stringResource(R.string.settings_percent_value, adjustments.blur),
                    leftLabel = stringResource(R.string.settings_wallpaper_blur_sharp),
                    rightLabel = stringResource(R.string.settings_wallpaper_blur_blurry),
                    value = adjustments.blur.toFloat(),
                    valueRange = Settings.MIN_WALLPAPER_BLUR.toFloat()..Settings.MAX_WALLPAPER_BLUR.toFloat(),
                    steps = 0,
                    enabled = !isSystem,
                    onValueChange = { raw ->
                        onAdjustmentsChange(
                            adjustments.copy(
                                blur = raw.roundToInt().coerceIn(
                                    Settings.MIN_WALLPAPER_BLUR,
                                    Settings.MAX_WALLPAPER_BLUR,
                                ),
                            ),
                        )
                    },
                    modifier = Modifier.alpha(if (isSystem) 0.42f else 1f),
                )

                SettingsSliderCard(
                    title = stringResource(R.string.settings_wallpaper_dim),
                    valueLabel = stringResource(R.string.settings_percent_value, adjustments.dim),
                    leftLabel = stringResource(R.string.settings_wallpaper_dim_none),
                    rightLabel = stringResource(R.string.settings_wallpaper_dim_dark),
                    value = adjustments.dim.toFloat(),
                    valueRange = Settings.MIN_WALLPAPER_DIM.toFloat()..Settings.MAX_WALLPAPER_DIM.toFloat(),
                    steps = 0,
                    enabled = true,
                    onValueChange = { raw ->
                        onAdjustmentsChange(
                            adjustments.copy(
                                dim = raw.roundToInt().coerceIn(
                                    Settings.MIN_WALLPAPER_DIM,
                                    Settings.MAX_WALLPAPER_DIM,
                                ),
                            ),
                        )
                    },
                )

                SettingsSliderCard(
                    title = stringResource(R.string.settings_wallpaper_saturation),
                    valueLabel = stringResource(R.string.settings_percent_value, adjustments.saturation),
                    leftLabel = stringResource(R.string.settings_wallpaper_saturation_gray),
                    rightLabel = stringResource(R.string.settings_wallpaper_saturation_vivid),
                    value = adjustments.saturation.toFloat(),
                    valueRange = Settings.MIN_WALLPAPER_SATURATION.toFloat()..Settings.MAX_WALLPAPER_SATURATION.toFloat(),
                    steps = 0,
                    enabled = !isSystem,
                    onValueChange = { raw ->
                        onAdjustmentsChange(
                            adjustments.copy(
                                saturation = raw.roundToInt().coerceIn(
                                    Settings.MIN_WALLPAPER_SATURATION,
                                    Settings.MAX_WALLPAPER_SATURATION,
                                ),
                            ),
                        )
                    },
                    modifier = Modifier.alpha(if (isSystem) 0.42f else 1f),
                )
            }

            // Scroll mode segment: Fixed / Parallax / Page.
            // Kaydırma segmenti: Sabit / Paralaks / Sayfa.
            Column {
                SettingsGroupTitle(text = stringResource(R.string.settings_wallpaper_scroll_section))
                SegmentedOptionBar(
                    options = WallpaperScrollMode.entries.map { mode ->
                        mode to stringResource(wallpaperScrollModeLabelRes(mode))
                    },
                    selected = adjustments.scrollMode,
                    onSelect = { mode -> onAdjustmentsChange(adjustments.copy(scrollMode = mode)) },
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // Auto-dim in dark theme switch (+35%, capped at 80%).
            // Koyu temada otomatik karart anahtarı (+%35, en çok %80).
            SettingsGroupCard {
                SettingsRow(
                    icon = null,
                    title = stringResource(R.string.settings_wallpaper_auto_dim_dark),
                    subtitle = stringResource(R.string.settings_wallpaper_auto_dim_dark_sub),
                    role = Role.Switch,
                    onClick = {
                        onAdjustmentsChange(adjustments.copy(autoDimDark = !adjustments.autoDimDark))
                    },
                    trailing = {
                        RubySwitch(
                            checked = adjustments.autoDimDark,
                            onCheckedChange = { checked ->
                                onAdjustmentsChange(adjustments.copy(autoDimDark = checked))
                            },
                        )
                    },
                )
            }

            if (isSystem) {
                Text(
                    text = stringResource(R.string.settings_wallpaper_system_adjust_note),
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }

            Spacer(Modifier.height(8.dp))
        }

        // Fixed footer: Reset + Apply buttons. / Sabit alt çubuk: Sıfırla ve Uygula düğmeleri.
        HorizontalDivider(thickness = 1.dp, color = colors.kenarInce)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.yuzey1)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 46.dp)
                    .clip(corners.pill)
                    .background(colors.yuzey2)
                    .border(BorderStroke(1.dp, colors.kenar), corners.pill)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onReset()
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.settings_wallpaper_reset),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 46.dp)
                    .clip(corners.pill)
                    .background(colors.vurgu)
                    .clickable(role = Role.Button) {
                        haptics.confirm()
                        onApply()
                    }
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.settings_wallpaper_apply),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.vurguUstu,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WallpaperAdjustPreviewFrame(
    wallpaperKind: WallpaperKind,
    photoVersion: Long,
    systemWallpaperColors: SystemWallpaperColors,
    adjustments: WallpaperAdjustments,
    onTransform: (offsetX: Float, offsetY: Float, zoom: Float) -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val isDark = RubyTheme.isDark
    val isSystem = wallpaperKind == WallpaperKind.SYSTEM
    val cornerDp = corners.dp(24.dp)
    val frameShape = corners.shape(24.dp)

    // Keep latest state accessible inside pointerInput without restarting gesture tracking mid-drag.
    // Sürükleme ortasında hareket izlemeyi sıfırlamadan güncel ayarlara eriş.
    val latestAdjustments = remember { arrayOf(adjustments) }
    latestAdjustments[0] = adjustments
    val latestOnTransform = remember { arrayOf(onTransform) }
    latestOnTransform[0] = onTransform

    Box(
        modifier = Modifier
            .size(width = 144.dp, height = 300.dp)
            .clip(frameShape)
            .pointerInput(isSystem) {
                if (isSystem) return@pointerInput
                detectTransformGestures { _, pan, zoomChange, _ ->
                    val cur = latestAdjustments[0]
                    val nextZoom = (cur.zoom * zoomChange)
                        .coerceIn(Settings.MIN_WALLPAPER_ZOOM, Settings.MAX_WALLPAPER_ZOOM)
                    val halfW = (size.width * 0.5f).coerceAtLeast(1f)
                    val halfH = (size.height * 0.5f).coerceAtLeast(1f)
                    val nextX = (cur.offsetX + pan.x / halfW)
                        .coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET)
                    val nextY = (cur.offsetY + pan.y / halfH)
                        .coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET)
                    latestOnTransform[0](nextX, nextY, nextZoom)
                }
            },
    ) {
        when (wallpaperKind) {
            WallpaperKind.RUBY -> RubyWallpaper(
                dark = isDark,
                adjustments = adjustments,
                modifier = Modifier.fillMaxSize(),
            )

            WallpaperKind.PHOTO -> PhotoWallpaper(
                version = photoVersion,
                dark = isDark,
                adjustments = adjustments,
                modifier = Modifier.fillMaxSize(),
            )

            WallpaperKind.SYSTEM -> {
                SystemWallpaperSwatch(
                    wallpaperColors = systemWallpaperColors,
                    modifier = Modifier.fillMaxSize(),
                )
                WallpaperDimScrim(
                    dimPercent = adjustments.effectiveDimPercent(isDark),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Dashed vurgu frame matching W1. / W1 tasarımına uyan kesik çizgili vurgu çerçevesi.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 2.dp.toPx()
            val inset = strokePx / 2f
            val rPx = cornerDp.toPx()
            drawRoundRect(
                color = colors.vurgu,
                topLeft = Offset(inset, inset),
                size = Size(size.width - strokePx, size.height - strokePx),
                cornerRadius = CornerRadius(rPx, rPx),
                style = Stroke(
                    width = strokePx,
                    pathEffect = PathEffect.dashPathEffect(
                        floatArrayOf(9.dp.toPx(), 6.dp.toPx()),
                    ),
                ),
            )
        }

        // Hint pill at the bottom of the preview. / Önizleme altında ipucu hapı.
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 12.dp, start = 8.dp, end = 8.dp)
                .clip(corners.pill)
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(
                    if (isSystem) {
                        R.string.settings_wallpaper_adjust_hint_system
                    } else {
                        R.string.settings_wallpaper_adjust_hint
                    },
                ),
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

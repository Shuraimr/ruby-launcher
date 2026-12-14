// Per-widget settings bottom sheet (G4): Clock (style preview cards, show date, 24h, color chips),
// Battery (Card/Ring style, show percentage), Music (Large 4×2 / Compact 4×1, cover art background),
// and a minimal "no settings" state for other widgets.
//
// Widget başına ayar alt sayfası (G4): Saat (stil önizleme kartları, tarih, 24 saat, renk hapları),
// Pil (Kart/Halka stili, yüzde göster), Müzik (Büyük 4×2 / Kompakt 4×1, kapak renginden zemin)
// ve diğer widget'lar için sade "ayar yok" satırı.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.component.RubyBottomSheet
import com.shurai.ruby.core.designsystem.component.RubySwitch
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.BatteryStyle
import com.shurai.ruby.core.model.ClockColorMode
import com.shurai.ruby.core.model.ClockStyle
import com.shurai.ruby.core.model.GlanceDateFormat
import com.shurai.ruby.core.model.TemperatureUnit
import com.shurai.ruby.core.model.TimerWidgetOptions
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.model.toBatteryWidgetOptions
import com.shurai.ruby.core.model.toClockWidgetOptions
import com.shurai.ruby.core.model.toGlanceWidgetOptions
import com.shurai.ruby.core.model.toMusicWidgetOptions
import com.shurai.ruby.core.model.toOptionsMap
import com.shurai.ruby.core.model.toPhotoWidgetOptions
import com.shurai.ruby.core.model.toTimerWidgetOptions
import com.shurai.ruby.core.model.toWeatherWidgetOptions
import com.shurai.ruby.feature.home.R
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import androidx.compose.material3.Icon

/**
 * Interactive [RubyBottomSheet] host for per-widget settings (G4).
 * Widget başına ayarlar için etkileşimli [RubyBottomSheet] konağı (G4).
 */
@Composable
fun WidgetSettingsOverlay(
    visible: Boolean,
    slot: HomeGridSlot.Widget?,
    systemIs24Hour: Boolean,
    onUpdateOptions: (Long, Map<String, String>) -> Unit,
    onResizeWidget: (Long, WidgetKind, Int, Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onEnableGlanceWeather: (Long, Map<String, String>) -> Unit = { id, opts -> onUpdateOptions(id, opts) },
    onPickPhotos: () -> Unit = {},
    onTimerDurationChange: (Int) -> Unit = {},
) {
    RubyBottomSheet(
        visible = visible && slot != null,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        if (slot != null) {
            WidgetSettingsSheetBody(
                slot = slot,
                systemIs24Hour = systemIs24Hour,
                onUpdateOptions = { opts -> onUpdateOptions(slot.placedItemId, opts) },
                onResizeWidget = { kind, sx, sy -> onResizeWidget(slot.placedItemId, kind, sx, sy) },
                onEnableGlanceWeather = { opts -> onEnableGlanceWeather(slot.placedItemId, opts) },
                onPickPhotos = onPickPhotos,
                onTimerDurationChange = onTimerDurationChange,
            )
        }
    }
}

/**
 * Stateless widget settings sheet body exposed publicly for deterministic screenshot tests (100).
 * Kararlı ekran görüntüsü testleri (100) için herkese açık durumsuz widget ayarları gövdesi.
 */
@Composable
fun WidgetSettingsSheetBody(
    slot: HomeGridSlot.Widget,
    systemIs24Hour: Boolean = true,
    onUpdateOptions: (Map<String, String>) -> Unit = {},
    onResizeWidget: (WidgetKind, Int, Int) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
    onEnableGlanceWeather: (Map<String, String>) -> Unit = onUpdateOptions,
    onPickPhotos: () -> Unit = {},
    onTimerDurationChange: (Int) -> Unit = {},
) {
    val colors = RubyTheme.colors

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(widgetTitleRes(slot.kind)),
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(16.dp))

        when (slot.kind) {
            WidgetKind.GLANCE -> GlanceSettingsSection(
                optionsMap = slot.options,
                onUpdateOptions = onUpdateOptions,
                onEnableWeather = onEnableGlanceWeather,
            )

            WidgetKind.CLOCK -> ClockSettingsSection(
                optionsMap = slot.options,
                systemIs24Hour = systemIs24Hour,
                onUpdateOptions = onUpdateOptions,
            )

            WidgetKind.WEATHER -> WeatherSettingsSection(
                optionsMap = slot.options,
                onUpdateOptions = onUpdateOptions,
            )

            WidgetKind.PHOTO -> PhotoSettingsSection(
                optionsMap = slot.options,
                onUpdateOptions = onUpdateOptions,
                onPickPhotos = onPickPhotos,
            )

            WidgetKind.BATTERY -> BatterySettingsSection(
                optionsMap = slot.options,
                onUpdateOptions = onUpdateOptions,
            )

            WidgetKind.MUSIC, WidgetKind.MUSIC_COMPACT -> MusicSettingsSection(
                kind = slot.kind,
                optionsMap = slot.options,
                onUpdateOptions = onUpdateOptions,
                onResizeWidget = onResizeWidget,
            )

            WidgetKind.TIMER -> TimerSettingsSection(
                optionsMap = slot.options,
                onUpdateOptions = onUpdateOptions,
                onDurationChange = onTimerDurationChange,
            )

            WidgetKind.AGENDA,
            WidgetKind.CALENDAR_MONTH,
            WidgetKind.NOTE,
            WidgetKind.STORAGE,
            WidgetKind.QUICK,
            WidgetKind.CONTACTS,
            -> {
                Text(
                    text = stringResource(R.string.widget_settings_none),
                    fontSize = 14.sp,
                    color = colors.yazi2,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun ClockSettingsSection(
    optionsMap: Map<String, String>,
    systemIs24Hour: Boolean,
    onUpdateOptions: (Map<String, String>) -> Unit,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val opts = optionsMap.toClockWidgetOptions()
    val effective24h = opts.use24Hour ?: systemIs24Hour

    Text(
        text = stringResource(R.string.widget_settings_style),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi2,
    )
    Spacer(Modifier.height(10.dp))

    // 3 style preview cards (~106×112 dp, corner 20 dp, 2.5 dp vurgu border when selected).
    // 3 stil önizleme kartı (~106×112 dp, köşe 20 dp, seçilide 2,5 dp vurgu çerçeve).
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ClockStylePreviewCard(
            label = stringResource(R.string.widget_clock_style_cookie),
            selected = opts.style == ClockStyle.COOKIE,
            onClick = {
                haptics.tick()
                onUpdateOptions(opts.copy(style = ClockStyle.COOKIE).toOptionsMap())
            },
            modifier = Modifier.weight(1f),
        ) {
            MiniCookiePreview()
        }

        ClockStylePreviewCard(
            label = stringResource(R.string.widget_clock_style_digital),
            selected = opts.style == ClockStyle.DIGITAL,
            onClick = {
                haptics.tick()
                onUpdateOptions(opts.copy(style = ClockStyle.DIGITAL).toOptionsMap())
            },
            modifier = Modifier.weight(1f),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "7:00",
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Black,
                    fontSize = 21.sp,
                    letterSpacing = (-0.8).sp,
                    color = colors.vurgu,
                    maxLines = 1,
                )
                Spacer(Modifier.width(3.dp))
                Column(horizontalAlignment = Alignment.Start) {
                    Text(
                        text = "13",
                        fontFamily = FontFamily.Default,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = colors.yazi,
                        maxLines = 1,
                    )
                    Text(
                        text = stringResource(R.string.widget_clock_preview_weekday),
                        fontFamily = FontFamily.Default,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 7.sp,
                        lineHeight = 8.sp,
                        color = colors.yazi2,
                        maxLines = 1,
                    )
                }
            }
        }

        ClockStylePreviewCard(
            label = stringResource(R.string.widget_clock_style_word),
            selected = opts.style == ClockStyle.WORD,
            onClick = {
                haptics.tick()
                onUpdateOptions(opts.copy(style = ClockStyle.WORD).toOptionsMap())
            },
            modifier = Modifier.weight(1f),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = stringResource(R.string.widget_clock_preview_word),
                    fontFamily = FontFamily.Default,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    color = colors.yazi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.widget_clock_preview_date),
                    fontFamily = FontFamily.Default,
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    Spacer(Modifier.height(16.dp))

    WidgetSettingsSwitchRow(
        label = stringResource(R.string.widget_clock_show_date),
        checked = opts.showDate,
        onCheckedChange = { checked ->
            onUpdateOptions(opts.copy(showDate = checked).toOptionsMap())
        },
    )

    WidgetSettingsSwitchRow(
        label = stringResource(R.string.widget_clock_24h),
        checked = effective24h,
        onCheckedChange = { checked ->
            onUpdateOptions(opts.copy(use24Hour = checked).toOptionsMap())
        },
    )

    Spacer(Modifier.height(10.dp))

    Text(
        text = stringResource(R.string.widget_clock_color),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi2,
    )
    Spacer(Modifier.height(10.dp))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val colorChoices = listOf(
            ClockColorMode.ACCENT to stringResource(R.string.widget_clock_color_accent),
            ClockColorMode.TEXT to stringResource(R.string.widget_clock_color_text),
            ClockColorMode.WALLPAPER to stringResource(R.string.widget_clock_color_wallpaper),
        )
        colorChoices.forEach { (mode, label) ->
            val selected = opts.colorMode == mode
            val pill = RubyTheme.corners.pill
            Box(
                modifier = Modifier
                    .height(38.dp)
                    .clip(pill)
                    .background(if (selected) colors.vurgu else colors.yuzey2)
                    .border(
                        BorderStroke(1.dp, if (selected) colors.vurgu else colors.kenarInce),
                        pill,
                    )
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = {
                            haptics.tick()
                            onUpdateOptions(opts.copy(colorMode = mode).toOptionsMap())
                        },
                    )
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.vurguUstu else colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BatterySettingsSection(
    optionsMap: Map<String, String>,
    onUpdateOptions: (Map<String, String>) -> Unit,
) {
    val colors = RubyTheme.colors
    val opts = optionsMap.toBatteryWidgetOptions()

    Text(
        text = stringResource(R.string.widget_settings_style),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi2,
    )
    Spacer(Modifier.height(10.dp))

    WidgetSettingsSegmentedBar(
        options = listOf(
            BatteryStyle.CARD to stringResource(R.string.widget_battery_style_card),
            BatteryStyle.RING to stringResource(R.string.widget_battery_style_ring),
        ),
        selected = opts.style,
        onSelect = { style ->
            onUpdateOptions(opts.copy(style = style).toOptionsMap())
        },
    )

    Spacer(Modifier.height(14.dp))

    WidgetSettingsSwitchRow(
        label = stringResource(R.string.widget_battery_show_percent),
        checked = opts.showPercent,
        onCheckedChange = { checked ->
            onUpdateOptions(opts.copy(showPercent = checked).toOptionsMap())
        },
    )
}

@Composable
private fun MusicSettingsSection(
    kind: WidgetKind,
    optionsMap: Map<String, String>,
    onUpdateOptions: (Map<String, String>) -> Unit,
    onResizeWidget: (WidgetKind, Int, Int) -> Unit,
) {
    val colors = RubyTheme.colors
    val opts = optionsMap.toMusicWidgetOptions()
    val isCompact = kind == WidgetKind.MUSIC_COMPACT

    Text(
        text = stringResource(R.string.widget_settings_style),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi2,
    )
    Spacer(Modifier.height(10.dp))

    WidgetSettingsSegmentedBar(
        options = listOf(
            false to stringResource(R.string.widget_music_style_large),
            true to stringResource(R.string.widget_music_style_compact),
        ),
        selected = isCompact,
        onSelect = { compact ->
            val targetKind = if (compact) WidgetKind.MUSIC_COMPACT else WidgetKind.MUSIC
            val targetSpanY = if (compact) 1 else 2
            onResizeWidget(targetKind, 4, targetSpanY)
        },
    )

    Spacer(Modifier.height(14.dp))

    WidgetSettingsSwitchRow(
        label = stringResource(R.string.widget_music_art_background),
        checked = opts.useArtBackground,
        onCheckedChange = { checked ->
            onUpdateOptions(opts.copy(useArtBackground = checked).toOptionsMap())
        },
    )
}

@Composable
private fun GlanceSettingsSection(
    optionsMap: Map<String, String>,
    onUpdateOptions: (Map<String, String>) -> Unit,
    onEnableWeather: (Map<String, String>) -> Unit,
) {
    val colors = RubyTheme.colors
    val opts = optionsMap.toGlanceWidgetOptions()

    WidgetSettingsSwitchRow(
        label = stringResource(R.string.widget_glance_show_alarm),
        checked = opts.showAlarm,
        onCheckedChange = { checked ->
            onUpdateOptions(opts.copy(showAlarm = checked).toOptionsMap())
        },
    )

    WidgetSettingsSwitchRow(
        label = stringResource(R.string.widget_glance_show_weather),
        checked = opts.showWeather,
        onCheckedChange = { checked ->
            val updated = opts.copy(showWeather = checked).toOptionsMap()
            if (checked) onEnableWeather(updated) else onUpdateOptions(updated)
        },
    )

    Spacer(Modifier.height(12.dp))

    Text(
        text = stringResource(R.string.widget_glance_date_format),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi2,
    )
    Spacer(Modifier.height(10.dp))

    WidgetSettingsSegmentedBar(
        options = listOf(
            GlanceDateFormat.LONG to stringResource(R.string.widget_glance_date_long),
            GlanceDateFormat.SHORT to stringResource(R.string.widget_glance_date_short),
        ),
        selected = opts.dateFormat,
        onSelect = { fmt ->
            onUpdateOptions(opts.copy(dateFormat = fmt).toOptionsMap())
        },
    )
}

@Composable
private fun WeatherSettingsSection(
    optionsMap: Map<String, String>,
    onUpdateOptions: (Map<String, String>) -> Unit,
) {
    val colors = RubyTheme.colors
    val opts = optionsMap.toWeatherWidgetOptions()

    Text(
        text = stringResource(R.string.widget_weather_unit),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi2,
    )
    Spacer(Modifier.height(10.dp))

    WidgetSettingsSegmentedBar(
        options = listOf(
            TemperatureUnit.CELSIUS to stringResource(R.string.widget_weather_unit_c),
            TemperatureUnit.FAHRENHEIT to stringResource(R.string.widget_weather_unit_f),
        ),
        selected = opts.unit,
        onSelect = { unit ->
            onUpdateOptions(opts.copy(unit = unit).toOptionsMap())
        },
    )
}

@Composable
private fun PhotoSettingsSection(
    optionsMap: Map<String, String>,
    onUpdateOptions: (Map<String, String>) -> Unit,
    onPickPhotos: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val opts = optionsMap.toPhotoWidgetOptions()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(corners.shape(16.dp))
            .background(colors.yuzey2)
            .border(BorderStroke(1.dp, colors.kenarInce), corners.shape(16.dp))
            .clickable(role = Role.Button) {
                haptics.tick()
                onPickPhotos()
            }
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = RubyIcons.PhotoLibrary,
                contentDescription = null,
                tint = colors.vurgu,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.widget_photo_pick_action),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.yazi,
            )
        }
        Icon(
            imageVector = RubyIcons.ChevronRight,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(18.dp),
        )
    }

    Spacer(Modifier.height(10.dp))

    WidgetSettingsSwitchRow(
        label = stringResource(R.string.widget_photo_borderless),
        checked = opts.borderless,
        onCheckedChange = { checked ->
            onUpdateOptions(opts.copy(borderless = checked).toOptionsMap())
        },
    )
}

@Composable
private fun TimerSettingsSection(
    optionsMap: Map<String, String>,
    onUpdateOptions: (Map<String, String>) -> Unit,
    onDurationChange: (Int) -> Unit,
) {
    val colors = RubyTheme.colors
    val opts = optionsMap.toTimerWidgetOptions()

    Text(
        text = stringResource(R.string.widget_timer_duration),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi2,
    )
    Spacer(Modifier.height(10.dp))

    WidgetSettingsSegmentedBar(
        options = TimerWidgetOptions.PRESET_MINUTES.map { mins ->
            mins to stringResource(R.string.widget_timer_min_short, mins)
        },
        selected = opts.durationMinutes,
        onSelect = { mins ->
            onUpdateOptions(opts.copy(durationMinutes = mins).toOptionsMap())
            onDurationChange(mins)
        },
    )
}

@Composable
private fun ClockStylePreviewCard(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    val colors = RubyTheme.colors
    val cardShape = RubyTheme.corners.shape(20.dp)
    Column(
        modifier = modifier
            .height(112.dp)
            .clip(cardShape)
            .background(if (selected) colors.ton.copy(alpha = 0.28f) else colors.yuzey2)
            .border(
                BorderStroke(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) colors.vurgu else colors.kenarInce,
                ),
                cardShape,
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            preview()
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.yazi else colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun MiniCookiePreview() {
    val colors = RubyTheme.colors
    Canvas(modifier = Modifier.size(52.dp)) {
        val radius = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        drawPath(path = buildCookie12Path(center, radius), color = colors.yuzey3)
        drawLine(
            color = colors.yazi2,
            start = center,
            end = Offset(center.x - radius * 0.34f, center.y + radius * 0.24f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = colors.yazi,
            start = center,
            end = Offset(center.x, center.y - radius * 0.56f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun WidgetSettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RubyTheme.corners.shape(14.dp))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(12.dp))
        RubySwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun <T> WidgetSettingsSegmentedBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val pill = RubyTheme.corners.pill
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(pill)
            .background(colors.yuzey2)
            .border(BorderStroke(1.dp, colors.kenarInce), pill)
            .padding(3.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(pill)
                    .background(if (isSelected) colors.vurgu else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = {
                            haptics.tick()
                            onSelect(value)
                        },
                    )
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) colors.vurguUstu else colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun widgetTitleRes(kind: WidgetKind): Int = when (kind) {
    WidgetKind.GLANCE -> R.string.widget_name_glance
    WidgetKind.CLOCK -> R.string.widget_name_clock
    WidgetKind.WEATHER -> R.string.widget_name_weather
    WidgetKind.PHOTO -> R.string.widget_name_photo
    WidgetKind.CALENDAR_MONTH -> R.string.widget_name_calendar_month
    WidgetKind.BATTERY -> R.string.widget_name_battery
    WidgetKind.MUSIC, WidgetKind.MUSIC_COMPACT -> R.string.widget_name_music
    WidgetKind.AGENDA -> R.string.widget_name_agenda
    WidgetKind.NOTE -> R.string.widget_name_note
    WidgetKind.TIMER -> R.string.widget_name_timer
    WidgetKind.STORAGE -> R.string.widget_name_storage
    WidgetKind.QUICK -> R.string.widget_name_quick
    WidgetKind.CONTACTS -> R.string.widget_name_contacts
}

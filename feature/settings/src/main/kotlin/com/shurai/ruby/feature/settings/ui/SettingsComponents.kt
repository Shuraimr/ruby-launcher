// Shared Settings v2 primitives matching rubychat's visual language (Ben / Gorunum / BildirimAyarlari)
// and Figma board "Ayarlar v2" (188:1750).
// rubychat görsel diline (Ben / Gorunum / BildirimAyarlari) ve Figma "Ayarlar v2" panosuna (188:1750)
// uyan ortak Ayarlar v2 bileşenleri.
package com.shurai.ruby.feature.settings.ui

import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.LocalRubyBottomSheetDismiss
import com.shurai.ruby.core.designsystem.component.RubyAnimatedPopup
import com.shurai.ruby.core.designsystem.component.RubyBottomSheet
import com.shurai.ruby.core.designsystem.component.RubyScrim
import com.shurai.ruby.core.designsystem.component.RubySlider
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.component.rubyMenuPressHighlight
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.WallpaperDimScrim
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.DrawerSort
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HapticsLevel
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.model.WallpaperScrollMode
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.feature.settings.R
import kotlin.math.abs
import kotlin.math.roundToInt

/** Semantic subtitle tint for [SettingsRow]. / [SettingsRow] alt satırı için anlamsal renk durumu. */
enum class RowStatus {
    NEUTRAL,
    OK,
    PENDING,
    ACCENT,
}

@Immutable
data class RadioOption<T>(
    val value: T,
    val title: String,
    val subtitle: String? = null,
)

/**
 * 56 dp top bar with a 48 dp back button, 22 sp SemiBold title and optional scrolled divider.
 * 48 dp geri düğmeli, 22 sp SemiBold başlıklı ve isteğe bağlı kaydırma ayırıcılı 56 dp üst çubuk.
 */
@Composable
internal fun SettingsTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    showDivider: Boolean = false,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onBack()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.ArrowBack,
                    contentDescription = stringResource(DesignR.string.back),
                    tint = colors.yazi,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = title,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = colors.kenarInce)
        }
    }
}

/** 13 sp SemiBold accent section label aligned 16 dp from the left. / Soldan 16 dp içeride 13 sp SemiBold vurgu grup başlığı. */
@Composable
internal fun SettingsGroupTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = RubyTheme.colors.vurgu,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    )
}

/**
 * Grouped settings section: 13 sp SemiBold `vurgu` title over a 24 dp-rounded `yuzey2` card
 * with 4 dp inner vertical padding (rubychat `.ay-bolum` + `.ay-kart`).
 *
 * Gruplu ayar bölümü: 13 sp SemiBold `vurgu` başlığı ve altında 4 dp iç dikey boşluklu,
 * 24 dp köşeli `yuzey2` kart (rubychat `.ay-bolum` + `.ay-kart`).
 */
@Composable
internal fun SettingsSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        SettingsGroupTitle(text = title)
        SettingsGroupCard(content = content)
    }
}

/** 24 dp rounded yuzey2 card with 4 dp inner vertical padding, backed by [RubySurface]. / [RubySurface] tabanlı 24 dp köşeli yuzey2 kart. */
@Composable
internal fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    RubySurface(
        modifier = modifier.fillMaxWidth(),
        role = SurfaceRole.CARD,
        shape = RubyTheme.corners.shape(24.dp),
        color = RubyTheme.colors.yuzey2,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            content = content,
        )
    }
}

/** 1 dp thin border divider inset past the 40 dp icon circle. / 40 dp simge dairesi hizasından başlayan ince ayırıcı. */
@Composable
internal fun SettingsRowDivider(
    modifier: Modifier = Modifier,
    insetStart: Boolean = true,
) {
    HorizontalDivider(
        modifier = modifier.padding(start = if (insetStart) 72.dp else 16.dp, end = 16.dp),
        thickness = 1.dp,
        color = RubyTheme.colors.kenarInce,
    )
}

/**
 * Standard Settings v2 row: 40 dp `yuzey3` circle with 20 dp neutral `yazi` icon, 15 sp SemiBold title,
 * 13 sp status-tinted subtitle, optional trailing slot (chevron / switch / value), min height 64 dp,
 * ripple indication and tactile click feedback.
 *
 * Standart Ayarlar v2 satırı: içinde 20 dp nötr `yazi` simgesi bulunan 40 dp `yuzey3` daire,
 * 15 sp SemiBold başlık, durum renkli 13 sp alt satır, sağda chevron/anahtar/değer, en az 64 dp
 * yükseklik, dalga (ripple) ve dokunma titreşimi.
 */
@Composable
internal fun SettingsRow(
    icon: ImageVector?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    status: RowStatus = RowStatus.NEUTRAL,
    titleColor: Color = RubyTheme.colors.yazi,
    iconTint: Color = RubyTheme.colors.yazi,
    role: Role = Role.Button,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    val haptics = rememberRubyHaptics()
    val subtitleColor = when (status) {
        RowStatus.NEUTRAL -> colors.yazi2
        RowStatus.OK -> colors.durumTamam
        RowStatus.PENDING -> colors.durumBekliyor
        RowStatus.ACCENT -> colors.vurgu
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = surfaces.rowMinHeight(64.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = role) {
                        haptics.tick()
                        onClick()
                    }
                } else {
                    Modifier
                },
            )
            .padding(horizontal = surfaces.spacing(16.dp), vertical = surfaces.spacing(10.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.yuzey3),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** Standard muted right chevron for navigation rows. / Alt sayfaya giden satırlar için sağ ok. */
@Composable
internal fun SettingsChevron() {
    Icon(
        imageVector = RubyIcons.ChevronRight,
        contentDescription = null,
        tint = RubyTheme.colors.yazi2,
        modifier = Modifier.size(20.dp),
    )
}

/**
 * Single-choice card rendered in `yuzey2` with 24 dp corners (Figma C Gestures & picker sheets).
 * 24 dp köşeli `yuzey2` kartında tek seçimli radyo listesi (Figma C Hareketler ve seçici sayfaları).
 */
@Composable
internal fun <T> RadioGroupCard(
    options: List<RadioOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    val haptics = rememberRubyHaptics()
    SettingsGroupCard(modifier = modifier.selectableGroup()) {
        options.forEachIndexed { index, option ->
            val isSelected = option.value == selected
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = surfaces.rowMinHeight(56.dp))
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = {
                            haptics.tick()
                            onSelect(option.value)
                        },
                    )
                    .padding(horizontal = surfaces.spacing(16.dp), vertical = surfaces.spacing(10.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (option.subtitle != null) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = option.subtitle,
                            fontSize = 13.sp,
                            color = colors.yazi2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                RadioButton(
                    selected = isSelected,
                    onClick = null,
                    colors = RadioButtonDefaults.colors(
                        selectedColor = colors.vurgu,
                        unselectedColor = colors.yazi2,
                    ),
                )
            }
            if (index < options.lastIndex) {
                SettingsRowDivider(insetStart = false)
            }
        }
    }
}

/**
 * Yellow warning strip shown when a selected feature requires a system permission (e.g. Accessibility).
 * Seçilen bir özellik sistem izni gerektirdiğinde (ör. Erişilebilirlik) gösterilen sarı izin şeridi.
 */
@Composable
internal fun SettingsPermissionBanner(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val shape = corners.shape(20.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.durumBekliyor.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, colors.durumBekliyor.copy(alpha = 0.45f)), shape)
            .padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = RubyIcons.Warning,
            contentDescription = null,
            tint = colors.durumBekliyor,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = message,
            fontSize = 13.sp,
            color = colors.yazi,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .clip(corners.pill)
                .background(colors.durumBekliyor)
                .clickable(role = Role.Button) {
                    haptics.tick()
                    onAction()
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = actionLabel,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (RubyTheme.isDark) colors.zemin else colors.vurguUstu,
                maxLines = 1,
            )
        }
    }
}

/**
 * Reusable 3-way (or N-way) 44 dp pill segmented bar (selected uses `ton` / `tonUstu`).
 * Yeniden kullanılabilir 44 dp bölmeli hap seçici (seçili öğe `ton` / `tonUstu` kullanır).
 */
@Composable
internal fun <T> SegmentedOptionBar(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val pill = corners.pill
    Row(
        modifier = modifier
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
                    .background(if (isSelected) colors.ton else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = {
                            haptics.tick()
                            onSelect(value)
                        },
                    )
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) colors.tonUstu else colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Lightweight in-tree bottom sheet wrapping a [RadioGroupCard] for 3-option settings choices
 * (drawer sort, animation speed, touch haptics), backed by [RubyBottomSheet].
 *
 * 3 seçenekli ayarlar için (sıralama, animasyon hızı, dokunma titreşimi) [RubyBottomSheet]
 * üstünde [RadioGroupCard] sunan hafif ağaç içi alt sayfa.
 */
@Composable
internal fun <T> SettingsPickerSheet(
    title: String,
    options: List<RadioOption<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    visible: Boolean = true,
) {
    val colors = RubyTheme.colors
    RubyBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
    ) {
        val sheetDismiss = LocalRubyBottomSheetDismiss.current
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 20.dp),
        ) {
            Text(
                text = title,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
            Spacer(Modifier.height(12.dp))
            RadioGroupCard(
                options = options,
                selected = selected,
                onSelect = { value ->
                    onSelect(value)
                    sheetDismiss?.invoke() ?: onDismiss()
                },
            )
        }
    }
}

/**
 * Animated in-tree confirmation dialog for settings actions (backup restore, reset layout, etc.):
 * [RubyScrim] + center-rooted [RubyAnimatedPopup], BackHandler, and >= 44 dp action buttons.
 *
 * Ayar onay iletişim kutusu (yedek geri yükleme, düzen sıfırlama vb.): [RubyScrim] + merkezden
 * ölçeklenen [RubyAnimatedPopup], BackHandler ve en az 44 dp eylem düğmeleri.
 */
@Composable
internal fun SettingsConfirmDialog(
    visible: Boolean,
    title: String,
    body: String,
    confirmLabel: String,
    dismissLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    destructive: Boolean = false,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()

    BackHandler(enabled = visible, onBack = onDismiss)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        RubyScrim(
            visible = visible,
            onClick = onDismiss,
        )

        RubyAnimatedPopup(
            visible = visible,
            transformOrigin = TransformOrigin.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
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
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = body,
                        fontSize = 14.sp,
                        color = colors.yazi2,
                    )
                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                                .clip(RubyTheme.corners.pill)
                                .rubyMenuPressHighlight(
                                    onClick = {
                                        haptics.tick()
                                        onDismiss()
                                    },
                                )
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = dismissLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.yazi2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                                .clip(RubyTheme.corners.pill)
                                .rubyMenuPressHighlight(
                                    onClick = {
                                        haptics.confirm()
                                        onConfirm()
                                    },
                                )
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = confirmLabel,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (destructive) colors.kritik else colors.vurgu,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}


/**
 * Flat colour blocks previewing the current system wallpaper from WallpaperManager.getWallpaperColors.
 * WallpaperManager.getWallpaperColors'tan gelen renklerle sistem duvar kâğıdını düz bloklar halinde gösterir.
 */
@Composable
internal fun SystemWallpaperSwatch(
    wallpaperColors: SystemWallpaperColors,
    modifier: Modifier = Modifier,
) {
    val tokens = RubyTheme.colors
    val primary = wallpaperColors.primary?.let(::Color) ?: tokens.ton
    val secondary = wallpaperColors.secondary?.let(::Color) ?: tokens.yuzey3
    val tertiary = wallpaperColors.tertiary?.let(::Color) ?: tokens.yuzey2

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topH = h * 0.56f
        val bottomH = h - topH
        val splitX = w * 0.55f

        drawRect(color = primary, topLeft = Offset.Zero, size = Size(w, topH))
        drawRect(color = secondary, topLeft = Offset(0f, topH), size = Size(splitX, bottomH))
        drawRect(color = tertiary, topLeft = Offset(splitX, topH), size = Size(w - splitX, bottomH))
    }
}

/** Draws the chosen RUBY wallpaper kind at any size, optionally with fine-tuning adjustments. / Seçilen duvar kâğıdı türünü her boyutta, isteğe bağlı ince ayarlarla çizer. */
@Composable
internal fun WallpaperKindPreview(
    kind: WallpaperKind,
    photoVersion: Long,
    systemWallpaperColors: SystemWallpaperColors,
    modifier: Modifier = Modifier,
    adjustments: WallpaperAdjustments = WallpaperAdjustments.NONE,
) {
    val isDark = RubyTheme.isDark
    when (kind) {
        WallpaperKind.RUBY -> RubyWallpaper(
            dark = isDark,
            adjustments = adjustments,
            modifier = modifier,
        )

        WallpaperKind.SYSTEM -> Box(modifier = modifier) {
            SystemWallpaperSwatch(
                wallpaperColors = systemWallpaperColors,
                modifier = Modifier.fillMaxSize(),
            )
            WallpaperDimScrim(
                dimPercent = adjustments.effectiveDimPercent(isDark),
                modifier = Modifier.fillMaxSize(),
            )
        }

        WallpaperKind.PHOTO -> PhotoWallpaper(
            version = photoVersion,
            dark = isDark,
            adjustments = adjustments,
            modifier = modifier,
        )
    }
}

/**
 * Grouped `yuzey2` card housing a [RubySlider] with live value label and left/right endpoint labels.
 * Shared by Wallpaper & style (UI/icon corners) and Wallpaper adjust (blur/dim/saturation).
 *
 * Canlı değer etiketi ve sol/sağ uç etiketleriyle [RubySlider] barındıran `yuzey2` kart.
 * Duvar kâğıdı ve stil ile Duvar kâğıdı ayarları ekranlarında ortak kullanılır.
 */
@Composable
internal fun SettingsSliderCard(
    title: String,
    valueLabel: String,
    leftLabel: String,
    rightLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = RubyTheme.colors
    SettingsGroupCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = valueLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.vurgu,
                    maxLines = 1,
                )
            }
            RubySlider(
                value = value,
                onValueChange = onValueChange,
                valueRange = valueRange,
                steps = steps,
                enabled = enabled,
                onValueChangeFinished = onValueChangeFinished,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = leftLabel,
                    fontSize = 12.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                )
                Text(
                    text = rightLabel,
                    fontSize = 12.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                )
            }
        }
    }
}

internal fun themeModeLabelRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.DARK -> R.string.settings_theme_dark
    ThemeMode.LIGHT -> R.string.settings_theme_light
}

internal fun themePaletteLabelRes(palette: ThemePalette): Int = when (palette) {
    ThemePalette.RUBY -> R.string.settings_palette_ruby
    ThemePalette.EVERFOREST -> R.string.settings_palette_everforest
    ThemePalette.CATPPUCCIN -> R.string.settings_palette_catppuccin
    ThemePalette.GRUVBOX -> R.string.settings_palette_gruvbox
    ThemePalette.NORD -> R.string.settings_palette_nord
    ThemePalette.ROSE_PINE -> R.string.settings_palette_rose_pine
    ThemePalette.TOKYO_NIGHT -> R.string.settings_palette_tokyo_night
}

internal fun catppuccinFlavorLabelRes(flavor: CatppuccinFlavor): Int = when (flavor) {
    CatppuccinFlavor.FRAPPE -> R.string.settings_catppuccin_frappe
    CatppuccinFlavor.MACCHIATO -> R.string.settings_catppuccin_macchiato
    CatppuccinFlavor.MOCHA -> R.string.settings_catppuccin_mocha
}

internal fun wallpaperScrollModeLabelRes(mode: WallpaperScrollMode): Int = when (mode) {
    WallpaperScrollMode.FIXED -> R.string.settings_wallpaper_scroll_fixed
    WallpaperScrollMode.PARALLAX -> R.string.settings_wallpaper_scroll_parallax
    WallpaperScrollMode.PAGE -> R.string.settings_wallpaper_scroll_page
}

@Composable
internal fun matchedThemeDisplayName(
    palette: ThemePalette,
    colorScheme: ColorSchemeId?,
    catppuccinFlavor: CatppuccinFlavor?,
): String = when (palette) {
    ThemePalette.RUBY -> {
        val schemeName = stringResource(colorSchemeLabelRes(colorScheme ?: ColorSchemeId.TELA))
        stringResource(R.string.settings_palette_ruby_scheme_name, schemeName)
    }

    ThemePalette.CATPPUCCIN -> {
        val flavorName = stringResource(catppuccinFlavorLabelRes(catppuccinFlavor ?: CatppuccinFlavor.MOCHA))
        stringResource(R.string.settings_palette_catppuccin_flavor_name, flavorName)
    }

    else -> stringResource(themePaletteLabelRes(palette))
}

internal fun colorSchemeLabelRes(scheme: ColorSchemeId): Int = when (scheme) {
    ColorSchemeId.TELA -> R.string.settings_scheme_tela
    ColorSchemeId.YAKUT -> R.string.settings_scheme_yakut
    ColorSchemeId.GECE -> R.string.settings_scheme_gece
    ColorSchemeId.LAVANTA -> R.string.settings_scheme_lavanta
    ColorSchemeId.KEHRIBAR -> R.string.settings_scheme_kehribar
    ColorSchemeId.DINAMIK -> R.string.settings_scheme_dinamik
}

internal fun fontLabelRes(font: FontChoice): Int = when (font) {
    FontChoice.INTER -> R.string.settings_font_inter
    FontChoice.SYSTEM -> R.string.settings_font_system
    FontChoice.ATKINSON -> R.string.settings_font_atkinson
    FontChoice.MAPLE_MONO -> R.string.settings_font_maple
}

internal fun iconStyleLabelRes(style: IconStyle): Int = when (style) {
    IconStyle.DEPTH -> R.string.settings_icon_style_depth
    IconStyle.TONAL -> R.string.settings_icon_style_tonal
    IconStyle.GLASS -> R.string.settings_icon_style_glass
    IconStyle.SYSTEM -> R.string.settings_icon_style_system
    IconStyle.ORIGINAL -> R.string.settings_icon_style_original
}

internal fun iconStyleDescriptionRes(style: IconStyle): Int = when (style) {
    IconStyle.DEPTH -> R.string.settings_icon_style_depth_desc
    IconStyle.TONAL -> R.string.settings_icon_style_tonal_desc
    IconStyle.GLASS -> R.string.settings_icon_style_glass_desc
    IconStyle.SYSTEM -> R.string.settings_icon_style_system_desc
    IconStyle.ORIGINAL -> R.string.settings_icon_style_original_desc
}

internal fun iconShapeLabelRes(shape: IconShape): Int = when (shape) {
    IconShape.ROUNDED -> R.string.settings_icon_shape_rounded
    IconShape.TEARDROP -> R.string.settings_icon_shape_teardrop
}

internal fun iconShapeHeroRes(shape: IconShape, cornerPercent: Int): Int = when {
    shape == IconShape.TEARDROP -> R.string.settings_icon_shape_hero_teardrop
    cornerPercent >= 48 -> R.string.settings_icon_shape_hero_circle
    cornerPercent <= 2 -> R.string.settings_icon_shape_hero_square
    else -> R.string.settings_icon_shape_hero_rounded
}

internal fun iconSizeLabelRes(size: IconSize): Int = when (size) {
    IconSize.SMALL -> R.string.settings_icon_size_small
    IconSize.MEDIUM -> R.string.settings_icon_size_medium
    IconSize.LARGE -> R.string.settings_icon_size_large
}

internal fun iconLabelsLabelRes(labels: IconLabels): Int = when (labels) {
    IconLabels.SHOW -> R.string.settings_icon_labels_show
    IconLabels.HIDE -> R.string.settings_icon_labels_hide
    IconLabels.DRAWER_ONLY -> R.string.settings_icon_labels_drawer_only
}

internal fun drawerSortLabelRes(sort: DrawerSort): Int = when (sort) {
    DrawerSort.AZ -> R.string.settings_drawer_sort_az
    DrawerSort.FREQUENT -> R.string.settings_drawer_sort_frequent
    DrawerSort.RECENT -> R.string.settings_drawer_sort_recent
}

internal fun swipeUpLabelRes(action: SwipeUpAction): Int = when (action) {
    SwipeUpAction.DRAWER -> R.string.settings_gesture_drawer
    SwipeUpAction.SEARCH -> R.string.settings_gesture_search
}

internal fun swipeDownLabelRes(action: SwipeDownAction): Int = when (action) {
    SwipeDownAction.NOTIFICATIONS -> R.string.settings_gesture_notifications
    SwipeDownAction.QUICK_SETTINGS -> R.string.settings_gesture_quick_settings
    SwipeDownAction.SEARCH -> R.string.settings_gesture_search
    SwipeDownAction.NONE -> R.string.settings_gesture_none
}

internal fun doubleTapLabelRes(action: DoubleTapAction): Int = when (action) {
    DoubleTapAction.LOCK_SCREEN -> R.string.settings_gesture_lock_screen
    DoubleTapAction.NONE -> R.string.settings_gesture_none
}

internal fun animationSpeedLabelRes(speed: AnimationSpeed): Int = when (speed) {
    AnimationSpeed.SLOW -> R.string.settings_animation_slow
    AnimationSpeed.NORMAL -> R.string.settings_animation_normal
    AnimationSpeed.FAST -> R.string.settings_animation_fast
    AnimationSpeed.OFF -> R.string.settings_animation_off
}

internal fun uiStyleLabelRes(style: UiStyle): Int = when (style) {
    UiStyle.EXPRESSIVE -> R.string.settings_ui_style_expressive
    UiStyle.CLASSIC -> R.string.settings_ui_style_classic
}

internal fun uiDensityLabelRes(density: UiDensity): Int = when (density) {
    UiDensity.SPACIOUS -> R.string.settings_ui_style_density_spacious
    UiDensity.COMFORTABLE -> R.string.settings_ui_style_density_comfortable
    UiDensity.COMPACT -> R.string.settings_ui_style_density_compact
}

internal fun uiBorderColorLabelRes(color: UiBorderColor): Int = when (color) {
    UiBorderColor.KENAR -> R.string.settings_ui_style_border_color_kenar
    UiBorderColor.VURGU -> R.string.settings_ui_style_border_color_vurgu
    UiBorderColor.YAZI -> R.string.settings_ui_style_border_color_yazi
}

internal fun cornerStyleLabelRes(style: CornerStyle): Int = when (style) {
    CornerStyle.MATERIAL -> R.string.settings_ui_style_corner_material
    CornerStyle.FIXED -> R.string.settings_ui_style_corner_fixed
}

internal fun buttonColorRoleLabelRes(role: ButtonColorRole): Int = when (role) {
    ButtonColorRole.PRIMARY -> R.string.settings_ui_style_button_primary
    ButtonColorRole.SECONDARY -> R.string.settings_ui_style_button_secondary
    ButtonColorRole.TERTIARY -> R.string.settings_ui_style_button_tertiary
    ButtonColorRole.NEUTRAL -> R.string.settings_ui_style_button_neutral
}

internal fun shadowDirectionLabelRes(direction: ShadowDirection): Int = when (direction) {
    ShadowDirection.TOP -> R.string.settings_ui_style_shadow_top
    ShadowDirection.TOP_LEFT -> R.string.settings_ui_style_shadow_top_left
}

// ============================================================================================
// Reusable DMS-style settings controls (v10 UI Style: 24 dp outer cards with 2 dp gaps,
// accent+check segmented selector, +/- stepper thick-track slider with reset button, dropdown pill).
// Yeniden kullanılabilir DMS tarzı ayar bileşenleri (v10 Arayüz stili: 24 dp dış köşeli ve 2 dp
// aralıklı kartlar, vurgu+✓ segmentli seçici, +/- kalın izli kaydırıcı + ↺ sıfırlama, açılır hap).
// ============================================================================================

/**
 * Stacked DMS card group: outer 24 dp corner clipping inner rows separated by 2 dp surface gaps.
 * Yığılmış DMS kart grubu: 24 dp dış köşe içinde 2 dp zemin ayracıyla ayrılan satırlar.
 */
@Composable
internal fun DmsCardGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RubyTheme.corners.shape(24.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        content = content,
    )
}

/**
 * Single row surface inside [DmsCardGroup], backed by [RubySurface] so layerOutline and density apply.
 * [DmsCardGroup] içindeki tek satır yüzeyi; katman kenarı ve yoğunluk için [RubySurface] kullanır.
 */
@Composable
internal fun DmsCardRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val surfaces = RubyTheme.surfaces
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    // The group clips its outer 24 dp corners, but each row draws its own outline. If the row kept
    // a 6 dp shape there, the clip would cut its outline at the group's corners. So the row learns
    // from its placement whether it is first/last and rounds those outer corners itself.
    // Grup dış 24 dp köşeyi keser ama her satır kendi kenarını çizer. Satır 6 dp kalsaydı kesim,
    // grubun köşelerinde kenarı koparırdı. Bu yüzden satır yerleşiminden ilk/son olduğunu öğrenip
    // dış köşelerini kendisi yuvarlar.
    var isFirst by remember { mutableStateOf(false) }
    var isLast by remember { mutableStateOf(false) }
    val outer = 24.dp
    val inner = 6.dp
    val shape = corners.shape(
        topStart = if (isFirst) outer else inner,
        topEnd = if (isFirst) outer else inner,
        bottomEnd = if (isLast) outer else inner,
        bottomStart = if (isLast) outer else inner,
    )
    RubySurface(
        modifier = modifier
            .fillMaxWidth()
            .onPlaced { coords ->
                val parentHeight = coords.parentLayoutCoordinates?.size?.height ?: return@onPlaced
                val top = coords.positionInParent().y
                isFirst = top < 1f
                isLast = top + coords.size.height >= parentHeight - 1f
            },
        role = SurfaceRole.CARD,
        shape = shape,
        color = RubyTheme.colors.yuzey2,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(role = Role.Button) {
                            haptics.tick()
                            onClick()
                        }
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = surfaces.spacing(16.dp), vertical = surfaces.spacing(12.dp)),
            content = content,
        )
    }
}

/**
 * DMS segmented selector: active segment fills with `vurgu` and shows a leading `✓` check icon.
 * DMS segmentli seçici: seçili bölme `vurgu` zemin ve başında `✓` onay simgesi taşır.
 */
@Composable
internal fun <T> DmsSegmentedSelector(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val surfaces = RubyTheme.surfaces
    val haptics = rememberRubyHaptics()
    val pill = corners.pill

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(surfaces.rowMinHeight(44.dp))
            .alpha(if (enabled) 1f else 0.42f)
            .clip(pill)
            .background(colors.yuzey3)
            .padding(3.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(pill)
                    .background(if (isSelected) colors.vurgu else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = {
                            haptics.tick()
                            onSelect(value)
                        },
                    )
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = RubyIcons.Check,
                        contentDescription = null,
                        tint = colors.vurguUstu,
                        modifier = Modifier.size(15.dp),
                    )
                }
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (isSelected) colors.vurguUstu else colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Compact value badge pill (e.g. `50`, `94%`, `1.0 dp`) placed on slider headers.
 * Kaydırıcı başlıklarında kullanılan küçük değer rozeti (ör. `50`, `%94`, `1,0 dp`).
 */
@Composable
internal fun DmsValuePill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .clip(RubyTheme.corners.pill)
            .background(colors.yuzey3)
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.yazi,
            maxLines = 1,
        )
    }
}

/**
 * DMS stepper slider: 44 dp `−` and `+` buttons stepping by [step], thick filled track with a crisp
 * vertical handle bar in the middle, and a trailing 44 dp `↺` reset button shown only when [value]
 * differs from [defaultValue].
 *
 * DMS adımlı kaydırıcı: [step] kadar değiştiren 44 dp `−` ve `+` düğmeleri, ortada kalın dolu iz ve
 * dikey tutamaç, değer [defaultValue]'dan farklıysa sağda beliren 44 dp `↺` sıfırlama düğmesi.
 */
@Composable
internal fun DmsStepperSlider(
    value: Float,
    defaultValue: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    step: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    onReset: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val minV = valueRange.start
    val maxV = valueRange.endInclusive
    val span = (maxV - minV).coerceAtLeast(0.0001f)
    val clamped = value.coerceIn(minV, maxV)
    val fraction = ((clamped - minV) / span).coerceIn(0f, 1f)
    val isModified = abs(clamped - defaultValue) > (step * 0.25f)

    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onValueChangeFinished)

    fun quantize(raw: Float): Float {
        val steps = ((raw - minV) / step).roundToInt()
        return (minV + steps * step).coerceIn(minV, maxV)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Left minus button (44 dp touch target). / Sol eksi düğmesi (44 dp dokunma alanı).
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(
                    enabled = enabled && clamped > minV + 0.0001f,
                    role = Role.Button,
                    onClick = {
                        haptics.tick()
                        val next = quantize(clamped - step)
                        onValueChange(next)
                        onValueChangeFinished()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.yuzey3),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Remove,
                    contentDescription = stringResource(R.string.settings_ui_style_decrease_cd),
                    tint = colors.yazi,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Thick filled track with vertical handle bar. / Kalın dolu iz ve dikey tutamaç.
        Box(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .pointerInput(enabled, minV, maxV, step) {
                    if (!enabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        fun updateFromX(x: Float) {
                            val w = size.width.toFloat().coerceAtLeast(1f)
                            val f = (x / w).coerceIn(0f, 1f)
                            currentOnValueChange(quantize(minV + f * span))
                        }
                        updateFromX(down.position.x)
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                currentOnFinished()
                                break
                            }
                            change.consume()
                            updateFromX(change.position.x)
                        }
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            val activeTrackColor = colors.vurgu
            val inactiveTrackColor = colors.yuzey3
            val handleGapColor = colors.yuzey2
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp),
            ) {
                val w = size.width
                val h = size.height
                val trackH = 12.dp.toPx()
                val trackTop = (h - trackH) * 0.5f
                val trackRadius = trackH * 0.5f
                val handleW = 4.dp.toPx()
                val handleH = 24.dp.toPx()
                val gapPx = 4.dp.toPx()
                val handleCenterX = (fraction * (w - handleW) + handleW * 0.5f).coerceIn(handleW * 0.5f, w - handleW * 0.5f)

                // Inactive background track / Pasif arka iz
                drawRoundRect(
                    color = inactiveTrackColor,
                    topLeft = Offset(0f, trackTop),
                    size = Size(w, trackH),
                    cornerRadius = CornerRadius(trackRadius, trackRadius),
                )

                // Active filled track stopping just before the vertical handle gap / Dolu etkin iz
                val activeEnd = (handleCenterX - handleW * 0.5f - gapPx).coerceAtLeast(0f)
                if (activeEnd > 0.5f) {
                    drawRoundRect(
                        color = activeTrackColor,
                        topLeft = Offset(0f, trackTop),
                        size = Size(activeEnd, trackH),
                        cornerRadius = CornerRadius(trackRadius, trackRadius),
                    )
                }

                // Clear small gap around handle so the vertical bar reads crisply / Tutamaç boşluğu
                drawRect(
                    color = handleGapColor,
                    topLeft = Offset((handleCenterX - handleW * 0.5f - gapPx).coerceAtLeast(0f), trackTop),
                    size = Size(handleW + gapPx * 2f, trackH),
                )

                // Vertical pill handle bar / Dikey tutamaç çubuğu
                drawRoundRect(
                    color = activeTrackColor,
                    topLeft = Offset(handleCenterX - handleW * 0.5f, (h - handleH) * 0.5f),
                    size = Size(handleW, handleH),
                    cornerRadius = CornerRadius(handleW * 0.5f, handleW * 0.5f),
                )
            }
        }

        // Right plus button (44 dp touch target). / Sağ artı düğmesi (44 dp dokunma alanı).
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(
                    enabled = enabled && clamped < maxV - 0.0001f,
                    role = Role.Button,
                    onClick = {
                        haptics.tick()
                        val next = quantize(clamped + step)
                        onValueChange(next)
                        onValueChangeFinished()
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.yuzey3),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Add,
                    contentDescription = stringResource(R.string.settings_ui_style_increase_cd),
                    tint = colors.yazi,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        // Reset button shown only when value differs from default. / Yalnız değer varsayılandan farklıysa ↺ göster.
        if (isModified && onReset != null) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(
                        enabled = enabled,
                        role = Role.Button,
                        onClick = {
                            haptics.tick()
                            onReset()
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Replay,
                    contentDescription = stringResource(R.string.settings_ui_style_reset_value_cd),
                    tint = colors.yazi2,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Compact pill dropdown trigger with an optional leading color swatch dot and trailing chevron.
 * Başında isteğe bağlı renk noktası ve sonunda aşağı ok bulunan kompakt açılır hap düğmesi.
 */
@Composable
internal fun DmsDropdownPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    dotColor: Color? = null,
    enabled: Boolean = true,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val pill = corners.pill

    Row(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 36.dp)
            .alpha(if (enabled) 1f else 0.42f)
            .clip(pill)
            .background(colors.yuzey3)
            .border(BorderStroke(1.dp, colors.kenarInce), pill)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dotColor != null) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(BorderStroke(1.dp, colors.kenar), CircleShape),
            )
        }
        if (label != null) {
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = RubyIcons.ArrowDropDown,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(18.dp),
        )
    }
}

internal fun hapticsLevelLabelRes(level: HapticsLevel): Int = when (level) {
    HapticsLevel.OFF -> R.string.settings_haptics_off
    HapticsLevel.LIGHT -> R.string.settings_haptics_light
    HapticsLevel.STRONG -> R.string.settings_haptics_strong
}

internal fun widgetKindLabelRes(kind: WidgetKind): Int = when (kind) {
    WidgetKind.GLANCE -> R.string.settings_widget_glance
    WidgetKind.MUSIC -> R.string.settings_widget_music
    WidgetKind.MUSIC_COMPACT -> R.string.settings_widget_music_compact
    WidgetKind.AGENDA -> R.string.settings_widget_agenda
    WidgetKind.CALENDAR_MONTH -> R.string.settings_widget_calendar_month
    WidgetKind.CLOCK -> R.string.settings_widget_clock
    WidgetKind.WEATHER -> R.string.settings_widget_weather
    WidgetKind.PHOTO -> R.string.settings_widget_photo
    WidgetKind.BATTERY -> R.string.settings_widget_battery
    WidgetKind.NOTE -> R.string.settings_widget_note
    WidgetKind.TIMER -> R.string.settings_widget_timer
    WidgetKind.STORAGE -> R.string.settings_widget_storage
    WidgetKind.QUICK -> R.string.settings_widget_quick
    WidgetKind.CONTACTS -> R.string.settings_widget_contacts
}

internal fun webSearchEngineLabelRes(engine: WebSearchEngine): Int = when (engine) {
    WebSearchEngine.GOOGLE -> R.string.settings_engine_google
    WebSearchEngine.DUCKDUCKGO -> R.string.settings_engine_duckduckgo
    WebSearchEngine.STARTPAGE -> R.string.settings_engine_startpage
    WebSearchEngine.BING -> R.string.settings_engine_bing
}

internal fun searchProviderLabelRes(providerId: String): Int = when (providerId) {
    SearchProviderIds.APPS -> R.string.settings_search_source_apps
    SearchProviderIds.SHORTCUTS -> R.string.settings_search_source_shortcuts
    SearchProviderIds.FILES -> R.string.settings_search_source_files
    SearchProviderIds.WEB -> R.string.settings_search_source_web
    SearchProviderIds.CONTACTS -> R.string.settings_search_source_contacts
    SearchProviderIds.SETTINGS -> R.string.settings_search_source_settings
    SearchProviderIds.CALCULATOR -> R.string.settings_search_source_calculator
    else -> R.string.settings_search_source_apps
}

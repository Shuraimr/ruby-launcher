// WallpaperStyleScreen: live preview, wallpaper picker (no Android chooser), colour schemes,
// theme, UI corner roundness, font, and icon style/shape/corner/size/labels.
// WallpaperStyleScreen: canlı önizleme, duvar kâğıdı seçimi (Android seçicisi yok), renk şemaları,
// tema, arayüz köşeleri, yazı tipi ve simge stili/şekli/köşesi/boyutu/etiketleri.
package com.shurai.ruby.feature.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.RubySlider
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyColorSchemes
import com.shurai.ruby.core.designsystem.theme.RubyCornersOverride
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.fontFamily
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.feature.settings.R
import com.shurai.ruby.feature.settings.vm.WallpaperStyleEvent
import com.shurai.ruby.feature.settings.vm.WallpaperStyleUiState
import com.shurai.ruby.feature.settings.vm.WallpaperStyleViewModel
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val COLOR_SWATCH_ORDER = listOf(
    ColorSchemeId.DINAMIK,
    ColorSchemeId.TELA,
    ColorSchemeId.YAKUT,
    ColorSchemeId.GECE,
    ColorSchemeId.LAVANTA,
    ColorSchemeId.KEHRIBAR,
)

private val ICON_STYLE_ORDER = listOf(
    IconStyle.DEPTH,
    IconStyle.TONAL,
    IconStyle.GLASS,
    IconStyle.SYSTEM,
    IconStyle.ORIGINAL,
)

private val FONT_ORDER = listOf(FontChoice.INTER, FontChoice.SYSTEM, FontChoice.ATKINSON, FontChoice.MAPLE_MONO)

@Composable
fun WallpaperStyleScreen(
    onBack: () -> Unit,
    refreshSignal: Int = 0,
    modifier: Modifier = Modifier,
    viewModel: WallpaperStyleViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onEvent(WallpaperStyleEvent.ApplyPickedPhoto(uri))
        }
    }

    LaunchedEffect(refreshSignal) {
        if (refreshSignal > 0) {
            viewModel.onEvent(WallpaperStyleEvent.RefreshSystemState)
        }
    }

    WallpaperStyleContent(
        state = state,
        onEvent = viewModel::onEvent,
        onPickPhoto = {
            if (!state.applyingPhoto) {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                )
            }
        },
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Stateless Wallpaper & style screen for direct previews and deterministic screenshot tests.
 * Keeps local slider draft values during drag so previews and UI corners update at 120 Hz without
 * hitting DataStore until the finger lifts.
 *
 * Doğrudan önizleme ve kararlı ekran görüntüsü testleri için durumsuz Duvar kâğıdı ve stil ekranı.
 * Kaydırıcı sürüklenirken DataStore'a yazmadan canlı önizleme için yerel taslak değer tutar;
 * parmak kalkınca DataStore'a kaydeder.
 */
@Composable
fun WallpaperStyleContent(
    state: WallpaperStyleUiState,
    onEvent: (WallpaperStyleEvent) -> Unit,
    onPickPhoto: () -> Unit = {},
    onBack: () -> Unit = {},
    scrollState: ScrollState = rememberScrollState(),
    modifier: Modifier = Modifier,
) {
    var draftIconCorner by remember(state.settings.iconCornerPercent) {
        mutableIntStateOf(state.settings.iconCornerPercent)
    }
    var draftUiCorner by remember(state.settings.uiCornerPercent) {
        mutableIntStateOf(state.settings.uiCornerPercent)
    }

    // Override RubyTheme.corners locally so dragging the UI corners slider morphs this screen live.
    // Arayüz köşeleri kaydırıcısı sürüklenirken ekranın kendisi canlı değişsin diye köşeleri yerel ezer.
    RubyCornersOverride(uiCornerPercent = draftUiCorner) {
        val colors = RubyTheme.colors

        Column(
            modifier = modifier
                .fillMaxSize()
                .background(colors.yuzey1)
                .windowInsetsPadding(WindowInsets.statusBars),
        ) {
            SettingsTopBar(
                title = stringResource(R.string.settings_wallpaper_style),
                onBack = onBack,
                showDivider = scrollState.value > 0,
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                // Live miniature home preview. / Gerçek bileşenlerle canlı küçük ana ekran önizlemesi.
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    LiveHomePreviewPhone(
                        wallpaperKind = state.settings.wallpaperKind,
                        photoVersion = state.settings.wallpaperPhotoVersion,
                        iconStyle = state.settings.iconStyle,
                        iconShape = state.settings.iconShape,
                        iconCornerPercent = draftIconCorner,
                        glanceEnabled = state.settings.glanceEnabled,
                        dockKeys = state.previewDockKeys,
                        systemWallpaperColors = state.systemWallpaperColors,
                    )
                }

                // Wallpaper row. / Duvar kâğıdı satırı.
                Column {
                    SettingsGroupTitle(
                        text = stringResource(R.string.settings_wallpaper_section),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WallpaperOptionTile(
                            label = stringResource(R.string.settings_wallpaper_ruby),
                            selected = state.settings.wallpaperKind == WallpaperKind.RUBY,
                            onClick = { onEvent(WallpaperStyleEvent.SetWallpaperKind(WallpaperKind.RUBY)) },
                        ) {
                            RubyWallpaper(
                                dark = RubyTheme.isDark,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        WallpaperOptionTile(
                            label = stringResource(R.string.settings_wallpaper_current_system),
                            selected = state.settings.wallpaperKind == WallpaperKind.SYSTEM,
                            onClick = { onEvent(WallpaperStyleEvent.SetWallpaperKind(WallpaperKind.SYSTEM)) },
                        ) {
                            SystemWallpaperSwatch(
                                wallpaperColors = state.systemWallpaperColors,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        WallpaperOptionTile(
                            label = stringResource(R.string.settings_wallpaper_my_photos),
                            selected = state.settings.wallpaperKind == WallpaperKind.PHOTO,
                            onClick = onPickPhoto,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(colors.yuzey2),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Once a photo exists, the tile shows it with a small "change" badge.
                                // Fotoğraf varsa kutu onu gösterir, üstünde küçük bir "değiştir" simgesi durur.
                                if (state.settings.wallpaperPhotoVersion > 0L && !state.applyingPhoto) {
                                    PhotoWallpaper(
                                        version = state.settings.wallpaperPhotoVersion,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(colors.yuzey1),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = RubyIcons.PhotoLibrary,
                                            contentDescription = null,
                                            tint = colors.yazi,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else if (state.applyingPhoto) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = colors.vurgu,
                                        trackColor = colors.yuzey3,
                                        strokeWidth = 2.5.dp,
                                    )
                                } else {
                                    Icon(
                                        imageVector = RubyIcons.PhotoLibrary,
                                        contentDescription = null,
                                        tint = colors.yazi,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        }
                    }
                    // Says plainly where the choice applies; a failed photo copy is reported in the same spot.
                    // Seçimin nerede geçerli olduğunu açıkça söyler; fotoğraf kopyalanamazsa aynı yerde yazar.
                    Text(
                        text = stringResource(
                            if (state.photoFailed) R.string.settings_wallpaper_photo_failed else R.string.settings_wallpaper_scope_note,
                        ),
                        fontSize = 13.sp,
                        color = if (state.photoFailed) colors.yazi else colors.yazi2,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    )
                }

                // Colour scheme swatches. / Renk şeması daireleri.
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_color))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp)
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        COLOR_SWATCH_ORDER.forEach { scheme ->
                            ColorSchemeCircle(
                                scheme = scheme,
                                selected = state.settings.colorScheme == scheme,
                                systemWallpaperColors = state.systemWallpaperColors,
                                onClick = { onEvent(WallpaperStyleEvent.SetColorScheme(scheme)) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val caption = if (state.settings.colorScheme == ColorSchemeId.DINAMIK) {
                        stringResource(R.string.settings_scheme_dinamik_caption)
                    } else {
                        stringResource(colorSchemeLabelRes(state.settings.colorScheme))
                    }
                    Text(
                        text = caption,
                        fontSize = 13.sp,
                        color = colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }

                // Theme segmented control. / Tema bölmeli seçici.
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_theme))
                    ThemeSegmentedSelector(
                        selected = state.settings.themeMode,
                        onSelect = { onEvent(WallpaperStyleEvent.SetThemeMode(it)) },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                // UI corners slider (0..100, step 10). / Arayüz köşeleri kaydırıcısı (0..100, adım 10).
                // The card already carries the title; a group title above it would repeat it.
                // Kart başlığı zaten taşıyor; üstte bir grup başlığı onu tekrarlardı.
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    CornerSliderCard(
                        title = stringResource(R.string.settings_ui_corners),
                        valueLabel = stringResource(R.string.settings_percent_value, draftUiCorner),
                        leftLabel = stringResource(R.string.settings_ui_corners_sharp),
                        rightLabel = stringResource(R.string.settings_ui_corners_round),
                        value = draftUiCorner.toFloat(),
                        valueRange = Settings.MIN_UI_CORNER_PERCENT.toFloat()..Settings.MAX_UI_CORNER_PERCENT.toFloat(),
                        steps = 9,
                        onValueChange = { raw ->
                            draftUiCorner = ((raw / 10f).roundToInt() * 10)
                                .coerceIn(Settings.MIN_UI_CORNER_PERCENT, Settings.MAX_UI_CORNER_PERCENT)
                        },
                        onValueChangeFinished = {
                            onEvent(WallpaperStyleEvent.SetUiCorner(draftUiCorner))
                        },
                    )
                }

                // Font picker: each tile previews "Aa" in its own font. / Yazı tipi seçici: her kutu "Aa"yı kendi yazı tipiyle gösterir.
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_font))
                    FontSelector(
                        selected = state.settings.font,
                        onSelect = { onEvent(WallpaperStyleEvent.SetFont(it)) },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                // Icons section: style picker (5 live tiles) + shape + corner slider + size + labels.
                // Simgeler: stil seçici (5 canlı kutu) + şekil + köşe kaydırıcısı + boyut + etiketler.
                Column {
                    SettingsGroupTitle(
                        text = stringResource(R.string.settings_icons_section),
                        modifier = Modifier.padding(horizontal = 12.dp),
                    )
                    IconStyleSelector(
                        selected = state.settings.iconStyle,
                        sampleKey = state.previewDockKeys.firstOrNull(),
                        iconShape = state.settings.iconShape,
                        iconCornerPercent = draftIconCorner,
                        onSelect = { onEvent(WallpaperStyleEvent.SetIconStyle(it)) },
                    )
                    Text(
                        text = stringResource(iconStyleDescriptionRes(state.settings.iconStyle)),
                        fontSize = 13.sp,
                        color = colors.yazi2,
                        modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 10.dp),
                    )
                }

                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column {
                        SettingsGroupTitle(text = stringResource(R.string.settings_icon_shape))
                        SegmentedOptionBar(
                            options = IconShape.entries.map { shape ->
                                shape to stringResource(iconShapeLabelRes(shape))
                            },
                            selected = state.settings.iconShape,
                            onSelect = { onEvent(WallpaperStyleEvent.SetIconShape(it)) },
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    if (state.settings.iconShape == IconShape.ROUNDED) {
                        CornerSliderCard(
                            title = stringResource(R.string.settings_icon_corner),
                            valueLabel = stringResource(R.string.settings_percent_value, draftIconCorner),
                            leftLabel = stringResource(R.string.settings_icon_corner_square),
                            rightLabel = stringResource(R.string.settings_icon_corner_circle),
                            value = draftIconCorner.toFloat(),
                            valueRange = Settings.MIN_ICON_CORNER_PERCENT.toFloat()..Settings.MAX_ICON_CORNER_PERCENT.toFloat(),
                            steps = 24,
                            onValueChange = { raw ->
                                draftIconCorner = ((raw / 2f).roundToInt() * 2)
                                    .coerceIn(Settings.MIN_ICON_CORNER_PERCENT, Settings.MAX_ICON_CORNER_PERCENT)
                            },
                            onValueChangeFinished = {
                                onEvent(WallpaperStyleEvent.SetIconCorner(draftIconCorner))
                            },
                        )
                    }
                }

                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_icon_size))
                    SegmentedOptionBar(
                        options = IconSize.entries.map { size ->
                            size to "${stringResource(iconSizeLabelRes(size))} (${size.dp})"
                        },
                        selected = state.settings.iconSize,
                        onSelect = { onEvent(WallpaperStyleEvent.SetIconSize(it)) },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_icon_labels))
                    SegmentedOptionBar(
                        options = IconLabels.entries.map { option ->
                            option to stringResource(iconLabelsLabelRes(option))
                        },
                        selected = state.settings.labels,
                        onSelect = { onEvent(WallpaperStyleEvent.SetIconLabels(it)) },
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Horizontally scrollable 5-tile icon style selector. Each tile renders a real app icon at 48 dp
 * in that style; the selected tile gets a `ton` border + check badge.
 *
 * Yatay kaydırılabilir 5 kutuluk simge stili seçici. Her kutu gerçek bir uygulamanın simgesini
 * 48 dp boyutta o stilde çizer; seçili kutu `ton` kenar ve onay rozeti alır.
 */
@Composable
private fun IconStyleSelector(
    selected: IconStyle,
    sampleKey: AppKey?,
    iconShape: IconShape,
    iconCornerPercent: Int,
    onSelect: (IconStyle) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()
    val tileShape = corners.shape(16.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .selectableGroup(),
        // All five styles share the row equally (Figma E22/E23), so none hides off-screen.
        // Beş stil satırı eşit paylaşır (Figma E22/E23); hiçbiri ekran dışında saklanmaz.
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ICON_STYLE_ORDER.forEach { style ->
            val isSelected = style == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(tileShape)
                    .background(if (isSelected) colors.ton.copy(alpha = 0.22f) else colors.yuzey2)
                    .border(
                        BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) colors.ton else colors.kenar,
                        ),
                        tileShape,
                    )
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = {
                            haptics.tick()
                            onSelect(style)
                        },
                    )
                    .padding(top = 12.dp, bottom = 10.dp, start = 4.dp, end = 4.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (sampleKey != null) {
                        AppIconBadge(
                            key = sampleKey,
                            style = style,
                            cornerPercent = iconCornerPercent,
                            iconShape = iconShape,
                            size = 44.dp,
                        )
                    } else {
                        val fallbackShape = iconShape.toComposeShape(iconCornerPercent)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(fallbackShape)
                                .background(if (style == IconStyle.ORIGINAL) colors.vurgu else colors.ton),
                        )
                    }
                    Text(
                        text = stringResource(iconStyleLabelRes(style)),
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) colors.yazi else colors.yazi2,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.ton),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = RubyIcons.Check,
                            contentDescription = null,
                            tint = colors.tonUstu,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Grouped `yuzey2` card housing a discrete [RubySlider] with live percentage value and endpoint labels.
 * Canlı yüzde değeri ve uç etiketleriyle ayrık [RubySlider] barındıran `yuzey2` kart.
 */
@Composable
private fun CornerSliderCard(
    title: String,
    valueLabel: String,
    leftLabel: String,
    rightLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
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

/**
 * 184×398 dp miniature phone frame showing the real wallpaper, real styled dock badges, and search
 * pill — reacting immediately to every preference and live slider drag.
 *
 * 184×398 dp küçük telefon çerçevesi: gerçek duvar kâğıdını, seçili stilde gerçek dock simgelerini
 * ve arama hapını gösterir; her ayar değişiminde ve kaydırıcı sürüklenirken anında güncellenir.
 */
@Composable
private fun LiveHomePreviewPhone(
    wallpaperKind: WallpaperKind,
    photoVersion: Long,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    glanceEnabled: Boolean,
    dockKeys: List<AppKey>,
    systemWallpaperColors: SystemWallpaperColors,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val shape = corners.shape(28.dp)
    val dateLabel = remember {
        val locale = Locale.getDefault()
        val raw = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
        raw.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString() }
    }

    Box(
        modifier = Modifier
            .size(width = 184.dp, height = 398.dp)
            .clip(shape)
            .border(BorderStroke(2.dp, colors.kenar), shape),
    ) {
        WallpaperKindPreview(
            kind = wallpaperKind,
            photoVersion = photoVersion,
            systemWallpaperColors = systemWallpaperColors,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            if (glanceEnabled) {
                Text(
                    text = dateLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(start = 6.dp, top = 14.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            // Scaled floating panel with dock icons and search pill. / Küçültülmüş dock ve arama hapı paneli.
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = corners.shape(16.dp),
                color = colors.yuzey1,
                border = BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
                shadowElevation = 3.dp,
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (dockKeys.isNotEmpty()) {
                            dockKeys.take(HomeGrid.DOCK_SIZE).forEach { key ->
                                AppIconBadge(
                                    key = key,
                                    style = iconStyle,
                                    cornerPercent = iconCornerPercent,
                                    iconShape = iconShape,
                                    size = 30.dp,
                                )
                            }
                        } else {
                            val badgeShape = iconShape.toComposeShape(iconCornerPercent)
                            repeat(HomeGrid.DOCK_SIZE) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(badgeShape)
                                        .background(if (iconStyle == IconStyle.ORIGINAL) colors.yuzey3 else colors.ton),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(24.dp)
                            .clip(corners.pill)
                            .background(colors.yuzey3)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = RubyIcons.Search,
                            contentDescription = null,
                            tint = colors.yazi2,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 84×148 dp wallpaper tile with 3 dp vurgu selection border and top-right 24 dp check badge. */
@Composable
private fun WallpaperOptionTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    preview: @Composable BoxScope.() -> Unit,
) {
    val colors = RubyTheme.colors
    val shape = RubyTheme.corners.shape(16.dp)
    Column(
        modifier = Modifier
            .width(84.dp)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(width = 84.dp, height = 148.dp)
                .clip(shape)
                .border(
                    width = if (selected) 3.dp else 1.dp,
                    color = if (selected) colors.vurgu else colors.kenar,
                    shape = shape,
                ),
        ) {
            preview()
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(colors.vurgu),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RubyIcons.Check,
                        contentDescription = null,
                        tint = colors.vurguUstu,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) colors.yazi else colors.yazi2,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 48 dp scheme circle. Static schemes render their own dark `vurgu` accent; DINAMIK draws 3 slices
 * from the system WallpaperColors. Selected: 3 dp `yazi` inner ring + centered check icon.
 *
 * 48 dp şema dairesi. Sabit şemalar kendi koyu `vurgu` rengini çizer; DINAMIK sistem WallpaperColors'tan
 * 3 dilim çizer. Seçili: 3 dp `yazi` iç çerçeve + ortada onay simgesi.
 */
@Composable
private fun ColorSchemeCircle(
    scheme: ColorSchemeId,
    selected: Boolean,
    systemWallpaperColors: SystemWallpaperColors,
    onClick: () -> Unit,
) {
    val tokens = RubyTheme.colors
    val label = stringResource(colorSchemeLabelRes(scheme))
    val staticDark = RubyColorSchemes[scheme]?.first
    val dynamicPrimary = systemWallpaperColors.primary?.let(::Color) ?: tokens.vurgu
    val dynamicSecondary = systemWallpaperColors.secondary?.let(::Color) ?: tokens.ton
    val dynamicTertiary = systemWallpaperColors.tertiary?.let(::Color) ?: tokens.tonUstu

    // Choose a token-only checkmark tint that stays legible over both light and dark dynamic slices.
    // Hem açık hem koyu dinamik dilimlerde okunaklı kalan token tabanlı onay rengi seç.
    val darkToken = if (RubyTheme.isDark) tokens.zemin else tokens.yazi
    val lightToken = if (RubyTheme.isDark) tokens.yazi else tokens.zemin
    val checkTint = when {
        staticDark != null -> staticDark.vurguUstu
        dynamicPrimary.luminance() > 0.45f -> darkToken
        else -> lightToken
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .semantics { contentDescription = label }
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (staticDark != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(staticDark.vurgu),
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Top half + bottom-left + bottom-right 3-slice Material You swatch.
                // Üst yarım + sol alt + sağ alt 3 dilimli Material You örneği.
                drawArc(
                    color = dynamicPrimary,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                )
                drawArc(
                    color = dynamicSecondary,
                    startAngle = 90f,
                    sweepAngle = 90f,
                    useCenter = true,
                )
                drawArc(
                    color = dynamicTertiary,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = true,
                )
            }
        }

        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(BorderStroke(3.dp, tokens.yazi), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Check,
                    contentDescription = null,
                    tint = checkTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

/** Full-width 44 dp 3-way segmented theme picker (System / Dark / Light, selected uses `ton`). */
@Composable
private fun ThemeSegmentedSelector(
    selected: ThemeMode,
    onSelect: (ThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val pill = RubyTheme.corners.pill
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(pill)
            .background(colors.yuzey2)
            .border(BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)), pill)
            .padding(3.dp)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemeMode.entries.forEach { mode ->
            val isSelected = selected == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(pill)
                    .background(if (isSelected) colors.ton else Color.Transparent)
                    .selectable(
                        selected = isSelected,
                        role = Role.RadioButton,
                        onClick = { onSelect(mode) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(themeModeLabelRes(mode)),
                    fontSize = 14.sp,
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
 * Four equal tiles; the selected one gets the vurgu border. Names are drawn in the current UI font
 * so they stay readable, only the "Aa" sample uses the tile's own font.
 *
 * Dört eşit kutu; seçili olan vurgu kenarlığı alır. Adlar okunur kalsın diye arayüzün o anki yazı
 * tipiyle, yalnız "Aa" örneği kutunun kendi yazı tipiyle çizilir.
 */
@Composable
private fun FontSelector(
    selected: FontChoice,
    onSelect: (FontChoice) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val tileShape = RubyTheme.corners.shape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FONT_ORDER.forEach { font ->
            val isSelected = font == selected
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(tileShape)
                    .background(if (isSelected) colors.ton else colors.yuzey2)
                    .border(
                        BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) colors.vurgu else colors.kenar),
                        tileShape,
                    )
                    .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(font) })
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Aa",
                    fontFamily = font.fontFamily(),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isSelected) colors.tonUstu else colors.yazi,
                    maxLines = 1,
                )
                Text(
                    text = stringResource(fontLabelRes(font)),
                    fontSize = 12.sp,
                    color = if (isSelected) colors.tonUstu else colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

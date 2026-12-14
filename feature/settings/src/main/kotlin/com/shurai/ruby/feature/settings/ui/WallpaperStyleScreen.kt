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
import androidx.compose.ui.draw.alpha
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
import com.shurai.ruby.core.designsystem.component.RubySwitch
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyColorSchemes
import com.shurai.ruby.core.designsystem.theme.RubyCornersOverride
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.fontFamily
import com.shurai.ruby.core.designsystem.theme.paletteRubyColors
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.WallpaperAdjustments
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
import kotlin.math.abs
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
    onOpenWallpaperAdjust: () -> Unit = {},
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
        onOpenWallpaperAdjust = onOpenWallpaperAdjust,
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
    onOpenWallpaperAdjust: () -> Unit = {},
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
                        wallpaperAdjustments = state.settings.wallpaperAdjustments(),
                        iconStyle = state.settings.iconStyle,
                        iconShape = state.settings.iconShape,
                        iconCornerPercent = draftIconCorner,
                        glanceEnabled = state.settings.glanceEnabled,
                        dockKeys = state.previewDockKeys,
                        systemWallpaperColors = state.systemWallpaperColors,
                    )
                }

                // Wallpaper row. Tapping an already-selected tile opens W1 Wallpaper Adjust.
                // Duvar kâğıdı satırı. Seçili kutuya tekrar dokunmak W1 Duvar kâğıdı ayarlarını açar.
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
                        val isRubySelected = state.settings.wallpaperKind == WallpaperKind.RUBY
                        WallpaperOptionTile(
                            label = stringResource(R.string.settings_wallpaper_ruby),
                            selected = isRubySelected,
                            onClick = {
                                if (isRubySelected) {
                                    onOpenWallpaperAdjust()
                                } else {
                                    onEvent(WallpaperStyleEvent.SetWallpaperKind(WallpaperKind.RUBY))
                                }
                            },
                        ) {
                            RubyWallpaper(
                                dark = RubyTheme.isDark,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        val isSystemSelected = state.settings.wallpaperKind == WallpaperKind.SYSTEM
                        WallpaperOptionTile(
                            label = stringResource(R.string.settings_wallpaper_current_system),
                            selected = isSystemSelected,
                            onClick = {
                                if (isSystemSelected) {
                                    onOpenWallpaperAdjust()
                                } else {
                                    onEvent(WallpaperStyleEvent.SetWallpaperKind(WallpaperKind.SYSTEM))
                                }
                            },
                        ) {
                            SystemWallpaperSwatch(
                                wallpaperColors = state.systemWallpaperColors,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        val isPhotoSelected = state.settings.wallpaperKind == WallpaperKind.PHOTO
                        WallpaperOptionTile(
                            label = stringResource(R.string.settings_wallpaper_my_photos),
                            selected = isPhotoSelected,
                            onClick = {
                                when {
                                    isPhotoSelected && state.settings.wallpaperPhotoVersion > 0L -> onOpenWallpaperAdjust()
                                    state.settings.wallpaperPhotoVersion > 0L ->
                                        onEvent(WallpaperStyleEvent.SetWallpaperKind(WallpaperKind.PHOTO))
                                    else -> onPickPhoto()
                                }
                            },
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(colors.yuzey2),
                                contentAlignment = Alignment.Center,
                            ) {
                                // Once a photo exists, tapping the small gallery badge picks another photo,
                                // while tapping the selected tile opens Wallpaper Adjust (W1).
                                // Fotoğraf varsa küçük galeri rozetine dokunmak yeni fotoğraf seçer,
                                // seçili kutunun kendisine dokunmak Duvar kâğıdı ayarlarını (W1) açar.
                                if (state.settings.wallpaperPhotoVersion > 0L && !state.applyingPhoto) {
                                    PhotoWallpaper(
                                        version = state.settings.wallpaperPhotoVersion,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(colors.yuzey1)
                                            .clickable(role = Role.Button, onClick = onPickPhoto),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = RubyIcons.PhotoLibrary,
                                            contentDescription = stringResource(R.string.settings_wallpaper_change_photo_cd),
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
                    // Says plainly where the choice applies and hints that tapping the selected tile adjusts it.
                    // Seçimin nerede geçerli olduğunu ve seçili kutuya dokunarak ince ayar yapıldığını açıkça söyler.
                    Text(
                        text = stringResource(
                            if (state.photoFailed) R.string.settings_wallpaper_photo_failed else R.string.settings_wallpaper_scope_note,
                        ),
                        fontSize = 13.sp,
                        color = if (state.photoFailed) colors.yazi else colors.yazi2,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    SettingsGroupCard(modifier = Modifier.padding(horizontal = 12.dp)) {
                        SettingsRow(
                            icon = null,
                            title = stringResource(R.string.settings_sync_system_wallpaper),
                            subtitle = stringResource(R.string.settings_sync_system_wallpaper_sub),
                            role = Role.Switch,
                            onClick = {
                                onEvent(
                                    WallpaperStyleEvent.SetSyncSystemWallpaper(
                                        !state.settings.syncSystemWallpaper,
                                    ),
                                )
                            },
                            trailing = {
                                RubySwitch(
                                    checked = state.settings.syncSystemWallpaper,
                                    onCheckedChange = { checked ->
                                        onEvent(WallpaperStyleEvent.SetSyncSystemWallpaper(checked))
                                    },
                                )
                            },
                        )
                    }
                }

                // Auto-palette from wallpaper (W2 top). / Duvar kâğıdından otomatik tema (W2 üst).
                val extractedColors = state.extractedColors.ifEmpty { state.settings.extractedWallpaperColors }
                val closestPalette = state.matchedPalette ?: state.settings.themePalette
                val closestScheme = state.matchedColorScheme ?: state.settings.colorScheme
                val closestFlavor = state.matchedCatppuccinFlavor ?: state.settings.catppuccinFlavor
                val closestName = matchedThemeDisplayName(
                    palette = closestPalette,
                    colorScheme = closestScheme,
                    catppuccinFlavor = closestFlavor,
                )
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_from_wallpaper_section))
                    SettingsGroupCard {
                        SettingsRow(
                            icon = null,
                            title = stringResource(R.string.settings_auto_palette_title),
                            subtitle = stringResource(R.string.settings_auto_palette_closest, closestName),
                            role = Role.Switch,
                            onClick = {
                                onEvent(
                                    WallpaperStyleEvent.SetAutoPaletteFromWallpaper(
                                        !state.settings.autoPaletteFromWallpaper,
                                    ),
                                )
                            },
                            trailing = {
                                RubySwitch(
                                    checked = state.settings.autoPaletteFromWallpaper,
                                    onCheckedChange = { checked ->
                                        onEvent(WallpaperStyleEvent.SetAutoPaletteFromWallpaper(checked))
                                    },
                                )
                            },
                        )
                        if (extractedColors.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_extracted_colors),
                                    fontSize = 12.sp,
                                    color = colors.yazi2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    extractedColors.take(4).forEach { argb ->
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(Color(argb))
                                                .border(BorderStroke(1.dp, colors.kenarInce), CircleShape),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Colour scheme swatches (RUBY palette only; dimmed when another palette is active).
                // Renk şeması daireleri (yalnız RUBY paleti için; başka palet seçiliyken soluk).
                val isRubyPalette = state.settings.themePalette == ThemePalette.RUBY
                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
                    SettingsGroupTitle(text = stringResource(R.string.settings_color))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 4.dp)
                            .alpha(if (isRubyPalette) 1f else 0.38f)
                            .selectableGroup(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        COLOR_SWATCH_ORDER.forEach { scheme ->
                            ColorSchemeCircle(
                                scheme = scheme,
                                selected = isRubyPalette && state.settings.colorScheme == scheme,
                                enabled = isRubyPalette,
                                systemWallpaperColors = state.systemWallpaperColors,
                                onClick = { onEvent(WallpaperStyleEvent.SetColorScheme(scheme)) },
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    val caption = when {
                        !isRubyPalette -> stringResource(R.string.settings_scheme_unused_with_palette)
                        state.settings.colorScheme == ColorSchemeId.DINAMIK ->
                            stringResource(R.string.settings_scheme_dinamik_caption)
                        else -> stringResource(colorSchemeLabelRes(state.settings.colorScheme))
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

                // Built-in theme palettes grid (2 columns, 96 dp cards, corner 20 dp) + Catppuccin flavour.
                // Yerleşik tema paletleri ızgarası (2 sütun, 96 dp kart, köşe 20 dp) + Catppuccin tadı.
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column {
                        SettingsGroupTitle(text = stringResource(R.string.settings_palettes_section))
                        ThemePaletteGrid(
                            selectedPalette = state.settings.themePalette,
                            rubyScheme = state.settings.colorScheme,
                            catppuccinFlavor = state.settings.catppuccinFlavor,
                            onSelectPalette = { onEvent(WallpaperStyleEvent.SetThemePalette(it)) },
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }

                    if (state.settings.themePalette == ThemePalette.CATPPUCCIN) {
                        Column {
                            SettingsGroupTitle(text = stringResource(R.string.settings_catppuccin_flavor))
                            SegmentedOptionBar(
                                options = CatppuccinFlavor.entries.map { flavor ->
                                    flavor to stringResource(catppuccinFlavorLabelRes(flavor))
                                },
                                selected = state.settings.catppuccinFlavor,
                                onSelect = { onEvent(WallpaperStyleEvent.SetCatppuccinFlavor(it)) },
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_catppuccin_flavor_note),
                                fontSize = 12.sp,
                                color = colors.yazi2,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                            )
                        }
                    }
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

                // H2 Corners group: UI corners slider + App icon corners slider (always visible) + 4 live 48 dp previews.
                // H2 Köşeler grubu: Arayüz köşeleri kaydırıcısı + Uygulama simgesi köşeleri (her zaman görünür) + 4 canlı 48 dp önizleme.
                CornersGroupSection(
                    draftUiCorner = draftUiCorner,
                    draftIconCorner = draftIconCorner,
                    iconShape = state.settings.iconShape,
                    onUiCornerChange = { raw ->
                        draftUiCorner = ((raw / 10f).roundToInt() * 10)
                            .coerceIn(Settings.MIN_UI_CORNER_PERCENT, Settings.MAX_UI_CORNER_PERCENT)
                    },
                    onUiCornerCommit = { onEvent(WallpaperStyleEvent.SetUiCorner(draftUiCorner)) },
                    onIconCornerChange = { raw ->
                        val next = ((raw / 2f).roundToInt() * 2)
                            .coerceIn(Settings.MIN_ICON_CORNER_PERCENT, Settings.MAX_ICON_CORNER_PERCENT)
                        draftIconCorner = next
                        if (state.settings.iconShape != IconShape.ROUNDED) {
                            onEvent(WallpaperStyleEvent.SetIconCorner(next))
                        }
                    },
                    onIconCornerCommit = {
                        onEvent(WallpaperStyleEvent.SetIconCorner(draftIconCorner))
                    },
                    onIconCornerPresetClick = { preset ->
                        draftIconCorner = preset
                        onEvent(WallpaperStyleEvent.SetIconCorner(preset))
                    },
                    modifier = Modifier.padding(horizontal = 12.dp),
                )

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

                Column(modifier = Modifier.padding(horizontal = 12.dp)) {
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
 * H2 Corners group: UI corners slider + always-visible App icon corners slider + 4 live 48 dp
 * corner presets (0, 16, 32, 50) where the closest preset highlights in `vurgu`.
 *
 * H2 Köşeler grubu: Arayüz köşeleri kaydırıcısı + her zaman görünür Uygulama simgesi köşeleri
 * kaydırıcısı + 4 canlı 48 dp önizleme (0, 16, 32, 50; en yakın olan `vurgu` renkli).
 */
@Composable
private fun CornersGroupSection(
    draftUiCorner: Int,
    draftIconCorner: Int,
    @Suppress("UNUSED_PARAMETER") iconShape: IconShape,
    onUiCornerChange: (Float) -> Unit,
    onUiCornerCommit: () -> Unit,
    onIconCornerChange: (Float) -> Unit,
    onIconCornerCommit: () -> Unit,
    onIconCornerPresetClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val presets = ICON_CORNER_PREVIEW_PRESETS
    val closestPreset = presets.minByOrNull { abs(it - draftIconCorner) } ?: 32

    Column(modifier = modifier.fillMaxWidth()) {
        SettingsGroupTitle(text = stringResource(R.string.settings_corners_section))
        SettingsGroupCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. UI corners slider / 1. Arayüz köşeleri kaydırıcısı
                CornerSliderBlock(
                    title = stringResource(R.string.settings_ui_corners),
                    valueLabel = stringResource(R.string.settings_percent_value, draftUiCorner),
                    leftLabel = stringResource(R.string.settings_ui_corners_sharp),
                    rightLabel = stringResource(R.string.settings_ui_corners_round),
                    value = draftUiCorner.toFloat(),
                    valueRange = Settings.MIN_UI_CORNER_PERCENT.toFloat()..Settings.MAX_UI_CORNER_PERCENT.toFloat(),
                    steps = 9,
                    onValueChange = onUiCornerChange,
                    onValueChangeFinished = onUiCornerCommit,
                )

                // 2. App icon corners slider (always shown) / 2. Uygulama simgesi köşeleri (hep görünür)
                CornerSliderBlock(
                    title = stringResource(R.string.settings_icon_corners_title),
                    valueLabel = stringResource(R.string.settings_percent_value, draftIconCorner),
                    leftLabel = stringResource(R.string.settings_icon_corner_square),
                    rightLabel = stringResource(R.string.settings_icon_corner_circle),
                    value = draftIconCorner.toFloat(),
                    valueRange = Settings.MIN_ICON_CORNER_PERCENT.toFloat()..Settings.MAX_ICON_CORNER_PERCENT.toFloat(),
                    steps = 24,
                    onValueChange = onIconCornerChange,
                    onValueChangeFinished = onIconCornerCommit,
                )

                // 3. Four live 48 dp corner previews (0, 16, 32, 50) / 3. 4 canlı 48 dp önizleme
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    presets.forEach { preset ->
                        val isClosest = preset == closestPreset
                        val previewShape = IconShape.ROUNDED.toComposeShape(preset)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(previewShape)
                                .background(if (isClosest) colors.vurgu else colors.yuzey3)
                                .selectable(
                                    selected = isClosest,
                                    role = Role.RadioButton,
                                    onClick = {
                                        haptics.tick()
                                        onIconCornerPresetClick(preset)
                                    },
                                ),
                        )
                    }
                }
            }
        }
        Text(
            text = stringResource(R.string.settings_icon_corners_hint),
            fontSize = 12.sp,
            color = colors.yazi2,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
        )
    }
}

@Composable
private fun CornerSliderBlock(
    title: String,
    valueLabel: String,
    leftLabel: String,
    rightLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
) {
    val colors = RubyTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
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
                color = colors.yazi2,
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

private val ICON_CORNER_PREVIEW_PRESETS = listOf(0, 16, 32, 50)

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
 * 2-column grid of built-in theme palettes (96 dp tall, 20 dp corners).
 * Each card displays the palette's base background, 3 colour dots + accent pill on top,
 * a bottom surface strip with the palette name, and a 2.5 dp accent border + check icon when selected.
 *
 * 2 sütunlu yerleşik tema paletleri ızgarası (96 dp yükseklik, 20 dp köşe).
 * Her kart paletin taban rengini, üstte 3 renk noktası + vurgu hapını, alt şeritte yüzey rengiyle
 * palet adını ve seçiliyken 2,5 dp vurgu çerçeve + onay simgesini gösterir.
 */
@Composable
private fun ThemePaletteGrid(
    selectedPalette: ThemePalette,
    rubyScheme: ColorSchemeId,
    catppuccinFlavor: CatppuccinFlavor,
    onSelectPalette: (ThemePalette) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeColors = RubyTheme.colors
    val corners = RubyTheme.corners
    val isDark = RubyTheme.isDark
    val haptics = rememberRubyHaptics()
    val cardShape = corners.shape(20.dp)
    val rows = remember { ThemePalette.entries.chunked(2) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { rowPalettes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rowPalettes.forEach { palette ->
                    val isSelected = palette == selectedPalette
                    val previewColors = remember(palette, isDark, catppuccinFlavor, rubyScheme) {
                        paletteRubyColors(
                            palette = palette,
                            dark = isDark,
                            catppuccinFlavor = catppuccinFlavor,
                            rubyScheme = rubyScheme,
                        )
                    }
                    val cardLabel = when {
                        palette == ThemePalette.CATPPUCCIN && !isDark ->
                            stringResource(R.string.settings_palette_catppuccin_latte)
                        palette == ThemePalette.CATPPUCCIN ->
                            matchedThemeDisplayName(palette, null, catppuccinFlavor)
                        else -> stringResource(themePaletteLabelRes(palette))
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp)
                            .clip(cardShape)
                            .background(previewColors.zemin)
                            .border(
                                BorderStroke(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) activeColors.vurgu else activeColors.kenarInce,
                                ),
                                cardShape,
                            )
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = {
                                    haptics.tick()
                                    onSelectPalette(palette)
                                },
                            ),
                    ) {
                        // Top swatch strip: 3 palette colour dots on left + accent pill on right.
                        // Üst renk şeridi: solda 3 palet noktası + sağda vurgu hapı.
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    previewColors.yazi,
                                    previewColors.uyari,
                                    previewColors.durumTamam,
                                ).forEach { dotColor ->
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(width = 36.dp, height = 14.dp)
                                    .clip(CircleShape)
                                    .background(previewColors.vurgu),
                            )
                        }

                        // Bottom surface strip with palette name and selected checkmark.
                        // Alt yüzey şeridi: palet adı ve seçili onay simgesi.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(previewColors.yuzey2)
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = cardLabel,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = previewColors.yazi,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (isSelected) {
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = RubyIcons.Check,
                                    contentDescription = null,
                                    tint = activeColors.vurgu,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
                if (rowPalettes.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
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
    wallpaperAdjustments: WallpaperAdjustments,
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
            adjustments = wallpaperAdjustments,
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
    enabled: Boolean,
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
                enabled = enabled,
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

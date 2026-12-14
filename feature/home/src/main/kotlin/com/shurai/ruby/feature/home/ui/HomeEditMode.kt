// Home screen edit mode (D1, Figma v5): top-right "Done" pill, empty-cell frames,
// 22 dp item selection badges, bottom page dots, 4 circular action buttons and bulk-remove pill.
//
// Ana ekran düzenleme modu (D1, Figma v5): sağ üst "Tamamlandı" hapı, boş hücre çerçeveleri,
// 22 dp öğe seçim daireleri, altta sayfa noktaları, 4 yuvarlak düğme ve toplu kaldırma hapı.
package com.shurai.ruby.feature.home.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.component.AppIconDefaults
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.component.toComposeShape
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyMotion
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.feature.home.R

/**
 * Top bar in edit mode: right-aligned "Done" pill (`vurgu` fill, `vurguUstu` 14 sp Medium,
 * 20×10 dp padding) positioned directly below the status bar.
 *
 * Düzenleme modu üst çubuğu: durum çubuğunun hemen altında sağa yaslı "Tamamlandı" hapı
 * (`vurgu` zemin, `vurguUstu` 14 sp Medium, 20×10 dp iç boşluk).
 */
@Composable
internal fun EditModeTopBar(
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val (btnContainer, btnContent) = RubyTheme.surfaces.buttonColors(colors)
    val haptics = rememberRubyHaptics()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 8.dp, bottom = 8.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RubyTheme.corners.pill,
            color = btnContainer,
            shadowElevation = 2.dp,
        ) {
            Box(
                modifier = Modifier
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onDone()
                    }
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.home_edit_done),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = btnContent,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Bottom controls in edit mode: centered page indicator dots (16×6 dp active `yazi`, 6 dp passive
 * `yazi` 40%) over either 4 circular 60 dp action buttons (Wallpaper, Effects, Widgets, Settings)
 * or—when at least one item is selected—a same-height `kritik` bulk-remove pill.
 *
 * Düzenleme modu alt denetimleri: ortada sayfa noktaları (etkin 16×6 dp `yazi`, diğerleri 6 dp
 * `yazi` %40) ve altında 4 yuvarlak 60 dp düğme (Duvar kâğıdı, Efektler, Widget'lar, Ayarlar) ya da
 * en az bir öğe seçiliyken aynı yükseklikte `kritik` toplu kaldırma hapı.
 */
@Composable
internal fun EditModeBottomBar(
    pageCount: Int,
    currentPage: Int,
    selectedCount: Int,
    onWallpaper: Boolean,
    onSelectPage: (Int) -> Unit,
    onOpenWallpaper: () -> Unit,
    onOpenEffects: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit,
    onRemoveSelected: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(top = 8.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EditModePageDots(
            pageCount = pageCount.coerceAtLeast(1),
            currentPage = currentPage.coerceIn(0, (pageCount - 1).coerceAtLeast(0)),
            onSelectPage = onSelectPage,
        )
        Spacer(Modifier.height(14.dp))

        // Fixed height so toggling between 4 circular buttons and the remove pill never shifts the grid.
        // Sabit yükseklik: 4 yuvarlak düğme ile kaldırma hapı arasında geçerken ızgara hiç zıplamaz.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(EDIT_ACTIONS_HEIGHT)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (selectedCount > 0) {
                val onKritik = if (RubyTheme.isDark) colors.zemin else colors.vurguUstu
                Surface(
                    shape = RubyTheme.corners.pill,
                    color = colors.kritik,
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .clickable(role = Role.Button) {
                                haptics.confirm()
                                onRemoveSelected()
                            }
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = RubyIcons.RemoveFromHome,
                            contentDescription = null,
                            tint = onKritik,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.home_edit_remove_selected, selectedCount),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = onKritik,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top,
                ) {
                    EditModeCircleButton(
                        icon = RubyIcons.Wallpaper,
                        label = stringResource(R.string.home_edit_wallpaper),
                        onWallpaper = onWallpaper,
                        onClick = onOpenWallpaper,
                        modifier = Modifier.weight(1f),
                    )
                    EditModeCircleButton(
                        icon = RubyIcons.Speed,
                        label = stringResource(R.string.home_edit_effects),
                        onWallpaper = onWallpaper,
                        onClick = onOpenEffects,
                        modifier = Modifier.weight(1f),
                    )
                    EditModeCircleButton(
                        icon = RubyIcons.Widgets,
                        label = stringResource(R.string.home_edit_widgets),
                        onWallpaper = onWallpaper,
                        onClick = onOpenWidgets,
                        modifier = Modifier.weight(1f),
                    )
                    EditModeCircleButton(
                        icon = RubyIcons.Settings,
                        label = stringResource(R.string.home_edit_settings),
                        onWallpaper = onWallpaper,
                        onClick = onOpenSettings,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun EditModePageDots(
    pageCount: Int,
    currentPage: Int,
    onSelectPage: (Int) -> Unit,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val haptics = rememberRubyHaptics()

    Row(
        modifier = Modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (index in 0 until pageCount) {
            val active = index == currentPage
            val width by animateDpAsState(
                targetValue = if (active) 16.dp else 6.dp,
                animationSpec = motion.tweenSpec(RubyMotion.HIZLI),
                label = "editPageDotWidth",
            )
            Box(
                modifier = Modifier
                    .size(width = width, height = 6.dp)
                    .clip(CircleShape)
                    .background(if (active) colors.yazi else colors.yazi.copy(alpha = 0.40f))
                    .clickable(enabled = !active, role = Role.Button) {
                        haptics.tick()
                        onSelectPage(index)
                    },
            )
        }
    }
}

@Composable
private fun EditModeCircleButton(
    icon: ImageVector,
    label: String,
    onWallpaper: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    val density = LocalDensity.current
    val haptics = rememberRubyHaptics()
    val shadow = if (onWallpaper) {
        Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, with(density) { 1.dp.toPx() }),
            blurRadius = with(density) { 4.dp.toPx() },
        )
    } else {
        null
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        RubySurface(
            modifier = Modifier.size(60.dp),
            role = SurfaceRole.FOREGROUND,
            shape = CircleShape,
            color = colors.yuzey2,
            baseAlpha = 0.88f,
            borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.kenarInce),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onClick()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = colors.yazi,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = colors.yazi,
                shadow = shadow,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Framed placeholder shown on every unoccupied grid cell while edit mode is active.
 * Matches the icon badge size, corner shape and vertical alignment so empty frames line up
 * level with neighboring app icons on the same row.
 *
 * Düzenleme modu etkinken her boş hücrede gösterilen çerçeve. Boyutu, köşe şekli ve dikey
 * hizalaması simge rozetiyle aynıdır; boş çerçeveler aynı satırdaki simgelerle tam hizalanır.
 */
@Composable
internal fun EditEmptyCellFrame(
    iconSize: Dp,
    iconShape: IconShape,
    iconCornerPercent: Int,
    showLabel: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val shape = iconShape.toComposeShape(iconCornerPercent)

    Column(
        modifier = modifier
            .width(AppIconDefaults.CellWidth)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(iconSize)
                .clip(shape)
                .background(colors.yazi.copy(alpha = 0.05f))
                .border(1.5.dp, colors.yazi.copy(alpha = 0.30f), shape),
        )
        if (showLabel) {
            // Reserve the same label height as AppIcon so empty frames stay vertically level with icons.
            // Boş çerçeveler simgelerle dikeyde tam hizalı kalsın diye AppIcon etiket yüksekliğini ayır.
            Spacer(Modifier.height(4.dp))
            Spacer(Modifier.height(16.dp))
        }
    }
}

/**
 * 20 dp selection circle placed at the top-right corner of every app, folder and widget in edit mode.
 * Compensates for [pageScale] so it always renders at a crisp 20 dp visual diameter even while the
 * page is zoomed out to 84%.
 *
 * Düzenleme modunda her uygulama, klasör ve widget'ın sağ üst köşesindeki 20 dp seçim dairesi.
 * Sayfa %84'e küçültüldüğünde bile ölçekten bağımsız 20 dp görünmesi için [pageScale]'i tersler.
 */
@Composable
internal fun EditSelectionBadge(
    selected: Boolean,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    pageScale: Float = 1f,
) {
    val colors = RubyTheme.colors
    val inverseScale = 1f / pageScale.coerceAtLeast(0.5f)
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = inverseScale
                scaleY = inverseScale
                this.alpha = alpha
            }
            .size(20.dp)
            .clip(CircleShape)
            .then(
                if (selected) {
                    Modifier.background(colors.vurgu)
                } else {
                    Modifier
                        .background(colors.yazi.copy(alpha = 0.20f))
                        .border(1.5.dp, colors.yazi.copy(alpha = 0.80f), CircleShape)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(
                imageVector = RubyIcons.Check,
                contentDescription = null,
                tint = colors.vurguUstu,
                modifier = Modifier.size(12.dp),
            )
        }
    }
}

private val EDIT_ACTIONS_HEIGHT = 86.dp

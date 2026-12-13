// App icon with configurable style/shape/corners/size, optional notification dot and one-line label.
// Stili/şekli/köşesi/boyutu ayarlanabilen, isteğe bağlı bildirim noktalı ve tek satır etiketli simge.
package com.shurai.ruby.core.designsystem.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.rememberAppIconImage
import com.shurai.ruby.core.designsystem.icon.tonalIconColors
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings

object AppIconDefaults {
    val IconSize: Dp = 56.dp
    val CellWidth: Dp = 80.dp

    /** Label line height; fixed so grid cells can reserve exact room. / Etiket satır yüksekliği; ızgara tam yer ayırabilsin diye sabit. */
    val LabelLineHeight = 16.sp

    /**
     * Largest icon that still leaves room for padding + spacer + one label line inside [cellHeight].
     * The label is measured in sp, so a large system font scale (e.g. 1.17) shrinks the icon instead
     * of cutting the label in half.
     *
     * [cellHeight] içinde dolgu + boşluk + tek etiket satırına yer bırakan en büyük simge. Etiket sp
     * ile ölçülür; sistem yazı boyutu büyükse (ör. 1,17) etiket yarıya kesilmez, simge küçülür.
     */
    fun fittedIconSize(cellHeight: Dp, wanted: Dp, showLabel: Boolean, density: Density): Dp {
        val labelBlock = if (showLabel) with(density) { LabelLineHeight.toDp() } + 4.dp else 0.dp
        val room = cellHeight - 8.dp - labelBlock
        return minOf(wanted, room).coerceAtLeast(32.dp)
    }
}

/**
 * Label drawn over the wallpaper in two layers: a wide soft shadow that darkens the area behind the
 * letters, then a tight dark edge. One blurry shadow alone vanished on bright wallpapers. This is a
 * dark scrim, not a glow: no colour, no light halo.
 *
 * Duvar kâğıdı üstündeki etiket iki katmanda çizilir: harflerin arkasını koyulaştıran geniş yumuşak
 * gölge, sonra dar koyu kenar. Tek bulanık gölge açık duvar kâğıtlarında kayboluyordu. Bu parlama
 * değil koyu perdedir: renk ya da ışık halesi yok.
 */
@Composable
fun WallpaperLabel(
    text: String,
    style: TextStyle,
    onWallpaper: Boolean,
    modifier: Modifier = Modifier,
) {
    val base = style.copy(lineHeight = AppIconDefaults.LabelLineHeight)
    if (!onWallpaper) {
        Text(text, style = base, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = modifier)
        return
    }
    val density = LocalDensity.current
    val (wide, tight) = remember(density) {
        with(density) {
            Shadow(Color.Black.copy(alpha = 0.70f), Offset(0f, 1.dp.toPx()), 7.dp.toPx()) to
                Shadow(Color.Black.copy(alpha = 0.85f), Offset(0f, 0.75.dp.toPx()), 1.5.dp.toPx())
        }
    }
    Box(modifier, contentAlignment = Alignment.Center) {
        Text(text, style = base.copy(shadow = wide), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        Text(text, style = base.copy(shadow = tight), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

/**
 * Converts [IconShape] and [cornerPercent] (0..50; 50 = circle) into a Compose clip [Shape].
 * [IconShape] ve [cornerPercent] (0..50; 50 = daire) değerlerini Compose [Shape]'ine çevirir.
 */
fun IconShape.toComposeShape(
    cornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
): Shape = when (this) {
    IconShape.ROUNDED -> RoundedCornerShape(
        percent = cornerPercent.coerceIn(
            Settings.MIN_ICON_CORNER_PERCENT,
            Settings.MAX_ICON_CORNER_PERCENT,
        ),
    )

    IconShape.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 16,
    )
}

/**
 * Icon badge supporting all five [IconStyle] modes, configurable [iconShape]/[cornerPercent],
 * and an optional 10 dp top-right notification dot.
 *
 * All themed styles (DEPTH, TONAL, GLASS, SYSTEM) draw the monochrome layer or extracted
 * `themeMask` glyph; if neither is available on a loaded image, they fall back to ORIGINAL.
 *
 * Beş [IconStyle] kipini, ayarlanabilir [iconShape]/[cornerPercent] maskesini ve isteğe bağlı
 * sağ üst 10 dp bildirim noktasını destekleyen simge rozeti.
 * Tüm temalı stiller tek renk katmanı ya da çıkarılan `themeMask` glifini çizer; ikisi de yoksa
 * ORIGINAL yoluna düşer.
 */
@Composable
fun AppIconBadge(
    key: AppKey,
    style: IconStyle = IconStyle.DEPTH,
    modifier: Modifier = Modifier,
    cornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    iconShape: IconShape = IconShape.ROUNDED,
    size: Dp = AppIconDefaults.IconSize,
    badge: Boolean = false,
) {
    val image = rememberAppIconImage(key)
    val colors = RubyTheme.colors
    val isDark = RubyTheme.isDark
    val glyph = image?.monochrome ?: image?.themeMask
    val shape = remember(iconShape, cornerPercent) { iconShape.toComposeShape(cornerPercent) }
    val effectiveStyle = if (image != null && glyph == null) IconStyle.ORIGINAL else style
    val isMini = size < 32.dp

    Box(modifier = modifier.size(size)) {
        when {
            image == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(colors.yuzey3),
            )

            effectiveStyle == IconStyle.ORIGINAL || glyph == null -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = image.full,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            effectiveStyle == IconStyle.DEPTH -> {
                val shadowColor = Color.Black.copy(alpha = if (isDark) 0.30f else 0.16f)
                val elevation = if (isMini) 1.5.dp else if (isDark) 6.dp else 3.5.dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = elevation,
                            shape = shape,
                            clip = false,
                            ambientColor = shadowColor,
                            spotColor = shadowColor,
                        )
                        .clip(shape)
                        .background(colors.ton)
                        .background(DepthHighlightBrush)
                        .border(1.dp, Color.White.copy(alpha = 0.22f), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = glyph,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.tonUstu),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            effectiveStyle == IconStyle.TONAL -> {
                val tonal = remember(image.dominantHue, isDark) {
                    tonalIconColors(image.dominantHue, isDark)
                }
                val shadowColor = Color.Black.copy(alpha = if (isDark) 0.22f else 0.12f)
                val elevation = if (isMini) 1.dp else if (isDark) 3.dp else 2.dp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = elevation,
                            shape = shape,
                            clip = false,
                            ambientColor = shadowColor,
                            spotColor = shadowColor,
                        )
                        .clip(shape)
                        .background(tonal.background)
                        .border(1.dp, tonal.glyph.copy(alpha = 0.18f), shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = glyph,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(tonal.glyph),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            effectiveStyle == IconStyle.GLASS -> {
                val shadowColor = Color.Black.copy(alpha = if (isDark) 0.20f else 0.10f)
                val elevation = if (isMini) 1.dp else if (isDark) 3.dp else 2.dp
                val borderColor = if (isDark) Color.White.copy(alpha = 0.22f) else Color.Black.copy(alpha = 0.10f)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(
                            elevation = elevation,
                            shape = shape,
                            clip = false,
                            ambientColor = shadowColor,
                            spotColor = shadowColor,
                        )
                        .clip(shape)
                        .background(colors.yuzey2.copy(alpha = 0.50f))
                        .border(1.dp, borderColor, shape),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = glyph,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(colors.vurgu),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            effectiveStyle == IconStyle.SYSTEM -> {
                // System Material You accent tokens (minSdk 31 guarantees availability), independent of RUBY scheme.
                // Sistem Material You vurgu token'ları (minSdk 31'de her zaman var), RUBY şemasından bağımsız.
                val systemBg = colorResource(
                    if (isDark) android.R.color.system_accent1_800 else android.R.color.system_accent1_100,
                )
                val systemFg = colorResource(
                    if (isDark) android.R.color.system_accent1_100 else android.R.color.system_accent1_700,
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(shape)
                        .background(systemBg),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = glyph,
                        contentDescription = null,
                        colorFilter = ColorFilter.tint(systemFg),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        // 10 dp accent notification dot sits outside the icon clip so it stays crisp on every shape.
        // 10 dp vurgu bildirim noktası simge kırpmasının dışında durur; her şekilde net görünür.
        if (badge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colors.vurgu)
                    .border(1.5.dp, colors.yuzey1, CircleShape),
            )
        }
    }
}

private val DepthHighlightBrush: Brush = Brush.verticalGradient(
    0f to Color.White.copy(alpha = 0.26f),
    0.5f to Color.White.copy(alpha = 0.06f),
    1f to Color.White.copy(alpha = 0f),
)

/**
 * Icon + label cell (80 dp wide). The label uses 12 sp Medium and gets a readability drop shadow
 * (`Black 55%`, offset 0/1 dp, blur 4 dp) whenever placed on the wallpaper (both dark and light).
 *
 * Simge + etiket hücresi (80 dp genişlik). Etiket 12 sp Medium'dur ve duvar kâğıdı üstünde her zaman
 * (açık ve koyu temada) okunurluk gölgesi (`Siyah %55`, ofset 0/1 dp, bulanıklık 4 dp) alır.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(
    key: AppKey,
    label: String,
    style: IconStyle,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    showLabel: Boolean = true,
    onWallpaper: Boolean = false,
    iconShape: IconShape = IconShape.ROUNDED,
    cornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    iconSize: Dp = AppIconDefaults.IconSize,
    badge: Boolean = false,
    labelShadow: Shadow? = null,
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val haptics = rememberRubyHaptics()
    val longClick: (() -> Unit)? = onLongClick?.let { action ->
        {
            haptics.longPress()
            action()
        }
    }
    val shadow = labelShadow ?: if (onWallpaper) {
        Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, with(density) { 1.dp.toPx() }),
            blurRadius = with(density) { 4.dp.toPx() },
        )
    } else {
        null
    }
    val labelStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = colors.yazi,
        shadow = shadow,
    )
    Column(
        modifier = modifier
            .width(AppIconDefaults.CellWidth)
            .clip(RubyTheme.corners.shape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = longClick)
            .padding(vertical = 4.dp)
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = label }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIconBadge(
            key = key,
            style = style,
            cornerPercent = cornerPercent,
            iconShape = iconShape,
            size = iconSize,
            badge = badge,
        )
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            WallpaperLabel(
                text = label,
                style = labelStyle.copy(shadow = if (labelShadow != null || onWallpaper) null else shadow),
                onWallpaper = onWallpaper || labelShadow != null,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

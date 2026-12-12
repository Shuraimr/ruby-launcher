// App icon with configurable shape/size, optional notification dot and one-line label.
// Şekli/boyutu ayarlanabilen, isteğe bağlı bildirim noktalı ve tek satır etiketli uygulama simgesi.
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.rememberAppIconImage
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.IconShape

object AppIconDefaults {
    val IconSize: Dp = 56.dp
    val CellWidth: Dp = 80.dp
}

/** Converts user-selected [IconShape] into its Compose clip [Shape]. / Kullanıcının seçtiği [IconShape]'i Compose şekline çevirir. */
fun IconShape.toComposeShape(): Shape = when (this) {
    IconShape.CIRCLE -> CircleShape
    IconShape.ROUNDED_SQUARE -> RoundedCornerShape(percent = 26)
    IconShape.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 16,
    )
}

/**
 * Icon badge with configurable mask shape and optional 10 dp top-right notification dot.
 * Themed mode applies to every icon:
 * - Monochrome layer present: `ton` surface with the monochrome layer tinted `tonUstu`.
 * - No monochrome layer: `ton` surface with a one-colour glyph extracted from the icon (IconProvider),
 *   tinted `tonUstu` exactly like a monochrome layer.
 * - Themed off: the app's own full icon clipped to [iconShape].
 *
 * Şekli ayarlanabilen ve isteğe bağlı sağ üst 10 dp bildirim noktalı simge rozeti.
 * Temalı kip tüm simgelere uygulanır:
 * - Tek renk katman varsa: `ton` zemin üstünde `tonUstu` ile boyanmış tek renk katman.
 * - Tek renk katman yoksa: `ton` zemin üstünde simgeden çıkarılan tek renk glif (IconProvider),
 *   tek renk katman gibi `tonUstu` ile boyanır.
 * - Temalı kapalıysa: uygulamanın kendi simgesi [iconShape] şekline kırpılır.
 */
@Composable
fun AppIconBadge(
    key: AppKey,
    themed: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = AppIconDefaults.IconSize,
    iconShape: IconShape = IconShape.CIRCLE,
    badge: Boolean = false,
) {
    val image = rememberAppIconImage(key)
    val colors = RubyTheme.colors
    val mono = image?.monochrome
    val themeMask = image?.themeMask
    val shape = iconShape.toComposeShape()

    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(shape),
            contentAlignment = Alignment.Center,
        ) {
            when {
                image == null -> Box(
                    Modifier
                        .fillMaxSize()
                        .background(colors.yuzey3),
                )

                themed && mono != null -> Image(
                    bitmap = mono,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.tonUstu),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.ton),
                )

                // The theme mask is already a one-colour glyph, tinted exactly like a monochrome layer.
                // Tema maskesi zaten tek renk bir glif; tek renk katmanla birebir aynı boyanır.
                themed && themeMask != null -> Image(
                    bitmap = themeMask,
                    contentDescription = null,
                    colorFilter = ColorFilter.tint(colors.tonUstu),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.ton),
                )

                else -> Image(
                    bitmap = image.full,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                )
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

/**
 * Icon + label cell (80 dp wide). The label gets a soft shadow only on the wallpaper in dark theme,
 * where light text needs separation from bright crystal facets.
 *
 * Simge + etiket hücresi (80 dp genişlik). Etiket yalnızca koyu temada duvar kâğıdı üstünde hafif gölge alır;
 * açık renkli yazının parlak kristal yüzlerinden ayrışması gerekir.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIcon(
    key: AppKey,
    label: String,
    themed: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
    showLabel: Boolean = true,
    onWallpaper: Boolean = false,
    iconShape: IconShape = IconShape.CIRCLE,
    iconSize: Dp = AppIconDefaults.IconSize,
    badge: Boolean = false,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val longClick: (() -> Unit)? = onLongClick?.let { action ->
        {
            haptics.longPress()
            action()
        }
    }
    val shadow = if (onWallpaper && RubyTheme.isDark) {
        Shadow(color = colors.zemin.copy(alpha = 0.7f), offset = Offset(0f, 1f), blurRadius = 4f)
    } else {
        null
    }
    val labelStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 12.sp,
        color = colors.yazi,
        shadow = shadow,
    )
    Column(
        modifier = modifier
            .width(AppIconDefaults.CellWidth)
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = longClick)
            .padding(vertical = 4.dp)
            .then(if (showLabel) Modifier else Modifier.semantics { contentDescription = label }),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIconBadge(
            key = key,
            themed = themed,
            size = iconSize,
            iconShape = iconShape,
            badge = badge,
        )
        if (showLabel) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = labelStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

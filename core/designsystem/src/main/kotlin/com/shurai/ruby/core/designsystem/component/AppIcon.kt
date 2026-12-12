// App icon (56 dp circle) with an optional one-line label; used on home, dock, drawer, folders, search.
// İsteğe bağlı tek satır etiketli uygulama simgesi (56 dp daire); ana ekran, dock, çekmece, klasör ve aramada kullanılır.
package com.shurai.ruby.core.designsystem.component

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.rememberAppIconImage
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppKey

object AppIconDefaults {
    val IconSize: Dp = 56.dp
    val CellWidth: Dp = 80.dp
}

/**
 * Only the circle. Themed mode applies to every icon:
 * - Monochrome layer present: `ton` circle with the monochrome layer tinted `tonUstu`.
 * - No monochrome layer: `ton` circle with the cached 66% foreground/full mask duotone-tinted
 *   from `ton` (luminance 0) to `tonUstu` (luminance 1) via a ColorMatrix (bitmap is never rebuilt).
 * - Themed off: the app's own full icon clipped to the circle.
 *
 * Yalnızca daire. Temalı kip tüm simgelere uygulanır:
 * - Tek renk katman varsa: `ton` daire üstünde `tonUstu` ile boyanmış tek renk katman.
 * - Tek renk katman yoksa: `ton` daire üstünde önbellekteki %66 ön plan/tam maske, ColorMatrix ile
 *   `ton` → `tonUstu` çift ton boyanır (tema değişince bitmap yeniden üretilmez).
 * - Temalı kapalıysa: uygulamanın kendi simgesi daireye kırpılır.
 */
@Composable
fun AppIconBadge(
    key: AppKey,
    themed: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = AppIconDefaults.IconSize,
) {
    val image = rememberAppIconImage(key)
    val colors = RubyTheme.colors
    val mono = image?.monochrome
    val themeMask = image?.themeMask
    val duotoneFilter = remember(colors.ton, colors.tonUstu) {
        duotoneColorFilter(colors.ton, colors.tonUstu)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape),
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

            themed && themeMask != null -> Image(
                bitmap = themeMask,
                contentDescription = null,
                colorFilter = duotoneFilter,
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
}

/**
 * Duotone ColorMatrix mapping input luminance L = 0.299R + 0.587G + 0.114B linearly onto
 * `ton + L * (tonUstu - ton)` while preserving alpha. The 5th column uses 0..255 offsets as
 * expected by Android/Compose ColorMatrix.
 *
 * Girdi parlaklığı L = 0.299R + 0.587G + 0.114B'yi alfayı koruyarak `ton + L·(tonUstu − ton)`
 * aralığına eşleyen çift ton ColorMatrix. 5. sütun Android/Compose ColorMatrix'in beklediği 0..255 aralığındadır.
 */
private fun duotoneColorFilter(ton: Color, tonUstu: Color): ColorFilter {
    val dr = tonUstu.red - ton.red
    val dg = tonUstu.green - ton.green
    val db = tonUstu.blue - ton.blue
    val matrix = ColorMatrix(
        floatArrayOf(
            0.299f * dr, 0.587f * dr, 0.114f * dr, 0f, ton.red * 255f,
            0.299f * dg, 0.587f * dg, 0.114f * dg, 0f, ton.green * 255f,
            0.299f * db, 0.587f * db, 0.114f * db, 0f, ton.blue * 255f,
            0f, 0f, 0f, 1f, 0f,
        ),
    )
    return ColorFilter.colorMatrix(matrix)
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
) {
    val colors = RubyTheme.colors
    val haptics = LocalHapticFeedback.current
    val longClick: (() -> Unit)? = onLongClick?.let { action ->
        {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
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
        AppIconBadge(key = key, themed = themed)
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

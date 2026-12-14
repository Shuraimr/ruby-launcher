// PhotoWallpaper: draws the user's photo copy from RUBY's own files (the system wallpaper is never set),
// applying zoom, pan, parallax/page scroll, blur (API 31+ RenderEffect or downscale fallback),
// saturation (ColorMatrix) and dimming.
//
// PhotoWallpaper: kullanıcının fotoğraf kopyasını RUBY'nin kendi dosyalarından çizer (sistem duvar kâğıdı
// hiç ayarlanmaz); yakınlaştırma, konum, paralaks/sayfa kaydırma, bulanıklık (API 31+ RenderEffect veya
// küçültüp büyütme yedeği), doygunluk (ColorMatrix) ve karartmayı uygular.
package com.shurai.ruby.core.designsystem.wallpaper

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.WallpaperAdjustments
import com.shurai.ruby.core.model.WallpaperKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Decodes the photo off the main thread (keyed by [version] so a new pick reloads) and fills the
 * area with a center crop plus all [adjustments]. Until it loads, or if the file is missing, the
 * plain zemin colour shows.
 *
 * Fotoğrafı ana iş parçacığı dışında çözer ([version] değişince yeniden yüklenir) ve alanı ortadan
 * kırparak tüm [adjustments] ayarlarıyla doldurur. Yüklenene kadar ya da dosya yoksa düz zemin rengi görünür.
 */
@Composable
fun PhotoWallpaper(
    version: Long,
    modifier: Modifier = Modifier,
    dark: Boolean = RubyTheme.isDark,
    adjustments: WallpaperAdjustments = WallpaperAdjustments.NONE,
    scrollProgress: Float = 0.5f,
    // When given, read at draw time instead of [scrollProgress] (no recomposition while swiping).
    // Verilirse [scrollProgress] yerine çizim anında okunur (kaydırırken yeniden oluşturma yok).
    scrollProgressProvider: (() -> Float)? = null,
    currentPage: Int = 0,
    pageCount: Int = 1,
) {
    val context = LocalContext.current
    val useLegacyBlur = Build.VERSION.SDK_INT < Build.VERSION_CODES.S && adjustments.blur > 0
    val legacyBlurKey = if (useLegacyBlur) adjustments.blur else 0

    val rawBitmap by produceState<Bitmap?>(initialValue = null, version) {
        value = withContext(Dispatchers.IO) {
            val file = File(context.filesDir, WallpaperKind.PHOTO_PATH)
            if (!file.exists()) null else runCatching { BitmapFactory.decodeFile(file.path) }.getOrNull()
        }
    }

    val displayImage by produceState<ImageBitmap?>(initialValue = null, rawBitmap, legacyBlurKey) {
        val src = rawBitmap
        value = if (src == null) {
            null
        } else if (legacyBlurKey > 0) {
            withContext(Dispatchers.Default) {
                downscaleBlurBitmap(src, legacyBlurKey).asImageBitmap()
            }
        } else {
            src.asImageBitmap()
        }
    }

    val colorFilter = remember(adjustments.saturation) {
        val sat = adjustments.saturation.coerceIn(
            Settings.MIN_WALLPAPER_SATURATION,
            Settings.MAX_WALLPAPER_SATURATION,
        )
        if (sat == Settings.DEFAULT_WALLPAPER_SATURATION) {
            null
        } else {
            ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(sat / 100f) })
        }
    }
    val effectiveDim = adjustments.effectiveDimPercent(dark)

    Box(modifier = modifier.clipToBounds().background(RubyTheme.colors.zemin)) {
        displayImage?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier
                    .matchParentSize()
                    .wallpaperTransformAndBlur(
                        adjustments = adjustments,
                        scrollProgress = scrollProgressProvider ?: { scrollProgress },
                        currentPage = currentPage,
                        pageCount = pageCount,
                        applyBlur = !useLegacyBlur,
                    ),
            )
        }
        WallpaperDimScrim(
            dimPercent = effectiveDim,
            modifier = Modifier.matchParentSize(),
        )
    }
}

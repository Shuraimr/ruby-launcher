// PhotoWallpaper: draws the user's photo copy from RUBY's own files (the system wallpaper is never set).
// PhotoWallpaper: kullanıcının fotoğraf kopyasını RUBY'nin kendi dosyalarından çizer (sistem duvar kâğıdı hiç ayarlanmaz).
package com.shurai.ruby.core.designsystem.wallpaper

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.WallpaperKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Decodes the photo off the main thread (keyed by [version] so a new pick reloads) and fills the
 * area with a center crop. Until it loads, or if the file is missing, the plain zemin colour shows.
 *
 * Fotoğrafı ana iş parçacığı dışında çözer ([version] değişince yeniden yüklenir) ve alanı ortadan
 * kırparak doldurur. Yüklenene kadar ya da dosya yoksa düz zemin rengi görünür.
 */
@Composable
fun PhotoWallpaper(version: Long, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, version) {
        value = withContext(Dispatchers.IO) {
            val file = File(context.filesDir, WallpaperKind.PHOTO_PATH)
            if (!file.exists()) null else runCatching { BitmapFactory.decodeFile(file.path)?.asImageBitmap() }.getOrNull()
        }
    }
    Box(modifier = modifier.background(RubyTheme.colors.zemin)) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

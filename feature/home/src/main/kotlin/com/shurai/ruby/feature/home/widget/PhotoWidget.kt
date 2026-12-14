// Stateless Photo widget (H3, 2×2 default, 2×2–4×3 resizable): shows one daily photo from the
// user's copied album in filesDir, optional "X year(s) ago today" pill, and margin/borderless mode.
//
// Durumsuz Fotoğraf widget'ı (H3, varsayılan 2×2, 2×2–4×3 boyutlanabilir): filesDir'deki albümden
// günde bir değişen fotoğrafı, varsa "X yıl önce bugün" etiketini ve kenar boşluğu seçeneğini gösterir.
package com.shurai.ruby.feature.home.widget

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.PhotoWidgetOptions
import com.shurai.ruby.feature.home.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PhotoWidget(
    state: PhotoWidgetState,
    onAction: (PhotoAction) -> Unit,
    modifier: Modifier = Modifier,
    options: PhotoWidgetOptions = PhotoWidgetOptions(),
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners

    val loadedBitmap: ImageBitmap? by produceState<ImageBitmap?>(
        initialValue = state.previewBitmap,
        key1 = state.photoPath,
        key2 = state.photoVersion,
        key3 = state.previewBitmap,
    ) {
        if (state.previewBitmap != null) {
            value = state.previewBitmap
            return@produceState
        }
        val path = state.photoPath
        if (path.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(path)
                if (!file.exists()) null else BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
            }.getOrNull()
        }
    }

    if (loadedBitmap == null) {
        WidgetCard(
            modifier = modifier,
            contentPadding = PaddingValues(14.dp),
            onClick = { onAction(PhotoAction.PickPhotos) },
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.ton),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RubyIcons.PhotoLibrary,
                        contentDescription = null,
                        tint = colors.tonUstu,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.widget_photo_empty),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    val outerShape = corners.shape(WidgetDimensions.CornerRadius)
    val innerShape = corners.shape(20.dp)
    val memoryLabel: String? = state.yearsAgoToday?.let { years ->
        if (years <= 1) {
            stringResource(R.string.widget_photo_one_year_ago)
        } else {
            stringResource(R.string.widget_photo_years_ago, years)
        }
    }

    Surface(
        modifier = modifier
            .widgetPressScale()
            .clip(outerShape),
        shape = outerShape,
        color = colors.yuzey2.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, colors.kenarInce),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(role = Role.Button) { onAction(PhotoAction.PickPhotos) }
                .padding(if (options.borderless) 0.dp else 8.dp),
        ) {
            Image(
                bitmap = loadedBitmap!!,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(if (options.borderless) outerShape else innerShape),
            )

            if (memoryLabel != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp, start = 10.dp, end = 10.dp)
                        .clip(corners.pill)
                        .background(colors.zemin.copy(alpha = 0.74f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = memoryLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

// Stateless Storage widget (H3, 2×1 fixed): displays used/total internal storage from StatFs
// with a clean rounded progress bar.
//
// Durumsuz Depolama widget'ı (H3, sabit 2×1): StatFs ile kullanılan/toplam dahili depolamayı
// ve yuvarlak ilerleme çubuğunu gösterir.
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R
import kotlin.math.roundToInt

@Composable
fun StorageWidget(
    state: StorageWidgetState,
    onAction: (StorageAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val usedGb = (state.usedBytes / BYTES_PER_GB).roundToInt().coerceAtLeast(0)
    val totalGb = (state.totalBytes / BYTES_PER_GB).roundToInt().coerceAtLeast(1)
    val fraction by animateFloatAsState(
        targetValue = state.usedFraction,
        animationSpec = motion.springSpec(),
        label = "storageProgress",
    )
    val fillColor = when {
        state.usedFraction >= 0.92f -> colors.kritik
        state.usedFraction >= 0.80f -> colors.uyari
        else -> colors.vurgu
    }

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = { onAction(StorageAction.OpenStorageSettings) },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.widget_storage_label),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colors.yazi2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.widget_storage_gb_pair, usedGb, totalGb),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RubyTheme.corners.pill)
                    .background(colors.yuzey3),
            ) {
                if (fraction > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(fraction)
                            .clip(RubyTheme.corners.pill)
                            .background(fillColor),
                    )
                }
            }
        }
    }
}

private const val BYTES_PER_GB = 1_000_000_000.0

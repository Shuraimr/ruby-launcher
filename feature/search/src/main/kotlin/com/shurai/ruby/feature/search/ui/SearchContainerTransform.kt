// Container transform for opening and closing global Search out of the home search pill.
// Follows the FolderContainerTransform pattern: background drawn at the interpolated rect,
// corner morphing from pill -> corners.dp(28.dp), uniform content scale, spring open/close
// (0.82/380 open, 1.0/520 close) with simple fade fallback when live motion is turned off.
//
// Genel aramayı ana ekrandaki arama hapından açıp kapatan kap dönüşümü.
// FolderContainerTransform kalıbını izler: arka plan ara dikdörtgende çizilir, köşe hap →
// corners.dp(28.dp), içerik eşit ölçek, yaylı açılış/kapanış (0.82/380, 1.0/520); canlı hareket
// kapalıysa basit solmaya düşer.
package com.shurai.ruby.feature.search.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.search.R
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Morphs the home search pill into the full-screen Search surface and shrinks it back on close.
 * During opening, "Search"/"Ara" transitions to "Search everywhere"/"Her yerde ara" while the
 * web, files and microphone icons fade in sequentially on the right.
 *
 * Ana ekran arama hapını tam ekran arama yüzeyine büyütür ve kapanışta aynı yoldan geri küçültür.
 * Açılışta "Ara" → "Her yerde ara" geçişi yapılırken sağda internet, dosya ve mikrofon simgeleri
 * sırayla belirir.
 */
@Composable
fun SearchContainerTransform(
    visible: Boolean,
    sourceBounds: Rect?,
    liveMotion: Boolean,
    voiceSearchAvailable: Boolean,
    onProgressChanged: (Float) -> Unit,
    onExitFinished: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val surfaces = RubyTheme.surfaces
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val currentOnExitFinished by rememberUpdatedState(onExitFinished)
    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)

    val useContainerMorph = liveMotion && motion.animationsEnabled
    val progress = remember { Animatable(if (motion.animationsEnabled) 0f else 1f) }

    LaunchedEffect(visible, liveMotion, motion.animationsEnabled) {
        if (visible) {
            when {
                !motion.animationsEnabled -> progress.snapTo(1f)
                liveMotion -> progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 380f))
                else -> progress.animateTo(1f, motion.tweenSpec(SIMPLE_FADE_MS))
            }
        } else {
            when {
                !motion.animationsEnabled -> progress.snapTo(0f)
                liveMotion -> progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = 520f))
                else -> progress.animateTo(0f, motion.tweenSpec(SIMPLE_FADE_EXIT_MS))
            }
            currentOnExitFinished()
        }
    }

    LaunchedEffect(progress) {
        snapshotFlow { progress.value }.collect { value ->
            currentOnProgressChanged(value.coerceIn(0f, 1f))
        }
    }

    // Simple fade path when "Live motion" is disabled in Settings.
    // Ayarlar'da "Canlı hareket" kapalıysa basit solma yolu kullanılır.
    if (!useContainerMorph) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                .then(if (visible) Modifier else Modifier.blockTouches()),
        ) {
            content()
        }
        return
    }

    val targetMidCornerPx = with(density) { corners.dp(28.dp).toPx() }
    val borderPx = with(density) { 1.dp.toPx() }
    val sourceBgColor = colors.yuzey2.copy(alpha = surfaces.effectiveForegroundAlpha(0.88f))
    val targetBgColor = colors.yuzey1.copy(alpha = surfaces.surfaceOpacity)
    val borderColor = colors.kenar.copy(alpha = 0.70f)
    val geometry = remember { SearchMorphGeometry() }

    fun currentRect(f: Float): Rect {
        val s = geometry.source
        val t = geometry.target
        val clamped = f.coerceIn(0f, 1.04f)
        return Rect(
            left = lerp(s.left, t.left, clamped).coerceAtLeast(0f),
            top = lerp(s.top, t.top, clamped).coerceAtLeast(0f),
            right = lerp(s.right, t.right, clamped).coerceAtMost(t.right),
            bottom = lerp(s.bottom, t.bottom, clamped).coerceAtMost(t.bottom),
        )
    }

    Layout(
        content = {
            Box(modifier = Modifier.fillMaxSize()) {
                content()
            }
            // Morphing pill header shown during early/mid transition: "Ara" -> "Her yerde ara" + staggered quick icons.
            // Açılışın ilk/orta aşamasında görünen dönüşen hap: "Ara" → "Her yerde ara" + sırayla beliren hızlı simgeler.
            MorphingPillPreview(
                progressProvider = { progress.value.coerceIn(0f, 1f) },
                voiceSearchAvailable = voiceSearchAvailable,
            )
        },
        modifier = modifier
            .fillMaxSize()
            .drawWithContent {
                val f = progress.value.coerceIn(0f, 1f)
                val rect = currentRect(f)
                val pillRadius = min(geometry.source.width, geometry.source.height) * 0.5f *
                    (corners.dp(20.dp).toPx() / 20.dp.toPx().coerceAtLeast(1f))
                // Corner morphs from pill -> corners.dp(28.dp) across the transform, then settles flush at full screen.
                // Köşe dönüşüm boyunca hap → corners.dp(28.dp) gider, tam ekrana oturunca kenarlara yaslanır.
                val corner = if (f < 0.92f) {
                    lerp(pillRadius, targetMidCornerPx, (f / 0.92f).coerceIn(0f, 1f))
                } else {
                    lerp(targetMidCornerPx, 0f, ((f - 0.92f) / 0.08f).coerceIn(0f, 1f))
                }
                val path = Path().apply {
                    addRoundRect(RoundRect(rect, CornerRadius(corner)))
                }
                val bg = androidx.compose.ui.graphics.lerp(sourceBgColor, targetBgColor, f)
                drawPath(path, bg)
                clipPath(path) { this@drawWithContent.drawContent() }
                val borderAlpha = (1f - f).coerceIn(0f, 1f)
                if (borderAlpha > 0.01f) {
                    drawPath(path, borderColor.copy(alpha = borderColor.alpha * borderAlpha), style = Stroke(width = borderPx))
                }
            }
            .then(if (visible) Modifier else Modifier.blockTouches()),
    ) { measurables, constraints ->
        val width = constraints.maxWidth.coerceAtLeast(1)
        val height = constraints.maxHeight.coerceAtLeast(1)
        geometry.target = Rect(0f, 0f, width.toFloat(), height.toFloat())
        geometry.source = sourceBounds?.takeIf { it.width > 1f && it.height > 1f } ?: run {
            val fallbackW = 164.dp.toPx()
            val fallbackH = 40.dp.toPx()
            val left = (width - fallbackW) * 0.5f
            val top = (height - 136.dp.toPx()).coerceAtLeast(0f)
            Rect(left, top, left + fallbackW, top + fallbackH)
        }

        val fullPlaceable = measurables[0].measure(Constraints.fixed(width, height))
        val previewMaxW = (width - 24.dp.roundToPx()).coerceAtLeast(geometry.source.width.roundToInt())
        val previewH = 48.dp.roundToPx()
        val previewPlaceable = measurables[1].measure(
            Constraints(
                minWidth = geometry.source.width.roundToInt().coerceAtMost(previewMaxW),
                maxWidth = previewMaxW,
                minHeight = previewH,
                maxHeight = previewH,
            ),
        )

        layout(width, height) {
            fullPlaceable.placeWithLayer(0, 0) {
                val f = progress.value.coerceIn(0f, 1f)
                val rect = currentRect(f)
                val s = (rect.width / width.toFloat()).coerceIn(0.05f, 1f)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = s
                scaleY = s
                translationX = rect.left
                translationY = rect.bottom - height * s
                alpha = ((f - 0.30f) / 0.50f).coerceIn(0f, 1f)
            }
            previewPlaceable.placeWithLayer(0, 0) {
                val f = progress.value.coerceIn(0f, 1f)
                val rect = currentRect(f)
                val previewAlpha = (1f - ((f - 0.58f) / 0.28f)).coerceIn(0f, 1f)
                alpha = previewAlpha
                if (previewAlpha > 0.01f) {
                    val targetW = rect.width.coerceAtMost(previewMaxW.toFloat())
                    val s = (targetW / previewPlaceable.width.coerceAtLeast(1)).coerceIn(0.4f, 1f)
                    transformOrigin = TransformOrigin(0f, 0.5f)
                    scaleX = s
                    scaleY = s
                    translationX = rect.left + (rect.width - previewPlaceable.width * s) * 0.5f
                    translationY = rect.bottom - previewH - 8.dp.toPx() * f
                }
            }
        }
    }
}

@Composable
private fun MorphingPillPreview(
    progressProvider: () -> Float,
    voiceSearchAvailable: Boolean,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = RubyIcons.Search,
            contentDescription = null,
            tint = colors.vurgu,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = stringResource(R.string.search_pill_short),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.yazi,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    val p = progressProvider()
                    alpha = (1f - p / 0.32f).coerceIn(0f, 1f)
                },
            )
            Text(
                text = stringResource(R.string.search_placeholder),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                ),
                color = colors.yazi2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.graphicsLayer {
                    val p = progressProvider()
                    alpha = ((p - 0.18f) / 0.32f).coerceIn(0f, 1f)
                },
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Sequential staggered reveal of Web -> Files -> Mic icons during container opening.
            // Kap açılırken İnternet → Dosya → Mikrofon simgeleri sırayla belirir.
            Icon(
                imageVector = RubyIcons.Public,
                contentDescription = null,
                tint = colors.yazi2,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        val p = ((progressProvider() - 0.18f) / 0.25f).coerceIn(0f, 1f)
                        alpha = p
                        scaleX = lerp(0.7f, 1f, p)
                        scaleY = lerp(0.7f, 1f, p)
                    },
            )
            Icon(
                imageVector = RubyIcons.Folder,
                contentDescription = null,
                tint = colors.yazi2,
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer {
                        val p = ((progressProvider() - 0.30f) / 0.25f).coerceIn(0f, 1f)
                        alpha = p
                        scaleX = lerp(0.7f, 1f, p)
                        scaleY = lerp(0.7f, 1f, p)
                    },
            )
            if (voiceSearchAvailable) {
                Icon(
                    imageVector = RubyIcons.Mic,
                    contentDescription = null,
                    tint = colors.yazi2,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer {
                            val p = ((progressProvider() - 0.42f) / 0.25f).coerceIn(0f, 1f)
                            alpha = p
                            scaleX = lerp(0.7f, 1f, p)
                            scaleY = lerp(0.7f, 1f, p)
                        },
                )
            }
        }
    }
}

private class SearchMorphGeometry {
    var source: Rect = Rect.Zero
    var target: Rect = Rect.Zero
}

private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

private const val SIMPLE_FADE_MS = 180
private const val SIMPLE_FADE_EXIT_MS = 130

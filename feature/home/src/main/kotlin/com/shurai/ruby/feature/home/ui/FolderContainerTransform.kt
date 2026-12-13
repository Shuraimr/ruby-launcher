// Container transform for opening a folder: the folder tile itself grows into the open folder card.
// Klasör açılışı için kap dönüşümü: klasör kutusunun kendisi büyüyüp açık klasör kartına dönüşür.
package com.shurai.ruby.feature.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.feature.home.vm.MenuAnchor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Grows the open folder out of the tapped folder tile, like iOS and Pixel launchers, instead of popping a
 * separate card over it. The container's bounds, corner and colour morph from the tile to the centred card;
 * the tile's 2×2 preview fades out early and the folder content fades in once the container is large enough
 * to read. Closing runs the same path backwards, so the folder shrinks back into its tile.
 *
 * The background is drawn by the parent at the interpolated rect (never scaled, so corners stay round);
 * the content is scaled uniformly to the current width so it never stretches.
 *
 * Açık klasörü, üstüne ayrı bir kart açmak yerine iOS ve Pixel başlatıcılarındaki gibi dokunulan klasör
 * kutusunun içinden büyütür. Kabın sınırları, köşesi ve rengi kutudan ortadaki karta doğru değişir; kutudaki
 * 2×2 önizleme erkenden söner, klasör içeriği ise kap okunacak kadar büyüyünce belirir. Kapanış aynı yolu
 * tersten izler, klasör yeniden kutusuna küçülür.
 *
 * Zemin, ara dikdörtgende ebeveyn tarafından çizilir (ölçeklenmez, köşeler yuvarlak kalır); içerik ise
 * esnemesin diye o anki genişliğe göre eşit oranla ölçeklenir.
 *
 * [source] must be the tile container's bounds in root pixels (circle or box, without the label).
 * [source], kutunun kök piksel cinsinden sınırları olmalı (ad hariç, daire ya da kutu).
 */
@Composable
internal fun FolderContainerTransform(
    visible: Boolean,
    source: MenuAnchor,
    previewApps: List<AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    onPanelTap: () -> Unit,
    onExitFinished: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val currentOnExitFinished by rememberUpdatedState(onExitFinished)

    val progress = remember { Animatable(if (motion.animationsEnabled) 0f else 1f) }
    LaunchedEffect(visible) {
        if (visible) {
            // Slightly under-damped so the card settles with a small, physical overshoot.
            // Kart küçük, fiziksel bir taşmayla otursun diye sönümleme biraz düşük.
            if (motion.animationsEnabled) {
                progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 380f))
            } else {
                progress.snapTo(1f)
            }
        } else {
            // Critically damped on close: shrinking back must land exactly on the tile, never bounce past it.
            // Kapanışta tam sönümlü: geri küçülme kutunun üstüne tam oturmalı, öteye sekmemeli.
            if (motion.animationsEnabled) {
                progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = 520f))
            } else {
                progress.snapTo(0f)
            }
            currentOnExitFinished()
        }
    }

    val sourceRect = Rect(source.left, source.top, source.right, source.bottom)
    val sourceWidthDp = with(density) { sourceRect.width.toDp() }
    // A 1×1 folder follows the icon corner percent, while a 2×2 folder box uses the scaled 32 dp UI corner.
    // 1×1 klasör simge köşe yüzdesini izler; 2×2 klasör kutusu ölçekli 32 dp arayüz köşesini kullanır.
    val isBox = sourceWidthDp > 100.dp
    val clampedIconCorner = iconCornerPercent.coerceIn(
        Settings.MIN_ICON_CORNER_PERCENT,
        Settings.MAX_ICON_CORNER_PERCENT,
    )
    val sourceCornerPx = if (isBox) {
        with(density) { corners.dp(32.dp).toPx() }
    } else {
        min(sourceRect.width, sourceRect.height) * (clampedIconCorner / 100f)
    }
    val targetCornerPx = with(density) { corners.dp(28.dp).toPx() }
    val borderPx = with(density) { 1.dp.toPx() }
    val sourceColor = if (isBox) colors.yuzey2.copy(alpha = 0.92f) else colors.yuzey3
    val targetColor = colors.yuzey2
    val borderColor = colors.kenar

    // Target rect is known only after measuring; layout writes it, draw reads it in the same frame.
    // Hedef dikdörtgen ancak ölçümden sonra bilinir; yerleşim yazar, çizim aynı karede okur.
    val geometry = remember { FolderMorphGeometry() }

    fun currentRect(f: Float): Rect {
        val t = geometry.target
        return Rect(
            left = lerp(sourceRect.left, t.left, f),
            top = lerp(sourceRect.top, t.top, f),
            right = lerp(sourceRect.right, t.right, f),
            bottom = lerp(sourceRect.bottom, t.bottom, f),
        )
    }

    Layout(
        content = {
            Box(
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onPanelTap,
                ),
            ) {
                content()
            }
            Box(modifier = Modifier.fillMaxSize()) {
                FolderPreviewIcons(
                    apps = previewApps.take(4),
                    iconStyle = iconStyle,
                    iconShape = iconShape,
                    iconCornerPercent = iconCornerPercent,
                    miniSize = if (isBox) 48.dp else 18.dp,
                    gap = if (isBox) 12.dp else 4.dp,
                    modifier = Modifier.padding(if (isBox) 14.dp else 8.dp),
                )
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                val f = progress.value
                val rect = currentRect(f)
                val corner = lerp(sourceCornerPx, targetCornerPx, f.coerceIn(0f, 1f))
                val path = Path().apply {
                    addRoundRect(RoundRect(rect, CornerRadius(corner)))
                }
                val bg = androidx.compose.ui.graphics.lerp(sourceColor, targetColor, f.coerceIn(0f, 1f))
                drawPath(path, bg)
                clipPath(path) { this@drawWithContent.drawContent() }
                drawPath(path, borderColor, style = Stroke(width = borderPx))
            }
            .then(if (visible) Modifier else Modifier.blockAllTouches()),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val margin = 24.dp.roundToPx()
        val targetWidth = min(width - margin * 2, 360.dp.roundToPx()).coerceAtLeast(1)
        val panel = measurables[0].measure(
            Constraints(
                minWidth = targetWidth,
                maxWidth = targetWidth,
                maxHeight = (height - margin * 2).coerceAtLeast(0),
            ),
        )
        val targetHeight = panel.height.coerceAtLeast(1)
        val left = (width - targetWidth) / 2f
        val top = (height - targetHeight) / 2f
        geometry.target = Rect(left, top, left + targetWidth, top + targetHeight)

        val previewW = sourceRect.width.roundToInt().coerceAtLeast(1)
        val previewH = sourceRect.height.roundToInt().coerceAtLeast(1)
        val preview = measurables[1].measure(Constraints.fixed(previewW, previewH))

        layout(width, height) {
            panel.placeWithLayer(0, 0) {
                val f = progress.value
                val rect = currentRect(f)
                val s = rect.width / targetWidth
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = s
                scaleY = s
                translationX = rect.left
                translationY = rect.top + (rect.height - targetHeight * s) / 2f
                // Content appears only once the container is big enough to read.
                // İçerik ancak kap okunacak kadar büyüyünce belirir.
                alpha = ((f - 0.3f) / 0.5f).coerceIn(0f, 1f)
            }
            preview.placeWithLayer(0, 0) {
                val f = progress.value
                val rect = currentRect(f)
                val s = rect.width / previewW
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = s
                scaleY = s
                translationX = rect.left
                translationY = rect.top + (rect.height - previewH * s) / 2f
                alpha = (1f - f / 0.3f).coerceIn(0f, 1f)
            }
        }
    }
}

/** Plain holder (not state): written during layout, read during draw of the same frame. */
private class FolderMorphGeometry {
    var target: Rect = Rect.Zero
}

// Swallows every touch while the folder is closing, so a fast double tap cannot launch an app mid-animation.
// Klasör kapanırken bütün dokunuşları yutar; hızlı çift dokunuş animasyon ortasında uygulama açamaz.
private fun Modifier.blockAllTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

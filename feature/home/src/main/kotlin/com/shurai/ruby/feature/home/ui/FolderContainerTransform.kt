// Container transform for opening a folder (D3, scrimless & cardless): the folder content itself
// scales smoothly out of the tapped folder tile over the bare wallpaper and shrinks back on close.
//
// Klasör açılışı için kap dönüşümü (D3, perdesiz ve kartsız): klasör içeriği doğrudan duvar kâğıdı
// üstünde dokunulan klasör kutusundan ölçeklenerek büyür, kapanırken ona geri küçülür.
package com.shurai.ruby.feature.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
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
 * Scales the cardless open folder out of the tapped folder tile and shrinks it back on close.
 * No scrim or card background is drawn (D3): the tile's 2×2 preview fades out early while the
 * open folder title and 4-column grid scale uniformly into vertical center over the bare wallpaper.
 *
 * Kartsız açık klasörü dokunulan klasör kutusundan büyütür ve kapanışta ona geri küçültür.
 * Perde ya da kart zemini çizilmez (D3): kutudaki 2×2 önizleme erkenden söner, açık klasör
 * başlığı ve 4 sütunlu ızgara duvar kâğıdının üstünde ekranın ortasına doğru eşit ölçekle büyür.
 *
 * [source] must be the tile container's bounds in root pixels (without the label).
 * [source], kutunun kök piksel cinsinden sınırları olmalı (ad hariç).
 */
@Composable
internal fun FolderContainerTransform(
    visible: Boolean,
    source: MenuAnchor,
    previewApps: List<AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    onProgressChanged: (Float) -> Unit,
    onExitFinished: () -> Unit,
    content: @Composable () -> Unit,
) {
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val currentOnExitFinished by rememberUpdatedState(onExitFinished)
    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)

    val progress = remember { Animatable(if (motion.animationsEnabled) 0f else 1f) }
    LaunchedEffect(visible) {
        if (visible) {
            // Slightly under-damped so the open grid settles with a subtle physical spring.
            // Açık ızgara hafif fiziksel bir yaylanmayla otursun diye sönümleme biraz düşük.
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

    LaunchedEffect(progress) {
        snapshotFlow { progress.value }.collect { value ->
            currentOnProgressChanged(value.coerceIn(0f, 1f))
        }
    }

    val sourceRect = Rect(source.left, source.top, source.right, source.bottom)
    val sourceWidthDp = with(density) { sourceRect.width.toDp() }
    val isBox = sourceWidthDp > 100.dp
    val smallPad = sourceWidthDp * SMALL_FOLDER_PADDING_RATIO
    val smallGap = sourceWidthDp * SMALL_FOLDER_GAP_RATIO
    val smallMini = ((sourceWidthDp - smallPad * 2 - smallGap) / 2f).coerceAtLeast(8.dp)

    // Target rect is known only after measuring; layout writes it, placement reads it in the same frame.
    // Hedef dikdörtgen ancak ölçümden sonra bilinir; yerleşim yazar, konumlama aynı karede okur.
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
            Box {
                content()
            }
            Box(modifier = Modifier.fillMaxSize()) {
                FolderPreviewIcons(
                    apps = previewApps.take(4),
                    iconStyle = iconStyle,
                    iconShape = iconShape,
                    iconCornerPercent = iconCornerPercent,
                    miniSize = if (isBox) 48.dp else smallMini,
                    gap = if (isBox) 12.dp else smallGap,
                    modifier = Modifier.padding(if (isBox) 14.dp else smallPad),
                )
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .then(if (visible) Modifier else Modifier.blockAllTouches()),
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val targetWidth = min(width, 420.dp.roundToPx()).coerceAtLeast(1)
        val panel = measurables[0].measure(
            Constraints(
                minWidth = targetWidth,
                maxWidth = targetWidth,
                maxHeight = (height - 48.dp.roundToPx()).coerceAtLeast(0),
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
                val s = (rect.width / targetWidth).coerceAtLeast(0.05f)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = s
                scaleY = s
                translationX = rect.left
                translationY = rect.top + (rect.height - targetHeight * s) / 2f
                // Content fades in smoothly once the scale leaves the small tile footprint.
                // İçerik küçük kutu boyutundan ayrılınca yumuşakça belirir.
                alpha = ((f - 0.15f) / 0.50f).coerceIn(0f, 1f)
            }
            preview.placeWithLayer(0, 0) {
                val f = progress.value
                val rect = currentRect(f)
                val s = (rect.width / previewW).coerceAtLeast(0.05f)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = s
                scaleY = s
                translationX = rect.left
                translationY = rect.top + (rect.height - previewH * s) / 2f
                alpha = (1f - f / 0.28f).coerceIn(0f, 1f)
            }
        }
    }
}

/** Plain holder (not state): written during layout, read during placement of the same frame. */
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

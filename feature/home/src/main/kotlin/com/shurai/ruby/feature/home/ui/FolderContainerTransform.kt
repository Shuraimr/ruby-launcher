// Single-progress container transform for Samsung-style open folder card (F3, v6):
// One spring Animatable (`progress` 0 -> 1) drives scrim opacity (0 -> 0.60), container bounds
// (closed folder box -> centered card), corner radius (badge corner -> 32 dp), background (closed folder material kept)
// (`yuzey2` glass, same as the closed folder), border, 3×3 mini icon fade-out (0..40%) and card content scale-in
// (30..100%, 0.92 -> 1.0) so nothing ever flashes or disappears mid-flight.
//
// Samsung tarzı açık klasör kartı için tek ilerlemeli kap dönüşümü (F3, v6):
// Tek bir yay Animatable (`progress` 0 -> 1) perde opaklığını (0 -> 0,60), kap sınırlarını
// (kapalı kutu -> ortalı kart), köşe yarıçapını (rozet köşesi -> 32 dp), zemin rengini
// (`yuzey2` cam, kapalı klasörle aynı), çerçeveyi, 3×3 mini simgelerin sönmesini (%0..40) ve kart
// içeriğinin 0,92 -> 1 ölçekle belirmesini (%30..100) birlikte sürer; sıçrama olmaz.
package com.shurai.ruby.feature.home.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.wallpaper.drawBackdrop
import com.shurai.ruby.core.designsystem.wallpaper.LocalBackdrop
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.feature.home.vm.MenuAnchor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Morphs a closed folder tile into a centered Samsung-style card (24 dp horizontal margins,
 * max 70% screen height, corner 32, `yuzey2` 95%) over a linearly coupled `zemin` 60% scrim.
 * When [source] is null (e.g. screenshot preview without tile anchor), animates the same card
 * and scrim in place from scale 0.92 -> 1.0 using the exact same single `progress`.
 *
 * Kapalı klasör kutusunu doğrusal bağlı `zemin` %60 perde üstünde ortalı Samsung tarzı karta
 * (24 dp yatay boşluk, en çok ekranın %70'i yükseklik, köşe 32, `yuzey2` %95) dönüştürür.
 * [source] null ise (ör. kutu konumu olmayan önizleme) aynı kartı ve perdeyi tek `progress` ile
 * yerinde 0,92 -> 1,0 ölçekleyerek açar.
 */
/**
 * Folder glass: theme surface over the blurred wallpaper. Shared by the closed tile and the open card
 * so a folder only grows, it never changes material. 0.72 keeps the blur visible but the colour clean
 * (the old 50% `zemin` mixed with the blur into a muddy grey).
 * Klasör camı: bulanık duvar kâğıdı üstünde tema yüzeyi. Kapalı kutu ve açık kart paylaşır; klasör
 * yalnızca büyür, malzemesi değişmez. 0,72 bulanıklığı gösterir ama rengi temiz tutar (eski %50
 * `zemin` bulanıklıkla karışıp çamurlu griye dönüyordu).
 */
internal const val FOLDER_GLASS_ALPHA = 0.72f

@Composable
internal fun FolderContainerTransform(
    visible: Boolean,
    source: MenuAnchor?,
    previewApps: List<AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val surfaces = RubyTheme.surfaces
    val backdrop = LocalBackdrop.current
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val currentOnExitFinished by rememberUpdatedState(onExitFinished)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    val progress = remember { Animatable(if (motion.animationsEnabled) 0f else if (visible) 1f else 0f) }
    LaunchedEffect(visible, motion.animationsEnabled, motion.speedMultiplier) {
        if (visible) {
            if (motion.animationsEnabled) {
                val stiffness = if (motion.speedMultiplier < 1f) 520f else 380f
                progress.animateTo(1f, spring(dampingRatio = 0.84f, stiffness = stiffness))
            } else {
                progress.snapTo(1f)
            }
        } else {
            // Critically damped on close so the card lands exactly on the closed tile without bouncing past it.
            // Kapanışta tam sönümlü: kart sekmeden tam kapalı kutunun üstüne oturur.
            if (motion.animationsEnabled) {
                val stiffness = if (motion.speedMultiplier < 1f) 680f else 520f
                progress.animateTo(0f, spring(dampingRatio = 1f, stiffness = stiffness))
            } else {
                progress.snapTo(0f)
            }
            currentOnExitFinished()
        }
    }

    val sourceRect = source?.let { Rect(it.left, it.top, it.right, it.bottom) }
        ?.takeIf { it.width > 1f && it.height > 1f }
    val sourceWidthDp = sourceRect?.let { with(density) { it.width.toDp() } } ?: 56.dp
    val sourceHeightDp = sourceRect?.let { with(density) { it.height.toDp() } } ?: 56.dp
    val isBox = sourceWidthDp > 100.dp
    val boxSideDp = minOf(sourceWidthDp, sourceHeightDp)
    val miniSize = (boxSideDp * SAMSUNG_FOLDER_MINI_RATIO).coerceAtLeast(6.dp)
    val miniGap = (boxSideDp * SAMSUNG_FOLDER_GAP_RATIO).coerceAtLeast(1.5.dp)

    // The open card keeps exactly the closed folder's background (user decision 2026-12-14): the
    // folder only grows, it never changes material. Values match GridFolderIconCell's RubySurface.
    // Açık kart kapalı klasörün arka planını aynen korur (kullanıcı kararı 2026-12-14): klasör
    // yalnızca büyür, malzemesi değişmez. Değerler GridFolderIconCell'deki RubySurface ile aynı.
    // Exception: without a blurred backdrop (blur off, power saver) a 50% card would let the widgets
    // under it show through, so then it grows into the opaque `yuzey2` card as before.
    // İstisna: bulanık arka plan yoksa (bulanıklık kapalı, pil tasarrufu) %50 kart altındaki widget'ları
    // gösterirdi; o durumda eskisi gibi dolu `yuzey2` karta büyür.
    val sourceBg = colors.yuzey2.copy(alpha = surfaces.effectiveForegroundAlpha(FOLDER_GLASS_ALPHA))
    val hasBackdrop = surfaces.backgroundBlurEnabled && backdrop != null &&
        backdrop.rootWidthPx > 0f && backdrop.rootHeightPx > 0f
    val targetBg = if (hasBackdrop) sourceBg else colors.yuzey2.copy(alpha = surfaces.effectiveForegroundAlpha(0.95f))
    val sourceBorder = if (surfaces.layerOutline) surfaces.layerOutlineColor(colors) else colors.yazi.copy(alpha = 0.10f)
    val targetBorder = if (surfaces.layerOutline) surfaces.layerOutlineColor(colors) else colors.yazi.copy(alpha = 0.12f)
    val scrimBase = colors.zemin
    val scrimTargetAlpha = surfaces.effectiveScrimAlpha(0.45f)
    val borderPx = with(density) { 1.dp.toPx() }
    val targetCornerPx = with(density) { corners.dp(32.dp).toPx() }
    val sourceCornerPx = if (sourceRect != null) {
        if (isBox) {
            targetCornerPx
        } else {
            min(sourceRect.width, sourceRect.height) *
                (iconCornerPercent.coerceIn(Settings.MIN_ICON_CORNER_PERCENT, Settings.MAX_ICON_CORNER_PERCENT) / 100f)
        }
    } else {
        targetCornerPx
    }

    // Target rect is computed during layout and read in draw/placement of the same frame.
    // Hedef dikdörtgen yerleşimde hesaplanır, aynı karede çizim ve konumlamada okunur.
    val geometry = remember { FolderMorphGeometry() }

    fun currentRect(f: Float): Rect {
        val t = geometry.target
        if (sourceRect != null) {
            return Rect(
                left = lerp(sourceRect.left, t.left, f),
                top = lerp(sourceRect.top, t.top, f),
                right = lerp(sourceRect.right, t.right, f),
                bottom = lerp(sourceRect.bottom, t.bottom, f),
            )
        }
        val scale = lerp(0.92f, 1f, f.coerceIn(0f, 1.05f))
        val halfW = t.width * 0.5f * scale
        val halfH = t.height * 0.5f * scale
        return Rect(
            left = t.center.x - halfW,
            top = t.center.y - halfH,
            right = t.center.x + halfW,
            bottom = t.center.y + halfH,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-screen touch catcher behind the card: tapping outside dismisses the folder.
        // Kartın arkasındaki tam ekran dokunma yakalayıcı: dışarı dokunmak klasörü kapatır.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (visible) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { currentOnDismiss() },
                        )
                    } else {
                        Modifier
                    },
                ),
        )

        Layout(
            content = {
                Box {
                    content()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    if (sourceRect != null) {
                        FolderPreviewIcons(
                            apps = previewApps.take(9),
                            iconStyle = iconStyle,
                            iconShape = iconShape,
                            iconCornerPercent = iconCornerPercent,
                            miniSize = miniSize,
                            gap = miniGap,
                        )
                    }
                }
            },
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    val f = progress.value
                    val fc = f.coerceIn(0f, 1f)

                    // Linear scrim coupled to the exact same `progress` (0 -> scrimTargetAlpha, zero pop).
                    // Aynı `progress`'e doğrusal bağlı perde (0 -> scrimTargetAlpha, ani sıçrama yok).
                    if (fc > 0.001f && scrimTargetAlpha > 0f) {
                        drawRect(color = scrimBase.copy(alpha = scrimTargetAlpha * fc))
                    }

                    val rect = currentRect(f)
                    if (rect.width > 0.5f && rect.height > 0.5f) {
                        val corner = lerp(sourceCornerPx, targetCornerPx, fc)
                        val path = Path().apply {
                            addRoundRect(RoundRect(rect, CornerRadius(corner, corner)))
                        }
                        val bg = if (sourceRect != null) {
                            lerpColor(sourceBg, targetBg, fc)
                        } else {
                            targetBg.copy(alpha = targetBg.alpha * fc)
                        }
                        val border = if (sourceRect != null) {
                            lerpColor(sourceBorder, targetBorder, fc)
                        } else {
                            targetBorder.copy(alpha = targetBorder.alpha * fc)
                        }

                        if (hasBackdrop && backdrop != null && bg.alpha < 0.995f) {
                            // From a closed folder the blur is already fully visible, so it stays at
                            // full strength; only a folder with no source rect fades it in.
                            // Kapalı klasörden açılırken bulanıklık zaten tam görünür, tam kalır;
                            // kaynağı olmayan açılışta yavaşça belirir.
                            clipPath(path) {
                                drawBackdrop(
                                    backdrop = backdrop,
                                    surfaceLeftInRoot = 0f,
                                    surfaceTopInRoot = 0f,
                                    alpha = if (sourceRect != null) 1f else fc,
                                )
                            }
                        }

                        drawPath(path = path, color = bg)
                        clipPath(path) {
                            this@drawWithContent.drawContent()
                        }
                        drawPath(path = path, color = border, style = Stroke(width = borderPx))
                    }
                }
                .then(if (visible) Modifier else Modifier.blockAllTouches()),
        ) { measurables, constraints ->
            val width = constraints.maxWidth.coerceAtLeast(1)
            val height = constraints.maxHeight.coerceAtLeast(1)
            val horizontalMarginPx = 24.dp.roundToPx()
            val targetWidth = (width - horizontalMarginPx * 2).coerceAtLeast(1)
            val maxTargetHeight = (height * 0.70f).roundToInt().coerceAtLeast(1)

            val panel = measurables[0].measure(
                Constraints(
                    minWidth = targetWidth,
                    maxWidth = targetWidth,
                    maxHeight = maxTargetHeight,
                ),
            )
            val targetHeight = panel.height.coerceAtLeast(1)
            val left = (width - targetWidth) / 2f
            val top = (height - targetHeight) / 2f
            geometry.target = Rect(left, top, left + targetWidth, top + targetHeight)

            val previewW = (sourceRect?.width?.roundToInt() ?: 1).coerceAtLeast(1)
            val previewH = (sourceRect?.height?.roundToInt() ?: 1).coerceAtLeast(1)
            val preview = measurables[1].measure(Constraints.fixed(previewW, previewH))

            layout(width, height) {
                panel.placeWithLayer(0, 0) {
                    val f = progress.value
                    val fc = f.coerceIn(0f, 1f)
                    val rect = currentRect(f)
                    val contentScale = if (sourceRect != null) {
                        val contentT = ((fc - 0.30f) / 0.70f).coerceIn(0f, 1f)
                        lerp(0.92f, 1f, contentT)
                    } else {
                        lerp(0.92f, 1f, fc)
                    }
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                    scaleX = contentScale
                    scaleY = contentScale
                    translationX = rect.center.x - targetWidth / 2f
                    translationY = rect.center.y - targetHeight / 2f
                    alpha = if (sourceRect != null) {
                        ((fc - 0.30f) / 0.45f).coerceIn(0f, 1f)
                    } else {
                        fc
                    }
                }
                if (sourceRect != null) {
                    preview.placeWithLayer(0, 0) {
                        val f = progress.value
                        val fc = f.coerceIn(0f, 1f)
                        val rect = currentRect(f)
                        val s = min(rect.width / previewW, rect.height / previewH).coerceAtLeast(0.05f)
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = s
                        scaleY = s
                        translationX = rect.center.x - (previewW * s) / 2f
                        translationY = rect.center.y - (previewH * s) / 2f
                        // 3×3 mini icons fade out smoothly over the first 40% of the opening spring.
                        // 3×3 mini simgeler açılış yayının ilk %40'ında yumuşakça söner.
                        alpha = (1f - fc / 0.40f).coerceIn(0f, 1f)
                    }
                }
            }
        }
    }
}

/** Plain holder (not state): written during layout, read during placement/draw of the same frame. */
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

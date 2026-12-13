// Recent 4 apps card opened by long-pressing the home "Search" pill (D4, Figma v5).
// Uses the FolderContainerTransform pattern to morph out of the pill into a card sitting right
// above the dock, and shrinks back into the pill on dismiss.
//
// Ana ekrandaki "Ara" hapına uzun basınca açılan son 4 uygulama kartı (D4, Figma v5).
// FolderContainerTransform kalıbıyla haptan dock'un hemen üstündeki karta büyür; kapanırken
// yeniden hapa küçülür.
package com.shurai.ruby.feature.home.ui

import android.graphics.Rect as AndroidRect
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.feature.home.R
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Container-transformed card showing up to 4 most recently launched apps directly above the dock.
 * Width = screen minus 2×24 dp, corner = scaled 28 dp, fill = `yuzey2` 94%, border = 1 dp `kenar` 60%.
 *
 * Dock'un hemen üstünde en son açılan 4 uygulamayı gösteren kap dönüşümlü kart.
 * Genişlik = ekran eksi 2×24 dp, köşe = ölçekli 28 dp, zemin = `yuzey2` %94, çerçeve = 1 dp `kenar` %60.
 */
@Composable
internal fun RecentAppsOverlay(
    visible: Boolean,
    sourceBounds: Rect?,
    apps: List<AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    badgedPackages: Set<String>,
    onProgressChanged: (Float) -> Unit,
    onDismiss: () -> Unit,
    onExitFinished: () -> Unit,
    onAppClick: (AppKey, AndroidRect?) -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val statusTopPx = WindowInsets.statusBars.getTop(density)
    val navBottomPx = WindowInsets.navigationBars.getBottom(density)
    val currentOnExitFinished by rememberUpdatedState(onExitFinished)
    val currentOnProgressChanged by rememberUpdatedState(onProgressChanged)

    val progress = remember { Animatable(if (motion.animationsEnabled) 0f else 1f) }
    LaunchedEffect(visible) {
        if (visible) {
            if (motion.animationsEnabled) {
                progress.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 380f))
            } else {
                progress.snapTo(1f)
            }
        } else {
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

    // Transparent tap catcher outside the card so tapping anywhere else shrinks it back into the pill.
    // Kart dışındaki dokunuşları yakalayan şeffaf alan: dışarı dokunmak kartı hapa geri küçültür.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (visible) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    )
                } else {
                    Modifier
                },
            ),
    )

    val sourceBgColor = colors.yuzey2.copy(alpha = 0.88f)
    val targetBgColor = colors.yuzey2.copy(alpha = 0.94f)
    val sourceBorderColor = colors.kenar.copy(alpha = 0.70f)
    val targetBorderColor = colors.kenar.copy(alpha = 0.60f)
    val borderPx = with(density) { 1.dp.toPx() }
    val targetCornerPx = with(density) { corners.dp(28.dp).toPx() }
    val geometry = remember { RecentAppsMorphGeometry() }

    fun currentRect(f: Float): Rect {
        val s = geometry.source
        val t = geometry.target
        return Rect(
            left = lerp(s.left, t.left, f),
            top = lerp(s.top, t.top, f),
            right = lerp(s.right, t.right, f),
            bottom = lerp(s.bottom, t.bottom, f),
        )
    }

    Layout(
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = stringResource(R.string.home_recent_apps_title),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.yazi2,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 6.dp),
                )
                Spacer(Modifier.height(10.dp))
                if (apps.isEmpty()) {
                    Text(
                        text = stringResource(R.string.home_recent_apps_empty),
                        fontSize = 14.sp,
                        color = colors.yazi2,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 18.dp),
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.Top,
                    ) {
                        apps.take(4).forEach { entry ->
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                RecentAppCell(
                                    entry = entry,
                                    iconStyle = iconStyle,
                                    iconShape = iconShape,
                                    iconCornerPercent = iconCornerPercent,
                                    iconSize = iconSize,
                                    hasBadge = entry.key.packageName in badgedPackages,
                                    onClick = { bounds -> onAppClick(entry.key, bounds) },
                                )
                            }
                        }
                    }
                }
            }
        },
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                val f = progress.value.coerceIn(0f, 1.04f)
                val fClamped = f.coerceIn(0f, 1f)
                val rect = currentRect(f)
                val pillCornerPx = min(geometry.source.width, geometry.source.height) * 0.5f *
                    (corners.dp(20.dp).toPx() / 20.dp.toPx().coerceAtLeast(1f))
                val corner = lerp(pillCornerPx, targetCornerPx, fClamped)
                val path = Path().apply {
                    addRoundRect(RoundRect(rect, CornerRadius(corner)))
                }
                val bg = androidx.compose.ui.graphics.lerp(sourceBgColor, targetBgColor, fClamped)
                val border = androidx.compose.ui.graphics.lerp(sourceBorderColor, targetBorderColor, fClamped)
                drawPath(path, bg)
                clipPath(path) { this@drawWithContent.drawContent() }
                drawPath(path, border, style = Stroke(width = borderPx))
            }
            .then(if (visible) Modifier else Modifier.blockRecentTouches()),
    ) { measurables, constraints ->
        val width = constraints.maxWidth.coerceAtLeast(1)
        val height = constraints.maxHeight.coerceAtLeast(1)
        val marginPx = 24.dp.roundToPx()
        val targetWidth = (width - marginPx * 2).coerceAtLeast(1)

        val panel = measurables[0].measure(
            Constraints(
                minWidth = targetWidth,
                maxWidth = targetWidth,
                maxHeight = (height - statusTopPx - navBottomPx - 48.dp.roundToPx()).coerceAtLeast(1),
            ),
        )
        val targetHeight = panel.height.coerceAtLeast(1)

        // Fallback pill rect sits directly above the 60 dp dock + 12 dp bottom inset + 10 dp pill gap.
        // Yedek hap dikdörtgeni 60 dp dock + 12 dp alt boşluk + 10 dp hap aralığının tam üstünde durur.
        geometry.source = sourceBounds?.takeIf { it.width > 1f && it.height > 1f } ?: run {
            val fallbackW = 160.dp.toPx()
            val fallbackH = 40.dp.toPx()
            val bottom = (height - navBottomPx - 82.dp.toPx()).coerceAtLeast(fallbackH)
            val left = (width - fallbackW) * 0.5f
            Rect(left, bottom - fallbackH, left + fallbackW, bottom)
        }

        val targetLeft = marginPx.toFloat()
        val targetBottom = geometry.source.bottom.coerceAtMost((height - navBottomPx - 12.dp.toPx()).coerceAtLeast(targetHeight.toFloat()))
        val minTop = statusTopPx + 12.dp.toPx()
        val targetTop = (targetBottom - targetHeight).coerceAtLeast(minTop)
        geometry.target = Rect(targetLeft, targetTop, targetLeft + targetWidth, targetTop + targetHeight)

        layout(width, height) {
            panel.placeWithLayer(0, 0) {
                val f = progress.value
                val rect = currentRect(f)
                val s = (rect.width / targetWidth.toFloat()).coerceAtLeast(0.05f)
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = s
                scaleY = s
                translationX = rect.left
                translationY = rect.bottom - targetHeight * s
                alpha = ((f - 0.25f) / 0.55f).coerceIn(0f, 1f)
            }
        }
    }
}

@Composable
private fun RecentAppCell(
    entry: AppEntry,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    hasBadge: Boolean,
    onClick: (AndroidRect?) -> Unit,
) {
    var bounds by remember { mutableStateOf<AndroidRect?>(null) }
    AppIcon(
        key = entry.key,
        label = entry.label,
        style = iconStyle,
        onClick = { onClick(bounds) },
        showLabel = true,
        onWallpaper = false,
        iconShape = iconShape,
        cornerPercent = iconCornerPercent,
        iconSize = iconSize,
        badge = hasBadge,
        modifier = Modifier.onGloballyPositioned { coords ->
            val r = coords.boundsInRoot()
            bounds = AndroidRect(r.left.roundToInt(), r.top.roundToInt(), r.right.roundToInt(), r.bottom.roundToInt())
        },
    )
}

private class RecentAppsMorphGeometry {
    var source: Rect = Rect.Zero
    var target: Rect = Rect.Zero
}

private fun Modifier.blockRecentTouches(): Modifier = pointerInput(Unit) {
    awaitPointerEventScope {
        while (true) {
            awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
        }
    }
}

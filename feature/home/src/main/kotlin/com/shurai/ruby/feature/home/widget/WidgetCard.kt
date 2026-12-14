// Shared widget card container and permission prompts adhering to RUBY design tokens.
// RUBY tasarım token'larına uyan ortak widget kart kabı ve izin istemi bileşenleri.
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R

object WidgetDimensions {
    val CornerRadius = 28.dp
    val CardPadding = 16.dp
    val CellHeight = 86.dp
    val RowGap = 12.dp
    val ColumnGap = 10.dp
    val Width2x2 = 168.dp
    val Width4x = 344.dp
    val Height1Row = 86.dp
    val Height2Rows = 184.dp
}

/**
 * Subtle spring press feedback (scales to 0.97 while touched, springs back to 1.0 on release)
 * observed non-destructively on [PointerEventPass.Initial] so internal buttons and pager swipes
 * keep working normally. Snaps instantly when animations are disabled.
 *
 * Basınca hafif yay küçülmesi (dokunurken 0,97'ye iner, bırakınca 1,0'a yaylanır);
 * [PointerEventPass.Initial] üzerinde tüketmeden izler, iç düğmeleri ve sayfa kaydırmayı bozmaz.
 * Animasyon kapalıyken anında değişir.
 */
internal fun Modifier.widgetPressScale(enabled: Boolean = true): Modifier = composed {
    val motion = RubyTheme.motion
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.97f else 1f,
        animationSpec = motion.springSpec(),
        label = "widgetPressScale",
    )
    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                pressed = true
                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        if (event.changes.none { it.pressed }) break
                    }
                } finally {
                    pressed = false
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Shared readability drop shadow (`Black 55%`, offset 0/1 dp, blur 4 dp) for text drawn directly
 * over the wallpaper (e.g. Clock widget date label).
 *
 * Duvar kâğıdının üstünde doğrudan çizilen metinler (ör. Saat widget tarih etiketi) için ortak
 * okunurluk gölgesi (`Siyah %55`, ofset 0/1 dp, bulanıklık 4 dp).
 */
@Composable
internal fun rememberWidgetWallpaperShadow(): Shadow {
    val density = LocalDensity.current
    return remember(density) {
        Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, with(density) { 1.dp.toPx() }),
            blurRadius = with(density) { 4.dp.toPx() },
        )
    }
}

/**
 * Material 3 RUBY widget container: 28 dp rounded corners, `yuzey2` 94% background, `kenarInce`
 * 1 dp border, and spring press scale (0.97).
 *
 * Material 3 RUBY widget kabı: 28 dp yuvarlatılmış köşe, `yuzey2` %94 zemin, `kenarInce` 1 dp
 * kenarlık ve basınca yay küçülmesi (0,97).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WidgetCard(
    modifier: Modifier = Modifier,
    containerColor: Color = RubyTheme.colors.yuzey2.copy(alpha = 0.94f),
    borderColor: Color = RubyTheme.colors.kenarInce,
    contentPadding: PaddingValues? = null,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val surfaces = RubyTheme.surfaces
    val shape = RubyTheme.corners.shape(WidgetDimensions.CornerRadius)
    val resolvedPadding = contentPadding ?: PaddingValues(surfaces.spacing(WidgetDimensions.CardPadding))
    val baseAlpha = if (containerColor.alpha < 0.999f) containerColor.alpha else 0.94f
    val borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, borderColor)

    RubySurface(
        modifier = modifier.widgetPressScale(),
        role = SurfaceRole.FOREGROUND,
        shape = shape,
        color = containerColor.copy(alpha = 1f),
        baseAlpha = baseAlpha,
        borderOverride = borderOverride,
        baseShadowElevation = 2.dp,
    ) {
        val interactionModifier = if (onClick != null || onLongClick != null) {
            Modifier.combinedClickable(
                onClick = onClick ?: {},
                onLongClick = onLongClick,
            )
        } else {
            Modifier
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(interactionModifier)
                .padding(resolvedPadding),
        ) {
            content()
        }
    }
}

/**
 * Full-height (4×2) permission prompt card used by Music and Calendar widgets.
 * Müzik ve Takvim widget'larının kullandığı tam boy (4×2) izin istemi kartı.
 */
@Composable
internal fun WidgetPermissionCard(
    icon: ImageVector,
    title: String,
    description: String,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    WidgetCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.ton),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.tonUstu,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.yazi2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                WidgetAllowPillButton(onClick = onAllow)
            }
        }
    }
}

/**
 * Compact (4×1) horizontal permission prompt used by Music Compact and Contacts widgets.
 * Küçük Müzik ve Kişiler widget'larının kullandığı yatay (4×1) izin istemi satırı.
 */
@Composable
internal fun WidgetCompactPermissionCard(
    icon: ImageVector,
    message: String,
    onAllow: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.ton),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.tonUstu,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = message,
                fontSize = 13.sp,
                color = colors.yazi,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(10.dp))
            WidgetAllowPillButton(onClick = onAllow)
        }
    }
}

@Composable
internal fun WidgetAllowPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val (btnContainer, btnContent) = RubyTheme.surfaces.buttonColors(colors)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(RubyTheme.corners.pill)
            .background(btnContainer)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.widget_action_allow),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = btnContent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

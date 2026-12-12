// Shared widget card container and permission prompts adhering to RUBY design tokens.
// RUBY tasarım token'larına uyan ortak widget kart kabı ve izin istemi bileşenleri.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
 * Standard RUBY widget container: 28 dp rounded corners, yuzey1 background, kenarInce 1 dp border.
 * Standart RUBY widget kabı: 28 dp yuvarlatılmış köşe, yuzey1 zemin, kenarInce 1 dp kenar.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WidgetCard(
    modifier: Modifier = Modifier,
    containerColor: Color = RubyTheme.colors.yuzey1,
    borderColor: Color = RubyTheme.colors.kenarInce,
    contentPadding: PaddingValues = PaddingValues(WidgetDimensions.CardPadding),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(WidgetDimensions.CornerRadius)
    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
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
                .padding(contentPadding),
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
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(CircleShape)
            .background(colors.vurgu)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.widget_action_allow),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.vurguUstu,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// In-tree bottom sheet listing hidden apps so the user can unhide them directly from the drawer.
// Built on RubyBottomSheet for smooth slide-up, 1:1 drag-to-dismiss with nestedScroll, and BackHandler.
//
// Kullanıcının gizli uygulamaları doğrudan çekmeceden geri gösterebilmesi için ağaç içi alt sayfa.
// Akıcı kayma, nestedScroll ile 1:1 sürükleyerek kapatma ve BackHandler için RubyBottomSheet kullanır.
package com.shurai.ruby.feature.drawer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.LocalRubyBottomSheetDismiss
import com.shurai.ruby.core.designsystem.component.RubyBottomSheet
import com.shurai.ruby.core.designsystem.component.rubyMenuPressHighlight
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.feature.drawer.R

@Composable
internal fun DrawerHiddenAppsSheet(
    hiddenApps: List<AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape = IconShape.ROUNDED,
    iconCornerPercent: Int = Settings.DEFAULT_ICON_CORNER_PERCENT,
    onUnhide: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    val colors = RubyTheme.colors

    RubyBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        val sheetDismiss = LocalRubyBottomSheetDismiss.current

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp),
        ) {
            // Header row: title + 44 dp close button. / Başlık satırı: başlık + 44 dp kapatma düğmesi.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.drawer_hidden_sheet_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .rubyMenuPressHighlight(onClick = { sheetDismiss?.invoke() ?: onDismiss() }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RubyIcons.Close,
                        contentDescription = stringResource(DesignR.string.close),
                        tint = colors.yazi2,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.kenarInce)

            if (hiddenApps.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = RubyIcons.VisibilityOff,
                        contentDescription = null,
                        tint = colors.yazi2,
                        modifier = Modifier.size(32.dp),
                    )
                    Text(
                        text = stringResource(R.string.drawer_hidden_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(
                        items = hiddenApps,
                        key = { it.key.id },
                        contentType = { "drawer_hidden_app" },
                    ) { entry ->
                        HiddenAppRow(
                            entry = entry,
                            iconStyle = iconStyle,
                            iconShape = iconShape,
                            iconCornerPercent = iconCornerPercent,
                            onUnhide = { onUnhide(entry.key.id) },
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun HiddenAppRow(
    entry: AppEntry,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    onUnhide: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconBadge(
            key = entry.key,
            style = iconStyle,
            cornerPercent = iconCornerPercent,
            iconShape = iconShape,
            size = 40.dp,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = entry.label,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        // 44 dp minimum touch target wrapping a 36 dp tonal pill. / 36 dp ton hapını saran en az 44 dp dokunma alanı.
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .clip(corners.pill)
                .rubyMenuPressHighlight(onClick = onUnhide),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .height(36.dp)
                    .clip(corners.pill)
                    .background(colors.ton)
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.drawer_hidden_unhide),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.tonUstu,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

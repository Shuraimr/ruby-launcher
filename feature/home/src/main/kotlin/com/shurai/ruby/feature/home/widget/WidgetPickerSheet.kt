// Widget picker bottom sheet (H4, v9): scannable RUBY widget list with tonal icon tile,
// title, short description and right-aligned default grid size. Tapping adds to the first free slot.
//
// Widget ekleme alt sayfası (H4, v9): tonlu simge kutusu, ad, kısa açıklama ve sağda varsayılan
// boyut içeren RUBY widget listesi. Dokununca ilk boş yere eklenir.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.component.LocalRubyBottomSheetDismiss
import com.shurai.ruby.core.designsystem.component.RubyBottomSheet
import com.shurai.ruby.core.designsystem.component.rubyMenuPressHighlight
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.feature.home.R

private data class WidgetPickerEntry(
    val kind: WidgetKind,
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
)

/**
 * Full-screen scrim + bottom-aligned RUBY widget picker sheet overlay backed by [RubyBottomSheet].
 * [RubyBottomSheet] tabanlı tam ekran karartma + alta yaslı RUBY widget seçici katmanı.
 */
@Composable
fun WidgetPickerOverlay(
    widgetStates: HomeWidgetsUiState,
    errorMessage: String?,
    onSelect: (WidgetKind) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    visible: Boolean = true,
) {
    RubyBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        val sheetDismiss = LocalRubyBottomSheetDismiss.current
        WidgetPickerSheetBody(
            widgetStates = widgetStates,
            errorMessage = errorMessage,
            onSelect = onSelect,
            onDismiss = { sheetDismiss?.invoke() ?: onDismiss() },
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f),
        )
    }
}

/**
 * Stateless sheet surface exposed publicly for screenshot tests (19, 108).
 * Ekran görüntüsü testleri (19, 108) için herkese açık durumsuz alt sayfa yüzeyi.
 */
@Composable
fun WidgetPickerSheetContent(
    widgetStates: HomeWidgetsUiState,
    errorMessage: String?,
    onSelect: (WidgetKind) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val sheetShape = corners.shape(topStart = 28.dp, topEnd = 28.dp)

    Surface(
        modifier = modifier,
        shape = sheetShape,
        color = colors.yuzey1,
        border = BorderStroke(1.dp, colors.kenarInce),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 32.dp, height = 4.dp)
                        .clip(corners.pill)
                        .background(colors.kenar),
                )
            }
            WidgetPickerSheetBody(
                widgetStates = widgetStates,
                errorMessage = errorMessage,
                onSelect = onSelect,
                onDismiss = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            )
        }
    }
}

/**
 * Inner title bar + ordered 13-widget list rendered inside [RubyBottomSheet] or [RubyBottomSheetFrame].
 * [RubyBottomSheet] veya [RubyBottomSheetFrame] içinde çizilen başlık çubuğu ve 13 öğeli widget listesi.
 */
@Composable
fun WidgetPickerSheetBody(
    @Suppress("UNUSED_PARAMETER") widgetStates: HomeWidgetsUiState,
    errorMessage: String?,
    onSelect: (WidgetKind) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val entries = widgetPickerEntries()

    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.widget_picker_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .rubyMenuPressHighlight(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Close,
                    contentDescription = stringResource(DesignR.string.close),
                    tint = colors.yazi2,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (errorMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .clip(RubyTheme.corners.shape(14.dp))
                    .background(colors.ton)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                Text(
                    text = errorMessage,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
        ) {
            entries.forEachIndexed { index, entry ->
                WidgetPickerRow(
                    entry = entry,
                    onClick = { onSelect(entry.kind) },
                )
                if (index < entries.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 60.dp),
                        thickness = 1.dp,
                        color = colors.kenarInce,
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun WidgetPickerRow(
    entry: WidgetPickerEntry,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(corners.shape(16.dp))
            .clickable(role = Role.Button) {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(corners.shape(12.dp))
                .background(colors.ton),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = entry.icon,
                contentDescription = null,
                tint = colors.tonUstu,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(entry.titleRes),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(entry.descRes),
                fontSize = 12.sp,
                color = colors.yazi2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.widget_size_compact_label, entry.kind.spanX, entry.kind.spanY),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.yazi2,
            maxLines = 1,
        )
    }
}

// H4 mandated ordering of the 13 built-in RUBY widgets.
// H4'te belirlenen 13 yerleşik RUBY widget sıralaması.
private fun widgetPickerEntries(): List<WidgetPickerEntry> = listOf(
    WidgetPickerEntry(WidgetKind.GLANCE, R.string.widget_name_glance, R.string.widget_desc_glance, RubyIcons.CalendarToday),
    WidgetPickerEntry(WidgetKind.CLOCK, R.string.widget_name_clock, R.string.widget_desc_clock, RubyIcons.Schedule),
    WidgetPickerEntry(WidgetKind.WEATHER, R.string.widget_name_weather, R.string.widget_desc_weather, RubyIcons.Cloud),
    WidgetPickerEntry(WidgetKind.PHOTO, R.string.widget_name_photo, R.string.widget_desc_photo, RubyIcons.PhotoLibrary),
    WidgetPickerEntry(WidgetKind.CALENDAR_MONTH, R.string.widget_name_calendar_month, R.string.widget_desc_calendar_month, RubyIcons.CalendarToday),
    WidgetPickerEntry(WidgetKind.AGENDA, R.string.widget_name_agenda, R.string.widget_desc_agenda, RubyIcons.Description),
    WidgetPickerEntry(WidgetKind.MUSIC, R.string.widget_name_music, R.string.widget_desc_music, RubyIcons.MusicNote),
    WidgetPickerEntry(WidgetKind.BATTERY, R.string.widget_name_battery, R.string.widget_desc_battery, RubyIcons.BatteryStd),
    WidgetPickerEntry(WidgetKind.NOTE, R.string.widget_name_note, R.string.widget_desc_note, RubyIcons.StickyNote),
    WidgetPickerEntry(WidgetKind.TIMER, R.string.widget_name_timer, R.string.widget_desc_timer, RubyIcons.Timer),
    WidgetPickerEntry(WidgetKind.STORAGE, R.string.widget_name_storage, R.string.widget_desc_storage, RubyIcons.Storage),
    WidgetPickerEntry(WidgetKind.QUICK, R.string.widget_name_quick, R.string.widget_desc_quick, RubyIcons.Flashlight),
    WidgetPickerEntry(WidgetKind.CONTACTS, R.string.widget_name_contacts, R.string.widget_desc_contacts, RubyIcons.Person),
)

// Widget picker bottom sheet (Figma 182:1334): ONLY the "RUBY" section, using real 0.62-scaled
// widget previews driven by live state. Third-party app widgets are intentionally omitted here.
//
// Widget ekleme alttan sayfası (Figma 182:1334): YALNIZ "RUBY" bölümü; canlı veriyle çizilen
// gerçek bileşenlerin 0.62 ölçekli önizlemeleri. Üçüncü taraf uygulama widget'ları bu görevde yok.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.feature.home.R
import kotlin.math.roundToInt

private const val PREVIEW_SCALE = 0.62f

/**
 * Full-screen scrim + bottom-aligned RUBY widget picker sheet overlay.
 * Tam ekran karartma + alta yaslı RUBY widget seçici katmanı.
 */
@Composable
fun WidgetPickerOverlay(
    widgetStates: HomeWidgetsUiState,
    errorMessage: String?,
    onSelect: (WidgetKind) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.zemin.copy(alpha = 0.6f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss,
            ),
        contentAlignment = Alignment.BottomCenter,
    ) {
        WidgetPickerSheetContent(
            widgetStates = widgetStates,
            errorMessage = errorMessage,
            onSelect = onSelect,
            onDismiss = onDismiss,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.82f)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        )
    }
}

/**
 * Stateless sheet surface exposed publicly for screenshot tests.
 * Ekran görüntüsü testleri için herkese açık durumsuz alttan sayfa içeriği.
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
    val sheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)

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
            // Drag handle + title bar / Tutamak + başlık çubuğu
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 20.dp, end = 12.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(colors.kenar),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                            .clickable(role = Role.Button, onClick = onDismiss),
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
            }

            if (errorMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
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
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Only the RUBY section is drawn (no third-party Apps section).
                // Yalnızca RUBY bölümü çizilir (üçüncü taraf Uygulamalar bölümü yok).
                Text(
                    text = stringResource(R.string.widget_picker_section_ruby),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.06.em,
                    color = colors.yazi2,
                    modifier = Modifier.padding(start = 4.dp),
                )

                // 2×2 pair: Clock + Battery side by side / 2×2 çifti: Saat + Pil yan yana
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PickerPreviewCard(
                        kind = WidgetKind.CLOCK,
                        title = stringResource(R.string.widget_name_clock),
                        onClick = { onSelect(WidgetKind.CLOCK) },
                        modifier = Modifier.weight(1f),
                    ) {
                        ScaledWidgetPreview(
                            targetWidth = WidgetDimensions.Width2x2,
                            targetHeight = WidgetDimensions.Height2Rows,
                        ) {
                            ClockWidget(state = widgetStates.clock, onAction = {})
                        }
                    }

                    PickerPreviewCard(
                        kind = WidgetKind.BATTERY,
                        title = stringResource(R.string.widget_name_battery),
                        onClick = { onSelect(WidgetKind.BATTERY) },
                        modifier = Modifier.weight(1f),
                    ) {
                        ScaledWidgetPreview(
                            targetWidth = WidgetDimensions.Width2x2,
                            targetHeight = WidgetDimensions.Height2Rows,
                        ) {
                            BatteryWidget(state = widgetStates.battery, onAction = {})
                        }
                    }
                }

                // 4×2 Music / 4×2 Müzik
                PickerPreviewCard(
                    kind = WidgetKind.MUSIC,
                    title = stringResource(R.string.widget_name_music),
                    onClick = { onSelect(WidgetKind.MUSIC) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ScaledWidgetPreview(
                        targetWidth = WidgetDimensions.Width4x,
                        targetHeight = WidgetDimensions.Height2Rows,
                    ) {
                        MusicWidget(state = widgetStates.music, onAction = {})
                    }
                }

                // 4×1 Music compact / 4×1 Müzik küçük
                PickerPreviewCard(
                    kind = WidgetKind.MUSIC_COMPACT,
                    title = stringResource(R.string.widget_name_music_compact),
                    onClick = { onSelect(WidgetKind.MUSIC_COMPACT) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ScaledWidgetPreview(
                        targetWidth = WidgetDimensions.Width4x,
                        targetHeight = WidgetDimensions.Height1Row,
                    ) {
                        MusicCompactWidget(state = widgetStates.music, onAction = {})
                    }
                }

                // 4×2 Calendar / 4×2 Takvim
                PickerPreviewCard(
                    kind = WidgetKind.AGENDA,
                    title = stringResource(R.string.widget_name_agenda),
                    onClick = { onSelect(WidgetKind.AGENDA) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ScaledWidgetPreview(
                        targetWidth = WidgetDimensions.Width4x,
                        targetHeight = WidgetDimensions.Height2Rows,
                    ) {
                        AgendaWidget(state = widgetStates.agenda, onAction = {})
                    }
                }

                // 4×1 Quick / 4×1 Hızlı
                PickerPreviewCard(
                    kind = WidgetKind.QUICK,
                    title = stringResource(R.string.widget_name_quick),
                    onClick = { onSelect(WidgetKind.QUICK) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ScaledWidgetPreview(
                        targetWidth = WidgetDimensions.Width4x,
                        targetHeight = WidgetDimensions.Height1Row,
                    ) {
                        QuickWidget(state = widgetStates.quick, onAction = {})
                    }
                }

                // 4×1 Contacts / 4×1 Kişiler
                PickerPreviewCard(
                    kind = WidgetKind.CONTACTS,
                    title = stringResource(R.string.widget_name_contacts),
                    onClick = { onSelect(WidgetKind.CONTACTS) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    ScaledWidgetPreview(
                        targetWidth = WidgetDimensions.Width4x,
                        targetHeight = WidgetDimensions.Height1Row,
                    ) {
                        ContactsWidget(state = widgetStates.contacts, onAction = {})
                    }
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun PickerPreviewCard(
    kind: WidgetKind,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit,
) {
    val colors = RubyTheme.colors
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = colors.yuzey2,
        border = BorderStroke(1.dp, colors.kenarInce),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.yuzey3)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "${kind.spanX}×${kind.spanY}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi2,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            preview()
        }
    }
}

/**
 * Measures the real widget composable at its full native size and lays it out at [PREVIEW_SCALE]
 * (0.62×) without clipping or intercepting clicks.
 *
 * Gerçek widget bileşenini tam doğal boyutunda ölçer ve kırpma olmadan [PREVIEW_SCALE] (0.62×)
 * ölçeğinde yerleştirir; tıklamaları üst karta bırakır.
 */
@Composable
private fun ScaledWidgetPreview(
    targetWidth: Dp,
    targetHeight: Dp,
    content: @Composable () -> Unit,
) {
    Layout(
        content = {
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = PREVIEW_SCALE
                        scaleY = PREVIEW_SCALE
                    }
                    // Swallow inner widget gestures so tapping anywhere on the preview adds the widget.
                    // İç widget dokunuşlarını yut ki önizlemenin her yerine dokunmak widget'ı eklesin.
                    .pointerInput(Unit) {},
            ) {
                content()
            }
        },
    ) { measurables, _ ->
        val fullW = targetWidth.roundToPx()
        val fullH = targetHeight.roundToPx()
        val placeable = measurables.first().measure(Constraints.fixed(fullW, fullH))
        val scaledW = (fullW * PREVIEW_SCALE).roundToInt()
        val scaledH = (fullH * PREVIEW_SCALE).roundToInt()
        layout(scaledW, scaledH) {
            val offsetX = (scaledW - fullW) / 2
            val offsetY = (scaledH - fullH) / 2
            placeable.place(offsetX, offsetY)
        }
    }
}

// Stateless Quick Note widget (H3, 4×1 default, 2×1–4×2 resizable) and its RubyBottomSheet editor.
// Durumsuz Hızlı Not widget'ı (H3, varsayılan 4×1, 2×1–4×2 boyutlanabilir) ve RubyBottomSheet düzenleyicisi.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.component.RubyBottomSheet
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.NoteWidgetOptions
import com.shurai.ruby.feature.home.R

@Composable
fun NoteWidget(
    placedItemId: Long,
    options: NoteWidgetOptions,
    onAction: (NoteAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val hasNote = options.text.isNotBlank()

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        onClick = { onAction(NoteAction.OpenEditor(placedItemId, options.text)) },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isTall = maxHeight >= 120.dp
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = if (isTall) Alignment.Top else Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.widget_note_label),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.vurgu,
                        maxLines = 1,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = if (hasNote) options.text else stringResource(R.string.widget_note_placeholder),
                        fontSize = 14.sp,
                        lineHeight = 19.sp,
                        fontWeight = if (hasNote) FontWeight.Medium else FontWeight.Normal,
                        color = if (hasNote) colors.yazi else colors.yazi2,
                        maxLines = if (isTall) 4 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.vurgu)
                        .clickable(role = Role.Button) {
                            onAction(NoteAction.OpenEditor(placedItemId, options.text))
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RubyIcons.Add,
                        contentDescription = stringResource(R.string.widget_note_edit_cd),
                        tint = colors.vurguUstu,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

/**
 * Lightweight RubyBottomSheet editor for the single-note widget.
 * Tek not widget'ı için hafif RubyBottomSheet düzenleyicisi.
 */
@Composable
fun NoteEditorOverlay(
    visible: Boolean,
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RubyBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        val colors = RubyTheme.colors
        val corners = RubyTheme.corners
        val haptics = rememberRubyHaptics()
        var draft by remember(initialText, visible) { mutableStateOf(initialText) }
        val focusRequester = remember { FocusRequester() }

        LaunchedEffect(visible) {
            if (visible) {
                runCatching { focusRequester.requestFocus() }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 20.dp),
        ) {
            Text(
                text = stringResource(R.string.widget_note_editor_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
            )
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 96.dp)
                    .clip(corners.shape(18.dp))
                    .background(colors.yuzey2)
                    .border(BorderStroke(1.dp, colors.kenar), corners.shape(18.dp))
                    .padding(14.dp),
            ) {
                if (draft.isEmpty()) {
                    Text(
                        text = stringResource(R.string.widget_note_placeholder),
                        fontSize = 15.sp,
                        color = colors.yazi2,
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = { if (it.length <= MAX_NOTE_LENGTH) draft = it },
                    textStyle = TextStyle(
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        color = colors.yazi,
                    ),
                    cursorBrush = SolidColor(colors.vurgu),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
            ) {
                if (draft.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 64.dp, minHeight = 44.dp)
                            .clip(corners.pill)
                            .border(BorderStroke(1.dp, colors.kenar), corners.pill)
                            .clickable(role = Role.Button) {
                                haptics.tick()
                                draft = ""
                            }
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.widget_note_clear),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.yazi2,
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 84.dp, minHeight = 44.dp)
                        .clip(corners.pill)
                        .background(colors.vurgu)
                        .clickable(role = Role.Button) {
                            haptics.confirm()
                            onSave(draft.trim())
                        }
                        .padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.widget_note_save),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.vurguUstu,
                    )
                }
            }
        }
    }
}

private const val MAX_NOTE_LENGTH = 280

// Shared H5 internet consent bottom sheet built on RubyBottomSheet.
// Why in core:designsystem: used identically by feature:home (Weather widget & Glance weather)
// and feature:settings (Search web suggestions & Privacy toggles).
//
// RubyBottomSheet tabanlı ortak H5 internet bildirimi alt sayfası.
// Neden core:designsystem'da: feature:home (Hava / Bir bakışta) ve feature:settings (Arama önerileri / Gizlilik) paylaşır.
package com.shurai.ruby.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics

/**
 * Interactive one-time internet notice sheet backed by [RubyBottomSheet].
 * [RubyBottomSheet] tabanlı etkileşimli internet bildirimi alt sayfası.
 */
@Composable
fun NetworkNoticeSheet(
    visible: Boolean,
    bodyText: String,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    RubyBottomSheet(
        visible = visible,
        onDismissRequest = onDismiss,
        modifier = modifier,
    ) {
        NetworkNoticeSheetBody(
            bodyText = bodyText,
            onContinue = onContinue,
            onCancel = onDismiss,
        )
    }
}

/**
 * Stateless body of [NetworkNoticeSheet] exposed for deterministic screenshot tests (109).
 * Kararlı ekran görüntüsü testleri (109) için durumsuz [NetworkNoticeSheet] gövdesi.
 */
@Composable
fun NetworkNoticeSheetBody(
    bodyText: String,
    onContinue: () -> Unit = {},
    onCancel: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(colors.ton),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RubyIcons.Public,
                contentDescription = null,
                tint = colors.tonUstu,
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = stringResource(R.string.network_notice_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.yazi,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = bodyText,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = colors.yazi2,
        )
        Spacer(Modifier.height(22.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(corners.pill)
                    .border(BorderStroke(1.dp, colors.kenar), corners.pill)
                    .clickable(role = Role.Button) {
                        haptics.tick()
                        onCancel()
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.network_notice_cancel),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val (btnContainer, btnContent) = RubyTheme.surfaces.buttonColors(colors)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(corners.pill)
                    .background(btnContainer)
                    .clickable(role = Role.Button) {
                        haptics.confirm()
                        onContinue()
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.network_notice_continue),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = btnContent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

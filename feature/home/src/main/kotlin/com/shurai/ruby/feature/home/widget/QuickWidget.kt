// Stateless Quick controls widget (4×1): Flashlight, Wi-Fi, Bluetooth and Do Not Disturb tiles.
// Durumsuz Hızlı denetimler widget'ı (4×1): Fener, Wi-Fi, Bluetooth ve Rahatsız etme düğmeleri.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R

/**
 * 4×1 Quick controls widget (344×86 dp).
 * Flashlight and DND toggle directly (DND opens policy access if not granted); Wi-Fi and Bluetooth
 * open system panels/settings while showing live network/device status underneath.
 *
 * 4×1 Hızlı denetimler widget'ı (344×86 dp).
 * Fener ve Rahatsız etme doğrudan değişir (izin yoksa ayar açılır); Wi-Fi ve Bluetooth sistem
 * panel/ayarını açar, altta canlı ağ/aygıt durumunu gösterir.
 */
@Composable
fun QuickWidget(
    state: QuickWidgetState,
    onAction: (QuickAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val onLabel = stringResource(R.string.widget_quick_on)
    val offLabel = stringResource(R.string.widget_quick_off)

    val wifiStatus = when {
        !state.wifiEnabled -> offLabel
        !state.wifiSsid.isNullOrBlank() -> state.wifiSsid
        state.wifiConnected -> onLabel
        else -> onLabel
    }
    val btStatus = when {
        !state.bluetoothEnabled -> offLabel
        !state.bluetoothDeviceName.isNullOrBlank() -> state.bluetoothDeviceName
        else -> onLabel
    }
    val dndStatus = when {
        !state.dndPolicyGranted -> stringResource(R.string.widget_quick_permission)
        state.dndOn -> onLabel
        else -> offLabel
    }

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuickTile(
                icon = RubyIcons.Flashlight,
                title = stringResource(R.string.widget_quick_torch),
                status = if (state.torchOn) onLabel else offLabel,
                active = state.torchOn,
                onClick = { onAction(QuickAction.ToggleTorch) },
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                icon = RubyIcons.Wifi,
                title = stringResource(R.string.widget_quick_wifi),
                status = wifiStatus,
                active = state.wifiEnabled && state.wifiConnected,
                onClick = { onAction(QuickAction.OpenWifiPanel) },
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                icon = RubyIcons.Bluetooth,
                title = stringResource(R.string.widget_quick_bluetooth),
                status = btStatus,
                active = state.bluetoothEnabled,
                onClick = { onAction(QuickAction.OpenBluetoothSettings) },
                modifier = Modifier.weight(1f),
            )
            QuickTile(
                icon = RubyIcons.DoNotDisturb,
                title = stringResource(R.string.widget_quick_dnd),
                status = dndStatus,
                active = state.dndOn,
                onClick = { onAction(QuickAction.ToggleDnd) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun QuickTile(
    icon: ImageVector,
    title: String,
    status: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val container = if (active) colors.ton else colors.yuzey2
    val iconTint = if (active) colors.tonUstu else colors.yazi
    val titleColor = if (active) colors.tonUstu else colors.yazi
    val statusColor = if (active) colors.tonUstu.copy(alpha = 0.78f) else colors.yazi2

    Column(
        modifier = modifier
            .fillMaxHeight()
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(container)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = title,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = status,
            fontSize = 10.sp,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

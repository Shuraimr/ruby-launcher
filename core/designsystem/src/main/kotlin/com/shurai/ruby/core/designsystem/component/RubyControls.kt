// Small shared controls: round tonal button, chip, card and section title.
// Küçük ortak denetimler: yuvarlak ton düğmesi, çip, kart ve bölüm başlığı.
package com.shurai.ruby.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.theme.RubyTheme

/** 44 dp `ton` circle with a `tonUstu` icon (e.g. the drawer button in the search bar). / 44 dp `ton` daire, `tonUstu` simge. */
@Composable
fun RubyCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(colors.ton)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.tonUstu,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
fun RubyChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Box(
        modifier = modifier
            .height(36.dp)
            .clip(RubyTheme.corners.pill)
            .background(if (selected) colors.ton else colors.yuzey3)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.tonUstu else colors.yazi2,
        )
    }
}

/** Rounded `yuzey2` card used for grouped content. / Gruplu içerik için yuvarlatılmış `yuzey2` kart. */
@Composable
fun RubyCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RubyTheme.corners.shape(24.dp))
            .background(RubyTheme.colors.yuzey2)
            .padding(vertical = 8.dp),
        content = content,
    )
}

/**
 * Material 3 Slider styled with RUBY tokens and a 44 dp minimum touch height.
 * RUBY token'larıyla boyanmış, en az 44 dp dokunma yüksekliğine sahip Material 3 kaydırıcı.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RubySlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val colors = RubyTheme.colors
    val sliderColors = SliderDefaults.colors(
        thumbColor = colors.vurgu,
        activeTrackColor = colors.vurgu,
        inactiveTrackColor = colors.yuzey3,
        // Steps snap the value but their dots clutter a 25-step track; the value chip already shows it.
        // Adımlar değeri yakalar ama 25 adımlık izde noktalar kalabalık; değer çipi zaten gösteriyor.
        activeTickColor = Color.Transparent,
        inactiveTickColor = Color.Transparent,
        disabledThumbColor = colors.yazi2.copy(alpha = 0.5f),
        disabledActiveTrackColor = colors.yazi2.copy(alpha = 0.4f),
        disabledInactiveTrackColor = colors.yuzey3.copy(alpha = 0.5f),
    )
    // The value-based Slider is deprecated; the SliderState overload is the supported one. The caller's
    // Float stays the source of truth: the state is re-synced whenever the caller's value changes.
    // Değer tabanlı Slider eskidi; desteklenen SliderState overload'u. Çağıranın Float'ı doğruluk
    // kaynağı kalır: çağıranın değeri değişince durum yeniden eşitlenir.
    val state = remember(valueRange, steps) { SliderState(value, steps, valueRange) }
    SideEffect { if (state.value != value) state.value = value }
    Slider(
        state = state,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp),
        enabled = enabled,
        onValueChangeFinished = onValueChangeFinished,
        colors = sliderColors,
    )
}

@Composable
fun RubySectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = RubyTheme.colors.yazi2,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

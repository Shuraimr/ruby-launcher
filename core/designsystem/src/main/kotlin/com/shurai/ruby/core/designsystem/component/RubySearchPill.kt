// RUBY search pill: the tappable `yuzey3` pill under the dock and at the top of the drawer that opens search.
// RUBY arama hapı: dock'un altında ve çekmecenin üstünde duran, dokununca aramayı açan `yuzey3` hap.
package com.shurai.ruby.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme

/**
 * Home and drawer used to carry their own near-identical copies; one shared pill keeps them in step.
 * The caller sets the height (48 dp on home, the drawer header fills its slot). The mic button is 44 dp
 * so it meets the touch-target minimum on both screens.
 *
 * Ana ekran ve çekmece eskiden neredeyse aynı iki kopya taşıyordu; tek ortak hap ikisini aynı tutar.
 * Yüksekliği çağıran verir (ana ekranda 48 dp, çekmecede başlık yuvasını doldurur). Mikrofon düğmesi
 * iki ekranda da en küçük dokunma hedefine uysun diye 44 dp.
 */
@Composable
fun RubySearchPill(
    placeholder: String,
    voiceContentDescription: String,
    voiceSearchAvailable: Boolean,
    onClick: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = modifier
            .clip(RubyTheme.corners.pill)
            .background(colors.yuzey3)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(start = 16.dp, end = if (voiceSearchAvailable) 2.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = RubyIcons.Search,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = placeholder,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.yazi2,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (voiceSearchAvailable) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onVoiceClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = RubyIcons.Mic,
                    contentDescription = voiceContentDescription,
                    tint = colors.yazi2,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

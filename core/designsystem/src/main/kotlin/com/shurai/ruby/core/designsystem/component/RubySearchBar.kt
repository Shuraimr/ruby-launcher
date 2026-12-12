// RUBY search bar: a 56 dp pill, either a tappable button (home) or an editable field (drawer, search).
// RUBY arama çubuğu: 56 dp hap; ya dokunulabilir düğme (ana ekran) ya da yazılabilir alan (çekmece, arama).
package com.shurai.ruby.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme

private const val BAR_ALPHA = 0.92f

@Composable
private fun SearchBarContainer(
    modifier: Modifier,
    onClick: (() -> Unit)?,
    content: @Composable RowScope.() -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CircleShape)
            .background(colors.yuzey3.copy(alpha = BAR_ALPHA))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/** Read-only bar that opens search when tapped. / Dokununca aramayı açan salt okunur çubuk. */
@Composable
fun RubySearchButton(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RubyTheme.colors
    SearchBarContainer(modifier = modifier, onClick = onClick) {
        Icon(
            imageVector = RubyIcons.Search,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = placeholder,
            color = colors.yazi2,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) {
            trailing()
        } else {
            Spacer(Modifier.width(10.dp))
        }
    }
}

/**
 * Editable bar. The text lives in the caller's state (ViewModel snapshot state), so typing is never
 * delayed by a Flow round trip.
 *
 * Yazılabilir çubuk. Metin çağıranın durumunda (ViewModel snapshot durumu) durur; yazarken Flow
 * gidiş-dönüşü yüzünden gecikme olmaz.
 */
@Composable
fun RubySearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    imeAction: ImeAction = ImeAction.Search,
    onImeAction: () -> Unit = {},
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = RubyTheme.colors
    val textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.yazi)
    SearchBarContainer(modifier = modifier, onClick = null) {
        Icon(
            imageVector = RubyIcons.Search,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(12.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.vurgu),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                imeAction = imeAction,
            ),
            keyboardActions = KeyboardActions(
                onGo = { onImeAction() },
                onSearch = { onImeAction() },
                onDone = { onImeAction() },
            ),
            modifier = Modifier
                .weight(1f)
                .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = textStyle.copy(color = colors.yazi2),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
            },
        )
        if (trailing != null) {
            trailing()
        } else {
            Spacer(Modifier.width(10.dp))
        }
    }
}

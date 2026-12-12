// Stateless Contacts widget (4×1): up to 4 starred contacts with avatar, unread dot and Call/Message popup.
// Durumsuz Kişiler widget'ı (4×1): avatar, okunmamış nokta ve Ara/Mesaj menüsüyle en çok 4 yıldızlı kişi.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyColorSchemes
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.feature.home.R
import kotlin.math.abs

/**
 * 4×1 Starred contacts widget (344×86 dp).
 * Uses deterministic theme tonal pairs per contact ID (zero hardcoded colors) when no photo is set,
 * shows an unread accent dot when active notifications mention the contact, and opens a compact
 * Call / Message menu on tap.
 *
 * 4×1 Yıldızlı kişiler widget'ı (344×86 dp).
 * Fotoğraf yoksa kişi kimliğinden sabit tema ton çifti seçer (sabit renk yok); etkin bildirimde
 * kişi adı geçiyorsa okunmamış vurgu noktası gösterir; dokununca küçük Ara / Mesaj menüsü açar.
 */
@Composable
fun ContactsWidget(
    state: ContactsWidgetState,
    onAction: (ContactsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.hasPermission) {
        WidgetCompactPermissionCard(
            icon = RubyIcons.Person,
            message = stringResource(R.string.widget_contacts_permission_body),
            onAllow = { onAction(ContactsAction.RequestPermission) },
            modifier = modifier,
        )
        return
    }

    val colors = RubyTheme.colors
    if (state.contacts.isEmpty()) {
        WidgetCard(
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            onClick = { onAction(ContactsAction.OpenContactsApp) },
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
                        imageVector = RubyIcons.Person,
                        contentDescription = null,
                        tint = colors.tonUstu,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.widget_contacts_empty),
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        return
    }

    val isDark = RubyTheme.isDark
    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.contacts.take(4).forEach { contact ->
                key(contact.id) {
                    ContactAvatarSlot(
                        contact = contact,
                        isDark = isDark,
                        onAction = onAction,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactAvatarSlot(
    contact: StarredContactUi,
    isDark: Boolean,
    onAction: (ContactsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    var menuExpanded by remember(contact.id) { mutableStateOf(false) }
    val (avatarBg, avatarFg) = remember(contact.id, isDark) { contactToneForId(contact.id, isDark) }
    val firstName = remember(contact.displayName) {
        contact.displayName.trim().substringBefore(" ").ifEmpty { contact.displayName }
    }
    val initial = remember(contact.displayName) {
        contact.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(role = Role.Button) {
                    if (!contact.phoneNumber.isNullOrBlank()) {
                        menuExpanded = true
                    } else {
                        onAction(ContactsAction.OpenContact(contact.id, contact.lookupKey))
                    }
                }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(avatarBg),
                    contentAlignment = Alignment.Center,
                ) {
                    if (contact.photo != null) {
                        Image(
                            bitmap = contact.photo,
                            contentDescription = contact.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            text = initial,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = avatarFg,
                            maxLines = 1,
                        )
                    }
                }
                if (contact.hasUnread) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(colors.vurgu)
                            .border(2.dp, colors.yuzey1, CircleShape),
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = firstName,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        val phone = contact.phoneNumber
        if (!phone.isNullOrBlank()) {
            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false },
                containerColor = colors.yuzey2,
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.widget_contacts_call), color = colors.yazi) },
                    leadingIcon = {
                        Icon(
                            imageVector = RubyIcons.Call,
                            contentDescription = null,
                            tint = colors.vurgu,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAction(ContactsAction.Dial(phone))
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.widget_contacts_message), color = colors.yazi) },
                    leadingIcon = {
                        Icon(
                            imageVector = RubyIcons.Sms,
                            contentDescription = null,
                            tint = colors.vurgu,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onAction(ContactsAction.Sms(phone))
                    },
                )
            }
        }
    }
}

private val ContactSchemes = listOf(
    ColorSchemeId.TELA,
    ColorSchemeId.YAKUT,
    ColorSchemeId.GECE,
    ColorSchemeId.LAVANTA,
    ColorSchemeId.KEHRIBAR,
)

private fun contactToneForId(contactId: Long, isDark: Boolean): Pair<Color, Color> {
    val schemeId = ContactSchemes[abs(contactId.hashCode()) % ContactSchemes.size]
    val pair = RubyColorSchemes.getValue(schemeId)
    val palette = if (isDark) pair.first else pair.second
    return palette.ton to palette.tonUstu
}

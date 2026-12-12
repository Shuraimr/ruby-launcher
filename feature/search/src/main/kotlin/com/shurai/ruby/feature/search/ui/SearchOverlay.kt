// SearchOverlay: opaque yuzey1 full-screen search with keyboard-pinned bar and bottom-up results.
// SearchOverlay: opak yuzey1 tam ekran arama; klavyeye yaslı çubuk ve alttan yukarı dizilen sonuçlar.
package com.shurai.ruby.feature.search.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.feature.search.R
import com.shurai.ruby.feature.search.provider.AppSearchProvider
import com.shurai.ruby.feature.search.provider.SearchResult
import com.shurai.ruby.feature.search.vm.SearchEvent
import com.shurai.ruby.feature.search.vm.SearchSection
import com.shurai.ruby.feature.search.vm.SearchViewModel
import org.koin.androidx.compose.koinViewModel

@Composable
fun SearchOverlay(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = koinViewModel(),
) {
    if (!isOpen) return

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onEvent(SearchEvent.ContactsPermissionResult(granted))
    }

    LaunchedEffect(isOpen) {
        if (isOpen) {
            viewModel.onEvent(SearchEvent.RefreshContactsPermission)
            runCatching { focusRequester.requestFocus() }
        }
    }

    // Re-check READ_CONTACTS when returning from system app settings.
    // Sistem uygulama ayarlarından dönünce READ_CONTACTS iznini yeniden denetle.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onEvent(SearchEvent.RefreshContactsPermission)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Clear any leftover query whenever the overlay closes (including via Home button).
    // Katman hangi yolla kapanırsa kapansın (Ana ekran tuşu dâhil) kalan sorguyu temizle.
    DisposableEffect(Unit) {
        onDispose { viewModel.onEvent(SearchEvent.ClearQuery) }
    }

    BackHandler(enabled = isOpen) {
        viewModel.onEvent(SearchEvent.ClearQuery)
        onDismiss()
    }

    val dispatch: (SearchEvent) -> Unit = { event ->
        if (viewModel.onEvent(event)) onDismiss()
    }

    val highlightFirstApp = state.sections
        .firstOrNull { section -> section.results.any { it !is SearchResult.ContactsPermissionPrompt } }
        ?.providerId == AppSearchProvider.ID

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.yuzey1)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        // Results grow upward from 12 dp above the floating search bar (thumb-first order).
        // Sonuçlar yüzen arama çubuğunun 12 dp üstünden yukarı doğru dizilir (başparmak önceliği).
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        viewModel.onEvent(SearchEvent.ClearQuery)
                        onDismiss()
                    },
                ),
        ) {
            if (state.sections.isNotEmpty()) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    reverseLayout = true,
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    items(
                        items = state.sections,
                        key = { it.providerId },
                        contentType = { it.providerId },
                    ) { section ->
                        SearchSectionBlock(
                            section = section,
                            themedIcons = state.themedIcons,
                            iconShape = state.iconShape,
                            highlightFirstApp = highlightFirstApp,
                            copiedCalculatorId = state.copiedCalculatorId,
                            contactsPermissionDenied = state.contactsPermissionDenied,
                            peekShortcutIcon = viewModel::peekShortcutIcon,
                            loadShortcutIcon = viewModel::loadShortcutIcon,
                            peekContactPhoto = viewModel::peekContactPhoto,
                            loadContactPhoto = viewModel::loadContactPhoto,
                            onEvent = dispatch,
                            onRequestContactsPermission = {
                                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                            },
                        )
                    }
                }
            }
        }

        SearchInputPanel(
            query = viewModel.query,
            focusRequester = focusRequester,
            onQueryChange = { viewModel.onEvent(SearchEvent.QueryChanged(it)) },
            onClearOrDismiss = {
                if (viewModel.query.isNotEmpty()) {
                    viewModel.onEvent(SearchEvent.ClearQuery)
                } else {
                    onDismiss()
                }
            },
            onSubmit = {
                if (viewModel.onEvent(SearchEvent.SubmitPrimary)) onDismiss()
            },
        )
    }
}

@Composable
private fun SearchSectionBlock(
    section: SearchSection,
    themedIcons: Boolean,
    iconShape: IconShape,
    highlightFirstApp: Boolean,
    copiedCalculatorId: String?,
    contactsPermissionDenied: Boolean,
    peekShortcutIcon: (String) -> ImageBitmap?,
    loadShortcutIcon: suspend (String) -> ImageBitmap?,
    peekContactPhoto: (String) -> ImageBitmap?,
    loadContactPhoto: suspend (String) -> ImageBitmap?,
    onEvent: (SearchEvent) -> Unit,
    onRequestContactsPermission: () -> Unit,
) {
    val colors = RubyTheme.colors
    val isPermissionOnly = section.results.size == 1 &&
        section.results.first() is SearchResult.ContactsPermissionPrompt

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        if (!isPermissionOnly) {
            Text(
                text = stringResource(section.titleRes),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.04.em,
                color = colors.yazi2,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            )
        }

        if (isPermissionOnly) {
            ContactsPermissionCard(
                denied = contactsPermissionDenied,
                onAction = {
                    if (contactsPermissionDenied) {
                        onEvent(SearchEvent.OpenOwnAppSettings)
                    } else {
                        onRequestContactsPermission()
                    }
                },
            )
            return
        }

        val calcResults = section.results.filterIsInstance<SearchResult.Calculator>()
        if (calcResults.isNotEmpty()) {
            SearchCard {
                calcResults.forEach { calc ->
                    key(calc.id) {
                        CalculatorRow(
                            result = calc,
                            copied = copiedCalculatorId == calc.id,
                            onClick = { onEvent(SearchEvent.CopyCalculator(calc)) },
                        )
                    }
                }
            }
            return
        }

        val appResults = section.results.filterIsInstance<SearchResult.App>()
        if (appResults.isNotEmpty()) {
            SearchCard {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(
                        items = appResults,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "search_app" },
                    ) { index, item ->
                        // First app result is highlighted with yuzey3 when keyboard Search launches it.
                        // Klavyede "ara" bunu açacaksa ilk uygulama sonucu yuzey3 ile vurgulanır.
                        val highlightModifier = if (highlightFirstApp && index == 0) {
                            Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(colors.yuzey3)
                        } else {
                            Modifier
                        }
                        AppIcon(
                            key = item.entry.key,
                            label = item.entry.label,
                            themed = themedIcons,
                            onClick = { onEvent(SearchEvent.LaunchApp(item.entry.key)) },
                            showLabel = true,
                            onWallpaper = false,
                            iconShape = iconShape,
                            modifier = highlightModifier,
                        )
                    }
                }
            }
            return
        }

        val shortcutResults = section.results.filterIsInstance<SearchResult.Shortcut>()
        if (shortcutResults.isNotEmpty()) {
            SearchCard {
                Column {
                    shortcutResults.forEachIndexed { index, shortcut ->
                        key(shortcut.id) {
                            if (index > 0) SectionRowDivider()
                            ShortcutRow(
                                shortcut = shortcut,
                                peekIcon = peekShortcutIcon,
                                loadIcon = loadShortcutIcon,
                                onClick = { onEvent(SearchEvent.LaunchShortcut(shortcut)) },
                            )
                        }
                    }
                }
            }
            return
        }

        val contactResults = section.results.filterIsInstance<SearchResult.Contact>()
        if (contactResults.isNotEmpty()) {
            SearchCard {
                Column {
                    contactResults.forEachIndexed { index, contact ->
                        key(contact.id) {
                            if (index > 0) SectionRowDivider()
                            ContactRow(
                                contact = contact,
                                peekPhoto = peekContactPhoto,
                                loadPhoto = loadContactPhoto,
                                onOpen = { onEvent(SearchEvent.OpenContact(contact.lookupUri)) },
                                onSms = { phone -> onEvent(SearchEvent.SmsContact(phone)) },
                                onCall = { phone -> onEvent(SearchEvent.DialContact(phone)) },
                            )
                        }
                    }
                }
            }
            return
        }

        val settingResults = section.results.filterIsInstance<SearchResult.Setting>()
        if (settingResults.isNotEmpty()) {
            SearchCard {
                Column {
                    settingResults.forEachIndexed { index, setting ->
                        key(setting.id) {
                            if (index > 0) SectionRowDivider()
                            SettingRow(
                                setting = setting,
                                onClick = { onEvent(SearchEvent.OpenSetting(setting.action)) },
                            )
                        }
                    }
                }
            }
            return
        }

        val webAndStore = section.results.filter { it is SearchResult.Web || it is SearchResult.PlayStore }
        if (webAndStore.isNotEmpty()) {
            SearchCard {
                Column {
                    webAndStore.forEachIndexed { index, item ->
                        key(item.id) {
                            if (index > 0) SectionRowDivider()
                            when (item) {
                                is SearchResult.Web -> WebActionRow(
                                    icon = RubyIcons.Search,
                                    title = stringResource(R.string.search_web_action, item.query),
                                    subtitle = null,
                                    onClick = { onEvent(SearchEvent.SearchWeb(item.query)) },
                                )

                                is SearchResult.PlayStore -> WebActionRow(
                                    icon = SearchIcons.Store,
                                    title = stringResource(R.string.search_play_store_action),
                                    subtitle = item.query,
                                    onClick = { onEvent(SearchEvent.SearchPlayStore(item.query)) },
                                )

                                else -> Unit
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchCard(content: @Composable () -> Unit) {
    val colors = RubyTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.yuzey2,
        border = BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
        content = content,
    )
}

@Composable
private fun SectionRowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 16.dp),
        thickness = 1.dp,
        color = RubyTheme.colors.kenar.copy(alpha = 0.35f),
    )
}

@Composable
private fun CalculatorRow(
    result: SearchResult.Calculator,
    copied: Boolean,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "= ${result.formattedValue}",
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = result.expression,
                fontSize = 13.sp,
                color = colors.yazi2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(12.dp))
        if (copied) {
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.ton)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = SearchIcons.Check,
                    contentDescription = null,
                    tint = colors.tonUstu,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.search_calculator_copied),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.tonUstu,
                )
            }
        } else {
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = SearchIcons.ContentCopy,
                    contentDescription = stringResource(R.string.search_calculator_copy),
                    tint = colors.yazi2,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun ShortcutRow(
    shortcut: SearchResult.Shortcut,
    peekIcon: (String) -> ImageBitmap?,
    loadIcon: suspend (String) -> ImageBitmap?,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    val icon by produceState(initialValue = peekIcon(shortcut.cacheKey), shortcut.cacheKey) {
        value = peekIcon(shortcut.cacheKey) ?: loadIcon(shortcut.cacheKey)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.yuzey3),
            contentAlignment = Alignment.Center,
        ) {
            val loaded = icon
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = SearchIcons.Shortcut,
                    contentDescription = null,
                    tint = colors.yazi2,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = shortcut.label,
                fontSize = 15.sp,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (shortcut.appLabel.isNotEmpty()) {
                Text(
                    text = shortcut.appLabel,
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ContactsPermissionCard(
    denied: Boolean,
    onAction: () -> Unit,
) {
    val colors = RubyTheme.colors
    SearchCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp)
                .clickable(role = Role.Button, onClick = onAction)
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LeadingIconCircle(icon = SearchIcons.Person)
            Spacer(Modifier.width(12.dp))
            if (denied) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.search_contacts_open_settings),
                        fontSize = 15.sp,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.search_contacts_prompt),
                        fontSize = 13.sp,
                        color = colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = SearchIcons.ArrowOutward,
                    contentDescription = null,
                    tint = colors.yazi2,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = stringResource(R.string.search_contacts_prompt),
                    fontSize = 15.sp,
                    color = colors.yazi,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.ton)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.search_contacts_grant),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.tonUstu,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactRow(
    contact: SearchResult.Contact,
    peekPhoto: (String) -> ImageBitmap?,
    loadPhoto: suspend (String) -> ImageBitmap?,
    onOpen: () -> Unit,
    onSms: (String) -> Unit,
    onCall: (String) -> Unit,
) {
    val colors = RubyTheme.colors
    val photo by produceState<ImageBitmap?>(
        initialValue = contact.photoUri?.let(peekPhoto),
        contact.photoUri,
    ) {
        val uri = contact.photoUri
        value = if (uri == null) null else peekPhoto(uri) ?: loadPhoto(uri)
    }

    val initial = remember(contact.displayName) {
        contact.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.ton),
            contentAlignment = Alignment.Center,
        ) {
            val loaded = photo
            if (loaded != null) {
                Image(
                    bitmap = loaded,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = initial,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.tonUstu,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.displayName,
                fontSize = 15.sp,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!contact.phoneNumber.isNullOrEmpty()) {
                Text(
                    text = contact.phoneNumber,
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        val phone = contact.phoneNumber
        if (!phone.isNullOrEmpty()) {
            RowActionButton(
                icon = SearchIcons.Sms,
                contentDescription = stringResource(R.string.search_contact_sms),
                onClick = { onSms(phone) },
            )
            RowActionButton(
                icon = SearchIcons.Call,
                contentDescription = stringResource(R.string.search_contact_call),
                onClick = { onCall(phone) },
            )
        }
    }
}

@Composable
private fun SettingRow(
    setting: SearchResult.Setting,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LeadingIconCircle(icon = RubyIcons.Settings)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = setting.title,
                fontSize = 15.sp,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.search_setting_subtitle),
                fontSize = 13.sp,
                color = colors.yazi2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun WebActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LeadingIconCircle(icon = icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Icon(
            imageVector = SearchIcons.ArrowOutward,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun LeadingIconCircle(icon: ImageVector) {
    val colors = RubyTheme.colors
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(colors.yuzey3),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun RowActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = RubyTheme.colors.yazi2,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun SearchInputPanel(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClearOrDismiss: () -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = RubyTheme.colors
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.yazi)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        shape = RoundedCornerShape(28.dp),
        color = colors.yuzey2,
        border = BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
        shadowElevation = 6.dp,
    ) {
        Box(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(colors.yuzey3)
                    .padding(start = 16.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = RubyIcons.Search,
                    contentDescription = null,
                    tint = colors.yazi2,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(12.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(colors.vurgu),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.None,
                        imeAction = ImeAction.Search,
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = { onSubmit() },
                        onGo = { onSubmit() },
                        onDone = { onSubmit() },
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .focusRequester(focusRequester),
                    decorationBox = { innerTextField ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.search_placeholder),
                                    style = textStyle.copy(color = colors.yazi2),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClearOrDismiss),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RubyIcons.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        tint = colors.yazi2,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

// SearchOverlay: opaque yuzey1 full-screen search with keyboard-pinned bar and bottom-up results.
// SearchOverlay: opak yuzey1 tam ekran arama; klavyeye yaslı çubuk ve alttan yukarı dizilen sonuçlar.
package com.shurai.ruby.feature.search.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.feature.search.R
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

    LaunchedEffect(isOpen) {
        if (isOpen) {
            runCatching { focusRequester.requestFocus() }
        }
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
                            onAppClick = { key ->
                                if (viewModel.onEvent(SearchEvent.LaunchApp(key))) onDismiss()
                            },
                            onWebClick = { q ->
                                if (viewModel.onEvent(SearchEvent.SearchWeb(q))) onDismiss()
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
    onAppClick: (AppKey) -> Unit,
    onWebClick: (String) -> Unit,
) {
    val colors = RubyTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        Text(
            text = stringResource(section.titleRes),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.04.em,
            color = colors.yazi2,
            modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
        )

        val appResults = section.results.filterIsInstance<SearchResult.App>()
        val webResults = section.results.filterIsInstance<SearchResult.Web>()

        if (appResults.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.yuzey2,
                border = BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
            ) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    itemsIndexed(
                        items = appResults,
                        key = { _, item -> item.id },
                        contentType = { _, _ -> "search_app" },
                    ) { index, item ->
                        // First app result is highlighted with yuzey3 to show what keyboard Search launches.
                        // İlk uygulama sonucu yuzey3 ile vurgulanır: klavyede "ara" bunu açar.
                        val highlightModifier = if (index == 0) {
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
                            onClick = { onAppClick(item.entry.key) },
                            showLabel = true,
                            onWallpaper = false,
                            modifier = highlightModifier,
                        )
                    }
                }
            }
        }

        if (webResults.isNotEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.yuzey2,
                border = BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
            ) {
                Column {
                    webResults.forEach { web ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable(role = Role.Button, onClick = { onWebClick(web.query) })
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.search_web_action, web.query),
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.yazi,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                imageVector = SearchIcons.ArrowOutward,
                                contentDescription = null,
                                tint = colors.yazi2,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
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

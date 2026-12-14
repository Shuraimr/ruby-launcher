// SearchOverlay (ViewModel + container transform wrapper) & stateless SearchContent (Figma 194:2792 S2–S4):
// keyboard-pinned bottom input, horizontally scrolling scope chips, empty-query recents/frequent/files,
// Best Match card with app shortcuts, rich Files scope with sub-chips, pull-down dismiss and row reveal.
//
// SearchOverlay (ViewModel + kap dönüşümü sarmalayıcı) ve durumsuz SearchContent (Figma 194:2792 S2–S4):
// klavyeye yaslı alt arama alanı, yatay kapsam çipleri, boş sorgu son aramalar/sık uygulamalar/son dosyalar,
// kısayollu En İyi Eşleşme kartı, alt çipli Dosyalar kapsamı, aşağı çekip kapatma ve satır belirişi.
package com.shurai.ruby.feature.search.ui

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.AppIconBadge
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.feature.search.R
import com.shurai.ruby.feature.search.provider.AppSearchProvider
import com.shurai.ruby.feature.search.provider.FileCategory
import com.shurai.ruby.feature.search.provider.SearchResult
import com.shurai.ruby.feature.search.vm.SearchEvent
import com.shurai.ruby.feature.search.vm.SearchScope
import com.shurai.ruby.feature.search.vm.SearchSection
import com.shurai.ruby.feature.search.vm.SearchUiState
import com.shurai.ruby.feature.search.vm.SearchViewModel
import com.shurai.ruby.feature.search.vm.TopAppMatch
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SearchOverlay(
    isOpen: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    sourceBounds: Rect? = null,
    initialQuery: String? = null,
    onOpenProgressChanged: (Float) -> Unit = {},
    viewModel: SearchViewModel = koinViewModel(),
) {
    // Keep mounted while closing so the container transform shrinks cleanly back into the pill.
    // Kapanışta hap geri küçülsün diye animasyon bitene kadar katmanı ağaçta tut.
    var mounted by remember { mutableStateOf(isOpen) }
    if (isOpen && !mounted) mounted = true
    if (!mounted) return

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusRequester = remember { FocusRequester() }
    val lifecycleOwner = LocalLifecycleOwner.current

    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onEvent(SearchEvent.ContactsPermissionResult(granted))
    }

    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val anyGranted = grants.values.any { it }
        viewModel.onEvent(SearchEvent.FilesPermissionResult(anyGranted))
    }

    LaunchedEffect(isOpen, initialQuery) {
        if (isOpen) {
            viewModel.onEvent(SearchEvent.RefreshPermissions)
            if (!initialQuery.isNullOrBlank()) {
                viewModel.onEvent(SearchEvent.SetInitialQuery(initialQuery))
            }
            if (state.autoKeyboard) {
                try {
                    focusRequester.requestFocus()
                } catch (_: IllegalStateException) {
                }
            }
        }
    }

    // Re-check contacts and file permissions when returning from system settings.
    // Sistem ayarlarından dönünce kişi ve dosya izinlerini yeniden denetle.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.onEvent(SearchEvent.RefreshPermissions)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        onDispose {
            onOpenProgressChanged(0f)
            viewModel.onEvent(SearchEvent.ResetSession)
        }
    }

    BackHandler(enabled = isOpen) {
        onDismiss()
    }

    val dispatch: (SearchEvent) -> Unit = { event ->
        if (viewModel.onEvent(event)) onDismiss()
    }

    SearchContainerTransform(
        visible = isOpen,
        sourceBounds = sourceBounds,
        liveMotion = state.liveMotion,
        voiceSearchAvailable = state.voiceSearchAvailable,
        onProgressChanged = onOpenProgressChanged,
        onExitFinished = {
            if (!isOpen) {
                viewModel.onEvent(SearchEvent.ResetSession)
                onOpenProgressChanged(0f)
                mounted = false
            }
        },
        modifier = modifier,
    ) {
        SearchContent(
            state = state.copy(query = viewModel.query),
            focusRequester = focusRequester,
            onEvent = dispatch,
            onDismiss = onDismiss,
            onRequestContactsPermission = {
                contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            },
            onRequestMediaPermissions = {
                mediaPermissionsLauncher.launch(viewModel.requiredMediaPermissions())
            },
            peekShortcutIcon = viewModel::peekShortcutIcon,
            loadShortcutIcon = viewModel::loadShortcutIcon,
            peekContactPhoto = viewModel::peekContactPhoto,
            loadContactPhoto = viewModel::loadContactPhoto,
        )
    }
}

/**
 * Pure stateless search UI separated from [SearchOverlay] so screenshot tests can render empty,
 * query-result, Files-scoped and mid-open states directly without Koin or platform services.
 *
 * [SearchOverlay]'den ayrılmış saf durumsuz arama arayüzü; ekran görüntüsü testleri Koin ya da
 * platform servisi olmadan boş, sonuçlu, Dosyalar kapsamlı ve açılış durumlarını doğrudan çizer.
 */
@Composable
fun SearchContent(
    state: SearchUiState,
    onEvent: (SearchEvent) -> Unit,
    onDismiss: () -> Unit = {},
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester = remember { FocusRequester() },
    onRequestContactsPermission: () -> Unit = {},
    onRequestMediaPermissions: () -> Unit = {},
    peekShortcutIcon: (String) -> ImageBitmap? = { null },
    loadShortcutIcon: suspend (String) -> ImageBitmap? = { null },
    peekContactPhoto: (String) -> ImageBitmap? = { null },
    loadContactPhoto: suspend (String) -> ImageBitmap? = { null },
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { PULL_DISMISS_THRESHOLD_DP.dp.toPx() }
    var pullDownPx by remember { mutableFloatStateOf(0f) }

    val pullToDismissConnection = remember(dismissThresholdPx, onDismiss) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && pullDownPx > 0f && source == NestedScrollSource.UserInput) {
                    pullDownPx = (pullDownPx + available.y).coerceAtLeast(0f)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                // In reverseLayout = true, dragging down when already at the visual top leaves
                // unconsumed positive available.y -> pull to dismiss back into the pill.
                // reverseLayout = true iken liste en üstteyken aşağı çekmek available.y > 0 bırakır;
                // eşik aşılınca arama hapa geri küçülerek kapanır.
                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                    pullDownPx += available.y
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pullDownPx >= dismissThresholdPx || (pullDownPx > 0f && available.y > DISMISS_VELOCITY)) {
                    pullDownPx = 0f
                    onDismiss()
                    return available
                }
                pullDownPx = 0f
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (pullDownPx >= dismissThresholdPx) {
                    pullDownPx = 0f
                    onDismiss()
                } else {
                    pullDownPx = 0f
                }
                return Velocity.Zero
            }
        }
    }

    val trimmedQuery = state.query.trim()
    val showEmptyState = trimmedQuery.isEmpty() && state.scope == SearchScope.ALL
    val highlightFirstApp = state.topMatch == null && state.sections
        .firstOrNull { section ->
            section.results.any {
                it !is SearchResult.ContactsPermissionPrompt && it !is SearchResult.FilesPermissionPrompt
            }
        }?.providerId == AppSearchProvider.ID

    RubySurface(
        modifier = modifier.fillMaxSize(),
        role = SurfaceRole.FULL_SCREEN,
        shape = RectangleShape,
        color = colors.yuzey1,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
        ) {
        // Results area above the scope chips and input field: thumb-first bottom-up order.
        // Kapsam çipleri ve arama alanının üstündeki sonuç alanı: başparmağa yakın aşağıdan yukarı sıra.
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .nestedScroll(pullToDismissConnection)
                .pointerInput(dismissThresholdPx, onDismiss) {
                    var dragY = 0f
                    detectVerticalDragGestures(
                        onDragStart = { dragY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount > 0f) {
                                dragY += dragAmount
                                pullDownPx = dragY
                            } else {
                                dragY = (dragY + dragAmount).coerceAtLeast(0f)
                                pullDownPx = dragY
                            }
                        },
                        onDragEnd = {
                            if (dragY >= dismissThresholdPx) onDismiss()
                            dragY = 0f
                            pullDownPx = 0f
                        },
                        onDragCancel = {
                            dragY = 0f
                            pullDownPx = 0f
                        },
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (pullDownPx > 0f) {
                            translationY = (pullDownPx * 0.35f).coerceAtMost(48.dp.toPx())
                        }
                    },
                reverseLayout = true,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (showEmptyState) {
                    if (state.recentSearches.isNotEmpty()) {
                        item(key = "empty_recents", contentType = "empty_recents") {
                            AnimatedRowEnter {
                                RecentSearchesSection(
                                    recents = state.recentSearches,
                                    onApply = { onEvent(SearchEvent.ApplyRecentSearch(it)) },
                                    onRemove = { onEvent(SearchEvent.RemoveRecentSearch(it)) },
                                )
                            }
                        }
                    }
                    if (state.frequentApps.isNotEmpty()) {
                        item(key = "empty_frequent", contentType = "empty_frequent") {
                            AnimatedRowEnter {
                                FrequentAppsSection(
                                    apps = state.frequentApps,
                                    iconStyle = state.iconStyle,
                                    iconShape = state.iconShape,
                                    iconCornerPercent = state.iconCornerPercent,
                                    onLaunch = { onEvent(SearchEvent.LaunchApp(it)) },
                                )
                            }
                        }
                    }
                    if (state.recentFiles.isNotEmpty()) {
                        item(key = "empty_recent_files", contentType = "empty_recent_files") {
                            AnimatedRowEnter {
                                RecentFilesSection(
                                    files = state.recentFiles,
                                    onOpen = { onEvent(SearchEvent.OpenFile(it)) },
                                    onShare = { onEvent(SearchEvent.ShareFile(it)) },
                                )
                            }
                        }
                    }
                } else {
                    // Best Match large card sits closest to the search bar (index 0 in reverseLayout).
                    // En iyi eşleşme büyük kartı arama alanına en yakın yerde (reverseLayout'ta ilk).
                    val topMatch = state.topMatch
                    if (topMatch != null) {
                        item(key = "best_match:${topMatch.app.id}", contentType = "best_match") {
                            AnimatedRowEnter {
                                BestMatchAppCard(
                                    topMatch = topMatch,
                                    iconStyle = state.iconStyle,
                                    iconShape = state.iconShape,
                                    iconCornerPercent = state.iconCornerPercent,
                                    onLaunchApp = { onEvent(SearchEvent.LaunchApp(topMatch.app.entry.key)) },
                                    onLaunchShortcut = { onEvent(SearchEvent.LaunchAppShortcut(it)) },
                                )
                            }
                        }
                    }

                    items(
                        items = state.sections,
                        key = { "${state.scope.name}:${it.providerId}" },
                        contentType = { it.providerId },
                    ) { section ->
                        AnimatedRowEnter {
                            SearchSectionBlock(
                                section = section,
                                scope = state.scope,
                                iconStyle = state.iconStyle,
                                iconShape = state.iconShape,
                                iconCornerPercent = state.iconCornerPercent,
                                highlightFirstApp = highlightFirstApp,
                                copiedCalculatorId = state.copiedCalculatorId,
                                contactsPermissionDenied = state.contactsPermissionDenied,
                                filesPermissionDenied = state.filesPermissionDenied,
                                hasAllFilesAccess = state.filePermission.hasAllFilesAccess,
                                peekShortcutIcon = peekShortcutIcon,
                                loadShortcutIcon = loadShortcutIcon,
                                peekContactPhoto = peekContactPhoto,
                                loadContactPhoto = loadContactPhoto,
                                onEvent = onEvent,
                                onRequestContactsPermission = onRequestContactsPermission,
                                onRequestMediaPermissions = onRequestMediaPermissions,
                            )
                        }
                    }

                    if (topMatch == null && state.sections.isEmpty() && (trimmedQuery.isNotEmpty() || state.scope == SearchScope.FILES)) {
                        item(key = "empty_results", contentType = "empty_results") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(
                                        if (state.scope == SearchScope.FILES) {
                                            R.string.search_files_empty
                                        } else {
                                            R.string.search_no_results
                                        },
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.yazi2,
                                )
                            }
                        }
                    }
                }
            }
        }

        // File category sub-chips shown directly above scope chips when Files scope is selected.
        // Dosyalar kapsamı seçiliyken kapsam çiplerinin hemen üstünde gösterilen alt çipler.
        if (state.scope == SearchScope.FILES) {
            FileCategoryChipsRow(
                selected = state.fileCategory,
                onSelect = { onEvent(SearchEvent.SelectFileCategory(it)) },
            )
        }

        // Horizontally scrollable scope chips right above the search input bar.
        // Arama alanının hemen üstünde yatay kayan kapsam çipleri.
        SearchScopeChipsRow(
            selected = state.scope,
            onSelect = { onEvent(SearchEvent.SelectScope(it)) },
        )

        SearchInputPanel(
            query = state.query,
            voiceSearchAvailable = state.voiceSearchAvailable,
            focusRequester = focusRequester,
            onQueryChange = { onEvent(SearchEvent.QueryChanged(it)) },
            onQuickWeb = { onEvent(SearchEvent.SelectScope(SearchScope.WEB)) },
            onQuickFiles = { onEvent(SearchEvent.SelectScope(SearchScope.FILES)) },
            onVoiceClick = { onEvent(SearchEvent.LaunchVoiceSearch) },
            onClear = { onEvent(SearchEvent.ClearQuery) },
            onSubmit = { onEvent(SearchEvent.SubmitPrimary) },
        )
        }
    }
}

/**
 * 120 ms fade + 8 dp upward slide for newly appearing result blocks (instant when animations are off).
 * Yeni beliren sonuç satırları için 120 ms solma + 8 dp kayma (animasyon kapalıysa anında).
 */
@Composable
private fun AnimatedRowEnter(content: @Composable () -> Unit) {
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val slidePx = with(density) { 8.dp.toPx() }
    val alphaAnim = remember { Animatable(if (motion.animationsEnabled) 0f else 1f) }
    val offsetAnim = remember { Animatable(if (motion.animationsEnabled) slidePx else 0f) }

    LaunchedEffect(motion.animationsEnabled) {
        if (motion.animationsEnabled) {
            launch { alphaAnim.animateTo(1f, motion.tweenSpec(ROW_ENTER_MS)) }
            launch { offsetAnim.animateTo(0f, motion.tweenSpec(ROW_ENTER_MS)) }
        } else {
            alphaAnim.snapTo(1f)
            offsetAnim.snapTo(0f)
        }
    }

    Box(
        modifier = Modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetAnim.value
        },
    ) {
        content()
    }
}

@Composable
private fun SearchScopeChipsRow(
    selected: SearchScope,
    onSelect: (SearchScope) -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 4.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(SearchScope.entries, key = { it.name }) { scope ->
            val isSelected = scope == selected
            val label = stringResource(scopeLabelRes(scope))
            val shape = corners.pill
            Box(
                modifier = Modifier
                    .height(34.dp)
                    .clip(shape)
                    .background(if (isSelected) colors.ton else Color.Transparent)
                    .then(
                        if (!isSelected) {
                            Modifier.border(BorderStroke(1.dp, colors.kenar), shape)
                        } else {
                            Modifier
                        },
                    )
                    .clickable(role = Role.Tab) {
                        haptics.tick()
                        onSelect(scope)
                    }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 13.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) colors.tonUstu else colors.yazi2,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun FileCategoryChipsRow(
    selected: FileCategory?,
    onSelect: (FileCategory) -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()

    LazyRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, bottom = 2.dp),
        contentPadding = PaddingValues(horizontal = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        items(FileCategory.entries, key = { it.name }) { category ->
            val isSelected = category == selected
            val shape = corners.pill
            Row(
                modifier = Modifier
                    .height(30.dp)
                    .clip(shape)
                    .background(if (isSelected) colors.ton else colors.yuzey2)
                    .border(BorderStroke(1.dp, if (isSelected) colors.ton else colors.kenar.copy(alpha = 0.7f)), shape)
                    .clickable(role = Role.Tab) {
                        haptics.tick()
                        onSelect(category)
                    }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = fileCategoryIcon(category),
                    contentDescription = null,
                    tint = if (isSelected) colors.tonUstu else colors.yazi2,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = stringResource(fileCategoryLabelRes(category)),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = if (isSelected) colors.tonUstu else colors.yazi2,
                    maxLines = 1,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentSearchesSection(
    recents: List<String>,
    onApply: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val haptics = rememberRubyHaptics()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        SectionHeader(stringResource(R.string.search_recent_title))
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(recents, key = { it }) { item ->
                val shape = corners.pill
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(shape)
                        .background(colors.yuzey2)
                        .border(BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)), shape)
                        .combinedClickable(
                            onClick = {
                                haptics.tick()
                                onApply(item)
                            },
                            onLongClick = {
                                haptics.longPress()
                                onRemove(item)
                            },
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = RubyIcons.History,
                        contentDescription = null,
                        tint = colors.yazi2,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = item,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun FrequentAppsSection(
    apps: List<com.shurai.ruby.core.model.AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    onLaunch: (com.shurai.ruby.core.model.AppKey) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        SectionHeader(stringResource(R.string.search_frequent_title))
        SearchCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                apps.take(4).forEach { entry ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        AppIcon(
                            key = entry.key,
                            label = entry.label,
                            style = iconStyle,
                            onClick = { onLaunch(entry.key) },
                            showLabel = true,
                            onWallpaper = false,
                            iconShape = iconShape,
                            cornerPercent = iconCornerPercent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentFilesSection(
    files: List<SearchResult.FileItem>,
    onOpen: (SearchResult.FileItem) -> Unit,
    onShare: (SearchResult.FileItem) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        SectionHeader(stringResource(R.string.search_recent_files_title))
        SearchCard {
            Column {
                files.forEachIndexed { index, file ->
                    key(file.id) {
                        if (index > 0) SectionRowDivider()
                        FileResultRow(
                            file = file,
                            richMeta = false,
                            onOpen = { onOpen(file) },
                            onShare = { onShare(file) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BestMatchAppCard(
    topMatch: TopAppMatch,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    onLaunchApp: () -> Unit,
    onLaunchShortcut: (com.shurai.ruby.core.model.AppShortcut) -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        SectionHeader(stringResource(R.string.search_best_match_title))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = corners.shape(24.dp),
            color = colors.yuzey2,
            border = BorderStroke(1.dp, colors.ton),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = onLaunchApp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconBadge(
                        key = topMatch.app.entry.key,
                        style = iconStyle,
                        cornerPercent = iconCornerPercent,
                        iconShape = iconShape,
                        size = 52.dp,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = topMatch.app.entry.label,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.yazi,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(R.string.search_scope_apps),
                            fontSize = 13.sp,
                            color = colors.yazi2,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clip(corners.pill)
                            .background(colors.ton)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.search_open_app),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.tonUstu,
                        )
                    }
                }

                if (topMatch.shortcuts.isNotEmpty()) {
                    SectionRowDivider()
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(topMatch.shortcuts.take(4), key = { it.shortcut.id }) { item ->
                            Row(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(corners.pill)
                                    .background(colors.yuzey3)
                                    .clickable(role = Role.Button) { onLaunchShortcut(item.shortcut) }
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                val bmp = item.icon
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape),
                                    )
                                } else {
                                    Icon(
                                        imageVector = SearchIcons.Shortcut,
                                        contentDescription = null,
                                        tint = colors.vurgu,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = item.shortcut.label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.yazi,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        // Sentence case, 13 sp medium: same group-title voice as Settings (Figma E15–E17).
        // Cümle düzeni, 13 sp orta kalınlık: Ayarlar'daki grup başlıklarıyla aynı ses (Figma E15–E17).
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = RubyTheme.colors.yazi2,
        modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
    )
}

@Composable
private fun SearchSectionBlock(
    section: SearchSection,
    scope: SearchScope,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    highlightFirstApp: Boolean,
    copiedCalculatorId: String?,
    contactsPermissionDenied: Boolean,
    filesPermissionDenied: Boolean,
    hasAllFilesAccess: Boolean,
    peekShortcutIcon: (String) -> ImageBitmap?,
    loadShortcutIcon: suspend (String) -> ImageBitmap?,
    peekContactPhoto: (String) -> ImageBitmap?,
    loadContactPhoto: suspend (String) -> ImageBitmap?,
    onEvent: (SearchEvent) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestMediaPermissions: () -> Unit,
) {
    val colors = RubyTheme.colors
    val isContactsPermOnly = section.results.size == 1 &&
        section.results.first() is SearchResult.ContactsPermissionPrompt
    val isFilesPermOnly = section.results.size == 1 &&
        section.results.first() is SearchResult.FilesPermissionPrompt

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
    ) {
        if (!isContactsPermOnly && !isFilesPermOnly && scope == SearchScope.ALL) {
            SectionHeader(stringResource(section.titleRes))
        }

        if (isContactsPermOnly) {
            PermissionPromptCard(
                icon = SearchIcons.Person,
                promptText = stringResource(R.string.search_contacts_prompt),
                grantLabel = stringResource(R.string.search_contacts_grant),
                openSettingsLabel = stringResource(R.string.search_contacts_open_settings),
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

        if (isFilesPermOnly) {
            PermissionPromptCard(
                icon = RubyIcons.Folder,
                promptText = stringResource(R.string.search_files_prompt),
                grantLabel = stringResource(R.string.search_files_grant),
                openSettingsLabel = stringResource(R.string.search_files_open_settings),
                denied = filesPermissionDenied,
                onAction = {
                    if (filesPermissionDenied) {
                        onEvent(SearchEvent.OpenOwnAppSettings)
                    } else {
                        onRequestMediaPermissions()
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
                        val highlightModifier = if (highlightFirstApp && index == 0) {
                            Modifier
                                .clip(RubyTheme.corners.shape(16.dp))
                                .background(colors.yuzey3)
                        } else {
                            Modifier
                        }
                        AppIcon(
                            key = item.entry.key,
                            label = item.entry.label,
                            style = iconStyle,
                            onClick = { onEvent(SearchEvent.LaunchApp(item.entry.key)) },
                            showLabel = true,
                            onWallpaper = false,
                            iconShape = iconShape,
                            cornerPercent = iconCornerPercent,
                            modifier = highlightModifier,
                        )
                    }
                }
            }
            return
        }

        val fileResults = section.results.filterIsInstance<SearchResult.FileItem>()
        if (fileResults.isNotEmpty()) {
            val isFilesScope = scope == SearchScope.FILES
            val visibleFiles = if (isFilesScope) fileResults else fileResults.take(4)
            SearchCard {
                Column {
                    visibleFiles.forEachIndexed { index, file ->
                        key(file.id) {
                            if (index > 0) SectionRowDivider()
                            FileResultRow(
                                file = file,
                                richMeta = isFilesScope,
                                onOpen = { onEvent(SearchEvent.OpenFile(file)) },
                                onShare = { onEvent(SearchEvent.ShareFile(file)) },
                            )
                        }
                    }
                    if (isFilesScope && !hasAllFilesAccess) {
                        SectionRowDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { onEvent(SearchEvent.OpenAllFilesAccess) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.search_files_all_access_hint),
                                fontSize = 13.sp,
                                color = colors.vurgu,
                                modifier = Modifier.weight(1f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = RubyIcons.ArrowOutward,
                                contentDescription = null,
                                tint = colors.vurgu,
                                modifier = Modifier.size(18.dp),
                            )
                        }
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

        val webAndStore = section.results.filter {
            it is SearchResult.Web || it is SearchResult.WebSuggestion || it is SearchResult.PlayStore
        }
        if (webAndStore.isNotEmpty()) {
            SearchCard {
                Column {
                    webAndStore.forEachIndexed { index, item ->
                        key(item.id) {
                            if (index > 0) SectionRowDivider()
                            when (item) {
                                is SearchResult.Web -> WebActionRow(
                                    icon = RubyIcons.Public,
                                    title = stringResource(R.string.search_web_action, item.query),
                                    subtitle = null,
                                    onClick = { onEvent(SearchEvent.SearchWeb(item.query)) },
                                )

                                is SearchResult.WebSuggestion -> WebActionRow(
                                    icon = RubyIcons.Search,
                                    title = item.suggestion,
                                    subtitle = null,
                                    onClick = { onEvent(SearchEvent.SearchWeb(item.suggestion)) },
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FileResultRow(
    file: SearchResult.FileItem,
    richMeta: Boolean,
    onOpen: () -> Unit,
    onShare: () -> Unit,
) {
    val colors = RubyTheme.colors
    val haptics = rememberRubyHaptics()
    val typeLabel = stringResource(fileTypeLabelRes(file.category))
    val folder = file.relativePath.ifBlank { null }
    val sizeText = formatFileSize(file.sizeBytes)
    val dateText = formatFileDate(file.dateModifiedSeconds)
    val metaLine = if (richMeta) {
        listOfNotNull(typeLabel, folder, sizeText, dateText).joinToString(" · ")
    } else {
        listOfNotNull(typeLabel, sizeText, dateText).joinToString(" · ")
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .combinedClickable(
                onClick = onOpen,
                onLongClick = {
                    haptics.longPress()
                    onShare()
                },
            )
            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LeadingIconCircle(icon = fileCategoryIcon(file.category))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = file.name,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = metaLine,
                fontSize = 12.sp,
                color = colors.yazi2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        RowActionButton(
            icon = RubyIcons.Share,
            contentDescription = stringResource(R.string.search_file_share),
            onClick = onShare,
        )
    }
}

@Composable
private fun SearchCard(content: @Composable () -> Unit) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    RubySurface(
        modifier = Modifier.fillMaxWidth(),
        role = SurfaceRole.CARD,
        shape = RubyTheme.corners.shape(20.dp),
        color = colors.yuzey2,
        borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
    ) {
        content()
    }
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
                    .clip(RubyTheme.corners.pill)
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
private fun PermissionPromptCard(
    icon: ImageVector,
    promptText: String,
    grantLabel: String,
    openSettingsLabel: String,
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
            LeadingIconCircle(icon = icon)
            Spacer(Modifier.width(12.dp))
            if (denied) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = openSettingsLabel,
                        fontSize = 15.sp,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = promptText,
                        fontSize = 13.sp,
                        color = colors.yazi2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = RubyIcons.ArrowOutward,
                    contentDescription = null,
                    tint = colors.yazi2,
                    modifier = Modifier.size(20.dp),
                )
            } else {
                Text(
                    text = promptText,
                    fontSize = 15.sp,
                    color = colors.yazi,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(RubyTheme.corners.pill)
                        .background(colors.ton)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = grantLabel,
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
            imageVector = RubyIcons.ArrowOutward,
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
    voiceSearchAvailable: Boolean,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onQuickWeb: () -> Unit,
    onQuickFiles: () -> Unit,
    onVoiceClick: () -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    val surfaces = RubyTheme.surfaces
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.yazi)

    RubySurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
        role = SurfaceRole.CARD,
        shape = corners.shape(28.dp),
        color = colors.yuzey2,
        borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
        baseShadowElevation = 6.dp,
    ) {
        Box(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(corners.pill)
                    .background(colors.yuzey3)
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = RubyIcons.Search,
                    contentDescription = null,
                    tint = colors.vurgu,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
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
                if (query.isNotEmpty()) {
                    RowActionButton(
                        icon = RubyIcons.Close,
                        contentDescription = stringResource(R.string.search_clear),
                        onClick = onClear,
                    )
                } else {
                    // Quick trailing actions matching the opening pill reveal: web, files, microphone.
                    // Açılış hapıyla aynı sağ hızlı simgeler: internet, dosyalar, mikrofon.
                    RowActionButton(
                        icon = RubyIcons.Public,
                        contentDescription = stringResource(R.string.search_quick_web),
                        onClick = onQuickWeb,
                    )
                    RowActionButton(
                        icon = RubyIcons.Folder,
                        contentDescription = stringResource(R.string.search_quick_files),
                        onClick = onQuickFiles,
                    )
                    if (voiceSearchAvailable) {
                        RowActionButton(
                            icon = RubyIcons.Mic,
                            contentDescription = stringResource(R.string.search_quick_voice),
                            onClick = onVoiceClick,
                        )
                    }
                }
            }
        }
    }
}

private fun scopeLabelRes(scope: SearchScope): Int = when (scope) {
    SearchScope.ALL -> R.string.search_scope_all
    SearchScope.APPS -> R.string.search_scope_apps
    SearchScope.FILES -> R.string.search_scope_files
    SearchScope.WEB -> R.string.search_scope_web
    SearchScope.CONTACTS -> R.string.search_scope_contacts
    SearchScope.SETTINGS -> R.string.search_scope_settings
}

private fun fileCategoryLabelRes(category: FileCategory): Int = when (category) {
    FileCategory.IMAGES -> R.string.search_file_cat_images
    FileCategory.VIDEO -> R.string.search_file_cat_video
    FileCategory.AUDIO -> R.string.search_file_cat_audio
    FileCategory.DOCUMENTS -> R.string.search_file_cat_documents
    FileCategory.DOWNLOADS -> R.string.search_file_cat_downloads
}

private fun fileTypeLabelRes(category: FileCategory): Int = when (category) {
    FileCategory.IMAGES -> R.string.search_file_type_image
    FileCategory.VIDEO -> R.string.search_file_type_video
    FileCategory.AUDIO -> R.string.search_file_type_audio
    FileCategory.DOCUMENTS -> R.string.search_file_type_document
    FileCategory.DOWNLOADS -> R.string.search_file_type_download
}

private fun fileCategoryIcon(category: FileCategory): ImageVector = when (category) {
    FileCategory.IMAGES -> RubyIcons.PhotoLibrary
    FileCategory.VIDEO -> RubyIcons.Videocam
    FileCategory.AUDIO -> RubyIcons.MusicNote
    FileCategory.DOCUMENTS -> RubyIcons.Description
    FileCategory.DOWNLOADS -> RubyIcons.Download
}

private fun formatFileSize(bytes: Long): String = when {
    bytes <= 0L -> "0 B"
    bytes < 1024L -> "$bytes B"
    bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
    bytes < 1024L * 1024L * 1024L -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    else -> String.format(Locale.getDefault(), "%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
}

private fun formatFileDate(epochSeconds: Long): String? {
    if (epochSeconds <= 0L) return null
    return runCatching {
        val date = Instant.ofEpochSecond(epochSeconds).atZone(ZoneId.systemDefault()).toLocalDate()
        date.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    }.getOrNull()
}

private const val PULL_DISMISS_THRESHOLD_DP = 64f
private const val DISMISS_VELOCITY = 600f
private const val ROW_ENTER_MS = 120

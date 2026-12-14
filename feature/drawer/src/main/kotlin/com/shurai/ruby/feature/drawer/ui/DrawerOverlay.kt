// DrawerOverlay & stateless DrawerContent: opaque yuzey1 app drawer with smooth graphicsLayer reveal,
// frequently used card, lightweight 86 dp grid cells, morphing bottom bar and 72 dp scrubber bubble.
// DrawerOverlay ve durumsuz DrawerContent: akıcı graphicsLayer açılışlı opak yuzey1 uygulama çekmecesi,
// sık kullanılanlar kartı, hafif 86 dp ızgara hücreleri, dönüşen alt çubuk ve 72 dp harf balonu.
package com.shurai.ruby.feature.drawer.ui

import android.graphics.Rect
import androidx.compose.ui.res.pluralStringResource
import com.shurai.ruby.core.designsystem.component.RubySearchPill
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.RubyChip
import com.shurai.ruby.core.designsystem.component.RubySurface
import com.shurai.ruby.core.designsystem.component.SurfaceRole
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.DrawerSort
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconStyle
import com.shurai.ruby.feature.drawer.R
import com.shurai.ruby.feature.drawer.vm.DrawerEvent
import com.shurai.ruby.feature.drawer.vm.DrawerLetter
import com.shurai.ruby.feature.drawer.vm.DrawerMenuAnchor
import com.shurai.ruby.feature.drawer.vm.DrawerTab
import com.shurai.ruby.feature.drawer.vm.DrawerUiState
import com.shurai.ruby.feature.drawer.vm.DrawerViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import kotlin.math.roundToInt

/**
 * Full-screen drawer layer rendered above HomeScreen. Stays unmounted when fully closed so it
 * adds zero idle draw or touch overhead to the home screen.
 *
 * Ana ekranın üstünde çizilen tam ekran çekmece katmanı. Tamamen kapalıyken ağaçtan kalkar;
 * böylece ana ekranda boşta çizim ya da dokunma maliyeti yaratmaz.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DrawerOverlay(
    isOpen: Boolean,
    controller: DrawerController,
    onDismiss: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onSearchEverywhere: (String) -> Unit = { onOpenSearch() },
    onStartExternalDrag: (AppEntry, Offset) -> Unit = { _, _ -> },
    onUpdateExternalDrag: (Offset) -> Unit = {},
    onEndExternalDrag: () -> Unit = {},
    viewModel: DrawerViewModel = koinViewModel(),
) {
    // A home-screen drag also mounts the layer so it can follow the finger before "open".
    // Ana ekrandan sürükleme de katmanı ağaca ekler; böylece "açık" olmadan parmağı izleyebilir.
    var mounted by remember { mutableStateOf(isOpen) }
    var externalDragActive by remember { mutableStateOf(false) }
    if ((isOpen || controller.isActive || externalDragActive) && !mounted) mounted = true
    if (!mounted) return

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val motion = RubyTheme.motion
    val density = LocalDensity.current
    val externalDragSlopPx = with(density) { 8.dp.toPx() }
    val gridState = rememberLazyGridState()
    val anchorState = controller.anchorState
    controller.animationsEnabled = motion.animationsEnabled
    var hasReachedOpen by remember { mutableStateOf(false) }
    val currentIsOpen by rememberUpdatedState(isOpen)
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnStartDrag by rememberUpdatedState(onStartExternalDrag)
    val currentOnUpdateDrag by rememberUpdatedState(onUpdateExternalDrag)
    val currentOnEndDrag by rememberUpdatedState(onEndExternalDrag)
    val dragRef = remember { DrawerExternalDragRef() }

    val contentDragAlpha by animateFloatAsState(
        targetValue = if (externalDragActive) 0f else 1f,
        animationSpec = motion.tweenSpec(130),
        label = "drawerExternalDragAlpha",
    )

    BackHandler(enabled = isOpen) {
        when {
            state.appMenu != null -> viewModel.onEvent(DrawerEvent.DismissAppMenu)
            state.hiddenSheetOpen -> viewModel.onEvent(DrawerEvent.DismissHiddenSheet)
            state.isFilterActive || viewModel.filterQuery.isNotEmpty() -> viewModel.onEvent(DrawerEvent.ClearFilter)
            else -> onDismiss()
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val heightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        // Update anchors before animating so first open always slides smoothly up from Closed -> Open.
        // İlk açılışın her zaman Closed -> Open yönünde kayması için animasyondan önce çapaları güncelle.
        LaunchedEffect(isOpen, heightPx) {
            anchorState.updateAnchors(
                newAnchors = DraggableAnchors {
                    DrawerAnchor.Open at 0f
                    DrawerAnchor.Closed at heightPx
                },
                newTarget = anchorState.currentValue,
            )
            // Apply finger movement that arrived before anchors existed, then let the drag own it.
            // Çapalar yokken gelen parmak hareketini uygula; gerisini sürükleme yönetir.
            if (controller.pendingDelta != 0f) {
                anchorState.dispatchRawDelta(controller.pendingDelta)
                controller.pendingDelta = 0f
            }
            if (controller.isActive && !isOpen) return@LaunchedEffect
            if (isOpen) {
                if (motion.animationsEnabled) {
                    anchorState.animateTo(DrawerAnchor.Open)
                } else {
                    anchorState.snapTo(DrawerAnchor.Open)
                }
            } else {
                hasReachedOpen = false
                viewModel.onEvent(DrawerEvent.ResetOverlays)
                if (motion.animationsEnabled) {
                    anchorState.animateTo(DrawerAnchor.Closed)
                } else {
                    anchorState.snapTo(DrawerAnchor.Closed)
                }
                if (!externalDragActive) {
                    mounted = false
                }
            }
        }

        // Unmount once an external drag to the home screen finishes and the drawer is closed.
        // Ana ekrana dış sürükleme bitip çekmece kapandığında katmanı ağaçtan kaldır.
        LaunchedEffect(isOpen, externalDragActive) {
            if (!isOpen && !externalDragActive && anchorState.settledValue == DrawerAnchor.Closed) {
                mounted = false
            }
        }

        // A drag that was released below the threshold slides back; unmount once it rests closed.
        // Eşiğin altında bırakılan sürükleme geri kayar; kapalı yerleşince katmanı ağaçtan kaldır.
        LaunchedEffect(controller) {
            snapshotFlow { !currentIsOpen && !controller.isActive && anchorState.settledValue == DrawerAnchor.Closed }
                .distinctUntilChanged()
                .collect { idleClosed -> if (idleClosed && !hasReachedOpen) mounted = false }
        }

        // Only dismiss on Closed after the drawer actually opened, avoiding a frame-1 false dismiss.
        // Yalnızca çekmece gerçekten açıldıktan sonra Closed olunca kapat; 1. karede yanlış kapanmayı önle.
        LaunchedEffect(anchorState) {
            snapshotFlow { anchorState.settledValue }
                .distinctUntilChanged()
                .collect { settled ->
                    when (settled) {
                        DrawerAnchor.Open -> hasReachedOpen = true
                        DrawerAnchor.Closed -> if (hasReachedOpen && currentIsOpen) {
                            hasReachedOpen = false
                            currentOnDismiss()
                        }
                    }
                }
        }

        val nestedScrollConnection = remember(anchorState, heightPx, motion.animationsEnabled) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    val currentOffset = anchorState.offset.takeUnless { it.isNaN() } ?: 0f
                    if (available.y < 0f && currentOffset > 0f && source == NestedScrollSource.UserInput) {
                        return Offset(0f, anchorState.dispatchRawDelta(available.y))
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    // Only start pulling the sheet down once the grid reaches its very top.
                    // Yalnızca ızgara en üstteyken katmanı aşağı çekmeye başla.
                    if (available.y > 0f && source == NestedScrollSource.UserInput) {
                        return Offset(0f, anchorState.dispatchRawDelta(available.y))
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    val currentOffset = anchorState.offset.takeUnless { it.isNaN() } ?: 0f
                    if (currentOffset > 0f) {
                        settleDrawer(available.y)
                        return available
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    val currentOffset = anchorState.offset.takeUnless { it.isNaN() } ?: 0f
                    if (currentOffset > 0f) {
                        settleDrawer(available.y)
                        return available
                    }
                    return Velocity.Zero
                }

                private suspend fun settleDrawer(velocityY: Float) {
                    val currentOffset = anchorState.offset.takeUnless { it.isNaN() } ?: 0f
                    val shouldClose = velocityY > CLOSE_FLING_VELOCITY || currentOffset > heightPx * CLOSE_THRESHOLD
                    val target = if (shouldClose) DrawerAnchor.Closed else DrawerAnchor.Open
                    if (motion.animationsEnabled) {
                        anchorState.animateTo(target)
                    } else {
                        anchorState.snapTo(target)
                    }
                    if (shouldClose) currentOnDismiss()
                }
            }
        }

        // Keep drag & nested scroll on a stationary host so graphicsLayer translation never shifts touch deltas.
        // Also tracks long-press -> 8 dp drag handoff to HomeDragController so sliding the drawer down
        // never breaks pointer continuity.
        //
        // Sürükleme ve nestedScroll sabit konakta durur; graphicsLayer kaydırması dokunma farklarını bozmaz.
        // Uzun basma → 8 dp sürükleme devrini de izler; çekmece aşağı kayarken dokunma kesilmez.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(externalDragSlopPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        dragRef.lastRootPosition = down.position
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                if (externalDragActive) {
                                    change?.consume()
                                    externalDragActive = false
                                    currentOnEndDrag()
                                }
                                dragRef.armedEntry = null
                                break
                            }
                            dragRef.lastRootPosition = change.position
                            val armed = dragRef.armedEntry
                            if (externalDragActive) {
                                change.consume()
                                currentOnUpdateDrag(change.position)
                            } else if (armed != null &&
                                (change.position - dragRef.armedAnchor).getDistance() >= externalDragSlopPx
                            ) {
                                change.consume()
                                dragRef.armedEntry = null
                                externalDragActive = true
                                viewModel.onEvent(DrawerEvent.DismissAppMenu)
                                currentOnStartDrag(armed, change.position)
                            }
                        }
                    }
                }
                .anchoredDraggable(
                    state = anchorState,
                    orientation = Orientation.Vertical,
                    enabled = !externalDragActive,
                    flingBehavior = AnchoredDraggableDefaults.flingBehavior(state = anchorState),
                )
                .nestedScroll(nestedScrollConnection),
        ) {
            // Opaque yuzey1 sheet translated in draw phase only (no backdrop dim, no per-frame relayout).
            // Opak yuzey1 katman yalnız çizim aşamasında kayar (arka plan karartma ve yeniden yerleşim yok).
            DrawerContent(
                // Field text read synchronously from the ViewModel (see DrawerViewModel.filterQuery).
                // Alan metni ViewModel'den eşzamanlı okunur (bkz. DrawerViewModel.filterQuery).
                state = state.copy(filterQuery = viewModel.filterQuery),
                gridState = gridState,
                onEvent = { event ->
                    if (event is DrawerEvent.OpenAppMenu && state.canAddToHome) {
                        dragRef.armedEntry = event.entry
                        dragRef.armedAnchor = dragRef.lastRootPosition
                    }
                    viewModel.onEvent(event)
                },
                onOpenSearch = onOpenSearch,
                onSearchEverywhere = { query ->
                    onDismiss()
                    onSearchEverywhere(query)
                },
                onOpenSettings = {
                    onDismiss()
                    onOpenSettings()
                },
                openProgress = {
                    val o = anchorState.offset.takeUnless { it.isNaN() } ?: heightPx
                    (1f - o / heightPx).coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val o = anchorState.offset.takeUnless { it.isNaN() } ?: heightPx
                        translationY = o.coerceAtLeast(0f)
                        alpha = contentDragAlpha
                    },
            )
        }
    }
}

/**
 * Stateless drawer UI: renders header, optional profile tabs and frequent card inside the grid so
 * they scroll naturally, morphs the fixed-size bottom bar between search pill and drawer controls,
 * and shows the alphabet scrubber bubble and overlays.
 *
 * Durumsuz çekmece arayüzü: başlık, isteğe bağlı profil sekmeleri ve sık kullanılanlar kartını
 * içerikle kayması için ızgara içinde çizer; sabit boyutlu alt çubuğu arama hapı ile çekmece
 * ayarları arasında dönüştürür ve harf balonu ile katmanları gösterir.
 */
@Composable
fun DrawerContent(
    state: DrawerUiState,
    gridState: LazyGridState,
    onEvent: (DrawerEvent) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    onSearchEverywhere: (String) -> Unit = { onOpenSearch() },
    openProgress: () -> Float = { 1f },
    initialScrubLetter: String? = null,
) {
    val colors = RubyTheme.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val haptics = rememberRubyHaptics()

    val statusTopDp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val contentRevealPx = with(density) { CONTENT_REVEAL_SHIFT_DP.dp.toPx() }
    val scrollThresholdPx = with(density) { SCROLL_MORPH_THRESHOLD_DP.dp.toPx() }
    val directionThresholdPx = with(density) { SCROLL_DIRECTION_HYSTERESIS_DP.dp.toPx() }

    val hasScrubber = state.letters.isNotEmpty()
    val headerItemCount = 1 +
        (if (state.hasWorkProfile) 1 else 0) +
        (if (state.frequentApps.isNotEmpty()) 1 else 0)

    // Initial state matches the starting scroll position so both scrolled screenshots and live drags align.
    // Başlangıç durumu başlangıç kaydırma konumuyla eşleşir; hem kaydırılmış testler hem canlı kaydırma uyar.
    var showSettingsBar by remember(gridState, scrollThresholdPx) {
        mutableStateOf(
            gridState.firstVisibleItemIndex > 0 ||
                gridState.firstVisibleItemScrollOffset > scrollThresholdPx,
        )
    }

    LaunchedEffect(gridState, scrollThresholdPx, directionThresholdPx) {
        var prevIndex = gridState.firstVisibleItemIndex
        var prevOffset = gridState.firstVisibleItemScrollOffset
        var baselineSet = false
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .distinctUntilChanged()
            .collect { (index, offset) ->
                // The first emission is the settled layout position (the grid may realign a restored index to
                // its row start); treat it as the baseline, not as an upward scroll.
                // İlk değer yerleşmiş konumdur (ızgara geri yüklenen sırayı satır başına hizalayabilir);
                // yukarı kaydırma sayılmaz, karşılaştırma tabanı olur.
                if (!baselineSet) {
                    baselineSet = true
                    prevIndex = index
                    prevOffset = offset
                    if (index == 0 && offset <= scrollThresholdPx) showSettingsBar = false
                    return@collect
                }
                if (index == 0 && offset <= scrollThresholdPx) {
                    showSettingsBar = false
                    prevIndex = index
                    prevOffset = offset
                } else if (index > prevIndex || (index == prevIndex && offset > prevOffset + directionThresholdPx)) {
                    showSettingsBar = true
                    prevIndex = index
                    prevOffset = offset
                } else if (index < prevIndex || (index == prevIndex && offset < prevOffset - directionThresholdPx)) {
                    showSettingsBar = false
                    prevIndex = index
                    prevOffset = offset
                }
            }
    }

    var activeScrubLetter by remember(initialScrubLetter) { mutableStateOf(initialScrubLetter) }
    var lastBubbleLetter by remember(initialScrubLetter) { mutableStateOf(initialScrubLetter) }
    var scrubTouchYPx by remember(initialScrubLetter) { mutableStateOf<Float?>(null) }

    val visibleLetter by remember(state.itemLetters, activeScrubLetter, headerItemCount) {
        derivedStateOf {
            activeScrubLetter ?: state.itemLetters.getOrNull(
                (gridState.firstVisibleItemIndex - headerItemCount).coerceAtLeast(0),
            )
        }
    }

    RubySurface(
        modifier = modifier.fillMaxSize(),
        role = SurfaceRole.FULL_SCREEN,
        shape = RectangleShape,
        color = colors.yuzey1,
    ) {
        // Content glides 24 dp up and fades 0 -> 1 tied to openProgress in graphicsLayer (no recomposition).
        // İçerik açılma ilerlemesine bağlı 24 dp yukarı ve 0 -> 1 saydamlıkla gelir (graphicsLayer'da okunur).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = openProgress()
                    translationY = (1f - p) * contentRevealPx
                    alpha = p
                },
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(state.gridColumns),
                state = gridState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 12.dp,
                    top = statusTopDp + 4.dp,
                    end = if (hasScrubber) 28.dp else 12.dp,
                    bottom = 96.dp + navBottomDp,
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(
                    key = "drawer_header",
                    contentType = "drawer_header",
                    span = { GridItemSpan(maxLineSpan) },
                ) {
                    DrawerHeader(onOpenSettings = onOpenSettings)
                }

                if (state.hasWorkProfile) {
                    item(
                        key = "drawer_tabs",
                        contentType = "drawer_tabs",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        DrawerProfileTabs(
                            selected = state.selectedTab,
                            onSelect = { tab ->
                                onEvent(DrawerEvent.SelectTab(tab))
                                scope.launch { gridState.scrollToItem(0) }
                            },
                        )
                    }
                }

                if (state.frequentApps.isNotEmpty()) {
                    item(
                        key = "drawer_frequent",
                        contentType = "drawer_frequent",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        FrequentAppsCard(
                            apps = state.frequentApps,
                            iconStyle = state.iconStyle,
                            iconShape = state.iconShape,
                            iconCornerPercent = state.iconCornerPercent,
                            iconSize = state.iconSize.dp.dp,
                            showLabels = state.showLabels,
                            badgedPackages = state.badgedPackages,
                            onAppClick = { entry, bounds ->
                                onEvent(DrawerEvent.LaunchApp(entry.key, bounds))
                            },
                            onAppLongClick = { entry, anchor ->
                                onEvent(DrawerEvent.OpenAppMenu(entry, anchor))
                            },
                        )
                    }
                }

                if (state.apps.isEmpty() && state.filterQuery.isNotBlank()) {
                    item(
                        key = "drawer_filter_empty",
                        contentType = "drawer_filter_empty",
                        span = { GridItemSpan(maxLineSpan) },
                    ) {
                        DrawerFilterEmptyState(
                            query = state.filterQuery.trim(),
                            onSearchEverywhere = { onSearchEverywhere(state.filterQuery.trim()) },
                        )
                    }
                } else {
                    val activeQuery = state.filterQuery.trim()
                    if (activeQuery.isNotEmpty()) {
                        // Figma E12: result count above the filtered grid.
                        // Figma E12: süzülen ızgaranın üstünde sonuç sayısı.
                        item(
                            key = "drawer_filter_count",
                            contentType = "drawer_filter_count",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            Text(
                                text = pluralStringResource(R.plurals.drawer_filter_count, state.apps.size, state.apps.size),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = RubyTheme.colors.yazi2,
                                modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp),
                            )
                        }
                    }
                    items(
                        items = state.apps,
                        key = { it.key.id },
                        contentType = { "drawer_app" },
                    ) { entry ->
                        DrawerAppCell(
                            entry = entry,
                            iconStyle = state.iconStyle,
                            iconShape = state.iconShape,
                            iconCornerPercent = state.iconCornerPercent,
                            iconSize = state.iconSize.dp.dp,
                            showLabel = state.showLabels,
                            isNew = entry.key.id in state.newAppIds,
                            hasBadge = entry.key.packageName in state.badgedPackages,
                            onClick = { bounds ->
                                onEvent(DrawerEvent.LaunchApp(entry.key, bounds))
                            },
                            onLongClick = { anchor ->
                                onEvent(DrawerEvent.OpenAppMenu(entry, anchor))
                            },
                        )
                    }
                    if (activeQuery.isNotEmpty()) {
                        // Figma E12: the drawer only filters apps, so offer the full search for the same words.
                        // Figma E12: çekmece yalnız uygulama süzer; aynı sorgu için genel aramayı öner.
                        item(
                            key = "drawer_search_everywhere",
                            contentType = "drawer_search_everywhere",
                            span = { GridItemSpan(maxLineSpan) },
                        ) {
                            DrawerSearchEverywhereRow(
                                query = activeQuery,
                                onClick = { onSearchEverywhere(activeQuery) },
                            )
                        }
                    }
                }
            }

            if (hasScrubber) {
                AlphabetScrubberWithBubble(
                    letters = state.letters,
                    activeLetter = visibleLetter,
                    scrubbing = activeScrubLetter != null,
                    bubbleLetter = lastBubbleLetter,
                    scrubTouchYPx = scrubTouchYPx,
                    onSelectLetter = { letter ->
                        activeScrubLetter = letter.label
                        lastBubbleLetter = letter.label
                        haptics.tick()
                        scope.launch { gridState.scrollToItem(headerItemCount + letter.firstItemIndex) }
                    },
                    onScrubMove = { touchY ->
                        scrubTouchYPx = touchY
                    },
                    onScrubEnd = {
                        activeScrubLetter = null
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(
                            top = statusTopDp + 56.dp,
                            bottom = 92.dp + navBottomDp,
                        ),
                )
            }
        }

        // Fixed-frame bottom panel morphing between app filter pill/field and drawer settings bar.
        // Uygulama süzgeci hapı/alanı ile çekmece ayarları çubuğu arasında dönüşen sabit çerçeveli alt panel.
        DrawerBottomPanel(
            showSettingsBar = showSettingsBar && !state.isFilterActive && state.filterQuery.isEmpty(),
            isFilterActive = state.isFilterActive || state.filterQuery.isNotEmpty(),
            filterQuery = state.filterQuery,
            sort = state.sort,
            gridColumns = state.gridColumns,
            hiddenCount = state.hiddenApps.size,
            voiceSearchAvailable = state.voiceSearchAvailable,
            onActivateFilter = { onEvent(DrawerEvent.ActivateFilter) },
            onFilterQueryChange = { onEvent(DrawerEvent.FilterQueryChanged(it)) },
            // X first clears the typed text and keeps the field and keyboard; a second tap on the empty
            // field closes the filter. The drawer itself stays open either way.
            // X önce yazılanı siler, alan ve klavye kalır; boş alanda ikinci dokunuş süzgeci kapatır.
            // Çekmecenin kendisi her iki durumda da açık kalır.
            onClearFilter = {
                if (state.filterQuery.isNotEmpty()) {
                    onEvent(DrawerEvent.FilterQueryChanged(""))
                } else {
                    onEvent(DrawerEvent.ClearFilter)
                }
            },
            onSubmitFilter = {
                if (state.apps.isNotEmpty()) {
                    onEvent(DrawerEvent.LaunchFirstFilteredApp)
                } else if (state.filterQuery.isNotBlank()) {
                    onSearchEverywhere(state.filterQuery.trim())
                }
            },
            onVoiceClick = { onEvent(DrawerEvent.LaunchVoiceSearch) },
            onCycleSort = { onEvent(DrawerEvent.CycleSort) },
            onCycleColumns = { onEvent(DrawerEvent.CycleColumns) },
            onOpenHidden = { onEvent(DrawerEvent.OpenHiddenSheet) },
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        state.appMenu?.let { menu ->
            DrawerAppMenuOverlay(
                state = menu,
                iconStyle = state.iconStyle,
                iconShape = state.iconShape,
                iconCornerPercent = state.iconCornerPercent,
                iconSize = state.iconSize.dp.dp,
                showLabels = state.showLabels,
                canAddToHome = state.canAddToHome,
                onDismiss = { onEvent(DrawerEvent.DismissAppMenu) },
                onShortcutClick = { shortcut -> onEvent(DrawerEvent.LaunchShortcut(shortcut)) },
                onAppInfo = { key -> onEvent(DrawerEvent.OpenAppInfo(key)) },
                onAddToHome = { key -> onEvent(DrawerEvent.AddToHome(key)) },
                onUninstallOrDisable = { key, isSystem ->
                    onEvent(DrawerEvent.UninstallOrDisable(key, isSystem))
                },
            )
        }

        if (state.hiddenSheetOpen) {
            DrawerHiddenAppsSheet(
                hiddenApps = state.hiddenApps,
                iconStyle = state.iconStyle,
                iconShape = state.iconShape,
                iconCornerPercent = state.iconCornerPercent,
                onUnhide = { appId -> onEvent(DrawerEvent.UnhideApp(appId)) },
                onDismiss = { onEvent(DrawerEvent.DismissHiddenSheet) },
            )
        }
    }
}

@Composable
private fun DrawerHeader(
    onOpenSettings: () -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .padding(start = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.drawer_title),
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenSettings),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RubyIcons.Settings,
                contentDescription = stringResource(R.string.drawer_settings),
                tint = colors.yazi2,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun DrawerProfileTabs(
    selected: DrawerTab,
    onSelect: (DrawerTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RubyChip(
            label = stringResource(R.string.drawer_tab_personal),
            selected = selected == DrawerTab.PERSONAL,
            onClick = { onSelect(DrawerTab.PERSONAL) },
            modifier = Modifier.heightIn(min = 44.dp),
        )
        RubyChip(
            label = stringResource(R.string.drawer_tab_work),
            selected = selected == DrawerTab.WORK,
            onClick = { onSelect(DrawerTab.WORK) },
            modifier = Modifier.heightIn(min = 44.dp),
        )
    }
}

/**
 * yuzey2 rounded-24 card displaying up to 4 most-launched apps from the last 14 days.
 * Son 14 günde en çok açılan en fazla 4 uygulamayı gösteren köşe 24 yuzey2 kartı.
 */
@Composable
private fun FrequentAppsCard(
    apps: List<AppEntry>,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabels: Boolean,
    badgedPackages: Set<String>,
    onAppClick: (AppEntry, Rect?) -> Unit,
    onAppLongClick: (AppEntry, DrawerMenuAnchor) -> Unit,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    RubySurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, bottom = 8.dp),
        role = SurfaceRole.CARD,
        shape = RubyTheme.corners.shape(24.dp),
        color = colors.yuzey2,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = surfaces.spacing(8.dp), vertical = surfaces.spacing(12.dp)),
        ) {
            Text(
                text = stringResource(R.string.drawer_frequent_title),
                style = MaterialTheme.typography.labelLarge,
                color = colors.yazi2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (slot in 0 until FREQUENT_SLOTS) {
                    val entry = apps.getOrNull(slot)
                    if (entry != null) {
                        Box(modifier = Modifier.weight(1f)) {
                            DrawerAppCell(
                                entry = entry,
                                iconStyle = iconStyle,
                                iconShape = iconShape,
                                iconCornerPercent = iconCornerPercent,
                                iconSize = iconSize,
                                showLabel = showLabels,
                                isNew = false,
                                hasBadge = entry.key.packageName in badgedPackages,
                                onClick = { bounds -> onAppClick(entry, bounds) },
                                onLongClick = { anchor -> onAppLongClick(entry, anchor) },
                            )
                        }
                    } else {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// Plain holder avoids SnapshotState writes during scroll; bounds are computed only on tap or long-press.
// Düz tutucu kaydırma sırasında SnapshotState yazımından kaçınır; sınırlar yalnız dokununca/uzun basınca okunur.
private class CoordinatesRef {
    var value: LayoutCoordinates? = null
}

private class DrawerExternalDragRef {
    var armedEntry: AppEntry? = null
    var armedAnchor: Offset = Offset.Zero
    var lastRootPosition: Offset = Offset.Zero
}

/**
 * Fixed-height (86 dp) drawer cell: avoids onGloballyPositioned so 120 Hz scrolling stays allocation-free,
 * reading LayoutCoordinates only when tapped (for clip-reveal bounds) or long-pressed (for menu anchor).
 *
 * Sabit yükseklikli (86 dp) çekmece hücresi: 120 Hz kaydırmada nesne üretmemek için onGloballyPositioned
 * kullanmaz; LayoutCoordinates'i yalnız dokununca (açılış sınırları) ya da uzun basınca (menü çapası) okur.
 */
@Composable
private fun DrawerAppCell(
    entry: AppEntry,
    iconStyle: IconStyle,
    iconShape: IconShape,
    iconCornerPercent: Int,
    iconSize: Dp,
    showLabel: Boolean,
    isNew: Boolean,
    hasBadge: Boolean,
    onClick: (Rect?) -> Unit,
    onLongClick: (DrawerMenuAnchor) -> Unit,
) {
    val coordsRef = remember { CoordinatesRef() }
    val cellHeight = if (iconSize > 56.dp) 94.dp else CELL_HEIGHT_DP.dp

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(cellHeight),
        contentAlignment = Alignment.TopCenter,
    ) {
        AppIcon(
            key = entry.key,
            label = entry.label,
            style = iconStyle,
            onClick = {
                val coords = coordsRef.value
                val rect = if (coords != null && coords.isAttached) {
                    val b = coords.boundsInRoot()
                    Rect(b.left.roundToInt(), b.top.roundToInt(), b.right.roundToInt(), b.bottom.roundToInt())
                } else {
                    null
                }
                onClick(rect)
            },
            onLongClick = {
                val coords = coordsRef.value
                if (coords != null && coords.isAttached) {
                    val b = coords.boundsInRoot()
                    onLongClick(DrawerMenuAnchor(b.left, b.top, b.right, b.bottom))
                }
            },
            showLabel = showLabel,
            onWallpaper = false,
            iconShape = iconShape,
            cornerPercent = iconCornerPercent,
            iconSize = iconSize,
            // Both new-app indicator and notification dot share the 10 dp top-right vurgu dot slot.
            // Hem yeni uygulama göstergesi hem bildirim noktası sağ üstteki 10 dp vurgu nokta yerini paylaşır.
            badge = isNew || hasBadge,
            modifier = Modifier.onPlaced { coords -> coordsRef.value = coords },
        )
    }
}

/**
 * Right-edge 44 dp touch alphabet scrubber paired with a 72 dp tonal teardrop bubble to the left of
 * the finger. Jumps without animation and fades the bubble out in 120 ms on release.
 *
 * Sağ kenarda 44 dp dokunma alanlı harf kaydırıcı ve parmağın solunda 72 dp ton damla balonu.
 * Animasyonsuz atlar ve bırakınca balon 120 ms'de söner.
 */
@Composable
private fun AlphabetScrubberWithBubble(
    letters: List<DrawerLetter>,
    activeLetter: String?,
    scrubbing: Boolean,
    bubbleLetter: String?,
    scrubTouchYPx: Float?,
    onSelectLetter: (DrawerLetter) -> Unit,
    onScrubMove: (Float) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val density = LocalDensity.current

    val bubbleAlpha by animateFloatAsState(
        targetValue = if (scrubbing) 1f else 0f,
        animationSpec = if (scrubbing) snap() else motion.tweenSpec(BUBBLE_FADE_MS),
        label = "drawer_scrubber_bubble",
    )

    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.CenterEnd,
    ) {
        val rowHeight = if (letters.isNotEmpty()) {
            minOf(24.dp, maxHeight / letters.size)
        } else {
            24.dp
        }
        val columnHeightDp = rowHeight * letters.size
        val columnHeightPx = with(density) { columnHeightDp.toPx() }.coerceAtLeast(1f)
        val bubbleSizePx = with(density) { BUBBLE_SIZE_DP.dp.toPx() }

        // Inner box shares the exact vertical height of the letter column so finger Y maps 1:1 to bubble Y.
        // İç kutu harf sütunuyla aynı dikey yüksekliği paylaşır; parmak Y'si doğrudan balon Y'sine eşlenir.
        Box(
            modifier = Modifier.height(columnHeightDp),
            contentAlignment = Alignment.TopEnd,
        ) {
            if (bubbleAlpha > 0.01f && bubbleLetter != null) {
                val centerY = scrubTouchYPx ?: run {
                    val idx = letters.indexOfFirst { it.label == bubbleLetter }.coerceAtLeast(0)
                    ((idx + 0.5f) / letters.size.coerceAtLeast(1)) * columnHeightPx
                }
                val maxTop = (columnHeightPx - bubbleSizePx).coerceAtLeast(0f)
                val topY = (centerY - bubbleSizePx * 0.5f).coerceIn(0f, maxTop)

                Box(
                    modifier = Modifier
                        .padding(end = 52.dp)
                        .graphicsLayer {
                            translationY = topY
                            alpha = bubbleAlpha
                        }
                        .size(BUBBLE_SIZE_DP.dp)
                        .clip(
                            RubyTheme.corners.shape(
                                topStart = 36.dp,
                                topEnd = 8.dp,
                                bottomEnd = 36.dp,
                                bottomStart = 36.dp,
                            ),
                        )
                        .background(colors.ton),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = bubbleLetter,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.tonUstu,
                        maxLines = 1,
                    )
                }
            }

            // 44 dp touch target; systemGestureExclusion prevents Android's edge-back gesture from stealing scrubs.
            // 44 dp dokunma alanı; systemGestureExclusion, Android kenar geri hareketinin kaydırmayı çalmasını önler.
            Column(
                modifier = Modifier
                    .width(44.dp)
                    .height(columnHeightDp)
                    .systemGestureExclusion()
                    .pointerInput(letters, columnHeightPx) {
                        if (letters.isEmpty() || columnHeightPx <= 0f) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var lastIndex = -1
                            fun dispatchForY(y: Float) {
                                val clampedY = y.coerceIn(0f, columnHeightPx)
                                onScrubMove(clampedY)
                                val idx = ((clampedY / columnHeightPx) * letters.size)
                                    .toInt()
                                    .coerceIn(0, letters.lastIndex)
                                if (idx != lastIndex) {
                                    lastIndex = idx
                                    onSelectLetter(letters[idx])
                                }
                            }
                            down.consume()
                            dispatchForY(down.position.y)
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    onScrubEnd()
                                    break
                                }
                                change.consume()
                                dispatchForY(change.position.y)
                            }
                        }
                    },
                horizontalAlignment = Alignment.End,
            ) {
                letters.forEach { letter ->
                    val isActive = letter.label == activeLetter
                    Box(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .height(rowHeight)
                            .width(22.dp)
                            .clip(RubyTheme.corners.pill)
                            .background(if (isActive) colors.ton else colors.yuzey1.copy(alpha = 0f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = letter.label,
                            fontSize = 11.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isActive) colors.tonUstu else colors.yazi2,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Card row under filtered results: "“query” için her yerde ara" opening the global search (Figma E12).
 * Süzülen sonuçların altındaki kart satırı: genel aramayı aynı sorguyla açar (Figma E12).
 */
@Composable
private fun DrawerSearchEverywhereRow(
    query: String,
    onClick: () -> Unit,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .clip(RubyTheme.corners.shape(20.dp))
            .background(colors.yuzey1)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = RubyIcons.Search,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(R.string.drawer_search_everywhere_for, query),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(
            imageVector = RubyIcons.ArrowOutward,
            contentDescription = null,
            tint = colors.yazi2,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun DrawerFilterEmptyState(
    query: String,
    onSearchEverywhere: () -> Unit,
) {
    val colors = RubyTheme.colors
    val corners = RubyTheme.corners
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(R.string.drawer_filter_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.yazi2,
        )
        Row(
            modifier = Modifier
                .clip(corners.pill)
                .background(colors.ton)
                .clickable(role = Role.Button, onClick = onSearchEverywhere)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = RubyIcons.Search,
                contentDescription = null,
                tint = colors.tonUstu,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = stringResource(R.string.drawer_search_everywhere),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = colors.tonUstu,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Floating bottom panel whose surface width and height stay fixed while its inner content
 * crossfades (200 ms, no AnimatedContent) between the inline app filter pill/field and the drawer settings bar.
 *
 * Dış yüzey genişliği ve yüksekliği sabit kalan yüzen alt panel; iç içerik yerinde uygulama
 * süzgeci hapı/alanı ile çekmece ayarları çubuğu arasında çapraz geçiş yapar (200 ms).
 */
@Composable
private fun DrawerBottomPanel(
    showSettingsBar: Boolean,
    isFilterActive: Boolean,
    filterQuery: String,
    sort: DrawerSort,
    gridColumns: Int,
    hiddenCount: Int,
    voiceSearchAvailable: Boolean,
    onActivateFilter: () -> Unit,
    onFilterQueryChange: (String) -> Unit,
    onClearFilter: () -> Unit,
    onSubmitFilter: () -> Unit,
    onVoiceClick: () -> Unit,
    onCycleSort: () -> Unit,
    onCycleColumns: () -> Unit,
    onOpenHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val surfaces = RubyTheme.surfaces
    val motion = RubyTheme.motion
    val focusRequester = remember { FocusRequester() }
    val progress by animateFloatAsState(
        targetValue = if (showSettingsBar) 1f else 0f,
        animationSpec = motion.tweenSpec(BOTTOM_MORPH_MS),
        label = "drawer_bottom_morph",
    )

    LaunchedEffect(isFilterActive) {
        if (isFilterActive) {
            try {
                focusRequester.requestFocus()
            } catch (_: IllegalStateException) {
            }
        }
    }

    // Grid rows scroll behind the floating panel; a short fade into the drawer surface keeps icon slices from
    // showing below and around it (functional scrim, not decoration).
    // Izgara satırları yüzen panelin arkasından geçer; çekmece yüzeyine kısa bir geçiş, altında ve yanlarında
    // yarım simge parçaları görünmesin diye (süs değil, işlevsel örtü).
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0f to colors.yuzey1.copy(alpha = 0f),
                    0.3f to colors.yuzey1.copy(alpha = surfaces.surfaceOpacity),
                ),
            )
            .padding(top = 20.dp),
    ) {
        RubySurface(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
            role = SurfaceRole.CARD,
            shape = RubyTheme.corners.shape(28.dp),
            color = colors.yuzey2,
            borderOverride = if (surfaces.layerOutline) null else BorderStroke(1.dp, colors.kenar.copy(alpha = 0.6f)),
            baseShadowElevation = 6.dp,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
                    .height(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (progress < 0.99f) {
                    if (isFilterActive) {
                        DrawerInlineFilterField(
                            query = filterQuery,
                            focusRequester = focusRequester,
                            onQueryChange = onFilterQueryChange,
                            onClear = onClearFilter,
                            onSubmit = onSubmitFilter,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = (1f - progress).coerceIn(0f, 1f) },
                        )
                    } else {
                        RubySearchPill(
                            placeholder = stringResource(R.string.drawer_search_placeholder),
                            voiceContentDescription = stringResource(R.string.drawer_voice_search),
                            voiceSearchAvailable = voiceSearchAvailable,
                            enabled = !showSettingsBar,
                            onClick = onActivateFilter,
                            onVoiceClick = onVoiceClick,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer { alpha = (1f - progress).coerceIn(0f, 1f) },
                        )
                    }
                }

                if (progress > 0.01f) {
                    DrawerSettingsBarContent(
                        sort = sort,
                        gridColumns = gridColumns,
                        hiddenCount = hiddenCount,
                        enabled = showSettingsBar,
                        onOpenSearch = onActivateFilter,
                        onCycleSort = onCycleSort,
                        onCycleColumns = onCycleColumns,
                        onOpenHidden = onOpenHidden,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { alpha = progress.coerceIn(0f, 1f) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerInlineFilterField(
    query: String,
    focusRequester: FocusRequester,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.yazi)
    Row(
        modifier = modifier
            .clip(RubyTheme.corners.pill)
            .background(colors.yuzey3)
            .padding(start = 16.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = RubyIcons.Search,
            contentDescription = null,
            tint = colors.vurgu,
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
                            text = stringResource(R.string.drawer_search_placeholder),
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
                .clickable(role = Role.Button, onClick = onClear),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RubyIcons.Close,
                contentDescription = stringResource(R.string.drawer_filter_clear),
                tint = colors.yazi2,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun DrawerSettingsBarContent(
    sort: DrawerSort,
    gridColumns: Int,
    hiddenCount: Int,
    enabled: Boolean,
    onOpenSearch: () -> Unit,
    onCycleSort: () -> Unit,
    onCycleColumns: () -> Unit,
    onOpenHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    val sortLabel = stringResource(
        when (sort) {
            DrawerSort.AZ -> R.string.drawer_sort_az
            DrawerSort.FREQUENT -> R.string.drawer_sort_frequent
            DrawerSort.RECENT -> R.string.drawer_sort_recent
        },
    )
    val sortCd = stringResource(R.string.drawer_sort_cd, sortLabel)
    val columnsCd = stringResource(R.string.drawer_columns_cd, gridColumns)
    val hiddenLabel = stringResource(R.string.drawer_hidden_pill, hiddenCount)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 48 dp tonal search circle button. / 48 dp ton arama daire düğmesi.
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(colors.ton)
                .clickable(enabled = enabled, role = Role.Button, onClick = onOpenSearch),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RubyIcons.Search,
                contentDescription = stringResource(R.string.drawer_search_action),
                tint = colors.tonUstu,
                modifier = Modifier.size(22.dp),
            )
        }

        // Sort pill: cycles A–Z -> Frequent -> Recent. / Sıralama hapı: A–Z -> Sık -> Yeni döngüsü.
        Row(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3)
                .clickable(enabled = enabled, role = Role.Button, onClick = onCycleSort)
                .semantics { contentDescription = sortCd }
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = DrawerIcons.Sort,
                contentDescription = null,
                tint = colors.yazi2,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = sortLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        // Grid columns pill: toggles 4 / 5. / Sütun hapı: 4 / 5 arasında değiştirir.
        Row(
            modifier = Modifier
                .widthIn(min = 56.dp)
                .height(44.dp)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3)
                .clickable(enabled = enabled, role = Role.Button, onClick = onCycleColumns)
                .semantics { contentDescription = columnsCd }
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = RubyIcons.GridView,
                contentDescription = null,
                tint = colors.yazi2,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = gridColumns.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = colors.yazi,
                maxLines = 1,
            )
        }

        // Hidden apps pill: "Hidden N" / "Gizli N", opens bottom sheet. / Gizli uygulamalar hapı: alt sayfayı açar.
        Row(
            modifier = Modifier
                .weight(1f)
                .height(44.dp)
                .clip(RubyTheme.corners.pill)
                .background(colors.yuzey3)
                .clickable(enabled = enabled, role = Role.Button, onClick = onOpenHidden)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = RubyIcons.VisibilityOff,
                contentDescription = null,
                tint = colors.yazi2,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = hiddenLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                color = colors.yazi,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private const val CLOSE_FLING_VELOCITY = 650f
private const val CLOSE_THRESHOLD = 0.25f
private const val CONTENT_REVEAL_SHIFT_DP = 24f
private const val SCROLL_MORPH_THRESHOLD_DP = 24
private const val SCROLL_DIRECTION_HYSTERESIS_DP = 8
private const val CELL_HEIGHT_DP = 86
private const val FREQUENT_SLOTS = 4
private const val BUBBLE_SIZE_DP = 72
private const val BUBBLE_FADE_MS = 120
private const val BOTTOM_MORPH_MS = 200

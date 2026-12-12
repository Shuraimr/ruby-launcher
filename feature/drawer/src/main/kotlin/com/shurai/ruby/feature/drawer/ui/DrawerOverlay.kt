// DrawerOverlay: full-screen opaque yuzey1 app drawer driven by AnchoredDraggable above the home screen.
// DrawerOverlay: ana ekranın üstünde AnchoredDraggable ile parmağı takip eden opak yuzey1 tam ekran çekmece.
package com.shurai.ruby.feature.drawer.ui

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shurai.ruby.core.designsystem.component.AppIcon
import com.shurai.ruby.core.designsystem.component.RubyChip
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.feature.drawer.R
import com.shurai.ruby.feature.drawer.vm.DrawerEvent
import com.shurai.ruby.feature.drawer.vm.DrawerLetter
import com.shurai.ruby.feature.drawer.vm.DrawerTab
import com.shurai.ruby.feature.drawer.vm.DrawerViewModel
import com.shurai.ruby.feature.drawer.vm.DrawerMenuAnchor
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
    viewModel: DrawerViewModel = koinViewModel(),
) {
    // A home-screen drag also mounts the layer so it can follow the finger before "open".
    // Ana ekrandan sürükleme de katmanı ağaca ekler; böylece "açık" olmadan parmağı izleyebilir.
    var mounted by remember { mutableStateOf(isOpen) }
    if ((isOpen || controller.isActive) && !mounted) mounted = true
    if (!mounted) return

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val scope = rememberCoroutineScope()
    val gridState = rememberLazyGridState()
    val anchorState = controller.anchorState
    controller.animationsEnabled = motion.animationsEnabled
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }
    var hasReachedOpen by remember { mutableStateOf(false) }
    val currentIsOpen by rememberUpdatedState(isOpen)
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    BackHandler(enabled = isOpen) {
        if (state.appMenu != null) {
            viewModel.onEvent(DrawerEvent.DismissAppMenu)
        } else {
            onDismiss()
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
                    if (shouldClose) onDismiss()
                }
            }
        }

        val visibleLetter by remember(state.itemLetters, activeScrubLetter) {
            derivedStateOf {
                activeScrubLetter ?: state.itemLetters.getOrNull(gridState.firstVisibleItemIndex)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                // Read the offset in the layout phase only: dragging doesn't recompose the grid.
                // Kaydırma yalnız yerleşim aşamasında okunur: sürükleme ızgarayı yeniden oluşturmaz.
                .offset {
                    val o = anchorState.offset.takeUnless { it.isNaN() } ?: heightPx
                    IntOffset(0, o.roundToInt().coerceAtLeast(0))
                }
                // Fade in over the first part of the pull so the drawer doesn't appear as a hard slab.
                // Çekişin ilk kısmında belirerek gelir; çekmece sert bir levha gibi çıkmaz.
                .graphicsLayer {
                    val o = anchorState.offset.takeUnless { it.isNaN() } ?: heightPx
                    alpha = ((1f - o / heightPx) * 2.5f).coerceIn(0f, 1f)
                }
                .background(colors.yuzey1)
                .anchoredDraggable(
                    state = anchorState,
                    orientation = Orientation.Vertical,
                    flingBehavior = AnchoredDraggableDefaults.flingBehavior(state = anchorState),
                )
                .nestedScroll(nestedScrollConnection),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                DrawerHeader(
                    onOpenSettings = {
                        onDismiss()
                        onOpenSettings()
                    },
                )

                if (state.hasWorkProfile) {
                    DrawerProfileTabs(
                        selected = state.selectedTab,
                        onSelect = { tab ->
                            viewModel.onEvent(DrawerEvent.SelectTab(tab))
                            scope.launch { gridState.scrollToItem(0) }
                        },
                    )
                }

                val navBottomDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(state.gridColumns),
                            state = gridState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(
                                start = 12.dp,
                                top = 8.dp,
                                end = 0.dp,
                                bottom = 96.dp + navBottomDp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(
                                items = state.apps,
                                key = { it.key.id },
                                contentType = { "drawer_app" },
                            ) { entry ->
                                DrawerAppCell(
                                    entry = entry,
                                    themedIcons = state.themedIcons,
                                    onClick = { bounds ->
                                        viewModel.onEvent(DrawerEvent.LaunchApp(entry.key, bounds))
                                    },
                                    onLongClick = { anchor ->
                                        viewModel.onEvent(DrawerEvent.OpenAppMenu(entry, anchor))
                                    },
                                )
                            }
                        }

                        if (state.letters.isNotEmpty()) {
                            AlphabetScrubber(
                                letters = state.letters,
                                activeLetter = visibleLetter,
                                onSelectLetter = { letter ->
                                    activeScrubLetter = letter.label
                                    scope.launch { gridState.scrollToItem(letter.firstItemIndex) }
                                },
                                onScrubEnd = { activeScrubLetter = null },
                                modifier = Modifier
                                    .width(44.dp)
                                    .fillMaxHeight()
                                    .padding(bottom = 84.dp + navBottomDp),
                            )
                        }
                    }

                    // Search-only floating panel aligned to the exact same bottom spot as HomeScreen.
                    // Ana ekrandaki panelle aynı alt konumda duran yalnız arama katlı yüzen panel.
                    DrawerSearchPanel(
                        voiceSearchAvailable = state.voiceSearchAvailable,
                        onSearchClick = onOpenSearch,
                        onVoiceClick = { viewModel.onEvent(DrawerEvent.LaunchVoiceSearch) },
                        modifier = Modifier.align(Alignment.BottomCenter),
                    )
                }
            }

            state.appMenu?.let { menu ->
                DrawerAppMenuOverlay(
                    state = menu,
                    themedIcons = state.themedIcons,
                    canAddToHome = state.canAddToHome,
                    onDismiss = { viewModel.onEvent(DrawerEvent.DismissAppMenu) },
                    onShortcutClick = { shortcut -> viewModel.onEvent(DrawerEvent.LaunchShortcut(shortcut)) },
                    onAppInfo = { key -> viewModel.onEvent(DrawerEvent.OpenAppInfo(key)) },
                    onAddToHome = { key -> viewModel.onEvent(DrawerEvent.AddToHome(key)) },
                    onUninstallOrDisable = { key, isSystem ->
                        viewModel.onEvent(DrawerEvent.UninstallOrDisable(key, isSystem))
                    },
                )
            }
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
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(52.dp)
            .padding(start = 20.dp, end = 12.dp),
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
            .padding(horizontal = 20.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RubyChip(
            label = stringResource(R.string.drawer_tab_personal),
            selected = selected == DrawerTab.PERSONAL,
            onClick = { onSelect(DrawerTab.PERSONAL) },
        )
        RubyChip(
            label = stringResource(R.string.drawer_tab_work),
            selected = selected == DrawerTab.WORK,
            onClick = { onSelect(DrawerTab.WORK) },
        )
    }
}

@Composable
private fun DrawerAppCell(
    entry: AppEntry,
    themedIcons: Boolean,
    onClick: (Rect?) -> Unit,
    onLongClick: (DrawerMenuAnchor) -> Unit,
) {
    var anchor by remember { mutableStateOf<DrawerMenuAnchor?>(null) }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(
            key = entry.key,
            label = entry.label,
            themed = themedIcons,
            onClick = {
                val rect = anchor?.let {
                    Rect(it.left.roundToInt(), it.top.roundToInt(), it.right.roundToInt(), it.bottom.roundToInt())
                }
                onClick(rect)
            },
            onLongClick = { anchor?.let(onLongClick) },
            showLabel = true,
            onWallpaper = false,
            modifier = Modifier.onGloballyPositioned { coords ->
                val rect = coords.boundsInRoot()
                anchor = DrawerMenuAnchor(rect.left, rect.top, rect.right, rect.bottom)
            },
        )
    }
}

/**
 * Right-edge alphabet scrubber showing only letters present in the list.
 * systemGestureExclusion prevents Android's edge-back gesture from intercepting scrubbing touches.
 *
 * Yalnızca listede bulunan harfleri gösteren sağ kenar harf kaydırıcı.
 * systemGestureExclusion, Android'in kenar geri hareketinin kaydırma dokunuşlarını yutmasını önler.
 */
@Composable
private fun AlphabetScrubber(
    letters: List<DrawerLetter>,
    activeLetter: String?,
    onSelectLetter: (DrawerLetter) -> Unit,
    onScrubEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    var columnHeightPx by remember { mutableStateOf(0) }

    BoxWithConstraints(
        modifier = modifier
            .systemGestureExclusion(),
        contentAlignment = Alignment.Center,
    ) {
        val rowHeight = if (letters.isNotEmpty()) {
            minOf(26.dp, maxHeight / letters.size)
        } else {
            26.dp
        }
        Column(
            modifier = Modifier
                .width(44.dp)
                .onSizeChanged { columnHeightPx = it.height }
                .pointerInput(letters, columnHeightPx) {
                    if (letters.isEmpty() || columnHeightPx <= 0) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastIndex = -1
                        fun dispatchForY(y: Float) {
                            val idx = ((y / columnHeightPx.toFloat()) * letters.size)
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            letters.forEach { letter ->
                val isActive = letter.label == activeLetter
                Box(
                    modifier = Modifier
                        .height(rowHeight)
                        .width(28.dp)
                        .clip(CircleShape)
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

@Composable
private fun DrawerSearchPanel(
    voiceSearchAvailable: Boolean,
    onSearchClick: () -> Unit,
    onVoiceClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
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
                    .clickable(role = Role.Button, onClick = onSearchClick)
                    .padding(start = 16.dp, end = if (voiceSearchAvailable) 4.dp else 16.dp),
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
                    text = stringResource(R.string.drawer_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.yazi2,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (voiceSearchAvailable) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = onVoiceClick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = DrawerIcons.Mic,
                            contentDescription = stringResource(R.string.drawer_voice_search),
                            tint = colors.yazi2,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

private const val CLOSE_FLING_VELOCITY = 650f
private const val CLOSE_THRESHOLD = 0.25f

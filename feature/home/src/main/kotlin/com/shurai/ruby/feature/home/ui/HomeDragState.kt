// Stateless drag-and-drop UI snapshot (HomeDragUiState) and shared HomeDragController.
// Why controller in feature:home: RubyRoot holds one instance so DrawerOverlay can seamlessly hand off
// an external drag into HomeScreen without feature modules importing each other.
//
// Durumsuz sürükle-bırak arayüz anlık görüntüsü (HomeDragUiState) ve ortak HomeDragController.
// Neden denetleyici feature:home'da: RubyRoot tek örnek tutar; DrawerOverlay dış sürüklemeyi
// özellik modülleri birbirini görmeden HomeScreen'e kesintisiz devreder.
package com.shurai.ruby.feature.home.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.GridOccupant
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.HomeGrid
import com.shurai.ruby.core.model.HomeGridReflow
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.model.WidgetResizeMath
import com.shurai.ruby.feature.home.vm.HomeGridSlot
import com.shurai.ruby.feature.home.vm.HomeUiState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.math.roundToInt

/** What is being dragged on the home screen. / Ana ekranda sürüklenen öğe. */
@Immutable
sealed interface DraggedItem {
    val placedItemId: Long?
    val spanX: Int
    val spanY: Int

    @Immutable
    data class App(
        override val placedItemId: Long?,
        val entry: AppEntry,
        val isSystemApp: Boolean = false,
        val fromFolderId: Long? = null,
    ) : DraggedItem {
        override val spanX: Int get() = 1
        override val spanY: Int get() = 1
    }

    @Immutable
    data class Folder(
        override val placedItemId: Long,
        val name: String,
        val apps: List<AppEntry>,
        override val spanX: Int,
        override val spanY: Int,
    ) : DraggedItem

    @Immutable
    data class Widget(
        override val placedItemId: Long,
        val kind: WidgetKind,
        override val spanX: Int,
        override val spanY: Int,
    ) : DraggedItem
}

enum class DragTopTarget {
    REMOVE,
    UNINSTALL,
}

enum class FolderDropKind {
    CREATE,
    ADD_TO_EXISTING,
}

@Immutable
data class FolderDropHint(
    val targetItemId: Long,
    val targetCell: HomeCell,
    val kind: FolderDropKind,
)

/**
 * Live corner-handle widget resize state: tracks finger-following frame dimensions, snapped grid
 * span, last valid span fallback, and reflow offsets for displaced neighbors.
 *
 * Köşe tutamacıyla canlı widget boyutlandırma durumu: parmağı izleyen çerçeve boyutunu, yuvarlanan
 * ızgara hücresini, son geçerli boyut yedeğini ve kayan komşuların konumlarını tutar.
 */
@Immutable
data class WidgetResizeUiState(
    val placedItemId: Long,
    val kind: WidgetKind,
    val cell: HomeCell,
    val spanX: Int,
    val previewSpanY: Int,
    val fits: Boolean,
    val previewSpanX: Int = spanX,
    val liveWidthPx: Float? = null,
    val liveHeightPx: Float? = null,
    val lastValidSpanX: Int = spanX,
    val lastValidSpanY: Int = previewSpanY,
    val reflowMoves: Map<Long, HomeCell> = emptyMap(),
)

/**
 * Pure stateless drag UI state rendered by [HomeContent] (and directly constructible in screenshot tests).
 * [HomeContent] tarafından çizilen saf durumsuz sürükleme durumu (ekran görüntüsü testlerinde doğrudan kurulur).
 */
@Immutable
data class HomeDragUiState(
    val item: DraggedItem,
    val originCell: HomeCell?,
    val pointerPosition: Offset,
    val targetCell: HomeCell?,
    val isTargetValid: Boolean = true,
    val folderHint: FolderDropHint? = null,
    /** Reflow preview destination cell for each displaced neighbor item. / Yer değiştiren her komşunun önizleme hücresi. */
    val reflowOffsets: Map<Long, HomeCell> = emptyMap(),
    val activeTopTarget: DragTopTarget? = null,
    val widgetResize: WidgetResizeUiState? = null,
)

/** Atomic action produced when a drag or resize gesture finishes cleanly. / Sürükleme veya boyutlandırma bitince üretilen atomik eylem. */
sealed interface DragCommitAction {
    data class MoveWithReflow(
        val placedItemId: Long,
        val targetCell: HomeCell,
        val reflowMoves: Map<Long, HomeCell>,
    ) : DragCommitAction

    data class AddExternalApp(
        val key: AppKey,
        val targetCell: HomeCell,
        val reflowMoves: Map<Long, HomeCell>,
    ) : DragCommitAction

    data class CreateFolder(
        val targetItemId: Long,
        val draggedItemId: Long?,
        val draggedApp: AppKey,
        val fromFolderId: Long?,
    ) : DragCommitAction

    data class AddToFolder(
        val folderTileId: Long,
        val draggedItemId: Long?,
        val draggedApp: AppKey,
        val fromFolderId: Long?,
    ) : DragCommitAction

    data class RemoveAppFromFolder(
        val folderTileId: Long,
        val appKey: AppKey,
        val targetCell: HomeCell?,
        val reflowMoves: Map<Long, HomeCell>,
    ) : DragCommitAction

    data class RemoveItem(val placedItemId: Long) : DragCommitAction

    data class UninstallOrDisable(val key: AppKey, val isSystemApp: Boolean) : DragCommitAction

    data class ResizeWidget(
        val placedItemId: Long,
        val targetKind: WidgetKind,
        val spanX: Int,
        val spanY: Int,
        val allowRelocateOrigin: Boolean = false,
    ) : DragCommitAction
}

private data class ArmedDragCandidate(
    val item: DraggedItem,
    val originCell: HomeCell?,
    val anchorPointer: Offset,
    val onPromote: () -> Unit,
)

/**
 * Shared stateful controller coordinating home-screen drag-and-drop, reflow dwell (250 ms),
 * folder creation dwell (300 ms), edge page flips (600 ms), widget bottom-handle resizing,
 * and external drags handed off from [DrawerOverlay].
 *
 * Ana ekran sürükle-bırak, yer değiştirme beklemesi (250 ms), klasör oluşturma beklemesi (300 ms),
 * kenarda sayfa çevirme (600 ms), widget alt tutamaç boyutlandırma ve çekmeceden devralınan dış
 * sürüklemeleri yöneten ortak denetleyici.
 */
@Stable
class HomeDragController internal constructor(
    private val scope: CoroutineScope,
) {
    var uiState by mutableStateOf<HomeDragUiState?>(null)
        private set

    val isDragging: Boolean
        get() = uiState != null && uiState?.widgetResize == null

    val isResizing: Boolean
        get() = uiState?.widgetResize != null

    private var armedCandidate: ArmedDragCandidate? = null
    val hasArmedCandidate: Boolean get() = armedCandidate != null

    // Live geometry & layout snapshot bound by HomeContent on each layout pass.
    // HomeContent tarafından her yerleşim geçişinde güncellenen canlı geometri ve durum.
    internal var gridBounds: Rect = Rect.Zero
    internal var cellWidthPx: Float = 0f
    internal var cellHeightPx: Float = 0f
    internal var colGapPx: Float = 0f
    internal var rowGapPx: Float = 0f
    internal var dockBounds: Rect = Rect.Zero
    internal var removePillBounds: Rect = Rect.Zero
    internal var uninstallPillBounds: Rect = Rect.Zero
    internal var screenWidthPx: Float = 0f
    internal var edgeZonePx: Float = 0f
    internal var currentPage: Int = 0
    internal var homeState: HomeUiState = HomeUiState()

    internal var onCommit: (DragCommitAction) -> Unit = {}
    internal var onRequestPageChange: (Int) -> Unit = {}
    internal var onHapticTick: () -> Unit = {}
    internal var onHapticConfirm: () -> Unit = {}
    internal var onDismissMenusForDrag: () -> Unit = {}
    internal var onResolveSystemApp: (AppKey, (Boolean) -> Unit) -> Unit = { _, _ -> }

    private var dwellJob: Job? = null
    private var edgeJob: Job? = null
    private var lastHoverCell: HomeCell? = null
    private var lastHoverInInner60: Boolean = false
    private var activeEdgeDirection: Int = 0
    private var resizeStartPointer: Offset = Offset.Zero
    private var resizeStartWidthPx: Float = 0f
    private var resizeStartHeightPx: Float = 0f

    /**
     * Arms a long-pressed item so moving 8 dp without lifting seamlessly closes the menu and begins dragging.
     * Uzun basılan öğeyi hazırlar; parmak kalkmadan 8 dp kayınca menü kapanır ve sürükleme başlar.
     */
    internal fun armCandidate(
        item: DraggedItem,
        originCell: HomeCell?,
        anchorPointer: Offset,
        onPromote: () -> Unit,
    ) {
        if (homeState.layoutLocked) return
        armedCandidate = ArmedDragCandidate(item, originCell, anchorPointer, onPromote)
    }

    internal fun clearArmedCandidate() {
        armedCandidate = null
    }

    /**
     * Checks if the finger moved past [thresholdPx] (8 dp) since long-press; if so, promotes to active drag.
     * Uzun basmadan sonra parmak [thresholdPx] (8 dp) kaydıysa etkin sürüklemeye geçirir.
     */
    internal fun promoteIfMovedPast(currentPointer: Offset, thresholdPx: Float): Boolean {
        val candidate = armedCandidate ?: return false
        if ((currentPointer - candidate.anchorPointer).getDistance() < thresholdPx) return false
        armedCandidate = null
        candidate.onPromote()
        startDrag(candidate.item, candidate.originCell, currentPointer)
        return true
    }

    /**
     * Starts an external drag from the app drawer into the home screen.
     * Uygulama çekmecesinden ana ekrana dış sürükleme başlatır.
     */
    fun startExternalDrag(entry: AppEntry, pointerPosition: Offset) {
        if (homeState.layoutLocked) return
        onDismissMenusForDrag()
        startDrag(
            item = DraggedItem.App(placedItemId = null, entry = entry),
            originCell = null,
            pointerPosition = pointerPosition,
        )
    }

    internal fun startDrag(
        item: DraggedItem,
        originCell: HomeCell?,
        pointerPosition: Offset,
    ) {
        if (homeState.layoutLocked) return
        cancelTimers()
        lastHoverCell = null
        lastHoverInInner60 = false
        activeEdgeDirection = 0
        uiState = HomeDragUiState(
            item = item,
            originCell = originCell,
            pointerPosition = pointerPosition,
            targetCell = originCell,
            isTargetValid = true,
        )
        onHapticTick()
        if (item is DraggedItem.App) {
            onResolveSystemApp(item.entry.key) { isSystem ->
                val cur = uiState ?: return@onResolveSystemApp
                val curApp = cur.item as? DraggedItem.App ?: return@onResolveSystemApp
                if (curApp.entry.key == item.entry.key && curApp.isSystemApp != isSystem) {
                    uiState = cur.copy(item = curApp.copy(isSystemApp = isSystem))
                }
            }
        }
        updatePointer(pointerPosition)
    }

    fun updatePointer(pointerPosition: Offset) {
        val current = uiState ?: return
        if (current.widgetResize != null) {
            updateWidgetResize(pointerPosition)
            return
        }

        // 1. Check top action pills ("Remove" / "Uninstall or Disable").
        // 1. Üst eylem haplarını denetle ("Ekrandan al" / "Kaldır veya Devre dışı").
        val topTarget = when {
            !removePillBounds.isEmpty && removePillBounds.contains(pointerPosition) -> DragTopTarget.REMOVE
            current.item is DraggedItem.App &&
                !uninstallPillBounds.isEmpty &&
                uninstallPillBounds.contains(pointerPosition) -> DragTopTarget.UNINSTALL
            else -> null
        }
        if (topTarget != null) {
            cancelTimers()
            lastHoverCell = null
            lastHoverInInner60 = false
            activeEdgeDirection = 0
            if (topTarget != current.activeTopTarget) {
                onHapticTick()
            }
            uiState = current.copy(
                pointerPosition = pointerPosition,
                activeTopTarget = topTarget,
                targetCell = null,
                folderHint = null,
                reflowOffsets = emptyMap(),
                isTargetValid = true,
            )
            return
        }

        // 2. Check left/right 24 dp edge zone for 600 ms page flip (including temporary trailing empty page).
        // 2. 600 ms sayfa çevirme için sağ/sol 24 dp kenar bölgesini denetle (sondaki geçici boş sayfa dahil).
        val maxPage = homeState.pages.size // Trailing empty page index / Sondaki geçici boş sayfa
        val edgeDir = when {
            edgeZonePx > 0f && pointerPosition.x <= edgeZonePx && currentPage > 0 -> -1
            edgeZonePx > 0f && screenWidthPx > 0f &&
                pointerPosition.x >= screenWidthPx - edgeZonePx &&
                currentPage < maxPage -> 1
            else -> 0
        }
        if (edgeDir != activeEdgeDirection) {
            edgeJob?.cancel()
            activeEdgeDirection = edgeDir
            if (edgeDir != 0) {
                edgeJob = scope.launch {
                    delay(EDGE_FLIP_DELAY_MS)
                    val targetPage = (currentPage + edgeDir).coerceIn(0, maxPage)
                    if (targetPage != currentPage) {
                        onHapticTick()
                        onRequestPageChange(targetPage)
                        activeEdgeDirection = 0
                    }
                }
            }
        }

        // 3. Map pointer to dock or grid cell.
        // 3. Parmak konumunu dock ya da ızgara hücresine eşle.
        val hit = computeTargetCell(pointerPosition, current.item)
        if (hit == null) {
            dwellJob?.cancel()
            lastHoverCell = null
            lastHoverInInner60 = false
            uiState = current.copy(
                pointerPosition = pointerPosition,
                activeTopTarget = null,
                targetCell = null,
                isTargetValid = false,
                folderHint = null,
                reflowOffsets = emptyMap(),
            )
            return
        }

        val targetCell = hit.cell
        val hoverChanged = targetCell != lastHoverCell || hit.inInner60 != lastHoverInInner60
        if (targetCell != lastHoverCell) {
            onHapticTick()
        }

        if (!hit.inBounds) {
            dwellJob?.cancel()
            lastHoverCell = targetCell
            lastHoverInInner60 = false
            uiState = current.copy(
                pointerPosition = pointerPosition,
                activeTopTarget = null,
                targetCell = targetCell,
                isTargetValid = false,
                folderHint = null,
                reflowOffsets = emptyMap(),
            )
            return
        }

        val item = current.item
        val occupants = buildOccupants(homeState)
        val folderCandidate = if (item is DraggedItem.App && !targetCell.isDock) {
            findFolderCandidate(homeState, targetCell, item.placedItemId, hit.inInner60)
        } else {
            null
        }

        if (folderCandidate != null) {
            if (hoverChanged) {
                dwellJob?.cancel()
                lastHoverCell = targetCell
                lastHoverInInner60 = hit.inInner60
                val hint = folderCandidate
                uiState = current.copy(
                    pointerPosition = pointerPosition,
                    activeTopTarget = null,
                    targetCell = hint.targetCell,
                    isTargetValid = true,
                    folderHint = current.folderHint?.takeIf { it.targetItemId == hint.targetItemId },
                    reflowOffsets = emptyMap(),
                )
                dwellJob = scope.launch {
                    delay(FOLDER_DWELL_MS)
                    val latest = uiState ?: return@launch
                    onHapticTick()
                    uiState = latest.copy(
                        folderHint = hint,
                        reflowOffsets = emptyMap(),
                        isTargetValid = true,
                    )
                }
            } else {
                uiState = current.copy(
                    pointerPosition = pointerPosition,
                    activeTopTarget = null,
                )
            }
            return
        }

        // Regular move / reflow evaluation.
        // Normal taşıma / yer değiştirme değerlendirmesi.
        val reflow = HomeGridReflow.compute(
            occupants = occupants,
            columns = homeState.gridColumns,
            rows = homeState.gridRows,
            draggedId = item.placedItemId,
            originCell = current.originCell,
            draggedSpanX = item.spanX,
            draggedSpanY = item.spanY,
            targetCell = targetCell,
            allowDock = item is DraggedItem.App,
        )

        if (hoverChanged) {
            dwellJob?.cancel()
            lastHoverCell = targetCell
            lastHoverInInner60 = hit.inInner60
            if (!reflow.fits) {
                uiState = current.copy(
                    pointerPosition = pointerPosition,
                    activeTopTarget = null,
                    targetCell = targetCell,
                    isTargetValid = false,
                    folderHint = null,
                    reflowOffsets = emptyMap(),
                )
            } else if (reflow.moves.isEmpty()) {
                uiState = current.copy(
                    pointerPosition = pointerPosition,
                    activeTopTarget = null,
                    targetCell = targetCell,
                    isTargetValid = true,
                    folderHint = null,
                    reflowOffsets = emptyMap(),
                )
            } else {
                uiState = current.copy(
                    pointerPosition = pointerPosition,
                    activeTopTarget = null,
                    targetCell = targetCell,
                    isTargetValid = true,
                    folderHint = null,
                )
                val plannedMoves = reflow.moves
                dwellJob = scope.launch {
                    delay(REFLOW_DWELL_MS)
                    val latest = uiState ?: return@launch
                    if (latest.targetCell == targetCell && latest.folderHint == null) {
                        onHapticTick()
                        uiState = latest.copy(reflowOffsets = plannedMoves)
                    }
                }
            }
        } else {
            uiState = current.copy(
                pointerPosition = pointerPosition,
                activeTopTarget = null,
                isTargetValid = reflow.fits,
            )
        }
    }

    fun endDrag() {
        val current = uiState ?: return
        if (current.widgetResize != null) {
            endWidgetResize()
            return
        }
        cancelTimers()
        val item = current.item

        val action: DragCommitAction? = when {
            current.activeTopTarget == DragTopTarget.REMOVE -> when {
                item.placedItemId != null -> DragCommitAction.RemoveItem(item.placedItemId!!)
                item is DraggedItem.App && item.fromFolderId != null ->
                    DragCommitAction.RemoveAppFromFolder(item.fromFolderId, item.entry.key, null, emptyMap())
                else -> null
            }

            current.activeTopTarget == DragTopTarget.UNINSTALL && item is DraggedItem.App ->
                DragCommitAction.UninstallOrDisable(item.entry.key, item.isSystemApp)

            current.folderHint != null && item is DraggedItem.App -> when (current.folderHint.kind) {
                FolderDropKind.CREATE -> DragCommitAction.CreateFolder(
                    targetItemId = current.folderHint.targetItemId,
                    draggedItemId = item.placedItemId,
                    draggedApp = item.entry.key,
                    fromFolderId = item.fromFolderId,
                )

                FolderDropKind.ADD_TO_EXISTING -> DragCommitAction.AddToFolder(
                    folderTileId = current.folderHint.targetItemId,
                    draggedItemId = item.placedItemId,
                    draggedApp = item.entry.key,
                    fromFolderId = item.fromFolderId,
                )
            }

            current.targetCell != null && current.isTargetValid -> {
                val target = current.targetCell
                val reflow = HomeGridReflow.compute(
                    occupants = buildOccupants(homeState),
                    columns = homeState.gridColumns,
                    rows = homeState.gridRows,
                    draggedId = item.placedItemId,
                    originCell = current.originCell,
                    draggedSpanX = item.spanX,
                    draggedSpanY = item.spanY,
                    targetCell = target,
                    allowDock = item is DraggedItem.App,
                )
                if (!reflow.fits) {
                    null
                } else if (item is DraggedItem.App && item.fromFolderId != null) {
                    DragCommitAction.RemoveAppFromFolder(
                        folderTileId = item.fromFolderId,
                        appKey = item.entry.key,
                        targetCell = target,
                        reflowMoves = reflow.moves,
                    )
                } else if (item.placedItemId != null) {
                    if (target == current.originCell && reflow.moves.isEmpty()) {
                        null
                    } else {
                        DragCommitAction.MoveWithReflow(item.placedItemId!!, target, reflow.moves)
                    }
                } else if (item is DraggedItem.App) {
                    DragCommitAction.AddExternalApp(item.entry.key, target, reflow.moves)
                } else {
                    null
                }
            }

            else -> null
        }

        uiState = null
        lastHoverCell = null
        activeEdgeDirection = 0
        onHapticConfirm()
        if (action != null) {
            onCommit(action)
        }
    }

    fun cancelDrag() {
        cancelTimers()
        armedCandidate = null
        uiState = null
        lastHoverCell = null
        activeEdgeDirection = 0
    }

    internal fun startWidgetResize(slot: HomeGridSlot.Widget, page: Int, startPointer: Offset) {
        if (homeState.layoutLocked) return
        if (!slot.kind.spanBounds().isResizable) return
        cancelTimers()
        val cellW = effectiveCellWidthPx()
        val cellH = effectiveCellHeightPx()
        resizeStartPointer = startPointer
        resizeStartWidthPx = cellW * slot.spanX + colGapPx * (slot.spanX - 1)
        resizeStartHeightPx = cellH * slot.spanY + rowGapPx * (slot.spanY - 1)
        val cell = HomeCell(page, slot.x, slot.y)
        uiState = HomeDragUiState(
            item = DraggedItem.Widget(slot.placedItemId, slot.kind, slot.spanX, slot.spanY),
            originCell = cell,
            pointerPosition = startPointer,
            targetCell = cell,
            isTargetValid = true,
            widgetResize = WidgetResizeUiState(
                placedItemId = slot.placedItemId,
                kind = slot.kind,
                cell = cell,
                spanX = slot.spanX,
                previewSpanY = slot.spanY,
                fits = true,
                previewSpanX = slot.spanX,
                liveWidthPx = resizeStartWidthPx,
                liveHeightPx = resizeStartHeightPx,
                lastValidSpanX = slot.spanX,
                lastValidSpanY = slot.spanY,
            ),
        )
        onHapticTick()
    }

    internal fun updateWidgetResize(pointerPosition: Offset) {
        val current = uiState ?: return
        val resize = current.widgetResize ?: return
        val bounds = resize.kind.spanBounds()
        if (!bounds.isResizable) return

        val cellW = effectiveCellWidthPx()
        val cellH = effectiveCellHeightPx()
        val availX = (homeState.gridColumns - resize.cell.x).coerceAtLeast(1)
        val availY = (homeState.gridRows - resize.cell.y).coerceAtLeast(1)
        val minSpanX = bounds.minX.coerceAtMost(availX)
        val maxSpanX = bounds.maxX.coerceAtMost(availX).coerceAtLeast(minSpanX)
        val minSpanY = bounds.minY.coerceAtMost(availY)
        val maxSpanY = bounds.maxY.coerceAtMost(availY).coerceAtLeast(minSpanY)

        val minWidthPx = cellW * minSpanX + colGapPx * (minSpanX - 1)
        val maxWidthPx = cellW * maxSpanX + colGapPx * (maxSpanX - 1)
        val minHeightPx = cellH * minSpanY + rowGapPx * (minSpanY - 1)
        val maxHeightPx = cellH * maxSpanY + rowGapPx * (maxSpanY - 1)

        val rawW = (resizeStartWidthPx + (pointerPosition.x - resizeStartPointer.x))
            .coerceIn(minWidthPx, maxWidthPx)
        val rawH = (resizeStartHeightPx + (pointerPosition.y - resizeStartPointer.y))
            .coerceIn(minHeightPx, maxHeightPx)

        val (snappedX, snappedY) = WidgetResizeMath.snapSpanFromPixels(
            kind = resize.kind,
            widthPx = rawW,
            heightPx = rawH,
            cellWidthPx = cellW,
            cellHeightPx = cellH,
            colGapPx = colGapPx,
            rowGapPx = rowGapPx,
            gridColumns = homeState.gridColumns,
            gridRows = homeState.gridRows,
            originX = resize.cell.x,
            originY = resize.cell.y,
        )

        if (snappedX != resize.previewSpanX || snappedY != resize.previewSpanY) {
            onHapticTick()
        }

        val plan = WidgetResizeMath.computeResizePlan(
            occupants = buildOccupants(homeState),
            columns = homeState.gridColumns,
            rows = homeState.gridRows,
            widgetId = resize.placedItemId,
            originCell = resize.cell,
            targetSpanX = snappedX,
            targetSpanY = snappedY,
            allowRelocateOrigin = false,
        )
        val nextValidX = if (plan.fits) snappedX else resize.lastValidSpanX
        val nextValidY = if (plan.fits) snappedY else resize.lastValidSpanY

        uiState = current.copy(
            pointerPosition = pointerPosition,
            isTargetValid = plan.fits,
            reflowOffsets = if (plan.fits) plan.reflowMoves else emptyMap(),
            widgetResize = resize.copy(
                previewSpanX = snappedX,
                previewSpanY = snappedY,
                fits = plan.fits,
                liveWidthPx = rawW,
                liveHeightPx = rawH,
                lastValidSpanX = nextValidX,
                lastValidSpanY = nextValidY,
                reflowMoves = if (plan.fits) plan.reflowMoves else emptyMap(),
            ),
        )
    }

    internal fun endWidgetResize() {
        val current = uiState ?: return
        val resize = current.widgetResize ?: return
        uiState = null
        onHapticConfirm()
        val finalSpanX = if (resize.fits) resize.previewSpanX else resize.lastValidSpanX
        val finalSpanY = if (resize.fits) resize.previewSpanY else resize.lastValidSpanY
        val targetKind = resize.kind.targetKindForSpan(finalSpanX, finalSpanY)
        onCommit(
            DragCommitAction.ResizeWidget(
                placedItemId = resize.placedItemId,
                targetKind = targetKind,
                spanX = finalSpanX,
                spanY = finalSpanY,
                allowRelocateOrigin = false,
            ),
        )
    }

    private fun effectiveCellWidthPx(): Float {
        if (cellWidthPx > 1f) return cellWidthPx
        val cols = homeState.gridColumns.coerceAtLeast(1)
        return ((gridBounds.width - colGapPx * (cols - 1)) / cols).coerceAtLeast(1f)
    }

    private fun effectiveCellHeightPx(): Float {
        if (cellHeightPx > 1f) return cellHeightPx
        val rows = homeState.gridRows.coerceAtLeast(1)
        return ((gridBounds.height - rowGapPx * (rows - 1)) / rows).coerceAtLeast(1f)
    }

    private fun cancelTimers() {
        dwellJob?.cancel()
        dwellJob = null
        edgeJob?.cancel()
        edgeJob = null
    }

    private data class CellHit(
        val cell: HomeCell,
        val inBounds: Boolean,
        val inInner60: Boolean,
    )

    private fun computeTargetCell(pointer: Offset, item: DraggedItem): CellHit? {
        // Check dock area first for 1×1 apps. / 1×1 uygulamalar için önce dock alanını denetle.
        if (!dockBounds.isEmpty && pointer.y >= dockBounds.top && pointer.y <= dockBounds.bottom) {
            val relX = ((pointer.x - dockBounds.left) / dockBounds.width.coerceAtLeast(1f)).coerceIn(0f, 0.999f)
            val dockX = (relX * HomeGrid.DOCK_SIZE).toInt().coerceIn(0, HomeGrid.DOCK_SIZE - 1)
            val valid = item is DraggedItem.App
            return CellHit(
                cell = HomeCell(HomeCell.DOCK_PAGE, dockX, 0),
                inBounds = valid,
                inInner60 = false,
            )
        }

        if (gridBounds.isEmpty) return null
        val columns = homeState.gridColumns.coerceAtLeast(1)
        val rows = homeState.gridRows.coerceAtLeast(1)
        val cellW = gridBounds.width / columns
        val cellH = gridBounds.height / rows
        if (cellW <= 1f || cellH <= 1f) return null

        val localX = pointer.x - gridBounds.left
        val localY = pointer.y - gridBounds.top
        if (item.spanX == 1 && item.spanY == 1) {
            val rawX = floor(localX / cellW).toInt()
            val rawY = floor(localY / cellH).toInt()
            val inBounds = rawX in 0 until columns && rawY in 0 until rows
            val clampedX = rawX.coerceIn(0, columns - 1)
            val clampedY = rawY.coerceIn(0, rows - 1)
            val fx = if (inBounds) (localX - rawX * cellW) / cellW else 0f
            val fy = if (inBounds) (localY - rawY * cellH) / cellH else 0f
            val inner60 = inBounds && fx in 0.2f..0.8f && fy in 0.2f..0.8f
            return CellHit(
                cell = HomeCell(currentPage, clampedX, clampedY),
                inBounds = inBounds,
                inInner60 = inner60,
            )
        }

        // Multi-cell item (widget or 2×2 folder): center footprint around pointer.
        // Çok hücreli öğe (widget ya da 2×2 klasör): kaplama alanını parmağa ortala.
        val rawX = floor(localX / cellW - (item.spanX - 1) * 0.5f).toInt()
        val rawY = floor(localY / cellH - (item.spanY - 1) * 0.5f).toInt()
        val inBounds = rawX >= 0 && rawY >= 0 && rawX + item.spanX <= columns && rawY + item.spanY <= rows
        val clampedX = rawX.coerceIn(0, (columns - item.spanX).coerceAtLeast(0))
        val clampedY = rawY.coerceIn(0, (rows - item.spanY).coerceAtLeast(0))
        return CellHit(
            cell = HomeCell(currentPage, clampedX, clampedY),
            inBounds = inBounds,
            inInner60 = false,
        )
    }

    private fun findFolderCandidate(
        state: HomeUiState,
        cell: HomeCell,
        draggedId: Long?,
        inInner60: Boolean,
    ): FolderDropHint? {
        val pageSlots = state.pages.getOrNull(cell.page).orEmpty()
        for (slot in pageSlots) {
            if (slot.placedItemId == draggedId) continue
            val covers = cell.x in slot.x until (slot.x + slot.spanX) &&
                cell.y in slot.y until (slot.y + slot.spanY)
            if (!covers) continue
            return when (slot) {
                is HomeGridSlot.App -> if (inInner60) {
                    FolderDropHint(slot.placedItemId, HomeCell(cell.page, slot.x, slot.y), FolderDropKind.CREATE)
                } else {
                    null
                }

                is HomeGridSlot.Folder -> {
                    val allowAdd = slot.spanX > 1 || slot.spanY > 1 || inInner60
                    if (allowAdd) {
                        FolderDropHint(
                            slot.placedItemId,
                            HomeCell(cell.page, slot.x, slot.y),
                            FolderDropKind.ADD_TO_EXISTING,
                        )
                    } else {
                        null
                    }
                }

                is HomeGridSlot.Widget -> null
            }
        }
        return null
    }

    private fun buildOccupants(state: HomeUiState): List<GridOccupant> {
        val list = ArrayList<GridOccupant>()
        for (dock in state.dockItems) {
            list += GridOccupant(
                id = dock.placedItemId,
                cell = HomeCell(HomeCell.DOCK_PAGE, dock.x, 0),
                spanX = 1,
                spanY = 1,
                isFixedObstacle = false,
            )
        }
        state.pages.forEachIndexed { pageIndex, slots ->
            for (slot in slots) {
                val fixed = slot is HomeGridSlot.Widget || slot.spanX > 1 || slot.spanY > 1
                list += GridOccupant(
                    id = slot.placedItemId,
                    cell = HomeCell(pageIndex, slot.x, slot.y),
                    spanX = slot.spanX,
                    spanY = slot.spanY,
                    isFixedObstacle = fixed,
                )
            }
        }
        return list
    }

    private companion object {
        const val REFLOW_DWELL_MS = 250L
        const val FOLDER_DWELL_MS = 300L
        const val EDGE_FLIP_DELAY_MS = 600L
    }
}

@Composable
fun rememberHomeDragController(): HomeDragController {
    val scope = rememberCoroutineScope()
    return remember(scope) { HomeDragController(scope) }
}

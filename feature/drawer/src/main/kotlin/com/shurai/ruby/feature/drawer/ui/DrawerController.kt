// DrawerController: lets the home screen drag the drawer with the finger before it is "open".
// DrawerController: ana ekranın çekmeceyi "açık" olmadan önce parmakla sürüklemesini sağlar.
package com.shurai.ruby.feature.drawer.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.snapTo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

internal enum class DrawerAnchor { Open, Closed }

/**
 * Shared drag state between HomeScreen (where the swipe starts) and DrawerOverlay (what moves).
 * Feature modules can't see each other, so `app` holds one controller and passes the home
 * screen's drag deltas into it. The drawer follows the finger; on release it opens past a
 * distance threshold or on an upward fling, otherwise it slides back — like stock launchers.
 *
 * HomeScreen (kaydırmanın başladığı yer) ile DrawerOverlay (hareket eden katman) arasındaki ortak
 * sürükleme durumu. Özellik modülleri birbirini görmediği için `app` tek bir denetleyici tutar ve
 * ana ekranın sürükleme farklarını ona iletir. Çekmece parmağı izler; bırakınca belirli bir
 * mesafeyi geçtiyse ya da yukarı fırlatıldıysa açılır, yoksa geri kayar (hazır launcher'lar gibi).
 */
@OptIn(ExperimentalFoundationApi::class)
@Stable
class DrawerController internal constructor() {
    internal val anchorState = AnchoredDraggableState(initialValue = DrawerAnchor.Closed)

    /** True while a home-screen drag or its settle animation drives the drawer. */
    /** Ana ekran sürüklemesi ya da onun yerleşme animasyonu çekmeceyi sürerken true. */
    var isActive by mutableStateOf(false)
        internal set

    // Deltas that arrive before the overlay has measured itself and set anchors (first frame).
    // Katman kendini ölçüp çapaları kurmadan önce (ilk kare) gelen farklar burada birikir.
    internal var pendingDelta by mutableFloatStateOf(0f)

    internal var animationsEnabled = true

    /** Starts a drag; mounts the overlay below the screen edge. */
    /** Sürüklemeyi başlatır; katmanı ekranın alt kenarının altında hazırlar. */
    fun startDrag() {
        isActive = true
    }

    /** Moves the drawer by [deltaY] px (negative = up). */
    /** Çekmeceyi [deltaY] piksel kaydırır (negatif = yukarı). */
    fun drag(deltaY: Float) {
        if (!isActive) return
        if (anchorState.anchors.size == 0) {
            pendingDelta += deltaY
        } else {
            anchorState.dispatchRawDelta(deltaY)
        }
    }

    /**
     * Finishes the drag with the finger's vertical velocity (px/s). Returns true when the drawer
     * settled open, so the caller can mark it open.
     *
     * Sürüklemeyi parmağın dikey hızıyla (px/sn) bitirir. Çekmece açık yerleştiyse true döner;
     * çağıran onu açık olarak işaretler.
     */
    suspend fun release(velocityY: Float): Boolean {
        if (!isActive) return false
        val height = anchorState.anchors.positionOf(DrawerAnchor.Closed)
        val offset = anchorState.offset
        val open = when {
            height.isNaN() || offset.isNaN() -> false
            velocityY < -OPEN_FLING_VELOCITY -> true
            velocityY > OPEN_FLING_VELOCITY -> false
            else -> offset < height * (1f - OPEN_THRESHOLD)
        }
        val target = if (open) DrawerAnchor.Open else DrawerAnchor.Closed
        try {
            if (anchorState.anchors.size > 0) {
                if (animationsEnabled) anchorState.animateTo(target) else anchorState.snapTo(target)
            }
        } finally {
            pendingDelta = 0f
            isActive = false
        }
        return open
    }

    private companion object {
        // Share of the screen height the finger must pull up before release opens the drawer.
        // Bırakınca çekmecenin açılması için parmağın yukarı çekmesi gereken ekran yüksekliği oranı.
        const val OPEN_THRESHOLD = 0.3f

        // A quick flick opens or closes regardless of distance (px/s).
        // Hızlı bir fiske mesafeden bağımsız açar ya da kapatır (px/sn).
        const val OPEN_FLING_VELOCITY = 1200f
    }
}

@Composable
fun rememberDrawerController(): DrawerController = remember { DrawerController() }

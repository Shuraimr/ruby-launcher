// Live media session source for the Music widgets (4x2 and 4x1).
// Listens to MediaSessionManager and AudioManager ONLY while subscribed (WhileSubscribed(5000)).
//
// Müzik widget'ları (4x2 ve 4x1) için canlı medya oturumu kaynağı.
// Yalnız abonesi varken (WhileSubscribed(5000)) MediaSessionManager ve AudioManager'ı dinler.
package com.shurai.ruby.core.platform.widget

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.Rating
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

data class AudioOutputInfo(
    val name: String,
    val isExternal: Boolean,
)

data class MusicSnapshot(
    val hasPermission: Boolean = false,
    val hasActiveTrack: Boolean = false,
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val artwork: Bitmap? = null,
    val artColors: AlbumArtColors? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val sourcePackage: String? = null,
    val sourceAppLabel: String? = null,
    val sourceAppIcon: Bitmap? = null,
    val outputDevice: AudioOutputInfo? = null,
    val canShuffle: Boolean = false,
    val isShuffleOn: Boolean = false,
    val hasLikeAction: Boolean = false,
    val isLiked: Boolean = false,
)

class MusicWidgetSource(
    private val context: Context,
    private val listenerComponent: NotificationListenerComponent,
) {
    private val mediaSessionManager = context.getSystemService(MediaSessionManager::class.java)
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val notificationManager = context.getSystemService(NotificationManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val refreshTriggers = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    @Volatile
    private var activeController: MediaController? = null

    @Volatile
    private var lastSourcePackage: String? = null

    @Volatile
    private var lastSourceLabel: String? = null

    @Volatile
    private var lastSourceIcon: Bitmap? = null

    @Volatile
    private var lastShuffleCustomAction: String? = null

    @Volatile
    private var lastLikeCustomAction: String? = null

    private var cachedArtHash: Int = 0
    private var cachedArtwork: Bitmap? = null
    private var cachedArtColors: AlbumArtColors? = null

    /**
     * Emits music state while a Music widget (or the widget picker) is visible.
     * Müzik widget'ı (veya widget seçici) görünürken müzik durumunu yayar.
     */
    val state: StateFlow<MusicSnapshot> = callbackFlow {
        val mainHandler = Handler(Looper.getMainLooper())
        var registeredListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
        var currentController: MediaController? = null
        var progressJob: Job? = null

        fun emitSnapshot() {
            scope.launch {
                val snap = buildSnapshot(currentController)
                trySend(snap)
                progressJob?.cancel()
                if (snap.hasPermission && snap.hasActiveTrack && snap.isPlaying && snap.durationMs > 0L) {
                    // Discrete 1-second progress steps while playing: avoids continuous idle animations.
                    // Oynatırken 1 saniyelik adımlarla ilerler: sürekli boşta animasyondan kaçınır.
                    progressJob = launch {
                        while (isActive) {
                            delay(1_000L)
                            val ctrl = currentController ?: break
                            val pb = ctrl.playbackState ?: break
                            if (pb.state != PlaybackState.STATE_PLAYING) break
                            val updatedPos = computePositionMs(pb, snap.durationMs)
                            trySend(snap.copy(positionMs = updatedPos))
                        }
                    }
                }
            }
        }

        val controllerCallback = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) = emitSnapshot()
            override fun onMetadataChanged(metadata: MediaMetadata?) = emitSnapshot()
            override fun onExtrasChanged(extras: android.os.Bundle?) = emitSnapshot()
            override fun onSessionDestroyed() {
                currentController = null
                activeController = null
                emitSnapshot()
            }
        }

        fun selectController(controllers: List<MediaController>?) {
            val picked = pickController(controllers.orEmpty())
            if (picked?.sessionToken != currentController?.sessionToken) {
                currentController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
                currentController = picked
                activeController = picked
                picked?.let { runCatching { it.registerCallback(controllerCallback, mainHandler) } }
            }
            emitSnapshot()
        }

        val audioCallback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) = emitSnapshot()
            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) = emitSnapshot()
        }
        runCatching { audioManager?.registerAudioDeviceCallback(audioCallback, mainHandler) }

        fun attachSessionsIfAllowed() {
            if (!hasPermission()) {
                registeredListener?.let { listener ->
                    runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(listener) }
                }
                registeredListener = null
                currentController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
                currentController = null
                activeController = null
                progressJob?.cancel()
                trySend(MusicSnapshot(hasPermission = false))
                return
            }

            if (registeredListener == null) {
                val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                    selectController(controllers)
                }
                val added = runCatching {
                    mediaSessionManager?.addOnActiveSessionsChangedListener(
                        listener,
                        listenerComponent.componentName,
                        mainHandler,
                    )
                    true
                }.getOrDefault(false)
                if (added) {
                    registeredListener = listener
                }
            }

            val sessions = runCatching {
                mediaSessionManager?.getActiveSessions(listenerComponent.componentName)
            }.getOrNull()
            selectController(sessions)
        }

        attachSessionsIfAllowed()

        val refreshJob = launch {
            refreshTriggers.collect {
                attachSessionsIfAllowed()
            }
        }

        awaitClose {
            refreshJob.cancel()
            progressJob?.cancel()
            currentController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
            registeredListener?.let { listener ->
                runCatching { mediaSessionManager?.removeOnActiveSessionsChangedListener(listener) }
            }
            runCatching { audioManager?.unregisterAudioDeviceCallback(audioCallback) }
        }
    }.flowOn(Dispatchers.IO)
        .stateIn(scope, SharingStarted.WhileSubscribed(5_000L), MusicSnapshot())

    fun refresh() {
        refreshTriggers.tryEmit(Unit)
    }

    fun hasPermission(): Boolean = runCatching {
        notificationManager?.isNotificationListenerAccessGranted(listenerComponent.componentName) == true
    }.getOrDefault(false)

    suspend fun playPause() = withContext(Dispatchers.IO) {
        val controller = activeController ?: return@withContext
        val pb = controller.playbackState
        runCatching {
            if (pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING) {
                controller.transportControls.pause()
            } else {
                controller.transportControls.play()
            }
        }
        Unit
    }

    suspend fun next() = withContext(Dispatchers.IO) {
        runCatching { activeController?.transportControls?.skipToNext() }
        Unit
    }

    suspend fun previous() = withContext(Dispatchers.IO) {
        runCatching { activeController?.transportControls?.skipToPrevious() }
        Unit
    }

    suspend fun seekTo(positionMs: Long) = withContext(Dispatchers.IO) {
        runCatching { activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }
        Unit
    }

    suspend fun toggleShuffle() = withContext(Dispatchers.IO) {
        val controller = activeController ?: return@withContext
        val action = lastShuffleCustomAction ?: return@withContext
        // Framework MediaController.TransportControls does not expose setShuffleMode (that lives in
        // androidx.media); trigger the player's own custom action when exposed in PlaybackState.
        // Çerçeve MediaController.TransportControls'da setShuffleMode yok (androidx.media'da);
        // oynatıcı PlaybackState içinde özel eylem veriyorsa onu tetikleriz.
        runCatching { controller.transportControls.sendCustomAction(action, null) }
        Unit
    }

    suspend fun toggleLike() = withContext(Dispatchers.IO) {
        val controller = activeController ?: return@withContext
        val action = lastLikeCustomAction
        runCatching {
            if (action != null) {
                controller.transportControls.sendCustomAction(action, null)
            } else {
                val currentLiked = isMetadataLiked(controller.metadata)
                controller.transportControls.setRating(Rating.newHeartRating(!currentLiked))
            }
        }
        Unit
    }

    suspend fun openSourceApp() = withContext(Dispatchers.IO) {
        val pkg = activeController?.packageName ?: lastSourcePackage ?: return@withContext
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?: return@runCatching
            context.startActivity(intent)
        }
        Unit
    }

    suspend fun openOutputSwitcher() = withContext(Dispatchers.IO) {
        val pkg = activeController?.packageName ?: lastSourcePackage
        val mediaPanel = Intent("com.android.settings.panel.action.MEDIA_OUTPUT").apply {
            if (pkg != null) putExtra("com.android.settings.panel.extra.PACKAGE_NAME", pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(mediaPanel)
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        Unit
    }

    suspend fun openPermissionSettings() = withContext(Dispatchers.IO) {
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
            putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                listenerComponent.componentName.flattenToString(),
            )
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            context.startActivity(detail)
            true
        }.getOrDefault(false)
        if (!opened) {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
        Unit
    }

    private fun pickController(controllers: List<MediaController>): MediaController? {
        if (controllers.isEmpty()) return null
        val playing = controllers.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        }
        if (playing != null) return playing
        return controllers.firstOrNull { ctrl ->
            val meta = ctrl.metadata
            !meta?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank() ||
                !meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).isNullOrBlank()
        } ?: controllers.firstOrNull()
    }

    private fun buildSnapshot(controller: MediaController?): MusicSnapshot {
        if (!hasPermission()) return MusicSnapshot(hasPermission = false)

        val outputDevice = readOutputDevice()
        if (controller == null) {
            return MusicSnapshot(
                hasPermission = true,
                hasActiveTrack = false,
                sourcePackage = lastSourcePackage,
                sourceAppLabel = lastSourceLabel,
                sourceAppIcon = lastSourceIcon,
                outputDevice = outputDevice,
            )
        }

        val pkg = controller.packageName
        if (pkg != null && pkg != lastSourcePackage) {
            lastSourcePackage = pkg
            val appInfo = readSourceAppInfo(pkg)
            lastSourceLabel = appInfo.first
            lastSourceIcon = appInfo.second
        }

        val meta = controller.metadata
        val pb = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""

        if (title.isBlank()) {
            return MusicSnapshot(
                hasPermission = true,
                hasActiveTrack = false,
                sourcePackage = pkg ?: lastSourcePackage,
                sourceAppLabel = lastSourceLabel,
                sourceAppIcon = lastSourceIcon,
                outputDevice = outputDevice,
            )
        }

        val durationMs = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING
        val positionMs = computePositionMs(pb, durationMs)

        val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        val (artwork, artColors) = resolveArtwork(rawArt, title, album)

        val customActions = pb?.customActions.orEmpty()
        val shuffleAction = customActions.firstOrNull { action ->
            val key = (action.action + " " + action.name).lowercase(Locale.ROOT)
            "shuffle" in key || "karıştır" in key || "karistir" in key
        }
        lastShuffleCustomAction = shuffleAction?.action

        val likeAction = customActions.firstOrNull { action ->
            val key = (action.action + " " + action.name).lowercase(Locale.ROOT)
            "like" in key || "heart" in key || "fav" in key || "thumb_up" in key || "beğen" in key || "begen" in key
        }
        lastLikeCustomAction = likeAction?.action

        val isShuffleOn = shuffleAction?.let { action ->
            val key = (action.action + " " + action.name).lowercase(Locale.ROOT)
            "on" in key || "active" in key || "disable" in key
        } ?: false

        val isLiked = likeAction?.let { action ->
            val key = (action.action + " " + action.name).lowercase(Locale.ROOT)
            "unlike" in key || "remove" in key || "unfav" in key || "liked" in key
        } ?: isMetadataLiked(meta)

        return MusicSnapshot(
            hasPermission = true,
            hasActiveTrack = true,
            title = title,
            artist = artist,
            album = album,
            artwork = artwork,
            artColors = artColors,
            durationMs = durationMs,
            positionMs = positionMs,
            isPlaying = isPlaying,
            sourcePackage = pkg,
            sourceAppLabel = lastSourceLabel,
            sourceAppIcon = lastSourceIcon,
            outputDevice = outputDevice,
            canShuffle = shuffleAction != null,
            isShuffleOn = isShuffleOn,
            hasLikeAction = likeAction != null,
            isLiked = isLiked,
        )
    }

    private fun resolveArtwork(raw: Bitmap?, title: String, album: String): Pair<Bitmap?, AlbumArtColors?> {
        if (raw == null || raw.isRecycled) {
            cachedArtHash = 0
            cachedArtwork = null
            cachedArtColors = null
            return null to null
        }
        // Cache key uses track title/album + dimensions + center pixel so repeat playback updates avoid re-scaling.
        // Önbellek anahtarı parça/albüm + boyut + merkez pikseli kullanır; her saniye yeniden ölçekleme olmaz.
        val centerPixel = runCatching { raw.getPixel(raw.width / 2, raw.height / 2) }.getOrDefault(0)
        val hash = 31 * (31 * (31 * title.hashCode() + album.hashCode()) + raw.width * 17 + raw.height) + centerPixel
        if (hash == cachedArtHash && cachedArtwork != null && cachedArtwork?.isRecycled == false) {
            return cachedArtwork to cachedArtColors
        }
        val scaled = downscaleBitmap(raw, MAX_ARTWORK_PX)
        val colors = extractAlbumArtColors(scaled)
        cachedArtHash = hash
        cachedArtwork = scaled
        cachedArtColors = colors
        return scaled to colors
    }

    private fun computePositionMs(state: PlaybackState?, durationMs: Long): Long {
        if (state == null) return 0L
        var pos = state.position.coerceAtLeast(0L)
        if (state.state == PlaybackState.STATE_PLAYING && state.lastPositionUpdateTime > 0L) {
            val delta = (SystemClock.elapsedRealtime() - state.lastPositionUpdateTime).coerceAtLeast(0L)
            val speed = if (state.playbackSpeed > 0f) state.playbackSpeed else 1f
            pos += (delta * speed).toLong()
        }
        return if (durationMs > 0L) pos.coerceIn(0L, durationMs) else pos
    }

    private fun isMetadataLiked(meta: MediaMetadata?): Boolean = runCatching {
        val rating = meta?.getRating(MediaMetadata.METADATA_KEY_USER_RATING)
        rating != null && (rating.hasHeart() || rating.isThumbUp)
    }.getOrDefault(false)

    private fun readOutputDevice(): AudioOutputInfo? {
        val devices = runCatching { audioManager?.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }.getOrNull()
            ?: return null
        val preferred = devices.firstOrNull { device ->
            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                device.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                device.type == AudioDeviceInfo.TYPE_USB_HEADSET
        } ?: return null
        val name = preferred.productName?.toString()?.trim().orEmpty()
        return if (name.isNotEmpty()) {
            AudioOutputInfo(name = name, isExternal = true)
        } else {
            null
        }
    }

    private fun readSourceAppInfo(packageName: String): Pair<String?, Bitmap?> = runCatching {
        val pm = context.packageManager
        val appInfo = pm.getApplicationInfo(packageName, 0)
        val label = pm.getApplicationLabel(appInfo)?.toString()
        val drawable = pm.getApplicationIcon(appInfo)
        label to drawableToBitmap(drawable, SOURCE_ICON_PX)
    }.getOrDefault(null to null)

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, sizePx, sizePx)
        drawable.draw(canvas)
        return bmp
    }

    private companion object {
        const val MAX_ARTWORK_PX = 256
        const val SOURCE_ICON_PX = 48
    }
}

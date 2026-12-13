// Live media session source for the Music widgets (4x2 and 4x1).
// Listens to MediaSessionManager and AudioManager ONLY while subscribed (WhileSubscribed(5000)),
// persists the last-played track to filesDir for offline display (G3), and resumes playback via
// MediaBrowser (EXTRA_RECENT) -> ACTION_MEDIA_BUTTON -> launch app + wait for session.
//
// Müzik widget'ları (4x2 ve 4x1) için canlı medya oturumu kaynağı.
// Yalnız abonesi varken (WhileSubscribed(5000)) dinler, son çalınan parçayı filesDir'de saklar (G3)
// ve MediaBrowser (EXTRA_RECENT) -> ACTION_MEDIA_BUTTON -> uygulamayı açıp oynat sırasıyla sürdürür.
package com.shurai.ruby.core.platform.widget

import android.app.NotificationManager
import android.content.ComponentName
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
import android.media.browse.MediaBrowser
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.media.MediaBrowserService
import android.view.KeyEvent
import com.shurai.ruby.core.model.MusicResumeActions
import com.shurai.ruby.core.model.MusicResumeCoordinator
import kotlinx.coroutines.CompletableDeferred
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
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

data class AudioOutputInfo(
    val name: String,
    val isExternal: Boolean,
)

data class MusicSnapshot(
    val hasPermission: Boolean = false,
    val hasActiveTrack: Boolean = false,
    /** True when showing the persisted last-played track with no live session (G3). / Etkin oturum yokken son çalınan gösteriliyorsa true (G3). */
    val isRecent: Boolean = false,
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
    private val recentStore = RecentMusicStore(context)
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

    @Volatile
    private var lastTrackKey: String? = null

    @Volatile
    private var lastTrackChangedElapsedMs: Long = 0L

    private var cachedArtHash: Int = 0
    private var cachedArtwork: Bitmap? = null
    private var cachedArtColors: AlbumArtColors? = null

    /**
     * Emits music state while a Music widget (or the widget picker) is visible.
     * Runs snapshot emission and progress ticks inside the callbackFlow's own ProducerScope so
     * WhileSubscribed resubscriptions never leak or write to a closed channel (Bug 1).
     *
     * Müzik widget'ı görünürken müzik durumunu yayar. Anlık görüntü üretimi ve ilerleme sayacı
     * callbackFlow'un kendi kapsamında çalışır; yeniden abonelikte kapanmış kanala yazılmaz (Hata 1).
     */
    val state: StateFlow<MusicSnapshot> = callbackFlow {
        val mainHandler = Handler(Looper.getMainLooper())
        var registeredListener: MediaSessionManager.OnActiveSessionsChangedListener? = null
        var currentController: MediaController? = null
        var emitJob: Job? = null
        var progressJob: Job? = null

        fun emitSnapshot(resetProgressOnTrackChange: Boolean = false) {
            emitJob?.cancel()
            emitJob = launch(Dispatchers.IO) {
                val snap = buildSnapshot(currentController, resetProgressOnTrackChange)
                trySend(snap)
                progressJob?.cancel()
                if (snap.hasPermission && snap.hasActiveTrack && snap.isPlaying && snap.durationMs > 0L) {
                    // Discrete 1-second progress steps while playing; re-verifies track identity every tick
                    // so a missed metadata callback never keeps the widget stuck on the previous song.
                    // Oynatırken 1 saniyelik adımlarla ilerler; her adımda parça kimliğini doğrular.
                    val expectedKey = trackIdentityKey(snap.sourcePackage, snap.title, snap.artist, snap.album)
                    progressJob = launch(Dispatchers.IO) {
                        while (isActive) {
                            delay(1_000L)
                            val ctrl = currentController ?: break
                            val liveMeta = ctrl.metadata
                            val liveTitle = readMetaTitle(liveMeta)
                            val liveArtist = readMetaArtist(liveMeta)
                            val liveAlbum = liveMeta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
                            val liveKey = trackIdentityKey(ctrl.packageName, liveTitle, liveArtist, liveAlbum)
                            if (liveKey != expectedKey) {
                                emitSnapshot(resetProgressOnTrackChange = true)
                                break
                            }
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
            override fun onMetadataChanged(metadata: MediaMetadata?) = emitSnapshot(resetProgressOnTrackChange = true)
            override fun onExtrasChanged(extras: Bundle?) = emitSnapshot()
            override fun onSessionDestroyed() {
                currentController = null
                activeController = null
                progressJob?.cancel()
                emitSnapshot()
            }
        }

        fun selectController(controllers: List<MediaController>?) {
            val picked = pickController(controllers.orEmpty())
            val needsRebind = picked == null ||
                currentController == null ||
                picked.sessionToken != currentController?.sessionToken ||
                picked !== currentController
            if (needsRebind) {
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
                emitJob?.cancel()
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

        // Always read live sessions fresh whenever a subscription starts.
        // Abonelik her başladığında güncel oturumları taze oku.
        attachSessionsIfAllowed()

        val refreshJob = launch {
            refreshTriggers.collect {
                attachSessionsIfAllowed()
            }
        }

        awaitClose {
            refreshJob.cancel()
            emitJob?.cancel()
            progressJob?.cancel()
            currentController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
            currentController = null
            activeController = null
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
        val controller = resolveLiveController()
        val hasTrack = controller != null && readMetaTitle(controller.metadata).isNotBlank()
        if (controller != null && hasTrack) {
            val pb = controller.playbackState
            runCatching {
                if (pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING) {
                    controller.transportControls.pause()
                } else {
                    controller.transportControls.play()
                }
            }
            return@withContext
        }

        // No active session/track -> resume last played package using G3 3-step coordinator.
        // Etkin oturum/parça yok -> G3 3 adımlı akışla son çalınan paketten devam ettir.
        val targetPkg = controller?.packageName
            ?: lastSourcePackage
            ?: recentStore.load().first?.sourcePackage
        MusicResumeCoordinator.resume(targetPkg, androidResumeActions)
        refresh()
    }

    suspend fun next() = withContext(Dispatchers.IO) {
        runCatching { resolveLiveController()?.transportControls?.skipToNext() }
        Unit
    }

    suspend fun previous() = withContext(Dispatchers.IO) {
        runCatching { resolveLiveController()?.transportControls?.skipToPrevious() }
        Unit
    }

    suspend fun seekTo(positionMs: Long) = withContext(Dispatchers.IO) {
        runCatching { resolveLiveController()?.transportControls?.seekTo(positionMs.coerceAtLeast(0L)) }
        Unit
    }

    suspend fun toggleShuffle() = withContext(Dispatchers.IO) {
        val controller = resolveLiveController() ?: return@withContext
        val action = lastShuffleCustomAction ?: return@withContext
        runCatching { controller.transportControls.sendCustomAction(action, null) }
        Unit
    }

    suspend fun toggleLike() = withContext(Dispatchers.IO) {
        val controller = resolveLiveController() ?: return@withContext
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
        val pkg = resolveLiveController()?.packageName
            ?: lastSourcePackage
            ?: recentStore.load().first?.sourcePackage
            ?: return@withContext
        runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(pkg)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                ?: return@runCatching
            context.startActivity(intent)
        }
        Unit
    }

    suspend fun openOutputSwitcher() = withContext(Dispatchers.IO) {
        val pkg = resolveLiveController()?.packageName ?: lastSourcePackage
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

    private val androidResumeActions = object : MusicResumeActions {
        override suspend fun tryMediaBrowserPlay(packageName: String): Boolean =
            resumeViaMediaBrowser(packageName)

        override suspend fun tryMediaButtonPlay(packageName: String): Boolean =
            resumeViaMediaButton(packageName)

        override suspend fun tryLaunchAppAndPlay(packageName: String): Boolean =
            resumeByLaunchingApp(packageName)
    }

    /**
     * Step 1 (G3): Connect to the package's [MediaBrowserService] using framework [MediaBrowser]
     * with `EXTRA_RECENT = true` and trigger `transportControls.play()` without opening the app UI.
     *
     * Adım 1 (G3): Çerçevedeki [MediaBrowser] ile `EXTRA_RECENT = true` verip paketin
     * [MediaBrowserService]'ine bağlanır ve uygulamayı açmadan `play()` çağırır.
     */
    private suspend fun resumeViaMediaBrowser(packageName: String): Boolean {
        val serviceIntent = Intent(MediaBrowserService.SERVICE_INTERFACE).setPackage(packageName)
        val services = runCatching {
            context.packageManager.queryIntentServices(serviceIntent, 0)
        }.getOrNull().orEmpty()
        val serviceInfo = services.firstOrNull()?.serviceInfo ?: return false
        val component = ComponentName(serviceInfo.packageName, serviceInfo.name)

        val result = CompletableDeferred<Boolean>()
        var browser: MediaBrowser? = null
        val rootHints = Bundle().apply {
            putBoolean(MediaBrowserService.BrowserRoot.EXTRA_RECENT, true)
        }

        withContext(Dispatchers.Main) {
            val callback = object : MediaBrowser.ConnectionCallback() {
                override fun onConnected() {
                    val connected = runCatching {
                        val token = browser?.sessionToken ?: return@runCatching false
                        MediaController(context, token).transportControls.play()
                        true
                    }.getOrDefault(false)
                    result.complete(connected)
                }

                override fun onConnectionFailed() {
                    result.complete(false)
                }

                override fun onConnectionSuspended() {
                    result.complete(false)
                }
            }
            runCatching {
                browser = MediaBrowser(context, component, callback, rootHints)
                browser?.connect()
            }.onFailure {
                result.complete(false)
            }
        }

        val ok = withTimeoutOrNull(MEDIA_BROWSER_TIMEOUT_MS) { result.await() } ?: false
        withContext(Dispatchers.Main) {
            runCatching { browser?.disconnect() }
        }
        return ok
    }

    /**
     * Step 2 (G3): Send targeted `ACTION_MEDIA_BUTTON` DOWN + UP `KEYCODE_MEDIA_PLAY` broadcasts to
     * [packageName] and check briefly whether its session begins playing.
     *
     * Adım 2 (G3): [packageName] paketine `ACTION_MEDIA_BUTTON` (`KEYCODE_MEDIA_PLAY` DOWN ve UP)
     * yayını gönderir ve oturumun başlamasını kısa süre bekler.
     */
    private suspend fun resumeViaMediaButton(packageName: String): Boolean {
        val probe = Intent(Intent.ACTION_MEDIA_BUTTON).setPackage(packageName)
        val hasReceiver = runCatching {
            context.packageManager.queryBroadcastReceivers(probe, 0).isNotEmpty()
        }.getOrDefault(false)
        if (!hasReceiver) return false

        val now = SystemClock.uptimeMillis()
        val downIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
            setPackage(packageName)
            putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY, 0))
        }
        val upIntent = Intent(Intent.ACTION_MEDIA_BUTTON).apply {
            setPackage(packageName)
            putExtra(Intent.EXTRA_KEY_EVENT, KeyEvent(now, now + 10L, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY, 0))
        }
        val sent = runCatching {
            context.sendBroadcast(downIntent)
            context.sendBroadcast(upIntent)
            true
        }.getOrDefault(false)
        if (!sent) return false

        // Wait briefly to verify whether the player actually resumed before falling back to launching the app.
        // Uygulamayı açmaya düşmeden önce oynatıcının gerçekten başlayıp başlamadığını kısa süre kontrol et.
        val started = waitForPackageSession(packageName, MEDIA_BUTTON_VERIFY_MS, sendPlayOnAppear = false)
        return started
    }

    /**
     * Step 3 (G3): Launch [packageName] and watch `OnActiveSessionsChangedListener` for up to 5 s,
     * issuing `transportControls.play()` as soon as the session appears.
     *
     * Adım 3 (G3): [packageName] uygulamasını açar ve en çok 5 sn `OnActiveSessionsChangedListener`
     * ile izleyip oturum belirince `play()` gönderir.
     */
    private suspend fun resumeByLaunchingApp(packageName: String): Boolean {
        val launchIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }.getOrNull() ?: return false

        val launched = runCatching {
            context.startActivity(launchIntent)
            true
        }.getOrDefault(false)
        if (!launched) return false

        waitForPackageSession(packageName, LAUNCH_SESSION_WAIT_MS, sendPlayOnAppear = true)
        return true
    }

    private suspend fun waitForPackageSession(
        packageName: String,
        timeoutMs: Long,
        sendPlayOnAppear: Boolean,
    ): Boolean {
        if (!hasPermission()) return false
        val manager = mediaSessionManager ?: return false
        val deferred = CompletableDeferred<Boolean>()
        val mainHandler = Handler(Looper.getMainLooper())

        fun checkSessions(controllers: List<MediaController>?) {
            val match = controllers.orEmpty().firstOrNull { it.packageName == packageName } ?: return
            val st = match.playbackState?.state
            if (sendPlayOnAppear) {
                if (st != PlaybackState.STATE_PLAYING && st != PlaybackState.STATE_BUFFERING) {
                    runCatching { match.transportControls.play() }
                }
                deferred.complete(true)
            } else if (st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING) {
                deferred.complete(true)
            }
        }

        val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            checkSessions(controllers)
        }
        val registered = runCatching {
            manager.addOnActiveSessionsChangedListener(listener, listenerComponent.componentName, mainHandler)
            true
        }.getOrDefault(false)

        return try {
            checkSessions(runCatching { manager.getActiveSessions(listenerComponent.componentName) }.getOrNull())
            withTimeoutOrNull(timeoutMs) { deferred.await() } ?: false
        } finally {
            if (registered) {
                runCatching { manager.removeOnActiveSessionsChangedListener(listener) }
            }
        }
    }

    private fun resolveLiveController(): MediaController? {
        activeController?.let { return it }
        if (!hasPermission()) return null
        val sessions = runCatching {
            mediaSessionManager?.getActiveSessions(listenerComponent.componentName)
        }.getOrNull()
        val picked = pickController(sessions.orEmpty())
        activeController = picked
        return picked
    }

    private fun pickController(controllers: List<MediaController>): MediaController? {
        if (controllers.isEmpty()) return null
        val playing = controllers.firstOrNull { ctrl ->
            val st = ctrl.playbackState?.state
            st == PlaybackState.STATE_PLAYING || st == PlaybackState.STATE_BUFFERING
        }
        if (playing != null) return playing
        return controllers.firstOrNull { ctrl ->
            readMetaTitle(ctrl.metadata).isNotBlank()
        } ?: controllers.firstOrNull()
    }

    private fun buildSnapshot(
        controller: MediaController?,
        resetProgressOnTrackChange: Boolean = false,
    ): MusicSnapshot {
        if (!hasPermission()) return MusicSnapshot(hasPermission = false)

        val outputDevice = readOutputDevice()
        if (controller == null) {
            return buildRecentOrEmptySnapshot(outputDevice)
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
        val title = readMetaTitle(meta)
        val artist = readMetaArtist(meta)
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""

        if (title.isBlank()) {
            return buildRecentOrEmptySnapshot(outputDevice)
        }

        val trackKey = trackIdentityKey(pkg, title, artist, album)
        val trackChanged = trackKey != lastTrackKey
        if (trackChanged) {
            lastTrackKey = trackKey
            lastTrackChangedElapsedMs = SystemClock.elapsedRealtime()
        }

        val durationMs = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L).coerceAtLeast(0L)
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING
        val rawPositionMs = computePositionMs(pb, durationMs)
        // Reset progress to 0 when the track just switched and the player hasn't reset PlaybackState yet (Bug 1).
        // Parça yeni değiştiğinde oynatıcı PlaybackState'i henüz sıfırlamadıysa ilerlemeyi sıfırla (Hata 1).
        val staleAfterSwitch = (trackChanged || resetProgressOnTrackChange) &&
            (pb == null || pb.lastPositionUpdateTime < lastTrackChangedElapsedMs - 500L ||
                (durationMs > 0L && rawPositionMs >= durationMs - 1_500L))
        val positionMs = if (staleAfterSwitch) 0L else rawPositionMs

        val rawArt = meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        val (artwork, artColors) = resolveArtwork(rawArt, title, album)

        if (pkg != null) {
            recentStore.save(
                record = RecentMusicRecord(
                    title = title,
                    artist = artist,
                    album = album,
                    sourcePackage = pkg,
                    sourceAppLabel = lastSourceLabel,
                    positionMs = positionMs,
                    durationMs = durationMs,
                ),
                artwork = artwork,
                artColors = artColors,
                artHash = cachedArtHash,
            )
        }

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
            isRecent = false,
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

    private fun buildRecentOrEmptySnapshot(outputDevice: AudioOutputInfo?): MusicSnapshot {
        val (recent, recentArt, recentArtColors) = recentStore.load()
        if (recent != null) {
            if (recent.sourcePackage != lastSourcePackage || lastSourceIcon == null) {
                lastSourcePackage = recent.sourcePackage
                val appInfo = readSourceAppInfo(recent.sourcePackage)
                lastSourceLabel = appInfo.first ?: recent.sourceAppLabel
                lastSourceIcon = appInfo.second
            }
            return MusicSnapshot(
                hasPermission = true,
                hasActiveTrack = false,
                isRecent = true,
                title = recent.title,
                artist = recent.artist,
                album = recent.album,
                artwork = recentArt,
                artColors = recentArtColors,
                durationMs = recent.durationMs,
                positionMs = recent.positionMs,
                isPlaying = false,
                sourcePackage = recent.sourcePackage,
                sourceAppLabel = lastSourceLabel ?: recent.sourceAppLabel,
                sourceAppIcon = lastSourceIcon,
                outputDevice = outputDevice,
            )
        }
        return MusicSnapshot(
            hasPermission = true,
            hasActiveTrack = false,
            isRecent = false,
            sourcePackage = lastSourcePackage,
            sourceAppLabel = lastSourceLabel,
            sourceAppIcon = lastSourceIcon,
            outputDevice = outputDevice,
        )
    }

    private fun readMetaTitle(meta: MediaMetadata?): String =
        meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: ""

    private fun readMetaArtist(meta: MediaMetadata?): String =
        meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""

    private fun trackIdentityKey(pkg: String?, title: String, artist: String, album: String): String =
        "${pkg.orEmpty()}|$title|$artist|$album"

    private fun resolveArtwork(raw: Bitmap?, title: String, album: String): Pair<Bitmap?, AlbumArtColors?> {
        if (raw == null || raw.isRecycled) {
            cachedArtHash = 0
            cachedArtwork = null
            cachedArtColors = null
            return null to null
        }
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
        const val MEDIA_BROWSER_TIMEOUT_MS = 2_500L
        const val MEDIA_BUTTON_VERIFY_MS = 1_000L
        const val LAUNCH_SESSION_WAIT_MS = 5_000L
    }
}

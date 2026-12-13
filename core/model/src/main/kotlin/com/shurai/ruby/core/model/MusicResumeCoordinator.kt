// Pure Kotlin decision coordinator for resuming the last-played music track when no live
// MediaSession is active (G3):
// 1. Connect to source package's MediaBrowserService (EXTRA_RECENT = true) and send play().
// 2. Fallback: broadcast ACTION_MEDIA_BUTTON (KEYCODE_MEDIA_PLAY DOWN + UP) to source package.
// 3. Fallback: launch the source app and send play() as soon as its session appears (<= 5 s).
//
// Etkin MediaSession yokken son çalınan parçayı sürdürmek için saf Kotlin karar akışı (G3):
// 1. Kaynak paketin MediaBrowserService'ine bağlanıp (EXTRA_RECENT = true) play() gönder.
// 2. Olmazsa pakete ACTION_MEDIA_BUTTON (KEYCODE_MEDIA_PLAY DOWN + UP) yayını gönder.
// 3. O da olmazsa uygulamayı açıp oturum belirince (en çok 5 sn) play() gönder.
package com.shurai.ruby.core.model

enum class MusicResumeStrategy {
    MEDIA_BROWSER_RECENT,
    MEDIA_BUTTON_BROADCAST,
    LAUNCH_APP_AND_PLAY,
    NONE,
}

interface MusicResumeActions {
    suspend fun tryMediaBrowserPlay(packageName: String): Boolean
    suspend fun tryMediaButtonPlay(packageName: String): Boolean
    suspend fun tryLaunchAppAndPlay(packageName: String): Boolean
}

object MusicResumeCoordinator {
    /**
     * Runs the 3-step resume sequence strictly in order and stops at the first strategy that succeeds.
     * 3 adımlı devam ettirme sırasını sırayla dener ve ilk başarılı adımda durur.
     */
    suspend fun resume(
        packageName: String?,
        actions: MusicResumeActions,
    ): MusicResumeStrategy {
        val pkg = packageName?.trim().takeIf { !it.isNullOrEmpty() } ?: return MusicResumeStrategy.NONE
        if (actions.tryMediaBrowserPlay(pkg)) return MusicResumeStrategy.MEDIA_BROWSER_RECENT
        if (actions.tryMediaButtonPlay(pkg)) return MusicResumeStrategy.MEDIA_BUTTON_BROADCAST
        if (actions.tryLaunchAppAndPlay(pkg)) return MusicResumeStrategy.LAUNCH_APP_AND_PLAY
        return MusicResumeStrategy.NONE
    }
}

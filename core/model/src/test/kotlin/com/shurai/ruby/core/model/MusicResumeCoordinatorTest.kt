// Unit tests for MusicResumeCoordinator: verifies the strict G3 fallback order
// (MediaBrowser EXTRA_RECENT -> ACTION_MEDIA_BUTTON -> launch app + wait for session).
//
// MusicResumeCoordinator birim testleri: G3 devam ettirme sırasını doğrular
// (MediaBrowser EXTRA_RECENT -> ACTION_MEDIA_BUTTON -> uygulamayı açıp oynat).
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.coroutines.Continuation
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.coroutines.startCoroutine

class MusicResumeCoordinatorTest {

    private class FakeResumeActions(
        private val browserOk: Boolean = false,
        private val buttonOk: Boolean = false,
        private val launchOk: Boolean = false,
    ) : MusicResumeActions {
        val calls = ArrayList<String>()

        override suspend fun tryMediaBrowserPlay(packageName: String): Boolean {
            calls += "browser:$packageName"
            return browserOk
        }

        override suspend fun tryMediaButtonPlay(packageName: String): Boolean {
            calls += "button:$packageName"
            return buttonOk
        }

        override suspend fun tryLaunchAppAndPlay(packageName: String): Boolean {
            calls += "launch:$packageName"
            return launchOk
        }
    }

    @Test
    fun stopsAtStep1WhenMediaBrowserSucceeds() {
        val actions = FakeResumeActions(browserOk = true, buttonOk = true, launchOk = true)
        val result = runSuspend { MusicResumeCoordinator.resume("com.spotify.music", actions) }
        assertEquals(MusicResumeStrategy.MEDIA_BROWSER_RECENT, result)
        assertEquals(listOf("browser:com.spotify.music"), actions.calls)
    }

    @Test
    fun fallsBackToStep2MediaButtonWhenMediaBrowserFails() {
        val actions = FakeResumeActions(browserOk = false, buttonOk = true, launchOk = true)
        val result = runSuspend { MusicResumeCoordinator.resume("com.spotify.music", actions) }
        assertEquals(MusicResumeStrategy.MEDIA_BUTTON_BROADCAST, result)
        assertEquals(
            listOf("browser:com.spotify.music", "button:com.spotify.music"),
            actions.calls,
        )
    }

    @Test
    fun fallsBackToStep3LaunchAppWhenBrowserAndButtonFail() {
        val actions = FakeResumeActions(browserOk = false, buttonOk = false, launchOk = true)
        val result = runSuspend { MusicResumeCoordinator.resume("com.maxrave.simpmusic", actions) }
        assertEquals(MusicResumeStrategy.LAUNCH_APP_AND_PLAY, result)
        assertEquals(
            listOf(
                "browser:com.maxrave.simpmusic",
                "button:com.maxrave.simpmusic",
                "launch:com.maxrave.simpmusic",
            ),
            actions.calls,
        )
    }

    @Test
    fun returnsNoneForBlankOrMissingPackageWithoutCallingActions() {
        val actions = FakeResumeActions(browserOk = true, buttonOk = true, launchOk = true)
        assertEquals(MusicResumeStrategy.NONE, runSuspend { MusicResumeCoordinator.resume(null, actions) })
        assertEquals(MusicResumeStrategy.NONE, runSuspend { MusicResumeCoordinator.resume("   ", actions) })
        assertEquals(emptyList<String>(), actions.calls)
    }

    @Test
    fun returnsNoneWhenAllStrategiesFail() {
        val actions = FakeResumeActions(browserOk = false, buttonOk = false, launchOk = false)
        val result = runSuspend { MusicResumeCoordinator.resume("com.example.player", actions) }
        assertEquals(MusicResumeStrategy.NONE, result)
        assertEquals(3, actions.calls.size)
    }

    private fun <T> runSuspend(block: suspend () -> T): T {
        var outcome: Result<T>? = null
        block.startCoroutine(
            object : Continuation<T> {
                override val context = EmptyCoroutineContext
                override fun resumeWith(result: Result<T>) {
                    outcome = result
                }
            },
        )
        return outcome!!.getOrThrow()
    }
}

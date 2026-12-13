// Unit tests for UsageSnapshot.topRecent: newest-first ordering by lastLaunchedAt,
// excluding hidden apps, dock apps, RUBY itself, never-launched apps, and capping at 5.
//
// UsageSnapshot.topRecent birim testleri: lastLaunchedAt'e göre en yeniden eskiye sıralama,
// gizli, dock, RUBY ve hiç açılmamış uygulamaların düşmesi ve 5 sınırı.
package com.shurai.ruby.core.data

import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentAppsSelectionTest {

    private fun app(pkg: String, label: String, serial: Long = 0L): AppEntry = AppEntry(
        key = AppKey(pkg, "$pkg.Main", serial),
        label = label,
        isWork = serial != 0L,
    )

    private fun snapshotOf(vararg entries: Pair<AppEntry, List<Long>>): UsageSnapshot =
        UsageSnapshot(
            entries.associate { (entry, times) ->
                UsageSnapshot.usageStorageKey(entry.key) to times.sorted()
            },
        )

    @Test
    fun ordersByLastLaunchedAtDescendingNotByLaunchCount() {
        val frequentOld = app("com.app.old", "Eski Sık")
        val recentOnce = app("com.app.new", "Yeni Tek")
        val middle = app("com.app.mid", "Orta")
        val neverOpened = app("com.app.never", "Hiç")

        val snapshot = snapshotOf(
            frequentOld to listOf(100L, 200L, 300L, 400L, 500L),
            middle to listOf(1_000L, 2_000L),
            recentOnce to listOf(9_000L),
        )

        val result = snapshot.topRecent(
            candidates = listOf(frequentOld, recentOnce, middle, neverOpened),
            limit = 5,
        )

        assertEquals(listOf(recentOnce, middle, frequentOld), result)
    }

    @Test
    fun excludesHiddenDockAndOwnPackageApps() {
        val ruby = app("com.shurai.ruby", "RUBY")
        val hidden = app("com.app.hidden", "Gizli")
        val docked = app("com.app.dock", "Dock")
        val visibleA = app("com.app.a", "Alpha")
        val visibleB = app("com.app.b", "Beta")

        val snapshot = snapshotOf(
            ruby to listOf(9_000L),
            hidden to listOf(8_000L),
            docked to listOf(7_000L),
            visibleA to listOf(6_000L),
            visibleB to listOf(5_000L),
        )

        val result = snapshot.topRecent(
            candidates = listOf(ruby, hidden, docked, visibleA, visibleB),
            hiddenAppIds = setOf(hidden.key.id),
            dockKeys = setOf(docked.key),
            ownPackageName = "com.shurai.ruby",
            limit = 5,
        )

        assertEquals(listOf(visibleA, visibleB), result)
    }

    @Test
    fun capsAtFiveAndReturnsEmptyWhenNothingEligible() {
        val apps = (1..7).map { i -> app("com.app.p$i", "App $i") }
        val snapshot = snapshotOf(
            apps[0] to listOf(100L),
            apps[1] to listOf(700L),
            apps[2] to listOf(300L),
            apps[3] to listOf(600L),
            apps[4] to listOf(200L),
            apps[5] to listOf(500L),
            apps[6] to listOf(400L),
        )

        val topFive = snapshot.topRecent(candidates = apps)
        assertEquals(5, topFive.size)
        assertEquals(listOf(apps[1], apps[3], apps[5], apps[6], apps[2]), topFive)

        val emptySnapshot = UsageSnapshot()
        assertTrue(emptySnapshot.topRecent(candidates = apps).isEmpty())
    }
}

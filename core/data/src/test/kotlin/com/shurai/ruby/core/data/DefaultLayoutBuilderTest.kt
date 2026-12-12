// Unit tests for HomeRepository.buildDefaultLayout: category grouping & order, merging categories
// with < 2 apps into Tools, 4-box category page pagination, and grid row counts (4, 5, 6).
//
// HomeRepository.buildDefaultLayout birim testleri: kategori dağılımı ve sırası, 2'den az
// uygulaması olan kategorilerin Araçlar'a birleşmesi, sayfa başına 4 kutu ve satır sayısı 4/5/6.
package com.shurai.ruby.core.data

import com.shurai.ruby.core.model.AppCategory
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.WidgetKind
import com.shurai.ruby.core.platform.AppsSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultLayoutBuilderTest {

    private fun app(pkg: String, label: String, category: AppCategory): AppEntry = AppEntry(
        key = AppKey(pkg, "$pkg.Main", 0L),
        label = label,
        isWork = false,
        category = category,
    )

    @Test
    fun groupsCategoriesInOrderAndMergesSingletonsIntoTools() {
        val apps = listOf(
            // Dock & Page 0 apps
            app("com.phone", "Telefon", AppCategory.TOOLS),
            app("com.sms", "Mesajlar", AppCategory.SOCIAL),
            app("com.browser", "Tarayıcı", AppCategory.TOOLS),
            app("com.camera", "Kamera", AppCategory.PHOTO_VIDEO),
            app("com.cal", "Takvim", AppCategory.PRODUCTIVITY),
            app("com.clock", "Saat", AppCategory.TOOLS),
            app("com.gal", "Galeri", AppCategory.PHOTO_VIDEO),
            app("com.maps", "Haritalar", AppCategory.MAPS_TRAVEL),
            // Remaining apps across categories
            app("com.wa", "WhatsApp", AppCategory.SOCIAL),
            app("com.tg", "Telegram", AppCategory.SOCIAL),
            app("com.ig", "Instagram", AppCategory.SOCIAL),
            app("com.gmail", "Gmail", AppCategory.PRODUCTIVITY),
            app("com.notion", "Notion", AppCategory.PRODUCTIVITY),
            app("com.photos", "Fotoğraflar", AppCategory.PHOTO_VIDEO),
            app("com.snapseed", "Snapseed", AppCategory.PHOTO_VIDEO),
            app("com.yt", "YouTube", AppCategory.ENTERTAINMENT),
            app("com.spotify", "Spotify", AppCategory.ENTERTAINMENT),
            // Only 1 Maps app left (Haritalar is on page 0) -> should merge into Araçlar!
            app("com.navi", "Yandex Navi", AppCategory.MAPS_TRAVEL),
            // Only 1 News app -> should merge into Araçlar!
            app("com.news", "Haberler", AppCategory.NEWS),
            // 1 Tools app -> joined by singleton Maps + News = 3 apps in Araçlar.
            app("com.calc", "Hesap", AppCategory.TOOLS),
            // Hidden app -> must be excluded completely.
            app("com.secret", "Gizli", AppCategory.SOCIAL),
        )

        val snapshot = AppsSnapshot(apps, availableUsers = setOf(0L), mainUserSerial = 0L)
        val plan = HomeRepository.buildDefaultLayout(
            snapshot = snapshot,
            columns = 4,
            rows = 5,
            dockPackages = listOf("com.phone", "com.sms", "com.browser", "com.camera"),
            homePackages = listOf("com.cal", "com.clock", "com.gal", "com.maps"),
            hiddenAppIds = setOf("com.secret/com.secret.Main#0"),
        )

        // Dock has 4 apps, Page 0 has 4 thumb apps at row 4.
        val dockApps = plan.apps.filter { it.second.isDock }
        val page0Apps = plan.apps.filter { it.second.page == 0 }
        assertEquals(4, dockApps.size)
        assertEquals(4, page0Apps.size)
        assertTrue(page0Apps.all { it.second.y == 4 })

        // Page 0 widgets: Music (0,0), Clock (0,2), Battery (2,2).
        assertEquals(3, plan.widgets.size)
        assertEquals(WidgetKind.MUSIC, plan.widgets[0].kind)
        assertEquals(HomeCell(0, 0, 0), plan.widgets[0].cell)
        assertEquals(WidgetKind.CLOCK, plan.widgets[1].kind)
        assertEquals(HomeCell(0, 0, 2), plan.widgets[1].cell)
        assertEquals(WidgetKind.BATTERY, plan.widgets[2].kind)
        assertEquals(HomeCell(0, 2, 2), plan.widgets[2].cell)

        // 5 non-empty categories remain in exact order; singletons merged into Araçlar.
        assertEquals(
            listOf("Sosyal", "Üretkenlik", "Fotoğraf ve video", "Eğlence", "Araçlar"),
            plan.folders.map { it.name },
        )
        assertTrue(plan.folders.all { it.spanX == 2 && it.spanY == 2 })

        // First 4 boxes on page 1 at (0,0),(2,0),(0,2),(2,2); 5th box on page 2 at (0,0).
        assertEquals(HomeCell(1, 0, 0), plan.folders[0].cell)
        assertEquals(HomeCell(1, 2, 0), plan.folders[1].cell)
        assertEquals(HomeCell(1, 0, 2), plan.folders[2].cell)
        assertEquals(HomeCell(1, 2, 2), plan.folders[3].cell)
        assertEquals(HomeCell(2, 0, 0), plan.folders[4].cell)

        // Araçlar absorbed Yandex Navi + Haberler + Hesap (3 apps).
        val toolsFolder = plan.folders.last()
        assertEquals(3, toolsFolder.apps.size)
        assertTrue(toolsFolder.apps.any { it.packageName == "com.navi" })
        assertTrue(toolsFolder.apps.any { it.packageName == "com.news" })
        assertTrue(toolsFolder.apps.any { it.packageName == "com.calc" })

        // Hidden app is nowhere in the layout.
        val allKeys = plan.apps.map { it.first } + plan.folders.flatMap { it.apps }
        assertTrue(allKeys.none { it.packageName == "com.secret" })
    }

    @Test
    fun respectsGridRowCountsFourFiveAndSix() {
        val apps = (1..12).map { i -> app("com.app$i", "App $i", AppCategory.TOOLS) }
        val snapshot = AppsSnapshot(apps, availableUsers = setOf(0L), mainUserSerial = 0L)
        val homePkgs = (1..10).map { "com.app$it" }

        // 4 rows: Music (0..1) + Clock & Battery (2..3) fill all 4 rows -> 0 thumb apps on page 0.
        val plan4 = HomeRepository.buildDefaultLayout(snapshot, columns = 4, rows = 4, homePackages = homePkgs)
        assertEquals(3, plan4.widgets.size)
        assertEquals(0, plan4.apps.count { it.second.page == 0 })

        // 5 rows: 3 widgets + 1 thumb row (4 apps on row 4).
        val plan5 = HomeRepository.buildDefaultLayout(snapshot, columns = 4, rows = 5, homePackages = homePkgs)
        assertEquals(3, plan5.widgets.size)
        val p5Apps = plan5.apps.filter { it.second.page == 0 }
        assertEquals(4, p5Apps.size)
        assertTrue(p5Apps.all { it.second.y == 4 })

        // 6 rows: 3 widgets + 2 thumb rows (8 apps on rows 4 and 5).
        val plan6 = HomeRepository.buildDefaultLayout(snapshot, columns = 4, rows = 6, homePackages = homePkgs)
        assertEquals(3, plan6.widgets.size)
        val p6Apps = plan6.apps.filter { it.second.page == 0 }
        assertEquals(8, p6Apps.size)
        assertEquals(setOf(4, 5), p6Apps.map { it.second.y }.toSet())
    }
}

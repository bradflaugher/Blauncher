package app.olauncher.data

import android.app.Application
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeFolderTest {

    private fun app(name: String, category: AppCategory = AppCategory.AI_AGENTS) = AppModel.App(
        appLabel = name,
        key = null,
        appPackage = "pkg.$name",
        activityClassName = "Main",
        user = Process.myUserHandle(),
        category = category,
    )

    @Test
    fun everyAppIsListedWhenTheyFit() {
        assertEquals(HomeFolder.Fit(5, 0, false), HomeFolder.fit(total = 5, maxApps = 6, slots = 8))
        assertEquals(HomeFolder.Fit(5, 0, false), HomeFolder.fit(total = 5, maxApps = 5, slots = 5))
        assertEquals(HomeFolder.Fit(0, 0, false), HomeFolder.fit(total = 0, maxApps = 6, slots = 8))
    }

    @Test
    fun aHugeCategoryStopsAtTheLimitAndCountsTheRest() {
        assertEquals(HomeFolder.Fit(6, 94, true), HomeFolder.fit(total = 100, maxApps = 6, slots = 8))
    }

    @Test
    fun theMoreRowTakesOneOfTheSlots() {
        assertEquals(HomeFolder.Fit(3, 9, true), HomeFolder.fit(total = 12, maxApps = 12, slots = 4))
        assertEquals(HomeFolder.Fit(4, 2, true), HomeFolder.fit(total = 6, maxApps = 6, slots = 5))
        // With no room at all the first app is still there.
        assertEquals(HomeFolder.Fit(1, 11, false), HomeFolder.fit(total = 12, maxApps = 6, slots = 1))
        assertEquals(HomeFolder.Fit(1, 11, false), HomeFolder.fit(total = 12, maxApps = 6, slots = -3))
    }

    @Test
    fun picksComeFirstAndTheRestKeepTheDrawersOrder() {
        val apps = listOf(app("A"), app("B"), app("Phone", AppCategory.COMMUNICATION), app("C"), app("D"))
        val folder = HomeFolder(
            AppCategory.AI_AGENTS,
            picks = listOf(app("D").identityKey, "pkg.gone|user", app("B").identityKey),
        )
        assertEquals(listOf("D", "B", "A", "C"), folder.arrange(apps).map { it.appLabel })
        assertEquals(
            listOf("D", "A", "C"),
            folder.arrange(apps, hiddenFromBrowse = setOf(app("B").identityKey)).map { it.appLabel },
        )
    }

    @Test
    fun theDockKeepsEveryFolder() {
        val prefs = Prefs(ApplicationProvider.getApplicationContext<Application>())
        val folders = AppCategory.entries.take(HomeShortcut.MAX_COUNT).map(HomeShortcut::folder).toMutableList()
        folders[1] = folders[1].copy(
            label = "Mine",
            folder = folders[1].folder!!.copy(maxApps = 4, picks = listOf("a|u", "b|u")),
        )
        prefs.homeShortcuts = folders
        assertEquals(folders, prefs.homeShortcuts)
        assertEquals("Mine", prefs.shortcutName(folders[1]))
    }

    @Test
    fun anUnnamedFolderFollowsItsCategorysName() {
        val prefs = Prefs(ApplicationProvider.getApplicationContext<Application>())
        val news = HomeShortcut.folder(AppCategory.NEWS)
        prefs.setCategoryName(AppCategory.NEWS, "  Papers ")
        assertEquals("Papers", prefs.categoryName(AppCategory.NEWS))
        assertEquals("Papers", prefs.shortcutName(news))
        prefs.setCategoryName(AppCategory.NEWS, " ")
        assertEquals("News", prefs.shortcutName(news))
    }

    @Test
    fun unreadableFoldersAreDropped() {
        fun dock(folder: String) =
            HomeShortcut.fromJson("""[{"id":"1","kind":"FOLDER","glyph":"FOLDER","folder":$folder}]""")!!
        assertEquals(emptyList<HomeShortcut>(), dock("""{"category":"GONE"}"""))
        assertEquals(emptyList<HomeShortcut>(), dock("7"))
        assertEquals(HomeFolder.MAX_APPS, dock("""{"category":"NEWS","maxApps":500}""").single().folder?.maxApps)
    }
}

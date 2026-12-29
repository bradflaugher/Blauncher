package app.olauncher.data

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import app.olauncher.helper.SmartOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
class CustomCategoryTest {

    private lateinit var prefs: Prefs

    @Before
    fun setUp() {
        prefs = Prefs(ApplicationProvider.getApplicationContext<Application>())
    }

    @Test
    fun jsonRoundTripDropsMalformedEntriesAndFallsBackToFolderGlyph() {
        val valid = listOf(
            CustomCategory(id = "CUSTOM_comms1", name = "Comms", glyph = ShortcutGlyph.CHAT),
            CustomCategory(id = "CUSTOM_work2", name = "Work", glyph = ShortcutGlyph.BRIEFCASE),
        )
        assertEquals(valid, CustomCategory.fromJson(CustomCategory.toJson(valid)))

        val noisy = """
            [
              {"id":"CUSTOM_ok1","name":"  In   Between  ","glyph":"UNKNOWN_GLYPH"},
              {"id":"CUSTOM_ok1","name":"Duplicate ID","glyph":"CHAT"},
              {"id":"MAIL","name":"Not Custom","glyph":"MAIL"},
              {"id":"CUSTOM_bad,id","name":"Bad Comma","glyph":"MAIL"},
              {"id":"CUSTOM_blank","name":"   ","glyph":"MAIL"}
            ]
        """.trimIndent()
        val parsed = CustomCategory.fromJson(noisy)
        assertEquals(1, parsed.size)
        assertEquals("CUSTOM_ok1", parsed.single().id)
        assertEquals("In Between", parsed.single().name)
        assertEquals(ShortcutGlyph.FOLDER, parsed.single().glyph)
    }

    @Test
    fun customCategoriesWorkAcrossPinsOverridesLinksFoldersAndSmartOrder() {
        val comms = CustomCategory(id = "CUSTOM_comms", name = "Comms", glyph = ShortcutGlyph.MAIL)
        prefs.saveCustomCategory(comms)
        val cat = comms.toAppCategory()

        assertTrue(cat.isCustom)
        assertEquals(cat, prefs.allCategories().first())
        assertEquals(cat, prefs.resolveCategory(comms.id))
        assertEquals("Comms", prefs.categoryName(cat))

        // Pin, app override, web link, and Home dock folder all persist and reload cleanly.
        prefs.pinnedCategories = listOf(cat, AppCategory.AI_AGENTS)
        prefs.setAppCategoryOverrides("com.example.hybrid", listOf(cat))
        prefs.saveWebLink(WebLink(id = "w1", label = "Fastmail", url = "https://fastmail.com", categories = listOf(cat)))
        prefs.homeShortcuts = listOf(HomeShortcut.appDrawer(), HomeShortcut.folder(cat))

        assertEquals(listOf(cat, AppCategory.AI_AGENTS), prefs.pinnedCategories)
        assertEquals(listOf(cat), prefs.getAppCategoryOverrides("com.example.hybrid"))
        assertEquals(listOf(cat), prefs.webLink("w1")?.categories)
        assertEquals(cat, prefs.homeShortcuts[1].folder?.category)

        // SmartOrder includes custom categories and learns from launches in them.
        val morning = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.TUESDAY)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
        }
        prefs.pinnedCategories = emptyList()
        repeat(4) { SmartOrder.recordLaunch(prefs, cat, morning) }
        val order = SmartOrder.currentOrder(prefs, morning)
        assertEquals(cat, order.first())

        // Renaming preserves identity and updates categoryName everywhere.
        prefs.setCategoryName(cat, "Inbox & Chat")
        assertEquals("Inbox & Chat", prefs.categoryName(cat))
        assertEquals("Inbox & Chat", prefs.shortcutName(prefs.homeShortcuts[1]))
    }

    @Test
    fun deletingACustomCategoryCleansUpAllReferencesSafely() {
        val comms = CustomCategory(id = "CUSTOM_comms", name = "Comms", glyph = ShortcutGlyph.MAIL)
        prefs.saveCustomCategory(comms)
        val cat = comms.toAppCategory()

        prefs.pinnedCategories = listOf(cat, AppCategory.AI_AGENTS)
        prefs.setAppCategoryOverrides("com.example.onlycustom", listOf(cat))
        prefs.setAppCategoryOverrides("com.example.both", listOf(cat, AppCategory.COMMUNICATION))
        prefs.saveWebLink(WebLink(id = "w1", label = "Only", url = "https://only.example.com", categories = listOf(cat)))
        prefs.saveWebLink(WebLink(id = "w2", label = "Both", url = "https://both.example.com", categories = listOf(cat, AppCategory.COMMUNICATION)))
        prefs.homeShortcuts = listOf(HomeShortcut.appDrawer(), HomeShortcut.folder(cat), HomeShortcut.folder(AppCategory.NEWS))

        // Record SmartOrder usage for both a built-in and the custom category.
        val now = Calendar.getInstance()
        SmartOrder.recordLaunch(prefs, AppCategory.NEWS, now)
        SmartOrder.recordLaunch(prefs, cat, now)

        prefs.deleteCustomCategory(comms.id)

        assertTrue(prefs.customCategories.isEmpty())
        assertNull(prefs.resolveCategory(comms.id))
        assertEquals(listOf(AppCategory.AI_AGENTS), prefs.pinnedCategories)
        assertNull(prefs.getAppCategoryOverrides("com.example.onlycustom"))
        assertEquals(listOf(AppCategory.COMMUNICATION), prefs.getAppCategoryOverrides("com.example.both"))
        assertEquals(emptyList<AppCategory>(), prefs.webLink("w1")?.categories)
        assertTrue(prefs.webLink("w1")!!.groups.single() in AppCategory.entries)
        assertEquals(listOf(AppCategory.COMMUNICATION), prefs.webLink("w2")?.categories)
        assertEquals(2, prefs.homeShortcuts.size)
        assertFalse(prefs.homeShortcuts.any { it.folder?.category == cat })

        // SmartOrder still parses built-in stats after the custom category is deleted.
        val parsed = SmartOrder.parse(prefs.categoryUsageData, prefs::resolveCategory)
        assertNotNull(parsed)
        assertTrue(AppCategory.NEWS in parsed!!.weekday || AppCategory.NEWS in parsed.weekend)
    }
}

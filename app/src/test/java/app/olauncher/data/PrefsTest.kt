package app.olauncher.data

import android.content.Context
import android.os.Process
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import app.olauncher.helper.Onboarding
import app.olauncher.helper.SmartOrder
import app.olauncher.helper.Tip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PrefsTest {

    private val prefs = Prefs(ApplicationProvider.getApplicationContext())
    private val user = Process.myUserHandle()

    private fun shortcut(appPackage: String, id: String) = AppModel.PinnedShortcut(
        appLabel = "",
        key = null,
        appPackage = appPackage,
        shortcutId = id,
        user = user,
    )

    @Test
    fun aBlankRenameRestoresTheOriginalLabel() {
        prefs.setAppRenameLabel("com.example.mail", "Inbox")
        assertEquals("Inbox", prefs.getAppRenameLabel("com.example.mail"))

        // Saving an emptied rename field must not pin some other name onto the row.
        prefs.setAppRenameLabel("com.example.mail", "  ")
        assertEquals("", prefs.getAppRenameLabel("com.example.mail"))
    }

    @Test
    fun shortcutsSharingAnIdKeepSeparateRenames() {
        val mail = shortcut("com.example.mail", "1")
        val maps = shortcut("com.example.maps", "1")
        assertNotEquals(mail.identityKey, maps.identityKey)

        prefs.setAppRenameLabel(mail.identityKey, "Compose")

        assertEquals("", prefs.getAppRenameLabel(maps.identityKey))
    }

    @Test
    fun aShortcutIdNamedLikeASettingLeavesTheSettingAlone() {
        prefs.searchDraft = "half-written query"

        assertEquals("", prefs.getAppRenameLabel(shortcut("com.example.notes", "SEARCH_DRAFT").identityKey))
        assertEquals("half-written query", prefs.searchDraft)
    }

    @Test
    fun emphasisLeftOverFromOlderBuildsIsCleared() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("app.olauncher", 0).edit(commit = true) {
            putStringSet("EMPHASIZED_APPS", setOf("com.example.mail|0"))
        }

        Prefs(context)

        assertFalse(context.getSharedPreferences("app.olauncher", 0).contains("EMPHASIZED_APPS"))
    }

    @Test
    fun retiredThemeAlignmentAndBorderPrefsAreCleared() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val raw = context.getSharedPreferences("app.olauncher", 0)
        raw.edit(commit = true) {
            putInt("APP_THEME", 1)
            putInt("HOME_ALIGNMENT", 3)
            putInt("APP_LABEL_ALIGNMENT", 5)
            putBoolean("DATE_BOLD", false)
            putBoolean("DOCK_ICON_BORDERS", true)
            putBoolean("WIDGETS_FRAMED", true)
        }

        Prefs(context)

        listOf(
            "APP_THEME",
            "HOME_ALIGNMENT",
            "APP_LABEL_ALIGNMENT",
            "DATE_BOLD",
            "DOCK_ICON_BORDERS",
            "WIDGETS_FRAMED",
        ).forEach { key ->
            assertFalse("Expected obsolete key $key to be removed", raw.contains(key))
        }
    }

    @Test
    fun removedCategoryReferencesMigrateCleanlyAcrossAllPrefs() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val raw = context.getSharedPreferences("app.olauncher", 0)
        val zeros = (0 until 24).joinToString(",") { "0.0000" }
        val hourTen = (0 until 24).joinToString(",") { if (it == 10) "2.0000" else "0.0000" }
        raw.edit(commit = true) {
            putString("PINNED_CATEGORIES", "MAIL,SOCIAL,PRODUCTIVITY,SLEEP,OTHER,AI_AGENTS")
            putString("APP_CATEGORY_OVERRIDE_com.example.mail", "MAIL")
            putString("APP_CATEGORY_OVERRIDE_com.example.focus", "PRODUCTIVITY,NEWS")
            putString("APP_CATEGORY_OVERRIDE_com.example.sleep", "SLEEP")
            putString("APP_CATEGORY_OVERRIDE_com.example.other", "OTHER")
            putString("CATEGORY_NAME_MAIL", "Inbox")
            putString("CATEGORY_NAME_OTHER", "Misc")
            putString(
                "WEB_LINKS",
                """[
                    {"id":"l1","label":"Mail","url":"https://mail.example.com","categories":["MAIL","SOCIAL"]},
                    {"id":"l2","label":"Focus","url":"https://docs.example.com","categories":["PRODUCTIVITY"]},
                    {"id":"l3","label":"Misc","url":"https://example.com","categories":["OTHER"]}
                ]""".trimIndent(),
            )
            putString(
                "HOME_SHORTCUTS",
                """[
                    {"id":"s1","kind":"APP_DRAWER","label":"Apps","glyph":"SEARCH"},
                    {"id":"s2","kind":"FOLDER","label":"","glyph":"PEOPLE","folder":{"category":"COMMUNICATION","maxApps":6,"picks":["com.whatsapp|0"]}},
                    {"id":"s3","kind":"FOLDER","label":"Inbox","glyph":"MAIL","folder":{"category":"MAIL","maxApps":8,"picks":["com.google.android.gm|0"]}},
                    {"id":"s4","kind":"FOLDER","label":"","glyph":"FOCUS","folder":{"category":"PRODUCTIVITY","maxApps":5,"picks":["notion.id|0"]}},
                    {"id":"s5","kind":"FOLDER","label":"","glyph":"SLEEP","folder":{"category":"SLEEP","maxApps":4,"picks":["com.calm.android|0"]}},
                    {"id":"s6","kind":"FOLDER","label":"","glyph":"TOOLS","folder":{"category":"OTHER","maxApps":7,"picks":["com.example.misc|0"]}}
                ]""".trimIndent(),
            )
            putString(
                "CATEGORY_USAGE_DATA",
                "updated=1000\nPRODUCTIVITY;wd|$hourTen;we|$zeros\nSLEEP;wd|$hourTen;we|$zeros\nOTHER;wd|$hourTen;we|$zeros",
            )
        }

        val upgraded = Prefs(context)

        // Pins migrate and deduplicate; OTHER is dropped.
        assertEquals(
            listOf(AppCategory.COMMUNICATION, AppCategory.TOOLS, AppCategory.HEALTH, AppCategory.AI_AGENTS),
            upgraded.pinnedCategories,
        )
        // Overrides migrate; OTHER-only override is cleared to automatic.
        assertEquals(listOf(AppCategory.COMMUNICATION), upgraded.getAppCategoryOverrides("com.example.mail"))
        assertEquals(listOf(AppCategory.TOOLS, AppCategory.NEWS), upgraded.getAppCategoryOverrides("com.example.focus"))
        assertEquals(listOf(AppCategory.HEALTH), upgraded.getAppCategoryOverrides("com.example.sleep"))
        assertNull(upgraded.getAppCategoryOverrides("com.example.other"))
        // Obsolete custom category renames are removed.
        assertFalse(raw.contains("CATEGORY_NAME_MAIL"))
        assertFalse(raw.contains("CATEGORY_NAME_OTHER"))
        // Web links migrate cleanly.
        assertEquals(listOf(AppCategory.COMMUNICATION), upgraded.webLink("l1")?.categories)
        assertEquals(listOf(AppCategory.TOOLS), upgraded.webLink("l2")?.categories)
        assertEquals(emptyList<AppCategory>(), upgraded.webLink("l3")?.categories)
        // Home dock folders migrate and deduplicate per category while merging picks.
        val folders = upgraded.homeShortcuts.mapNotNull { it.folder }
        assertEquals(
            listOf(AppCategory.COMMUNICATION, AppCategory.TOOLS, AppCategory.HEALTH),
            folders.map { it.category },
        )
        assertEquals(listOf("com.whatsapp|0", "com.google.android.gm|0"), folders[0].picks)
        assertEquals(6, folders[0].maxApps)
        assertEquals(listOf("notion.id|0", "com.example.misc|0"), folders[1].picks)
        assertEquals(5, folders[1].maxApps)
        assertEquals(listOf("com.calm.android|0"), folders[2].picks)
        // SmartOrder usage migrates into TOOLS and HEALTH.
        val usage = SmartOrder.parse(upgraded.categoryUsageData, upgraded::resolveCategory)!!
        assertEquals(2.0, usage.weekday[AppCategory.TOOLS]!![10], 0.001)
        assertEquals(2.0, usage.weekday[AppCategory.HEALTH]!![10], 0.001)
    }

    @Test
    fun skippingTheTipsSkipsEveryHomeTip() {
        prefs.resetTips()
        prefs.learnAllTips()
        assertNull(Onboarding.nextHomeTip(prefs.learnedTips))
    }

    @Test
    fun anUpdateFromTheTwoTipTourTeachesOnlyTheSearchBar() {
        // What a build before the date-and-key tip left behind after its tour was done.
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("app.olauncher", 0).edit(commit = true) {
            putStringSet("LEARNED_TIPS", setOf("OPEN_DRAWER", "OPEN_SETTINGS"))
            remove("TIPS_REVISION")
        }

        val upgraded = Prefs(context)

        assertTrue(Tip.HOME_SHORTCUTS in upgraded.learnedTips)
        // Swipe up no longer opens the apps, so the tip for the search bar comes back.
        assertEquals(Tip.OPEN_DRAWER, Onboarding.nextHomeTip(upgraded.learnedTips))
        upgraded.learnTip(Tip.OPEN_DRAWER)
        assertNull(Onboarding.nextHomeTip(Prefs(context).learnedTips))
        // Show tips again brings the whole tour back, the new tip included.
        upgraded.resetTips()
        assertEquals(Tip.OPEN_DRAWER, Onboarding.nextHomeTip(Prefs(context).learnedTips))
    }

    @Test
    fun theShortcutButtonWearsTheKeyUntilAnotherGlyphIsPicked() {
        assertEquals(ShortcutGlyph.KEY, prefs.shortcutGlyph)

        prefs.shortcutGlyph = ShortcutGlyph.CAMERA

        assertEquals(ShortcutGlyph.CAMERA, Prefs(ApplicationProvider.getApplicationContext()).shortcutGlyph)
    }

    @Test
    fun aGlyphNoLongerOfferedFallsBackToTheKey() {
        assertEquals(ShortcutGlyph.KEY, ShortcutGlyph.fromName("RETIRED"))
        assertEquals(ShortcutGlyph.KEY, ShortcutGlyph.fromName(null))
    }

    @Test
    fun theAppsOpenedMostLeadTheirCategory() {
        fun app(label: String) = AppModel.App(
            appLabel = label, key = null, appPackage = "com.example.${label.lowercase()}",
            activityClassName = "Main", user = user, category = AppCategory.TRAVEL,
        )
        val apps = mutableListOf<AppModel>(app("Bolt"), app("Maps"), app("Uber"))
        repeat(3) { SmartOrder.recordAppLaunch(prefs, app("Uber").identityKey) }
        SmartOrder.recordAppLaunch(prefs, app("Maps").identityKey)

        SmartOrder.sort(prefs, apps)

        assertEquals(listOf("Uber", "Maps", "Bolt"), apps.map { it.appLabel })
    }

    @Test
    fun resettingTheLearningForgetsAppLaunchesToo() {
        SmartOrder.recordAppLaunch(prefs, "com.example.maps|$user")

        prefs.clearUsageLearning()

        assertNull(prefs.appUsageData)
    }
}

package app.olauncher.data

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HomeDockAndWidgetsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun freshInstallHasAppsAndPasswordManagerDefaults() {
        val prefs = Prefs(context)
        val defaults = prefs.homeShortcuts
        assertEquals(2, defaults.size)
        assertEquals(ShortcutKind.APP_DRAWER, defaults[0].kind)
        assertEquals(ShortcutGlyph.SEARCH, defaults[0].glyph)
        assertEquals(ShortcutKind.APP, defaults[1].kind)
        assertEquals(ShortcutGlyph.KEY, defaults[1].glyph)
        assertTrue(defaults[1].autoPasswordManager)
    }

    @Test
    fun clearingAllDockButtonsPersistsZeroButtons() {
        val prefs = Prefs(context)
        prefs.homeShortcuts = emptyList()
        assertEquals(emptyList<HomeShortcut>(), Prefs(context).homeShortcuts)
    }

    @Test
    fun dockButtonsEnforceMaxSixAndSupportMoveAndRemove() {
        val prefs = Prefs(context)
        val items = (1..8).map { i ->
            HomeShortcut(
                id = "slot_$i",
                kind = ShortcutKind.WEB_LINK,
                label = "Site $i",
                glyph = ShortcutGlyph.GLOBE,
                url = "https://example$i.com",
            )
        }
        prefs.homeShortcuts = items
        assertEquals(
            listOf("slot_1", "slot_2", "slot_3", "slot_4", "slot_5", "slot_6"),
            prefs.homeShortcuts.map { it.id },
        )

        prefs.moveHomeShortcut("slot_1", 1)
        assertEquals(
            listOf("slot_2", "slot_1", "slot_3", "slot_4", "slot_5", "slot_6"),
            prefs.homeShortcuts.map { it.id },
        )

        prefs.removeHomeShortcut("slot_3")
        assertEquals(
            listOf("slot_2", "slot_1", "slot_4", "slot_5", "slot_6"),
            prefs.homeShortcuts.map { it.id },
        )
    }

    @Test
    fun legacyPasswordShortcutMigratesIntoTwoButtonDock() {
        context.getSharedPreferences("app.olauncher", 0).edit(commit = true) {
            clear()
            putString("PASSWORD_APP_NAME", "Bitwarden")
            putString("PASSWORD_APP_PACKAGE", "com.x8bit.bitwarden")
            putString("SHORTCUT_GLYPH", "SHIELD")
        }

        val migrated = Prefs(context).homeShortcuts
        assertEquals(2, migrated.size)
        assertEquals(ShortcutKind.APP_DRAWER, migrated[0].kind)
        assertEquals(ShortcutKind.APP, migrated[1].kind)
        assertEquals("Bitwarden", migrated[1].label)
        assertEquals("com.x8bit.bitwarden", migrated[1].packageName)
        assertEquals(ShortcutGlyph.SHIELD, migrated[1].glyph)
    }

    @Test
    fun sshUrlValidationAcceptsValidSshAndRejectsUnsafeSchemes() {
        assertEquals("ssh://brad@omarchy/#antigravity", HomeShortcut.normalizeSshUrl("ssh://brad@omarchy/#antigravity"))
        assertEquals("ssh://brad@omarchy:22/#agy", HomeShortcut.normalizeSshUrl("brad@omarchy:22/#agy"))
        assertEquals("ssh://dev.local", HomeShortcut.normalizeSshUrl("SSH://dev.local"))
        assertEquals("antigravity", HomeShortcut.shortSshLabel("ssh://brad@omarchy/#antigravity"))
        assertEquals("brad@omarchy", HomeShortcut.shortSshLabel("ssh://brad@omarchy"))

        assertNull(HomeShortcut.normalizeSshUrl(""))
        assertNull(HomeShortcut.normalizeSshUrl("javascript:alert(1)"))
        assertNull(HomeShortcut.normalizeSshUrl("file:///etc/passwd"))
        assertNull(HomeShortcut.normalizeSshUrl("intent://scan/#Intent;end"))
        assertNull(HomeShortcut.normalizeSshUrl("https://example.com"))
        assertNull(HomeShortcut.normalizeSshUrl("ssh://bad host"))
    }

    @Test
    fun expandedIconPackHasRichAgentsAndSmartSuggestions() {
        assertTrue(ShortcutGlyph.entries.size >= 100)
        assertEquals(ShortcutGlyph.GEMINI, ShortcutGlyph.suggestForPackage("com.google.android.apps.bard", "Gemini"))
        assertEquals(ShortcutGlyph.CHATGPT, ShortcutGlyph.suggestForPackage("com.openai.chatgpt", "ChatGPT"))
        assertEquals(ShortcutGlyph.CLAUDE, ShortcutGlyph.suggestForPackage("com.anthropic.claude", "Claude"))
        assertEquals(ShortcutGlyph.GROK, ShortcutGlyph.suggestForPackage("ai.x.grok", "Grok"))
        assertEquals(ShortcutGlyph.SSH, ShortcutGlyph.suggestForPackage("org.connectbot", "ConnectBot"))
        assertEquals(ShortcutGlyph.KEY, ShortcutGlyph.suggestForPackage("com.x8bit.bitwarden", "Bitwarden"))

        assertEquals(ShortcutGlyph.ANTIGRAVITY, ShortcutGlyph.suggestForSsh("ssh://brad@omarchy/#antigravity", "Antigravity"))
        assertEquals(ShortcutGlyph.CLAUDE, ShortcutGlyph.suggestForSsh("ssh://brad@omarchy/#claude", "Claude Code"))
        assertEquals(ShortcutGlyph.CODEX, ShortcutGlyph.suggestForSsh("ssh://brad@omarchy/#codex", "Codex"))
        assertEquals(ShortcutGlyph.SSH, ShortcutGlyph.suggestForSsh("ssh://brad@server", "Server"))

        assertTrue(ShortcutGlyph.ANTIGRAVITY.matchesQuery("agy"))
        assertTrue(ShortcutGlyph.GEMINI.matchesQuery("google"))
        assertFalse(ShortcutGlyph.GEMINI.matchesQuery("banking"))
    }

    @Test
    fun homeWidgetsPersistReorderResizeAndEnforceMaxThree() {
        val prefs = Prefs(context)
        assertEquals(emptyList<HomeWidget>(), prefs.homeWidgets)
        assertTrue(prefs.widgetsMonochrome)
        assertTrue(prefs.widgetsFramed)

        prefs.saveHomeWidget(HomeWidget(10, "Clock", WidgetHeight.COMPACT.heightDp))
        prefs.saveHomeWidget(HomeWidget(11, "Weather", WidgetHeight.MEDIUM.heightDp))
        prefs.saveHomeWidget(HomeWidget(12, "Calendar", WidgetHeight.TALL.heightDp))
        prefs.saveHomeWidget(HomeWidget(13, "Overflow", WidgetHeight.COMPACT.heightDp))

        assertEquals(listOf(10, 11, 12), Prefs(context).homeWidgets.map { it.appWidgetId })

        prefs.moveHomeWidget(12, -1)
        assertEquals(listOf(10, 12, 11), Prefs(context).homeWidgets.map { it.appWidgetId })

        prefs.saveHomeWidget(HomeWidget(12, "Calendar", WidgetHeight.EXTRA_TALL.heightDp))
        assertEquals(WidgetHeight.EXTRA_TALL.heightDp, Prefs(context).homeWidgets[1].heightDp)

        prefs.removeHomeWidget(10)
        assertEquals(listOf(12, 11), Prefs(context).homeWidgets.map { it.appWidgetId })
    }
}

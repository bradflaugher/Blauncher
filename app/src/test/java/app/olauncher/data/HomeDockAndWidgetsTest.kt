package app.olauncher.data

import android.content.Context
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import app.olauncher.helper.CustomSvgIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

        prefs.reorderHomeShortcut(0, 3)
        assertEquals(
            listOf("slot_1", "slot_3", "slot_4", "slot_2", "slot_5", "slot_6"),
            prefs.homeShortcuts.map { it.id },
        )

        prefs.removeHomeShortcut("slot_3")
        assertEquals(
            listOf("slot_1", "slot_4", "slot_2", "slot_5", "slot_6"),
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
        assertTrue(ShortcutGlyph.entries.size >= 300)
        // Ensure no "omarchy" branding appears in any glyph group, label, or keyword.
        assertTrue(GlyphGroup.entries.none { "omarchy" in it.label.lowercase() })
        assertTrue(ShortcutGlyph.entries.none { "omarchy" in it.label.lowercase() || "omarchy" in it.keywords.lowercase() })

        assertEquals(ShortcutGlyph.GEMINI, ShortcutGlyph.suggestForPackage("com.google.android.apps.bard", "Gemini"))
        assertEquals(ShortcutGlyph.CHATGPT, ShortcutGlyph.suggestForPackage("com.openai.chatgpt", "ChatGPT"))
        assertEquals(ShortcutGlyph.CLAUDE, ShortcutGlyph.suggestForPackage("com.anthropic.claude", "Claude"))
        assertEquals(ShortcutGlyph.GROK, ShortcutGlyph.suggestForPackage("ai.x.grok", "Grok"))
        assertEquals(ShortcutGlyph.SSH, ShortcutGlyph.suggestForPackage("org.connectbot", "ConnectBot"))
        assertEquals(ShortcutGlyph.BITWARDEN, ShortcutGlyph.suggestForPackage("com.x8bit.bitwarden", "Bitwarden"))
        assertEquals(ShortcutGlyph.SPOTIFY, ShortcutGlyph.suggestForPackage("com.spotify.music", "Spotify"))
        assertEquals(ShortcutGlyph.SIGNAL, ShortcutGlyph.suggestForPackage("org.thoughtcrime.securesms", "Signal"))

        assertEquals(ShortcutGlyph.ANTIGRAVITY, ShortcutGlyph.suggestForSsh("ssh://user@host/#antigravity", "Antigravity"))
        assertEquals(ShortcutGlyph.HERDR, ShortcutGlyph.suggestForSsh("ssh://user@host/#herdr", "Herdr"))
        assertEquals(ShortcutGlyph.CLAUDE_CODE, ShortcutGlyph.suggestForSsh("ssh://user@host/#claude", "Claude Code"))
        assertEquals(ShortcutGlyph.CODEX, ShortcutGlyph.suggestForSsh("ssh://user@host/#codex", "Codex"))
        assertEquals(ShortcutGlyph.SSH, ShortcutGlyph.suggestForSsh("ssh://user@server", "Server"))

        assertTrue(ShortcutGlyph.ANTIGRAVITY.matchesQuery("agy"))
        assertTrue(ShortcutGlyph.GEMINI.matchesQuery("google"))
        assertTrue(ShortcutGlyph.CHATGPT.matchesQuery("openai"))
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

    @Test
    fun customSvgImportParsesSavesRendersAndRejectsInvalidInput() {
        val sampleSvg = """
            <svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2">
              <circle cx="12" cy="12" r="9"/>
              <path d="M9 12l2 2 4-4"/>
            </svg>
        """.trimIndent()

        val saved = CustomSvgIcons.save(context, sampleSvg, "My Badge")
        assertNotNull(saved)
        val icon = saved!!
        assertEquals("My Badge", icon.label)
        assertTrue(CustomSvgIcons.list(context).any { it.id == icon.id })
        assertNotNull(CustomSvgIcons.loadDrawable(context, icon.id, 0xFFFFFFFF.toInt()))

        // Round-trip a HomeShortcut referencing the custom SVG.
        val shortcut = HomeShortcut(
            id = "svg-slot",
            kind = ShortcutKind.WEB_LINK,
            label = "Custom",
            glyph = ShortcutGlyph.STAR,
            iconSource = DockIconSource.CUSTOM_SVG,
            customIconId = icon.id,
            url = "https://example.com",
        )
        val parsed = HomeShortcut.fromJson(HomeShortcut.toJson(listOf(shortcut)))!!
        assertEquals(DockIconSource.CUSTOM_SVG, parsed[0].iconSource)
        assertEquals(icon.id, parsed[0].customIconId)

        // Compact arc flags (like OpenAI/Simple Icons SVGs) parse cleanly.
        val arcSvg = """<svg viewBox="0 0 24 24"><path d="M4 12a8 8 0 1016 0a8 8 0 00-16 0z"/></svg>"""
        assertNotNull(CustomSvgIcons.parseSvg(arcSvg))

        // Unexpected parameters after Z/z fail immediately instead of looping.
        assertNull(CustomSvgIcons.normalizePathData("M0 0Z0"))
        assertNull(CustomSvgIcons.normalizePathData("M0 0z 1 2"))
        assertNull(CustomSvgIcons.parseSvg("""<svg viewBox="0 0 24 24"><path d="M0 0Z0"/></svg>"""))
        assertNotNull(CustomSvgIcons.normalizePathData("M0 0ZM5 5L10 10Z"))

        // Inherited & element transforms are retained accurately; unsupported transforms are rejected.
        val transformedSvg = """
            <svg viewBox="0 0 24 24">
              <g transform="translate(12 12)">
                <circle r="4"/>
                <g transform="scale(0.5)">
                  <rect x="-2" y="-2" width="4" height="4" transform="rotate(90)"/>
                </g>
              </g>
            </svg>
        """.trimIndent()
        val transformed = CustomSvgIcons.parseSvg(transformedSvg)
        assertNotNull(transformed)
        assertEquals(2, transformed!!.shapes.size)
        val circleMatrix = transformed.shapes[0].transform
        assertNotNull(circleMatrix)
        assertEquals(12f, circleMatrix!![android.graphics.Matrix.MTRANS_X], 0.01f)
        assertEquals(12f, circleMatrix[android.graphics.Matrix.MTRANS_Y], 0.01f)
        val rectMatrix = transformed.shapes[1].transform
        assertNotNull(rectMatrix)
        assertEquals(12f, rectMatrix!![android.graphics.Matrix.MTRANS_X], 0.01f)
        assertEquals(12f, rectMatrix[android.graphics.Matrix.MTRANS_Y], 0.01f)
        assertNull(
            CustomSvgIcons.parseSvg(
                """<svg viewBox="0 0 24 24"><g transform="perspective(10)"><circle cx="12" cy="12" r="4"/></g></svg>"""
            )
        )

        // Inline CSS style attributes take precedence over XML presentation attributes.
        val styledSvg = """
            <svg viewBox="0 0 24 24">
              <path fill="#fff" style="fill:none;stroke:#000;stroke-width:3px;fill-rule:evenodd" d="M2 2L22 22"/>
              <path style="display:none" d="M0 0L10 10"/>
            </svg>
        """.trimIndent()
        val styled = CustomSvgIcons.parseSvg(styledSvg)
        assertNotNull(styled)
        assertEquals(1, styled!!.shapes.size)
        assertFalse(styled.shapes[0].fill)
        assertTrue(styled.shapes[0].stroke)
        assertEquals(3f, styled.shapes[0].strokeWidth, 0.01f)
        assertTrue(styled.shapes[0].evenOdd)

        // Invalid / non-SVG / empty input is rejected safely.
        assertNull(CustomSvgIcons.parseSvg("not xml at all"))
        assertNull(CustomSvgIcons.parseSvg("<html><body>hi</body></html>"))
        assertNull(CustomSvgIcons.parseSvg("<svg viewBox='0 0 24 24'></svg>"))

        // Deletion cleans up storage and index.
        CustomSvgIcons.delete(context, icon.id)
        assertFalse(CustomSvgIcons.list(context).any { it.id == icon.id })
        assertNull(CustomSvgIcons.loadDrawable(context, icon.id, 0xFFFFFFFF.toInt()))
    }
}

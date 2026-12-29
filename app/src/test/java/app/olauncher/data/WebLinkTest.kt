package app.olauncher.data

import androidx.test.core.app.ApplicationProvider
import android.content.Intent
import app.olauncher.helper.openSshLink
import app.olauncher.helper.openWebLink
import app.olauncher.helper.webLinkModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class WebLinkTest {

    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val prefs = Prefs(app)

    @Test
    fun aBareDomainBecomesAnHttpsAddress() {
        assertEquals("https://news.ycombinator.com", WebLink.normalizeUrl("  news.ycombinator.com "))
        assertEquals("https://example.com/a?b=c", WebLink.normalizeUrl("example.com/a?b=c"))
        assertEquals("https://localhost:8080", WebLink.normalizeUrl("localhost:8080"))
        assertEquals("http://example.com", WebLink.normalizeUrl("http://example.com"))
        assertEquals("https://Example.com", WebLink.normalizeUrl("HTTPS://Example.com"))
    }

    @Test
    fun onlyWebPagesAreAccepted() {
        assertNull(WebLink.normalizeUrl(""))
        assertNull(WebLink.normalizeUrl("weather"))
        assertNull(WebLink.normalizeUrl("hello world.com"))
        assertNull(WebLink.normalizeUrl("javascript:alert(1)"))
        assertNull(WebLink.normalizeUrl("file:///sdcard/a.html"))
        assertNull(WebLink.normalizeUrl("intent://example.com#Intent;end"))
        assertNull(WebLink.normalizeUrl("https://"))
    }

    @Test
    fun theShortAddressKeepsThePathSoLinksOnOneSiteDiffer() {
        assertEquals("example.com/a?b=c", WebLink.shortAddress("https://www.example.com/a?b=c"))
        assertEquals("example.com", WebLink.shortAddress("http://example.com/"))
    }

    @Test
    fun anUnnamedLinkShowsItsAddressAndIsCategorizedAutomatically() {
        val link = WebLink(label = " ", url = "https://www.Example.com/path")
        assertEquals("example.com", link.displayLabel)
        assertEquals(listOf(AppCategory.TOOLS), link.groups)

        val newsLink = WebLink(label = " ", url = "https://news.ycombinator.com")
        assertEquals(listOf(AppCategory.NEWS), newsLink.groups)
    }

    @Test
    fun linksSurviveStorageAndUnreadableDataIsDropped() {
        val links = listOf(
            WebLink(id = "a", label = "HN", url = "https://news.ycombinator.com", categories = listOf(AppCategory.NEWS)),
            WebLink(id = "b", label = "", url = "https://example.com"),
        )
        assertEquals(links, WebLink.fromJson(WebLink.toJson(links)))
        assertEquals(emptyList<WebLink>(), WebLink.fromJson("not json"))
        assertEquals(
            listOf(WebLink(id = "c", label = "", url = "https://x.com")),
            WebLink.fromJson("""[{"id":"c","url":"https://x.com","categories":["GONE"]},{"id":"d"}]"""),
        )
    }

    @Test
    fun prefsAddEditAndRemoveLinks() {
        val link = WebLink(id = "a", label = "HN", url = "https://news.ycombinator.com")
        prefs.saveWebLink(link)
        prefs.saveWebLink(WebLink(id = "b", label = "", url = "https://example.com"))
        prefs.saveWebLink(link.copy(label = "Hacker News"))

        assertEquals(listOf("Hacker News", "example.com"), prefs.webLinks.map { it.displayLabel })

        prefs.removeWebLink("a")
        assertEquals(listOf("b"), prefs.webLinks.map { it.id })
        prefs.removeWebLink("b")
        assertEquals(emptyList<WebLink>(), prefs.webLinks)
    }

    @Test
    fun aLinkInSeveralGroupsIsListedUnderEach() {
        prefs.saveWebLink(
            WebLink(id = "a", label = "HN", url = "https://news.ycombinator.com",
                categories = listOf(AppCategory.NEWS, AppCategory.TOOLS)),
        )
        val rows = webLinkModels(prefs)
        assertEquals(listOf(AppCategory.NEWS, AppCategory.TOOLS), rows.map { it.category })
        assertEquals(setOf("weblink:a"), rows.map { it.identityKey }.toSet())
    }

    @Test
    fun aLinkOpensAsAWebPage() {
        assertTrue(openWebLink(app, "https://news.ycombinator.com"))

        val opened = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, opened.action)
        assertEquals("https://news.ycombinator.com", opened.dataString)
        assertTrue(opened.hasCategory(Intent.CATEGORY_BROWSABLE))
    }

    @Test
    fun onlyTheSchemeAndHostIgnoreCase() {
        assertTrue(WebLink.sameAddress("https://Example.com/News", "HTTPS://example.COM/News"))
        assertTrue(WebLink.sameAddress("https://example.com", "https://example.com/"))
        assertFalse(WebLink.sameAddress("https://example.com/News", "https://example.com/news"))
    }

    @Test
    fun extractsWebAddressFromSharedTextAndRejectsNonWebSchemes() {
        assertEquals("https://news.ycombinator.com", WebLink.extractSharedUrl("https://news.ycombinator.com"))
        assertEquals(
            "https://example.com/post?a=1",
            WebLink.extractSharedUrl("Great read: https://example.com/post?a=1."),
        )
        assertEquals(
            "https://en.wikipedia.org/wiki/Chess_(game)",
            WebLink.extractSharedUrl("See (https://en.wikipedia.org/wiki/Chess_(game))."),
        )
        assertEquals(
            "https://en.wikipedia.org/wiki/Yahoo!",
            WebLink.extractSharedUrl("Read https://en.wikipedia.org/wiki/Yahoo!"),
        )
        assertNull(WebLink.extractSharedUrl("just some plain text"))
        assertNull(WebLink.extractSharedUrl("javascript:alert(1)"))
        assertNull(WebLink.extractSharedUrl("file:///sdcard/a.html"))
        assertNull(WebLink.extractSharedUrl("intent://example.com#Intent;end"))
    }

    @Test
    fun suggestsShortLabelFromSharedSubjectUnlessItRepeatsUrl() {
        assertEquals(
            "Hacker News",
            WebLink.suggestSharedLabel("  Hacker\n  News  ", "https://news.ycombinator.com"),
        )
        assertEquals(
            30,
            WebLink.suggestSharedLabel("A very long article title that exceeds thirty characters", "https://example.com").length,
        )
        assertEquals("", WebLink.suggestSharedLabel("https://news.ycombinator.com", "https://news.ycombinator.com"))
        assertEquals("", WebLink.suggestSharedLabel("news.ycombinator.com", "https://news.ycombinator.com"))
        assertEquals("", WebLink.suggestSharedLabel("ssh://brad@omarchy/#agent", "ssh://brad@omarchy/#agent"))
    }

    @Test
    fun sshDrawerLinksNormalizeDisplaySearchAndCompareCleanly() {
        assertTrue(WebLink.isSshUrl("ssh://brad@omarchy/#antigravity"))
        assertTrue(WebLink.isSshUrl("SSH://dev.local"))
        assertFalse(WebLink.isSshUrl("https://example.com"))

        assertEquals(
            "ssh://brad@omarchy/#antigravity",
            WebLink.normalizeDrawerLink("brad@omarchy/#antigravity", preferSsh = true),
        )
        assertEquals(
            "ssh://brad@omarchy/#antigravity",
            WebLink.normalizeDrawerLink("ssh://brad@omarchy/#antigravity", preferSsh = false),
        )
        assertNull(WebLink.normalizeDrawerLink("https://example.com", preferSsh = true))
        assertNull(WebLink.normalizeDrawerLink("javascript:alert(1)", preferSsh = true))
        assertNull(WebLink.normalizeDrawerLink("intent://scan/#Intent;end", preferSsh = true))

        val sshLink = WebLink(
            id = "s1",
            label = "",
            url = "ssh://brad@omarchy/#antigravity",
            categories = listOf(AppCategory.AI_AGENTS, AppCategory.TOOLS),
        )
        assertTrue(sshLink.isSsh)
        assertEquals("antigravity", sshLink.displayLabel)
        assertEquals("brad@omarchy/#antigravity", WebLink.shortAddress(sshLink.url))
        assertEquals("brad@omarchy/#antigravity", WebLink.searchAlias(sshLink.url))

        // Host and scheme ignore case, while username and session fragment keep case.
        assertTrue(WebLink.sameAddress("ssh://brad@Omarchy/#Agent", "SSH://brad@omarchy/#Agent"))
        assertTrue(WebLink.sameAddress("ssh://brad@omarchy", "ssh://brad@omarchy/"))
        assertFalse(WebLink.sameAddress("ssh://Brad@omarchy/#Agent", "ssh://brad@omarchy/#Agent"))
        assertFalse(WebLink.sameAddress("ssh://brad@omarchy/#Agent", "ssh://brad@omarchy/#agent"))

        // Round-trip storage keeps SSH links and drops unsafe schemes.
        assertEquals(listOf(sshLink), WebLink.fromJson(WebLink.toJson(listOf(sshLink))))
        assertEquals(
            emptyList<WebLink>(),
            WebLink.fromJson("""[{"id":"bad","label":"Bad","url":"javascript:alert(1)"}]"""),
        )

        // Shared text containing an ssh:// link extracts it cleanly.
        assertEquals(
            "ssh://brad@omarchy/#antigravity",
            WebLink.extractSharedUrl("Connect via ssh://brad@omarchy/#antigravity."),
        )

        // Launching an SSH link sends ACTION_VIEW with the ssh:// URI.
        assertTrue(openSshLink(app, sshLink.url))
        val opened = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, opened.action)
        assertEquals("ssh://brad@omarchy/#antigravity", opened.dataString)
    }
}

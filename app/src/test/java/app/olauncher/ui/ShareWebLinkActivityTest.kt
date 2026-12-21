package app.olauncher.ui

import android.content.Intent
import android.os.Bundle
import android.os.Looper
import android.text.SpannableString
import android.widget.CheckBox
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import app.olauncher.R
import app.olauncher.data.AppModel
import app.olauncher.data.Prefs
import app.olauncher.data.WebLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class ShareWebLinkActivityTest {

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setUp() {
        Prefs(app).apply {
            webLinks = emptyList()
            searchOnlyApps = emptySet()
        }
    }

    @Test
    fun sharingAUrlOpensEditorPreFilledAndSavesOnConfirm() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Hacker News")
            putExtra(Intent.EXTRA_TEXT, "Check this out https://news.ycombinator.com/news")
        }
        val controller = activityRule.track(Robolectric.buildActivity(ShareWebLinkActivity::class.java, intent).setup())
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)
        assertEquals(app.getString(R.string.add_web_link), shadowOf(dialog).title.toString())
        assertEquals(
            "https://news.ycombinator.com/news",
            dialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString(),
        )
        assertEquals(
            "Hacker News",
            dialog.findViewById<EditText>(R.id.webLinkName)!!.text.toString(),
        )

        // Nothing is saved until the user explicitly confirms.
        assertTrue(Prefs(app).webLinks.isEmpty())

        dialog.findViewById<CheckBox>(R.id.hideFromBrowseCheck)!!.performClick()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val saved = Prefs(app).webLinks.single()
        assertEquals("Hacker News", saved.label)
        assertEquals("https://news.ycombinator.com/news", saved.url)
        assertTrue(Prefs(app).isHiddenFromBrowse(AppModel.Link.packageFor(saved.id)))
        assertTrue(controller.get().isFinishing)
    }

    @Test
    fun closingSharedLinkEditorSavesNothingAndFinishes() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "https://example.com")
        }
        val controller = activityRule.track(Robolectric.buildActivity(ShareWebLinkActivity::class.java, intent).setup())
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).performClick()
        idle()

        assertTrue(Prefs(app).webLinks.isEmpty())
        assertTrue(controller.get().isFinishing)
    }

    @Test
    fun sharingAnAlreadySavedUrlOpensItForEditingInsteadOfDuplicating() {
        val existing = WebLink(id = "saved-1", label = "HN", url = "https://news.ycombinator.com")
        Prefs(app).saveWebLink(existing)

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "HTTPS://News.YCombinator.com/")
        }
        activityRule.track(Robolectric.buildActivity(ShareWebLinkActivity::class.java, intent).setup())
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals(app.getString(R.string.edit_web_link), shadowOf(dialog).title.toString())
        assertEquals("HN", dialog.findViewById<EditText>(R.id.webLinkName)!!.text.toString())
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertEquals(1, Prefs(app).webLinks.size)
        assertEquals("saved-1", Prefs(app).webLinks.single().id)
    }

    @Test
    fun sharingTextWithoutWebUrlToastsAndFinishesWithoutDialog() {
        ShadowDialog.reset()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "javascript:alert(1)")
        }
        val controller = activityRule.track(Robolectric.buildActivity(ShareWebLinkActivity::class.java, intent).setup())
        idle()

        assertNull(ShadowDialog.getLatestDialog())
        assertEquals(app.getString(R.string.share_no_web_link), ShadowToast.getTextOfLatestToast())
        assertTrue(controller.get().isFinishing)
        assertFalse(Prefs(app).webLinks.isNotEmpty())
    }

    @Test
    fun styledCharSequenceExtraTextIsAcceptedAndEditsSurviveRecreation() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, SpannableString("https://example.com/article"))
        }
        val controller = activityRule.track(Robolectric.buildActivity(ShareWebLinkActivity::class.java, intent).setup())
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.findViewById<EditText>(R.id.webLinkName)!!.setText("My Article")
        dialog.findViewById<CheckBox>(R.id.hideFromBrowseCheck)!!.performClick()

        val savedState = Bundle()
        controller.saveInstanceState(savedState)
        controller.destroy()

        val recreated = activityRule.track(
            Robolectric.buildActivity(ShareWebLinkActivity::class.java, intent).setup(savedState)
        )
        idle()

        val restoredDialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals("My Article", restoredDialog.findViewById<EditText>(R.id.webLinkName)!!.text.toString())
        assertTrue(restoredDialog.findViewById<CheckBox>(R.id.hideFromBrowseCheck)!!.isChecked)
        restoredDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val saved = Prefs(app).webLinks.single()
        assertEquals("My Article", saved.label)
        assertTrue(Prefs(app).isHiddenFromBrowse(AppModel.Link.packageFor(saved.id)))
        assertTrue(recreated.get().isFinishing)
    }

    @Test
    fun sharingAnSshUrlOpensSshEditorPreFilledAndSavesOnConfirm() {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Dev Server")
            putExtra(Intent.EXTRA_TEXT, "ssh://brad@omarchy/#antigravity")
        }
        val controller = activityRule.track(Robolectric.buildActivity(ShareWebLinkActivity::class.java, intent).setup())
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)
        assertEquals(app.getString(R.string.add_ssh_link), shadowOf(dialog).title.toString())
        assertEquals(
            "ssh://brad@omarchy/#antigravity",
            dialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString(),
        )
        assertEquals(
            "Dev Server",
            dialog.findViewById<EditText>(R.id.webLinkName)!!.text.toString(),
        )

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val saved = Prefs(app).webLinks.single()
        assertEquals("Dev Server", saved.label)
        assertEquals("ssh://brad@omarchy/#antigravity", saved.url)
        assertTrue(controller.get().isFinishing)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}

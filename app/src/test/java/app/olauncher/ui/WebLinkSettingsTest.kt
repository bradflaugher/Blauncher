package app.olauncher.ui

import android.app.Activity
import android.os.Looper
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Prefs
import app.olauncher.data.WebLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

/**
 * Settings → Web links adds a website to the drawer: its address (a bare domain is enough), an
 * optional name and its groups. Settings lists the links, and a tap edits or removes one.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class WebLinkSettingsTest {

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setUp() {
        Prefs(app).apply {
            firstOpen = false
            launcherRestartTimestamp = System.currentTimeMillis()
        }
    }

    @Test
    fun addingALinkSavesItWithItsGroupsAndListsIt() {
        val activity = openSettings()

        activity.findViewById<View>(R.id.addWebLink).performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.findViewById<EditText>(R.id.webLinkUrl)!!.setText("news.ycombinator.com")
        dialog.findViewById<EditText>(R.id.webLinkName)!!.setText("HN")
        groupBox(dialog, AppCategory.NEWS).performClick()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val link = Prefs(app).webLinks.single()
        assertEquals("HN", link.label)
        assertEquals("https://news.ycombinator.com", link.url)
        assertEquals(listOf(AppCategory.NEWS), link.categories)
        assertTrue(!dialog.isShowing)
        val rows = activity.findViewById<LinearLayout>(R.id.webLinkList)
        assertEquals(1, rows.childCount)
        assertTrue((rows.getChildAt(0) as TextView).text.startsWith("HN"))
    }

    @Test
    fun anAddressThatIsNoWebPageKeepsTheSheetOpen() {
        val activity = openSettings()

        activity.findViewById<View>(R.id.addWebLink).performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val url = dialog.findViewById<EditText>(R.id.webLinkUrl)!!
        url.setText("javascript:alert(1)")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertTrue(dialog.isShowing)
        assertEquals(activity.getString(R.string.web_link_invalid), url.error)
        assertEquals(emptyList<WebLink>(), Prefs(app).webLinks)
    }

    @Test
    fun tappingAListedLinkEditsOrRemovesIt() {
        Prefs(app).saveWebLink(WebLink(id = "a", label = "HN", url = "https://news.ycombinator.com"))
        val activity = openSettings()
        val rows = activity.findViewById<LinearLayout>(R.id.webLinkList)

        rows.getChildAt(0).performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals("https://news.ycombinator.com", dialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString())
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).performClick()
        idle()

        assertEquals(emptyList<WebLink>(), Prefs(app).webLinks)
        assertEquals(0, rows.childCount)
    }

    @Test
    fun webLinkEditorCanHideAndUnhideALinkFromBrowse() {
        val activity = openSettings()

        activity.findViewById<View>(R.id.addWebLink).performClick()
        idle()
        val addDialog = ShadowDialog.getLatestDialog() as AlertDialog
        addDialog.findViewById<EditText>(R.id.webLinkUrl)!!.setText("x.com")
        addDialog.findViewById<EditText>(R.id.webLinkName)!!.setText("X Bookmark")
        val hideBox = addDialog.findViewById<CheckBox>(R.id.hideFromBrowseCheck)!!
        assertFalse(hideBox.isChecked)
        hideBox.performClick()
        addDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val link = Prefs(app).webLinks.single()
        val linkKey = AppModel.Link.packageFor(link.id)
        assertTrue(Prefs(app).isHiddenFromBrowse(linkKey))
        assertEquals(
            activity.getString(R.string.hidden_count, 1),
            activity.findViewById<TextView>(R.id.hiddenFromBrowse).text.toString(),
        )

        // Editing the link shows the checkbox ticked and allows unhiding it.
        activity.findViewById<LinearLayout>(R.id.webLinkList).getChildAt(0).performClick()
        idle()
        val editDialog = ShadowDialog.getLatestDialog() as AlertDialog
        val editHideBox = editDialog.findViewById<CheckBox>(R.id.hideFromBrowseCheck)!!
        assertTrue(editHideBox.isChecked)
        editHideBox.performClick()
        editDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertFalse(Prefs(app).isHiddenFromBrowse(linkKey))
        assertEquals(
            activity.getString(R.string.none),
            activity.findViewById<TextView>(R.id.hiddenFromBrowse).text.toString(),
        )
    }

    @Test
    fun addingEditingAndValidatingAnSshLinkInSettings() {
        val activity = openSettings()

        activity.findViewById<View>(R.id.addSshLink).performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals(activity.getString(R.string.add_ssh_link), shadowOf(dialog).title.toString())

        val url = dialog.findViewById<EditText>(R.id.webLinkUrl)!!
        url.setText("https://example.com")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
        assertTrue(dialog.isShowing)
        assertEquals(activity.getString(R.string.ssh_link_invalid), url.error)

        url.setText("brad@omarchy/#antigravity")
        dialog.findViewById<EditText>(R.id.webLinkName)!!.setText("Antigravity")
        groupBox(dialog, AppCategory.AI_AGENTS).performClick()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertFalse(dialog.isShowing)
        val link = Prefs(app).webLinks.single()
        assertEquals("Antigravity", link.label)
        assertEquals("ssh://brad@omarchy/#antigravity", link.url)
        assertEquals(listOf(AppCategory.AI_AGENTS), link.categories)

        val rows = activity.findViewById<LinearLayout>(R.id.webLinkList)
        assertEquals(1, rows.childCount)
        val rowText = (rows.getChildAt(0) as TextView).text.toString()
        assertTrue(rowText.startsWith("Antigravity"))
        assertTrue("SSH" in rowText)

        // Tapping the saved SSH link opens it in Edit SSH link mode.
        rows.getChildAt(0).performClick()
        idle()
        val editDialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals(activity.getString(R.string.edit_ssh_link), shadowOf(editDialog).title.toString())
        assertEquals(
            "ssh://brad@omarchy/#antigravity",
            editDialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString(),
        )
    }

    private fun groupBox(dialog: AlertDialog, category: AppCategory): CheckBox {
        val groups = dialog.findViewById<LinearLayout>(R.id.webLinkGroups)!!
        return (0 until groups.childCount).map { groups.getChildAt(it) as CheckBox }
            .first { it.text == category.displayName }
    }

    private fun openSettings(): Activity {
        val activity = activityRule.buildMainActivity()
        activity.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()
        return activity
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}

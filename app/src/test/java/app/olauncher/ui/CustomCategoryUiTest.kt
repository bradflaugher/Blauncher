package app.olauncher.ui

import android.app.Application
import android.os.Looper
import android.os.Process
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.findNavController
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import app.olauncher.MainActivity
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.CustomCategory
import app.olauncher.data.HomeShortcut
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.WebLink
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import java.time.Duration

/** End-to-end UI flows for creating, editing, assigning apps to, and deleting custom categories. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class CustomCategoryUiTest {

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val prefs get() = Prefs(app)

    @Before
    fun setUp() {
        prefs.apply {
            firstOpen = false
            launcherRestartTimestamp = System.currentTimeMillis()
            learnAllTips()
        }
    }

    @Test
    fun settingsCreatesCustomCategoryWithBulkAppsAndValidatesDuplicates() {
        prefs.saveWebLink(WebLink(id = "l1", label = "Fastmail", url = "https://fastmail.com"))
        val gmail = makeApp("Gmail", "com.google.android.gm", AppCategory.COMMUNICATION)
        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val fastmail = AppModel.Link(
            appLabel = "Fastmail",
            key = null,
            linkId = "l1",
            url = "https://fastmail.com",
            category = AppCategory.COMMUNICATION,
        )
        val activity = openSettingsWith(listOf(gmail, signal, fastmail))

        assertEquals(activity.getString(R.string.none), activity.findViewById<TextView>(R.id.customCategories).text.toString())

        // Tapping Custom categories when none exist opens New category directly.
        activity.findViewById<View>(R.id.customCategories).performClick()
        settle()
        val editor = latestDialog()
        val nameInput = editor.findViewById<EditText>(R.id.customCategoryName)!!

        // Blank name and built-in duplicate name are rejected without dismissing.
        editor.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()
        assertTrue(editor.isShowing)
        assertNotNull(nameInput.error)

        nameInput.setText("messages")
        editor.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()
        assertTrue(editor.isShowing)
        assertEquals(activity.getString(R.string.category_name_duplicate), nameInput.error?.toString())

        // Valid name + bulk app selection.
        nameInput.setText("Comms")
        editor.findViewById<View>(R.id.customCategoryAppsRow)!!.performClick()
        settle()
        val picker = latestDialog()
        val recycler = picker.findViewById<RecyclerView>(R.id.visibilityList)!!
        fun layoutPicker() {
            recycler.measure(
                View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
            )
            recycler.layout(0, 0, 1000, 1000)
        }
        // Select Gmail and Fastmail (sorted alphabetically: Fastmail=0, Gmail=1, Signal=2).
        layoutPicker()
        (recycler.getChildAt(0) as CheckBox).performClick()
        settle()
        layoutPicker()
        (recycler.getChildAt(1) as CheckBox).performClick()
        settle()
        picker.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()

        editor.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()
        assertFalse(editor.isShowing)

        val created = prefs.customCategories.single()
        assertEquals("Comms", created.name)
        assertEquals(listOf(created.toAppCategory()), prefs.getAppCategoryOverrides("com.google.android.gm"))
        assertNull(prefs.getAppCategoryOverrides("org.thoughtcrime.securesms"))
        assertEquals(listOf(created.toAppCategory()), prefs.webLink("l1")?.categories)
        assertEquals("Comms", activity.findViewById<TextView>(R.id.customCategories).text.toString())
    }

    @Test
    fun appGroupDialogCreatesCustomCategoryInlineAndChecksIt() {
        val slack = makeApp("Slack", "com.slack", AppCategory.COMMUNICATION)
        val activity = homeWith(listOf(slack))
        // Open drawer and expand Messages category.
        activity.findViewById<ViewGroup>(R.id.homeDock).getChildAt(0).performClick()
        settle()
        setApps(activity, listOf(slack))
        val appList = activity.findViewById<RecyclerView>(R.id.appList)
        appList.getChildAt(0).performClick()
        settle()

        // Long-press Slack -> Group.
        val appRow = appList.getChildAt(1)
        appRow.findViewById<View>(R.id.appTitle).performLongClick()
        settle()
        appRow.findViewById<View>(R.id.appCategory).performClick()
        settle()

        val groupDialog = latestDialog()
        groupDialog.findViewById<View>(R.id.addCustomCategoryButton)!!.performClick()
        settle()
        val newCatDialog = latestDialog()
        newCatDialog.findViewById<EditText>(R.id.customCategoryName)!!.setText("In-Between")
        newCatDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()

        val created = prefs.customCategories.single()
        val groupList = groupDialog.findViewById<ViewGroup>(R.id.groupList)!!
        val firstRow = groupList.getChildAt(0) as CheckBox
        assertEquals("In-Between", firstRow.text.toString())
        assertTrue(firstRow.isChecked)

        groupDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()
        val savedOverrides = prefs.getAppCategoryOverrides("com.slack")!!
        assertTrue(created.toAppCategory() in savedOverrides)
    }

    @Test
    fun webLinkEditorCreatesCustomCategoryInline() {
        val activity = activityRule.buildMainActivity()
        settle()
        WebLinkEditor.show(activity, prefs, address = "https://hey.com") {}
        settle()
        val linkDialog = latestDialog()
        linkDialog.findViewById<View>(R.id.addCustomCategoryButton)!!.performClick()
        settle()
        val newCatDialog = latestDialog()
        newCatDialog.findViewById<EditText>(R.id.customCategoryName)!!.setText("Inbox")
        newCatDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()
        linkDialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()

        val created = prefs.customCategories.single()
        assertEquals(listOf(created.toAppCategory()), prefs.webLinks.single().categories)
    }

    @Test
    fun customCategoryWorksAsDockFolderAndCanBeDeletedFromCategoryMenu() {
        val comms = CustomCategory(id = "CUSTOM_comms", name = "Comms", glyph = ShortcutGlyph.CHAT)
        prefs.saveCustomCategory(comms)
        val cat = comms.toAppCategory()
        prefs.homeShortcuts = listOf(HomeShortcut.appDrawer(), HomeShortcut.folder(cat))
        val hybrid = makeApp("Hybrid", "com.example.hybrid", cat)
        prefs.setAppCategoryOverrides("com.example.hybrid", listOf(cat))

        val activity = homeWith(listOf(hybrid))
        val folderButton = activity.findViewById<ViewGroup>(R.id.homeDock).getChildAt(1)
        assertEquals("Comms, folder", folderButton.contentDescription)

        folderButton.performClick()
        settle()
        val folder = activity.findViewById<HomeFolderView>(R.id.homeFolder)
        assertEquals("Comms", (folder.getChildAt(0) as TextView).text.toString())
        assertEquals("Hybrid", (folder.getChildAt(1) as TextView).text.toString())

        // Long-press the custom category in the drawer and delete it.
        activity.findViewById<ViewGroup>(R.id.homeDock).getChildAt(0).performClick()
        settle()
        setApps(activity, listOf(hybrid))
        activity.findViewById<RecyclerView>(R.id.appList).getChildAt(0).performLongClick()
        settle()

        val menu = latestDialog()
        val labels = (0 until menu.listView.count).map { menu.listView.getItemAtPosition(it).toString() }
        assertTrue(activity.getString(R.string.edit_category) in labels)
        val deleteIdx = labels.indexOf(activity.getString(R.string.delete_category))
        assertTrue(deleteIdx >= 0)
        menu.listView.performItemClick(null, deleteIdx, deleteIdx.toLong())
        settle()

        // Confirm deletion.
        latestDialog().getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()

        assertTrue(prefs.customCategories.isEmpty())
        assertNull(prefs.getAppCategoryOverrides("com.example.hybrid"))
        assertEquals(listOf(HomeShortcut.appDrawer()), prefs.homeShortcuts)
    }

    private fun homeWith(apps: List<AppModel>): MainActivity {
        val activity = activityRule.buildMainActivity()
        settle()
        setApps(activity, apps)
        return activity
    }

    private fun openSettingsWith(apps: List<AppModel>): MainActivity {
        val activity = activityRule.buildMainActivity()
        settle()
        activity.findNavController(R.id.nav_host_fragment).navigate(R.id.action_mainFragment_to_settingsFragment)
        settle()
        setApps(activity, apps)
        return activity
    }

    private fun setApps(activity: MainActivity, apps: List<AppModel>) {
        ViewModelProvider(activity)[MainViewModel::class.java].appList.value = apps.toMutableList()
        settle()
    }

    private fun makeApp(name: String, pkg: String, category: AppCategory) = AppModel.App(
        appLabel = name,
        key = null,
        appPackage = pkg,
        activityClassName = "Main",
        user = Process.myUserHandle(),
        category = category,
    )

    private fun latestDialog() = ShadowDialog.getLatestDialog() as AlertDialog

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600))
}

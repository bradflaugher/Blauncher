package app.olauncher.ui

import android.app.Application
import android.os.Looper
import android.os.Process
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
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
import app.olauncher.data.DockIconSource
import app.olauncher.data.DockSpacing
import app.olauncher.data.HomeFolder
import app.olauncher.data.HomeShortcut
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.helper.SmartOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowDialog
import java.time.Duration

/** Folder buttons in the Home dock, from adding one to opening the rest of its category. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class HomeFolderUiTest {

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
    fun aFolderButtonOpensAndClosesItsApps() {
        prefs.homeShortcuts = listOf(AGENTS)
        val activity = homeWith(agents(5) + makeApp("Signal", AppCategory.COMMUNICATION))
        assertFalse(isOpen(activity))
        val button = button(activity, 0)
        assertEquals("Agents, folder", button.contentDescription)

        button.performClick()
        settle()
        assertTrue(isOpen(activity))
        assertEquals(listOf("Agents", "Agent 1", "Agent 2", "Agent 3", "Agent 4", "Agent 5"), texts(activity))
        assertEquals(1f, folder(activity).alpha)

        button.performClick()
        settle()
        assertFalse(isOpen(activity))
        assertEquals(1f, activity.findViewById<View>(R.id.widgetScroll).alpha)
    }

    @Test
    fun anotherFolderTakesOverAndBackOrATapBesideItCloses() {
        prefs.homeShortcuts = listOf(AGENTS, HomeShortcut.folder(AppCategory.COMMUNICATION), HomeShortcut.appDrawer())
        val activity = homeWith(agents(2) + makeApp("Signal", AppCategory.COMMUNICATION))
        button(activity, 0).performClick()
        settle()
        assertTrue(button(activity, 2).alpha < 1f)
        // The second is tapped while the first is still opening, too.
        button(activity, 1).performClick()
        settle()
        assertEquals("Signal", texts(activity)[1])
        assertTrue(isOpen(activity))

        activity.onBackPressedDispatcher.onBackPressed()
        settle()
        assertFalse(isOpen(activity))
        assertEquals(1f, button(activity, 2).alpha)

        button(activity, 0).performClick()
        settle()
        activity.findViewById<View>(R.id.folderLayer).performClick()
        button(activity, 1).performClick()
        settle()
        assertTrue(isOpen(activity))
        assertEquals("Signal", texts(activity)[1])
    }

    @Test
    fun appsAreInTheDrawersUsageOrder() {
        prefs.homeShortcuts = listOf(AGENTS)
        val apps = agents(3)
        val activity = homeWith(apps)
        repeat(3) { SmartOrder.recordAppLaunch(prefs, apps[2].identityKey) }
        SmartOrder.recordAppLaunch(prefs, apps[1].identityKey)
        ViewModelProvider(activity)[MainViewModel::class.java].refreshAppOrder()
        settle()
        button(activity, 0).performClick()
        settle()
        assertEquals(listOf("Agents", "Agent 3", "Agent 2", "Agent 1"), texts(activity))
    }

    @Test
    fun aListThatArrivesWhileACategoryOpensDoesNotLoseItsPlace() {
        val activity = homeWith(agents(3) + makeApp("Signal", AppCategory.COMMUNICATION))
        val adapter = activity.findViewById<RecyclerView>(R.id.appList).adapter as AppDrawerAdapter
        val shown = mutableListOf<Int>()

        adapter.openGroup(AppCategory.COMMUNICATION, shown::add)
        // Overtakes the list above before it is committed.
        adapter.setAppList((agents(4) + makeApp("Signal", AppCategory.COMMUNICATION)).toMutableList())
        settle()

        val header = adapter.currentList.indexOfFirst {
            it is AppModel.GroupHeader && it.category == AppCategory.COMMUNICATION
        }
        assertEquals(listOf(header), shown)
    }

    @Test
    fun aHugeCategoryEndsInAMoreRowThatOpensItInTheDrawer() {
        prefs.homeShortcuts = listOf(AGENTS.copy(folder = HomeFolder(AppCategory.AI_AGENTS, maxApps = 3)))
        val activity = homeWith(agents(100))
        button(activity, 0).performClick()
        settle()
        assertEquals(listOf("Agents", "Agent 1", "Agent 2", "Agent 3", "+ 97 more"), texts(activity))

        // Unsent search text would narrow the drawer to its matches; it comes back afterwards.
        val search = activity.findViewById<EditText>(R.id.searchInput)
        search.setText("weather tomorrow")
        folder(activity).run { getChildAt(childCount - 1) }.performClick()
        settle()
        setApps(activity, agents(100))
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.sheet).visibility)
        assertFalse(isOpen(activity))
        assertEquals("", search.text.toString())
        val rows = (activity.findViewById<RecyclerView>(R.id.appList).adapter as AppDrawerAdapter).currentList
        assertTrue((rows.first() as AppModel.GroupHeader).expanded)
        assertEquals("Agent 1", rows[1].appLabel)

        activity.onBackPressedDispatcher.onBackPressed()
        settle()
        assertEquals("weather tomorrow", search.text.toString())
    }

    @Test
    fun aNewerSearchReplacesTheOneAFolderSetAside() {
        prefs.homeShortcuts = listOf(AGENTS)
        val activity = homeWith(agents(5))
        val search = activity.findViewById<EditText>(R.id.searchInput)
        search.setText("weather tomorrow")
        button(activity, 0).performClick()
        settle()
        folder(activity).getChildAt(0).performClick()
        settle()
        search.setText("trains")
        search.text.clear()
        activity.onBackPressedDispatcher.onBackPressed()
        settle()
        assertEquals("", search.text.toString())
    }

    @Test
    @Config(qualifiers = "w360dp-h480dp-xhdpi")
    fun aSmallScreenListsWhatFits() {
        prefs.homeShortcuts = listOf(AGENTS.copy(folder = HomeFolder(AppCategory.AI_AGENTS, HomeFolder.MAX_APPS)))
        val activity = homeWith(agents(12))
        button(activity, 0).performClick()
        settle()
        val listed = texts(activity)
        assertTrue(listed.toString(), listed.size in 3..10)
        assertEquals("+ ${12 - (listed.size - 2)} more", listed.last())
        assertTrue(folder(activity).top >= 0)
        assertTrue(activity.findViewById<View>(R.id.folderLayer).bottom <= activity.findViewById<View>(R.id.homeDock).top)
    }

    @Test
    fun holdingAnAppEditsTheFolder() {
        prefs.homeShortcuts = listOf(AGENTS)
        val activity = homeWith(agents(5))
        button(activity, 0).performClick()
        settle()
        folder(activity).getChildAt(1).performLongClick()
        settle()
        assertFalse(isOpen(activity))
        val dialog = latestDialog()
        dialog.findViewById<EditText>(R.id.dockLabelInput)!!.setText("Robots")
        repeat(6) { dialog.findViewById<View>(R.id.folderFewer)!!.performClick() }

        // Tapping apps numbers them in the order they should come first.
        dialog.findViewById<View>(R.id.folderOrderRow)!!.performClick()
        settle()
        val order = latestDialog()
        listOf(4, 1).forEach { order.listView.run { performItemClick(null, it, it.toLong()) } }
        order.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        settle()

        assertEquals(2, prefs.homeShortcuts.single().folder?.maxApps)
        button(activity, 0).performClick()
        settle()
        assertEquals(listOf("Robots", "Agent 5", "Agent 2", "+ 3 more"), texts(activity))
    }

    @Test
    fun aCategoryIsAddedAndRemovedFromItsMenuInTheDrawer() {
        prefs.homeShortcuts = listOf(HomeShortcut.appDrawer())
        val activity = homeWith(agents(5))
        button(activity, 0).performClick()
        settle()
        setApps(activity, agents(5))
        fun chooseFirstAction() {
            activity.findViewById<RecyclerView>(R.id.appList).getChildAt(0).performLongClick()
            settle()
            latestDialog().listView.performItemClick(null, 0, 0)
            settle()
            setApps(activity, agents(5))
        }
        chooseFirstAction()
        assertEquals(AppCategory.AI_AGENTS, prefs.homeShortcuts.last().folder?.category)
        assertEquals("Agents, folder", button(activity, 1).contentDescription)
        chooseFirstAction()
        assertEquals(listOf(HomeShortcut.appDrawer()), prefs.homeShortcuts)
        assertEquals(1, activity.findViewById<ViewGroup>(R.id.homeDock).childCount)
    }

    @Test
    fun aDockButtonBecomesAFolderAndBack() {
        val slot = HomeShortcut.defaultPasswordSlot(packageName = "pkg.Vault").copy(label = "Vault")
        prefs.homeShortcuts = listOf(AGENTS, slot)
        val activity = homeWith(agents(5))
        activity.findNavController(R.id.nav_host_fragment).navigate(R.id.action_mainFragment_to_settingsFragment)
        settle()
        fun edit(target: Int, category: AppCategory? = null, url: String? = null) {
            DockShortcutEditor.show(activity, prefs, prefs.homeShortcuts[1], { agents(5) }, { _, _ -> }) {}
            settle()
            val dialog = latestDialog()
            dialog.findViewById<View>(R.id.dockTargetRow)!!.performClick()
            settle()
            latestDialog().listView.performItemClick(null, target, target.toLong())
            settle()
            category?.let { latestDialog().listView.performItemClick(null, AppCategory.entries.indexOf(it), 0) }
            settle()
            url?.let { dialog.findViewById<EditText>(R.id.dockUrlInput)!!.setText(it) }
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            settle()
        }
        edit(target = 2, category = AppCategory.NEWS)
        assertEquals(HomeShortcut.folder(AppCategory.NEWS).copy(id = slot.id), prefs.homeShortcuts[1])

        edit(target = 3, url = "https://example.com")
        val link = prefs.homeShortcuts[1]
        assertEquals(ShortcutKind.WEB_LINK, link.kind)
        assertEquals(null, link.folder)
        assertEquals(DockIconSource.GLYPH, link.iconSource)
        assertEquals(AGENTS, prefs.homeShortcuts[0])
    }

    @Test
    fun refreshingHomeWhileRightFolderIsOpenDoesNotFlashLeft() {
        val rightFolder = HomeShortcut.folder(AppCategory.COMMUNICATION)
        prefs.homeShortcuts = listOf(HomeShortcut.appDrawer(), AGENTS, rightFolder)
        val activity = homeWith(agents(2) + makeApp("Signal", AppCategory.COMMUNICATION))
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]

        val initialButton = button(activity, 2)
        initialButton.performClick()
        settle()

        val folderView = folder(activity)
        val openTranslationX = folderView.translationX
        val openPivotX = folderView.pivotX
        assertTrue("Expected right folder shifted right, was $openTranslationX", openTranslationX > 0f)
        assertTrue("Expected right folder pivot right of center, was $openPivotX", openPivotX > folderView.width / 2f)

        // Unchanged dock refresh should keep the exact button views and folder position.
        viewModel.refreshHome()
        assertTrue(button(activity, 2) === initialButton)
        assertEquals(openTranslationX, folderView.translationX)
        assertEquals(openPivotX, folderView.pivotX)

        // Even when the dock actually rebuilds, unlaid-out buttons (left == 0) must not flip
        // the open folder to the left side for a frame before the next layout pass.
        prefs.dockIconSpacing = DockSpacing.SPREAD
        viewModel.refreshHome()
        assertTrue(
            "Folder must not flash to the left before dock lays out, was ${folderView.translationX}",
            folderView.translationX > 0f,
        )
        assertTrue(
            "Folder pivot must not snap to 0 before dock lays out, was ${folderView.pivotX}",
            folderView.pivotX > folderView.width / 2f,
        )

        settle()
        assertTrue(isOpen(activity))
        assertTrue(folderView.translationX > 0f)
        assertTrue(folderView.pivotX > folderView.width / 2f)
    }

    @Test
    fun appListArrivingMidOpenDoesNotRebuildFolderUntilAnimationEnds() {
        prefs.homeShortcuts = listOf(AGENTS)
        val activity = homeWith(agents(2))
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]

        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        try {
            button(activity, 0).performClick()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            assertTrue(isOpen(activity))
            assertEquals(listOf("Agents", "Agent 1", "Agent 2"), texts(activity))

            // An async app list refresh arriving mid-open is deferred until the open animation lands.
            viewModel.appList.value = agents(5)
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            assertEquals(listOf("Agents", "Agent 1", "Agent 2"), texts(activity))

            settle()
            assertEquals(listOf("Agents", "Agent 1", "Agent 2", "Agent 3", "Agent 4", "Agent 5"), texts(activity))
        } finally {
            ShadowChoreographer.reset()
        }
    }

    @Test
    fun closingOrSwitchingFolderMidOpenDropsDeferredAppListUpdate() {
        val chat = HomeShortcut.folder(AppCategory.COMMUNICATION)
        prefs.homeShortcuts = listOf(AGENTS, chat)
        val activity = homeWith(agents(2) + makeApp("Signal", AppCategory.COMMUNICATION))
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]

        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(Duration.ofMillis(16))
        try {
            // Close mid-open with a deferred update queued: closing drops it.
            button(activity, 0).performClick()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            viewModel.appList.value = agents(4) + makeApp("Signal", AppCategory.COMMUNICATION)
            activity.onBackPressedDispatcher.onBackPressed()
            settle()
            assertFalse(isOpen(activity))

            // Switch to another folder mid-open with a deferred update queued: the second folder wins.
            button(activity, 0).performClick()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(50))
            viewModel.appList.value = agents(5) + makeApp("Signal", AppCategory.COMMUNICATION)
            button(activity, 1).performClick()
            settle()
            assertTrue(isOpen(activity))
            assertEquals(listOf("Messages", "Signal"), texts(activity))
        } finally {
            ShadowChoreographer.reset()
        }
    }

    @Test
    fun editingCustomCategoryIconRefreshesDockFolderButton() {
        val custom = CustomCategory(id = "CUSTOM_work", name = "Work", glyph = ShortcutGlyph.BRIEFCASE)
        prefs.customCategories = listOf(custom)
        prefs.homeShortcuts = listOf(HomeShortcut.folder(custom.toAppCategory()))
        val activity = homeWith(agents(1))
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]

        val beforeButton = button(activity, 0) as ImageView
        assertEquals(ShortcutGlyph.BRIEFCASE.icon, shadowOf(beforeButton.drawable).createdFromResId)

        // Icon-only edit keeps the same category id and name, so the dock signature must include iconRes.
        prefs.customCategories = listOf(custom.copy(glyph = ShortcutGlyph.ROCKET))
        viewModel.refreshHome()
        settle()

        val afterButton = button(activity, 0) as ImageView
        assertEquals(ShortcutGlyph.ROCKET.icon, shadowOf(afterButton.drawable).createdFromResId)
    }

    private fun homeWith(apps: List<AppModel>): MainActivity {
        val activity = activityRule.buildMainActivity()
        settle()
        setApps(activity, apps)
        return activity
    }

    private fun setApps(activity: MainActivity, apps: List<AppModel>) {
        ViewModelProvider(activity)[MainViewModel::class.java].appList.value = apps.toMutableList()
        settle()
    }

    private fun button(activity: MainActivity, index: Int) =
        activity.findViewById<ViewGroup>(R.id.homeDock).getChildAt(index)

    private fun isOpen(activity: MainActivity) = activity.findViewById<View>(R.id.folderLayer).isVisible

    private fun folder(activity: MainActivity) = activity.findViewById<HomeFolderView>(R.id.homeFolder)

    private fun texts(activity: MainActivity) = folder(activity).run {
        (0 until childCount).map { (getChildAt(it) as TextView).text.toString() }
    }

    private fun latestDialog() = ShadowDialog.getLatestDialog() as AlertDialog

    private fun agents(count: Int) = (1..count).map { makeApp("Agent $it", AppCategory.AI_AGENTS) }

    private fun makeApp(name: String, category: AppCategory) = AppModel.App(
        appLabel = name,
        key = null,
        appPackage = "pkg." + name.replace(" ", ""),
        activityClassName = "Main",
        user = Process.myUserHandle(),
        category = category,
    )

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(600))

    private companion object {
        val AGENTS = HomeShortcut.folder(AppCategory.AI_AGENTS)
    }
}

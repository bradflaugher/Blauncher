package app.olauncher.ui

import android.app.Activity
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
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
import app.olauncher.data.Constants
import app.olauncher.data.DockIconSource
import app.olauncher.data.DockSpacing
import app.olauncher.data.HomeShortcut
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.helper.CustomSvgIcons
import app.olauncher.helper.Typefaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class HomeDockUiTest {

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setUp() {
        Prefs(app).apply {
            firstOpen = false
            launcherRestartTimestamp = System.currentTimeMillis()
            learnAllTips()
        }
    }

    @Test
    fun homeDockRendersZeroToFourRoundIconsWithNoTextBeneath() {
        // Default: 2 icon-only ImageViews (Apps & search + Password manager).
        val defaultActivity = activityRule.buildMainActivity()
        idle()
        val defaultDock = defaultActivity.findViewById<LinearLayout>(R.id.homeDock)
        assertEquals(View.VISIBLE, defaultDock.visibility)
        assertEquals(2, defaultDock.childCount)
        assertTrue((0 until defaultDock.childCount).all { defaultDock.getChildAt(it) is ImageView })

        // 0 buttons hides the dock completely.
        Prefs(app).homeShortcuts = emptyList()
        val emptyActivity = activityRule.buildMainActivity()
        idle()
        assertEquals(View.GONE, emptyActivity.findViewById<LinearLayout>(R.id.homeDock).visibility)

        // 5 buttons (with centered Search button) render 5 round icon-only ImageViews.
        Prefs(app).homeShortcuts = listOf(
            HomeShortcut(id = "bw", kind = ShortcutKind.APP, label = "Bitwarden", glyph = ShortcutGlyph.KEY, packageName = "com.x8bit.bitwarden"),
            HomeShortcut(id = "gem", kind = ShortcutKind.APP, label = "Gemini", glyph = ShortcutGlyph.GEMINI, packageName = "com.google.android.apps.bard"),
            HomeShortcut.appDrawer(),
            HomeShortcut(id = "agy", kind = ShortcutKind.SSH_LINK, label = "Antigravity", glyph = ShortcutGlyph.ANTIGRAVITY, url = "ssh://brad@omarchy/#antigravity"),
            HomeShortcut(id = "cam", kind = ShortcutKind.APP, label = "Camera", glyph = ShortcutGlyph.CAMERA, packageName = "com.android.camera2"),
        )
        val fiveActivity = activityRule.buildMainActivity()
        idle()
        val fiveDock = fiveActivity.findViewById<LinearLayout>(R.id.homeDock)
        assertEquals(View.VISIBLE, fiveDock.visibility)
        assertEquals(5, fiveDock.childCount)
        assertTrue((0 until fiveDock.childCount).all { fiveDock.getChildAt(it) is ImageView })
    }

    @Test
    fun tappingSshAndWebDockButtonsLaunchesExpectedIntents() {
        Prefs(app).homeShortcuts = listOf(
            HomeShortcut.appDrawer(),
            HomeShortcut(
                id = "agy",
                kind = ShortcutKind.SSH_LINK,
                label = "Antigravity",
                glyph = ShortcutGlyph.ANTIGRAVITY,
                url = "ssh://brad@omarchy/#antigravity",
            ),
            HomeShortcut(
                id = "web",
                kind = ShortcutKind.WEB_LINK,
                label = "Claude",
                glyph = ShortcutGlyph.CLAUDE,
                url = "https://claude.ai",
            ),
        )
        val activity = activityRule.buildMainActivity()
        idle()
        val dock = activity.findViewById<LinearLayout>(R.id.homeDock)

        // Tap SSH button -> ACTION_VIEW ssh://brad@omarchy/#antigravity
        dock.getChildAt(1).performClick()
        idle()
        val sshIntent = shadowOf(activity).nextStartedActivity
        assertNotNull(sshIntent)
        assertEquals(Intent.ACTION_VIEW, sshIntent.action)
        assertEquals("ssh://brad@omarchy/#antigravity", sshIntent.dataString)

        // Tap Web button -> ACTION_VIEW https://claude.ai
        dock.getChildAt(2).performClick()
        idle()
        val webIntent = shadowOf(activity).nextStartedActivity
        assertNotNull(webIntent)
        assertEquals(Intent.ACTION_VIEW, webIntent.action)
        assertEquals("https://claude.ai", webIntent.dataString)
    }

    @Test
    fun openDrawerShowsOnlyComboSearchWithoutPersistentPasswordButton() {
        val activity = activityRule.buildMainActivity()
        idle()
        val dock = activity.findViewById<LinearLayout>(R.id.homeDock)

        dock.getChildAt(0).performClick()
        settle()

        val sheet = activity.findViewById<View>(R.id.sheet)
        assertEquals(View.VISIBLE, sheet.visibility)
        assertEquals(0f, sheet.translationY)
        // Search row only contains searchBar + searchSend (no persistent key button).
        val searchRow = activity.findViewById<LinearLayout>(R.id.searchRow)
        assertEquals(2, searchRow.childCount)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.searchSend).visibility)
        assertNull(searchRow.findViewById<View>(R.id.homeDock))
    }

    @Test
    fun homeDateIsCenteredAndBold() {
        val activity = activityRule.buildMainActivity()
        idle()

        val dateView = activity.findViewById<TextView>(R.id.date)
        assertEquals(View.VISIBLE, dateView.visibility)
        assertEquals(Gravity.CENTER_HORIZONTAL, dateView.gravity and Gravity.HORIZONTAL_GRAVITY_MASK)
        assertEquals(Typefaces.MEDIUM, dateView.typeface)
    }

    @Test
    fun settingsHomeDockAndWidgetTogglesUpdatePrefs() {
        val activity = activityRule.buildMainActivity()
        idle()
        activity.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()

        val iconSpacingView = activity.findViewById<TextView>(R.id.dockIconSpacing)
        assertEquals(activity.getString(R.string.dock_spacing_balanced), iconSpacingView.text.toString())
        iconSpacingView.performClick()
        idle()
        assertEquals(DockSpacing.SPREAD, Prefs(app).dockIconSpacing)
        assertEquals(activity.getString(R.string.dock_spacing_spread), iconSpacingView.text.toString())
        iconSpacingView.performClick()
        idle()
        assertEquals(DockSpacing.COMPACT, Prefs(app).dockIconSpacing)
        assertEquals(activity.getString(R.string.dock_spacing_compact), iconSpacingView.text.toString())

        val dateWidget = activity.findViewById<TextView>(R.id.dateWidgetToggle)
        assertEquals(activity.getString(R.string.on), dateWidget.text.toString())
        dateWidget.performClick()
        idle()
        assertFalse(Prefs(app).showDateWidget)
        assertEquals(activity.getString(R.string.off), dateWidget.text.toString())

        val widgetMono = activity.findViewById<TextView>(R.id.widgetsMonochrome)
        assertEquals(activity.getString(R.string.on), widgetMono.text.toString())
        widgetMono.performClick()
        idle()
        assertFalse(Prefs(app).widgetsMonochrome)
        assertEquals(activity.getString(R.string.off), widgetMono.text.toString())
    }

    @Test
    fun settingsSearchAndJumpChipsFilterCleanly() {
        val activity = activityRule.buildMainActivity()
        idle()
        activity.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()

        // Jump-to-section strip shows all 8 section chips in order.
        val jumpChips = activity.findViewById<LinearLayout>(R.id.settingsJumpChips)
        assertEquals(8, jumpChips.childCount)
        assertEquals(
            listOf(
                activity.getString(R.string.home_dock),
                activity.getString(R.string.home_widgets),
                activity.getString(R.string.gestures),
                activity.getString(R.string.drawer_and_search_short),
                activity.getString(R.string.web_links),
                activity.getString(R.string.display),
                activity.getString(R.string.parent_lock),
                activity.getString(R.string.settings_about_chip),
            ),
            (0 until jumpChips.childCount).map { (jumpChips.getChildAt(it) as TextView).text.toString() },
        )

        // Searching "spacing" keeps Home dock visible and hides unrelated cards.
        val searchInput = activity.findViewById<EditText>(R.id.settingsSearchInput)
        searchInput.setText("spacing")
        idle()

        assertEquals(View.GONE, activity.findViewById<View>(R.id.settingsJumpScroll).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.settingsSearchClear).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.homeDockSettings).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.widgetSettings).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.gesturesCard).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.displayCard).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.aboutCard).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.settingsSearchEmpty).visibility)

        // Searching "text size" keeps only the Display card visible.
        searchInput.setText("text size")
        idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.displayCard).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.homeDockSettings).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.widgetSettings).visibility)

        // Searching "kids" finds the parent lock.
        searchInput.setText("kids")
        idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.parentLockSettings).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.homeDockSettings).visibility)

        // Unmatched query shows empty state.
        searchInput.setText("zzzznotasetting")
        idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.settingsSearchEmpty).visibility)

        // Clearing restores everything.
        activity.findViewById<View>(R.id.settingsSearchClear).performClick()
        idle()
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.settingsJumpScroll).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.gesturesCard).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.displayCard).visibility)
        assertEquals(View.GONE, activity.findViewById<View>(R.id.settingsSearchEmpty).visibility)
    }

    @Test
    fun swipeUpBoundToAppDrawerOpensDrawerSheet() {
        Prefs(app).apply {
            swipeUpEnabled = true
            appPackageSwipeUp = Constants.SWIPE_APP_DRAWER_PACKAGE
            appNameSwipeUp = app.getString(R.string.swipe_choose_drawer)
            homeShortcuts = emptyList()
        }
        val activity = activityRule.buildMainActivity()
        idle()

        val mainLayout = activity.findViewById<View>(R.id.mainLayout)
        val downTime = SystemClock.uptimeMillis()
        mainLayout.dispatchTouchEvent(MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, 200f, 700f, 0))
        mainLayout.dispatchTouchEvent(MotionEvent.obtain(downTime, downTime + 20, MotionEvent.ACTION_MOVE, 200f, 500f, 0))
        mainLayout.dispatchTouchEvent(MotionEvent.obtain(downTime, downTime + 40, MotionEvent.ACTION_MOVE, 200f, 300f, 0))
        mainLayout.dispatchTouchEvent(MotionEvent.obtain(downTime, downTime + 60, MotionEvent.ACTION_UP, 200f, 150f, 0))
        settle()

        val sheet = activity.findViewById<View>(R.id.sheet)
        assertEquals(View.VISIBLE, sheet.visibility)
        assertEquals(0f, sheet.translationY)
    }

    @Test
    fun dockSpacingPresetsWidenGapsFromCompactToBalancedToSpread() {
        val fiveShortcuts = listOf(
            HomeShortcut(id = "1", kind = ShortcutKind.APP, label = "A", glyph = ShortcutGlyph.KEY, packageName = "a.pkg"),
            HomeShortcut(id = "2", kind = ShortcutKind.APP, label = "B", glyph = ShortcutGlyph.GEMINI, packageName = "b.pkg"),
            HomeShortcut.appDrawer(id = "3"),
            HomeShortcut(id = "4", kind = ShortcutKind.APP, label = "D", glyph = ShortcutGlyph.CHATGPT, packageName = "d.pkg"),
            HomeShortcut(id = "5", kind = ShortcutKind.SSH_LINK, label = "E", glyph = ShortcutGlyph.ANTIGRAVITY, url = "ssh://user@box"),
        )
        fun gapFor(spacing: DockSpacing): Int {
            Prefs(app).apply {
                homeShortcuts = fiveShortcuts
                dockIconSpacing = spacing
            }
            val activity = activityRule.buildMainActivity()
            idle()
            val dock = activity.findViewById<LinearLayout>(R.id.homeDock)
            val second = dock.getChildAt(1).layoutParams as LinearLayout.LayoutParams
            return second.marginStart
        }

        val compactGap = gapFor(DockSpacing.COMPACT)
        val balancedGap = gapFor(DockSpacing.BALANCED)
        val spreadGap = gapFor(DockSpacing.SPREAD)
        assertTrue("Expected Balanced ($balancedGap) > Compact ($compactGap)", balancedGap > compactGap)
        assertTrue("Expected Spread ($spreadGap) > Balanced ($balancedGap)", spreadGap > balancedGap)
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp-mdpi")
    fun sixDockButtonsFitWithinNarrow320dpWindowWithoutClipping() {
        val sixShortcuts = listOf(
            HomeShortcut(id = "1", kind = ShortcutKind.APP, label = "A", glyph = ShortcutGlyph.KEY, packageName = "a.pkg"),
            HomeShortcut(id = "2", kind = ShortcutKind.APP, label = "B", glyph = ShortcutGlyph.GEMINI, packageName = "b.pkg"),
            HomeShortcut.appDrawer(id = "3"),
            HomeShortcut(id = "4", kind = ShortcutKind.SSH_LINK, label = "D", glyph = ShortcutGlyph.ANTIGRAVITY, url = "ssh://brad@box"),
            HomeShortcut(id = "5", kind = ShortcutKind.APP, label = "E", glyph = ShortcutGlyph.MAIL, packageName = "e.pkg"),
            HomeShortcut(id = "6", kind = ShortcutKind.APP, label = "F", glyph = ShortcutGlyph.CAMERA, packageName = "f.pkg"),
        )
        DockSpacing.entries.forEach { spacing ->
            Prefs(app).apply {
                homeShortcuts = sixShortcuts
                dockIconSpacing = spacing
            }
            val activity = activityRule.buildMainActivity()
            idle()

            val dock = activity.findViewById<LinearLayout>(R.id.homeDock)
            assertEquals(6, dock.childCount)
            var totalUsedPx = 0
            for (i in 0 until dock.childCount) {
                val child = dock.getChildAt(i)
                val lp = child.layoutParams as LinearLayout.LayoutParams
                totalUsedPx += lp.width + lp.marginStart + lp.marginEnd
                assertTrue("Button $i width should stay positive ($spacing)", lp.width > 0)
            }
            assertTrue(
                "Expected 6 buttons ($totalUsedPx px) to fit inside ${dock.width} px dock ($spacing)",
                totalUsedPx <= dock.width,
            )
        }
    }

    @Test
    fun selectingAppForDockPreservesExplicitCustomIcon() {
        val viewModel = MainViewModel(app)
        val existing = HomeShortcut(
            id = "custom-slot",
            kind = ShortcutKind.APP,
            label = "Old",
            glyph = ShortcutGlyph.ANTIGRAVITY,
            iconSource = DockIconSource.GLYPH,
            packageName = "com.old.app",
        )
        Prefs(app).homeShortcuts = listOf(existing)
        viewModel.pendingDockDraft = existing
        viewModel.pendingDockCustomIcon = true

        viewModel.selectedApp(
            AppModel.App(
                appLabel = "Calendar",
                key = null,
                appPackage = "com.google.android.calendar",
                activityClassName = null,
                isNew = false,
                user = Process.myUserHandle(),
                category = AppCategory.TOOLS,
            ),
            Constants.FLAG_SET_DOCK_SHORTCUT,
        )

        val saved = Prefs(app).homeShortcuts.first { it.id == "custom-slot" }
        assertEquals("com.google.android.calendar", saved.packageName)
        assertEquals(ShortcutGlyph.ANTIGRAVITY, saved.glyph)
        assertEquals(DockIconSource.GLYPH, saved.iconSource)

        // When no explicit icon was chosen, picking an app applies the smart suggestion.
        val freshDraft = HomeShortcut.appDrawer(id = "auto-slot")
        viewModel.pendingDockDraft = freshDraft
        viewModel.pendingDockCustomIcon = false
        viewModel.selectedApp(
            AppModel.App(
                appLabel = "Calendar",
                key = null,
                appPackage = "com.google.android.calendar",
                activityClassName = null,
                isNew = false,
                user = Process.myUserHandle(),
                category = AppCategory.TOOLS,
            ),
            Constants.FLAG_SET_DOCK_SHORTCUT,
        )
        val autoSaved = Prefs(app).homeShortcuts.first { it.id == "auto-slot" }
        assertEquals("com.google.android.calendar", autoSaved.packageName)
        assertEquals(ShortcutGlyph.GOOGLECALENDAR, autoSaved.glyph)
    }

    @Test
    fun dockShortcutEditorPreservesCustomSvgOnNonAppShortcuts() {
        val svg = """<svg viewBox="0 0 24 24"><circle cx="12" cy="12" r="8"/></svg>"""
        val customIcon = CustomSvgIcons.save(app, svg, "Badge")!!
        val cases = listOf(
            HomeShortcut(
                id = "drawer-svg",
                kind = ShortcutKind.APP_DRAWER,
                label = "Search",
                glyph = ShortcutGlyph.SEARCH,
                iconSource = DockIconSource.CUSTOM_SVG,
                customIconId = customIcon.id,
            ),
            HomeShortcut(
                id = "web-svg",
                kind = ShortcutKind.WEB_LINK,
                label = "Docs",
                glyph = ShortcutGlyph.GLOBE,
                iconSource = DockIconSource.CUSTOM_SVG,
                customIconId = customIcon.id,
                url = "https://example.com",
            ),
            HomeShortcut(
                id = "ssh-svg",
                kind = ShortcutKind.SSH_LINK,
                label = "Box",
                glyph = ShortcutGlyph.SSH,
                iconSource = DockIconSource.CUSTOM_SVG,
                customIconId = customIcon.id,
                url = "ssh://user@host",
            ),
        )
        Prefs(app).homeShortcuts = cases
        val activity = activityRule.buildMainActivity()
        idle()

        cases.forEach { shortcut ->
            DockShortcutEditor.show(
                context = activity,
                prefs = Prefs(app),
                existing = shortcut,
                apps = { emptyList() },
                onPickApp = { _, _ -> },
                onSaved = {},
            )
            idle()
            val dialog = org.robolectric.shadows.ShadowAlertDialog.getLatestDialog() as AlertDialog
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            idle()

            val saved = Prefs(app).homeShortcuts.first { it.id == shortcut.id }
            assertEquals(DockIconSource.CUSTOM_SVG, saved.iconSource)
            assertEquals(customIcon.id, saved.customIconId)
        }
        CustomSvgIcons.delete(app, customIcon.id)
    }

    @Test
    fun reconfigureWidgetResultClearsWidgetBindingFlag() {
        val activity = activityRule.buildMainActivity()
        idle()
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
        viewModel.isWidgetBinding = true

        activity.handleWidgetConfigureResult(MainActivity.REQUEST_RECONFIGURE_WIDGET, Activity.RESULT_CANCELED)

        assertFalse(viewModel.isWidgetBinding)
    }

    @Test
    fun pickingDrawerSshLinkForDockBindsSshShortcutKind() {
        val viewModel = MainViewModel(app)
        val draft = HomeShortcut.appDrawer(id = "dock-ssh-slot")
        viewModel.pendingDockDraft = draft
        viewModel.pendingDockCustomIcon = false

        val drawerSshLink = AppModel.Link(
            appLabel = "Antigravity",
            key = null,
            linkId = "ssh-1",
            url = "ssh://brad@omarchy/#antigravity",
            category = AppCategory.AI_AGENTS,
        )
        viewModel.selectedApp(drawerSshLink, Constants.FLAG_SET_DOCK_SHORTCUT)

        val saved = Prefs(app).homeShortcuts.first { it.id == "dock-ssh-slot" }
        assertEquals(ShortcutKind.SSH_LINK, saved.kind)
        assertEquals("ssh://brad@omarchy/#antigravity", saved.url)
        assertEquals(ShortcutGlyph.ANTIGRAVITY, saved.glyph)
    }

    @Test
    fun updatingAppIconReloadsDockButtonOnRefreshHome() {
        val pkg = "com.example.updatingapp"
        val user = Process.myUserHandle()
        val launcher = app.getSystemService(LauncherApps::class.java)
        val shadowLauncher = shadowOf(launcher)
        val activityInfo = ActivityInfo().apply {
            packageName = pkg
            name = "$pkg.Main"
            applicationInfo = ApplicationInfo().apply {
                packageName = pkg
                sourceDir = "/data/app/v1/base.apk"
                icon = 1
            }
        }
        val internalClass = Class.forName("android.content.pm.LauncherActivityInfoInternal")
        val internalCtor = internalClass.declaredConstructors.first { ActivityInfo::class.java in it.parameterTypes }
        internalCtor.isAccessible = true
        val internal = internalCtor.newInstance(*internalCtor.parameterTypes.map { type ->
            when (type) {
                ActivityInfo::class.java -> activityInfo
                android.os.UserHandle::class.java -> user
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                else -> null
            }
        }.toTypedArray())
        val launcherActivityInfo = org.robolectric.util.ReflectionHelpers.callConstructor(
            LauncherActivityInfo::class.java,
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(android.content.Context::class.java, app),
            org.robolectric.util.ReflectionHelpers.ClassParameter.from(internalClass, internal),
        )
        shadowLauncher.addEnabledPackage(user, pkg)
        shadowLauncher.addActivity(user, launcherActivityInfo)
        Prefs(app).homeShortcuts = listOf(
            HomeShortcut(
                id = "app-slot",
                kind = ShortcutKind.APP,
                label = "Updating App",
                glyph = ShortcutGlyph.GLOBE,
                iconSource = DockIconSource.APP_ICON_COLOR,
                packageName = pkg,
                activityClassName = "$pkg.Main",
                user = user.toString(),
            ),
        )
        val activity = activityRule.buildMainActivity()
        idle()
        val dock = activity.findViewById<LinearLayout>(R.id.homeDock)
        val beforeButton = dock.getChildAt(0)

        // Simulate an app update changing its APK sourceDir and icon resource.
        activityInfo.applicationInfo.sourceDir = "/data/app/v2/base.apk"
        activityInfo.applicationInfo.icon = 2
        ViewModelProvider(activity)[MainViewModel::class.java].refreshHome()
        idle()

        assertTrue("Expected dock button to rebuild after app update", dock.getChildAt(0) !== beforeButton)
    }

    @Test
    fun draggingDockHandleInSettingsReordersAndPersists() {
        val recycler = openSettingsDock()

        dragDockHandle(recycler, from = 0, to = 2)
        settle()
        assertEquals(listOf("b", "c", "a", "d"), Prefs(app).homeShortcuts.map { it.id })
        assertEquals(listOf("B", "C", "A", "D"), dockRowNames(recycler))

        // A second drag, upwards this time, must still work after the first one settled.
        dragDockHandle(recycler, from = 3, to = 0)
        settle()
        assertEquals(listOf("d", "b", "c", "a"), Prefs(app).homeShortcuts.map { it.id })
        assertEquals(listOf("D", "B", "C", "A"), dockRowNames(recycler))
    }

    @Test
    fun grabbingAnotherDockRowWhileTheLastOneSettlesKeepsDragging() {
        val recycler = openSettingsDock()

        dragDockHandle(recycler, from = 0, to = 1)
        // No settling: the dropped row is still animating into place.
        dragDockHandle(recycler, from = 3, to = 2, beforeRelease = { settle() })
        settle()

        assertEquals(listOf("b", "a", "d", "c"), Prefs(app).homeShortcuts.map { it.id })
        assertEquals(listOf("B", "A", "D", "C"), dockRowNames(recycler))
    }

    @Test
    fun tappingDockHandleNeitherReordersNorOpensTheEditor() {
        val recycler = openSettingsDock()

        dragDockHandle(recycler, from = 1, to = 1)
        settle()

        assertEquals(listOf("a", "b", "c", "d"), Prefs(app).homeShortcuts.map { it.id })
        assertNull(org.robolectric.shadows.ShadowAlertDialog.getLatestDialog())
    }

    private fun openSettingsDock(): RecyclerView {
        Prefs(app).homeShortcuts = listOf("a", "b", "c", "d").map {
            HomeShortcut(
                id = it,
                kind = ShortcutKind.WEB_LINK,
                label = it.uppercase(),
                glyph = ShortcutGlyph.GLOBE,
                url = "https://$it.example.com",
            )
        }
        val activity = activityRule.buildMainActivity()
        idle()
        activity.findNavController(R.id.nav_host_fragment).navigate(R.id.settingsFragment)
        settle()
        val recycler = activity.findViewById<RecyclerView>(R.id.dockShortcutRecycler)
        // Bring the rows on screen so the touches below land inside the scroll view.
        activity.findViewById<View>(R.id.scrollView).let { scroll ->
            val offset = Rect().also { (scroll as ViewGroup).offsetDescendantRectToMyCoords(recycler, it) }.top
            scroll.scrollTo(0, offset - 100)
        }
        idle()
        assertEquals(4, recycler.childCount)
        return recycler
    }

    private fun dockRowNames(recycler: RecyclerView) = (0 until recycler.childCount).map {
        recycler.getChildAt(it).contentDescription.toString().substringBefore(",")
    }

    /** Touches through the whole window, so every parent gets its usual chance to intercept. */
    private fun dragDockHandle(
        recycler: RecyclerView,
        from: Int,
        to: Int,
        beforeRelease: () -> Unit = {},
    ) {
        val root = recycler.rootView
        val row = recycler.findViewHolderForAdapterPosition(from)!!.itemView as ViewGroup
        val handle = row.getChildAt(0)
        val bounds = Rect(0, 0, handle.width, handle.height)
        (root as ViewGroup).offsetDescendantRectToMyCoords(handle, bounds)
        val x = bounds.exactCenterX()
        val startY = bounds.exactCenterY()
        val distance = (to - from) * row.height * 1.1f
        val downTime = SystemClock.uptimeMillis()
        fun send(action: Int, y: Float, at: Long) {
            val event = MotionEvent.obtain(downTime, downTime + at, action, x, y, 0)
            root.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, startY, 0)
        val steps = 20
        if (distance != 0f) {
            for (step in 1..steps) {
                send(MotionEvent.ACTION_MOVE, startY + distance * step / steps, step * 16L)
                // Lay out what the last swap moved, as the next frame would.
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
            }
        }
        beforeRelease()
        send(MotionEvent.ACTION_UP, startY + distance, (steps + 1) * 16L)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
}

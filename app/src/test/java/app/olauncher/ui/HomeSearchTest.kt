package app.olauncher.ui

import android.app.SearchManager
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.graphics.Rect
import android.view.InputDevice
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.os.SystemClock
import android.view.MotionEvent
import androidx.appcompat.app.AlertDialog
import androidx.recyclerview.widget.RecyclerView
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import app.olauncher.MainActivity
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Prefs
import app.olauncher.data.SearchEngine
import app.olauncher.helper.Typefaces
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
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast
import java.time.Duration

/**
 * Home and the app drawer are one surface: the search bar sits on a sheet of every app, swiping
 * up (or tapping the bar) lifts it, and typing narrows the apps below the bar. Matching apps open
 * with a tap, while enter always goes to the search engine, so an app is never opened by accident.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class HomeSearchTest {

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setUp() {
        Prefs(app).apply {
            firstOpen = false
            // Keep the periodic launcher restart from recreating the activity mid-test.
            launcherRestartTimestamp = System.currentTimeMillis()
        }
    }

    @Test
    fun matchingAppsAreListedBestFirst() {
        val activity = homeWithApps("Google Maps", "Maps", "Weather")

        type(activity, "maps")

        assertEquals(listOf("Maps", "Google Maps"), listedLabels(activity))
    }

    @Test
    fun textThatIsNoAppNameListsNothing() {
        val activity = homeWithApps("Maps", "Weather")

        type(activity, "maps of italy")

        assertEquals(emptyList<String>(), listedLabels(activity))
    }

    @Test
    fun withNothingTypedTheDrawerListsClosedCategories() {
        val activity = homeWithApps(
            "Maps" to AppCategory.TRAVEL, "Uber" to AppCategory.TRAVEL, "Spotify" to AppCategory.MEDIA,
        )

        type(activity, "maps")
        type(activity, "")

        assertEquals(listOf("Travel 2", "Video 1").sorted(), headerSummaries(activity).sorted())
        assertEquals(emptyList<String>(), listedLabels(activity))
    }

    @Test
    fun tappingACategoryOpensItAndAnotherSwitchesToThatOne() {
        val activity = openSheetWithApps(
            "Maps" to AppCategory.TRAVEL, "Uber" to AppCategory.TRAVEL, "Spotify" to AppCategory.MEDIA,
        )

        rowView(activity, headerPosition(activity, AppCategory.TRAVEL)).performClick()
        idle()
        assertEquals(listOf("Maps", "Uber"), listedLabels(activity))

        rowView(activity, headerPosition(activity, AppCategory.MEDIA)).performClick()
        idle()
        assertEquals(listOf("Spotify"), listedLabels(activity))

        // Tapping the open one closes it.
        rowView(activity, headerPosition(activity, AppCategory.MEDIA)).performClick()
        idle()
        assertEquals(emptyList<String>(), listedLabels(activity))
    }

    @Test
    fun theDrawerOpensWithEveryCategoryClosedEachTime() {
        val activity = openSheetWithApps("Maps" to AppCategory.TRAVEL)
        rowView(activity, headerPosition(activity, AppCategory.TRAVEL)).performClick()
        idle()
        assertEquals(listOf("Maps"), listedLabels(activity))

        activity.onBackPressedDispatcher.onBackPressed()
        settle()

        assertEquals(emptyList<String>(), listedLabels(activity))
    }

    @Test
    fun enterSearchesTheWebEvenWhenAnAppMatches() {
        val activity = homeWithApps("Weather")

        type(activity, "weather")
        activity.findViewById<EditText>(R.id.searchInput).onEditorAction(EditorInfo.IME_ACTION_GO)
        idle()

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertTrue(started.dataString!!.endsWith("?q=weather"))
        assertTrue((started.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
        assertEquals("", activity.findViewById<EditText>(R.id.searchInput).text.toString())
    }

    @Test
    fun tappingDateOpensCalendarInNewTask() {
        val activity = homeWithApps("Maps")
        shadowOf(activity).clearNextStartedActivities()

        activity.findViewById<View>(R.id.date).performClick()
        idle()

        val started = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertTrue((started.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }

    @Test
    fun browserSearchEngineUsesNewTaskAndDistinctQueryIdentifier() {
        Prefs(app).searchEngine = SearchEngine.BROWSER
        val activity = homeWithApps("Maps")

        // Fallback (no default browser resolved): ACTION_WEB_SEARCH gets NEW_TASK + identifier.
        type(activity, "first query")
        activity.findViewById<EditText>(R.id.searchInput).onEditorAction(EditorInfo.IME_ACTION_GO)
        idle()
        val fallback = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_WEB_SEARCH, fallback.action)
        assertEquals("first query", fallback.getStringExtra(SearchManager.QUERY))
        assertEquals("first query", fallback.identifier)
        assertTrue((fallback.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)

        // Targeted default browser: also carries NEW_TASK and distinct query identifier.
        val browser = ComponentName("test.browser", "test.browser.Main")
        val pm = shadowOf(app.packageManager)
        pm.addActivityIfNotPresent(browser)
        pm.addIntentFilterForActivity(
            browser,
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addCategory(Intent.CATEGORY_BROWSABLE)
                addDataScheme("https")
            },
        )
        pm.addIntentFilterForActivity(
            browser,
            IntentFilter(Intent.ACTION_WEB_SEARCH).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
            },
        )
        type(activity, "second query")
        activity.findViewById<EditText>(R.id.searchInput).onEditorAction(EditorInfo.IME_ACTION_GO)
        idle()
        val targeted = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_WEB_SEARCH, targeted.action)
        assertEquals("test.browser", targeted.`package`)
        assertEquals("second query", targeted.getStringExtra(SearchManager.QUERY))
        assertEquals("second query", targeted.identifier)
        assertTrue((targeted.flags and Intent.FLAG_ACTIVITY_NEW_TASK) != 0)
    }

    // Real text measurement: the default stand-in never wraps, which hid this bug once.
    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun theBarKeepsItsSizeUntilTheTextWraps() {
        val activity = homeWithApps("Maps")
        val bar = activity.findViewById<View>(R.id.searchBar)
        val empty = measuredHeight(activity, bar)

        type(activity, "m")
        assertEquals(empty, measuredHeight(activity, bar))

        type(activity, "weather in lisbon")
        assertEquals(empty, measuredHeight(activity, bar))

        // Only text that runs onto another line grows the bar.
        type(activity, "a question long enough that it cannot possibly fit on one line of the bar")
        assertTrue(measuredHeight(activity, bar) > empty)

        // Cleared, the bar is back to its resting size.
        type(activity, "")
        assertEquals(empty, measuredHeight(activity, bar))
    }

    @Test
    fun talkBackStillNamesTheBarOnceItHoldsText() {
        val activity = homeWithApps("Maps")
        val input = activity.findViewById<EditText>(R.id.searchInput)

        type(activity, "maps")

        val info = androidx.core.view.accessibility.AccessibilityNodeInfoCompat.wrap(input.createAccessibilityNodeInfo())
        assertEquals(activity.getString(R.string.search_hint), info.hintText?.toString())
    }

    @Test
    fun theSheetRestsHiddenWithTheHomeDockShowing() {
        val activity = homeWithApps("Maps")

        assertFalse(isSheetOpen(activity))
        assertEquals(View.INVISIBLE, activity.findViewById<View>(R.id.sheet).visibility)
        assertEquals(View.INVISIBLE, activity.findViewById<View>(R.id.appList).visibility)
        // The round bottom dock buttons sit along the bottom.
        val root = activity.findViewById<View>(R.id.mainLayout)
        val dock = Rect().also { activity.findViewById<View>(R.id.homeDock).getGlobalVisibleRect(it) }
        assertTrue(dock.height() > 0)
        assertTrue(dock.top > root.height / 2)
    }

    @Test
    fun tappingTheSearchDockButtonLiftsTheSheetAndBackPutsItAway() {
        val activity = homeWithApps("Maps")
        val root = activity.findViewById<View>(R.id.mainLayout)
        val dock = activity.findViewById<android.widget.LinearLayout>(R.id.homeDock)

        dock.getChildAt(0).performClick()
        settle()

        assertTrue(isSheetOpen(activity))
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.sheet).visibility)
        assertEquals(View.VISIBLE, activity.findViewById<View>(R.id.appList).visibility)
        // The search bar has ridden up to the top of the screen.
        val bar = Rect().also { activity.findViewById<View>(R.id.searchBar).getGlobalVisibleRect(it) }
        assertTrue(bar.top < root.height / 4)

        activity.onBackPressedDispatcher.onBackPressed()
        settle()

        assertFalse(isSheetOpen(activity))
        assertEquals(View.INVISIBLE, activity.findViewById<View>(R.id.sheet).visibility)
        assertEquals(View.INVISIBLE, activity.findViewById<View>(R.id.appList).visibility)
    }

    @Test
    fun aSwipeDownFromTheBarPutsTheSheetAway() {
        val activity = homeWithApps("Maps")
        val root = activity.findViewById<View>(R.id.mainLayout)
        activity.findViewById<EditText>(R.id.searchInput).performClick()
        settle()

        val bar = Rect().also { activity.findViewById<View>(R.id.searchBar).getGlobalVisibleRect(it) }
        swipe(root, fromY = bar.exactCenterY(), toY = root.height * 0.8f)
        settle()

        assertFalse(isSheetOpen(activity))
    }

    @Test
    fun aSwipeUpOpensTheSwipeUpAppNotTheSheet() {
        Prefs(app).apply {
            appNameSwipeUp = "Notes"
            appPackageSwipeUp = "com.example.notes"
            appActivityClassNameSwipeUp = "Main"
            appUserSwipeUp = Process.myUserHandle().toString()
        }
        val activity = homeWithApps("Maps")
        val root = activity.findViewById<View>(R.id.mainLayout)

        swipe(root, fromY = root.height * 0.6f, toY = root.height * 0.2f)
        settle()

        assertFalse(isSheetOpen(activity))
        // The fake app is not really installed, so the launch itself reports it is missing.
        assertEquals(activity.getString(R.string.app_not_found), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun aSwipeUpWithNoAppChosenOpensThePickerForIt() {
        val activity = homeWithApps("Maps")
        val root = activity.findViewById<View>(R.id.mainLayout)

        swipe(root, fromY = root.height * 0.6f, toY = root.height * 0.2f)
        settle()

        assertPickerOpen(activity, R.string.choose_swipe_up_app)
    }

    @Test
    fun aSwipeLeftOrRightWithNoAppChosenOpensThePickerForIt() {
        val left = homeWithApps("Maps")
        val root = left.findViewById<View>(R.id.mainLayout)
        swipeAcross(root, fromX = root.width * 0.9f, toX = root.width * 0.1f)
        settle()
        assertPickerOpen(left, R.string.choose_swipe_left_app)

        val right = homeWithApps("Maps")
        val rightRoot = right.findViewById<View>(R.id.mainLayout)
        swipeAcross(rightRoot, fromX = rightRoot.width * 0.1f, toX = rightRoot.width * 0.9f)
        settle()
        assertPickerOpen(right, R.string.choose_swipe_right_app)
    }

    @Test
    fun anOlderUnchosenCameraSwipeCountsAsNothingChosen() {
        // Builds before this one stored a "Camera" label with no app behind it.
        app.getSharedPreferences("app.olauncher", android.content.Context.MODE_PRIVATE)
            .edit().putString("APP_NAME_SWIPE_LEFT", "Camera").commit()

        assertEquals("", Prefs(app).appNameSwipeLeft)
    }

    @Test
    fun tappingAnAppOpensIt() {
        val activity = openSheetWithApps("Maps", "Weather")

        type(activity, "map")
        rowTitle(activity, 0).performClick()
        idle()

        // The fake app is not really installed, so the launch itself reports it is missing.
        assertEquals(activity.getString(R.string.app_not_found), ShadowToast.getTextOfLatestToast())
        assertNoWebSearch(activity)
        assertEquals("", activity.findViewById<EditText>(R.id.searchInput).text.toString())
        // An app that did not open does not climb its category.
        assertEquals(null, Prefs(app).appUsageData)
    }

    @Test
    fun tappingAnAppInAnOpenCategoryOpensIt() {
        val activity = openSheetWithApps("Maps" to AppCategory.TRAVEL)
        val header = headerPosition(activity, AppCategory.TRAVEL)
        rowView(activity, header).performClick()
        idle()

        rowTitle(activity, header + 1).performClick()
        idle()

        assertEquals(activity.getString(R.string.app_not_found), ShadowToast.getTextOfLatestToast())
    }

    @Test
    fun aWorkProfileCopyIsLabelledWithItsProfile() {
        val activity = openSheetWithApps("Slack")
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
        viewModel.appList.value = viewModel.appList.value!! + fakeApp("Slack", UserHandle.getUserHandleForUid(10 * 100000))
        idle()

        type(activity, "slack")

        assertEquals(listOf("Slack", "Slack"), listedLabels(activity))
        assertTrue(rowTitle(activity, 1).contentDescription.contains(activity.getString(R.string.work_profile)))
    }

    @Test
    fun aWebLinkIsFoundByNameOrAddress() {
        val activity = openSheetWithApps("Maps")
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
        viewModel.appList.value = viewModel.appList.value!! + AppModel.Link(
            appLabel = "HN",
            key = null,
            linkId = "hn",
            url = "https://news.ycombinator.com",
            category = AppCategory.NEWS,
        )
        idle()

        type(activity, "ycomb")
        assertEquals(listOf("HN"), adapter(activity).appFilteredList.map { it.appLabel })
        type(activity, "hn")
        assertEquals(listOf("HN"), adapter(activity).appFilteredList.map { it.appLabel })
    }

    @Test
    fun aWebLinkIsListedUnderItsGroup() {
        val activity = openSheetWithApps("Maps" to AppCategory.TRAVEL)
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
        viewModel.appList.value = viewModel.appList.value!! + AppModel.Link(
            appLabel = "HN", key = null, linkId = "hn", url = "https://news.ycombinator.com",
            category = AppCategory.NEWS,
        )
        idle()

        assertTrue("News 1" in headerSummaries(activity))
    }

    @Test
    fun typingAWebAddressOffersToAddItAsALink() {
        val activity = openSheetWithApps("Maps")

        type(activity, "nytimes.com")
        val rows = adapter(activity).appFilteredList
        assertEquals(AppModel.AddWebLink("https://nytimes.com"), rows.last())
        val row = rowView(activity, rows.lastIndex) as android.widget.TextView
        assertEquals("Add nytimes.com as a web link", row.text.toString())

        row.performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals("https://nytimes.com", dialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString())
        dialog.findViewById<EditText>(R.id.webLinkName)!!.setText("NYT")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertEquals(listOf("NYT" to "https://nytimes.com"), Prefs(app).webLinks.map { it.label to it.url })
    }

    @Test
    fun noOfferForPlainWordsOrAnAddressAlreadyLinked() {
        val activity = openSheetWithApps("Maps")
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
        viewModel.appList.value = viewModel.appList.value!! + AppModel.Link(
            appLabel = "NYT", key = null, linkId = "nyt", url = "https://nytimes.com",
        )
        idle()

        type(activity, "weather")
        assertFalse(adapter(activity).appFilteredList.any { it is AppModel.AddWebLink })
        type(activity, "nytimes.com")
        assertEquals(listOf("NYT"), adapter(activity).appFilteredList.map { it.appLabel })
    }

    @Test
    fun theCategoriesEndWithAddWebSshAppAndSettingsRows() {
        val activity = openSheetWithApps("Maps" to AppCategory.TRAVEL)

        val rows = adapter(activity).appFilteredList.filterNot { it is AppModel.App && it.appLabel.isEmpty() }
        val addLinkIndex = rows.indexOfFirst { it is AppModel.AddWebLink }
        assertTrue(addLinkIndex >= 0)
        assertEquals(
            listOf(AppModel.AddWebLink(), AppModel.AddSshLink(), AppModel.AddApp(), AppModel.LauncherSettings()),
            rows.drop(addLinkIndex),
        )

        rowView(activity, addLinkIndex).performClick()
        idle()
        val webDialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals(activity.getString(R.string.add_web_link), shadowOf(webDialog).title.toString())
        assertEquals("", webDialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString())
        webDialog.dismiss()
        idle()

        rowView(activity, addLinkIndex + 1).performClick()
        idle()
        val sshDialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals(activity.getString(R.string.add_ssh_link), shadowOf(sshDialog).title.toString())
        assertEquals("", sshDialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString())
    }

    @Test
    fun anSshLinkInTheDrawerIsCategorizedSearchableAndLaunchesViaSshIntent() {
        val activity = openSheetWithApps("Maps" to AppCategory.TRAVEL)
        val viewModel = ViewModelProvider(activity)[MainViewModel::class.java]
        viewModel.appList.value = viewModel.appList.value!! + AppModel.Link(
            appLabel = "Dev Box",
            key = null,
            linkId = "ssh-dev",
            url = "ssh://brad@omarchy/#antigravity",
            category = AppCategory.AI_AGENTS,
        )
        idle()

        assertTrue("Agents 1" in headerSummaries(activity))

        // Found by name, host, or session fragment.
        type(activity, "antigravity")
        assertEquals(listOf("Dev Box"), adapter(activity).appFilteredList.map { it.appLabel })
        type(activity, "omarchy")
        assertEquals(listOf("Dev Box"), adapter(activity).appFilteredList.map { it.appLabel })

        // Tapping launches ACTION_VIEW with the ssh:// URI (not as a web search).
        shadowOf(app).clearNextStartedActivities()
        rowTitle(activity, 0).performClick()
        idle()
        val started = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, started.action)
        assertEquals("ssh://brad@omarchy/#antigravity", started.dataString)
    }

    @Test
    fun typingAnSshAddressOffersToAddItAsAnSshLink() {
        val activity = openSheetWithApps("Maps")

        type(activity, "ssh://brad@omarchy/#antigravity")
        val rows = adapter(activity).appFilteredList
        assertEquals(AppModel.AddSshLink("ssh://brad@omarchy/#antigravity"), rows.last())
        val row = rowView(activity, rows.lastIndex) as android.widget.TextView
        assertEquals("Add brad@omarchy/#antigravity as an SSH link", row.text.toString())

        row.performClick()
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertEquals(activity.getString(R.string.add_ssh_link), shadowOf(dialog).title.toString())
        assertEquals(
            "ssh://brad@omarchy/#antigravity",
            dialog.findViewById<EditText>(R.id.webLinkUrl)!!.text.toString(),
        )
        dialog.findViewById<EditText>(R.id.webLinkName)!!.setText("Antigravity")
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertEquals(
            listOf("Antigravity" to "ssh://brad@omarchy/#antigravity"),
            Prefs(app).webLinks.map { it.label to it.url },
        )
    }

    @Test
    fun drawerCategoryAndSearchGlyphsUseFullBrightnessWhileExpandedCategoryBoldsTitle() {
        val activity = openSheetWithApps("Maps" to AppCategory.TRAVEL)
        val pos = headerPosition(activity, AppCategory.TRAVEL)
        val collapsedHeader = rowView(activity, pos) as android.widget.TextView
        val collapsedTint = androidx.core.widget.TextViewCompat.getCompoundDrawableTintList(collapsedHeader)
        assertEquals(collapsedHeader.textColors.defaultColor, collapsedTint?.defaultColor)
        assertEquals(Typefaces.name(activity), collapsedHeader.typeface)

        // Clicking opens the category and bolds its title while keeping full icon brightness.
        collapsedHeader.performClick()
        idle()
        val expandedHeader = rowView(activity, headerPosition(activity, AppCategory.TRAVEL)) as android.widget.TextView
        val expandedTint = androidx.core.widget.TextViewCompat.getCompoundDrawableTintList(expandedHeader)
        assertEquals(expandedHeader.textColors.defaultColor, expandedTint?.defaultColor)
        assertEquals(Typefaces.MEDIUM, expandedHeader.typeface)

        // Search-result category markers also use full brightness to match the drawer headers.
        type(activity, "maps")
        val marker = rowView(activity, 0).findViewById<android.widget.ImageView>(R.id.categoryMarker)
        val title = rowTitle(activity, 0) as android.widget.TextView
        assertEquals(View.VISIBLE, marker.visibility)
        assertEquals(title.textColors.defaultColor, marker.imageTintList?.defaultColor)
    }

    private fun fakeApp(
        label: String,
        user: UserHandle = Process.myUserHandle(),
        category: AppCategory = AppCategory.TOOLS,
    ) = AppModel.App(
        appLabel = label,
        key = null,
        appPackage = "com.example.${label.lowercase().replace(" ", "")}",
        activityClassName = "Main",
        user = user,
        category = category,
    )

    private fun homeWithApps(vararg labels: String): MainActivity =
        homeWithApps(*labels.map { it to AppCategory.TOOLS }.toTypedArray())

    private fun homeWithApps(vararg apps: Pair<String, AppCategory>): MainActivity {
        val activity = activityRule.buildMainActivity()
        idle()
        setApps(activity, *apps)
        return activity
    }

    /** Opening the sheet reloads the real (empty) app list, so the fakes go in afterwards. */
    private fun openSheetWithApps(vararg labels: String): MainActivity =
        openSheetWithApps(*labels.map { it to AppCategory.TOOLS }.toTypedArray())

    private fun openSheetWithApps(vararg apps: Pair<String, AppCategory>): MainActivity {
        val activity = activityRule.buildMainActivity()
        idle()
        activity.findViewById<View>(R.id.mainLayout).dispatchGenericMotionEvent(wheelEvent())
        settle()
        assertTrue(isSheetOpen(activity))
        setApps(activity, *apps)
        return activity
    }

    private fun setApps(activity: MainActivity, vararg apps: Pair<String, AppCategory>) {
        ViewModelProvider(activity)[MainViewModel::class.java].appList.value =
            apps.map { (label, category) -> fakeApp(label, category = category) }
        idle()
    }

    /** Sets the text without focusing the field, which would open the sheet and reload the apps. */
    private fun type(activity: MainActivity, text: String) {
        activity.findViewById<EditText>(R.id.searchInput).setText(text)
        idle()
    }

    private fun adapter(activity: MainActivity) =
        activity.findViewById<RecyclerView>(R.id.appList).adapter as AppDrawerAdapter

    /** The apps listed under the bar, in order, without group toggles or the padding row. */
    private fun listedLabels(activity: MainActivity): List<String> =
        adapter(activity).appFilteredList
            .filterIsInstance<AppModel.App>()
            .map { it.appLabel }
            .filter { it.isNotEmpty() }

    /** "Travel 2" for each category header listed, in order. */
    private fun headerSummaries(activity: MainActivity): List<String> =
        adapter(activity).appFilteredList
            .filterIsInstance<AppModel.GroupHeader>()
            .map { "${it.group.displayName} ${it.appCount}" }

    private fun headerPosition(activity: MainActivity, group: AppCategory): Int =
        adapter(activity).appFilteredList.indexOfFirst { it is AppModel.GroupHeader && it.group == group }

    /** The title of the app row at [position], once the list has caught up and laid it out. */
    private fun rowTitle(activity: MainActivity, position: Int): View =
        rowView(activity, position).findViewById(R.id.appTitle)

    /** The row at [position], once the list has caught up and laid it out. */
    private fun rowView(activity: MainActivity, position: Int): View {
        val list = activity.findViewById<RecyclerView>(R.id.appList)
        idle()
        assertEquals(adapter(activity).appFilteredList, adapter(activity).currentList)
        list.measure(
            View.MeasureSpec.makeMeasureSpec(list.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(list.height, View.MeasureSpec.EXACTLY),
        )
        list.layout(list.left, list.top, list.right, list.bottom)
        return checkNotNull(list.findViewHolderForAdapterPosition(position)) { "row $position is not laid out" }.itemView
    }

    /** Lays out the whole screen again and returns [view]'s height. */
    private fun measuredHeight(activity: MainActivity, view: View): Int {
        val root = activity.findViewById<View>(R.id.mainLayout)
        root.measure(
            View.MeasureSpec.makeMeasureSpec(root.width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(root.height, View.MeasureSpec.EXACTLY),
        )
        root.layout(root.left, root.top, root.right, root.bottom)
        return view.height
    }

    private fun assertPickerOpen(activity: MainActivity, prompt: Int) {
        val navController = androidx.navigation.Navigation.findNavController(activity, R.id.nav_host_fragment)
        assertEquals(R.id.appListFragment, navController.currentDestination?.id)
        assertEquals(activity.getString(prompt), ShadowToast.getTextOfLatestToast())
    }

    private fun swipeAcross(target: View, fromX: Float, toX: Float) {
        val y = target.height / 2f
        val start = SystemClock.uptimeMillis()
        fun event(action: Int, x: Float, t: Long) = MotionEvent.obtain(start, start + t, action, x, y, 0)
        target.dispatchTouchEvent(event(MotionEvent.ACTION_DOWN, fromX, 0))
        for (step in 1..10) {
            target.dispatchTouchEvent(event(MotionEvent.ACTION_MOVE, fromX + (toX - fromX) * step / 10, step * 16L))
        }
        target.dispatchTouchEvent(event(MotionEvent.ACTION_UP, toX, 176))
    }

    private fun isSheetOpen(activity: MainActivity): Boolean =
        activity.findViewById<View>(R.id.sheet).translationY == 0f

    private fun swipe(target: View, fromY: Float, toY: Float) {
        val x = target.width / 2f
        val start = SystemClock.uptimeMillis()
        fun event(action: Int, y: Float, t: Long) = MotionEvent.obtain(start, start + t, action, x, y, 0)
        target.dispatchTouchEvent(event(MotionEvent.ACTION_DOWN, fromY, 0))
        for (step in 1..10) {
            target.dispatchTouchEvent(event(MotionEvent.ACTION_MOVE, fromY + (toY - fromY) * step / 10, step * 16L))
        }
        target.dispatchTouchEvent(event(MotionEvent.ACTION_UP, toY, 176))
    }

    private fun wheelEvent(): MotionEvent {
        val properties = MotionEvent.PointerProperties().apply {
            id = 0
            toolType = MotionEvent.TOOL_TYPE_MOUSE
        }
        val coords = MotionEvent.PointerCoords().apply {
            x = 200f
            y = 600f
            setAxisValue(MotionEvent.AXIS_VSCROLL, -1f)
        }
        val now = SystemClock.uptimeMillis()
        return MotionEvent.obtain(
            now, now, MotionEvent.ACTION_SCROLL, 1, arrayOf(properties), arrayOf(coords),
            0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0,
        )
    }

    private fun assertNoWebSearch(activity: MainActivity) {
        val started = shadowOf(activity).nextStartedActivity
        assertTrue(started == null || started.action != Intent.ACTION_VIEW)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** Lets the sheet's animation run to its end. */
    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
}

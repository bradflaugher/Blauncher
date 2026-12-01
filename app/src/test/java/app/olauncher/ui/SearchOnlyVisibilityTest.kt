package app.olauncher.ui

import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.widget.CheckBox
import android.widget.EditText
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.NavHostFragment
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import app.olauncher.MainActivity
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Prefs
import app.olauncher.helper.findInstalledAppStores
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast
import java.time.Duration

/**
 * Apps marked hidden from browse stay out of category browsing (and empty categories disappear),
 * while search always finds every app. The bulk editor opens from the bottom of the drawer or
 * Settings and toggles multiple apps at once.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class SearchOnlyVisibilityTest {

    private val app = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun setUp() {
        Prefs(app).apply {
            firstOpen = false
            launcherRestartTimestamp = System.currentTimeMillis()
            searchOnlyApps = emptySet()
        }
    }

    @Test
    fun prefsPersistsAndTogglesSearchOnlyApps() {
        val prefs = Prefs(app)
        val keyA = AppModel.identityKeyFor("com.twitter.android", "UserHandle{0}", null)
        val keyB = AppModel.identityKeyFor("com.facebook.katana", "UserHandle{0}", null)

        assertTrue(prefs.searchOnlyApps.isEmpty())
        assertFalse(prefs.isHiddenFromBrowse(keyA))

        prefs.setHiddenFromBrowse(keyA, true)
        assertTrue(prefs.isHiddenFromBrowse(keyA))
        assertEquals(setOf(keyA), prefs.searchOnlyApps)

        prefs.searchOnlyApps = setOf(keyA, keyB)
        assertEquals(setOf(keyA, keyB), prefs.searchOnlyApps)

        prefs.setHiddenFromBrowse(keyA, false)
        assertFalse(prefs.isHiddenFromBrowse(keyA))
        assertEquals(setOf(keyB), prefs.searchOnlyApps)

        prefs.searchOnlyApps = emptySet()
        assertTrue(prefs.searchOnlyApps.isEmpty())
    }

    @Test
    fun hiddenAppsStayOutOfCategoriesButStillAppearInSearch() {
        val twitter = makeApp("X", "com.twitter.android", AppCategory.COMMUNICATION)
        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val reddit = makeApp("Reddit", "com.reddit.frontpage", AppCategory.NEWS)

        Prefs(app).searchOnlyApps = setOf(twitter.identityKey, reddit.identityKey)

        val activity = openSheetWithApps(twitter, signal, reddit)

        // Reddit was the only News app, so News disappears; People has only Signal (count 1).
        val headers = headerSummaries(activity)
        assertEquals(listOf("People 1"), headers)

        // Expanding People lists only Signal, not X.
        val peoplePos = headerPosition(activity, AppCategory.COMMUNICATION)
        rowView(activity, peoplePos).performClick()
        idle()
        assertEquals(listOf("Signal"), listedAppLabels(activity))

        // Searching finds hidden apps normally.
        type(activity, "x")
        assertEquals(listOf("X"), listedAppLabels(activity))

        type(activity, "red")
        assertEquals(listOf("Reddit"), listedAppLabels(activity))
    }

    @Test
    fun bulkEditorFromSettingsHidesAndShowsMultipleApps() {
        val twitter = makeApp("X", "com.twitter.android", AppCategory.COMMUNICATION)
        val facebook = makeApp("Facebook", "com.facebook.katana", AppCategory.COMMUNICATION)
        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val offscreenKey = AppModel.identityKeyFor("com.private.hidden", "UserHandle{11}", null)
        val staleKey = AppModel.identityKeyFor("com.uninstalled.app", Process.myUserHandle().toString(), null)
        val staleLinkKey = AppModel.Link.packageFor("removed-link")
        Prefs(app).searchOnlyApps = setOf(offscreenKey, staleKey, staleLinkKey)

        val activity = openSettingsWithApps(twitter, facebook, signal)

        // Open bulk visibility checkboxes from Settings -> Smart ordering -> Hidden from browse.
        activity.findViewById<View>(R.id.hiddenFromBrowse).performClick()
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)

        // Filter by "people" (category name) and toggle X and Facebook.
        dialog.findViewById<EditText>(R.id.visibilityFilter)!!.setText("people")
        idle()
        val list = dialog.findViewById<RecyclerView>(R.id.visibilityList)!!
        layoutRecycler(list)
        assertEquals(3, list.adapter!!.itemCount)

        checkboxFor(list, "Facebook").performClick()
        checkboxFor(list, "X").performClick()
        idle()

        // Switch to "Hidden (2)" tab to verify only the two hidden apps are shown.
        dialog.findViewById<TextView>(R.id.filterHidden)!!.performClick()
        idle()
        layoutRecycler(list)
        assertEquals(2, list.adapter!!.itemCount)

        // Save changes.
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        // Both apps are now hidden, stale main-profile/link keys were pruned, and locked-profile key was preserved.
        assertEquals(setOf(twitter.identityKey, facebook.identityKey, offscreenKey), Prefs(app).searchOnlyApps)
        assertEquals(
            activity.resources.getQuantityString(R.plurals.apps_hidden_from_browse, 3, 3),
            ShadowToast.getTextOfLatestToast(),
        )
        assertEquals(
            activity.getString(R.string.hidden_count, 3),
            activity.findViewById<TextView>(R.id.hiddenFromBrowse).text.toString(),
        )
    }

    @Test
    fun showAllInBulkEditorClearsAllVisibleHiddenApps() {
        val twitter = makeApp("X", "com.twitter.android", AppCategory.COMMUNICATION)
        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        Prefs(app).searchOnlyApps = setOf(twitter.identityKey)

        val activity = openSettingsWithApps(twitter, signal)
        activity.findViewById<View>(R.id.hiddenFromBrowse).performClick()
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val showAll = dialog.findViewById<TextView>(R.id.showAllButton)!!
        assertEquals(View.VISIBLE, showAll.visibility)
        showAll.performClick()
        idle()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertTrue(Prefs(app).searchOnlyApps.isEmpty())
        assertEquals(
            activity.getString(R.string.none),
            activity.findViewById<TextView>(R.id.hiddenFromBrowse).text.toString(),
        )
    }

    @Test
    fun drawerPeekTemporarilyShowsHiddenAppsAndResetsWhenDrawerCloses() {
        val twitter = makeApp("X", "com.twitter.android", AppCategory.COMMUNICATION)
        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val reddit = makeApp("Reddit", "com.reddit.frontpage", AppCategory.NEWS)
        Prefs(app).searchOnlyApps = setOf(twitter.identityKey, reddit.identityKey)

        val activity = openSheetWithApps(twitter, signal, reddit)

        // Initially hidden apps are excluded, and the drawer shows the peek row with count 2.
        assertEquals(listOf("People 1"), headerSummaries(activity))
        val peekPos = peekHiddenPosition(activity)
        assertTrue(peekPos >= 0)
        assertEquals(AppModel.PeekHidden(hiddenCount = 2, showing = false), drawerAdapter(activity).appFilteredList[peekPos])

        // Tapping "Show hidden apps" populates the full list temporarily.
        rowView(activity, peekPos).performClick()
        idle()
        assertEquals(listOf("News 1", "People 2"), headerSummaries(activity).sorted())
        val hidePos = peekHiddenPosition(activity)
        assertEquals(AppModel.PeekHidden(hiddenCount = 2, showing = true), drawerAdapter(activity).appFilteredList[hidePos])

        // Closing the drawer ends the temporary peek so hidden apps are hidden again next visit.
        activity.onBackPressedDispatcher.onBackPressed()
        settle()
        assertEquals(listOf("People 1"), headerSummaries(activity))
        assertEquals(
            AppModel.PeekHidden(hiddenCount = 2, showing = false),
            drawerAdapter(activity).appFilteredList[peekHiddenPosition(activity)],
        )
    }

    @Test
    fun drawerHidesPeekRowWhenNothingIsHidden() {
        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val activity = openSheetWithApps(signal)

        assertEquals(-1, peekHiddenPosition(activity))
        assertTrue(addAppPosition(activity) >= 0)
    }

    @Test
    fun addAppDefaultsToPlayStoreWhenMultipleStoresInstalled() {
        installMarketStore("org.fdroid.fdroid", "F-Droid")
        installMarketStore("com.android.vending", "Google Play Store")
        installMarketStore("com.sec.android.app.samsungapps", "Galaxy Store")

        val stores = findInstalledAppStores(app)
        assertEquals(
            listOf("com.android.vending", "com.sec.android.app.samsungapps", "org.fdroid.fdroid"),
            stores.map { it.packageName },
        )

        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val activity = openSheetWithApps(signal)
        rowView(activity, addAppPosition(activity)).performClick()
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)
        assertEquals(
            activity.getString(R.string.open_app_store_confirm, "Google Play Store"),
            dialog.findViewById<TextView>(android.R.id.message)?.text?.toString(),
        )

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val started = shadowOf(activity).nextStartedActivity
        assertNotNull(started)
        assertEquals("com.android.vending", started.`package`)
    }

    @Test
    fun addAppPromptsChooserWhenMultipleAlternativeStoresWithoutPlayStore() {
        installMarketStore("org.fdroid.fdroid", "F-Droid")
        installMarketStore("com.aurora.store", "Aurora Store")

        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val activity = openSheetWithApps(signal)
        rowView(activity, addAppPosition(activity)).performClick()
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)
        assertEquals(
            activity.getString(R.string.open_app_store_choose),
            dialog.findViewById<TextView>(androidx.appcompat.R.id.alertTitle)?.text?.toString(),
        )

        dialog.listView.performItemClick(dialog.listView.getChildAt(1), 1, 1)
        idle()

        val started = shadowOf(activity).nextStartedActivity
        assertNotNull(started)
        assertEquals("com.aurora.store", started.`package`)
    }

    @Test
    fun settingsAppStoreOverridesPlayStoreDefault() {
        installMarketStore("com.android.vending", "Google Play Store")
        installMarketStore("org.fdroid.fdroid", "F-Droid")

        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val settingsActivity = openSettingsWithApps(signal)
        val appStoreRow = settingsActivity.findViewById<TextView>(R.id.appStore)
        assertEquals(
            settingsActivity.getString(R.string.app_store_automatic_named, "Google Play Store"),
            appStoreRow.text.toString(),
        )

        appStoreRow.performClick()
        idle()

        val chooser = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(chooser.isShowing)
        // Row 0 = Automatic (Google Play Store), Row 1 = Google Play Store, Row 2 = F-Droid
        chooser.listView.performItemClick(chooser.listView.getChildAt(2), 2, 2)
        idle()

        assertEquals("org.fdroid.fdroid", Prefs(app).appStorePackage)
        assertEquals("F-Droid", appStoreRow.text.toString())

        val drawerActivity = openSheetWithApps(signal)
        rowView(drawerActivity, addAppPosition(drawerActivity)).performClick()
        idle()

        val confirm = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(confirm.isShowing)
        assertEquals(
            drawerActivity.getString(R.string.open_app_store_confirm, "F-Droid"),
            confirm.findViewById<TextView>(android.R.id.message)?.text?.toString(),
        )
        confirm.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val started = shadowOf(drawerActivity).nextStartedActivity
        assertNotNull(started)
        assertEquals("org.fdroid.fdroid", started.`package`)
    }

    @Test
    fun uninstalledConfiguredAppStoreFallsBackToAutomatic() {
        installMarketStore("com.android.vending", "Google Play Store")
        Prefs(app).appStorePackage = "org.fdroid.removed"

        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val activity = openSheetWithApps(signal)
        rowView(activity, addAppPosition(activity)).performClick()
        idle()

        val confirm = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(confirm.isShowing)
        assertEquals(
            activity.getString(R.string.open_app_store_confirm, "Google Play Store"),
            confirm.findViewById<TextView>(android.R.id.message)?.text?.toString(),
        )
        confirm.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val started = shadowOf(activity).nextStartedActivity
        assertNotNull(started)
        assertEquals("com.android.vending", started.`package`)
    }

    @Test
    fun addAppPromptsSingleStoreConfirmation() {
        installMarketStore("org.fdroid.fdroid", "F-Droid")

        val signal = makeApp("Signal", "org.thoughtcrime.securesms", AppCategory.COMMUNICATION)
        val activity = openSheetWithApps(signal)
        rowView(activity, addAppPosition(activity)).performClick()
        idle()

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        assertTrue(dialog.isShowing)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        val started = shadowOf(activity).nextStartedActivity
        assertNotNull(started)
        assertEquals("org.fdroid.fdroid", started.`package`)
    }

    @Test
    fun hidingFromSearchResultRebindsTalkBackDescription() {
        val twitter = makeApp("X", "com.twitter.android", AppCategory.COMMUNICATION)
        val activity = openSheetWithApps(twitter)

        type(activity, "x")
        val titleBefore = rowView(activity, 0).findViewById<TextView>(R.id.appTitle)
        assertFalse(titleBefore.contentDescription.toString().contains(activity.getString(R.string.search_only_tag)))

        // Simulate hiding while the search result stays on screen, then refreshing the list.
        Prefs(app).setHiddenFromBrowse(twitter.identityKey, true)
        ViewModelProvider(activity)[MainViewModel::class.java].appList.value = listOf(twitter)
        idle()

        val titleAfter = rowView(activity, 0).findViewById<TextView>(R.id.appTitle)
        assertTrue(titleAfter.contentDescription.toString().contains(activity.getString(R.string.search_only_tag)))
    }

    @Test
    fun unhidingFinalHiddenAppWhilePeekingRebindsTalkBackDescription() {
        val twitter = makeApp("X", "com.twitter.android", AppCategory.COMMUNICATION)
        Prefs(app).searchOnlyApps = setOf(twitter.identityKey)
        val activity = openSheetWithApps(twitter)

        // Peek hidden apps and expand People so X is bound with the search-only TalkBack tag.
        rowView(activity, peekHiddenPosition(activity)).performClick()
        idle()
        rowView(activity, headerPosition(activity, AppCategory.COMMUNICATION)).performClick()
        idle()

        val appPos = drawerAdapter(activity).appFilteredList.indexOfFirst {
            it is AppModel.App && it.appPackage == twitter.appPackage
        }
        val titleBefore = rowView(activity, appPos).findViewById<TextView>(R.id.appTitle)
        assertTrue(titleBefore.contentDescription.toString().contains(activity.getString(R.string.search_only_tag)))

        // Unhide the final hidden app: peek ends automatically and the row drops the search-only tag.
        Prefs(app).setHiddenFromBrowse(twitter.identityKey, false)
        ViewModelProvider(activity)[MainViewModel::class.java].appList.value = listOf(twitter)
        idle()

        val titleAfter = rowView(activity, appPos).findViewById<TextView>(R.id.appTitle)
        assertFalse(titleAfter.contentDescription.toString().contains(activity.getString(R.string.search_only_tag)))
    }

    @Test
    fun emptyAppListNeverPrunesStoredHiddenApps() {
        val key = AppModel.identityKeyFor("com.twitter.android", Process.myUserHandle().toString(), null)
        Prefs(app).searchOnlyApps = setOf(key)
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()

        VisibilityEditor.show(activity, Prefs(app), emptyList()) {}
        idle()
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()

        assertEquals(setOf(key), Prefs(app).searchOnlyApps)
    }

    private fun makeApp(label: String, pkg: String, category: AppCategory): AppModel.App =
        AppModel.App(
            appLabel = label,
            key = null,
            appPackage = pkg,
            activityClassName = "",
            isNew = false,
            user = Process.myUserHandle(),
            category = category,
        )

    private fun openSheetWithApps(vararg apps: AppModel): MainActivity {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()
        activity.findViewById<View>(R.id.mainLayout).dispatchGenericMotionEvent(wheelEvent())
        settle()
        ViewModelProvider(activity)[MainViewModel::class.java].appList.value = apps.toList()
        idle()
        return activity
    }

    private fun type(activity: MainActivity, text: String) {
        activity.findViewById<EditText>(R.id.searchInput).setText(text)
        idle()
    }

    private fun drawerAdapter(activity: MainActivity): AppDrawerAdapter =
        activity.findViewById<RecyclerView>(R.id.appList).adapter as AppDrawerAdapter

    private fun headerSummaries(activity: MainActivity): List<String> =
        drawerAdapter(activity).appFilteredList
            .filterIsInstance<AppModel.GroupHeader>()
            .map { "${it.group.displayName} ${it.appCount}" }

    private fun headerPosition(activity: MainActivity, category: AppCategory): Int =
        drawerAdapter(activity).appFilteredList.indexOfFirst {
            it is AppModel.GroupHeader && it.group == category
        }

    private fun openSettingsWithApps(vararg apps: AppModel): MainActivity {
        val activity = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        idle()
        val navHost = activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as NavHostFragment
        navHost.navController.navigate(R.id.action_mainFragment_to_settingsFragment)
        idle()
        val vm = ViewModelProvider(activity)[MainViewModel::class.java]
        vm.appList.value = apps.toList()
        vm.privateSpaceLocked.value = true
        idle()
        return activity
    }

    private fun installMarketStore(pkg: String, label: String) {
        val spm = shadowOf(app.packageManager)
        val component = android.content.ComponentName(pkg, "$pkg.MainActivity")
        spm.addActivityIfNotPresent(component)
        val appInfo = ApplicationInfo().apply {
            packageName = pkg
            nonLocalizedLabel = label
        }
        val actInfo = ActivityInfo().apply {
            packageName = pkg
            name = component.className
            applicationInfo = appInfo
            nonLocalizedLabel = label
            exported = true
        }
        spm.addOrUpdateActivity(actInfo)
        spm.addIntentFilterForActivity(
            component,
            IntentFilter(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_APP_MARKET)
                addCategory(Intent.CATEGORY_LAUNCHER)
                addCategory(Intent.CATEGORY_DEFAULT)
            },
        )
    }

    private fun peekHiddenPosition(activity: MainActivity): Int =
        drawerAdapter(activity).appFilteredList.indexOfFirst { it is AppModel.PeekHidden }

    private fun addAppPosition(activity: MainActivity): Int =
        drawerAdapter(activity).appFilteredList.indexOfFirst { it is AppModel.AddApp }

    private fun listedAppLabels(activity: MainActivity): List<String> =
        drawerAdapter(activity).appFilteredList
            .filter { (it is AppModel.App && it.appPackage.isNotEmpty()) || it is AppModel.Link }
            .map { it.appLabel }

    private fun rowView(activity: MainActivity, position: Int): View {
        val list = activity.findViewById<RecyclerView>(R.id.appList)
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (true) {
            idle()
            if (drawerAdapter(activity).currentList == drawerAdapter(activity).appFilteredList) {
                list.measure(
                    View.MeasureSpec.makeMeasureSpec(list.width, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(list.height, View.MeasureSpec.EXACTLY),
                )
                list.layout(list.left, list.top, list.right, list.bottom)
                list.findViewHolderForAdapterPosition(position)?.let { return it.itemView }
            }
            check(SystemClock.uptimeMillis() < deadline) { "row $position never appeared" }
            Thread.sleep(10)
        }
    }

    private fun checkboxFor(recycler: RecyclerView, labelPrefix: String): CheckBox {
        layoutRecycler(recycler)
        return (0 until recycler.childCount)
            .map { recycler.getChildAt(it) as CheckBox }
            .first { it.text.toString().startsWith(labelPrefix) }
    }

    private fun layoutRecycler(recycler: RecyclerView) {
        recycler.measure(
            View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(2000, View.MeasureSpec.AT_MOST),
        )
        recycler.layout(0, 0, 1000, 2000)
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

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
}

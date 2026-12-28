package app.olauncher.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Rect
import android.os.Bundle
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.os.UserHandle
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.navigation.findNavController
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.AppModel
import app.olauncher.data.HomeWidget
import app.olauncher.data.Prefs
import app.olauncher.helper.BlauncherWidgetHostView
import app.olauncher.helper.HomeWidgetHost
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
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAppWidgetHost
import org.robolectric.shadows.ShadowAppWidgetManager
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLauncherApps
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.time.Duration

/** Touching, resizing and escaping from Android widgets on Home, through the real activity. */
@RunWith(RobolectricTestRunner::class)
@Config(
    qualifiers = "w411dp-h891dp-xxhdpi",
    shadows = [
        HomeWidgetsTest.WidgetHostShadow::class,
        HomeWidgetsTest.WidgetManagerShadow::class,
        HomeWidgetsTest.LauncherAppsShadow::class,
    ],
)
class HomeWidgetsTest {

    /** Robolectric's own host makes plain host views, not the launcher's. */
    @Implements(AppWidgetHost::class)
    class WidgetHostShadow : ShadowAppWidgetHost() {
        @Implementation
        override fun createView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo?): AppWidgetHostView =
            BlauncherWidgetHostView(context).apply { setAppWidget(appWidgetId, info) }

        @Implementation
        fun startAppWidgetConfigureActivityForResult(
            activity: android.app.Activity,
            appWidgetId: Int,
            intentFlags: Int,
            requestCode: Int,
            options: Bundle?,
        ) {
            configured += appWidgetId to requestCode
        }

        @Implementation
        fun deleteAppWidgetId(appWidgetId: Int) {
            deletedWidgetIds += appWidgetId
        }
    }

    /** Notes the sizes widgets are told; Robolectric's own keeps none for a widget bound by a test. */
    @Implements(AppWidgetManager::class)
    class WidgetManagerShadow : ShadowAppWidgetManager() {
        @Implementation
        override fun updateAppWidgetOptions(appWidgetId: Int, options: Bundle) {
            reportedHeights += options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
        }

        @Implementation
        override fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? {
            if (appWidgetId in unboundWidgetIds) return null
            return super.getAppWidgetInfo(appWidgetId)
        }
    }

    @Implements(LauncherApps::class)
    class LauncherAppsShadow : ShadowLauncherApps() {
        @Implementation
        fun startMainActivity(component: ComponentName, user: UserHandle, sourceBounds: Rect?, options: Bundle?) {
            opened += component.packageName
        }
    }

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app get() = ApplicationProvider.getApplicationContext<android.app.Application>()
    private val density get() = app.resources.displayMetrics.density

    @Before
    fun setUp() {
        opened.clear()
        reportedHeights.clear()
        configured.clear()
        deletedWidgetIds.clear()
        unboundWidgetIds.clear()
        Prefs(app).apply {
            firstOpen = false
            launcherRestartTimestamp = System.currentTimeMillis()
            learnAllTips()
        }
        installWidgetApp(WIDGET_PACKAGE)
    }

    @Test
    fun tappingAWidgetOpensItsAppAndNeverItsMenu() {
        val activity = homeWithWidgets(1)

        tap(hostViews(activity).single())
        // Well past the long-press delay: the finger is long gone.
        settle()

        assertEquals(listOf(WIDGET_PACKAGE), opened)
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun aWidgetsOwnButtonsKeepTheirTaps() {
        val activity = homeWithWidgets(1)
        val host = hostViews(activity).single()
        var clicks = 0
        host.addView(Button(activity).apply { setOnClickListener { clicks++ } })
        idle()

        tap(host)
        settle()

        assertEquals(1, clicks)
        assertTrue(opened.isEmpty())
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun holdingAWidgetOpensItsMenuWithoutClickingAndTheMenuLeadsToSettings() {
        val activity = homeWithWidgets(3)
        val host = hostViews(activity).first()
        var clicks = 0
        host.addView(Button(activity).apply { setOnClickListener { clicks++ } })
        idle()

        hold(host)

        assertEquals(0, clicks)
        assertTrue(opened.isEmpty())
        choose(R.string.launcher_settings, activity)
        assertEquals(
            R.id.settingsFragment,
            activity.findNavController(R.id.nav_host_fragment).currentDestination?.id,
        )
    }

    @Test
    fun swipingAcrossAWidgetIsAHomeGesture() {
        Prefs(app).apply {
            appNameSwipeLeft = "Widget app"
            appPackageSwipeLeft = WIDGET_PACKAGE
            appUserSwipeLeft = Process.myUserHandle().toString()
        }
        val activity = homeWithWidgets(1)
        val host = hostViews(activity).single()
        var clicks = 0
        host.addView(Button(activity).apply { setOnClickListener { clicks++ } })
        idle()

        drag(host, dx = -200 * density, dy = 0f)
        settle()

        assertEquals(listOf(WIDGET_PACKAGE), opened)
        assertEquals(0, clicks)
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun swipingUpAcrossAWidgetIsAHomeGestureWhenThePageFits() {
        val activity = swipeUpHome(widgets = 1)
        drag(hostViews(activity).single(), dx = 0f, dy = -100 * density)
        settle()
        assertEquals(listOf(WIDGET_PACKAGE), opened)
    }

    @Test
    fun anOverflowingPageScrollsUnderASwipeAcrossAWidget() {
        val activity = swipeUpHome(widgets = 3, heightDp = 360)
        val page = activity.findViewById<View>(R.id.widgetScroll)
        assertTrue(page.canScrollVertically(1))

        drag(hostViews(activity).first(), dx = 0f, dy = -100 * density)
        settle()
        assertTrue(page.scrollY > 0)
        assertTrue(opened.isEmpty())
    }

    @Test
    fun swipingPastTheEndOfAnOverflowingPageIsAHomeGesture() {
        val activity = swipeUpHome(widgets = 3, heightDp = 360)
        val page = activity.findViewById<ViewGroup>(R.id.widgetScroll)
        page.scrollTo(0, page.getChildAt(0).height - page.height)
        idle()
        assertFalse(page.canScrollVertically(1))
        drag(hostViews(activity).last(), dx = 0f, dy = -100 * density)
        settle()
        assertEquals(listOf(WIDGET_PACKAGE), opened)
    }

    @Test
    fun aListInsideAWidgetScrollsInsteadOfTriggeringAHomeGesture() {
        val activity = swipeUpHome(widgets = 1)
        val host = hostViews(activity).single()
        val list = ListView(activity).apply {
            adapter = ArrayAdapter(activity, android.R.layout.simple_list_item_1, (1..60).map { "Row $it" })
        }
        host.addView(list, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
        idle()
        assertTrue(list.canScrollVertically(1))

        drag(host, dx = 0f, dy = -100 * density)
        settle()

        assertTrue(opened.isEmpty())
        assertTrue(list.canScrollVertically(-1))
    }

    @Test
    fun draggingTheResizeHandleChangesTheHeightAndATapSavesIt() {
        val activity = homeWithWidgets(1)
        val host = hostViews(activity).single()
        hold(host)
        choose(R.string.widget_resize, activity)

        val frame = host.parent as WidgetFrame
        assertTrue(frame.isResizing)
        val overlay = frame.getChildAt(1) as ViewGroup
        drag(overlay.getChildAt(0), dx = 0f, dy = 100 * density)
        assertEquals(284, frame.heightDp)

        tap(overlay)
        settle()
        assertFalse(frame.isResizing)
        assertEquals(284, Prefs(app).homeWidgets.single().heightDp)
        assertEquals((284 * density).toInt(), frame.height)
        assertTrue(opened.isEmpty())

        // The widget itself is told its new size, so it can lay itself out for it.
        assertEquals(reportedHeights.first() + 100, reportedHeights.last())
    }

    @Test
    fun theDrawerAlwaysOffersBlauncherSettings() {
        val activity = homeWithWidgets(3)
        activity.findViewById<LinearLayout>(R.id.homeDock).getChildAt(0).performClick()
        settle()
        val list = activity.findViewById<RecyclerView>(R.id.appList)
        val rows = (list.adapter as AppDrawerAdapter)
        assertTrue(rows.appFilteredList.any { it is AppModel.LauncherSettings })

        activity.findViewById<EditText>(R.id.searchInput).setText("sett")
        settle()
        val position = rows.appFilteredList.indexOfFirst { it is AppModel.LauncherSettings }
        assertTrue(position >= 0)
        val row = list.findViewHolderForAdapterPosition(position)
        assertNotNull(row)
        row!!.itemView.performClick()
        settle()
        assertEquals(
            R.id.settingsFragment,
            activity.findNavController(R.id.nav_host_fragment).currentDestination?.id,
        )
    }

    @Test
    fun holdingAConfigurableWidgetWithoutReconfigurableFlagStillOffersWidgetSettings() {
        val activity = homeWithWidgets(
            count = 1,
            configure = ComponentName(WIDGET_PACKAGE, "$WIDGET_PACKAGE.Configure"),
            widgetFeatures = 0,
        )
        hold(hostViews(activity).single())

        choose(R.string.widget_reconfigure, activity)

        assertEquals(listOf(1 to MainActivity.REQUEST_RECONFIGURE_WIDGET), configured)
    }

    @Test
    fun holdingAReconfigurableWidgetOffersWidgetSettings() {
        val activity = homeWithWidgets(
            count = 1,
            configure = ComponentName(WIDGET_PACKAGE, "$WIDGET_PACKAGE.Configure"),
            widgetFeatures = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE,
        )
        hold(hostViews(activity).single())

        choose(R.string.widget_reconfigure, activity)

        assertEquals(listOf(1 to MainActivity.REQUEST_RECONFIGURE_WIDGET), configured)
    }

    @Test
    fun holdingAWidgetWithoutConfigurationOffersOpeningItsApp() {
        val activity = homeWithWidgets(count = 1)
        hold(hostViews(activity).single())

        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val labels = (0 until dialog.listView.adapter.count).map { dialog.listView.adapter.getItem(it).toString() }
        assertFalse(labels.contains(activity.getString(R.string.widget_reconfigure)))
        val openLabel = labels.firstOrNull { it.startsWith("Open ") }
        assertNotNull(openLabel)
        val pos = labels.indexOf(openLabel)
        dialog.listView.performItemClick(dialog.listView.getChildAt(pos), pos, dialog.listView.adapter.getItemId(pos))
        settle()

        assertEquals(listOf(WIDGET_PACKAGE), opened)
    }

    @Test
    fun configurationIsSkippedOnlyWhenOptionalAndReconfigurable() {
        val optional = AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL
        val reconfigurable = AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE
        fun info(features: Int) = AppWidgetProviderInfo().apply {
            configure = ComponentName(WIDGET_PACKAGE, "Configure")
            widgetFeatures = features
        }
        assertTrue(HomeWidgetHost.needsConfiguration(info(0)))
        assertTrue(HomeWidgetHost.needsConfiguration(info(optional)))
        assertTrue(HomeWidgetHost.needsConfiguration(info(reconfigurable)))
        assertFalse(HomeWidgetHost.needsConfiguration(info(optional or reconfigurable)))
        assertFalse(HomeWidgetHost.needsConfiguration(AppWidgetProviderInfo()))
    }

    @Test
    fun uninstallingAnAppRemovesItsHomeWidgetAndKeepsOtherWidgets() {
        installWidgetApp(OTHER_WIDGET_PACKAGE)
        val manager = shadowOf(AppWidgetManager.getInstance(app))
        manager.addBoundWidget(1, widgetInfo(packageName = WIDGET_PACKAGE))
        manager.addBoundWidget(2, widgetInfo(packageName = OTHER_WIDGET_PACKAGE))
        Prefs(app).homeWidgets = listOf(
            HomeWidget(appWidgetId = 1, label = "Deleted app widget"),
            HomeWidget(appWidgetId = 2, label = "Kept app widget"),
        )
        val activity = activityRule.buildMainActivity()
        settle()
        assertEquals(2, hostViews(activity).size)

        // Package removal often reaches LauncherApps before AppWidgetManager unbinds the widget.
        Shadow.extract<ShadowLauncherApps>(app.getSystemService(LauncherApps::class.java))
            .notifyPackageRemoved(WIDGET_PACKAGE)
        settle()

        assertEquals(listOf(2), hostViews(activity).map { it.appWidgetId })
        assertEquals(listOf(2), Prefs(app).homeWidgets.map { it.appWidgetId })
        assertTrue(1 in deletedWidgetIds)
        assertNull(ShadowDialog.getLatestDialog())
    }

    @Test
    fun uninstallingTheOnlyWidgetsAppHidesTheWidgetContainer() {
        val activity = homeWithWidgets(1)
        val container = activity.findViewById<ViewGroup>(R.id.widgetContainer)
        assertTrue(container.isVisible)

        Shadow.extract<ShadowLauncherApps>(app.getSystemService(LauncherApps::class.java))
            .notifyPackageRemoved(WIDGET_PACKAGE)
        settle()

        assertTrue(hostViews(activity).isEmpty())
        assertFalse(container.isVisible)
        assertTrue(Prefs(app).homeWidgets.isEmpty())
        assertTrue(1 in deletedWidgetIds)
    }

    @Test
    fun hostOnAppWidgetRemovedRemovesWidgetFromHomeAndPrefs() {
        val activity = homeWithWidgets(1)
        val container = activity.findViewById<ViewGroup>(R.id.widgetContainer)
        assertTrue(container.isVisible)

        HomeWidgetHost.get(app).onAppWidgetRemoved(1)
        settle()

        assertTrue(hostViews(activity).isEmpty())
        assertFalse(container.isVisible)
        assertTrue(Prefs(app).homeWidgets.isEmpty())
    }

    @Test
    fun missingWidgetFallsBackToCleanRemovalInsteadOfErrorView() {
        val activity = homeWithWidgets(1)
        val hostView = hostViews(activity).single()

        unboundWidgetIds += 1
        val errorView = ReflectionHelpers.callInstanceMethod<View>(hostView, "getErrorView")
        settle()

        assertFalse(errorView is TextView)
        assertTrue(hostViews(activity).isEmpty())
        assertTrue(Prefs(app).homeWidgets.isEmpty())
        assertFalse(activity.findViewById<ViewGroup>(R.id.widgetContainer).isVisible)
    }

    @Test
    fun nullProviderChangeRemovesWidgetInsteadOfShowingError() {
        val activity = homeWithWidgets(1)

        ReflectionHelpers.callInstanceMethod<Unit>(
            HomeWidgetHost.get(app),
            "onProviderChanged",
            ClassParameter(Int::class.javaPrimitiveType, 1),
            ClassParameter(AppWidgetProviderInfo::class.java, null),
        )
        settle()

        assertTrue(hostViews(activity).isEmpty())
        assertTrue(Prefs(app).homeWidgets.isEmpty())
        assertFalse(activity.findViewById<ViewGroup>(R.id.widgetContainer).isVisible)
    }

    @Test
    fun installedWidgetErrorViewDoesNotRemoveWidget() {
        val activity = homeWithWidgets(1)
        val hostView = hostViews(activity).single()

        val errorView = ReflectionHelpers.callInstanceMethod<View>(hostView, "getErrorView")
        settle()

        assertTrue(errorView is TextView)
        assertEquals(listOf(1), hostViews(activity).map { it.appWidgetId })
        assertEquals(listOf(1), Prefs(app).homeWidgets.map { it.appWidgetId })
    }

    @Test
    fun settingsPrunesWidgetsWhoseAppWasUninstalled() {
        val activity = homeWithWidgets(1)
        activity.findNavController(R.id.nav_host_fragment)
            .navigate(R.id.action_mainFragment_to_settingsFragment)
        settle()

        unboundWidgetIds += 1
        HomeWidgetHost.get(app).onAppWidgetRemoved(1)
        settle()

        assertTrue(Prefs(app).homeWidgets.isEmpty())
        assertTrue(activity.findViewById<View>(R.id.widgetsEmptyState).isVisible)
        assertEquals(0, activity.findViewById<ViewGroup>(R.id.widgetList).childCount)
    }

    private fun swipeUpHome(widgets: Int, heightDp: Int = 184): MainActivity {
        Prefs(app).apply {
            appNameSwipeUp = "Widget app"
            appPackageSwipeUp = WIDGET_PACKAGE
            appUserSwipeUp = Process.myUserHandle().toString()
        }
        return homeWithWidgets(widgets, heightDp)
    }

    private fun homeWithWidgets(
        count: Int,
        heightDp: Int = 184,
        configure: ComponentName? = null,
        widgetFeatures: Int = 0,
    ): MainActivity {
        val manager = shadowOf(AppWidgetManager.getInstance(app))
        val widgets = (1..count).map { id ->
            manager.addBoundWidget(id, widgetInfo(configure = configure, widgetFeatures = widgetFeatures))
            HomeWidget(appWidgetId = id, label = "Widget $id", heightDp = heightDp)
        }
        Prefs(app).homeWidgets = widgets
        return activityRule.buildMainActivity().also {
            settle()
            assertEquals(count, hostViews(it).size)
        }
    }

    private fun widgetInfo(
        packageName: String = WIDGET_PACKAGE,
        configure: ComponentName? = null,
        widgetFeatures: Int = 0,
    ) = AppWidgetProviderInfo().apply {
        provider = ComponentName(packageName, "$packageName.Provider")
        this.configure = configure
        this.widgetFeatures = widgetFeatures
        providerInfo = ActivityInfo().apply {
            this.packageName = packageName
            name = "$packageName.Provider"
            applicationInfo = widgetApplication(packageName)
        }
    }

    private var AppWidgetProviderInfo.providerInfo: ActivityInfo
        get() = ReflectionHelpers.getField(this, "providerInfo")
        set(value) = ReflectionHelpers.setField(this, "providerInfo", value)

    private fun widgetApplication(packageName: String = WIDGET_PACKAGE) = ApplicationInfo().apply {
        this.packageName = packageName
        uid = Process.myUid()
    }

    private fun installWidgetApp(packageName: String = WIDGET_PACKAGE) {
        val activityInfo = ActivityInfo().apply {
            this.packageName = packageName
            name = "$packageName.Main"
            applicationInfo = widgetApplication(packageName)
        }
        // Hidden classes with a constructor that changes between Android versions: fill in what
        // matters by type.
        val internalClass = Class.forName("android.content.pm.LauncherActivityInfoInternal")
        val constructor = internalClass.declaredConstructors.first { ActivityInfo::class.java in it.parameterTypes }
        constructor.isAccessible = true
        val internal = constructor.newInstance(*constructor.parameterTypes.map { type ->
            when (type) {
                ActivityInfo::class.java -> activityInfo
                UserHandle::class.java -> Process.myUserHandle()
                Boolean::class.javaPrimitiveType -> false
                Int::class.javaPrimitiveType -> 0
                else -> null
            }
        }.toTypedArray())
        val launcherActivity = ReflectionHelpers.callConstructor(
            LauncherActivityInfo::class.java,
            ClassParameter(Context::class.java, app),
            ClassParameter(internalClass, internal),
        )
        Shadow.extract<ShadowLauncherApps>(app.getSystemService(LauncherApps::class.java))
            .addActivity(Process.myUserHandle(), launcherActivity)
    }

    private fun hostViews(activity: MainActivity): List<BlauncherWidgetHostView> {
        val container = activity.findViewById<ViewGroup>(R.id.widgetContainer)
        return (0 until container.childCount).map {
            (container.getChildAt(it) as ViewGroup).getChildAt(0) as BlauncherWidgetHostView
        }
    }

    private fun choose(label: Int, activity: MainActivity) {
        val dialog = ShadowDialog.getLatestDialog() as AlertDialog
        val list = dialog.listView
        val position = (0 until list.adapter.count).first { list.adapter.getItem(it) == activity.getString(label) }
        list.performItemClick(list.getChildAt(position), position, list.adapter.getItemId(position))
        settle()
    }

    private fun tap(view: View) = gesture(view) { send -> send(MotionEvent.ACTION_UP, 0f, 0f) }

    private fun hold(view: View) = gesture(view) { send ->
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ViewConfiguration.getLongPressTimeout() + 50L))
        send(MotionEvent.ACTION_UP, 0f, 0f)
        idle()
    }

    private fun drag(view: View, dx: Float, dy: Float) = gesture(view) { send ->
        val steps = 10
        for (step in 1..steps) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(16))
            send(MotionEvent.ACTION_MOVE, dx * step / steps, dy * step / steps)
        }
        send(MotionEvent.ACTION_UP, dx, dy)
        idle()
    }

    /** Touches the middle of [view] through the whole window, as a finger would. */
    private fun gesture(view: View, moves: (send: (Int, Float, Float) -> Unit) -> Unit) {
        val root = view.rootView as ViewGroup
        val bounds = Rect(0, 0, view.width, view.height)
        root.offsetDescendantRectToMyCoords(view, bounds)
        val downTime = SystemClock.uptimeMillis()
        fun send(action: Int, dx: Float, dy: Float) {
            val event = MotionEvent.obtain(
                downTime, SystemClock.uptimeMillis(), action,
                bounds.exactCenterX() + dx, bounds.exactCenterY() + dy, 0,
            )
            root.dispatchTouchEvent(event)
            event.recycle()
        }
        send(MotionEvent.ACTION_DOWN, 0f, 0f)
        moves(::send)
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))

    private companion object {
        const val WIDGET_PACKAGE = "com.example.widgets"
        const val OTHER_WIDGET_PACKAGE = "com.example.otherwidgets"
        val opened = mutableListOf<String>()
        val reportedHeights = mutableListOf<Int>()
        val configured = mutableListOf<Pair<Int, Int>>()
        val deletedWidgetIds = mutableListOf<Int>()
        val unboundWidgetIds = mutableSetOf<Int>()
    }
}

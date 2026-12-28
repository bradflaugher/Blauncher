package app.olauncher.helper

import android.annotation.SuppressLint
import android.app.Activity
import android.app.ActivityOptions
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Bundle
import android.os.DeadObjectException
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.SizeF
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import app.olauncher.data.HomeWidget
import app.olauncher.data.Prefs
import java.util.concurrent.CopyOnWriteArraySet
import kotlin.math.abs

/**
 * One widget on Home. The widget's own buttons and lists get every tap first; what they leave
 * over behaves like the rest of Home:
 *
 * - a tap on a part the widget doesn't handle is a click (Home opens the widget's app),
 * - holding anywhere on it is a long click (Home opens the widget's menu),
 * - a swipe that the widget has no list to scroll with is reported to [onSwipe], so the Home
 *   gestures keep working on a screen full of widgets.
 */
class BlauncherWidgetHostView(context: Context) : AppWidgetHostView(context) {

    enum class Swipe { LEFT, RIGHT, UP, DOWN }

    var onSwipe: ((Swipe) -> Unit)? = null

    private var downX = 0f
    private var downY = 0f
    private var moved = false
    private var swiping = false
    private var longPressFired = false
    private var overScrollable = false
    private var velocityTracker: VelocityTracker? = null
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val minFlingVelocity = ViewConfiguration.get(context).scaledMinimumFlingVelocity
    private val minSwipeDistance = MIN_SWIPE_DP * resources.displayMetrics.density
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()

    private val longPressRunnable = Runnable {
        // performLongClick also gives the haptic tick.
        longPressFired = performLongClick()
    }

    // Followed here because it is the only place that sees the whole gesture. When nothing inside
    // the widget takes the finger going down, onInterceptTouchEvent never hears of it again, not
    // even that it was lifted, and a plain tap would turn into a long press.
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                moved = false
                swiping = false
                longPressFired = false
                overScrollable = hasScrollableAt(this, ev.x, ev.y)
                // The page of widgets gets the gesture back below, if it turns out to be its own.
                parent?.requestDisallowInterceptTouchEvent(true)
                velocityTracker?.recycle()
                velocityTracker = VelocityTracker.obtain()
                removeCallbacks(longPressRunnable)
                if (isLongClickable) postDelayed(longPressRunnable, longPressTimeout)
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                moved = true
                swiping = false
                removeCallbacks(longPressRunnable)
            }

            MotionEvent.ACTION_MOVE -> {
                val dx = abs(ev.x - downX)
                val dy = abs(ev.y - downY)
                if (!moved && !longPressFired && (dx > touchSlop || dy > touchSlop)) {
                    moved = true
                    // A list inside the widget scrolls itself. Otherwise the page scrolls while
                    // it can, and a swipe past either end of it is a Home gesture.
                    val pageScrolls = dy >= dx && !overScrollable && pageCanScroll(up = ev.y < downY)
                    if (pageScrolls) parent?.requestDisallowInterceptTouchEvent(false)
                    swiping = !pageScrolls && (dx > dy || !overScrollable)
                    removeCallbacks(longPressRunnable)
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> removeCallbacks(longPressRunnable)
        }
        velocityTracker?.addMovement(ev)
        val handled = super.dispatchTouchEvent(ev)
        if (ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) {
            velocityTracker?.recycle()
            velocityTracker = null
        }
        return handled
    }

    /** Takes the gesture from the widget once it is a long press or a Home swipe. */
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = longPressFired || swiping

    /** Only sees touches nothing inside the widget handled, or that were taken from it above. */
    @SuppressLint("ClickableViewAccessibility") // performClick is called for a tap.
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            when {
                longPressFired -> {}
                swiping -> swipeOf(event)?.let { onSwipe?.invoke(it) }
                !moved -> performClick()
            }
        }
        return true
    }

    private fun swipeOf(up: MotionEvent): Swipe? {
        val tracker = velocityTracker ?: return null
        tracker.computeCurrentVelocity(1000)
        val dx = up.x - downX
        val dy = up.y - downY
        val horizontal = abs(dx) > abs(dy)
        val distance = if (horizontal) dx else dy
        val velocity = if (horizontal) tracker.xVelocity else tracker.yVelocity
        if (abs(distance) < minSwipeDistance || abs(velocity) < minFlingVelocity) return null
        return when {
            horizontal -> if (distance > 0) Swipe.RIGHT else Swipe.LEFT
            else -> if (distance > 0) Swipe.DOWN else Swipe.UP
        }
    }

    /** Whether a drag [up] (or down) would scroll something this widget sits in. */
    private fun pageCanScroll(up: Boolean): Boolean {
        var ancestor = parent
        while (ancestor is View) {
            if (ancestor.canScrollVertically(if (up) 1 else -1)) return true
            ancestor = ancestor.parent
        }
        return false
    }

    private fun hasScrollableAt(group: ViewGroup, x: Float, y: Float): Boolean {
        for (i in 0 until group.childCount) {
            val child = group.getChildAt(i)
            if (child.visibility != VISIBLE) continue
            val childX = x + group.scrollX - child.x
            val childY = y + group.scrollY - child.y
            if (childX < 0 || childY < 0 || childX >= child.width || childY >= child.height) continue
            if (child.canScrollVertically(1) || child.canScrollVertically(-1)) return true
            if (child is ViewGroup && hasScrollableAt(child, childX, childY)) return true
        }
        return false
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        removeCallbacks(longPressRunnable)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(longPressRunnable)
        super.onDetachedFromWindow()
    }

    override fun getErrorView(): View {
        val id = appWidgetId
        if (id != AppWidgetManager.INVALID_APPWIDGET_ID &&
            (appWidgetInfo == null || !HomeWidgetHost.isWidgetAvailable(context, id))
        ) {
            post { HomeWidgetHost.handleWidgetRemoved(context, id) }
            return View(context)
        }
        return super.getErrorView()
    }

    fun applyMonochrome(enabled: Boolean) {
        if (enabled) {
            val paint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
            setLayerType(View.LAYER_TYPE_HARDWARE, paint)
        } else {
            setLayerType(View.LAYER_TYPE_NONE, null)
        }
    }

    fun updateSizeDp(widthDp: Float, heightDp: Float) {
        if (widthDp <= 0f || heightDp <= 0f) return
        try {
            updateAppWidgetSize(Bundle(), listOf(SizeF(widthDp, heightDp)))
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val MIN_SWIPE_DP = 40f
    }
}

/**
 * Application-scoped Android [AppWidgetHost] wrapper for Blauncher's optional Home widgets.
 */
object HomeWidgetHost {
    private const val HOST_ID = 0x424C4155 // "BLAU"

    @Volatile
    private var host: AppWidgetHost? = null

    @Volatile
    private var hostContext: Context? = null

    private val mainHandler = Handler(Looper.getMainLooper())
    private val changeListeners = CopyOnWriteArraySet<() -> Unit>()

    fun addWidgetsChangedListener(listener: () -> Unit) {
        changeListeners += listener
    }

    fun removeWidgetsChangedListener(listener: () -> Unit) {
        changeListeners -= listener
    }

    private fun notifyWidgetsChanged() {
        val dispatch = Runnable {
            changeListeners.forEach { it() }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) dispatch.run()
        else mainHandler.post(dispatch)
    }

    fun get(context: Context): AppWidgetHost {
        val appContext = context.applicationContext
        val current = host
        if (current != null && hostContext === appContext) return current
        return synchronized(this) {
            val locked = host
            if (locked != null && hostContext === appContext) {
                locked
            } else {
                object : AppWidgetHost(appContext, HOST_ID) {
                    override fun onCreateView(
                        context: Context,
                        appWidgetId: Int,
                        appWidget: AppWidgetProviderInfo?,
                    ): AppWidgetHostView = BlauncherWidgetHostView(context)

                    override fun onAppWidgetRemoved(appWidgetId: Int) {
                        super.onAppWidgetRemoved(appWidgetId)
                        handleWidgetRemoved(appContext, appWidgetId)
                    }

                    override fun onProviderChanged(appWidgetId: Int, appWidget: AppWidgetProviderInfo?) {
                        if (appWidget == null) {
                            handleWidgetRemoved(appContext, appWidgetId)
                            return
                        }
                        super.onProviderChanged(appWidgetId, appWidget)
                    }

                    override fun onProvidersChanged() {
                        super.onProvidersChanged()
                        val prefs = Prefs(appContext)
                        val beforeSize = prefs.homeWidgets.size
                        val after = pruneRemovedWidgets(appContext, prefs)
                        if (after.size != beforeSize) notifyWidgetsChanged()
                    }
                }.also {
                    hostContext = appContext
                    host = it
                }
            }
        }
    }

    fun startListening(context: Context) {
        try {
            get(context).startListening()
        } catch (_: DeadObjectException) {
        } catch (_: Exception) {
        }
    }

    fun stopListening(context: Context) {
        try {
            get(context).stopListening()
        } catch (_: DeadObjectException) {
        } catch (_: Exception) {
        }
    }

    fun deleteWidgetId(context: Context, appWidgetId: Int) {
        if (appWidgetId <= AppWidgetManager.INVALID_APPWIDGET_ID) return
        try {
            get(context).deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
        }
    }

    /** Removes a widget whose app or provider disappeared and refreshes any listening UI. */
    fun handleWidgetRemoved(context: Context, appWidgetId: Int) {
        if (appWidgetId <= AppWidgetManager.INVALID_APPWIDGET_ID) return
        val appContext = context.applicationContext
        val prefs = Prefs(appContext)
        val existed = prefs.homeWidgets.any { it.appWidgetId == appWidgetId }
        if (existed) prefs.removeHomeWidget(appWidgetId)
        deleteWidgetId(appContext, appWidgetId)
        if (existed) notifyWidgetsChanged()
    }

    /**
     * Removes any Home widgets belonging to [packageName] in [user] (plus any already unbound by
     * Android), returning whether at least one widget was removed.
     */
    fun removeWidgetsForPackage(
        context: Context,
        packageName: String,
        user: UserHandle,
        prefs: Prefs = Prefs(context),
    ): Boolean {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return false
        val stored = prefs.homeWidgets
        if (stored.isEmpty()) return false
        val kept = mutableListOf<HomeWidget>()
        val removedIds = mutableListOf<Int>()
        stored.forEach { widget ->
            val info = manager.getAppWidgetInfo(widget.appWidgetId)
            val matchesRemoved = info != null &&
                info.provider.packageName == packageName &&
                info.profile == user
            if (info == null || matchesRemoved || !isProviderAvailable(appContext, manager, info)) {
                removedIds += widget.appWidgetId
            } else {
                kept += widget
            }
        }
        if (removedIds.isEmpty()) return false
        prefs.homeWidgets = kept
        removedIds.forEach { deleteWidgetId(appContext, it) }
        notifyWidgetsChanged()
        return true
    }

    /** Drops stored widgets whose app or provider is no longer installed, returning those kept. */
    fun pruneRemovedWidgets(context: Context, prefs: Prefs = Prefs(context)): List<HomeWidget> {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val stored = prefs.homeWidgets
        if (manager == null || stored.isEmpty()) return stored
        val kept = mutableListOf<HomeWidget>()
        val removedIds = mutableListOf<Int>()
        stored.forEach { widget ->
            val info = manager.getAppWidgetInfo(widget.appWidgetId)
            if (info != null && isProviderAvailable(appContext, manager, info)) {
                kept += widget
            } else {
                removedIds += widget.appWidgetId
            }
        }
        if (removedIds.isNotEmpty()) {
            prefs.homeWidgets = kept
            removedIds.forEach { deleteWidgetId(appContext, it) }
        }
        return kept
    }

    /**
     * Whether [appWidgetId] is still bound to an installed widget provider. Returns true while
     * the widget's profile is paused or locked so work-profile widgets survive quiet mode.
     */
    fun isWidgetAvailable(context: Context, appWidgetId: Int): Boolean {
        if (appWidgetId <= AppWidgetManager.INVALID_APPWIDGET_ID) return false
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext) ?: return true
        val info = manager.getAppWidgetInfo(appWidgetId) ?: return false
        return isProviderAvailable(appContext, manager, info)
    }

    private fun isProviderAvailable(
        context: Context,
        manager: AppWidgetManager,
        info: AppWidgetProviderInfo,
    ): Boolean {
        val profile = info.profile
        if (!isProfileAvailable(context, profile.toString())) return true
        val packageName = info.provider.packageName
        if (isWidgetPackagePresent(context, packageName, profile)) return true
        val installed = try {
            manager.getInstalledProvidersForPackage(packageName, profile)
        } catch (_: Exception) {
            emptyList()
        }
        return installed.any { it.provider == info.provider }
    }

    private fun isWidgetPackagePresent(
        context: Context,
        packageName: String,
        profile: UserHandle,
    ): Boolean {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        if (launcherApps != null) {
            try {
                if (launcherApps.getActivityList(packageName, profile).isNotEmpty()) return true
            } catch (_: Exception) {
            }
            try {
                if (launcherApps.getApplicationInfo(packageName, 0, profile).enabled) return true
            } catch (_: PackageManager.NameNotFoundException) {
            } catch (_: Exception) {
            }
        }
        if (profile == Process.myUserHandle()) {
            try {
                if (context.packageManager.getApplicationInfo(packageName, 0).enabled) return true
            } catch (_: PackageManager.NameNotFoundException) {
            } catch (_: Exception) {
            }
        }
        return false
    }

    /** Whether [info] declares a configuration activity that can be opened for widget settings. */
    fun hasConfiguration(info: AppWidgetProviderInfo): Boolean = info.configure != null

    /** Whether [info]'s own settings explicitly advertise post-add reconfiguration support. */
    fun isReconfigurable(info: AppWidgetProviderInfo): Boolean =
        info.configure != null && info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE != 0

    /**
     * Whether [info]'s settings must be shown before it can be added. They may be skipped only
     * when the widget says so and can still be set up later.
     */
    fun needsConfiguration(info: AppWidgetProviderInfo): Boolean =
        info.configure != null && !(
            isReconfigurable(info) &&
                info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL != 0
            )

    /**
     * Opens the widget's own settings, through the host so a work-profile widget's run in their
     * own profile. The result reaches [activity] as [requestCode]; false if they can't be opened.
     */
    fun startConfiguration(activity: Activity, appWidgetId: Int, requestCode: Int): Boolean = try {
        @Suppress("DEPRECATION") // Its replacements need a newer API than minSdk.
        val options = ActivityOptions.makeBasic().setPendingIntentBackgroundActivityStartMode(
            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
        )
        get(activity).startAppWidgetConfigureActivityForResult(
            activity, appWidgetId, 0, requestCode, options.toBundle(),
        )
        true
    } catch (_: Exception) {
        false
    }

    /** Installed home-screen widgets across active non-private profiles, minus ones that ask not to be listed. */
    fun installedProviders(context: Context): List<AppWidgetProviderInfo> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyList()
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val profiles = userManager?.userProfiles ?: listOf(android.os.Process.myUserHandle())
        return buildList {
            profiles.forEach { profile ->
                if (isPrivateSpaceProfile(context, profile)) return@forEach
                try {
                    manager.getInstalledProvidersForProfile(profile).filterTo(this) {
                        it.widgetCategory and AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN != 0 &&
                            it.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_HIDE_FROM_PICKER == 0
                    }
                } catch (_: Exception) {
                }
            }
        }
    }

    /** Human-readable owning app name for [info], or empty if unavailable. */
    fun providerAppLabel(context: Context, info: AppWidgetProviderInfo): String = try {
        val pm = context.packageManager
        val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
        pm.getApplicationLabel(appInfo)?.toString()?.trim().orEmpty()
    } catch (_: Exception) {
        ""
    }

    /** Human-readable provider label ("Clock · Digital"). */
    fun providerDisplayLabel(context: Context, info: AppWidgetProviderInfo): String {
        val pm = context.packageManager
        val widgetLabel = info.loadLabel(pm)?.toString()?.trim().orEmpty()
        val appLabel = providerAppLabel(context, info)
        return when {
            appLabel.isNotBlank() && widgetLabel.isNotBlank() &&
                !widgetLabel.startsWith(appLabel, ignoreCase = true) -> "$appLabel · $widgetLabel"
            widgetLabel.isNotBlank() -> widgetLabel
            appLabel.isNotBlank() -> appLabel
            else -> info.provider.shortClassName.removePrefix(".")
        }
    }
}

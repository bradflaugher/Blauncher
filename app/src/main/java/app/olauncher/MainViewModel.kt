package app.olauncher

import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.os.SystemClock
import android.os.UserHandle
import android.os.UserManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import app.olauncher.data.AppModel
import app.olauncher.data.Constants
import app.olauncher.data.DockIconSource
import app.olauncher.data.HomeShortcut
import app.olauncher.data.HomeWidget
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.data.WebLink
import app.olauncher.data.WidgetHeight
import app.olauncher.helper.AttemptLimiter
import app.olauncher.helper.HomeWidgetHost
import app.olauncher.helper.SingleLiveEvent
import app.olauncher.helper.SmartOrder
import app.olauncher.helper.getAppsList
import app.olauncher.helper.getPrivateSpaceApps
import app.olauncher.helper.getPrivateSpaceUserHandle
import app.olauncher.helper.isOlauncherDefault
import app.olauncher.helper.isPrivateSpaceLocked
import app.olauncher.helper.openSshLink
import app.olauncher.helper.openWebLink
import app.olauncher.helper.showToast
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch


class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext by lazy { application.applicationContext }
    private val prefs = Prefs(appContext)

    val firstOpen = MutableLiveData<Boolean>()
    val refreshHome = MutableLiveData<Unit>()
    val updateSwipeApps = MutableLiveData<Any>()
    val appList = MutableLiveData<List<AppModel>?>()
    val isOlauncherDefault = MutableLiveData<Boolean>()
    val launcherResetFailed = MutableLiveData<Boolean>()
    val privateSpaceApps = MutableLiveData<List<AppModel>?>()
    val privateSpaceLocked = MutableLiveData<Boolean>()
    val privateSpaceAvailable = MutableLiveData<Boolean>()

    // Suppress backToHomeScreen during Private Space lock/unlock auth
    var isPrivateSpaceToggling = false

    /** Suppress backToHomeScreen while Android's widget bind/configure activity is on screen. */
    var isWidgetBinding = false

    /** Pending widget being bound or configured (retained across activity recreation). */
    var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID
    var pendingWidgetProvider: AppWidgetProviderInfo? = null

    /** Fires with the added widget's display label after bind/configure commits it. */
    val widgetAdded = SingleLiveEvent<String>()

    /** Pending dock button being assigned an app/shortcut/web link from AppDrawerFragment. */
    var pendingDockDraft: HomeShortcut? = null
    /** True when the user explicitly chose (or is editing) an icon and should keep it. */
    var pendingDockCustomIcon = false

    /** Outlives Home's view, so leaving and coming back doesn't cut the parent lock's pause short. */
    val parentGateLimiter = AttemptLimiter(SystemClock::elapsedRealtime)

    fun commitPendingWidget(context: Context): String? {
        val widgetId = pendingWidgetId
        val provider = pendingWidgetProvider
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetProvider = null
        isWidgetBinding = false
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID || provider == null) return null

        val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
        val minHeightDp = (provider.minHeight / density).toInt()
        val height = WidgetHeight.forMinHeightDp(minHeightDp)
        val label = HomeWidgetHost.providerDisplayLabel(context, provider)
        prefs.saveHomeWidget(HomeWidget(appWidgetId = widgetId, label = label, heightDp = height.heightDp))
        refreshHome()
        widgetAdded.value = label
        return label
    }

    fun cancelPendingWidget(context: Context) {
        isWidgetBinding = false
        val widgetId = pendingWidgetId
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        pendingWidgetProvider = null
        if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            HomeWidgetHost.deleteWidgetId(context, widgetId)
        }
    }

    val resetLauncherLiveData = SingleLiveEvent<Unit?>()
    /** Asks Home to put its app sheet away, as pressing the home button does in any launcher. */
    val closeAppSheet = SingleLiveEvent<Unit?>()
    // Home button for recents feature disabled
    // val showRecentApps = SingleLiveEvent<Unit?>()

    fun selectedApp(appModel: AppModel, flag: Int) {
        if (appModel is AppModel.PrivateSpaceHeader) return
        when (flag) {
            Constants.FLAG_LAUNCH_APP -> {
                SmartOrder.recordLaunch(prefs, appModel.category)
                val launched = when (appModel) {
                    is AppModel.PinnedShortcut -> launchShortcut(appModel)
                    is AppModel.App ->
                        launchApp(appModel.appPackage, appModel.activityClassName, appModel.user)

                    is AppModel.Link -> if (WebLink.isSshUrl(appModel.url)) {
                        openSshLink(appContext, appModel.url)
                    } else {
                        openWebLink(appContext, appModel.url)
                    }

                    else -> false
                }
                // Only an app that actually opened rises in its group; a stale shortcut or a
                // paused profile tried again and again must not climb.
                if (launched) SmartOrder.recordAppLaunch(prefs, appModel.identityKey)
            }

            Constants.FLAG_SET_SWIPE_UP_APP -> saveSwipeUpApp(appModel)
            Constants.FLAG_SET_SWIPE_LEFT_APP -> saveSwipeApp(appModel, isLeft = true)
            Constants.FLAG_SET_SWIPE_RIGHT_APP -> saveSwipeApp(appModel, isLeft = false)
            Constants.FLAG_SET_CALENDAR_APP -> saveCalendarApp(appModel)
            Constants.FLAG_SET_PASSWORD_APP -> savePasswordApp(appModel)
            Constants.FLAG_SET_APP_STORE -> saveAppStore(appModel)
            Constants.FLAG_SET_DOCK_SHORTCUT -> saveDockShortcut(appModel)
        }
    }

    private fun saveDockShortcut(appModel: AppModel) {
        val draft = pendingDockDraft ?: HomeShortcut.appDrawer(id = java.util.UUID.randomUUID().toString())
        val keepCustomIcon = pendingDockCustomIcon
        pendingDockDraft = null
        pendingDockCustomIcon = false
        val updated = when (appModel) {
            is AppModel.App -> {
                val suggested = if (keepCustomIcon) null else ShortcutGlyph.suggestForPackage(appModel.appPackage, appModel.appLabel)
                draft.copy(
                    kind = ShortcutKind.APP,
                    label = appModel.appLabel,
                    glyph = if (keepCustomIcon) draft.glyph else (suggested ?: draft.glyph),
                    iconSource = when {
                        keepCustomIcon -> draft.iconSource
                        suggested != null -> DockIconSource.GLYPH
                        else -> DockIconSource.APP_ICON_MONO
                    },
                    packageName = appModel.appPackage,
                    activityClassName = appModel.activityClassName,
                    shortcutId = "",
                    user = appModel.user.toString(),
                    url = "",
                    autoPasswordManager = false,
                    folder = null,
                )
            }

            is AppModel.PinnedShortcut -> {
                val suggested = if (keepCustomIcon) {
                    draft.glyph
                } else {
                    ShortcutGlyph.suggestForSsh(appModel.appLabel, appModel.appLabel)
                        .takeIf { appModel.appPackage.lowercase().contains("connectbot") || appModel.appPackage.lowercase().contains("termux") }
                        ?: ShortcutGlyph.suggestForPackage(appModel.appPackage, appModel.appLabel)
                        ?: draft.glyph
                }
                draft.copy(
                    kind = ShortcutKind.PINNED_SHORTCUT,
                    label = appModel.appLabel,
                    glyph = suggested,
                    iconSource = if (keepCustomIcon) draft.iconSource else DockIconSource.GLYPH,
                    packageName = appModel.appPackage,
                    activityClassName = null,
                    shortcutId = appModel.shortcutId,
                    user = appModel.user.toString(),
                    url = "",
                    autoPasswordManager = false,
                    folder = null,
                )
            }

            is AppModel.Link -> {
                val isSsh = WebLink.isSshUrl(appModel.url)
                val suggested = when {
                    keepCustomIcon -> draft.glyph
                    isSsh -> ShortcutGlyph.suggestForSsh(appModel.url, appModel.appLabel)
                    else -> ShortcutGlyph.suggestForWebUrl(appModel.url, appModel.appLabel)
                }
                val keepCustomSvg = keepCustomIcon && draft.iconSource == DockIconSource.CUSTOM_SVG
                draft.copy(
                    kind = if (isSsh) ShortcutKind.SSH_LINK else ShortcutKind.WEB_LINK,
                    label = appModel.appLabel,
                    glyph = suggested,
                    iconSource = if (keepCustomSvg) DockIconSource.CUSTOM_SVG else DockIconSource.GLYPH,
                    customIconId = if (keepCustomSvg) draft.customIconId else "",
                    packageName = "",
                    activityClassName = null,
                    shortcutId = "",
                    user = "",
                    url = appModel.url,
                    autoPasswordManager = false,
                    folder = null,
                )
            }

            else -> return
        }
        prefs.saveHomeShortcut(updated)
        refreshHome()
    }

    private fun saveAppStore(appModel: AppModel) {
        if (appModel !is AppModel.App || appModel.appPackage.isBlank()) return
        prefs.appStorePackage = appModel.appPackage
    }

    /** Starts a pinned shortcut; returns whether the system accepted it. */
    private fun launchShortcut(appModel: AppModel.PinnedShortcut): Boolean {
        val launcher = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        // Shortcut ids are only unique within their app, so match the package too.
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(appModel.appPackage)
            setQueryFlags(LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED)
        }
        try {
            val shortcut = launcher.getShortcuts(query, appModel.user)
                ?.find { it.id == appModel.shortcutId }
            if (shortcut == null) {
                appContext.showToast(appContext.getString(R.string.app_not_found))
                return false
            }
            launcher.startShortcut(shortcut, null, null)
            return true
        } catch (e: Exception) {
            // A paused profile, a disabled shortcut or a missing target activity all throw here.
            e.printStackTrace()
            appContext.showToast(appContext.getString(R.string.unable_to_open_app))
            return false
        }
    }

    private fun saveSwipeUpApp(appModel: AppModel) {
        val shortcut = appModel as? AppModel.PinnedShortcut
        when (appModel) {
            is AppModel.PrivateSpaceHeader, is AppModel.GroupHeader, is AppModel.Link, is AppModel.AddWebLink, is AppModel.AddSshLink, is AppModel.AddApp, is AppModel.LauncherSettings, is AppModel.PeekHidden -> return
            else -> {
                prefs.appNameSwipeUp = appModel.appLabel
                prefs.appPackageSwipeUp = appModel.appPackage
                prefs.appUserSwipeUp = appModel.user.toString()
                prefs.appActivityClassNameSwipeUp = (appModel as? AppModel.App)?.activityClassName
                prefs.isShortcutSwipeUp = shortcut != null
                prefs.shortcutIdSwipeUp = shortcut?.shortcutId.orEmpty()
            }
        }
        updateSwipeApps()
    }

    private fun saveSwipeApp(appModel: AppModel, isLeft: Boolean) {
        when (appModel) {
            is AppModel.PrivateSpaceHeader, is AppModel.GroupHeader, is AppModel.Link, is AppModel.AddWebLink, is AppModel.AddSshLink, is AppModel.AddApp, is AppModel.LauncherSettings, is AppModel.PeekHidden -> return
            is AppModel.App -> {
                if (isLeft) {
                    prefs.appNameSwipeLeft = appModel.appLabel
                    prefs.appPackageSwipeLeft = appModel.appPackage
                    prefs.appUserSwipeLeft = appModel.user.toString()
                    prefs.appActivityClassNameSwipeLeft = appModel.activityClassName
                    prefs.isShortcutSwipeLeft = false
                    prefs.shortcutIdSwipeLeft = ""
                } else {
                    prefs.appNameSwipeRight = appModel.appLabel
                    prefs.appPackageSwipeRight = appModel.appPackage
                    prefs.appUserSwipeRight = appModel.user.toString()
                    prefs.appActivityClassNameRight = appModel.activityClassName
                    prefs.isShortcutSwipeRight = false
                    prefs.shortcutIdSwipeRight = ""
                }
            }

            is AppModel.PinnedShortcut -> {
                if (isLeft) {
                    prefs.appNameSwipeLeft = appModel.appLabel
                    prefs.appPackageSwipeLeft = appModel.appPackage
                    prefs.appUserSwipeLeft = appModel.user.toString()
                    prefs.appActivityClassNameSwipeLeft = null
                    prefs.isShortcutSwipeLeft = true
                    prefs.shortcutIdSwipeLeft = appModel.shortcutId
                } else {
                    prefs.appNameSwipeRight = appModel.appLabel
                    prefs.appPackageSwipeRight = appModel.appPackage
                    prefs.appUserSwipeRight = appModel.user.toString()
                    prefs.appActivityClassNameRight = null
                    prefs.isShortcutSwipeRight = true
                    prefs.shortcutIdSwipeRight = appModel.shortcutId
                }
            }
        }
        updateSwipeApps()
    }

    private fun saveCalendarApp(appModel: AppModel) {
        if (appModel is AppModel.App) {
            prefs.calendarAppPackage = appModel.appPackage
            prefs.calendarAppUser = appModel.user.toString()
            prefs.calendarAppClassName = appModel.activityClassName
        }
    }

    private fun savePasswordApp(appModel: AppModel) {
        // The picker only hands over apps; anything else is a programming error, not a user one.
        if (appModel !is AppModel.App) return
        prefs.passwordAppName = appModel.appLabel
        prefs.passwordAppPackage = appModel.appPackage
        prefs.passwordAppUser = appModel.user.toString()
        prefs.passwordAppClassName = appModel.activityClassName
        refreshHome()
    }

    fun firstOpen(value: Boolean) {
        firstOpen.postValue(value)
    }

    fun refreshHome() {
        refreshHome.value = Unit
    }

    private fun updateSwipeApps() {
        updateSwipeApps.postValue(Unit)
    }

    /** Starts an app's activity; returns whether the system accepted it. */
    private fun launchApp(packageName: String, activityClassName: String?, userHandle: UserHandle): Boolean {
        val launcher = appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val activityInfo = launcher.getActivityList(packageName, userHandle)

        val isActivityValid = activityClassName.isNullOrBlank().not()
                && activityInfo.any { it.componentName.className == activityClassName }

        val component = if (isActivityValid)
            ComponentName(packageName, activityClassName)
        else {
            when (activityInfo.size) {
                0 -> {
                    appContext.showToast(appContext.getString(R.string.app_not_found))
                    return false
                }

                1 -> ComponentName(packageName, activityInfo[0].name)
                else -> ComponentName(packageName, activityInfo[activityInfo.size - 1].name)
            }.also { prefs.updateAppActivityClassName(packageName, it.className) }
        }

        return try {
            launcher.startMainActivity(component, userHandle, null, null)
            true
        } catch (e: SecurityException) {
            try {
                launcher.startMainActivity(component, android.os.Process.myUserHandle(), null, null)
                true
            } catch (e: Exception) {
                appContext.showToast(appContext.getString(R.string.unable_to_open_app))
                false
            }
        } catch (e: Exception) {
            appContext.showToast(appContext.getString(R.string.unable_to_open_app))
            false
        }
    }

    // The smart order shifts through the day; re-sort cached lists when the drawer opens.
    fun refreshAppOrder() {
        appList.value?.let { apps ->
            val sorted = apps.toMutableList()
            SmartOrder.sort(prefs, sorted)
            if (sorted != apps) appList.value = sorted
        }
        privateSpaceApps.value?.let { apps ->
            val sorted = apps.toMutableList()
            SmartOrder.sort(prefs, sorted)
            if (sorted != apps) privateSpaceApps.value = sorted
        }
    }

    private var appListRefreshJob: Job? = null

    fun getAppList() {
        appListRefreshJob?.cancel()
        appListRefreshJob = viewModelScope.launch {
            appList.value = getAppsList(appContext, prefs)
        }
        getPrivateSpaceAppList()
    }

    fun isOlauncherDefault() {
        isOlauncherDefault.value = isOlauncherDefault(appContext)
    }

    private var privateSpaceRefreshJob: Job? = null

    fun getPrivateSpaceAppList() {
        privateSpaceRefreshJob?.cancel()
        privateSpaceRefreshJob = viewModelScope.launch {
            val handle = getPrivateSpaceUserHandle(appContext)
            privateSpaceAvailable.value = handle != null
            if (handle != null) {
                val locked = isPrivateSpaceLocked(appContext, handle)
                val apps = if (locked) emptyList() else getPrivateSpaceApps(appContext, prefs)
                privateSpaceApps.value = apps
                privateSpaceLocked.value = locked
            } else {
                privateSpaceApps.value = emptyList()
                privateSpaceLocked.value = true
            }
        }
    }

    fun openPrivateSpaceSettings() {
        try {
            val intent = Intent("android.settings.PRIVATE_SPACE_SETTINGS")
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
        } catch (_: Exception) {
            try {
                val intent = Intent(android.provider.Settings.ACTION_SECURITY_SETTINGS)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                appContext.startActivity(intent)
            } catch (_: Exception) {
                appContext.showToast(appContext.getString(R.string.unable_to_open_app))
            }
        }
    }

    fun togglePrivateSpaceLock() {
        val handle = getPrivateSpaceUserHandle(appContext) ?: return
        try {
            isPrivateSpaceToggling = true
            val userManager = appContext.getSystemService(Context.USER_SERVICE) as UserManager
            val currentlyLocked = userManager.isQuietModeEnabled(handle)
            userManager.requestQuietModeEnabled(!currentlyLocked, handle)
        } catch (e: Exception) {
            isPrivateSpaceToggling = false
            e.printStackTrace()
        }
    }
}

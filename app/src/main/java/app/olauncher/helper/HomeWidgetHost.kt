package app.olauncher.helper

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.os.Bundle
import android.os.DeadObjectException
import android.os.UserManager
import android.util.SizeF
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.abs

/**
 * Custom [AppWidgetHostView] that lets the user long-press a widget to resize, move or remove it
 * without interfering with normal taps or vertical scrolling inside the widget.
 */
class BlauncherWidgetHostView(context: Context) : AppWidgetHostView(context) {

    var onWidgetLongPress: (() -> Unit)? = null

    private var downX = 0f
    private var downY = 0f
    private var longPressFired = false
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val longPressTimeout = ViewConfiguration.getLongPressTimeout().toLong()

    private val longPressRunnable = Runnable {
        longPressFired = true
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        onWidgetLongPress?.invoke()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = ev.x
                downY = ev.y
                longPressFired = false
                if (onWidgetLongPress != null) {
                    postDelayed(longPressRunnable, longPressTimeout)
                }
            }

            MotionEvent.ACTION_MOVE -> {
                if (abs(ev.x - downX) > touchSlop || abs(ev.y - downY) > touchSlop) {
                    removeCallbacks(longPressRunnable)
                }
            }

            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                removeCallbacks(longPressRunnable)
                if (longPressFired) {
                    longPressFired = false
                    return true
                }
            }
        }
        return longPressFired
    }

    override fun cancelLongPress() {
        super.cancelLongPress()
        removeCallbacks(longPressRunnable)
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
            updateAppWidgetSize(Bundle.EMPTY, listOf(SizeF(widthDp, heightDp)))
        } catch (_: Exception) {
        }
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
        if (appWidgetId < 0) return
        try {
            get(context).deleteAppWidgetId(appWidgetId)
        } catch (_: Exception) {
        }
    }

    /** All installed widget providers across active non-private profiles. */
    fun installedProviders(context: Context): List<AppWidgetProviderInfo> {
        val manager = AppWidgetManager.getInstance(context) ?: return emptyList()
        val userManager = context.getSystemService(Context.USER_SERVICE) as? UserManager
        val profiles = userManager?.userProfiles ?: listOf(android.os.Process.myUserHandle())
        return buildList {
            profiles.forEach { profile ->
                if (isPrivateSpaceProfile(context, profile)) return@forEach
                try {
                    addAll(manager.getInstalledProvidersForProfile(profile))
                } catch (_: Exception) {
                }
            }
        }
    }

    /** Human-readable provider label ("Clock · Digital"). */
    fun providerDisplayLabel(context: Context, info: AppWidgetProviderInfo): String {
        val pm = context.packageManager
        val widgetLabel = info.loadLabel(pm)?.toString()?.trim().orEmpty()
        val appLabel = try {
            val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
            pm.getApplicationLabel(appInfo)?.toString()?.trim().orEmpty()
        } catch (_: Exception) {
            ""
        }
        return when {
            appLabel.isNotBlank() && widgetLabel.isNotBlank() &&
                !widgetLabel.startsWith(appLabel, ignoreCase = true) -> "$appLabel · $widgetLabel"
            widgetLabel.isNotBlank() -> widgetLabel
            appLabel.isNotBlank() -> appLabel
            else -> info.provider.shortClassName.removePrefix(".")
        }
    }
}

package app.olauncher.helper

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.pm.LauncherApps
import android.os.Bundle
import app.olauncher.R
import app.olauncher.data.HomeWidget
import app.olauncher.data.Prefs
import app.olauncher.data.WidgetHeight

/** Invisible confirmation step for system pin requests (shortcuts and optional Home widgets). */
class PinItemActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Set window to be transparent
        window.setBackgroundDrawable(null)

        val launcherApps = getSystemService(LauncherApps::class.java)
        val pinItemRequest = launcherApps.getPinItemRequest(intent)

        when (pinItemRequest != null) {
            true -> handleRequestType(pinItemRequest)
            false -> showToast(R.string.pin_invalid_request)
        }

        finish()
    }

    private fun handleRequestType(pinItemRequest: LauncherApps.PinItemRequest) {
        when (pinItemRequest.requestType) {
            LauncherApps.PinItemRequest.REQUEST_TYPE_SHORTCUT ->
                handleShortcutRequest(pinItemRequest)

            LauncherApps.PinItemRequest.REQUEST_TYPE_APPWIDGET ->
                handleWidgetRequest(pinItemRequest)

            else -> showToast(R.string.pin_unknown_request)
        }
    }

    private fun handleShortcutRequest(pinItemRequest: LauncherApps.PinItemRequest) {
        val shortcutInfo = pinItemRequest.shortcutInfo
        if (shortcutInfo != null) {
            val success = pinItemRequest.accept()
            val message = when (success) {
                true -> R.string.pin_shortcut_pinned
                false -> R.string.pin_shortcut_failed
            }
            showToast(message)
        } else {
            showToast(R.string.pin_invalid_shortcut)
        }
    }

    private fun handleWidgetRequest(pinItemRequest: LauncherApps.PinItemRequest) {
        val prefs = Prefs(this)
        if (prefs.homeWidgets.size >= HomeWidget.MAX_COUNT) {
            showToast(R.string.widget_max_reached)
            return
        }
        val providerInfo = pinItemRequest.getAppWidgetProviderInfo(this)
        if (providerInfo == null) {
            showToast(R.string.pin_widget_failed)
            return
        }
        val host = HomeWidgetHost.get(this)
        val widgetId = host.allocateAppWidgetId()
        val extras = Bundle().apply {
            putInt(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        }
        if (pinItemRequest.accept(extras)) {
            val density = resources.displayMetrics.density.coerceAtLeast(1f)
            val minHeightDp = (providerInfo.minHeight / density).toInt()
            val height = WidgetHeight.forMinHeightDp(minHeightDp)
            val label = HomeWidgetHost.providerDisplayLabel(this, providerInfo)
            prefs.saveHomeWidget(HomeWidget(appWidgetId = widgetId, label = label, heightDp = height.heightDp))
            showToast(R.string.pin_widget_pinned)
        } else {
            HomeWidgetHost.deleteWidgetId(this, widgetId)
            showToast(R.string.pin_widget_failed)
        }
    }
}

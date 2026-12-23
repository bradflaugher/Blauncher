package app.olauncher.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import androidx.appcompat.app.AlertDialog
import app.olauncher.MainActivity
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.HomeWidget
import app.olauncher.data.Prefs
import app.olauncher.data.WidgetHeight
import app.olauncher.helper.HomeWidgetHost
import app.olauncher.helper.showToast

/** The menu for one Home widget, the same from Home (holding the widget) and from Settings. */
class WidgetActions(
    private val activity: Activity,
    private val prefs: Prefs,
    private val viewModel: MainViewModel,
    private val onChanged: () -> Unit,
) {

    /**
     * [onResize] replaces the preset heights with the caller's own way to resize, and
     * [onOpenSettings] adds a way to Settings, which a screen full of widgets may otherwise hide.
     */
    fun show(
        widget: HomeWidget,
        onResize: (() -> Unit)? = null,
        onOpenSettings: (() -> Unit)? = null,
    ) {
        val all = prefs.homeWidgets
        val index = all.indexOfFirst { it.appWidgetId == widget.appWidgetId }
        if (index < 0) return
        val current = all[index]
        val info = AppWidgetManager.getInstance(activity)?.getAppWidgetInfo(widget.appWidgetId)
        val resize: () -> Unit = onResize ?: ({ showHeightPresets(current) })
        val actions = buildList<Pair<Int, () -> Unit>> {
            add(R.string.widget_resize to resize)
            if (index > 0) add(R.string.widget_move_up to { moveWidget(widget, -1) })
            if (index < all.lastIndex) add(R.string.widget_move_down to { moveWidget(widget, 1) })
            if (info != null && HomeWidgetHost.isReconfigurable(info)) {
                add(R.string.widget_reconfigure to { reconfigure(widget) })
            }
            add(R.string.remove to { removeWidget(widget) })
            if (onOpenSettings != null) add(R.string.launcher_settings to onOpenSettings)
        }
        AlertDialog.Builder(activity)
            .setTitle(widget.label.ifBlank { activity.getString(R.string.home_widgets) })
            .setItems(actions.map { activity.getString(it.first) }.toTypedArray()) { _, which ->
                actions[which].second()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    fun showHeightPresets(widget: HomeWidget) {
        val presets = WidgetHeight.entries
        AlertDialog.Builder(activity)
            .setTitle(R.string.widget_resize)
            .setSingleChoiceItems(
                presets.map { activity.getString(it.labelRes) }.toTypedArray(),
                presets.indexOf(WidgetHeight.nearest(widget.heightDp)),
            ) { dialog, which ->
                prefs.saveHomeWidget(widget.copy(heightDp = presets[which].heightDp))
                onChanged()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun moveWidget(widget: HomeWidget, delta: Int) {
        prefs.moveHomeWidget(widget.appWidgetId, delta)
        onChanged()
    }

    private fun reconfigure(widget: HomeWidget) {
        viewModel.isWidgetBinding = true
        val opened = HomeWidgetHost.startConfiguration(
            activity, widget.appWidgetId, MainActivity.REQUEST_RECONFIGURE_WIDGET,
        )
        if (!opened) {
            viewModel.isWidgetBinding = false
            activity.showToast(R.string.unable_to_open_app)
        }
    }

    private fun removeWidget(widget: HomeWidget) {
        HomeWidgetHost.deleteWidgetId(activity, widget.appWidgetId)
        prefs.removeHomeWidget(widget.appWidgetId)
        onChanged()
        activity.showToast(R.string.widget_removed)
    }
}

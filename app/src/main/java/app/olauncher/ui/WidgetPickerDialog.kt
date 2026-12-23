package app.olauncher.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.graphics.drawable.Drawable
import android.os.Process
import android.text.TextUtils
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.R
import app.olauncher.helper.HomeWidgetHost
import app.olauncher.helper.ioDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil

/**
 * Searchable in-app widget picker listing all installed Android widget providers grouped by app.
 * Names and previews come from other apps' packages, so both are read off the main thread, and a
 * preview only once its row is on screen.
 */
object WidgetPickerDialog {

    private class ProviderEntry(
        val info: AppWidgetProviderInfo,
        val appLabel: String,
        val widgetLabel: String,
        val description: String,
    ) {
        val searchText: String = "$appLabel $widgetLabel ${info.provider.packageName}".lowercase()
    }

    fun show(
        context: Context,
        onProviderPicked: (AppWidgetProviderInfo) -> Unit,
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_widget_picker, null)
        val searchInput = view.findViewById<EditText>(R.id.widgetSearchInput)
        val list = view.findViewById<RecyclerView>(R.id.widgetProviderList)
        val empty = view.findViewById<View>(R.id.widgetPickerEmpty)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.widget_picker_title)
            .setView(view)
            .setNegativeButton(R.string.close, null)
            .setOnDismissListener { scope.cancel() }
            .create()

        val adapter = ProviderAdapter(scope) { info ->
            dialog.dismiss()
            onProviderPicked(info)
        }
        list.layoutManager = LinearLayoutManager(context)
        list.adapter = adapter
        list.itemAnimator = null

        var entries: List<ProviderEntry>? = null
        fun render() {
            val all = entries ?: return
            val query = searchInput.text?.toString().orEmpty().trim().lowercase()
            val found = if (query.isEmpty()) all else all.filter { query in it.searchText }
            adapter.submit(found)
            list.scrollToPosition(0)
            list.isVisible = found.isNotEmpty()
            empty.isVisible = found.isEmpty()
        }
        searchInput.doAfterTextChanged { render() }
        dialog.show()
        scope.launch {
            entries = withContext(ioDispatcher) { loadEntries(context) }
            render()
        }
    }

    private fun loadEntries(context: Context): List<ProviderEntry> {
        val pm = context.packageManager
        return HomeWidgetHost.installedProviders(context)
            .map { info ->
                val widgetLabel = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    .ifBlank { info.provider.shortClassName.removePrefix(".") }
                val appLabel = try {
                    pm.getApplicationLabel(info.activityInfo.applicationInfo).toString().trim()
                } catch (_: Exception) {
                    ""
                }.ifBlank { widgetLabel }
                val description = try {
                    info.loadDescription(context)?.toString()?.trim().orEmpty()
                } catch (_: Exception) {
                    ""
                }
                // The same app in the work profile is its own group.
                val profileLabel = if (info.profile == Process.myUserHandle()) appLabel
                else "$appLabel · ${context.getString(R.string.work_profile)}"
                ProviderEntry(info, profileLabel, widgetLabel, description)
            }
            .sortedWith(compareBy<ProviderEntry> { it.appLabel.lowercase() }.thenBy { it.widgetLabel.lowercase() })
    }

    /** Rows are either an app's name (a String) or one of its widgets (a [ProviderEntry]). */
    private class ProviderAdapter(
        private val scope: CoroutineScope,
        private val onPicked: (AppWidgetProviderInfo) -> Unit,
    ) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

        private var rows: List<Any> = emptyList()

        fun submit(entries: List<ProviderEntry>) {
            rows = entries.groupBy { it.appLabel }.flatMap { (app, widgets) -> listOf<Any>(app) + widgets }
            @Suppress("NotifyDataSetChanged") // A search replaces most rows, and none animate.
            notifyDataSetChanged()
        }

        override fun getItemCount() = rows.size

        override fun getItemViewType(position: Int) = if (rows[position] is String) TYPE_APP else TYPE_WIDGET

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
            if (viewType == TYPE_APP) AppHolder(parent.context) else WidgetHolder(parent.context)

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            when (val row = rows[position]) {
                is String -> (holder as AppHolder).title.text = row
                is ProviderEntry -> (holder as WidgetHolder).bind(row)
            }
        }

        override fun onViewRecycled(holder: RecyclerView.ViewHolder) {
            (holder as? WidgetHolder)?.previewJob?.cancel()
        }

        class AppHolder(context: Context) : RecyclerView.ViewHolder(TextView(context)) {
            val title = (itemView as TextView).apply {
                val density = resources.displayMetrics.density
                layoutParams = matchWidth()
                alpha = 0.7f
                textSize = 13f
                isAccessibilityHeading = true
                setPadding((4 * density).toInt(), (12 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
            }
        }

        inner class WidgetHolder(context: Context) : RecyclerView.ViewHolder(LinearLayout(context)) {
            private val density = context.resources.displayMetrics.density
            private val densityDpi = context.resources.displayMetrics.densityDpi
            private val preview = ImageView(context)
            private val label = TextView(context)
            private val details = TextView(context)
            var previewJob: Job? = null

            init {
                (itemView as LinearLayout).apply {
                    layoutParams = matchWidth()
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    val padV = (8 * density).toInt()
                    val padH = (6 * density).toInt()
                    setPadding(padH, padV, padH, padV)
                    setBackgroundResource(android.R.drawable.list_selector_background)
                    isClickable = true
                    isFocusable = true
                    preview.scaleType = ImageView.ScaleType.FIT_CENTER
                    preview.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    addView(preview, LinearLayout.LayoutParams((96 * density).toInt(), (72 * density).toInt()))
                    val texts = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        label.textSize = 15f
                        label.maxLines = 2
                        label.ellipsize = TextUtils.TruncateAt.END
                        details.textSize = 12f
                        details.alpha = 0.6f
                        details.maxLines = 3
                        details.ellipsize = TextUtils.TruncateAt.END
                        addView(label)
                        addView(details)
                    }
                    addView(
                        texts,
                        LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginStart = (14 * density).toInt()
                        },
                    )
                }
            }

            fun bind(entry: ProviderEntry) {
                val context = itemView.context
                label.text = entry.widgetLabel
                val info = entry.info
                val size = context.getString(
                    R.string.widget_cells,
                    cells(info.targetCellWidth, info.minWidth),
                    cells(info.targetCellHeight, info.minHeight),
                )
                details.text = if (entry.description.isEmpty()) size else "$size · ${entry.description}"
                itemView.setOnClickListener { onPicked(info) }
                previewJob?.cancel()
                preview.setImageDrawable(null)
                previewJob = scope.launch {
                    val drawable = withContext(ioDispatcher) { loadPreview(context, info) }
                    if (drawable != null) preview.setImageDrawable(drawable)
                    else preview.setImageResource(R.drawable.ic_glyph_apps)
                }
            }

            private fun loadPreview(context: Context, info: AppWidgetProviderInfo): Drawable? = try {
                info.loadPreviewImage(context, densityDpi) ?: info.loadIcon(context, densityDpi)
            } catch (_: Exception) {
                null
            }

            /** The size in home-screen cells: the widget's own, or Android's estimate from its minimum. */
            private fun cells(target: Int, minPx: Int): Int =
                if (target > 0) target else ceil((minPx / density + 30) / 70).toInt().coerceAtLeast(1)
        }

        private companion object {
            const val TYPE_APP = 0
            const val TYPE_WIDGET = 1

            fun matchWidth() = RecyclerView.LayoutParams(
                RecyclerView.LayoutParams.MATCH_PARENT,
                RecyclerView.LayoutParams.WRAP_CONTENT,
            )
        }
    }
}

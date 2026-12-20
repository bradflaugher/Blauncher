package app.olauncher.ui

import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.doAfterTextChanged
import app.olauncher.R
import app.olauncher.helper.HomeWidgetHost

/**
 * Searchable in-app widget picker listing all installed Android widget providers grouped by app.
 */
object WidgetPickerDialog {

    private data class ProviderEntry(
        val info: AppWidgetProviderInfo,
        val appLabel: String,
        val widgetLabel: String,
    ) {
        val searchText: String = "$appLabel $widgetLabel ${info.provider.packageName}".lowercase()
    }

    fun show(
        context: Context,
        onProviderPicked: (AppWidgetProviderInfo) -> Unit,
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_widget_picker, null)
        val searchInput = view.findViewById<EditText>(R.id.widgetSearchInput)
        val listContainer = view.findViewById<LinearLayout>(R.id.widgetProviderList)
        val density = context.resources.displayMetrics.density
        val densityDpi = context.resources.displayMetrics.densityDpi
        val pm = context.packageManager

        val entries = HomeWidgetHost.installedProviders(context)
            .map { info ->
                val widgetLabel = info.loadLabel(pm)?.toString()?.trim().orEmpty()
                    .ifBlank { info.provider.shortClassName.removePrefix(".") }
                val appLabel = try {
                    val appInfo = pm.getApplicationInfo(info.provider.packageName, 0)
                    pm.getApplicationLabel(appInfo)?.toString()?.trim().orEmpty()
                } catch (_: Exception) {
                    ""
                }.ifBlank { widgetLabel }
                ProviderEntry(info, appLabel, widgetLabel)
            }
            .sortedWith(compareBy<ProviderEntry> { it.appLabel.lowercase() }.thenBy { it.widgetLabel.lowercase() })

        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.widget_picker_title)
            .setView(view)
            .setNegativeButton(R.string.close, null)
            .create()

        fun render(query: String) {
            listContainer.removeAllViews()
            val q = query.trim().lowercase()
            val filtered = if (q.isEmpty()) entries else entries.filter { q in it.searchText }
            if (filtered.isEmpty()) {
                listContainer.addView(TextView(context).apply {
                    text = context.getString(R.string.widget_picker_empty)
                    alpha = 0.65f
                    gravity = Gravity.CENTER
                    setPadding(0, (24 * density).toInt(), 0, (24 * density).toInt())
                })
                return
            }

            filtered.groupBy { it.appLabel }.forEach { (appLabel, items) ->
                listContainer.addView(TextView(context).apply {
                    text = appLabel
                    alpha = 0.7f
                    textSize = 13f
                    setPadding((4 * density).toInt(), (12 * density).toInt(), (4 * density).toInt(), (4 * density).toInt())
                })

                items.forEach { entry ->
                    val row = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        minimumHeight = (56 * density).toInt()
                        val padV = (8 * density).toInt()
                        val padH = (6 * density).toInt()
                        setPadding(padH, padV, padH, padV)
                        setBackgroundResource(android.R.drawable.list_selector_background)
                        isClickable = true
                        isFocusable = true
                        setOnClickListener {
                            dialog.dismiss()
                            onProviderPicked(entry.info)
                        }
                    }

                    val icon = ImageView(context).apply {
                        val w = (44 * density).toInt()
                        val h = (44 * density).toInt()
                        layoutParams = LinearLayout.LayoutParams(w, h)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                        val drawable = try {
                            entry.info.loadPreviewImage(context, densityDpi)
                                ?: entry.info.loadIcon(context, densityDpi)
                        } catch (_: Exception) {
                            null
                        }
                        if (drawable != null) setImageDrawable(drawable)
                        else setImageResource(R.drawable.ic_glyph_apps)
                    }
                    row.addView(icon)

                    val textCol = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                            marginStart = (14 * density).toInt()
                        }
                    }
                    textCol.addView(TextView(context).apply {
                        text = entry.widgetLabel
                        textSize = 15f
                        maxLines = 1
                    })
                    val minW = (entry.info.minWidth / density).toInt().coerceAtLeast(40)
                    val minH = (entry.info.minHeight / density).toInt().coerceAtLeast(40)
                    textCol.addView(TextView(context).apply {
                        text = "${minW}dp × ${minH}dp"
                        alpha = 0.6f
                        textSize = 12f
                    })
                    row.addView(textCol)

                    listContainer.addView(row)
                }
            }
        }

        render("")
        searchInput.doAfterTextChanged { render(it?.toString().orEmpty()) }
        dialog.show()
    }
}

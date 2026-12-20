package app.olauncher.data

import androidx.annotation.StringRes
import app.olauncher.R
import org.json.JSONArray
import org.json.JSONObject

/**
 * Preset heights for optional widgets placed in the open middle area of Home.
 */
enum class WidgetHeight(val heightDp: Int, @param:StringRes val labelRes: Int) {
    COMPACT(112, R.string.widget_height_compact),
    MEDIUM(184, R.string.widget_height_medium),
    TALL(268, R.string.widget_height_tall),
    EXTRA_TALL(360, R.string.widget_height_extra_tall);

    companion object {
        fun nearest(heightDp: Int): WidgetHeight =
            entries.minBy { kotlin.math.abs(it.heightDp - heightDp) }

        fun forMinHeightDp(minHeightDp: Int): WidgetHeight = when {
            minHeightDp <= 120 -> COMPACT
            minHeightDp <= 210 -> MEDIUM
            minHeightDp <= 300 -> TALL
            else -> EXTRA_TALL
        }
    }
}

/**
 * One real Android AppWidget placed in the optional middle canvas of Home.
 */
data class HomeWidget(
    val appWidgetId: Int,
    val label: String,
    val heightDp: Int = WidgetHeight.MEDIUM.heightDp,
) {
    companion object {
        const val MAX_COUNT = 3
        const val MIN_HEIGHT_DP = 72
        const val MAX_HEIGHT_DP = 440

        fun toJson(widgets: List<HomeWidget>): String = JSONArray().apply {
            widgets.take(MAX_COUNT).forEach { w ->
                put(JSONObject().apply {
                    put("appWidgetId", w.appWidgetId)
                    put("label", w.label)
                    put("heightDp", w.heightDp.coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP))
                })
            }
        }.toString()

        fun fromJson(json: String?): List<HomeWidget> {
            if (json.isNullOrBlank()) return emptyList()
            val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            return (0 until array.length()).mapNotNull { idx ->
                val obj = array.optJSONObject(idx) ?: return@mapNotNull null
                val id = obj.optInt("appWidgetId", -1)
                if (id < 0) return@mapNotNull null
                HomeWidget(
                    appWidgetId = id,
                    label = obj.optString("label"),
                    heightDp = obj.optInt("heightDp", WidgetHeight.MEDIUM.heightDp)
                        .coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP),
                )
            }.distinctBy { it.appWidgetId }.take(MAX_COUNT)
        }
    }
}

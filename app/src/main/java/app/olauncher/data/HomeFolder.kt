package app.olauncher.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * What a folder button in the Home dock opens: one app category as a list of plain app names.
 *
 * [picks] are the identity keys (see [AppModel.identityKey]) the user put first, in their order;
 * everything else in the category follows in the drawer's own order, most used first. At most
 * [maxApps] names are listed, and fewer when the screen has no room for them.
 */
data class HomeFolder(
    val category: AppCategory,
    val maxApps: Int = DEFAULT_APPS,
    val picks: List<String> = emptyList(),
) {

    /** The folder's apps out of the drawer's sorted list, without those hidden from browse. */
    fun arrange(apps: List<AppModel>, hiddenFromBrowse: Set<String> = emptySet()): List<AppModel> {
        val rank = picks.withIndex().associate { it.value to it.index }
        return apps
            .filter {
                it.category == category && it !is AppModel.GroupHeader &&
                    it.identityKey.isNotEmpty() && it.identityKey !in hiddenFromBrowse
            }
            // Stable, so the apps nobody picked keep the order they came in.
            .sortedBy { rank[it.identityKey] ?: Int.MAX_VALUE }
    }

    /** What the folder lists: [apps] names, then a row standing for the other [more]. */
    data class Fit(val apps: Int, val more: Int, val showsMore: Boolean)

    companion object {
        const val DEFAULT_APPS = 8
        const val MIN_APPS = 1
        const val MAX_APPS = 12

        /**
         * How many of [total] apps to list in [slots] rows of space, when the user wants no more
         * than [maxApps]. The "more" row needs a slot of its own; with a single slot the app wins,
         * since the folder's tab opens the whole category too.
         */
        fun fit(total: Int, maxApps: Int, slots: Int): Fit {
            val room = slots.coerceAtLeast(1)
            val wanted = minOf(total, maxApps)
            if (wanted == total && total <= room) return Fit(total, more = 0, showsMore = false)
            val listed = minOf(wanted, (room - 1).coerceAtLeast(1))
            return Fit(listed, more = total - listed, showsMore = room > 1)
        }

        fun toJson(folder: HomeFolder): JSONObject = JSONObject().apply {
            put("category", folder.category.name)
            put("maxApps", folder.maxApps)
            put("picks", JSONArray(folder.picks))
        }

        /** Parses what [toJson] wrote; anything unreadable means no folder. */
        fun fromJson(
            obj: JSONObject?,
            resolveCategory: (String) -> AppCategory? = AppCategory::builtInOrNull,
        ): HomeFolder? {
            if (obj == null) return null
            val category = resolveCategory(obj.optString("category")) ?: return null
            val picks = obj.optJSONArray("picks") ?: JSONArray()
            return HomeFolder(
                category = category,
                maxApps = obj.optInt("maxApps", DEFAULT_APPS).coerceIn(MIN_APPS, MAX_APPS),
                picks = (0 until picks.length()).map(picks::optString).filter { it.isNotBlank() }.distinct(),
            )
        }
    }
}

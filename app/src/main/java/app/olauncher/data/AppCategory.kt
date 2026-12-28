package app.olauncher.data

import androidx.annotation.DrawableRes
import app.olauncher.R
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * A category shown in the app drawer and Home dock folders: either one of the built-in
 * categories (such as [AI_AGENTS], [COMMUNICATION], [MAIL]) or a user-created custom category
 * whose [name] begins with [CUSTOM_PREFIX].
 *
 * Equality and hash code are keyed on [name] (the stable persisted identifier), so renaming a
 * custom category or changing its icon preserves every app assignment, web link, pin, dock
 * folder, and SmartOrder history entry attached to it.
 */
class AppCategory(
    val name: String,
    val displayName: String,
    @param:DrawableRes val iconRes: Int,
    val isCustom: Boolean = false,
) {
    override fun equals(other: Any?): Boolean = other is AppCategory && name == other.name
    override fun hashCode(): Int = name.hashCode()
    override fun toString(): String = name

    companion object {
        const val CUSTOM_PREFIX = "CUSTOM_"

        val AI_AGENTS = AppCategory("AI_AGENTS", "Agents", R.drawable.ic_category_ai)
        val COMMUNICATION = AppCategory("COMMUNICATION", "Chat", R.drawable.ic_category_people)
        val MAIL = AppCategory("MAIL", "Mail", R.drawable.ic_category_mail)
        val SOCIAL = AppCategory("SOCIAL", "Social", R.drawable.ic_category_social)
        val FAMILY = AppCategory("FAMILY", "Family", R.drawable.ic_category_family)
        val PRODUCTIVITY = AppCategory("PRODUCTIVITY", "Focus", R.drawable.ic_category_focus)
        val NEWS = AppCategory("NEWS", "News", R.drawable.ic_category_news)
        val MEDIA = AppCategory("MEDIA", "Video", R.drawable.ic_category_media)
        val AUDIO = AppCategory("AUDIO", "Audio", R.drawable.ic_category_audio)
        val BOOKS = AppCategory("BOOKS", "Books", R.drawable.ic_category_books)
        val GAMES = AppCategory("GAMES", "Games", R.drawable.ic_category_games)
        val FINANCE = AppCategory("FINANCE", "Money", R.drawable.ic_category_money)
        val SHOPPING = AppCategory("SHOPPING", "Shopping", R.drawable.ic_category_shopping)
        val TRAVEL = AppCategory("TRAVEL", "Travel", R.drawable.ic_category_places)
        val DINING = AppCategory("DINING", "Dining", R.drawable.ic_category_dining)
        val EVENTS = AppCategory("EVENTS", "Events", R.drawable.ic_category_events)
        val HEALTH = AppCategory("HEALTH", "Health", R.drawable.ic_category_health)
        val SLEEP = AppCategory("SLEEP", "Sleep", R.drawable.ic_category_sleep)
        val TOOLS = AppCategory("TOOLS", "Tools", R.drawable.ic_category_tools)
        val OTHER = AppCategory("OTHER", "Other", R.drawable.ic_category_other)

        /** All built-in categories in their canonical order. */
        val entries: List<AppCategory> = listOf(
            AI_AGENTS,
            COMMUNICATION,
            MAIL,
            SOCIAL,
            FAMILY,
            PRODUCTIVITY,
            NEWS,
            MEDIA,
            AUDIO,
            BOOKS,
            GAMES,
            FINANCE,
            SHOPPING,
            TRAVEL,
            DINING,
            EVENTS,
            HEALTH,
            SLEEP,
            TOOLS,
            OTHER,
        )

        private val builtInByName: Map<String, AppCategory> = entries.associateBy { it.name }

        /** Returns the built-in category named [name], or null if none matches. */
        fun builtInOrNull(name: String?): AppCategory? = name?.let(builtInByName::get)

        /** Enum-compatible lookup for built-in categories; throws [IllegalArgumentException] if unknown. */
        fun valueOf(name: String): AppCategory =
            builtInByName[name] ?: throw IllegalArgumentException("Unknown category: $name")
    }
}

/**
 * A user-created app category persisted in local preferences. Its [id] is a safe identifier
 * starting with [AppCategory.CUSTOM_PREFIX] containing no separator characters, so it works
 * cleanly anywhere built-in category names are stored (pins, overrides, links, folders, SmartOrder).
 */
data class CustomCategory(
    val id: String = newId(),
    val name: String,
    val glyph: ShortcutGlyph = ShortcutGlyph.FOLDER,
) {
    fun toAppCategory(): AppCategory = AppCategory(
        name = id,
        displayName = name,
        iconRes = glyph.icon,
        isCustom = true,
    )

    companion object {
        const val MAX_NAME_LENGTH = 30
        private val VALID_ID = Regex("^${AppCategory.CUSTOM_PREFIX}[A-Za-z0-9_-]{1,32}$")

        fun newId(): String =
            AppCategory.CUSTOM_PREFIX + UUID.randomUUID().toString().replace("-", "").take(12)

        fun isValidId(id: String): Boolean = VALID_ID.matches(id)

        fun normalizeName(raw: String): String =
            raw.trim().replace(Regex("\\s+"), " ").take(MAX_NAME_LENGTH).trim()

        fun toJson(categories: List<CustomCategory>): String = JSONArray().apply {
            categories.forEach { category ->
                put(JSONObject().apply {
                    put("id", category.id)
                    put("name", category.name)
                    put("glyph", category.glyph.name)
                })
            }
        }.toString()

        /** Parses what [toJson] wrote; malformed entries are dropped safely. */
        fun fromJson(json: String?): List<CustomCategory> {
            if (json.isNullOrBlank()) return emptyList()
            val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
            val seen = mutableSetOf<String>()
            return (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id")
                if (!isValidId(id) || !seen.add(id)) return@mapNotNull null
                val name = normalizeName(obj.optString("name"))
                if (name.isEmpty()) return@mapNotNull null
                val glyph = ShortcutGlyph.fromName(obj.optString("glyph"), fallback = ShortcutGlyph.FOLDER)
                CustomCategory(id = id, name = name, glyph = glyph)
            }
        }
    }
}

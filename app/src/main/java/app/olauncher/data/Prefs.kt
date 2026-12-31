package app.olauncher.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import app.olauncher.helper.Onboarding
import app.olauncher.helper.SmartOrder
import app.olauncher.helper.Tip
import org.json.JSONArray

class Prefs(context: Context) {
    private val PREFS_FILENAME = "app.olauncher"

    private val FIRST_OPEN = "FIRST_OPEN"
    private val FIRST_SETTINGS_OPEN = "FIRST_SETTINGS_OPEN"
    private val LEARNED_TIPS = "LEARNED_TIPS"
    private val TIPS_REVISION = "TIPS_REVISION"
    private val CURRENT_TIPS_REVISION = 3
    private val USER_STATE = "USER_STATE"
    private val SEARCH_DRAFT = "SEARCH_DRAFT"
    private val SEARCH_ENGINE = "SEARCH_ENGINE"
    private val APP_STORE_PACKAGE = "APP_STORE_PACKAGE"
    private val SWIPE_LEFT_ENABLED = "SWIPE_LEFT_ENABLED"
    private val SWIPE_RIGHT_ENABLED = "SWIPE_RIGHT_ENABLED"
    private val SWIPE_DOWN_ACTION = "SWIPE_DOWN_ACTION"
    private val THEME = "THEME"
    private val SHOW_WALLPAPER = "SHOW_WALLPAPER"
    private val TEXT_SIZE_SCALE = "TEXT_SIZE_SCALE"
    private val HIDE_SET_DEFAULT_LAUNCHER = "HIDE_SET_DEFAULT_LAUNCHER"
    private val LAUNCHER_RESTART_TIMESTAMP = "LAUNCHER_RECREATE_TIMESTAMP"
    private val APP_CATEGORY_OVERRIDE_PREFIX = "APP_CATEGORY_OVERRIDE_"
    private val PINNED_CATEGORY = "PINNED_CATEGORY"
    private val PINNED_CATEGORIES = "PINNED_CATEGORIES"
    private val CATEGORY_USAGE_DATA = "CATEGORY_USAGE_DATA"
    private val APP_USAGE_DATA = "APP_USAGE_DATA"
    private val WEB_LINKS = "WEB_LINKS"
    private val SEARCH_ONLY_APPS = "SEARCH_ONLY_APPS"
    // Home button for recents feature disabled
    // private val HOME_BUTTON_SHOW_RECENTS = "HOME_BUTTON_SHOW_RECENTS"

    private val APP_NAME_SWIPE_LEFT = "APP_NAME_SWIPE_LEFT"
    private val APP_NAME_SWIPE_RIGHT = "APP_NAME_SWIPE_RIGHT"
    private val APP_PACKAGE_SWIPE_LEFT = "APP_PACKAGE_SWIPE_LEFT"
    private val APP_PACKAGE_SWIPE_RIGHT = "APP_PACKAGE_SWIPE_RIGHT"
    private val APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT = "APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT"
    private val APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT = "APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT"
    private val APP_USER_SWIPE_LEFT = "APP_USER_SWIPE_LEFT"
    private val APP_USER_SWIPE_RIGHT = "APP_USER_SWIPE_RIGHT"
    private val CALENDAR_APP_PACKAGE = "CALENDAR_APP_PACKAGE"
    private val CALENDAR_APP_USER = "CALENDAR_APP_USER"
    private val CALENDAR_APP_CLASS_NAME = "CALENDAR_APP_CLASS_NAME"
    private val PASSWORD_APP_NAME = "PASSWORD_APP_NAME"
    private val PASSWORD_APP_PACKAGE = "PASSWORD_APP_PACKAGE"
    private val PASSWORD_APP_USER = "PASSWORD_APP_USER"
    private val PASSWORD_APP_CLASS_NAME = "PASSWORD_APP_CLASS_NAME"
    private val SHORTCUT_GLYPH = "SHORTCUT_GLYPH"
    private val HOME_SHORTCUTS = "HOME_SHORTCUTS"
    private val DOCK_ICON_SPACING = "DOCK_ICON_SPACING"
    private val DOCK_ICON_SIZE = "DOCK_ICON_SIZE"
    private val PARENT_LOCK = "PARENT_LOCK"
    private val CATEGORY_NAME_PREFIX = "CATEGORY_NAME_"
    private val CUSTOM_CATEGORIES = "CUSTOM_CATEGORIES"
    private val HOME_WIDGETS = "HOME_WIDGETS"
    private val SHOW_DATE_WIDGET = "SHOW_DATE_WIDGET"
    private val WIDGETS_MONOCHROME = "WIDGETS_MONOCHROME"

    private val SWIPE_UP_ENABLED = "SWIPE_UP_ENABLED"
    private val APP_NAME_SWIPE_UP = "APP_NAME_SWIPE_UP"
    private val APP_PACKAGE_SWIPE_UP = "APP_PACKAGE_SWIPE_UP"
    private val APP_ACTIVITY_CLASS_NAME_SWIPE_UP = "APP_ACTIVITY_CLASS_NAME_SWIPE_UP"
    private val APP_USER_SWIPE_UP = "APP_USER_SWIPE_UP"
    private val SHORTCUT_ID_SWIPE_UP = "SHORTCUT_ID_SWIPE_UP"
    private val IS_SHORTCUT_SWIPE_UP = "IS_SHORTCUT_SWIPE_UP"
    private val SHORTCUT_ID_SWIPE_LEFT = "SHORTCUT_ID_SWIPE_LEFT"
    private val IS_SHORTCUT_SWIPE_LEFT = "IS_SHORTCUT_SWIPE_LEFT"
    private val SHORTCUT_ID_SWIPE_RIGHT = "SHORTCUT_ID_SWIPE_RIGHT"
    private val IS_SHORTCUT_SWIPE_RIGHT = "IS_SHORTCUT_SWIPE_RIGHT"

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_FILENAME, 0)

    init {
        val obsoleteKeys = arrayOf(
            "SCREEN_TIME_LAST_UPDATED",
            "SCREEN_TIME_APP_PACKAGE",
            "SCREEN_TIME_APP_USER",
            "SCREEN_TIME_APP_CLASS_NAME",
            "WALLPAPER_MSG_SHOWN",
            "FIRST_OPEN_TIME",
            "KEYBOARD_MESSAGE",
            "SHOW_HINT_COUNTER",
            "ABOUT_CLICKED",
            "RATE_CLICKED",
            "SHARE_SHOWN_TIME",
            "PRO_MESSAGE_SHOWN",
            "SHOWN_ON_DAY_OF_YEAR",
            "FIRST_HIDE",
            // Hiding apps was removed; the drawer opens on closed categories instead.
            "HIDDEN_APPS",
            "HIDDEN_APPS_UPDATED",
            "ROUTINE_READING_START",
            "ROUTINE_COMMUTE_START",
            "ROUTINE_WORK_START",
            "ROUTINE_FITNESS_START",
            "ROUTINE_FAMILY_START",
            "ROUTINE_EVENING_START",
            "VACATION_MODE",
            "LOCK_MODE",
            // Pinned home-screen apps were replaced by the search bar and password shortcut.
            "HOME_APPS_NUM",
            "HOME_APP_WEIGHT",
            "HOME_BOTTOM_ALIGNMENT",
            "SHOW_CLOCK",
            *(1..8).flatMap { slot ->
                listOf(
                    "APP_NAME_$slot",
                    "APP_PACKAGE_$slot",
                    "APP_ACTIVITY_CLASS_NAME_$slot",
                    "APP_USER_$slot",
                    "IS_SHORTCUT_$slot",
                    "SHORTCUT_ID_$slot",
                )
            }.toTypedArray(),
            // The drawer's own keyboard setting went with its search field.
            "AUTO_SHOW_KEYBOARD",
            // Emphasis went once the drawer opened on closed categories.
            "EMPHASIZED_APPS",
            // Replaced by borderless defaults with centered bold date.
            "DOCK_ICON_STYLE",
            "DOCK_ICON_BORDERS",
            "WIDGETS_FRAMED",
            "APP_THEME",
            "HOME_ALIGNMENT",
            "APP_LABEL_ALIGNMENT",
            "DATE_BOLD",
            // Custom names for removed built-in categories.
            "CATEGORY_NAME_MAIL",
            "CATEGORY_NAME_SOCIAL",
            "CATEGORY_NAME_PRODUCTIVITY",
            "CATEGORY_NAME_SLEEP",
            "CATEGORY_NAME_OTHER",
        )
        if (obsoleteKeys.any(prefs::contains)) {
            prefs.edit { obsoleteKeys.forEach(::remove) }
        }
        migratePinnedCategory()
        migrateFirstSettingsOpen()
        migrateTipsRevision()
        migrateHomeShortcuts()
        migrateRemovedCategories()
    }

    // Carries over the legacy single shortcut button beside the search bar into the new 0-4
    // round bottom dock (Apps & search + the user's chosen shortcut/password manager).
    private fun migrateHomeShortcuts() {
        if (prefs.contains(HOME_SHORTCUTS)) return
        val hasLegacy = prefs.contains(PASSWORD_APP_PACKAGE) || prefs.contains(SHORTCUT_GLYPH)
        if (!hasLegacy) return
        val legacyPkg = prefs.getString(PASSWORD_APP_PACKAGE, "").orEmpty()
        val legacyName = prefs.getString(PASSWORD_APP_NAME, "").orEmpty()
        val legacyUser = prefs.getString(PASSWORD_APP_USER, "").orEmpty()
        val legacyClass = prefs.getString(PASSWORD_APP_CLASS_NAME, "").orEmpty().ifBlank { null }
        val legacyGlyph = ShortcutGlyph.fromName(prefs.getString(SHORTCUT_GLYPH, null))
        val migrated = listOf(
            HomeShortcut.appDrawer(),
            HomeShortcut.defaultPasswordSlot(
                glyph = legacyGlyph,
                label = legacyName.ifBlank { "Password manager" },
                packageName = legacyPkg,
                activityClassName = legacyClass,
                user = legacyUser,
            ),
        )
        prefs.edit { putString(HOME_SHORTCUTS, HomeShortcut.toJson(migrated)) }
    }

    // The single "settings opened once" flag grew into per-gesture tips. Anyone who already
    // found settings knows their way around, so they skip the tour instead of seeing it anew.
    private fun migrateFirstSettingsOpen() {
        if (!prefs.contains(FIRST_SETTINGS_OPEN)) return
        if (!prefs.getBoolean(FIRST_SETTINGS_OPEN, true)) learnAllTips()
        prefs.edit { remove(FIRST_SETTINGS_OPEN) }
    }

    // The home tour grew a third tip (the date and the key) in revision 2, and its first tip changed
    // from swiping up to tapping the search bar in revision 3; see Onboarding.tipsLearnedOnUpgrade.
    private fun migrateTipsRevision() {
        val stored = prefs.getInt(TIPS_REVISION, 1)
        if (stored >= CURRENT_TIPS_REVISION) return
        if (prefs.contains(LEARNED_TIPS)) storeLearnedTips(Onboarding.tipsLearnedOnUpgrade(learnedTips, stored))
        prefs.edit { putInt(TIPS_REVISION, CURRENT_TIPS_REVISION) }
    }

    // The single pinned group grew into an ordered list; carry the old choice over once.
    private fun migratePinnedCategory() {
        if (!prefs.contains(PINNED_CATEGORY)) return
        if (!prefs.contains(PINNED_CATEGORIES)) {
            val stored = prefs.getString(PINNED_CATEGORY, null)
            val migrated = when {
                stored == null || stored == "NONE" -> ""
                else -> migrateRemovedCategoryName(stored)
                    ?.let { AppCategory.builtInOrNull(it)?.name }
                    ?: AppCategory.AI_AGENTS.name
            }
            prefs.edit { putString(PINNED_CATEGORIES, migrated) }
        }
        prefs.edit { remove(PINNED_CATEGORY) }
    }

    /**
     * Migrates persisted references to removed built-in categories (MAIL, SOCIAL, PRODUCTIVITY,
     * SLEEP, OTHER) onto their replacements so upgrading users keep their dock folders, pins,
     * manual app overrides, link tags, and SmartOrder usage history instead of losing them.
     */
    private fun migrateRemovedCategories() {
        // 1. Pinned categories
        prefs.getString(PINNED_CATEGORIES, null)?.let { raw ->
            val parts = raw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
            if (parts.any { it in REMOVED_CATEGORY_NAMES }) {
                val migrated = parts.mapNotNull { migrateRemovedCategoryName(it) }.distinct()
                prefs.edit { putString(PINNED_CATEGORIES, migrated.joinToString(",")) }
            }
        }

        // 2. Per-app manual category overrides
        val overrideUpdates = mutableListOf<Pair<String, String?>>()
        prefs.all.forEach { (key, value) ->
            if (key.startsWith(APP_CATEGORY_OVERRIDE_PREFIX) && value is String) {
                val parts = value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                if (parts.any { it in REMOVED_CATEGORY_NAMES }) {
                    val migrated = parts.mapNotNull { migrateRemovedCategoryName(it) }.distinct()
                    overrideUpdates.add(key to migrated.joinToString(",").ifEmpty { null })
                }
            }
        }
        if (overrideUpdates.isNotEmpty()) {
            prefs.edit {
                overrideUpdates.forEach { (key, updated) ->
                    if (updated == null) remove(key) else putString(key, updated)
                }
            }
        }

        // 3. Web & SSH link category tags
        prefs.getString(WEB_LINKS, null)?.let { rawJson ->
            if (REMOVED_CATEGORY_NAMES.any { rawJson.contains("\"$it\"") }) {
                runCatching {
                    val array = JSONArray(rawJson)
                    var changed = false
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val cats = obj.optJSONArray("categories") ?: continue
                        val rawList = (0 until cats.length()).map { cats.optString(it) }
                        if (rawList.any { it in REMOVED_CATEGORY_NAMES }) {
                            val migrated = rawList.mapNotNull { migrateRemovedCategoryName(it) }.distinct()
                            obj.put("categories", JSONArray(migrated))
                            changed = true
                        }
                    }
                    if (changed) prefs.edit { putString(WEB_LINKS, array.toString()) }
                }
            }
        }

        // 4. Home dock folder shortcuts (merge picks & deduplicate if two folders map to the same category)
        prefs.getString(HOME_SHORTCUTS, null)?.let { rawJson ->
            if (REMOVED_CATEGORY_NAMES.any { rawJson.contains("\"$it\"") }) {
                runCatching {
                    val array = JSONArray(rawJson)
                    val migratedArray = JSONArray()
                    val folderIndexByCategory = mutableMapOf<String, Int>()
                    var changed = false
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val folder = obj.optJSONObject("folder")
                        if (folder == null) {
                            migratedArray.put(obj)
                            continue
                        }
                        val oldCategory = folder.optString("category")
                        val newCategory = migrateRemovedCategoryName(oldCategory, folderFallback = true) ?: oldCategory
                        if (newCategory != oldCategory) {
                            folder.put("category", newCategory)
                            changed = true
                        }
                        val existingIdx = folderIndexByCategory[newCategory]
                        if (existingIdx != null) {
                            // Merge any unique picks from the duplicate folder into the kept one.
                            val existingFolder = migratedArray.getJSONObject(existingIdx).getJSONObject("folder")
                            val mergedPicks = mutableListOf<String>()
                            val existingPicks = existingFolder.optJSONArray("picks")
                            if (existingPicks != null) {
                                for (p in 0 until existingPicks.length()) {
                                    existingPicks.optString(p).takeIf { it.isNotBlank() }?.let(mergedPicks::add)
                                }
                            }
                            val extraPicks = folder.optJSONArray("picks")
                            if (extraPicks != null) {
                                for (p in 0 until extraPicks.length()) {
                                    val pick = extraPicks.optString(p)
                                    if (pick.isNotBlank() && pick !in mergedPicks) mergedPicks.add(pick)
                                }
                            }
                            existingFolder.put("picks", JSONArray(mergedPicks))
                            changed = true
                        } else {
                            folderIndexByCategory[newCategory] = migratedArray.length()
                            migratedArray.put(obj)
                        }
                    }
                    if (changed) prefs.edit { putString(HOME_SHORTCUTS, migratedArray.toString()) }
                }
            }
        }

        // 5. SmartOrder category usage stats
        prefs.getString(CATEGORY_USAGE_DATA, null)?.let { rawData ->
            val lines = rawData.lines().filter { it.isNotBlank() }
            if (lines.size > 1 && lines.drop(1).any { it.substringBefore(';') in REMOVED_CATEGORY_NAMES }) {
                runCatching {
                    val updatedAt = lines.first().substringAfter("updated=").toLong()
                    val stats = SmartOrder.UsageStats(updatedAt)
                    lines.drop(1).forEach { line ->
                        val parts = line.split(';')
                        if (parts.size < 3) return@forEach
                        val mappedName = migrateRemovedCategoryName(parts[0]) ?: return@forEach
                        val category = resolveCategory(mappedName) ?: return@forEach
                        fun parseBuckets(part: String): DoubleArray {
                            val values = part.substringAfter('|').split(',').map { it.toDouble() }
                            return DoubleArray(24) { values.getOrElse(it) { 0.0 } }
                        }
                        val wd = parseBuckets(parts[1])
                        val we = parseBuckets(parts[2])
                        val existingWd = stats.weekday.getOrPut(category) { DoubleArray(24) }
                        val existingWe = stats.weekend.getOrPut(category) { DoubleArray(24) }
                        for (h in 0 until 24) {
                            existingWd[h] += wd[h]
                            existingWe[h] += we[h]
                        }
                    }
                    prefs.edit { putString(CATEGORY_USAGE_DATA, SmartOrder.serialize(stats)) }
                }
            }
        }
    }

    private fun migrateRemovedCategoryName(name: String, folderFallback: Boolean = false): String? =
        when (name) {
            "MAIL", "SOCIAL" -> AppCategory.COMMUNICATION.name
            "PRODUCTIVITY" -> AppCategory.TOOLS.name
            "SLEEP" -> AppCategory.HEALTH.name
            "OTHER" -> if (folderFallback) AppCategory.TOOLS.name else null
            else -> name
        }

    companion object {
        private val REMOVED_CATEGORY_NAMES = setOf("MAIL", "SOCIAL", "PRODUCTIVITY", "SLEEP", "OTHER")
    }

    var firstOpen: Boolean
        get() = prefs.getBoolean(FIRST_OPEN, true)
        set(value) = prefs.edit { putBoolean(FIRST_OPEN, value).apply() }

    /** First-run tips the user has already acted on (or skipped); see [Onboarding]. */
    val learnedTips: Set<Tip>
        get() = Onboarding.parse(prefs.getStringSet(LEARNED_TIPS, null).orEmpty())

    fun isTipLearned(tip: Tip): Boolean = tip in learnedTips

    fun learnTip(tip: Tip) {
        val learned = learnedTips
        if (tip in learned) return
        storeLearnedTips(learned + tip)
    }

    fun learnAllTips() = storeLearnedTips(Tip.entries.toSet())

    /** Brings every first-run tip back, as on a fresh install. */
    fun resetTips() = prefs.edit { remove(LEARNED_TIPS) }

    private fun storeLearnedTips(tips: Set<Tip>) =
        prefs.edit { putStringSet(LEARNED_TIPS, tips.mapTo(mutableSetOf()) { it.name }) }

    var userState: String
        get() = prefs.getString(USER_STATE, Constants.UserState.START).toString()
        set(value) = prefs.edit { putString(USER_STATE, value).apply() }

    /** Unsent text in the home-screen search bar; kept until it is sent or cleared. */
    var searchDraft: String
        get() = prefs.getString(SEARCH_DRAFT, "").toString()
        set(value) = prefs.edit {
            if (value.isBlank()) remove(SEARCH_DRAFT) else putString(SEARCH_DRAFT, value)
        }

    /** Where the home-screen search bar sends its text. */
    var searchEngine: SearchEngine
        get() = SearchEngine.fromName(prefs.getString(SEARCH_ENGINE, null))
        set(value) = prefs.edit { putString(SEARCH_ENGINE, value.name) }

    /** Ordered groups that always stay on top of the drawer. */
    var pinnedCategories: List<AppCategory>
        get() {
            val stored = prefs.getString(PINNED_CATEGORIES, null)
                ?: return listOf(AppCategory.AI_AGENTS)
            return stored.split(',')
                .filter { it.isNotBlank() }
                .mapNotNull(::resolveCategory)
                .distinct()
        }
        set(value) = prefs.edit {
            putString(PINNED_CATEGORIES, value.distinct().joinToString(",") { it.name })
        }

    /** User-created custom categories, in creation order. */
    var customCategories: List<CustomCategory>
        get() = CustomCategory.fromJson(prefs.getString(CUSTOM_CATEGORIES, null))
        set(value) = prefs.edit {
            if (value.isEmpty()) remove(CUSTOM_CATEGORIES)
            else putString(CUSTOM_CATEGORIES, CustomCategory.toJson(value))
        }

    fun customCategory(id: String): CustomCategory? = customCategories.find { it.id == id }

    /** Adds [category], or updates the stored custom category with the same id. */
    fun saveCustomCategory(category: CustomCategory) {
        val current = customCategories
        customCategories = if (current.any { it.id == category.id }) {
            current.map { if (it.id == category.id) category else it }
        } else {
            current + category
        }
    }

    /** Every category the user can choose: custom categories first, then built-in categories. */
    fun allCategories(): List<AppCategory> =
        customCategories.map { it.toAppCategory() } + AppCategory.entries

    /** Resolves either a built-in category name or an existing custom category id. */
    fun resolveCategory(name: String?): AppCategory? {
        if (name.isNullOrBlank()) return null
        return AppCategory.builtInOrNull(name)
            ?: customCategories.find { it.id == name }?.toAppCategory()
    }

    /**
     * Deletes a custom category and cleans up every reference to it: pins, dock folders,
     * app category overrides (returning apps with no other manual category to automatic),
     * and web/SSH link category tags.
     */
    fun deleteCustomCategory(id: String) {
        if (!CustomCategory.isValidId(id)) return
        val existingShortcuts = if (prefs.contains(HOME_SHORTCUTS)) homeShortcuts else null
        val existingLinks = webLinks
        customCategories = customCategories.filterNot { it.id == id }
        if (prefs.contains(PINNED_CATEGORIES)) {
            val rawPinned = prefs.getString(PINNED_CATEGORIES, "").orEmpty()
                .split(',')
                .filter { it.isNotBlank() && it != id }
            prefs.edit { putString(PINNED_CATEGORIES, rawPinned.joinToString(",")) }
        }
        if (existingShortcuts != null) {
            val cleaned = existingShortcuts.filterNot { it.folder?.category?.name == id }
            if (cleaned.size != existingShortcuts.size) homeShortcuts = cleaned
        }
        val updatedLinks = existingLinks.map { link ->
            val filtered = link.categories.filterNot { it.name == id }
            if (filtered.size == link.categories.size) link else link.copy(categories = filtered)
        }
        if (updatedLinks != existingLinks) webLinks = updatedLinks
        prefs.edit {
            prefs.all.forEach { (key, value) ->
                if (key.startsWith(APP_CATEGORY_OVERRIDE_PREFIX) && value is String) {
                    val parts = value.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    if (id in parts) {
                        val remaining = parts.filterNot { it == id }
                        if (remaining.isEmpty()) remove(key)
                        else putString(key, remaining.joinToString(","))
                    }
                }
            }
        }
    }

    /** Locally learned launch weights used by SmartOrder. Never leaves the device. */
    var categoryUsageData: String?
        get() = prefs.getString(CATEGORY_USAGE_DATA, null)
        set(value) = prefs.edit { putString(CATEGORY_USAGE_DATA, value) }

    /** Decayed launch weight per app, which orders apps inside their groups; see SmartOrder. */
    var appUsageData: String?
        get() = prefs.getString(APP_USAGE_DATA, null)
        set(value) = prefs.edit { putString(APP_USAGE_DATA, value) }

    /** Forgets everything learned from launches: the group order and the order inside groups. */
    fun clearUsageLearning() = prefs.edit {
        remove(CATEGORY_USAGE_DATA)
        remove(APP_USAGE_DATA)
    }

    /** Websites the user added to the drawer, in the order they were added. */
    var webLinks: List<WebLink>
        get() = WebLink.fromJson(prefs.getString(WEB_LINKS, null), ::resolveCategory)
        set(value) = prefs.edit {
            if (value.isEmpty()) remove(WEB_LINKS) else putString(WEB_LINKS, WebLink.toJson(value))
        }

    fun webLink(id: String): WebLink? = webLinks.find { it.id == id }

    /** Adds [link], or replaces the stored link with the same id. */
    fun saveWebLink(link: WebLink) {
        val links = webLinks
        webLinks = if (links.any { it.id == link.id }) links.map { if (it.id == link.id) link else it }
        else links + link
    }

    fun removeWebLink(id: String) {
        webLinks = webLinks.filterNot { it.id == id }
        setHiddenFromBrowse(AppModel.Link.packageFor(id), false)
    }

    var swipeLeftEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_LEFT_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_LEFT_ENABLED, value).apply() }

    var swipeRightEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_RIGHT_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_RIGHT_ENABLED, value).apply() }

    var theme: AppTheme
        get() = AppTheme.fromName(prefs.getString(THEME, null))
        set(value) = prefs.edit { putString(THEME, value.name) }

    /** Shows the system wallpaper behind Home instead of the theme's plain black or white. */
    var showWallpaper: Boolean
        get() = prefs.getBoolean(SHOW_WALLPAPER, false)
        set(value) = prefs.edit { putBoolean(SHOW_WALLPAPER, value) }

    var textSizeScale: Float
        get() = prefs.getFloat(TEXT_SIZE_SCALE, 1.0f)
        set(value) = prefs.edit { putFloat(TEXT_SIZE_SCALE, value).apply() }

    var hideSetDefaultLauncher: Boolean
        get() = prefs.getBoolean(HIDE_SET_DEFAULT_LAUNCHER, false)
        set(value) = prefs.edit { putBoolean(HIDE_SET_DEFAULT_LAUNCHER, value).apply() }

    var launcherRestartTimestamp: Long
        get() = prefs.getLong(LAUNCHER_RESTART_TIMESTAMP, 0L)
        set(value) = prefs.edit { putLong(LAUNCHER_RESTART_TIMESTAMP, value).apply() }

    // Home button for recents feature disabled
    // var homeButtonShowRecents: Boolean
    //     get() = prefs.getBoolean(HOME_BUTTON_SHOW_RECENTS, false)
    //     set(value) = prefs.edit { putBoolean(HOME_BUTTON_SHOW_RECENTS, value).apply() }

    var swipeDownAction: Int
        get() = prefs.getInt(SWIPE_DOWN_ACTION, Constants.SwipeDownAction.NOTIFICATIONS)
        set(value) = prefs.edit { putInt(SWIPE_DOWN_ACTION, value).apply() }

    // Blank until an app is chosen; the swipe then opens the picker. Older builds stored "Camera"
    // and "Phone" here with no app behind them, which counts as nothing chosen.
    var appNameSwipeLeft: String
        get() = if (appPackageSwipeLeft.isBlank()) "" else prefs.getString(APP_NAME_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_SWIPE_LEFT, value).apply() }

    var appNameSwipeRight: String
        get() = if (appPackageSwipeRight.isBlank()) "" else prefs.getString(APP_NAME_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_SWIPE_RIGHT, value).apply() }

    var appPackageSwipeLeft: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_LEFT, value).apply() }

    var appActivityClassNameSwipeLeft: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_SWIPE_LEFT, value).apply() }

    var appPackageSwipeRight: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_RIGHT, value).apply() }

    var appActivityClassNameRight: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_SWIPE_RIGHT, value).apply() }

    var appUserSwipeLeft: String
        get() = prefs.getString(APP_USER_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(APP_USER_SWIPE_LEFT, value).apply() }

    var appUserSwipeRight: String
        get() = prefs.getString(APP_USER_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(APP_USER_SWIPE_RIGHT, value).apply() }

    var calendarAppPackage: String
        get() = prefs.getString(CALENDAR_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_PACKAGE, value).apply() }

    var calendarAppUser: String
        get() = prefs.getString(CALENDAR_APP_USER, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_USER, value).apply() }

    var calendarAppClassName: String?
        get() = prefs.getString(CALENDAR_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(CALENDAR_APP_CLASS_NAME, value).apply() }

    /**
     * Preferred app store package opened by the drawer's "Add an app" action. Blank means
     * automatic: Google Play Store when installed, else the sole installed store (or a chooser
     * when multiple alternative stores are installed without Play Store).
     */
    var appStorePackage: String
        get() = prefs.getString(APP_STORE_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(APP_STORE_PACKAGE, value.trim()) }

    /** The glyph the shortcut button beside the search bar wears; the key until another is picked. */
    var shortcutGlyph: ShortcutGlyph
        get() = ShortcutGlyph.fromName(prefs.getString(SHORTCUT_GLYPH, null))
        set(value) = prefs.edit { putString(SHORTCUT_GLYPH, value.name) }

    /**
     * The app behind the shortcut button beside the search bar (stored under its original
     * "password" keys): blank until chosen, or until a known password manager is auto-detected.
     */
    var passwordAppName: String
        get() = prefs.getString(PASSWORD_APP_NAME, "").toString()
        set(value) = prefs.edit { putString(PASSWORD_APP_NAME, value) }

    var passwordAppPackage: String
        get() = prefs.getString(PASSWORD_APP_PACKAGE, "").toString()
        set(value) = prefs.edit { putString(PASSWORD_APP_PACKAGE, value) }

    var passwordAppUser: String
        get() = prefs.getString(PASSWORD_APP_USER, "").toString()
        set(value) = prefs.edit { putString(PASSWORD_APP_USER, value) }

    var passwordAppClassName: String?
        get() = prefs.getString(PASSWORD_APP_CLASS_NAME, "").toString()
        set(value) = prefs.edit { putString(PASSWORD_APP_CLASS_NAME, value) }

    fun clearPasswordApp() = prefs.edit {
        remove(PASSWORD_APP_NAME)
        remove(PASSWORD_APP_PACKAGE)
        remove(PASSWORD_APP_USER)
        remove(PASSWORD_APP_CLASS_NAME)
    }

    /**
     * The 0 to 4 round icon buttons pinned along the bottom of Home. Defaults to Apps & search
     * plus the password-manager shortcut until the user edits or clears them.
     */
    var homeShortcuts: List<HomeShortcut>
        get() {
            if (!prefs.contains(HOME_SHORTCUTS)) return HomeShortcut.defaults()
            return HomeShortcut.fromJson(prefs.getString(HOME_SHORTCUTS, null), ::resolveCategory)
                ?: HomeShortcut.defaults()
        }
        set(value) = prefs.edit {
            putString(HOME_SHORTCUTS, HomeShortcut.toJson(value.take(HomeShortcut.MAX_COUNT)))
        }

    fun homeShortcut(id: String): HomeShortcut? = homeShortcuts.find { it.id == id }

    fun saveHomeShortcut(shortcut: HomeShortcut) {
        val current = homeShortcuts
        homeShortcuts = if (current.any { it.id == shortcut.id }) {
            current.map { if (it.id == shortcut.id) shortcut else it }
        } else {
            (current + shortcut).take(HomeShortcut.MAX_COUNT)
        }
    }

    fun removeHomeShortcut(id: String) {
        homeShortcuts = homeShortcuts.filterNot { it.id == id }
    }

    fun moveHomeShortcut(id: String, delta: Int) {
        val list = homeShortcuts.toMutableList()
        val from = list.indexOfFirst { it.id == id }
        if (from < 0) return
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (from == to) return
        val item = list.removeAt(from)
        list.add(to, item)
        homeShortcuts = list
    }

    fun reorderHomeShortcut(fromIndex: Int, toIndex: Int) {
        val list = homeShortcuts.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val item = list.removeAt(fromIndex)
        list.add(toIndex, item)
        homeShortcuts = list
    }

    /** Horizontal spacing between bottom Home dock icons (Balanced, Spread, or Compact). */
    var dockIconSpacing: DockSpacing
        get() = DockSpacing.fromName(prefs.getString(DOCK_ICON_SPACING, null))
        set(value) = prefs.edit { putString(DOCK_ICON_SPACING, value.name) }

    /** How big the bottom Home dock's icons are (Standard or Large). */
    var dockIconSize: DockSize
        get() = DockSize.fromName(prefs.getString(DOCK_ICON_SIZE, null))
        set(value) = prefs.edit { putString(DOCK_ICON_SIZE, value.name) }

    /** What asks a math question before it opens. */
    var parentLock: ParentLock
        get() = ParentLock.fromName(prefs.getString(PARENT_LOCK, null))
        set(value) = prefs.edit { putString(PARENT_LOCK, value.name) }

    /** A dock button's name: the user's own, or else its category's or its icon's. */
    fun shortcutName(shortcut: HomeShortcut): String = shortcut.label.ifBlank {
        shortcut.folder?.let { categoryName(it.category) } ?: shortcut.glyph.label
    }

    /** What [category] is called everywhere in the launcher: the user's name for it, or its own. */
    fun categoryName(category: AppCategory): String {
        if (category.isCustom) {
            return customCategory(category.name)?.name ?: category.displayName
        }
        return prefs.getString(CATEGORY_NAME_PREFIX + category.name, null)?.takeIf { it.isNotBlank() }
            ?: category.displayName
    }

    /** A blank [name], or the category's own, drops the rename for built-ins; updates custom categories in place. */
    fun setCategoryName(category: AppCategory, name: String) {
        if (category.isCustom) {
            val cleaned = CustomCategory.normalizeName(name)
            if (cleaned.isNotEmpty()) {
                customCategory(category.name)?.let { saveCustomCategory(it.copy(name = cleaned)) }
            }
            return
        }
        prefs.edit {
            val key = CATEGORY_NAME_PREFIX + category.name
            val cleaned = name.trim()
            if (cleaned.isEmpty() || cleaned == category.displayName) remove(key) else putString(key, cleaned)
        }
    }

    /** Optional Android AppWidgets placed in the open middle area of Home (0 to 3). */
    var homeWidgets: List<HomeWidget>
        get() = HomeWidget.fromJson(prefs.getString(HOME_WIDGETS, null))
        set(value) = prefs.edit {
            if (value.isEmpty()) remove(HOME_WIDGETS)
            else putString(HOME_WIDGETS, HomeWidget.toJson(value.take(HomeWidget.MAX_COUNT)))
        }

    fun saveHomeWidget(widget: HomeWidget) {
        val current = homeWidgets
        homeWidgets = if (current.any { it.appWidgetId == widget.appWidgetId }) {
            current.map { if (it.appWidgetId == widget.appWidgetId) widget else it }
        } else {
            (current + widget).take(HomeWidget.MAX_COUNT)
        }
    }

    fun removeHomeWidget(appWidgetId: Int) {
        homeWidgets = homeWidgets.filterNot { it.appWidgetId == appWidgetId }
    }

    fun moveHomeWidget(appWidgetId: Int, delta: Int) {
        val list = homeWidgets.toMutableList()
        val from = list.indexOfFirst { it.appWidgetId == appWidgetId }
        if (from < 0) return
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (from == to) return
        val item = list.removeAt(from)
        list.add(to, item)
        homeWidgets = list
    }

    /** Shows Blauncher's built-in Date widget at the top of Home (links to the calendar app). */
    var showDateWidget: Boolean
        get() = prefs.getBoolean(SHOW_DATE_WIDGET, true)
        set(value) = prefs.edit { putBoolean(SHOW_DATE_WIDGET, value) }

    /** Applies a calm black-and-white filter to third-party widgets on Home. */
    var widgetsMonochrome: Boolean
        get() = prefs.getBoolean(WIDGETS_MONOCHROME, true)
        set(value) = prefs.edit { putBoolean(WIDGETS_MONOCHROME, value) }

    var shortcutIdSwipeLeft: String
        get() = prefs.getString(SHORTCUT_ID_SWIPE_LEFT, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_SWIPE_LEFT, value) }

    var isShortcutSwipeLeft: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_SWIPE_LEFT, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_SWIPE_LEFT, value) }

    var shortcutIdSwipeRight: String
        get() = prefs.getString(SHORTCUT_ID_SWIPE_RIGHT, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_SWIPE_RIGHT, value) }

    var isShortcutSwipeRight: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_SWIPE_RIGHT, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_SWIPE_RIGHT, value) }

    /**
     * The app (or pinned shortcut) a swipe up on Home opens. Blank until chosen: the apps
     * themselves are behind the search bar, so the swipe is free for one app of the user's own.
     */
    var swipeUpEnabled: Boolean
        get() = prefs.getBoolean(SWIPE_UP_ENABLED, true)
        set(value) = prefs.edit { putBoolean(SWIPE_UP_ENABLED, value) }

    var appNameSwipeUp: String
        get() = prefs.getString(APP_NAME_SWIPE_UP, "").toString()
        set(value) = prefs.edit { putString(APP_NAME_SWIPE_UP, value) }

    var appPackageSwipeUp: String
        get() = prefs.getString(APP_PACKAGE_SWIPE_UP, "").toString()
        set(value) = prefs.edit { putString(APP_PACKAGE_SWIPE_UP, value) }

    var appActivityClassNameSwipeUp: String?
        get() = prefs.getString(APP_ACTIVITY_CLASS_NAME_SWIPE_UP, "").toString()
        set(value) = prefs.edit { putString(APP_ACTIVITY_CLASS_NAME_SWIPE_UP, value) }

    var appUserSwipeUp: String
        get() = prefs.getString(APP_USER_SWIPE_UP, "").toString()
        set(value) = prefs.edit { putString(APP_USER_SWIPE_UP, value) }

    var shortcutIdSwipeUp: String
        get() = prefs.getString(SHORTCUT_ID_SWIPE_UP, "").toString()
        set(value) = prefs.edit { putString(SHORTCUT_ID_SWIPE_UP, value) }

    var isShortcutSwipeUp: Boolean
        get() = prefs.getBoolean(IS_SHORTCUT_SWIPE_UP, false)
        set(value) = prefs.edit { putBoolean(IS_SHORTCUT_SWIPE_UP, value) }

    fun updateAppActivityClassName(packageName: String, activityClassName: String) {
        if (calendarAppPackage == packageName) calendarAppClassName = activityClassName
        if (passwordAppPackage == packageName) passwordAppClassName = activityClassName
        if (appPackageSwipeLeft == packageName) appActivityClassNameSwipeLeft = activityClassName
        if (appPackageSwipeRight == packageName) appActivityClassNameRight = activityClassName
        if (appPackageSwipeUp == packageName) appActivityClassNameSwipeUp = activityClassName
        val shortcuts = homeShortcuts
        if (shortcuts.any { it.kind == ShortcutKind.APP && it.packageName == packageName }) {
            homeShortcuts = shortcuts.map { s ->
                if (s.kind == ShortcutKind.APP && s.packageName == packageName) {
                    s.copy(activityClassName = activityClassName)
                } else s
            }
        }
    }

    fun getAppRenameLabel(appPackage: String): String = prefs.getString(appPackage, "").toString()

    /** A blank [renameLabel] drops the rename so the original label shows again. */
    fun setAppRenameLabel(appPackage: String, renameLabel: String) = prefs.edit {
        if (renameLabel.isBlank()) remove(appPackage) else putString(appPackage, renameLabel)
    }

    fun getAppCategoryOverrides(appPackage: String): List<AppCategory>? {
        val raw = prefs.getString(APP_CATEGORY_OVERRIDE_PREFIX + appPackage, null) ?: return null
        val categories = raw.split(',')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .mapNotNull(::resolveCategory)
            .distinct()
        return categories.ifEmpty { null }
    }

    /** First manual category, or null when using automatic placement. Legacy single-value keys still work. */
    fun getAppCategoryOverride(appPackage: String): AppCategory? =
        getAppCategoryOverrides(appPackage)?.firstOrNull()

    fun setAppCategoryOverride(appPackage: String, category: AppCategory) =
        setAppCategoryOverrides(appPackage, listOf(category))

    fun setAppCategoryOverrides(appPackage: String, categories: Collection<AppCategory>) {
        val distinct = categories.distinct()
        if (distinct.isEmpty()) {
            clearAppCategoryOverride(appPackage)
            return
        }
        prefs.edit {
            putString(
                APP_CATEGORY_OVERRIDE_PREFIX + appPackage,
                distinct.joinToString(",") { it.name },
            )
        }
    }

    fun clearAppCategoryOverride(appPackage: String) =
        prefs.edit { remove(APP_CATEGORY_OVERRIDE_PREFIX + appPackage) }

    fun clearAppCategoryOverrides() = prefs.edit {
        prefs.all.keys.filter { it.startsWith(APP_CATEGORY_OVERRIDE_PREFIX) }.forEach(::remove)
    }

    /**
     * Launchable items (keyed by [AppModel.identityKey]) hidden from the drawer's category list.
     * Search always finds them, and deep links are untouched.
     */
    var searchOnlyApps: Set<String>
        get() = prefs.getStringSet(SEARCH_ONLY_APPS, null)
            ?.filterTo(mutableSetOf()) { it.isNotBlank() }
            ?: emptySet()
        set(value) {
            val cleaned = value.filterTo(mutableSetOf()) { it.isNotBlank() }
            prefs.edit {
                if (cleaned.isEmpty()) remove(SEARCH_ONLY_APPS)
                else putStringSet(SEARCH_ONLY_APPS, cleaned)
            }
        }

    fun isHiddenFromBrowse(identityKey: String): Boolean =
        identityKey.isNotBlank() && identityKey in searchOnlyApps

    fun setHiddenFromBrowse(identityKey: String, hidden: Boolean) {
        if (identityKey.isBlank()) return
        val updated = searchOnlyApps.toMutableSet()
        if (hidden) updated.add(identityKey) else updated.remove(identityKey)
        searchOnlyApps = updated
    }

}

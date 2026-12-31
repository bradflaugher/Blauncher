package app.olauncher.data

import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * What a round button in the home-screen dock opens when tapped.
 */
enum class ShortcutKind {
    /** Opens Blauncher's own app drawer and unified search sheet. */
    APP_DRAWER,

    /** Launches an installed Android app (or auto-detects a password manager when unbound). */
    APP,

    /** Launches an Android pinned shortcut (such as a ConnectBot host shortcut). */
    PINNED_SHORTCUT,

    /** Opens an http/https web page in the default browser. */
    WEB_LINK,

    /** Hands an ssh:// URI to an installed SSH client (such as ConnectBot) via ACTION_VIEW. */
    SSH_LINK,

    /** Opens one app category over Home as a folder of app names. */
    FOLDER;

    companion object {
        fun fromName(name: String?): ShortcutKind = entries.firstOrNull { it.name == name } ?: APP
    }
}

/**
 * Where a home dock button gets its artwork: one of Blauncher's built-in monochrome vector glyphs,
 * the installed app's own monochrome icon (Android 15 AdaptiveIconDrawable.monochrome with a
 * grayscale fallback), or the app's native unthemed icon.
 */
enum class DockIconSource {
    GLYPH,
    CUSTOM_SVG,
    APP_ICON_MONO,
    APP_ICON_COLOR,

    /** A folder button's default: the glyph its category has in the drawer. */
    CATEGORY;

    companion object {
        fun fromName(name: String?): DockIconSource = entries.firstOrNull { it.name == name } ?: GLYPH
    }
}

/**
 * Horizontal spacing preset for buttons in the bottom Home dock.
 * - [BALANCED]: generous, even spacing across the dock width (default).
 * - [SPREAD]: edge-to-edge full width with outer buttons aligned to the screen margins.
 * - [COMPACT]: tighter centered cluster near the middle of the bottom row.
 */
enum class DockSpacing {
    BALANCED,
    SPREAD,
    COMPACT;

    fun next(): DockSpacing = when (this) {
        BALANCED -> SPREAD
        SPREAD -> COMPACT
        COMPACT -> BALANCED
    }

    companion object {
        fun fromName(name: String?): DockSpacing = entries.firstOrNull { it.name == name } ?: BALANCED
    }
}

/** How big the bottom Home dock's buttons are. [LARGE] suits tablets, and small or unsteady hands. */
enum class DockSize {
    STANDARD,
    LARGE;

    fun next(): DockSize = if (this == STANDARD) LARGE else STANDARD

    companion object {
        fun fromName(name: String?): DockSize = entries.firstOrNull { it.name == name } ?: STANDARD
    }
}

/**
 * One optional round button along the bottom of Home (0 to [MAX_COUNT] buttons, icons only).
 */
data class HomeShortcut(
    val id: String = UUID.randomUUID().toString(),
    val kind: ShortcutKind,
    val label: String,
    val glyph: ShortcutGlyph,
    val iconSource: DockIconSource = DockIconSource.GLYPH,
    /** ID of a user-imported custom SVG stored via [app.olauncher.helper.CustomSvgIcons]. */
    val customIconId: String = "",
    val packageName: String = "",
    val activityClassName: String? = null,
    val shortcutId: String = "",
    val user: String = "",
    val url: String = "",
    /** True on the default password-manager slot until the user points it somewhere else. */
    val autoPasswordManager: Boolean = false,
    /** What a [ShortcutKind.FOLDER] button lists. Its [label] is blank until the user names it. */
    val folder: HomeFolder? = null,
) {
    /** Whether this button has a concrete destination ready to launch. */
    val isBound: Boolean
        get() = when (kind) {
            ShortcutKind.APP_DRAWER -> true
            ShortcutKind.APP -> packageName.isNotBlank()
            ShortcutKind.PINNED_SHORTCUT -> packageName.isNotBlank() && shortcutId.isNotBlank()
            ShortcutKind.WEB_LINK -> url.isNotBlank()
            ShortcutKind.SSH_LINK -> url.isNotBlank()
            ShortcutKind.FOLDER -> folder != null
        }

    companion object {
        const val MAX_COUNT = 6

        fun appDrawer(
            id: String = "builtin_app_drawer",
            glyph: ShortcutGlyph = ShortcutGlyph.SEARCH,
            label: String = "Apps & search",
        ) = HomeShortcut(
            id = id,
            kind = ShortcutKind.APP_DRAWER,
            label = label,
            glyph = glyph,
            iconSource = DockIconSource.GLYPH,
        )

        fun defaultPasswordSlot(
            id: String = "builtin_password_manager",
            glyph: ShortcutGlyph = ShortcutGlyph.KEY,
            label: String = "Password manager",
            packageName: String = "",
            activityClassName: String? = null,
            user: String = "",
        ) = HomeShortcut(
            id = id,
            kind = ShortcutKind.APP,
            label = label,
            glyph = glyph,
            iconSource = DockIconSource.GLYPH,
            packageName = packageName,
            activityClassName = activityClassName,
            user = user,
            autoPasswordManager = packageName.isBlank(),
        )

        fun folder(category: AppCategory) = HomeShortcut(
            kind = ShortcutKind.FOLDER,
            label = "",
            glyph = ShortcutGlyph.FOLDER,
            iconSource = DockIconSource.CATEGORY,
            folder = HomeFolder(category),
        )

        /** Fresh-install dock: Apps & search on the left, Password manager on the right. */
        fun defaults(): List<HomeShortcut> = listOf(appDrawer(), defaultPasswordSlot())

        /**
         * Validates and normalizes an SSH URI such as `ssh://user@host:22/#agent` or a
         * bare `user@host/#agent`. Only the `ssh` scheme is accepted; `javascript:`,
         * `file:`, `intent:`, and whitespace/control characters are refused.
         */
        fun normalizeSshUrl(input: String): String? {
            val text = input.trim()
            if (text.isEmpty() || text.any { it.isWhitespace() || it.isISOControl() }) return null
            val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*://").containsMatchIn(text)
            if (!hasScheme && Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:").containsMatchIn(text)) {
                // Reject other schemes like javascript:, file:, intent:, http: (unless user@host:port).
                val beforeColon = text.substringBefore(':')
                if ('@' !in beforeColon && '.' !in beforeColon && !beforeColon.equals("localhost", ignoreCase = true)) {
                    return null
                }
            }
            val candidate = if (hasScheme) text else "ssh://$text"
            val uri = Uri.parse(candidate)
            val scheme = uri.scheme?.lowercase() ?: return null
            if (scheme != "ssh") return null
            val host = uri.host?.trim().orEmpty()
            if (host.isEmpty() || host.startsWith('.') || host.endsWith('.')) return null
            return "ssh" + candidate.substring(scheme.length)
        }

        /** Human-readable short summary of an SSH target, e.g. `agent` or `user@host`. */
        fun shortSshLabel(url: String): String {
            val uri = Uri.parse(url)
            val fragment = uri.fragment?.trim().orEmpty()
            if (fragment.isNotEmpty()) return fragment
            val host = uri.host?.trim().orEmpty()
            val user = uri.userInfo?.substringBefore(':')?.trim().orEmpty()
            return when {
                user.isNotEmpty() && host.isNotEmpty() -> "$user@$host"
                host.isNotEmpty() -> host
                else -> url.removePrefix("ssh://")
            }
        }

        fun toJson(shortcuts: List<HomeShortcut>): String = JSONArray().apply {
            shortcuts.take(MAX_COUNT).forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("kind", s.kind.name)
                    put("label", s.label)
                    put("glyph", s.glyph.name)
                    put("iconSource", s.iconSource.name)
                    if (s.customIconId.isNotEmpty()) put("customIconId", s.customIconId)
                    if (s.packageName.isNotEmpty()) put("packageName", s.packageName)
                    if (!s.activityClassName.isNullOrEmpty()) put("activityClassName", s.activityClassName)
                    if (s.shortcutId.isNotEmpty()) put("shortcutId", s.shortcutId)
                    if (s.user.isNotEmpty()) put("user", s.user)
                    if (s.url.isNotEmpty()) put("url", s.url)
                    if (s.autoPasswordManager) put("autoPasswordManager", true)
                    if (s.folder != null) put("folder", HomeFolder.toJson(s.folder))
                })
            }
        }.toString()

        /** Parses what [toJson] wrote; unreadable entries are dropped safely. */
        fun fromJson(
            json: String?,
            resolveCategory: (String) -> AppCategory? = AppCategory::builtInOrNull,
        ): List<HomeShortcut>? {
            if (json == null) return null
            val array = runCatching { JSONArray(json) }.getOrNull() ?: return null
            return (0 until array.length()).mapNotNull { idx ->
                val obj = array.optJSONObject(idx) ?: return@mapNotNull null
                val kind = ShortcutKind.fromName(obj.optString("kind"))
                val url = obj.optString("url")
                if (kind == ShortcutKind.WEB_LINK && WebLink.normalizeUrl(url) == null) return@mapNotNull null
                if (kind == ShortcutKind.SSH_LINK && normalizeSshUrl(url) == null) return@mapNotNull null
                val folder = if (kind == ShortcutKind.FOLDER) {
                    HomeFolder.fromJson(obj.optJSONObject("folder"), resolveCategory)
                } else null
                if (kind == ShortcutKind.FOLDER && folder == null) return@mapNotNull null
                HomeShortcut(
                    id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                    kind = kind,
                    label = obj.optString("label"),
                    glyph = ShortcutGlyph.fromName(obj.optString("glyph")),
                    iconSource = DockIconSource.fromName(obj.optString("iconSource")),
                    customIconId = obj.optString("customIconId"),
                    packageName = obj.optString("packageName"),
                    activityClassName = obj.optString("activityClassName").takeIf { it.isNotBlank() },
                    shortcutId = obj.optString("shortcutId"),
                    user = obj.optString("user"),
                    url = url,
                    autoPasswordManager = obj.optBoolean("autoPasswordManager", false),
                    folder = folder,
                )
            }.take(MAX_COUNT)
        }
    }
}

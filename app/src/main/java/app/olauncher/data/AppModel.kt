package app.olauncher.data

import android.os.UserHandle
import java.text.CollationKey

sealed class AppModel : Comparable<AppModel> {
    abstract val appLabel: String
    abstract val key: CollationKey?
    abstract val appPackage: String
    abstract val user: UserHandle
    abstract val isNew: Boolean
    abstract val category: AppCategory?

    /**
     * Stable prefs key for one app or pinned shortcut in one profile: a shortcut's rename is
     * stored under it, and search uses it to list each app once. Empty for rows that are not apps.
     */
    val identityKey: String
        get() = when (this) {
            is App -> identityKeyFor(appPackage, user.toString(), null)
            is PinnedShortcut -> identityKeyFor(appPackage, user.toString(), shortcutId)
            is Link -> appPackage
            is AddWebLink, is AddSshLink, is AddApp, is LauncherSettings, is PeekHidden, is PrivateSpaceHeader, is GroupHeader -> ""
        }

    companion object {
        /**
         * The identity key for an app or pinned shortcut stored as package + user string. A
         * shortcut's key also names its package, since shortcut ids are only unique per app.
         */
        fun identityKeyFor(appPackage: String, userString: String, shortcutId: String?): String = when {
            appPackage.isBlank() -> ""
            shortcutId.isNullOrBlank() -> "$appPackage|$userString"
            else -> "shortcut:$appPackage/$shortcutId|$userString"
        }
    }

    data class App(
        override val appLabel: String,
        override val key: CollationKey?,
        override val appPackage: String,
        val activityClassName: String?,
        override val isNew: Boolean = false,
        override val user: UserHandle,
        override val category: AppCategory = AppCategory.OTHER,
    ) : AppModel()

    data class PinnedShortcut(
        override val appLabel: String,
        override val key: CollationKey?,
        override val appPackage: String,
        val shortcutId: String,
        override val isNew: Boolean = false,
        override val user: UserHandle,
        override val category: AppCategory = AppCategory.OTHER,
    ) : AppModel()

    /**
     * A web or SSH link the user added (see [WebLink]), listed like an app and opened in the
     * browser or SSH client. Its [appPackage] is a stand-in, `weblink:<id>`, so the drawer's
     * per-app plumbing (search, smart order, the long-press menu) treats it as one more row; it is
     * never a real package.
     */
    data class Link(
        override val appLabel: String,
        override val key: CollationKey?,
        val linkId: String,
        val url: String,
        override val category: AppCategory = AppCategory.OTHER,
        override val user: UserHandle = android.os.Process.myUserHandle(),
    ) : AppModel() {
        override val appPackage: String = packageFor(linkId)
        override val isNew: Boolean = false

        companion object {
            const val PACKAGE_PREFIX = "weblink:"
            fun packageFor(linkId: String) = PACKAGE_PREFIX + linkId
        }
    }

    /**
     * The drawer's "Add a web link" row: at the end of the categories, or under search results
     * when the text typed is a web address, which it then fills in as [url]. Never stored.
     */
    data class AddWebLink(
        val url: String? = null,
        override val user: UserHandle = android.os.Process.myUserHandle(),
    ) : AppModel() {
        override val appLabel: String = ""
        override val key: CollationKey? = null
        override val appPackage: String = ""
        override val isNew: Boolean = false
        override val category: AppCategory? = null
    }

    /**
     * The drawer's "Add an SSH link" row: at the end of the categories, or under search results
     * when the text typed is an `ssh://` address, which it then fills in as [url]. Never stored.
     */
    data class AddSshLink(
        val url: String? = null,
        override val user: UserHandle = android.os.Process.myUserHandle(),
    ) : AppModel() {
        override val appLabel: String = ""
        override val key: CollationKey? = null
        override val appPackage: String = ""
        override val isNew: Boolean = false
        override val category: AppCategory? = null
    }

    /**
     * The drawer's "Add an app" row at the end of the categories: asks the user to open their
     * app store (Play Store, Galaxy Store, F-Droid, etc.) to install a new app. Never stored.
     */
    data class AddApp(
        override val user: UserHandle = android.os.Process.myUserHandle(),
    ) : AppModel() {
        override val appLabel: String = ""
        override val key: CollationKey? = null
        override val appPackage: String = ""
        override val isNew: Boolean = false
        override val category: AppCategory? = null
    }

    /**
     * The drawer's "Blauncher settings" row, so Settings stays reachable however full Home is:
     * at the end of the categories, or under search results for it. Never stored.
     */
    data class LauncherSettings(
        override val user: UserHandle = android.os.Process.myUserHandle(),
    ) : AppModel() {
        override val appLabel: String = ""
        override val key: CollationKey? = null
        override val appPackage: String = ""
        override val isNew: Boolean = false
        override val category: AppCategory? = null
    }

    /**
     * The drawer's temporary peek row when at least one app is hidden from browse: toggles a
     * one-visit reveal of hidden apps in categories that resets when the drawer closes. Never stored.
     */
    data class PeekHidden(
        val hiddenCount: Int = 0,
        val showing: Boolean = false,
        override val user: UserHandle = android.os.Process.myUserHandle(),
    ) : AppModel() {
        override val appLabel: String = ""
        override val key: CollationKey? = null
        override val appPackage: String = ""
        override val isNew: Boolean = false
        override val category: AppCategory? = null
    }

    data class PrivateSpaceHeader(
        val isLocked: Boolean = true,
        override val user: UserHandle = android.os.Process.myUserHandle(),
    ) : AppModel() {
        override val appLabel: String = ""
        override val key: CollationKey? = null
        override val appPackage: String = ""
        override val isNew: Boolean = false
        override val category: AppCategory? = null
    }

    /**
     * A category's row in the drawer while nothing is typed: its glyph, name and app count. A
     * tap opens it to list its apps below, closing whichever other was open. [sectionKey] tells
     * the main list's groups from Private Space's. Built by the drawer adapter, never stored.
     */
    data class GroupHeader(
        val group: AppCategory,
        val sectionKey: String,
        val appCount: Int,
        val hasNewApp: Boolean,
        val expanded: Boolean,
        override val user: UserHandle = android.os.Process.myUserHandle(),
        /** What the user calls the category, see [Prefs.categoryName]. */
        val name: String = group.displayName,
        /** The category's glyph resource, included so DiffUtil rebinds after custom icon edits. */
        val iconRes: Int = group.iconRes,
    ) : AppModel() {
        override val appLabel: String = name
        override val key: CollationKey? = null
        override val appPackage: String = ""
        override val isNew: Boolean = false
        override val category: AppCategory = group
    }

    override fun compareTo(other: AppModel): Int = when {
        key != null && other.key != null -> key!!.compareTo(other.key)
        else -> appLabel.compareTo(other.appLabel, true)
    }
}

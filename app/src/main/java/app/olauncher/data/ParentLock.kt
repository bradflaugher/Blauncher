package app.olauncher.data

import androidx.annotation.StringRes
import app.olauncher.R

/** Which parts of the launcher ask a math question first; see [app.olauncher.ui.ParentGate]. */
enum class ParentLock(@param:StringRes val label: Int) {
    OFF(R.string.off),

    /** Settings, and everything on Home that changes it. */
    SETTINGS(R.string.parent_lock_settings),

    /** The app drawer too. It can't be locked alone, since settings turn the lock off. */
    SETTINGS_AND_APPS(R.string.parent_lock_settings_and_apps);

    val coversSettings: Boolean get() = this != OFF
    val coversApps: Boolean get() = this == SETTINGS_AND_APPS

    companion object {
        fun fromName(name: String?): ParentLock = entries.firstOrNull { it.name == name } ?: OFF
    }
}

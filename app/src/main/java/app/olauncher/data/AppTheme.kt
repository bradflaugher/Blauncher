package app.olauncher.data

import android.app.UiModeManager
import androidx.annotation.StringRes
import app.olauncher.R

/** Black paper, white paper (easier on e-ink screens), or whichever the phone is using. */
enum class AppTheme(@StringRes val label: Int, val nightMode: Int) {
    DARK(R.string.theme_dark, UiModeManager.MODE_NIGHT_YES),
    LIGHT(R.string.theme_light, UiModeManager.MODE_NIGHT_NO),
    SYSTEM(R.string.theme_system, UiModeManager.MODE_NIGHT_AUTO);

    companion object {
        fun fromName(name: String?): AppTheme = entries.firstOrNull { it.name == name } ?: DARK
    }
}

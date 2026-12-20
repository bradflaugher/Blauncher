package app.olauncher.data

object Constants {

    object Key {
        const val FLAG = "flag"
        const val DOCK_DRAFT_JSON = "dock_draft_json"
        const val DOCK_CUSTOM_ICON = "dock_custom_icon"
    }

    /** Sentinel package stored on a swipe gesture when the user points it at Blauncher's own drawer. */
    const val SWIPE_APP_DRAWER_PACKAGE = "blauncher:drawer"

    object UserState {
        const val START = "START"
    }

    object SwipeDownAction {
        const val SEARCH = 1
        const val NOTIFICATIONS = 2
    }

    object CharacterIndicator {
        const val SHOW = 102
        const val HIDE = 101
    }

    const val FLAG_LAUNCH_APP = 100

    const val FLAG_SET_SWIPE_LEFT_APP = 11
    const val FLAG_SET_SWIPE_RIGHT_APP = 12
    const val FLAG_SET_CALENDAR_APP = 13
    const val FLAG_SET_PASSWORD_APP = 14
    const val FLAG_SET_SWIPE_UP_APP = 15
    const val FLAG_SET_APP_STORE = 16
    const val FLAG_SET_DOCK_SHORTCUT = 17

    /** Flags whose drawer visit picks an app for a slot rather than launching one. */
    val APP_PICKER_FLAGS = FLAG_SET_SWIPE_LEFT_APP..FLAG_SET_DOCK_SHORTCUT

    /**
     * Password managers the home-screen shortcut binds to on its own when none has been
     * chosen yet, tried in this order. The user can always pick a different app.
     */
    val KNOWN_PASSWORD_MANAGERS = listOf(
        "com.x8bit.bitwarden",
        "com.onepassword.android",
        "com.agilebits.onepassword",
        "proton.android.pass",
        "com.kunzisoft.keepass.free",
        "com.kunzisoft.keepass.libre",
        "keepass2android.keepass2android",
        "io.enpass.app",
        "com.callpod.android_apps.keeper",
        "com.lastpass.lpandroid",
        "com.dashlane",
        "com.nordpass.android.app.password.manager",
    )

    const val PLAY_STORE_PACKAGE = "com.android.vending"

    /**
     * App stores tried in preference order when offering to install an app, starting with Google
     * Play Store and covering common alternatives (Galaxy Store, F-Droid clients, Aurora,
     * Obtainium, Accrescent, Amazon).
     */
    val KNOWN_APP_STORES = listOf(
        PLAY_STORE_PACKAGE,
        "com.sec.android.app.samsungapps",
        "org.fdroid.fdroid",
        "com.looker.droidify",
        "com.machiav3lli.fdroid",
        "com.aurora.store",
        "dev.imranr.obtainium",
        "dev.imranr.obtainium.fdroid",
        "app.accrescent.client",
        "com.amazon.venezia",
    )

    const val LONG_PRESS_DELAY_MS = 500L
    const val ONE_HOUR_IN_MILLIS = 3600000L

    const val MIN_ANIM_REFRESH_RATE = 30f

    const val URL_OLAUNCHER_GITHUB = "https://github.com/bradflaugher/Blauncher"
    const val URL_PRIVACY_POLICY = "https://bradflaugher.github.io/Blauncher/privacy/"
    const val URL_FEEDBACK = "https://github.com/bradflaugher/Blauncher/issues/new"
    const val URL_PLAY_STORE = "https://play.google.com/store/apps/details?id=com.bradflaugher.blauncher"
    /** The same listing in the Play Store app, which is where a rating can be left. */
    const val URL_PLAY_STORE_APP = "market://details?id=com.bradflaugher.blauncher"

}

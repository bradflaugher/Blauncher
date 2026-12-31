package app.olauncher.ui

import android.app.Application
import android.app.UiModeManager
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Looper
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.test.core.app.ApplicationProvider
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.AppTheme
import app.olauncher.data.Prefs
import app.olauncher.helper.WallpaperBackground
import app.olauncher.helper.getColorFromAttr
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
class ThemeUiTest {

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app: Application = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() {
        Prefs(app).apply {
            firstOpen = false
            launcherRestartTimestamp = System.currentTimeMillis()
            learnAllTips()
        }
    }

    @Test
    @Config(qualifiers = "night")
    fun homeIsPlainBlackByDefault() {
        val activity = activityRule.buildMainActivity()
        idle()

        assertEquals(AppTheme.DARK, Prefs(app).theme)
        assertEquals(UiModeManager.MODE_NIGHT_YES, nightMode())
        assertEquals(Color.BLACK, (activity.window.decorView.background as ColorDrawable).color)
        assertEquals(Color.WHITE, activity.getColorFromAttr(R.attr.primaryColor))
        assertEquals(Color.TRANSPARENT, activity.getColorFromAttr(R.attr.homeVeilColor))
        // Keep FLAG_SHOW_WALLPAPER even on Plain so Android uses the launcher center-zoom transition.
        assertTrue(activity.showsWallpaper())
    }

    @Test
    @Config(qualifiers = "notnight")
    fun lightThemeIsBlackOnPlainWhite() {
        Prefs(app).theme = AppTheme.LIGHT
        val activity = activityRule.buildMainActivity()
        idle()

        assertEquals(UiModeManager.MODE_NIGHT_NO, nightMode())
        assertEquals(Color.WHITE, (activity.window.decorView.background as ColorDrawable).color)
        assertEquals(Color.BLACK, activity.getColorFromAttr(R.attr.primaryColor))
    }

    @Test
    fun settingsChangesTheTheme() {
        val activity = openSettings()

        activity.findViewById<View>(R.id.themeValue).performClick()
        idle()
        val list = (ShadowDialog.getLatestDialog() as AlertDialog).listView
        list.performItemClick(null, AppTheme.LIGHT.ordinal, AppTheme.LIGHT.ordinal.toLong())
        idle()

        assertEquals(AppTheme.LIGHT, Prefs(app).theme)
        assertEquals(UiModeManager.MODE_NIGHT_NO, nightMode())
        assertEquals(
            activity.getString(R.string.theme_light),
            activity.findViewById<TextView>(R.id.themeValue).text.toString(),
        )
    }

    @Test
    fun wallpaperIsOptInAndOpensTheSystemPicker() {
        val plain = openSettings()
        assertEquals(View.GONE, plain.findViewById<View>(R.id.chooseWallpaper).visibility)
        plain.findViewById<View>(R.id.backgroundValue).performClick()
        idle()
        assertTrue(Prefs(app).showWallpaper)

        val activity = openSettings()
        assertTrue(activity.showsWallpaper())
        // Not a plain transparent color, which leaves whatever an earlier frame drew.
        assertTrue(activity.window.decorView.background is WallpaperBackground)
        val choose = activity.findViewById<View>(R.id.chooseWallpaper)
        assertEquals(View.VISIBLE, choose.visibility)
        shadowOf(app).clearNextStartedActivities()
        choose.performClick()
        val chooser = shadowOf(app).nextStartedActivity
        val picker = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SET_WALLPAPER, picker?.action)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun wallpaperBackgroundWipesWhatAnEarlierFrameLeft() {
        val frame = Bitmap.createBitmap(20, 40, Bitmap.Config.ARGB_8888)
        frame.eraseColor(Color.WHITE)
        WallpaperBackground().apply { setBounds(0, 0, 20, 40) }.draw(Canvas(frame))

        for (y in 0 until 40) assertTrue(Color.alpha(frame.getPixel(10, y)) <= 1)
    }

    private fun openSettings(): MainActivity = activityRule.buildMainActivity().also {
        idle()
        it.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()
    }

    private fun nightMode() = shadowOf(app.getSystemService(UiModeManager::class.java)).applicationNightMode

    private fun MainActivity.showsWallpaper() =
        window.attributes.flags and WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER != 0

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()
}

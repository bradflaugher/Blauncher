package app.olauncher.ui

import android.app.Application
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.navigation.findNavController
import androidx.test.core.app.ApplicationProvider
import app.olauncher.MainActivity
import app.olauncher.R
import app.olauncher.data.DockSize
import app.olauncher.data.DockSpacing
import app.olauncher.data.HomeShortcut
import app.olauncher.data.ParentLock
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.helper.AttemptLimiter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowToast
import java.time.Duration

/** The parent lock and the large dock, on a tablet the size of the one they were made for. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w800dp-h1280dp-hdpi")
class ParentLockUiTest {

    @get:Rule
    val activityRule = RobolectricActivityRule()

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val prefs get() = Prefs(app)

    @Before
    fun setUp() {
        prefs.apply {
            firstOpen = false
            launcherRestartTimestamp = System.currentTimeMillis()
            learnAllTips()
        }
        ShadowDialog.reset()
    }

    @Test
    fun withoutTheLockNothingAsks() {
        val activity = home()
        activity.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()
        assertNull(gate())
        assertEquals(R.id.settingsFragment, activity.destination())
    }

    @Test
    fun settingsOpenOnlyOnTheRightAnswer() {
        prefs.parentLock = ParentLock.SETTINGS
        val activity = home()
        activity.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()
        assertEquals(R.id.mainFragment, activity.destination())

        val first = question()
        answer(1)
        assertTrue(gate()!!.isShowing)
        assertNotEquals(first, question())
        assertEquals(R.id.mainFragment, activity.destination())

        answer(solution())
        assertNull(gate())
        assertEquals(R.id.settingsFragment, activity.destination())
    }

    @Test
    fun hardwareEnterAnswersOnce() {
        prefs.parentLock = ParentLock.SETTINGS
        val activity = home()
        activity.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()
        val field = gate()!!.findViewById<TextView>(R.id.parentAnswer)!!
        field.text = solution().toString()
        field.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
        field.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        idle()
        assertEquals(R.id.settingsFragment, activity.destination())
    }

    @Test
    fun settingsLockLeavesTheDrawerOpenToAll() {
        prefs.parentLock = ParentLock.SETTINGS
        val activity = home()
        activity.dockButton(0).performClick()
        settle()
        assertNull(gate())
        assertTrue(activity.drawerIsUp())
    }

    @Test
    fun everyWayToTheDrawerAsks() {
        prefs.parentLock = ParentLock.SETTINGS_AND_APPS
        val activity = home()
        val root = activity.findViewById<View>(R.id.mainLayout)
        val ways = listOf<() -> Unit>(
            { activity.dockButton(0).performClick() },
            { root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)) },
            { root.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_M)) },
        )
        ways.forEach { open ->
            root.requestFocus()
            open()
            settle()
            assertTrue(gate()!!.isShowing)
            assertFalse(activity.drawerIsUp())
            gate()!!.dismiss()
            idle()
        }
        assertEquals("", activity.findViewById<TextView>(R.id.searchInput).text.toString())

        activity.dockButton(0).performClick()
        idle()
        answer(solution())
        settle()
        assertTrue(activity.drawerIsUp())
    }

    @Test
    fun editingHomeAsksToo() {
        prefs.parentLock = ParentLock.SETTINGS
        val activity = home()
        val ways = listOf(activity.dockButton(0), activity.findViewById(R.id.date))
        ways.forEach { view ->
            view.performLongClick()
            idle()
            assertTrue(gate()!!.isShowing)
            gate()!!.dismiss()
            idle()
        }
        assertEquals(R.id.mainFragment, activity.destination())
    }

    @Test
    fun threeWrongAnswersPauseTheQuestion() {
        prefs.parentLock = ParentLock.SETTINGS
        val activity = home()
        val root = activity.findViewById<View>(R.id.mainLayout)
        root.performContextClick()
        idle()
        repeat(AttemptLimiter.MAX_MISSES) { answer(1) }
        assertNull(gate())
        assertEquals("Too many tries. Wait 30 seconds.", ShadowToast.getTextOfLatestToast())

        root.performContextClick()
        idle()
        assertNull(gate())

        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(AttemptLimiter.COOL_DOWN_MS))
        root.performContextClick()
        idle()
        assertTrue(gate()!!.isShowing)
    }

    @Test
    fun leavingHomePutsTheQuestionAway() {
        prefs.parentLock = ParentLock.SETTINGS
        val controller = activityRule.buildMainController()
        idle()
        controller.get().findViewById<View>(R.id.mainLayout).performContextClick()
        idle()
        assertTrue(gate()!!.isShowing)
        controller.pause()
        idle()
        assertNull(gate())
    }

    @Test
    fun settingsTurnTheLockAndTheLargeDockOn() {
        val activity = home()
        activity.findViewById<View>(R.id.mainLayout).performContextClick()
        idle()
        activity.findViewById<View>(R.id.dockIconSize).performClick()
        assertEquals(DockSize.LARGE, prefs.dockIconSize)

        activity.findViewById<View>(R.id.parentLockValue).performClick()
        idle()
        val list = (ShadowDialog.getLatestDialog() as AlertDialog).listView
        val choice = ParentLock.SETTINGS_AND_APPS.ordinal
        list.performItemClick(null, choice, choice.toLong())
        idle()
        assertEquals(ParentLock.SETTINGS_AND_APPS, prefs.parentLock)
        assertEquals(
            "Settings and app drawer",
            activity.findViewById<TextView>(R.id.parentLockValue).text.toString(),
        )
    }

    @Test
    fun largeDockFitsSixButtonsInEverySpacing() = assertLargeDockFits()

    @Test
    @Config(qualifiers = "w360dp-h800dp-xxhdpi")
    fun largeDockFitsAPhoneToo() = assertLargeDockFits()

    private fun assertLargeDockFits() {
        prefs.homeShortcuts = List(HomeShortcut.MAX_COUNT) {
            HomeShortcut(id = "$it", kind = ShortcutKind.WEB_LINK, label = "$it", glyph = ShortcutGlyph.PRINTER_3D, url = "https://example.com/$it")
        }
        val standard = dockOf(home()).getChildAt(0).iconWidth()
        prefs.dockIconSize = DockSize.LARGE
        DockSpacing.entries.forEach { spacing ->
            prefs.dockIconSpacing = spacing
            val dock = dockOf(home())
            val first = dock.getChildAt(0)
            val last = dock.getChildAt(dock.childCount - 1)
            assertTrue("$spacing", first.iconWidth() > standard)
            assertEquals("$spacing", first.width, last.width)
            assertTrue("$spacing", first.left >= 0 && last.right <= dock.width)
        }
    }

    private fun View.iconWidth() = width - paddingLeft - paddingRight

    private fun home(): MainActivity = activityRule.buildMainActivity().also { settle() }

    private fun dockOf(activity: MainActivity): LinearLayout = activity.findViewById(R.id.homeDock)

    private fun MainActivity.dockButton(index: Int): View = findViewById<ViewGroup>(R.id.homeDock).getChildAt(index)

    private fun MainActivity.destination() = findNavController(R.id.nav_host_fragment).currentDestination?.id

    private fun MainActivity.drawerIsUp() = findViewById<View>(R.id.sheet).visibility == View.VISIBLE

    private fun gate(): AlertDialog? = (ShadowDialog.getLatestDialog() as? AlertDialog)
        ?.takeIf { it.isShowing && it.findViewById<View>(R.id.parentQuestion) != null }

    private fun question() = gate()!!.findViewById<TextView>(R.id.parentQuestion)!!.text.toString()

    private fun solution() = question().substringBefore(" =").split(" × ").map(String::toInt).reduce(Int::times)

    private fun answer(value: Int) {
        val dialog = gate()!!
        dialog.findViewById<TextView>(R.id.parentAnswer)!!.text = value.toString()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
        idle()
    }

    private fun idle() = shadowOf(Looper.getMainLooper()).idle()

    private fun settle() = shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
}

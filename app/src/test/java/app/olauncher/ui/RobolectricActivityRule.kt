package app.olauncher.ui

import android.app.Activity
import android.content.Intent
import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import app.olauncher.MainActivity
import app.olauncher.helper.ioDispatcher
import kotlinx.coroutines.Dispatchers
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import java.util.concurrent.Executor

/**
 * Keeps Robolectric activity tests deterministic and isolated:
 * - Runs [ioDispatcher] work synchronously on the test thread so `getAppsList` / `getPrivateSpaceApps`
 *   cannot outlive a test and race with Robolectric's teardown (`ShadowActivityThread.currentApplication()`).
 * - Diffs `ListAdapter` lists on the test thread too, so a list shows what it was given once the
 *   main looper is idle, instead of whenever a pool thread gets to it.
 * - Destroys every launched [ActivityController] in [finished], cancelling `lifecycleScope` / `viewModelScope`
 *   jobs, unregistering receivers, and draining pending main-looper callbacks before the sandbox resets.
 */
class RobolectricActivityRule : TestWatcher() {

    private val controllers = mutableListOf<ActivityController<*>>()

    override fun starting(description: Description) {
        ioDispatcher = Dispatchers.Main.immediate
        diffListsInline()
        resetAndroidViewModelFactory()
    }

    fun buildMainActivity(intent: Intent? = null): MainActivity =
        buildMainController(intent).get()

    fun buildMainController(intent: Intent? = null): ActivityController<MainActivity> =
        track(Robolectric.buildActivity(MainActivity::class.java, intent).setup())

    fun <T : Activity> track(controller: ActivityController<T>): ActivityController<T> {
        controllers += controller
        return controller
    }

    override fun finished(description: Description) {
        try {
            controllers.asReversed().forEach { controller ->
                runCatching {
                    val activity = controller.get()
                    if (!activity.isDestroyed) {
                        controller.pause().stop().destroy()
                    }
                }
            }
            controllers.clear()
            runCatching { shadowOf(Looper.getMainLooper()).idle() }
        } finally {
            resetAndroidViewModelFactory()
            ioDispatcher = Dispatchers.IO
        }
    }

    /** Swaps the thread pool every `ListAdapter` shares, which has no public setter for the default. */
    private fun diffListsInline() {
        Class.forName("androidx.recyclerview.widget.AsyncDifferConfig\$Builder")
            .getDeclaredField("sDiffExecutor")
            .apply { isAccessible = true }
            .set(null, Executor { it.run() })
    }

    /**
     * `AndroidViewModelFactory.getInstance(app)` caches the first test's `Application` in a static
     * singleton (`_instance`), leaking torn-down Robolectric contexts into later tests' ViewModels.
     */
    private fun resetAndroidViewModelFactory() {
        runCatching {
            ViewModelProvider.AndroidViewModelFactory::class.java
                .getDeclaredField("_instance")
                .apply { isAccessible = true }
                .set(null, null)
        }
    }
}

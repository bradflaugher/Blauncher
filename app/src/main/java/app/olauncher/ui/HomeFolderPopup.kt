package app.olauncher.ui

import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import app.olauncher.data.AppModel
import app.olauncher.data.HomeFolder
import app.olauncher.data.HomeShortcut

/**
 * Opens a dock folder over Home: [view] grows out of the button that was tapped while everything
 * [behind] it steps back. The [layer] stops short of the [dock], so the same button closes the
 * folder and another folder's button switches to that one; a tap anywhere else closes it.
 */
class HomeFolderPopup(
    private val layer: FrameLayout,
    private val view: HomeFolderView,
    private val dock: ViewGroup,
    private val behind: List<View>,
    private val onOpenChanged: (open: Boolean) -> Unit,
) {

    /** The [HomeShortcut.id] of the open folder, or null when none is. */
    var openId: String? = null
        private set

    private var isOpening = false
    private var pendingShow: (() -> Unit)? = null

    init {
        layer.setOnClickListener { close() }
        // A tap between two names is not a tap beside the folder.
        view.isClickable = true
    }

    /** Opens folder [id], or closes it when it is the open one. Returns whether it is open now. */
    fun toggle(id: String): Boolean {
        if (openId == id) {
            close()
            return false
        }
        openId = id
        isOpening = false
        pendingShow = null
        // Whatever was open or still closing goes at once; [show] brings the new one in.
        view.animate().cancel()
        layer.isVisible = false
        onOpenChanged(true)
        return true
    }

    /** Fills the open folder, and brings it on screen if it isn't yet. */
    fun show(
        shortcut: HomeShortcut,
        folder: HomeFolder,
        name: String,
        apps: List<AppModel>,
        onOpenApp: (AppModel) -> Unit,
        onOpenAll: () -> Unit,
        onEdit: () -> Unit,
    ) {
        val home = dock.parent as View
        if (home.height == 0) return
        // Rebuilt dock buttons report left == width == 0 until laid out; positioning from them
        // would snap a right-side folder to the far left for one frame. Home's layout listener
        // calls back once the dock has its real coordinates.
        if (!dock.isLaidOut || dock.isLayoutRequested) return
        val button = dock.children.find { it.tag == shortcut.id } ?: return
        if (button.width == 0) return

        // Defer async list updates (such as onResume's getAppList()) until the opening animation
        // finishes so rows and height do not jump mid-scale.
        if (layer.isVisible && isOpening) {
            pendingShow = {
                if (openId == shortcut.id) {
                    show(shortcut, folder, name, apps, onOpenApp, onOpenAll, onEdit)
                }
            }
            return
        }

        val aboveDock = home.height - dock.top
        if ((layer.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin != aboveDock) {
            layer.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = aboveDock }
        }
        val margins = view.layoutParams as ViewGroup.MarginLayoutParams
        view.show(
            shortcut, folder, name, apps,
            maxHeightPx = home.height - aboveDock - margins.topMargin - margins.bottomMargin,
            onOpenApp, onOpenAll, onEdit,
        )

        // Centered over its button as far as the margins allow, and growing out of it.
        val room = (home.width - margins.leftMargin - margins.rightMargin).coerceAtLeast(0)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(room, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
        )
        val slack = (room - view.measuredWidth) / 2f
        val buttonX = dock.left + button.left + button.width / 2f
        val shift = (buttonX - home.width / 2f).coerceIn(-slack, slack)
        view.translationX = shift
        view.pivotX = (buttonX - home.width / 2f - shift + view.measuredWidth / 2f)
            .coerceIn(0f, view.measuredWidth.toFloat())
        view.pivotY = view.measuredHeight.toFloat()

        if (layer.isVisible) return
        ViewCompat.setAccessibilityPaneTitle(view, name)
        layer.isVisible = true
        isOpening = true
        view.alpha = 0f
        view.scaleX = CLOSED_SCALE
        view.scaleY = CLOSED_SCALE
        view.animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setDuration(OPEN_MS).setInterpolator(DecelerateInterpolator(1.5f)).withEndAction {
                isOpening = false
                val deferred = pendingShow
                pendingShow = null
                deferred?.invoke()
            }
        behind.forEach {
            it.animate().cancel()
            it.animate().alpha(BEHIND_ALPHA).setDuration(OPEN_MS)
            it.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
    }

    fun close(animate: Boolean = true) {
        if (openId == null) return
        openId = null
        isOpening = false
        pendingShow = null
        behind.forEach {
            it.animate().cancel()
            if (animate) it.animate().alpha(1f).setDuration(CLOSE_MS) else it.alpha = 1f
            it.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        }
        view.animate().cancel()
        if (animate && layer.isVisible) {
            view.animate().alpha(0f).scaleX(CLOSED_SCALE).scaleY(CLOSED_SCALE)
                .setDuration(CLOSE_MS).withEndAction { if (openId == null) layer.isVisible = false }
        } else layer.isVisible = false
        onOpenChanged(false)
    }

    private companion object {
        const val OPEN_MS = 200L
        const val CLOSE_MS = 130L
        const val CLOSED_SCALE = 0.7f
        const val BEHIND_ALPHA = 0.25f
    }
}

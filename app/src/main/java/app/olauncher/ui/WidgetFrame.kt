package app.olauncher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import app.olauncher.R
import app.olauncher.helper.BlauncherWidgetHostView
import kotlin.math.roundToInt

/**
 * Holds one widget on Home at its chosen height and tells the widget the size it got. While
 * [startResize] is on, an outline with a handle covers the widget: dragging the handle changes
 * the height live, and a tap anywhere else on it finishes.
 */
@SuppressLint("ViewConstructor") // Only ever created in code.
class WidgetFrame(
    context: Context,
    private val hostView: BlauncherWidgetHostView,
    heightDp: Int,
) : FrameLayout(context) {

    private val density = resources.displayMetrics.density
    private var resizeOverlay: View? = null
    private var onFinished: ((Int) -> Unit)? = null

    var heightDp: Int = heightDp
        private set

    val isResizing get() = resizeOverlay != null

    init {
        addView(hostView, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> if (!isResizing) reportSize() }
    }

    private fun reportSize() {
        if (width > 0) hostView.updateSizeDp(width / density, heightDp.toFloat())
    }

    /** Shows the resize handle; [onFinished] gets the height in dp once resizing ends. */
    @SuppressLint("ClickableViewAccessibility") // TalkBack users get the preset heights instead.
    fun startResize(minDp: Int, maxDp: Int, onFinished: (Int) -> Unit) {
        if (isResizing) return
        this.onFinished = onFinished
        val overlay = FrameLayout(context).apply {
            setBackgroundResource(R.drawable.bg_widget_resize)
            contentDescription = context.getString(R.string.widget_resize_done)
            setOnClickListener { finishResize() }
        }
        val handle = ImageView(context).apply {
            setImageResource(R.drawable.ic_drag_handle)
            scaleType = ImageView.ScaleType.CENTER
            setBackgroundResource(R.drawable.bg_widget_resize_handle)
            contentDescription = context.getString(R.string.widget_resize)
        }
        var grabY = 0f
        var grabHeight = heightDp
        handle.setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    // Keeps the page of widgets from scrolling under the finger.
                    view.parent.requestDisallowInterceptTouchEvent(true)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    grabY = event.rawY
                    grabHeight = heightDp
                }

                MotionEvent.ACTION_MOVE -> {
                    val wanted = grabHeight + ((event.rawY - grabY) / density).roundToInt()
                    setHeight(wanted.coerceIn(minDp, maxDp))
                }

                // Growing the last widget can push the handle off the screen.
                MotionEvent.ACTION_UP ->
                    view.post { view.requestRectangleOnScreen(Rect(0, 0, view.width, view.height)) }
            }
            true
        }
        overlay.addView(
            handle,
            LayoutParams((72 * density).toInt(), (44 * density).toInt(), Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL),
        )
        addView(overlay, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        resizeOverlay = overlay
    }

    fun finishResize() {
        val overlay = resizeOverlay ?: return
        removeView(overlay)
        resizeOverlay = null
        reportSize()
        val callback = onFinished
        onFinished = null
        callback?.invoke(heightDp)
    }

    private fun setHeight(dp: Int) {
        if (dp == heightDp) return
        heightDp = dp
        layoutParams = layoutParams.apply { height = (dp * density).toInt() }
    }
}

package app.olauncher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.os.Process
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import app.olauncher.R
import app.olauncher.data.AppModel
import app.olauncher.data.HomeFolder
import app.olauncher.data.HomeShortcut
import app.olauncher.helper.DockIconLoader
import app.olauncher.helper.Typefaces
import app.olauncher.helper.getColorFromAttr
import kotlin.math.max

/**
 * An open dock folder, drawn as a manila folder in outline: a tab with the folder's icon and
 * name, and its category's app names on the folder below it. Text only, like the drawer.
 *
 * It lists as many apps as the user asked for and [maxHeightPx] has room for; the rest are
 * summed up in a last "+ 7 more" row, which opens the whole category, as the tab does.
 */
class HomeFolderView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    /** All that is on show; the views are only rebuilt when it changes. */
    private data class Content(
        val shortcut: HomeShortcut,
        val name: String,
        val iconRes: Int,
        val total: Int,
        val apps: List<AppModel>,
        val fit: HomeFolder.Fit,
    )

    private val density = resources.displayMetrics.density
    private val primary = context.getColorFromAttr(R.attr.primaryColor)
    private val faded = (primary and 0x00FFFFFF) or (FADED_ALPHA shl 24)
    private val tab: TextView
    private val rowHeight: Int
    private var content: Content? = null

    init {
        orientation = VERTICAL
        setPadding(0, 0, 0, dp(BODY_PADDING_DP))
        tab = textView(TAB_TEXT_SP).apply {
            typeface = Typefaces.MEDIUM
            maxWidth = dp(TAB_MAX_WIDTH_DP)
            minHeight = dp(MIN_TOUCH_DP)
            compoundDrawablePadding = dp(8)
            // The tab is drawn TAB_HEIGHT_DP tall; the rest of the touch target is the folder's top.
            setPaddingRelative(dp(TEXT_START_DP), 0, dp(TAB_END_DP), dp(MIN_TOUCH_DP - TAB_HEIGHT_DP))
        }
        addView(tab, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        rowHeight = row("X").run {
            val unbounded = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
            measure(unbounded, unbounded)
            measuredHeight
        }
        background = FolderDrawable()
    }

    /** Lists [shortcut]'s [apps] as its [HomeFolder] asks, in at most [maxHeightPx] of height (at least one row). */
    fun show(
        shortcut: HomeShortcut,
        folder: HomeFolder,
        name: String,
        apps: List<AppModel>,
        maxHeightPx: Int,
        onOpenApp: (AppModel) -> Unit,
        onOpenAll: () -> Unit,
        onEdit: () -> Unit,
    ) {
        val slots = (maxHeightPx - tabHeight() - paddingBottom) / rowHeight
        val fit = HomeFolder.fit(apps.size, folder.maxApps, slots)
        val updated = Content(shortcut, name, folder.category.iconRes, apps.size, apps.take(fit.apps), fit)
        if (updated == content) return
        content = updated

        tab.text = name
        tab.contentDescription =
            resources.getQuantityString(R.plurals.group_header_description, apps.size, name, apps.size)
        val glyph = DockIconLoader.folderIcon(context, shortcut)
        glyph?.setBounds(0, 0, dp(TAB_GLYPH_DP), dp(TAB_GLYPH_DP))
        tab.setCompoundDrawablesRelative(glyph, null, null, null)
        val openAll = context.getString(R.string.home_folder_open_all, name)
        fun bind(view: View, action: String, onClick: () -> Unit) {
            view.setOnClickListener { onClick() }
            view.setOnLongClickListener {
                onEdit()
                true
            }
            describe(view, action)
        }
        bind(tab, openAll, onOpenAll)

        removeViews(1, childCount - 1)
        updated.apps.forEach { app ->
            addRow(row(label(app)).apply {
                contentDescription = listOfNotNull(
                    app.appLabel,
                    context.getString(R.string.app_new).takeIf { app.isNew },
                    context.getString(R.string.work_profile).takeIf { app.isWork },
                ).joinToString(", ")
                bind(this, context.getString(R.string.open_app_named, app.appLabel)) { onOpenApp(app) }
            })
        }
        if (apps.isEmpty()) addRow(row(context.getString(R.string.home_folder_empty), secondary = true).apply {
            bind(this, context.getString(R.string.home_folder_edit), onEdit)
        })
        if (fit.showsMore) addRow(row(context.getString(R.string.home_folder_more, fit.more), secondary = true).apply {
            bind(this, openAll, onOpenAll)
        })
    }

    private fun tabHeight(): Int {
        val unbounded = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        tab.measure(unbounded, unbounded)
        return tab.measuredHeight
    }

    private fun addRow(row: TextView) = addView(row, LayoutParams(LayoutParams.MATCH_PARENT, rowHeight))

    /** The name, with the drawer's ✦ on a new app and its profile spelled out for a work app. */
    private fun label(app: AppModel): CharSequence {
        val text = SpannableStringBuilder(app.appLabel)
        if (app.isNew) text.append(" ✦")
        if (app.isWork) {
            val start = text.length
            text.append("  ").append(context.getString(R.string.work_profile))
            text.setSpan(ForegroundColorSpan(faded), start, text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            text.setSpan(RelativeSizeSpan(0.65f), start, text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        return text
    }

    /** Private Space never reaches Home, so any other user is the work profile. */
    private val AppModel.isWork get() = user != Process.myUserHandle()

    private fun row(label: CharSequence, secondary: Boolean = false) =
        textView(if (secondary) MORE_TEXT_SP else ROW_TEXT_SP).apply {
            text = label
            if (secondary) setTextColor(faded)
            minHeight = dp(MIN_TOUCH_DP)
            setPaddingRelative(dp(TEXT_START_DP), dp(ROW_PADDING_DP), dp(TEXT_START_DP), dp(ROW_PADDING_DP))
            setBackgroundResource(R.drawable.bg_folder_row)
        }

    private fun textView(sizeSp: Float) = TextView(context).apply {
        setTextAppearance(R.style.TextDefault)
        textSize = sizeSp
        setTextColor(primary)
        typeface = Typefaces.name(context)
        gravity = Gravity.CENTER_VERTICAL or Gravity.START
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
        isClickable = true
        isFocusable = true
    }

    private fun describe(view: View, click: String) {
        ViewCompat.replaceAccessibilityAction(view, AccessibilityActionCompat.ACTION_CLICK, click, null)
        ViewCompat.replaceAccessibilityAction(
            view, AccessibilityActionCompat.ACTION_LONG_CLICK, context.getString(R.string.home_folder_edit), null,
        )
    }

    /** A pop-up over its icon, not a banner across the screen. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val limit = dp(MAX_WIDTH_DP)
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val spec = if (width > limit) MeasureSpec.makeMeasureSpec(limit, MeasureSpec.EXACTLY) else widthMeasureSpec
        super.onMeasure(spec, heightMeasureSpec)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        (background as? FolderDrawable)?.invalidatePath()
    }

    private fun dp(value: Int): Int = (value * density).toInt()

    /** The folder's silhouette: a faint fill and a hairline, the tab flowing into the body. */
    private inner class FolderDrawable : Drawable() {
        private val path = Path()
        private var stale = true
        private val light = resources.getBoolean(R.bool.light_theme)
        private val shade = Paint(Paint.ANTI_ALIAS_FLAG).apply { 
            color = (context.getColorFromAttr(R.attr.primaryInverseColor) and 0x00FFFFFF) or (SHADE_ALPHA shl 24)
        }
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            // Grey dithers on e-ink, so the light folder is plain paper with a darker outline.
            color = (primary and 0x00FFFFFF) or ((if (light) 0 else FILL_ALPHA) shl 24)
        }
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, density * 0.75f)
            color = (primary and 0x00FFFFFF) or ((if (light) LIGHT_LINE_ALPHA else LINE_ALPHA) shl 24)
        }

        fun invalidatePath() {
            stale = true
            invalidateSelf()
        }

        override fun onBoundsChange(bounds: android.graphics.Rect) = invalidatePath()

        override fun draw(canvas: Canvas) {
            if (bounds.isEmpty) return
            if (stale) rebuild()
            val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
            canvas.save()
            if (rtl) canvas.scale(-1f, 1f, bounds.exactCenterX(), 0f)
            canvas.drawPath(path, shade)
            canvas.drawPath(path, fill)
            canvas.drawPath(path, line)
            canvas.restore()
        }

        private fun rebuild() {
            stale = false
            val inset = line.strokeWidth / 2
            val left = bounds.left + inset
            val top = bounds.top + inset
            val right = bounds.right - inset
            val bottom = bounds.bottom - inset
            val radius = CORNER_DP * density
            val tabRadius = TAB_CORNER_DP * density
            val slope = TAB_SLOPE_DP * density
            // The tab's text is laid out above the body, which starts where the touch padding does.
            val shoulder = top + tab.height - (MIN_TOUCH_DP - TAB_HEIGHT_DP) * density
            val tabEnd = (left + tab.width).coerceAtMost(right - radius - slope)
            path.rewind()
            path.moveTo(left, bottom - radius)
            path.lineTo(left, top + tabRadius)
            path.quadTo(left, top, left + tabRadius, top)
            path.lineTo(tabEnd - slope, top)
            path.cubicTo(tabEnd, top, tabEnd, shoulder, tabEnd + slope, shoulder)
            path.lineTo(right - radius, shoulder)
            path.quadTo(right, shoulder, right, shoulder + radius)
            path.lineTo(right, bottom - radius)
            path.quadTo(right, bottom, right - radius, bottom)
            path.lineTo(left + radius, bottom)
            path.quadTo(left, bottom, left, bottom - radius)
            path.close()
        }

        override fun setAlpha(alpha: Int) = Unit
        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }

    private companion object {
        const val MIN_TOUCH_DP = 48
        const val MAX_WIDTH_DP = 320
        const val TEXT_START_DP = 22
        const val ROW_TEXT_SP = 20f
        const val ROW_PADDING_DP = 8
        const val MORE_TEXT_SP = 15f
        const val BODY_PADDING_DP = 10

        const val TAB_HEIGHT_DP = 40
        const val TAB_TEXT_SP = 14f
        const val TAB_GLYPH_DP = 18
        const val TAB_END_DP = 16
        const val TAB_MAX_WIDTH_DP = 240
        const val TAB_CORNER_DP = 18
        const val TAB_SLOPE_DP = 16
        const val CORNER_DP = 24

        const val FADED_ALPHA = 0xA6
        const val FILL_ALPHA = 0x14
        const val LINE_ALPHA = 0x33
        const val LIGHT_LINE_ALPHA = 0xB3
        /** Nearly opaque: the folder lies over widgets and any wallpaper. */
        const val SHADE_ALPHA = 0xF2
    }
}

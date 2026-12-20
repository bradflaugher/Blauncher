package app.olauncher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import app.olauncher.R
import app.olauncher.data.DockIconSource
import app.olauncher.data.DockIconStyle
import app.olauncher.data.GlyphGroup
import app.olauncher.data.HomeShortcut
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.helper.DockIconLoader
import app.olauncher.helper.getColorFromAttr
import app.olauncher.helper.isDarkThemeOn

/**
 * Searchable picker showing Blauncher's 118 categorized monochrome vector glyphs, plus
 * "App icon (monochrome)" and "App icon (original)" choices whenever the shortcut points to an
 * installed Android app.
 */
object IconPickerDialog {

    fun show(
        context: Context,
        current: HomeShortcut,
        style: DockIconStyle,
        onSelected: (ShortcutGlyph, DockIconSource) -> Unit,
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_icon_picker, null)
        val searchInput = view.findViewById<EditText>(R.id.iconSearchInput)
        val appChoices = view.findViewById<LinearLayout>(R.id.appIconChoices)
        val sections = view.findViewById<LinearLayout>(R.id.iconSections)

        val density = context.resources.displayMetrics.density
        val primaryColor = context.getColorFromAttr(R.attr.primaryColor)
        val isDark = context.isDarkThemeOn()

        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.dock_choose_icon)
            .setView(view)
            .setNegativeButton(R.string.close, null)
            .create()

        // Offer native app-icon choices when editing a bound Android app.
        if (current.kind == ShortcutKind.APP && current.packageName.isNotBlank()) {
            appChoices.isVisible = true
            val monoChip = buildAppIconChoice(
                context = context,
                shortcut = current.copy(iconSource = DockIconSource.APP_ICON_MONO),
                style = style,
                label = context.getString(R.string.dock_icon_app_mono),
                selected = current.iconSource == DockIconSource.APP_ICON_MONO,
            ) {
                onSelected(current.glyph, DockIconSource.APP_ICON_MONO)
                dialog.dismiss()
            }
            val colorChip = buildAppIconChoice(
                context = context,
                shortcut = current.copy(iconSource = DockIconSource.APP_ICON_COLOR),
                style = style,
                label = context.getString(R.string.dock_icon_app_color),
                selected = current.iconSource == DockIconSource.APP_ICON_COLOR,
            ) {
                onSelected(current.glyph, DockIconSource.APP_ICON_COLOR)
                dialog.dismiss()
            }
            appChoices.addView(monoChip)
            appChoices.addView(colorChip)
        }

        fun renderGlyphs(query: String) {
            sections.removeAllViews()
            val matches = ShortcutGlyph.entries.filter { it.matchesQuery(query) }
            if (matches.isEmpty()) {
                sections.addView(TextView(context).apply {
                    text = context.getString(R.string.dock_icon_no_matches)
                    alpha = 0.65f
                    gravity = Gravity.CENTER
                    setPadding(0, (24 * density).toInt(), 0, (24 * density).toInt())
                })
                return
            }

            val cellSize = (54 * density).toInt()
            val inset = (13 * density).toInt()
            val headerTop = (12 * density).toInt()
            val headerBottom = (4 * density).toInt()

            GlyphGroup.entries.forEach { group ->
                val groupItems = matches.filter { it.group == group }
                if (groupItems.isEmpty()) return@forEach

                sections.addView(TextView(context).apply {
                    text = group.label
                    setTextColor(group.accentCategory.colorFor(isDark))
                    textSize = 13f
                    setPadding((4 * density).toInt(), headerTop, (4 * density).toInt(), headerBottom)
                })

                val cols = 5
                groupItems.chunked(cols).forEach { rowItems ->
                    val row = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        layoutParams = LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                        )
                    }
                    rowItems.forEach { glyph ->
                        val glyphTint = when (style) {
                            DockIconStyle.MONOCHROME -> primaryColor
                            DockIconStyle.SOFT_TINT -> glyph.accentColor(isDark)
                        }
                        val selected = current.iconSource == DockIconSource.GLYPH && current.glyph == glyph
                        val cell = android.widget.FrameLayout(context).apply {
                            layoutParams = LinearLayout.LayoutParams(0, cellSize, 1f)
                        }
                        val iconSide = (48 * density).toInt()
                        cell.addView(ImageView(context).apply {
                            layoutParams = android.widget.FrameLayout.LayoutParams(iconSide, iconSide, Gravity.CENTER)
                            setPadding(inset, inset, inset, inset)
                            scaleType = ImageView.ScaleType.FIT_CENTER
                            setImageResource(glyph.icon)
                            imageTintList = ColorStateList.valueOf(glyphTint)
                            contentDescription = glyph.label
                            isSelected = selected
                            if (selected) setBackgroundResource(R.drawable.bg_quick_action)
                            else setBackgroundResource(android.R.drawable.list_selector_background)
                            setOnClickListener {
                                onSelected(glyph, DockIconSource.GLYPH)
                                dialog.dismiss()
                            }
                        })
                        row.addView(cell)
                    }
                    repeat(cols - rowItems.size) {
                        row.addView(View(context).apply {
                            layoutParams = LinearLayout.LayoutParams(0, cellSize, 1f)
                        })
                    }
                    sections.addView(row)
                }
            }
        }

        renderGlyphs("")
        searchInput.doAfterTextChanged { renderGlyphs(it?.toString().orEmpty()) }
        dialog.show()
    }

    private fun buildAppIconChoice(
        context: Context,
        shortcut: HomeShortcut,
        style: DockIconStyle,
        label: String,
        selected: Boolean,
        onClick: () -> Unit,
    ): View {
        val density = context.resources.displayMetrics.density
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = (6 * density).toInt()
            }
            val pad = (8 * density).toInt()
            setPadding(pad, pad, pad, pad)
            if (selected) setBackgroundResource(R.drawable.bg_coach_card)
            else setBackgroundResource(android.R.drawable.list_selector_background)
            isClickable = true
            isFocusable = true
            setOnClickListener { onClick() }

            addView(ImageView(context).apply {
                val sz = (40 * density).toInt()
                layoutParams = LinearLayout.LayoutParams(sz, sz)
                setBackgroundResource(R.drawable.bg_quick_action)
                scaleType = ImageView.ScaleType.FIT_CENTER
                DockIconLoader.bind(
                    imageView = this,
                    shortcut = shortcut,
                    style = style,
                    glyphPaddingPx = (10 * density).toInt(),
                    appIconPaddingPx = (7 * density).toInt(),
                )
            })
            addView(TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (10 * density).toInt()
                }
                text = label
                textSize = 13f
                maxLines = 2
            })
        }
    }
}

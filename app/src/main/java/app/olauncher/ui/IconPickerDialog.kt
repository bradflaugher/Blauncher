package app.olauncher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.R
import app.olauncher.data.DockIconSource
import app.olauncher.data.GlyphGroup
import app.olauncher.data.HomeShortcut
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.helper.CustomSvgIcons
import app.olauncher.helper.DockIconLoader
import app.olauncher.helper.getColorFromAttr

/**
 * Fast, searchable RecyclerView picker showing user-imported Custom SVGs plus 340+ open-source
 * monochrome icons across categories, as well as "App icon (monochrome)" and "App icon (original)"
 * choices whenever the shortcut points to an installed Android app.
 */
object IconPickerDialog {

    private sealed class Item {
        data class Header(val title: String, val count: Int) : Item()
        data class Custom(val icon: CustomSvgIcons.CustomIcon) : Item()
        data class Glyph(val glyph: ShortcutGlyph) : Item()
    }

    private const val VIEW_HEADER = 0
    private const val VIEW_ICON = 1
    private const val GRID_COLUMNS = 5

    /** Monochrome built-in glyph picker (used for custom categories). */
    fun showGlyphPicker(
        context: Context,
        selected: ShortcutGlyph,
        onSelected: (ShortcutGlyph) -> Unit,
    ) {
        show(
            context = context,
            current = HomeShortcut(
                kind = ShortcutKind.APP_DRAWER,
                label = "",
                glyph = selected,
                iconSource = DockIconSource.GLYPH,
            ),
            onImportSvg = null,
            includeCustomSvgs = false,
            onSelected = { glyph, _, _ -> onSelected(glyph) },
        )
    }

    fun show(
        context: Context,
        current: HomeShortcut,
        onImportSvg: (((CustomSvgIcons.CustomIcon) -> Unit) -> Unit)? = null,
        includeCustomSvgs: Boolean = true,
        onSelected: (ShortcutGlyph, DockIconSource, String) -> Unit,
    ) {
        val view = LayoutInflater.from(context).inflate(R.layout.dialog_icon_picker, null)
        val searchInput = view.findViewById<EditText>(R.id.iconSearchInput)
        val appChoices = view.findViewById<LinearLayout>(R.id.appIconChoices)
        val importSvgButton = view.findViewById<TextView>(R.id.importSvgButton)
        val categoryChips = view.findViewById<LinearLayout>(R.id.iconCategoryChips)
        val categoryScroll = view.findViewById<View>(R.id.iconCategoryScroll)
        val recycler = view.findViewById<RecyclerView>(R.id.iconRecycler)
        val emptyState = view.findViewById<TextView>(R.id.iconEmptyState)

        val density = context.resources.displayMetrics.density
        val primaryColor = context.getColorFromAttr(R.attr.primaryColor)
        val mutedColor = context.getColorFromAttr(R.attr.primaryColorTrans80)
        val inverseColor = context.getColorFromAttr(R.attr.primaryInverseColor)

        val dialog = AlertDialog.Builder(context)
            .setTitle(R.string.dock_choose_icon)
            .setView(view)
            .setNegativeButton(R.string.close, null)
            .create()

        if (onImportSvg != null) {
            importSvgButton.isVisible = true
            importSvgButton.setOnClickListener {
                dialog.dismiss()
                onImportSvg { imported ->
                    onSelected(current.glyph, DockIconSource.CUSTOM_SVG, imported.id)
                }
            }
        }

        // Offer native app-icon choices when editing a bound Android app.
        if (current.kind == ShortcutKind.APP && current.packageName.isNotBlank()) {
            appChoices.isVisible = true
            appChoices.addView(buildAppIconChoice(
                context = context,
                shortcut = current.copy(iconSource = DockIconSource.APP_ICON_MONO),
                label = context.getString(R.string.dock_icon_app_mono),
                selected = current.iconSource == DockIconSource.APP_ICON_MONO,
            ) {
                onSelected(current.glyph, DockIconSource.APP_ICON_MONO, "")
                dialog.dismiss()
            })
            appChoices.addView(buildAppIconChoice(
                context = context,
                shortcut = current.copy(iconSource = DockIconSource.APP_ICON_COLOR),
                label = context.getString(R.string.dock_icon_app_color),
                selected = current.iconSource == DockIconSource.APP_ICON_COLOR,
            ) {
                onSelected(current.glyph, DockIconSource.APP_ICON_COLOR, "")
                dialog.dismiss()
            })
        }

        // A folder can go back to the glyph its category has in the drawer.
        current.folder?.let { folder ->
            appChoices.isVisible = true
            appChoices.addView(buildAppIconChoice(
                context = context,
                shortcut = current.copy(iconSource = DockIconSource.CATEGORY),
                label = context.getString(R.string.dock_icon_category, Prefs(context).categoryName(folder.category)),
                selected = current.iconSource == DockIconSource.CATEGORY,
            ) {
                onSelected(current.glyph, DockIconSource.CATEGORY, "")
                dialog.dismiss()
            })
        }

        val items = mutableListOf<Item>()
        val cellSize = (54 * density).toInt()
        val iconSide = (48 * density).toInt()
        val inset = (12 * density).toInt()
        val headerTop = (12 * density).toInt()
        val headerBottom = (4 * density).toInt()

        lateinit var rebuildList: (String) -> Unit

        val adapter = object : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            override fun getItemCount(): Int = items.size
            override fun getItemViewType(position: Int): Int = when (items[position]) {
                is Item.Header -> VIEW_HEADER
                is Item.Custom, is Item.Glyph -> VIEW_ICON
            }

            override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
                return if (viewType == VIEW_HEADER) {
                    val tv = TextView(context).apply {
                        layoutParams = RecyclerView.LayoutParams(
                            RecyclerView.LayoutParams.MATCH_PARENT,
                            RecyclerView.LayoutParams.WRAP_CONTENT,
                        )
                        textSize = 13f
                        setPadding((4 * density).toInt(), headerTop, (4 * density).toInt(), headerBottom)
                    }
                    object : RecyclerView.ViewHolder(tv) {}
                } else {
                    val cell = FrameLayout(context).apply {
                        layoutParams = RecyclerView.LayoutParams(
                            RecyclerView.LayoutParams.MATCH_PARENT,
                            cellSize,
                        )
                    }
                    val iv = ImageView(context).apply {
                        layoutParams = FrameLayout.LayoutParams(iconSide, iconSide, Gravity.CENTER)
                        setPadding(inset, inset, inset, inset)
                        scaleType = ImageView.ScaleType.FIT_CENTER
                    }
                    cell.addView(iv)
                    object : RecyclerView.ViewHolder(cell) {}
                }
            }

            override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
                when (val item = items[position]) {
                    is Item.Header -> {
                        val tv = holder.itemView as TextView
                        tv.text = "${item.title} · ${item.count}"
                        tv.setTextColor(mutedColor)
                    }

                    is Item.Custom -> {
                        val iv = (holder.itemView as FrameLayout).getChildAt(0) as ImageView
                        val selected = current.iconSource == DockIconSource.CUSTOM_SVG && current.customIconId == item.icon.id
                        val drawable = CustomSvgIcons.loadDrawable(context, item.icon.id, primaryColor)
                        iv.imageTintList = null
                        iv.colorFilter = null
                        iv.setImageDrawable(drawable)
                        iv.contentDescription = item.icon.label
                        iv.isSelected = selected
                        if (selected) iv.setBackgroundResource(R.drawable.bg_quick_action)
                        else iv.setBackgroundResource(android.R.drawable.list_selector_background)
                        iv.setOnClickListener {
                            onSelected(current.glyph, DockIconSource.CUSTOM_SVG, item.icon.id)
                            dialog.dismiss()
                        }
                        iv.setOnLongClickListener {
                            AlertDialog.Builder(context)
                                .setTitle(R.string.dock_custom_svg_delete_title)
                                .setMessage(context.getString(R.string.dock_custom_svg_delete_msg, item.icon.label))
                                .setPositiveButton(R.string.remove) { _, _ ->
                                    CustomSvgIcons.delete(context, item.icon.id)
                                    rebuildList(searchInput.text?.toString().orEmpty())
                                }
                                .setNegativeButton(R.string.close, null)
                                .show()
                            true
                        }
                    }

                    is Item.Glyph -> {
                        val iv = (holder.itemView as FrameLayout).getChildAt(0) as ImageView
                        val selected = current.iconSource == DockIconSource.GLYPH && current.glyph == item.glyph
                        iv.colorFilter = null
                        iv.setImageResource(item.glyph.icon)
                        iv.imageTintList = ColorStateList.valueOf(primaryColor)
                        iv.contentDescription = item.glyph.label
                        iv.isSelected = selected
                        if (selected) iv.setBackgroundResource(R.drawable.bg_quick_action)
                        else iv.setBackgroundResource(android.R.drawable.list_selector_background)
                        iv.setOnClickListener {
                            onSelected(item.glyph, DockIconSource.GLYPH, "")
                            dialog.dismiss()
                        }
                        iv.setOnLongClickListener(null)
                    }
                }
            }
        }

        val layoutManager = GridLayoutManager(context, GRID_COLUMNS).apply {
            spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int): Int =
                    if (position in items.indices && items[position] is Item.Header) GRID_COLUMNS else 1
            }
        }
        recycler.layoutManager = layoutManager
        recycler.adapter = adapter

        var selectedGroup: GlyphGroup? = null

        fun updateChips() {
            for (i in 0 until categoryChips.childCount) {
                val chip = categoryChips.getChildAt(i) as TextView
                val chipGroup = chip.tag as? GlyphGroup
                val active = chipGroup == selectedGroup
                chip.setBackgroundResource(if (active) R.drawable.bg_settings_chip_active else R.drawable.bg_settings_chip)
                chip.setTextColor(if (active) inverseColor else primaryColor)
            }
        }

        rebuildList = { query ->
            val trimmed = query.trim()
            val q = trimmed.lowercase()
            categoryScroll.isVisible = trimmed.isEmpty()
            items.clear()

            // Show user-imported Custom SVG icons first whenever All is selected or searching.
            if (includeCustomSvgs && (trimmed.isNotEmpty() || selectedGroup == null)) {
                val customMatches = CustomSvgIcons.list(context).filter {
                    q.isEmpty() || it.label.lowercase().contains(q) || "custom svg".contains(q)
                }
                if (customMatches.isNotEmpty()) {
                    items.add(
                        Item.Header(
                            title = context.getString(R.string.dock_custom_svg_group),
                            count = customMatches.size,
                        )
                    )
                    customMatches.forEach { items.add(Item.Custom(it)) }
                }
            }

            val matches = ShortcutGlyph.entries.filter { glyph ->
                (trimmed.isNotEmpty() || selectedGroup == null || glyph.group == selectedGroup) &&
                    glyph.matchesQuery(trimmed)
            }
            GlyphGroup.entries.forEach { group ->
                val groupItems = matches.filter { it.group == group }
                if (groupItems.isNotEmpty()) {
                    items.add(Item.Header(group.label, groupItems.size))
                    groupItems.forEach { items.add(Item.Glyph(it)) }
                }
            }
            adapter.notifyDataSetChanged()
            val empty = items.isEmpty()
            recycler.isVisible = !empty
            emptyState.isVisible = empty
            if (!empty) layoutManager.scrollToPositionWithOffset(0, 0)
        }

        val chipOptions: List<Pair<String, GlyphGroup?>> =
            listOf(context.getString(R.string.all) to null) + GlyphGroup.entries.map { it.label to it }
        chipOptions.forEach { (title, group) ->
            val chip = TextView(context).apply {
                text = title
                tag = group
                textSize = 13f
                gravity = Gravity.CENTER
                minHeight = (36 * density).toInt()
                setPadding((14 * density).toInt(), (6 * density).toInt(), (14 * density).toInt(), (6 * density).toInt())
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { marginEnd = (8 * density).toInt() }
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    selectedGroup = group
                    updateChips()
                    rebuildList(searchInput.text?.toString().orEmpty())
                }
            }
            categoryChips.addView(chip)
        }

        updateChips()
        rebuildList("")
        searchInput.doAfterTextChanged { rebuildList(it?.toString().orEmpty()) }
        dialog.show()
    }

    private fun buildAppIconChoice(
        context: Context,
        shortcut: HomeShortcut,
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

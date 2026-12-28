package app.olauncher.ui

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.text.Editable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.CustomCategory
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.databinding.DialogAppVisibilityBinding
import app.olauncher.databinding.ItemVisibilityAppBinding
import app.olauncher.helper.getColorFromAttr
import app.olauncher.helper.showToast

/**
 * Dialogs for creating, editing, bulk-assigning apps to, and deleting user-created custom
 * categories. Works from Settings, the app drawer's category menu, and inline inside the app
 * Group sheet, Web/SSH link editor, and Home dock folder chooser.
 */
object CustomCategoryEditor {

    /**
     * Manages all custom categories from Settings: opens the create dialog directly when none
     * exist yet, or lists existing custom categories with tap-to-edit and a New category button.
     */
    fun showManager(
        context: Context,
        prefs: Prefs,
        apps: () -> List<AppModel>,
        onChanged: () -> Unit,
    ) {
        val current = prefs.customCategories
        if (current.isEmpty()) {
            showEditor(
                context = context,
                prefs = prefs,
                existing = null,
                apps = apps,
                onSaved = { onChanged() },
            )
            return
        }
        val builder = AlertDialog.Builder(context)
        val loadedApps = apps()
        val adapter = object : ArrayAdapter<CustomCategory>(
            builder.context,
            android.R.layout.simple_list_item_1,
            current,
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val category = current[position]
                val appCategory = category.toAppCategory()
                val count = loadedApps
                    .asSequence()
                    .filter { it.category == appCategory && it.identityKey.isNotEmpty() }
                    .map { it.identityKey }
                    .distinct()
                    .count()
                val view = super.getView(position, convertView, parent) as TextView
                view.text = context.getString(R.string.home_folder_category_count, category.name, count)
                view.compoundDrawablePadding = (16 * view.resources.displayMetrics.density).toInt()
                view.setCompoundDrawablesRelativeWithIntrinsicBounds(category.glyph.icon, 0, 0, 0)
                TextViewCompat.setCompoundDrawableTintList(view, view.textColors)
                view.contentDescription = view.resources.getQuantityString(
                    R.plurals.group_header_description, count, category.name, count,
                )
                return view
            }
        }
        builder
            .setTitle(R.string.custom_categories)
            .setAdapter(adapter) { _, which ->
                showEditor(
                    context = context,
                    prefs = prefs,
                    existing = current[which],
                    apps = apps,
                    onSaved = { onChanged() },
                    onDeleted = onChanged,
                )
            }
            .setPositiveButton(R.string.new_category) { _, _ ->
                showEditor(
                    context = context,
                    prefs = prefs,
                    existing = null,
                    apps = apps,
                    onSaved = { onChanged() },
                )
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    /**
     * Creates a new custom category or edits an [existing] one. When [apps] is provided, also
     * offers a bulk app chooser row so the user can assign multiple apps/links in one pass.
     */
    fun showEditor(
        context: Context,
        prefs: Prefs,
        existing: CustomCategory? = null,
        apps: (() -> List<AppModel>)? = null,
        onSaved: (CustomCategory) -> Unit,
        onDeleted: (() -> Unit)? = null,
    ) {
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(builder.context)
        val view = inflater.inflate(R.layout.dialog_custom_category, null)

        val nameInput = view.findViewById<EditText>(R.id.customCategoryName)
        val iconRow = view.findViewById<View>(R.id.customCategoryIconRow)
        val iconPreview = view.findViewById<ImageView>(R.id.customCategoryIconPreview)
        val iconSummary = view.findViewById<TextView>(R.id.customCategoryIconSummary)
        val appsRow = view.findViewById<View>(R.id.customCategoryAppsRow)
        val appsSummary = view.findViewById<TextView>(R.id.customCategoryAppsSummary)

        val primaryColor = builder.context.getColorFromAttr(R.attr.primaryColor)
        var chosenGlyph = existing?.glyph ?: ShortcutGlyph.FOLDER

        val selectableItems = apps?.let { buildSelectableItems(prefs, it()) }
        val initialMembers = if (existing != null && selectableItems != null) {
            selectableItems.filterTo(mutableSetOf()) { it.inCategory(existing.id) }.mapTo(mutableSetOf()) { it.key }
        } else {
            mutableSetOf()
        }
        val selectedMembers = initialMembers.toMutableSet()

        if (existing != null) {
            nameInput.setText(existing.name)
            nameInput.setSelection(existing.name.length)
        }

        fun refreshIcon() {
            iconPreview.setImageResource(chosenGlyph.icon)
            iconPreview.imageTintList = ColorStateList.valueOf(primaryColor)
            iconSummary.text = chosenGlyph.label
        }

        fun refreshAppsSummary() {
            val items = selectableItems ?: return
            val picked = items.filter { it.key in selectedMembers }
            appsSummary.text = if (picked.isEmpty()) {
                context.getString(R.string.category_apps_empty)
            } else {
                val countLabel = context.resources.getQuantityString(
                    R.plurals.category_apps_count, picked.size, picked.size,
                )
                val preview = picked.take(4).joinToString(", ") { it.label }
                val suffix = if (picked.size > 4) "…" else ""
                "$countLabel · $preview$suffix"
            }
        }

        refreshIcon()
        iconRow.setOnClickListener {
            IconPickerDialog.showGlyphPicker(context, chosenGlyph) { glyph ->
                chosenGlyph = glyph
                refreshIcon()
            }
        }

        if (selectableItems != null) {
            appsRow.isVisible = true
            refreshAppsSummary()
            appsRow.setOnClickListener {
                chooseApps(context, selectableItems, selectedMembers) {
                    refreshAppsSummary()
                }
            }
        }

        builder
            .setTitle(if (existing == null) R.string.new_category else R.string.edit_category)
            .setView(view)
            // Replaced below so validation errors keep the dialog open.
            .setPositiveButton(R.string.save_groups, null)
            .setNegativeButton(R.string.close, null)
        if (existing != null && onDeleted != null) {
            builder.setNeutralButton(R.string.delete_category, null)
        }

        val dialog = builder.show()

        fun save() {
            val cleanedName = CustomCategory.normalizeName(nameInput.text.toString())
            if (cleanedName.isEmpty()) {
                nameInput.error = context.getString(R.string.category_name_required)
                nameInput.requestFocus()
                return
            }
            val duplicate = prefs.allCategories().any { cat ->
                cat.name != existing?.id && prefs.categoryName(cat).equals(cleanedName, ignoreCase = true)
            }
            if (duplicate) {
                nameInput.error = context.getString(R.string.category_name_duplicate)
                nameInput.requestFocus()
                return
            }
            val saved = existing?.copy(name = cleanedName, glyph = chosenGlyph)
                ?: CustomCategory(name = cleanedName, glyph = chosenGlyph)
            prefs.saveCustomCategory(saved)
            if (selectableItems != null && selectedMembers != initialMembers) {
                applyMembership(prefs, saved.toAppCategory(), selectableItems, initialMembers, selectedMembers)
            }
            if (existing == null) {
                context.showToast(context.getString(R.string.category_created, saved.name))
            }
            dialog.dismiss()
            onSaved(saved)
        }

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { save() }
        if (existing != null && onDeleted != null) {
            dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
                confirmDelete(context, prefs, existing) {
                    dialog.dismiss()
                    onDeleted()
                }
            }
        }
        nameInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            save()
            true
        }
        nameInput.requestFocus()
    }

    /** Confirms and deletes [category], cleaning up all references in [prefs]. */
    fun confirmDelete(
        context: Context,
        prefs: Prefs,
        category: CustomCategory,
        onDeleted: () -> Unit,
    ) {
        AlertDialog.Builder(context)
            .setTitle(R.string.delete_category)
            .setMessage(context.getString(R.string.delete_category_confirm, category.name))
            .setPositiveButton(R.string.delete_category) { _, _ ->
                prefs.deleteCustomCategory(category.id)
                context.showToast(context.getString(R.string.category_deleted, category.name))
                onDeleted()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private data class SelectableItem(
        val key: String,
        val label: String,
        val appPackage: String?,
        val linkId: String?,
        val categories: List<AppCategory>,
        val subtitle: String,
    ) {
        fun inCategory(categoryId: String): Boolean = categories.any { it.name == categoryId }
    }

    private fun buildSelectableItems(prefs: Prefs, apps: List<AppModel>): List<SelectableItem> {
        val byKey = LinkedHashMap<String, MutableList<AppModel>>()
        apps.forEach { app ->
            val key = when (app) {
                is AppModel.App -> if (app.appPackage.isNotBlank()) "app:${app.appPackage}" else ""
                is AppModel.PinnedShortcut -> if (app.appPackage.isNotBlank()) "app:${app.appPackage}" else ""
                is AppModel.Link -> "link:${app.linkId}"
                else -> ""
            }
            if (key.isNotEmpty()) byKey.getOrPut(key) { mutableListOf() }.add(app)
        }
        return byKey.entries.map { (key, rows) ->
            val first = rows.first()
            val categories = rows.mapNotNull { it.category }.distinct()
            SelectableItem(
                key = key,
                label = first.appLabel,
                appPackage = if (first is AppModel.Link) null else first.appPackage,
                linkId = (first as? AppModel.Link)?.linkId,
                categories = categories,
                subtitle = categories.joinToString(", ") { prefs.categoryName(it) },
            )
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
    }

    private fun applyMembership(
        prefs: Prefs,
        category: AppCategory,
        items: List<SelectableItem>,
        initialMembers: Set<String>,
        selectedMembers: Set<String>,
    ) {
        val added = selectedMembers - initialMembers
        val removed = initialMembers - selectedMembers
        val byKey = items.associateBy { it.key }

        added.forEach { key ->
            val item = byKey[key] ?: return@forEach
            item.appPackage?.let { pkg ->
                val manual = prefs.getAppCategoryOverrides(pkg)
                // An auto-categorized app moves cleanly into the custom category; one that
                // already has manual choices keeps them alongside the new category.
                val updated = if (manual == null) listOf(category) else (manual + category).distinct()
                prefs.setAppCategoryOverrides(pkg, updated)
            }
            item.linkId?.let { id ->
                prefs.webLink(id)?.let { link ->
                    val updated = (link.categories + category).distinct()
                    prefs.saveWebLink(link.copy(categories = updated))
                }
            }
        }

        removed.forEach { key ->
            val item = byKey[key] ?: return@forEach
            item.appPackage?.let { pkg ->
                val manual = prefs.getAppCategoryOverrides(pkg) ?: return@let
                val remaining = manual.filterNot { it.name == category.name }
                if (remaining.isEmpty()) prefs.clearAppCategoryOverride(pkg)
                else prefs.setAppCategoryOverrides(pkg, remaining)
            }
            item.linkId?.let { id ->
                prefs.webLink(id)?.let { link ->
                    val remaining = link.categories.filterNot { it.name == category.name }
                    prefs.saveWebLink(link.copy(categories = remaining))
                }
            }
        }
    }

    private fun chooseApps(
        context: Context,
        items: List<SelectableItem>,
        selected: MutableSet<String>,
        onDone: () -> Unit,
    ) {
        val working = selected.toMutableSet()
        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(builder.context)
        val sheet = DialogAppVisibilityBinding.inflate(inflater)
        sheet.visibilitySummary.setText(R.string.category_apps_picker_summary)

        var filterText = ""
        var showSelectedOnly = false

        lateinit var listAdapter: PickerAdapter
        fun updateList() {
            val query = filterText.trim()
            val visible = items.filter { item ->
                if (showSelectedOnly && item.key !in working) return@filter false
                if (query.isEmpty()) return@filter true
                item.label.contains(query, ignoreCase = true) ||
                    item.subtitle.contains(query, ignoreCase = true)
            }
            listAdapter.submit(visible)

            sheet.visibilityEmpty.isVisible = visible.isEmpty()
            sheet.visibilityList.isVisible = visible.isNotEmpty()
            if (visible.isEmpty()) {
                sheet.visibilityEmpty.setText(
                    if (showSelectedOnly && query.isEmpty()) R.string.category_no_selected_apps
                    else R.string.no_matching_apps,
                )
            }

            sheet.filterAll.text = builder.context.getString(R.string.visibility_filter_all, items.size)
            sheet.filterHidden.text = builder.context.getString(R.string.category_filter_selected, working.size)
            sheet.filterAll.setTypeface(null, if (!showSelectedOnly) Typeface.BOLD else Typeface.NORMAL)
            sheet.filterHidden.setTypeface(null, if (showSelectedOnly) Typeface.BOLD else Typeface.NORMAL)
            sheet.filterAll.alpha = if (!showSelectedOnly) 1f else 0.6f
            sheet.filterHidden.alpha = if (showSelectedOnly) 1f else 0.6f
            ViewCompat.setStateDescription(
                sheet.filterAll,
                builder.context.getString(if (!showSelectedOnly) R.string.selected else R.string.not_selected),
            )
            ViewCompat.setStateDescription(
                sheet.filterHidden,
                builder.context.getString(if (showSelectedOnly) R.string.selected else R.string.not_selected),
            )
            sheet.showAllButton.isVisible = false
        }

        listAdapter = PickerAdapter(
            isSelected = { it in working },
            onToggle = { key, isChecked ->
                if (isChecked) working.add(key) else working.remove(key)
                updateList()
            },
        )
        sheet.visibilityList.layoutManager = LinearLayoutManager(builder.context)
        sheet.visibilityList.adapter = listAdapter
        sheet.visibilityList.itemAnimator = null

        sheet.filterAll.setOnClickListener {
            if (showSelectedOnly) {
                showSelectedOnly = false
                updateList()
            }
        }
        sheet.filterHidden.setOnClickListener {
            if (!showSelectedOnly) {
                showSelectedOnly = true
                updateList()
            }
        }
        sheet.visibilityFilter.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                filterText = s?.toString().orEmpty()
                updateList()
            }
        })

        updateList()

        builder
            .setTitle(R.string.category_apps_label)
            .setView(sheet.root)
            .setPositiveButton(R.string.done) { _, _ ->
                selected.clear()
                selected.addAll(working)
                onDone()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private class PickerAdapter(
        private val isSelected: (String) -> Boolean,
        private val onToggle: (String, Boolean) -> Unit,
    ) : RecyclerView.Adapter<PickerAdapter.ViewHolder>() {

        private var items: List<SelectableItem> = emptyList()

        fun submit(newItems: List<SelectableItem>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(ItemVisibilityAppBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position], isSelected, onToggle)
        }

        class ViewHolder(private val binding: ItemVisibilityAppBinding) :
            RecyclerView.ViewHolder(binding.root) {

            fun bind(
                item: SelectableItem,
                isSelected: (String) -> Boolean,
                onToggle: (String, Boolean) -> Unit,
            ) = with(binding.root) {
                setOnCheckedChangeListener(null)
                isChecked = isSelected(item.key)

                val title = SpannableStringBuilder(item.label)
                if (item.subtitle.isNotEmpty()) {
                    val start = title.length
                    title.append("  ·  ").append(item.subtitle)
                    val faded = textColors.defaultColor.let { (it and 0x00FFFFFF) or (153 shl 24) }
                    title.setSpan(ForegroundColorSpan(faded), start, title.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    title.setSpan(RelativeSizeSpan(0.82f), start, title.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                text = title

                val category = item.categories.firstOrNull()
                if (category != null) {
                    setCompoundDrawablesRelativeWithIntrinsicBounds(category.iconRes, 0, 0, 0)
                    TextViewCompat.setCompoundDrawableTintList(this, textColors)
                } else {
                    setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0)
                    TextViewCompat.setCompoundDrawableTintList(this, null)
                }

                setOnCheckedChangeListener { _, checked ->
                    onToggle(item.key, checked)
                }
            }
        }
    }
}

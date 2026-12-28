package app.olauncher.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.appcompat.app.AlertDialog
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.HomeShortcut
import app.olauncher.data.Prefs
import app.olauncher.helper.showToast

/** A category's long-press menu in the drawer: in or out of the Home dock, on top of the drawer, its name or edit/delete. */
object CategoryActions {

    /** [canPinToHome] is false for Private Space's categories, whose apps never show on Home. */
    fun show(
        context: Context,
        prefs: Prefs,
        category: AppCategory,
        canPinToHome: Boolean = true,
        apps: () -> List<AppModel> = { emptyList() },
        onChanged: () -> Unit,
    ) {
        val name = prefs.categoryName(category)
        val custom = if (category.isCustom) prefs.customCategory(category.name) else null
        val actions = buildList<Pair<Int, () -> Unit>> {
            val dock = prefs.homeShortcuts
            if (dock.any { it.folder?.category == category }) {
                add(R.string.home_folder_remove to {
                    prefs.homeShortcuts = dock.filterNot { it.folder?.category == category }
                    onChanged()
                })
            } else if (canPinToHome) {
                add(R.string.home_folder_pin to {
                    if (dock.size >= HomeShortcut.MAX_COUNT) {
                        context.showToast(context.getString(R.string.home_folder_dock_full, HomeShortcut.MAX_COUNT))
                    } else {
                        prefs.homeShortcuts = dock + HomeShortcut.folder(category)
                        context.showToast(context.getString(R.string.home_folder_pinned, name))
                        onChanged()
                    }
                })
            }
            val pinned = prefs.pinnedCategories
            val onTop = category in pinned
            add((if (onTop) R.string.category_unpin_top else R.string.category_pin_top) to {
                prefs.pinnedCategories = if (onTop) pinned - category else pinned + category
                onChanged()
            })
            if (custom != null) {
                add(R.string.edit_category to {
                    CustomCategoryEditor.showEditor(
                        context = context,
                        prefs = prefs,
                        existing = custom,
                        apps = apps,
                        onSaved = { onChanged() },
                        onDeleted = onChanged,
                    )
                })
                add(R.string.delete_category to {
                    CustomCategoryEditor.confirmDelete(context, prefs, custom, onChanged)
                })
            } else {
                add(R.string.rename to { rename(context, prefs, category, onChanged) })
            }
        }
        AlertDialog.Builder(context)
            .setTitle(name)
            .setItems(actions.map { context.getString(it.first) }.toTypedArray()) { _, which ->
                actions[which].second()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun rename(context: Context, prefs: Prefs, category: AppCategory, onChanged: () -> Unit) {
        val builder = AlertDialog.Builder(context)
        val view = LayoutInflater.from(builder.context).inflate(R.layout.dialog_rename_category, null)
        val input = view.findViewById<EditText>(R.id.categoryNameInput)
        input.hint = category.displayName
        input.setText(prefs.categoryName(category))
        input.setSelection(input.length())
        fun save() {
            prefs.setCategoryName(category, input.text.toString())
            onChanged()
        }
        val dialog = builder
            .setTitle(R.string.category_rename)
            .setView(view)
            .setPositiveButton(R.string.save_groups) { _, _ -> save() }
            .setNegativeButton(R.string.close, null)
            .create()
        input.setOnEditorActionListener { _, actionId, _ ->
            if (actionId != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
            save()
            dialog.dismiss()
            true
        }
        dialog.show()
        input.requestFocus()
    }
}

package app.olauncher.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.widget.TextViewCompat
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.HomeFolder
import app.olauncher.data.Prefs

/** The choices a dock folder needs: which category it is, and which of its apps come first. */
object HomeFolderEditor {

    /** An app with two launcher icons is one entry here: both carry the same identity. */
    fun pickable(prefs: Prefs, folder: HomeFolder, apps: List<AppModel>): List<AppModel> =
        folder.arrange(apps, prefs.searchOnlyApps).distinctBy { it.identityKey }

    fun chooseCategory(
        context: Context,
        prefs: Prefs,
        apps: List<AppModel>,
        selected: AppCategory?,
        onChosen: (AppCategory) -> Unit,
    ) {
        val categories = prefs.allCategories()
        val builder = AlertDialog.Builder(context)
        val adapter = object : ArrayAdapter<AppCategory>(
            builder.context, android.R.layout.simple_list_item_1, categories,
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val category = categories[position]
                val count = pickable(prefs, HomeFolder(category), apps).size
                val view = super.getView(position, convertView, parent) as TextView
                view.text = context.getString(R.string.home_folder_category_count, prefs.categoryName(category), count)
                view.alpha = if (count > 0) 1f else 0.5f
                view.compoundDrawablePadding = (16 * view.resources.displayMetrics.density).toInt()
                view.setCompoundDrawablesRelativeWithIntrinsicBounds(
                    category.iconRes, 0, if (category == selected) R.drawable.ic_check else 0, 0,
                )
                TextViewCompat.setCompoundDrawableTintList(view, view.textColors)
                view.contentDescription =
                    view.resources.getQuantityString(R.plurals.group_header_description, count, prefs.categoryName(category), count)
                ViewCompat.setStateDescription(
                    view, if (category == selected) context.getString(R.string.selected) else null,
                )
                return view
            }
        }
        builder
            .setTitle(R.string.home_folder_choose)
            .setAdapter(adapter) { _, which -> onChosen(categories[which]) }
            .setNeutralButton(R.string.new_category) { _, _ ->
                CustomCategoryEditor.showEditor(context, prefs, onSaved = { created ->
                    onChosen(created.toAppCategory())
                })
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    /**
     * Tapping apps numbers them in the order they come first, the way pinned categories are
     * chosen; that stays quick in a category of a hundred, where dragging would not.
     */
    fun chooseOrder(
        context: Context,
        prefs: Prefs,
        apps: List<AppModel>,
        folder: HomeFolder,
        onChosen: (List<String>) -> Unit,
    ) {
        // Listed most used first and never reshuffled under the finger that is picking.
        val listed = pickable(prefs, folder.copy(picks = emptyList()), apps)
        val picks = folder.picks.filter { pick -> listed.any { it.identityKey == pick } }.toMutableList()
        // Picks that are out of reach for now, such as a paused work profile's, keep their place at the end.
        val absent = folder.picks - picks.toSet()
        val builder = AlertDialog.Builder(context)
        val adapter = object : ArrayAdapter<AppModel>(
            builder.context, android.R.layout.simple_list_item_1, listed,
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val app = listed[position]
                val index = picks.indexOf(app.identityKey)
                val view = super.getView(position, convertView, parent) as TextView
                view.text = if (index >= 0) context.getString(R.string.pinned_group_order, index + 1, app.appLabel)
                else app.appLabel
                view.alpha = if (index >= 0) 1f else 0.5f
                ViewCompat.setStateDescription(
                    view, context.getString(if (index >= 0) R.string.selected else R.string.not_selected),
                )
                return view
            }
        }
        val dialog = builder
            .setTitle(R.string.home_folder_order_title)
            .setAdapter(adapter, null)
            .setPositiveButton(R.string.done) { _, _ -> onChosen(picks + absent) }
            .setNeutralButton(R.string.automatic) { _, _ -> onChosen(emptyList()) }
            .setNegativeButton(R.string.close, null)
            .create()
        dialog.listView.setOnItemClickListener { _, _, position, _ ->
            val key = listed[position].identityKey
            if (!picks.remove(key)) picks.add(key)
            adapter.notifyDataSetChanged()
        }
        dialog.show()
    }
}

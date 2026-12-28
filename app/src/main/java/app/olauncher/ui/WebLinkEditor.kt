package app.olauncher.ui

import android.content.Context
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.TextViewCompat
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Prefs
import app.olauncher.data.WebLink
import app.olauncher.databinding.DialogWebLinkBinding
import app.olauncher.databinding.ItemGroupChoiceBinding
import app.olauncher.helper.showToast

/**
 * The sheet that adds a web or SSH link, or edits an [existing] one: its address, an optional name
 * (the site's address or SSH session shows until one is given) and the groups it is listed under.
 * Save keeps the sheet open until the address is valid; an existing link also gets Remove.
 * [onChanged] runs after anything was saved or removed, so the caller can reload the drawer.
 */
object WebLinkEditor {

    /** In-progress editor fields, for preserving user edits across activity recreation. */
    data class Draft(
        val url: String,
        val label: String,
        val categories: List<AppCategory>,
        val hideFromBrowse: Boolean,
        val isSsh: Boolean = false,
    )

    class Handle(
        val dialog: AlertDialog,
        val snapshot: () -> Draft,
    )

    /** [address] fills in the address of a new link, as typed in the search bar or shared. */
    fun show(
        context: Context,
        prefs: Prefs,
        existing: WebLink? = null,
        address: String? = null,
        initialLabel: String? = null,
        isSsh: Boolean = false,
        draft: Draft? = null,
        onDismiss: () -> Unit = {},
        onChanged: () -> Unit,
    ): Handle {
        val sshMode = draft?.isSsh ?: existing?.isSsh ?: (isSsh || address?.let(WebLink::isSshUrl) == true)
        val builder = AlertDialog.Builder(context)
        // Inflate against the dialog's own theme so the sheet matches the dialog's colors.
        val inflater = LayoutInflater.from(builder.context)
        val sheet = DialogWebLinkBinding.inflate(inflater)
        val checked = (draft?.categories ?: existing?.categories.orEmpty()).toMutableSet()

        sheet.webLinkUrl.setHint(if (sshMode) R.string.dock_ssh_hint else R.string.web_link_address_hint)
        if (draft != null) {
            sheet.webLinkUrl.setText(draft.url)
            sheet.webLinkName.setText(draft.label)
        } else {
            existing?.let {
                sheet.webLinkUrl.setText(it.url)
                sheet.webLinkName.setText(it.label)
            } ?: run {
                address?.let(sheet.webLinkUrl::setText)
                initialLabel?.takeIf { it.isNotBlank() }?.let(sheet.webLinkName::setText)
            }
        }
        fun populateGroupRows() {
            sheet.webLinkGroups.removeAllViews()
            prefs.allCategories().forEach { category ->
                val row = ItemGroupChoiceBinding.inflate(inflater, sheet.webLinkGroups, true).root
                row.text = prefs.categoryName(category)
                row.isChecked = category in checked
                row.setCompoundDrawablesRelativeWithIntrinsicBounds(category.iconRes, 0, 0, 0)
                TextViewCompat.setCompoundDrawableTintList(row, row.textColors)
                row.setOnCheckedChangeListener { _, isChecked ->
                    if (isChecked) checked.add(category) else checked.remove(category)
                }
            }
        }
        populateGroupRows()
        sheet.addCustomCategoryButton.setCompoundDrawablesRelativeWithIntrinsicBounds(R.drawable.ic_add, 0, 0, 0)
        TextViewCompat.setCompoundDrawableTintList(
            sheet.addCustomCategoryButton,
            sheet.addCustomCategoryButton.textColors,
        )
        sheet.addCustomCategoryButton.setOnClickListener {
            CustomCategoryEditor.showEditor(context, prefs, onSaved = { created ->
                checked.add(created.toAppCategory())
                populateGroupRows()
                sheet.root.smoothScrollTo(0, 0)
            })
        }
        sheet.hideFromBrowseCheck.isChecked = draft?.hideFromBrowse ?: existing?.let {
            prefs.isHiddenFromBrowse(AppModel.Link.packageFor(it.id))
        } ?: false

        val titleRes = when {
            existing == null && sshMode -> R.string.add_ssh_link
            existing != null && sshMode -> R.string.edit_ssh_link
            existing == null -> R.string.add_web_link
            else -> R.string.edit_web_link
        }
        builder
            .setTitle(titleRes)
            .setView(sheet.root)
            // Replaced below, so an invalid address keeps the sheet open.
            .setPositiveButton(R.string.save_groups, null)
            .setNegativeButton(R.string.close, null)
        if (existing != null) {
            builder.setNeutralButton(R.string.remove) { _, _ ->
                prefs.removeWebLink(existing.id)
                context.showToast(context.getString(R.string.web_link_removed, existing.displayLabel))
                onChanged()
            }
        }
        val dialog = builder.show()
        dialog.setOnDismissListener { onDismiss() }
        // With the address filled in, the name is what is left to type.
        if (existing == null) (if (address == null) sheet.webLinkUrl else sheet.webLinkName).requestFocus()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val url = WebLink.normalizeDrawerLink(sheet.webLinkUrl.text.toString(), preferSsh = sshMode)
            if (url == null) {
                sheet.webLinkUrl.error = context.getString(
                    if (sshMode) R.string.ssh_link_invalid else R.string.web_link_invalid
                )
                sheet.webLinkUrl.requestFocus()
                return@setOnClickListener
            }
            val label = sheet.webLinkName.text.toString().trim()
            // In the order the groups are listed, not the order they were ticked.
            val categories = prefs.allCategories().filter { it in checked }
            val link = existing?.copy(label = label, url = url, categories = categories)
                ?: WebLink(label = label, url = url, categories = categories)
            prefs.saveWebLink(link)
            prefs.setHiddenFromBrowse(
                AppModel.Link.packageFor(link.id),
                sheet.hideFromBrowseCheck.isChecked,
            )
            if (existing == null) context.showToast(context.getString(R.string.web_link_added, link.displayLabel))
            dialog.dismiss()
            onChanged()
        }
        return Handle(
            dialog = dialog,
            snapshot = {
                Draft(
                    url = sheet.webLinkUrl.text.toString(),
                    label = sheet.webLinkName.text.toString(),
                    categories = prefs.allCategories().filter { it in checked },
                    hideFromBrowse = sheet.hideFromBrowseCheck.isChecked,
                    isSsh = sshMode,
                )
            },
        )
    }
}

package app.olauncher.ui

import android.content.Context
import android.content.pm.LauncherApps
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.os.Process
import android.os.UserHandle
import android.text.Editable
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextWatcher
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Prefs
import app.olauncher.databinding.DialogAppVisibilityBinding
import app.olauncher.databinding.ItemVisibilityAppBinding
import app.olauncher.helper.isPrivateSpaceProfile
import app.olauncher.helper.showToast

/**
 * Bulk sheet for choosing which apps stay hidden from category browsing (search-only).
 * Hidden apps never appear under categories in the drawer, but search always finds them and
 * Android deep links keep working untouched.
 */
object VisibilityEditor {

    private data class Entry(
        val identityKey: String,
        val label: String,
        val primaryCategory: AppCategory?,
        val subtitle: String,
    )

    fun show(
        context: Context,
        prefs: Prefs,
        apps: List<AppModel>,
        onChanged: () -> Unit,
    ) {
        val entries = buildEntries(context, apps)
        val shownKeys = entries.mapTo(mutableSetOf()) { it.identityKey }
        val loadedUsers = apps
            .asSequence()
            .filter { it.identityKey.isNotBlank() }
            .map { it.user.toString() }
            .toMutableSet()
            .apply { add(Process.myUserHandle().toString()) }
        val hasShortcutHost = (context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps)
            ?.hasShortcutHostPermission() == true
        val existingHidden = prefs.searchOnlyApps
        // Preserve hidden keys only for profiles not currently loaded (e.g. locked Private Space),
        // or pinned shortcuts when shortcut enumeration is unavailable;
        // keys for apps or web links missing from a loaded profile are stale and pruned on save.
        // If no entries were loaded at all, preserve everything rather than wiping user choices.
        val offscreenHidden = if (entries.isEmpty()) {
            existingHidden.toMutableSet()
        } else {
            existingHidden.filterTo(mutableSetOf()) { key ->
                key !in shownKeys && isUnavailableKey(key, loadedUsers, hasShortcutHost)
            }
        }
        val hidden = (existingHidden intersect shownKeys).toMutableSet()

        val builder = AlertDialog.Builder(context)
        val inflater = LayoutInflater.from(builder.context)
        val sheet = DialogAppVisibilityBinding.inflate(inflater)

        var filterText = ""
        var showHiddenOnly = false

        lateinit var listAdapter: EntryAdapter
        fun updateList() {
            val query = filterText.trim()
            val visible = entries.filter { entry ->
                if (showHiddenOnly && entry.identityKey !in hidden) return@filter false
                if (query.isEmpty()) return@filter true
                entry.label.contains(query, ignoreCase = true) ||
                    entry.subtitle.contains(query, ignoreCase = true)
            }
            listAdapter.submit(visible)

            sheet.visibilityEmpty.isVisible = visible.isEmpty()
            sheet.visibilityList.isVisible = visible.isNotEmpty()
            if (visible.isEmpty()) {
                sheet.visibilityEmpty.setText(
                    when {
                        showHiddenOnly && query.isEmpty() && offscreenHidden.isNotEmpty() ->
                            R.string.hidden_in_locked_profiles
                        showHiddenOnly && query.isEmpty() -> R.string.no_hidden_apps
                        else -> R.string.no_matching_apps
                    }
                )
            }

            sheet.filterAll.text = builder.context.getString(R.string.visibility_filter_all, entries.size)
            sheet.filterHidden.text = builder.context.getString(
                R.string.visibility_filter_hidden,
                hidden.size + offscreenHidden.size,
            )
            sheet.filterAll.setTypeface(null, if (!showHiddenOnly) Typeface.BOLD else Typeface.NORMAL)
            sheet.filterHidden.setTypeface(null, if (showHiddenOnly) Typeface.BOLD else Typeface.NORMAL)
            sheet.filterAll.alpha = if (!showHiddenOnly) 1f else 0.6f
            sheet.filterHidden.alpha = if (showHiddenOnly) 1f else 0.6f
            ViewCompat.setStateDescription(
                sheet.filterAll,
                builder.context.getString(if (!showHiddenOnly) R.string.selected else R.string.not_selected),
            )
            ViewCompat.setStateDescription(
                sheet.filterHidden,
                builder.context.getString(if (showHiddenOnly) R.string.selected else R.string.not_selected),
            )
            sheet.showAllButton.isVisible = hidden.isNotEmpty() || offscreenHidden.isNotEmpty()
        }

        listAdapter = EntryAdapter(
            isHidden = { it in hidden },
            onToggle = { key, isChecked ->
                if (isChecked) hidden.add(key) else hidden.remove(key)
                updateList()
            },
        )
        sheet.visibilityList.layoutManager = LinearLayoutManager(builder.context)
        sheet.visibilityList.adapter = listAdapter
        sheet.visibilityList.itemAnimator = null

        sheet.filterAll.setOnClickListener {
            if (showHiddenOnly) {
                showHiddenOnly = false
                updateList()
            }
        }
        sheet.filterHidden.setOnClickListener {
            if (!showHiddenOnly) {
                showHiddenOnly = true
                updateList()
            }
        }
        sheet.showAllButton.setOnClickListener {
            hidden.clear()
            offscreenHidden.clear()
            updateList()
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
            .setTitle(R.string.hide_from_browse)
            .setView(sheet.root)
            .setPositiveButton(R.string.save_groups) { dialog, _ ->
                val updated = offscreenHidden + hidden
                prefs.searchOnlyApps = updated
                dialog.dismiss()
                if (updated != existingHidden) {
                    val count = updated.size
                    val message = if (count == 0) context.getString(R.string.all_apps_visible)
                    else context.resources.getQuantityString(R.plurals.apps_hidden_from_browse, count, count)
                    context.showToast(message)
                    onChanged()
                }
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    /**
     * Identity keys for apps/shortcuts end with `|<UserHandle>`. Keep a key when its profile is
     * not in [loadedUsers] (for example, a locked Private Space), or when it is a pinned shortcut
     * and shortcut host permission is unavailable; otherwise it belongs to a loaded profile (or is
     * a web link) and is stale if absent from the loaded list.
     */
    private fun isUnavailableKey(
        identityKey: String,
        loadedUsers: Set<String>,
        hasShortcutHost: Boolean,
    ): Boolean {
        if (identityKey.startsWith(AppModel.Link.PACKAGE_PREFIX)) return false
        if (!hasShortcutHost && identityKey.startsWith("shortcut:")) return true
        val sep = identityKey.lastIndexOf('|')
        if (sep < 0 || sep == identityKey.lastIndex) return false
        val userString = identityKey.substring(sep + 1)
        return userString !in loadedUsers
    }

    private fun buildEntries(context: Context, apps: List<AppModel>): List<Entry> {
        val myUser = Process.myUserHandle()
        val profileLabels = mutableMapOf<UserHandle, String>()
        val grouped = LinkedHashMap<String, MutableList<AppModel>>()
        apps.forEach { app ->
            val key = app.identityKey
            if (key.isBlank()) return@forEach
            if (app is AppModel.App && app.appPackage.isBlank()) return@forEach
            grouped.getOrPut(key) { mutableListOf() }.add(app)
        }
        return grouped.entries.map { (key, rows) ->
            val first = rows.first()
            val categories = rows.mapNotNull { it.category }.distinct()
            val categoryNames = categories.joinToString(", ") { it.displayName }
            val profileLabel = if (first.user == myUser) {
                null
            } else {
                profileLabels.getOrPut(first.user) {
                    context.getString(
                        if (isPrivateSpaceProfile(context, first.user)) R.string.private_space
                        else R.string.work_profile
                    )
                }
            }
            val subtitle = listOfNotNull(
                categoryNames.takeIf { it.isNotEmpty() },
                profileLabel,
            ).joinToString(" · ")
            Entry(
                identityKey = key,
                label = first.appLabel,
                primaryCategory = categories.firstOrNull(),
                subtitle = subtitle,
            )
        }.sortedWith(
            compareBy<Entry, String>(String.CASE_INSENSITIVE_ORDER) { it.label }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.subtitle }
        )
    }

    private class EntryAdapter(
        private val isHidden: (String) -> Boolean,
        private val onToggle: (String, Boolean) -> Unit,
    ) : RecyclerView.Adapter<EntryAdapter.ViewHolder>() {

        private var items: List<Entry> = emptyList()

        fun submit(newItems: List<Entry>) {
            items = newItems
            notifyDataSetChanged()
        }

        override fun getItemCount(): Int = items.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder =
            ViewHolder(ItemVisibilityAppBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            holder.bind(items[position], isHidden, onToggle)
        }

        class ViewHolder(private val binding: ItemVisibilityAppBinding) :
            RecyclerView.ViewHolder(binding.root) {

            fun bind(
                entry: Entry,
                isHidden: (String) -> Boolean,
                onToggle: (String, Boolean) -> Unit,
            ) = with(binding.root) {
                setOnCheckedChangeListener(null)
                isChecked = isHidden(entry.identityKey)

                val title = SpannableStringBuilder(entry.label)
                if (entry.subtitle.isNotEmpty()) {
                    val start = title.length
                    title.append("  ·  ").append(entry.subtitle)
                    val faded = textColors.defaultColor.let { (it and 0x00FFFFFF) or (153 shl 24) }
                    title.setSpan(ForegroundColorSpan(faded), start, title.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    title.setSpan(RelativeSizeSpan(0.82f), start, title.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                text = title

                val category = entry.primaryCategory
                if (category != null) {
                    setCompoundDrawablesRelativeWithIntrinsicBounds(category.iconRes, 0, 0, 0)
                    val glyphTint = (textColors.defaultColor and 0x00FFFFFF) or (204 shl 24)
                    TextViewCompat.setCompoundDrawableTintList(
                        this,
                        ColorStateList.valueOf(glyphTint),
                    )
                } else {
                    setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, 0, 0)
                    TextViewCompat.setCompoundDrawableTintList(this, null)
                }

                setOnCheckedChangeListener { _, checked ->
                    onToggle(entry.identityKey, checked)
                }
            }
        }
    }
}

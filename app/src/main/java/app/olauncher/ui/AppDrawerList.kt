package app.olauncher.ui

import android.os.Process
import android.view.Gravity
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.core.widget.TextViewCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Constants
import app.olauncher.data.Prefs
import app.olauncher.databinding.DialogAppGroupsBinding
import app.olauncher.databinding.ItemGroupChoiceBinding
import app.olauncher.helper.GroupSections
import app.olauncher.helper.deletePinnedShortcut
import app.olauncher.helper.findInstalledAppStores
import app.olauncher.helper.isSystemApp
import app.olauncher.helper.openAppInfo
import app.olauncher.helper.openAppStore
import app.olauncher.helper.resolvePreferredAppStore
import app.olauncher.helper.showToast
import app.olauncher.helper.uninstall

/**
 * The app drawer's list, hosted in the home screen's sheet below the search bar: every app in
 * its groups, Private Space at the bottom, and each app's long-press menu (uninstall, rename,
 * group, info). [filter] narrows it to the apps the search text matches, best first.
 *
 * Nothing here opens an app by itself: a tap does, through [onLaunch]. [isActive] says whether
 * the sheet is still up to take a tap, so a double tap acts only once. [onLeave] asks the host
 * to put the sheet away after handing off to system settings.
 */
class AppDrawerList(
    private val fragment: Fragment,
    private val recyclerView: RecyclerView,
    private val viewModel: MainViewModel,
    private val prefs: Prefs,
    private val isActive: () -> Boolean,
    private val onLaunch: (AppModel) -> Unit,
    private val onLeave: () -> Unit,
    private val onAppMenuOpened: () -> Unit,
    private val beforeDialog: () -> Unit,
    private val onOpenSettings: () -> Unit,
) {
    private val context get() = fragment.requireContext()
    private var appList: List<AppModel>? = null
    private var privateSpaceApps: List<AppModel>? = null
    private var privateSpaceLocked = true
    private var privateSpaceAvailable = false

    private val adapter = AppDrawerAdapter(
        Constants.FLAG_LAUNCH_APP,
        Gravity.START,
        appClickListener = { appModel -> if (isActive()) onLaunch(appModel) },
        appInfoListener = {
            if (it is AppModel.Link) editWebLink(it)
            else if (isActive()) {
                openAppInfo(context, it.user, it.appPackage)
                onLeave()
            }
        },
        appDeleteListener = ::uninstall,
        appRenameListener = { appModel, renameLabel ->
            val identifier = when (appModel) {
                // Package-qualified: two apps may pin shortcuts with the same id.
                is AppModel.PinnedShortcut -> appModel.identityKey
                is AppModel.App -> appModel.appPackage
                is AppModel.Link -> {
                    // A blank name goes back to showing the site's address.
                    prefs.webLink(appModel.linkId)?.let { prefs.saveWebLink(it.copy(label = renameLabel)) }
                    viewModel.getAppList()
                    return@AppDrawerAdapter
                }
                else -> return@AppDrawerAdapter
            }
            prefs.setAppRenameLabel(identifier, renameLabel)
            viewModel.getAppList()
        },
        appCategoryListener = ::showCategoryChooser,
        privateSpaceToggleListener = { viewModel.togglePrivateSpaceLock() },
        privateSpaceSettingsListener = {
            if (isActive()) {
                viewModel.openPrivateSpaceSettings()
                onLeave()
            }
        },
        appMenuOpenedListener = onAppMenuOpened,
        addWebLinkListener = { address ->
            if (isActive()) {
                beforeDialog()
                WebLinkEditor.show(context, prefs, address = address) { viewModel.getAppList() }
            }
        },
        addSshLinkListener = { address ->
            if (isActive()) {
                beforeDialog()
                WebLinkEditor.show(context, prefs, address = address, isSsh = true) { viewModel.getAppList() }
            }
        },
        addAppListener = ::showAddAppPrompt,
        launcherSettingsListener = { if (isActive()) onOpenSettings() },
        categoryName = prefs::categoryName,
        categoryMenuListener = { header ->
            if (isActive()) {
                beforeDialog()
                val inMainList = header.sectionKey == GroupSections.key(0, header.group)
                CategoryActions.show(
                    context = context,
                    prefs = prefs,
                    category = header.group,
                    canPinToHome = inMainList,
                    apps = { viewModel.appList.value.orEmpty() },
                ) {
                    viewModel.getAppList()
                    viewModel.refreshHome()
                }
            }
        },
    )

    /** The rows on screen right now, in order; the trailing blank padding row is left out. */
    val visibleApps: List<AppModel>
        get() = adapter.appFilteredList.filter { it.appLabel.isNotEmpty() || it !is AppModel.App }

    init {
        recyclerView.layoutManager = LinearLayoutManager(context)
        recyclerView.adapter = adapter
        recyclerView.itemAnimator = null
        val owner = fragment.viewLifecycleOwner
        viewModel.appList.observe(owner) {
            appList = it
            update()
        }
        viewModel.privateSpaceAvailable.observe(owner) {
            privateSpaceAvailable = it
            update()
        }
        viewModel.privateSpaceLocked.observe(owner) {
            privateSpaceLocked = it
            update()
        }
        viewModel.privateSpaceApps.observe(owner) {
            privateSpaceApps = it
            update()
        }
    }

    /** Lists only the apps [text] matches, best first; blank text lists everything in groups. */
    fun filter(text: CharSequence) {
        adapter.search(text)
    }

    /** Lists [category]'s apps with its row at the top, as if it had been found and tapped. */
    fun openCategory(category: AppCategory) = adapter.openGroup(category) { position ->
        (recyclerView.layoutManager as LinearLayoutManager).scrollToPositionWithOffset(position, 0)
    }

    /** Back to the top with every category closed and any hidden-apps peek ended. */
    fun reset() {
        adapter.collapseGroups()
        recyclerView.scrollToPosition(0)
    }

    private fun update() {
        val apps = appList ?: return
        val combined = apps.toMutableList()
        if (privateSpaceAvailable) {
            combined.add(AppModel.PrivateSpaceHeader(isLocked = privateSpaceLocked))
            if (!privateSpaceLocked) privateSpaceApps?.let(combined::addAll)
        }
        // Keeps whatever search text the list was last narrowed to.
        adapter.setAppList(combined, prefs.searchOnlyApps)
    }

    private fun showAddAppPrompt() {
        if (!isActive()) return
        beforeDialog()
        val stores = findInstalledAppStores(context)
        val preferred = resolvePreferredAppStore(context, prefs.appStorePackage, stores)
        when {
            preferred != null -> {
                AlertDialog.Builder(context)
                    .setTitle(R.string.add_app)
                    .setMessage(context.getString(R.string.open_app_store_confirm, preferred.label))
                    .setPositiveButton(R.string.open) { _, _ ->
                        if (openAppStore(context, preferred.packageName)) onLeave()
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
            stores.size > 1 -> {
                AlertDialog.Builder(context)
                    .setTitle(R.string.open_app_store_choose)
                    .setItems(stores.map { it.label }.toTypedArray()) { _, which ->
                        if (openAppStore(context, stores[which].packageName)) onLeave()
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
            else -> {
                AlertDialog.Builder(context)
                    .setTitle(R.string.add_app)
                    .setMessage(R.string.open_default_app_store_confirm)
                    .setPositiveButton(R.string.open) { _, _ ->
                        if (openAppStore(context, null)) onLeave()
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }
    }

    private fun uninstall(appModel: AppModel) {
        when (appModel) {
            is AppModel.PrivateSpaceHeader, is AppModel.GroupHeader, is AppModel.AddWebLink, is AppModel.AddSshLink, is AppModel.AddApp, is AppModel.LauncherSettings, is AppModel.PeekHidden -> {}
            is AppModel.Link -> {
                prefs.removeWebLink(appModel.linkId)
                context.showToast(context.getString(R.string.web_link_removed, appModel.appLabel))
            }
            is AppModel.PinnedShortcut -> {
                prefs.setHiddenFromBrowse(appModel.identityKey, false)
                context.deletePinnedShortcut(
                    packageName = appModel.appPackage,
                    shortcutIdToDelete = appModel.shortcutId,
                    user = appModel.user,
                )
            }

            is AppModel.App -> {
                if (appModel.user != Process.myUserHandle()) {
                    openAppInfo(context, appModel.user, appModel.appPackage)
                } else if (context.isSystemApp(appModel.appPackage, appModel.user)) {
                    context.showToast(context.getString(R.string.system_app_cannot_delete))
                    openAppInfo(context, appModel.user, appModel.appPackage)
                } else {
                    context.uninstall(appModel.appPackage)
                }
            }
        }
        viewModel.getAppList()
    }

    /**
     * The Group sheet for one app: the groups the app is listed under. With no manual choice the current automatic group is pre-ticked so the sheet always
     * shows where the app actually is; saving an unchanged automatic selection stays automatic.
     */
    private fun showCategoryChooser(appModel: AppModel) {
        if (appModel.appPackage.isBlank()) return
        // A web link has no automatic group; its own sheet edits its groups with the rest.
        if (appModel is AppModel.Link) return editWebLink(appModel)
        beforeDialog()
        val manual = prefs.getAppCategoryOverrides(appModel.appPackage)
        val automatic = currentGroupsOf(appModel)
        val checked = (manual ?: automatic).toMutableSet()
        val builder = AlertDialog.Builder(context)
        // Inflate against the dialog's own theme so the sheet matches the dialog's colors.
        val inflater = LayoutInflater.from(builder.context)
        val sheet = DialogAppGroupsBinding.inflate(inflater)

        sheet.groupsSummary.setText(
            if (manual == null) R.string.groups_automatic_summary else R.string.groups_manual_summary
        )
        fun populateGroupRows() {
            sheet.groupList.removeAllViews()
            prefs.allCategories().forEach { category ->
                val row = ItemGroupChoiceBinding.inflate(inflater, sheet.groupList, true).root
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

        sheet.hideFromBrowseCheck.isChecked = prefs.isHiddenFromBrowse(appModel.identityKey)

        builder
            .setTitle(appModel.appLabel)
            .setView(sheet.root)
            .setPositiveButton(R.string.save_groups) { dialog, _ ->
                val keepAutomatic = manual == null && checked == automatic.toSet()
                if (checked.isEmpty() || keepAutomatic) prefs.clearAppCategoryOverride(appModel.appPackage)
                else prefs.setAppCategoryOverrides(appModel.appPackage, checked)
                prefs.setHiddenFromBrowse(appModel.identityKey, sheet.hideFromBrowseCheck.isChecked)
                dialog.dismiss()
                viewModel.getAppList()
            }
            .setNeutralButton(R.string.automatic) { dialog, _ ->
                prefs.clearAppCategoryOverride(appModel.appPackage)
                dialog.dismiss()
                viewModel.getAppList()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun editWebLink(appModel: AppModel.Link) {
        val link = prefs.webLink(appModel.linkId) ?: return
        beforeDialog()
        WebLinkEditor.show(context, prefs, link) { viewModel.getAppList() }
    }

    /** Every group this app (or pinned shortcut) is currently listed under in the drawer. */
    private fun currentGroupsOf(appModel: AppModel): List<AppCategory> {
        val groups = adapter.appsList
            .filter { it.identityKey == appModel.identityKey }
            .mapNotNull { it.category }
            .distinct()
        return groups.ifEmpty { listOfNotNull(appModel.category) }
    }
}

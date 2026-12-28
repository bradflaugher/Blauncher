package app.olauncher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.LauncherApps
import android.os.UserHandle
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import android.view.inputmethod.EditorInfo
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Constants
import app.olauncher.data.WebLink
import app.olauncher.databinding.AdapterAppDrawerBinding
import app.olauncher.databinding.AdapterGroupHeaderBinding
import app.olauncher.databinding.AdapterPrivateSpaceHeaderBinding
import app.olauncher.helper.AppSearch
import app.olauncher.helper.GroupSections
import app.olauncher.helper.hideKeyboard
import app.olauncher.helper.isPrivateSpaceProfile
import app.olauncher.helper.isSystemApp
import app.olauncher.helper.showKeyboard
import app.olauncher.helper.Typefaces

class AppDrawerAdapter(
    private var flag: Int,
    private val appLabelGravity: Int,
    private val appClickListener: (AppModel) -> Unit,
    private val appInfoListener: (AppModel) -> Unit,
    private val appDeleteListener: (AppModel) -> Unit,
    private val appRenameListener: (AppModel, String) -> Unit,
    private val appCategoryListener: (AppModel) -> Unit,
    private val privateSpaceToggleListener: () -> Unit = {},
    private val privateSpaceSettingsListener: () -> Unit = {},
    private val appMenuOpenedListener: () -> Unit = {},
    private val addWebLinkListener: (url: String?) -> Unit = {},
    private val addSshLinkListener: (url: String?) -> Unit = {},
    private val addAppListener: () -> Unit = {},
    private val launcherSettingsListener: () -> Unit = {},
    private val categoryName: (AppCategory) -> String = { it.displayName },
    private val categoryMenuListener: (AppModel.GroupHeader) -> Unit = {},
) : ListAdapter<AppModel, RecyclerView.ViewHolder>(DIFF_CALLBACK) {

    companion object {
        const val VIEW_TYPE_APP = 0
        const val VIEW_TYPE_PRIVATE_HEADER = 1
        const val VIEW_TYPE_GROUP_HEADER = 2
        const val VIEW_TYPE_ADD_WEB_LINK = 3
        const val VIEW_TYPE_ADD_SSH_LINK = 6
        const val VIEW_TYPE_ADD_APP = 4
        const val VIEW_TYPE_PEEK_HIDDEN = 5
        const val VIEW_TYPE_LAUNCHER_SETTINGS = 7

        /** Typing the start of any of these words also offers the settings row. */
        private val SETTINGS_WORDS = listOf("blauncher", "launcher", "settings")
        private const val SETTINGS_MIN_QUERY = 3

        /** The app count beside a category's name: smaller, and faded to about two-thirds. */
        private const val COUNT_ALPHA_255 = 166
        private const val COUNT_SIZE = 0.6f

        /** Native 24dp drawer glyph size (matching vector viewports for crisp stroke weight). */
        private const val DRAWER_GLYPH_DP = 24
        /** Secondary footer action row alpha so actions stay distinct from category rows. */
        private const val ACTION_ROW_ALPHA = 0.72f

        private fun withAlpha(color: Int, alpha: Int): Int = (color and 0x00FFFFFF) or (alpha shl 24)

        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AppModel>() {
            override fun areItemsTheSame(oldItem: AppModel, newItem: AppModel): Boolean = when {
                oldItem is AppModel.App && newItem is AppModel.App ->
                    oldItem.appPackage == newItem.appPackage &&
                        oldItem.user == newItem.user &&
                        oldItem.category == newItem.category

                oldItem is AppModel.PinnedShortcut && newItem is AppModel.PinnedShortcut ->
                    oldItem.shortcutId == newItem.shortcutId &&
                        oldItem.appPackage == newItem.appPackage &&
                        oldItem.user == newItem.user &&
                        oldItem.category == newItem.category

                oldItem is AppModel.Link && newItem is AppModel.Link ->
                    oldItem.linkId == newItem.linkId && oldItem.category == newItem.category

                oldItem is AppModel.PrivateSpaceHeader && newItem is AppModel.PrivateSpaceHeader -> true

                oldItem is AppModel.AddWebLink && newItem is AppModel.AddWebLink -> true

                oldItem is AppModel.AddSshLink && newItem is AppModel.AddSshLink -> true

                oldItem is AppModel.AddApp && newItem is AppModel.AddApp -> true

                oldItem is AppModel.LauncherSettings && newItem is AppModel.LauncherSettings -> true

                oldItem is AppModel.PeekHidden && newItem is AppModel.PeekHidden -> true

                oldItem is AppModel.GroupHeader && newItem is AppModel.GroupHeader ->
                    oldItem.sectionKey == newItem.sectionKey

                else -> false
            }

            override fun areContentsTheSame(oldItem: AppModel, newItem: AppModel): Boolean =
                oldItem == newItem && oldItem.category?.iconRes == newItem.category?.iconRes
        }
    }

    /** The search text the list is narrowed to; blank lists every app in its groups. */
    private var query: String = ""

    /** Whether the list on screen (not the one being diffed in) holds search results. */
    private var showingSearchResults = false

    /** Identity keys hidden from category browsing; search still lists every app. */
    private var hiddenFromBrowse: Set<String> = emptySet()

    /** Temporary one-visit peek that includes hidden apps in categories; resets when the drawer closes. */
    private var peekingHidden = false

    /** Set when [hiddenFromBrowse] or [peekingHidden] changes so visible rows rebind their TalkBack state. */
    private var hiddenStateDirty = false

    /**
     * The one category open in the drawer (see [GroupSections.key]), or null with all closed.
     * Opening another closes it, so the list never outgrows the room above the keyboard. The
     * drawer calls [collapseGroups] whenever it is put away, so each visit starts closed.
     */
    private var expandedGroup: String? = null

    /** The group [openGroup] still owes a position for; it survives lists that replace each other. */
    private var pendingReveal: Pair<String, (Int) -> Unit>? = null
    private val myUserHandle = android.os.Process.myUserHandle()

    /** Spoken name of each other profile ("Work profile" / "Private space"), looked up once. */
    private val profileLabels = mutableMapOf<UserHandle, String>()

    private fun profileLabel(context: Context, user: UserHandle): String? {
        if (user == myUserHandle) return null
        return profileLabels.getOrPut(user) {
            context.getString(
                if (isPrivateSpaceProfile(context, user)) R.string.private_space else R.string.work_profile
            )
        }
    }

    var appsList: MutableList<AppModel> = mutableListOf()
    var appFilteredList: MutableList<AppModel> = mutableListOf()

    // Types and binds read the list the adapter is showing, which the diff swaps in a moment after
    // [appFilteredList] is replaced: between the two they can be different lengths and kinds.
    override fun getItemViewType(position: Int): Int {
        return when (currentList.getOrNull(position)) {
            is AppModel.PrivateSpaceHeader -> VIEW_TYPE_PRIVATE_HEADER
            is AppModel.GroupHeader -> VIEW_TYPE_GROUP_HEADER
            is AppModel.AddWebLink -> VIEW_TYPE_ADD_WEB_LINK
            is AppModel.AddSshLink -> VIEW_TYPE_ADD_SSH_LINK
            is AppModel.AddApp -> VIEW_TYPE_ADD_APP
            is AppModel.LauncherSettings -> VIEW_TYPE_LAUNCHER_SETTINGS
            is AppModel.PeekHidden -> VIEW_TYPE_PEEK_HIDDEN
            else -> VIEW_TYPE_APP
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return when (viewType) {
            VIEW_TYPE_PRIVATE_HEADER -> PrivateSpaceHeaderViewHolder(
                AdapterPrivateSpaceHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            VIEW_TYPE_ADD_WEB_LINK -> AddWebLinkViewHolder(
                AdapterGroupHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            VIEW_TYPE_ADD_SSH_LINK -> AddSshLinkViewHolder(
                AdapterGroupHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            VIEW_TYPE_ADD_APP, VIEW_TYPE_LAUNCHER_SETTINGS -> ActionRowViewHolder(
                AdapterGroupHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            VIEW_TYPE_PEEK_HIDDEN -> PeekHiddenViewHolder(
                AdapterGroupHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            VIEW_TYPE_GROUP_HEADER -> GroupHeaderViewHolder(
                AdapterGroupHeaderBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )

            else -> ViewHolder(
                AdapterAppDrawerBinding.inflate(
                    LayoutInflater.from(parent.context),
                    parent,
                    false
                )
            )
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        try {
            if (position == RecyclerView.NO_POSITION) return
            val appModel = currentList.getOrNull(position) ?: return
            when (holder) {
                is PrivateSpaceHeaderViewHolder -> {
                    holder.bind(
                        appLabelGravity,
                        (appModel as? AppModel.PrivateSpaceHeader)?.isLocked ?: true,
                        privateSpaceToggleListener,
                        privateSpaceSettingsListener,
                    )
                }

                is AddWebLinkViewHolder -> {
                    if (appModel is AppModel.AddWebLink) holder.bind(appLabelGravity, appModel, addWebLinkListener)
                }

                is AddSshLinkViewHolder -> {
                    if (appModel is AppModel.AddSshLink) holder.bind(appLabelGravity, appModel, addSshLinkListener)
                }

                is ActionRowViewHolder -> {
                    if (appModel is AppModel.AddApp)
                        holder.bind(appLabelGravity, R.string.add_app, R.drawable.ic_store, addAppListener)
                    if (appModel is AppModel.LauncherSettings)
                        holder.bind(appLabelGravity, R.string.launcher_settings, R.drawable.ic_glyph_cog, launcherSettingsListener)
                }

                is PeekHiddenViewHolder -> {
                    if (appModel is AppModel.PeekHidden) holder.bind(appLabelGravity, appModel, ::togglePeekHidden)
                }

                is GroupHeaderViewHolder -> {
                    if (appModel is AppModel.GroupHeader) {
                        holder.bind(appLabelGravity, appModel, ::toggleGroup, categoryMenuListener)
                    }
                }

                is ViewHolder -> holder.bind(
                    flag,
                    // Search results name their category with its glyph; under an open
                    // category's header the glyph would only repeat it.
                    showCategoryMarker = showingSearchResults,
                    isHiddenFromBrowse = (showingSearchResults || peekingHidden) && appModel.identityKey in hiddenFromBrowse,
                    appLabelGravity,
                    myUserHandle,
                    profileLabel(holder.itemView.context, appModel.user),
                    appModel,
                    appClickListener,
                    appDeleteListener,
                    appInfoListener,
                    appRenameListener,
                    appCategoryListener,
                    appMenuOpenedListener,
                    categoryName,
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * Narrows the list to the apps [text] matches, best first (each app once, even when it is
     * listed under several groups), or lists everything in its groups when [text] is blank.
     * Computed right away: matching a few hundred labels is cheap, and the rows a caller reads
     * back are then always the ones for the text it just set. Nothing opens by itself; an app
     * opens only when tapped.
     */
    fun search(text: CharSequence) {
        query = text.trim().toString()
        refresh()
    }

    /** Closes the open category and ends any temporary peek at hidden apps. */
    fun collapseGroups() {
        if (expandedGroup == null && !peekingHidden) return
        expandedGroup = null
        if (peekingHidden) {
            peekingHidden = false
            hiddenStateDirty = true
        }
        refresh()
    }

    /** Opens [group] in the main list and hands [onShown] its header's position once it is there. */
    fun openGroup(group: AppCategory, onShown: (Int) -> Unit) {
        val key = GroupSections.key(0, group)
        expandedGroup = key
        pendingReveal = key to onShown
        refresh()
    }

    /** Runs on every committed list: one that a newer list overtakes never commits. */
    private fun revealPendingGroup() {
        val (key, onShown) = pendingReveal ?: return
        if (key != expandedGroup || query.isNotEmpty()) {
            pendingReveal = null
            return
        }
        val position = currentList.indexOfFirst { it is AppModel.GroupHeader && it.sectionKey == key }
        if (position < 0) return
        pendingReveal = null
        onShown(position)
    }

    private fun togglePeekHidden() {
        peekingHidden = !peekingHidden
        hiddenStateDirty = true
        refresh()
    }

    private fun refresh() {
        val wasPeeking = peekingHidden
        appFilteredList = if (query.isEmpty()) {
            displayRows()
        } else {
            AppSearch.search(
                appsList.filter { it.isLaunchable() },
                query,
                label = { it.appLabel },
                key = { it.searchKey() },
                // A web or SSH link is also found by its address: "ycomb" or "omarchy" finds it.
                alias = { (it as? AppModel.Link)?.let { link -> WebLink.searchAlias(link.url) } },
            ).mapTo(mutableListOf()) { it.first }.apply {
                addSshLinkRow(query)?.let(::add) ?: addWebLinkRow(query)?.let(::add)
                if (offersSettings(query)) add(AppModel.LauncherSettings())
            }
        }
        val searching = query.isNotEmpty()
        val peekChanged = wasPeeking != peekingHidden
        val needsHiddenRebind = searching || peekingHidden || peekChanged
        val rebindNow = needsHiddenRebind && showingSearchResults == searching && (hiddenStateDirty || peekChanged)
        if (rebindNow) hiddenStateDirty = false
        submitList(appFilteredList) {
            revealPendingGroup()
            val modeChanged = showingSearchResults != searching
            showingSearchResults = searching
            val rebindHidden = needsHiddenRebind && (hiddenStateDirty || peekChanged)
            hiddenStateDirty = false
            if (!modeChanged && !rebindHidden) return@submitList
            // A row listed in both modes (or whose hidden state changed) compares equal to the diff.
            notifyItemRangeChanged(0, itemCount)
        }
        if (rebindNow) notifyItemRangeChanged(0, itemCount)
    }

    /**
     * Under search results, an offer to add the typed text as a web link when it is a web
     * address ("nytimes.com") that is not one already. Enter still searches the web with it.
     */
    private fun addWebLinkRow(text: String): AppModel.AddWebLink? {
        if (flag != Constants.FLAG_LAUNCH_APP) return null
        val url = WebLink.normalizeUrl(text) ?: return null
        val saved = appsList.any { it is AppModel.Link && WebLink.sameAddress(it.url, url) }
        return if (saved) null else AppModel.AddWebLink(url)
    }

    /**
     * Under search results, an offer to add the typed text as an SSH link when it starts with
     * `ssh://` and is not saved already.
     */
    private fun addSshLinkRow(text: String): AppModel.AddSshLink? {
        if (flag != Constants.FLAG_LAUNCH_APP) return null
        if (!WebLink.isSshUrl(text)) return null
        val url = WebLink.normalizeSshUrl(text) ?: return null
        val saved = appsList.any { it is AppModel.Link && WebLink.sameAddress(it.url, url) }
        return if (saved) null else AppModel.AddSshLink(url)
    }

    private fun offersSettings(text: String): Boolean =
        flag == Constants.FLAG_LAUNCH_APP && text.length >= SETTINGS_MIN_QUERY &&
            SETTINGS_WORDS.any { it.startsWith(text, ignoreCase = true) }

    private fun AppModel.isLaunchable(): Boolean =
        this is AppModel.App || this is AppModel.PinnedShortcut || this is AppModel.Link

    /**
     * The rows shown with an empty search: one header per category, the open one's apps under
     * it (see [GroupSections]). Pickers list every app plainly. Search always covers every app,
     * including ones hidden from browse via [hiddenFromBrowse].
     */
    private fun displayRows(): MutableList<AppModel> {
        if (flag != Constants.FLAG_LAUNCH_APP) return appsList
        // The blank row that pads the list's end belongs to no category.
        val padding = appsList.filter { it is AppModel.App && it.appPackage.isEmpty() }
        val nonPadding = appsList - padding.toSet()
        val visibleInBrowse = if (hiddenFromBrowse.isEmpty() || peekingHidden) nonPadding else nonPadding.filterNot {
            it.isLaunchable() && it.identityKey in hiddenFromBrowse
        }
        val hiddenCount = if (hiddenFromBrowse.isEmpty()) 0 else nonPadding.asSequence()
            .filter { it.isLaunchable() && it.identityKey in hiddenFromBrowse }
            .map { it.identityKey }
            .distinct()
            .count()
        if (hiddenCount == 0 && peekingHidden) peekingHidden = false
        return GroupSections.build(
            visibleInBrowse,
            expandedGroup,
            describe = { row ->
                GroupSections.Input(
                    group = row.category,
                    isNew = row.isNew,
                    startsSection = row is AppModel.PrivateSpaceHeader,
                )
            },
            header = { h ->
                AppModel.GroupHeader(
                    h.group,
                    h.key,
                    h.appCount,
                    h.hasNewApp,
                    h.expanded,
                    name = categoryName(h.group),
                    iconRes = h.group.iconRes,
                )
            },
        ).toMutableList().apply {
            // Drawer actions close the categories, above Private Space.
            val privateSpace = indexOfFirst { it is AppModel.PrivateSpaceHeader }
            var insertAt = if (privateSpace < 0) size else privateSpace
            add(insertAt++, AppModel.AddWebLink())
            add(insertAt++, AppModel.AddSshLink())
            add(insertAt++, AppModel.AddApp())
            add(insertAt++, AppModel.LauncherSettings())
            if (hiddenCount > 0) add(insertAt, AppModel.PeekHidden(hiddenCount, showing = peekingHidden))
            addAll(padding)
        }
    }

    private fun toggleGroup(header: AppModel.GroupHeader) {
        // Against what is open now, not the row's own flag: a quick second tap can land before
        // the diff has rebound the row it hit.
        expandedGroup = if (expandedGroup == header.sectionKey) null else header.sectionKey
        refresh()
    }

    private fun AppModel.searchKey(): String = when (this) {
        is AppModel.App -> "app:$appPackage|$user"
        is AppModel.PinnedShortcut -> "shortcut:$appPackage/$shortcutId|$user"
        is AppModel.Link -> appPackage
        is AppModel.PrivateSpaceHeader -> "private-space"
        is AppModel.AddWebLink -> "add-web-link"
        is AppModel.AddSshLink -> "add-ssh-link"
        is AppModel.AddApp -> "add-app"
        is AppModel.LauncherSettings -> "launcher-settings"
        is AppModel.PeekHidden -> "peek-hidden"
        is AppModel.GroupHeader -> "group:$sectionKey"
    }

    fun setAppList(
        appsList: MutableList<AppModel>,
        hiddenFromBrowse: Set<String> = this.hiddenFromBrowse,
    ) {
        // Add empty app for bottom padding in recyclerview and assign to list
        appsList.add(
            AppModel.App(
                appLabel = "",
                key = null,
                appPackage = "",
                activityClassName = "",
                isNew = false,
                user = android.os.Process.myUserHandle()
            )
        )
        this.appsList = appsList
        if (this.hiddenFromBrowse != hiddenFromBrowse) {
            this.hiddenFromBrowse = hiddenFromBrowse
            hiddenStateDirty = true
        }
        refresh()
    }

    /**
     * A category's row: its crisp 24dp monochrome glyph in the gutter, its name, and a small faded
     * count (with ✦ while it holds a newly installed app). The open category's name turns medium
     * weight; its apps follow it, indented to align with its name.
     */
    class GroupHeaderViewHolder(private val binding: AdapterGroupHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(
            appLabelGravity: Int,
            header: AppModel.GroupHeader,
            toggleListener: (AppModel.GroupHeader) -> Unit,
            menuListener: (AppModel.GroupHeader) -> Unit,
        ) = with(binding.groupTitle) {
            gravity = appLabelGravity
            alpha = 1f
            val name = header.name
            val count = buildString {
                append("  ").append(header.appCount)
                if (header.hasNewApp) append(" ✦")
            }
            text = SpannableString(name + count).apply {
                val faded = withAlpha(textColors.defaultColor, COUNT_ALPHA_255)
                setSpan(ForegroundColorSpan(faded), name.length, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(RelativeSizeSpan(COUNT_SIZE), name.length, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            typeface = Typefaces.forWeight(context, header.expanded)
            // 24dp native vector size, so 24 + 24 + 12dp puts the name where the app rows start.
            val glyphSize = (DRAWER_GLYPH_DP * resources.displayMetrics.density).toInt()
            val glyph = AppCompatResources.getDrawable(context, header.iconRes)?.mutate()
            glyph?.setBounds(0, 0, glyphSize, glyphSize)
            setCompoundDrawablesRelative(glyph, null, null, null)
            TextViewCompat.setCompoundDrawableTintList(this, textColors)
            contentDescription = listOfNotNull(
                resources.getQuantityString(R.plurals.group_header_description, header.appCount, name, header.appCount),
                context.getString(R.string.group_has_new_app).takeIf { header.hasNewApp },
            ).joinToString(", ")
            ViewCompat.setStateDescription(
                this, context.getString(if (header.expanded) R.string.expanded else R.string.collapsed)
            )
            setOnClickListener { toggleListener(header) }
            setOnLongClickListener {
                menuListener(header)
                true
            }
            ViewCompat.replaceAccessibilityAction(
                this, AccessibilityActionCompat.ACTION_LONG_CLICK, context.getString(R.string.category_options), null,
            )
        }
    }

    /**
     * "Add a web link", drawn like a category row with a + in the glyph gutter and slightly softer
     * alpha so it reads as an action rather than a category. With an address typed it names it.
     */
    class AddWebLinkViewHolder(private val binding: AdapterGroupHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(appLabelGravity: Int, row: AppModel.AddWebLink, listener: (String?) -> Unit) =
            with(binding.groupTitle) {
                gravity = appLabelGravity
                text = row.url?.let { context.getString(R.string.add_address_as_web_link, WebLink.shortAddress(it)) }
                    ?: context.getString(R.string.add_web_link)
                typeface = Typefaces.name(context)
                alpha = ACTION_ROW_ALPHA
                val glyphSize = (DRAWER_GLYPH_DP * resources.displayMetrics.density).toInt()
                val glyph = AppCompatResources.getDrawable(context, R.drawable.ic_add)?.mutate()
                glyph?.setBounds(0, 0, glyphSize, glyphSize)
                setCompoundDrawablesRelative(glyph, null, null, null)
                TextViewCompat.setCompoundDrawableTintList(this, textColors)
                contentDescription = null
                ViewCompat.setStateDescription(this, null)
                setOnClickListener { listener(row.url) }
            }
    }

    /**
     * "Add an SSH link", drawn like a category action row with the terminal glyph in the gutter.
     * With an `ssh://` address typed in search, it offers to save that exact address.
     */
    class AddSshLinkViewHolder(private val binding: AdapterGroupHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(appLabelGravity: Int, row: AppModel.AddSshLink, listener: (String?) -> Unit) =
            with(binding.groupTitle) {
                gravity = appLabelGravity
                text = row.url?.let { context.getString(R.string.add_address_as_ssh_link, WebLink.shortAddress(it)) }
                    ?: context.getString(R.string.add_ssh_link)
                typeface = Typefaces.name(context)
                alpha = ACTION_ROW_ALPHA
                val glyphSize = (DRAWER_GLYPH_DP * resources.displayMetrics.density).toInt()
                val glyph = AppCompatResources.getDrawable(context, R.drawable.ic_glyph_terminal)?.mutate()
                glyph?.setBounds(0, 0, glyphSize, glyphSize)
                setCompoundDrawablesRelative(glyph, null, null, null)
                TextViewCompat.setCompoundDrawableTintList(this, textColors)
                contentDescription = null
                ViewCompat.setStateDescription(this, null)
                setOnClickListener { listener(row.url) }
            }
    }

    /**
     * "Add an app", drawn like a category action row with a store glyph and faded; asks to open
     * the user's app store (Play Store, Galaxy Store, F-Droid, etc.).
     */
    class ActionRowViewHolder(private val binding: AdapterGroupHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(appLabelGravity: Int, @StringRes label: Int, @DrawableRes icon: Int, listener: () -> Unit) =
            with(binding.groupTitle) {
                gravity = appLabelGravity
                text = context.getString(label)
                typeface = Typefaces.name(context)
                alpha = ACTION_ROW_ALPHA
                val glyphSize = (DRAWER_GLYPH_DP * resources.displayMetrics.density).toInt()
                val glyph = AppCompatResources.getDrawable(context, icon)?.mutate()
                glyph?.setBounds(0, 0, glyphSize, glyphSize)
                setCompoundDrawablesRelative(glyph, null, null, null)
                TextViewCompat.setCompoundDrawableTintList(this, textColors)
                contentDescription = null
                ViewCompat.setStateDescription(this, null)
                setOnClickListener { listener() }
            }
    }

    /**
     * Temporary peek at hidden apps ("Show hidden apps" / "Hide hidden apps"), shown when at
     * least one app in the drawer is hidden from browse. Resets when the drawer closes.
     */
    class PeekHiddenViewHolder(private val binding: AdapterGroupHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(appLabelGravity: Int, row: AppModel.PeekHidden, listener: () -> Unit) =
            with(binding.groupTitle) {
                gravity = appLabelGravity
                val label = context.getString(
                    if (row.showing) R.string.hide_hidden_apps else R.string.show_hidden_apps
                )
                text = if (!row.showing && row.hiddenCount > 0) {
                    val suffix = "  ${row.hiddenCount}"
                    SpannableString(label + suffix).apply {
                        val faded = textColors.defaultColor.let { (it and 0x00FFFFFF) or (COUNT_ALPHA_255 shl 24) }
                        setSpan(ForegroundColorSpan(faded), label.length, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                        setSpan(RelativeSizeSpan(COUNT_SIZE), label.length, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                } else {
                    label
                }
                typeface = Typefaces.name(context)
                alpha = ACTION_ROW_ALPHA
                val glyphSize = (DRAWER_GLYPH_DP * resources.displayMetrics.density).toInt()
                val iconRes = if (row.showing) R.drawable.ic_visibility_off else R.drawable.ic_visibility
                val glyph = AppCompatResources.getDrawable(context, iconRes)?.mutate()
                glyph?.setBounds(0, 0, glyphSize, glyphSize)
                setCompoundDrawablesRelative(glyph, null, null, null)
                TextViewCompat.setCompoundDrawableTintList(this, textColors)
                contentDescription = if (!row.showing && row.hiddenCount > 0) {
                    resources.getQuantityString(
                        R.plurals.show_hidden_apps_description,
                        row.hiddenCount,
                        row.hiddenCount,
                    )
                } else {
                    null
                }
                ViewCompat.setStateDescription(this, null)
                setOnClickListener { listener() }
            }
    }

    class PrivateSpaceHeaderViewHolder(private val binding: AdapterPrivateSpaceHeaderBinding) :
        RecyclerView.ViewHolder(binding.root) {
        fun bind(
            appLabelGravity: Int,
            isLocked: Boolean,
            toggleListener: () -> Unit,
            settingsListener: () -> Unit,
        ) = with(binding) {
            privateSpaceTitle.gravity = appLabelGravity
            ViewCompat.setStateDescription(
                privateSpaceTitle,
                privateSpaceTitle.context.getString(if (isLocked) R.string.locked else R.string.unlocked),
            )
            privateSpaceTitle.setOnClickListener { toggleListener() }
            privateSpaceTitle.setOnLongClickListener {
                settingsListener()
                true
            }
        }
    }

    class ViewHolder(private val binding: AdapterAppDrawerBinding) :
        RecyclerView.ViewHolder(binding.root) {
        /** TalkBack actions standing in for the long-press menu; replaced on every bind. */
        private val accessibilityActionIds = mutableListOf<Int>()

        fun bind(
            flag: Int,
            showCategoryMarker: Boolean,
            isHiddenFromBrowse: Boolean,
            appLabelGravity: Int,
            myUserHandle: UserHandle,
            profileLabel: String?,
            appModel: AppModel,
            clickListener: (AppModel) -> Unit,
            appDeleteListener: (AppModel) -> Unit,
            appInfoListener: (AppModel) -> Unit,
            appRenameListener: (AppModel, String) -> Unit,
            appCategoryListener: (AppModel) -> Unit,
            appMenuOpenedListener: () -> Unit,
            categoryName: (AppCategory) -> String,
        ) = with(binding) {
            appMenuLayout.visibility = View.GONE
            renameLayout.visibility = View.GONE
            appTitle.visibility = View.VISIBLE
            // A web link is removed rather than uninstalled, and edited rather than inspected.
            val isLink = appModel is AppModel.Link
            appDelete.setText(if (isLink) R.string.remove else R.string.delete)
            appInfo.setText(if (isLink) R.string.edit else R.string.info)

            // Show indicators in title based on app type and state
            appTitle.text = buildString {
                append(appModel.appLabel)
                if (appModel.isNew) append(" ✦")
            }
            appTitle.gravity = appLabelGravity
            appTitle.typeface = Typefaces.name(appTitle.context)
            val basePadding = (24 * appTitle.resources.displayMetrics.density).toInt()
            val markerPadding = (60 * appTitle.resources.displayMetrics.density).toInt()
            appTitle.setPaddingRelative(
                if (appLabelGravity == android.view.Gravity.START) markerPadding else basePadding,
                appTitle.paddingTop,
                basePadding,
                appTitle.paddingBottom,
            )
            val showProfileIndicator = appModel.user != myUserHandle
            val showCategoryMarker = showCategoryMarker &&
                    flag == Constants.FLAG_LAUNCH_APP && appModel.appPackage.isNotEmpty()
            otherProfileIndicator.isVisible = showProfileIndicator
            categoryMarker.isVisible = showCategoryMarker
            appModel.category?.let { category ->
                categoryMarker.setImageResource(category.iconRes)
                categoryMarker.contentDescription = categoryName(category)
                categoryMarker.imageTintList = appTitle.textColors
            }
            // The glyph and profile dot are hidden from TalkBack; the title speaks for them.
            val context = root.context
            appTitle.contentDescription = listOfNotNull(
                appModel.appLabel,
                appModel.category?.takeIf { showCategoryMarker }?.let(categoryName),
                context.getString(R.string.search_only_tag).takeIf { isHiddenFromBrowse },
                context.getString(R.string.app_new).takeIf { appModel.isNew },
                profileLabel?.takeIf { showProfileIndicator },
            ).joinToString(", ")
            // The empty bottom-padding row has nothing to announce.
            appTitle.importantForAccessibility =
                if (appModel.appPackage.isEmpty()) View.IMPORTANT_FOR_ACCESSIBILITY_NO
                else View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
            // The glyph sits on top of the title, so it must keep behaving like the row on tap.
            if (showCategoryMarker) {
                categoryMarker.setOnClickListener { clickListener(appModel) }
            } else {
                categoryMarker.setOnClickListener(null)
                categoryMarker.isClickable = false
            }
            fun closeRenameEditor() {
                renameLayout.visibility = View.GONE
                appTitle.visibility = View.VISIBLE
                categoryMarker.isVisible = showCategoryMarker
                otherProfileIndicator.isVisible = showProfileIndicator
            }

            appTitle.setOnClickListener { clickListener(appModel) }

            appTitle.setOnLongClickListener {
                if (appModel.appPackage.isNotEmpty()) {
                    val canDelete = appModel is AppModel.PinnedShortcut || appModel is AppModel.Link ||
                        !root.context.isSystemApp(appModel.appPackage, appModel.user)
                    appDelete.alpha = if (canDelete) 1.0f else 0.5f
                    // Stays enabled: tapping it still explains why and opens App info.
                    ViewCompat.setStateDescription(
                        appDelete,
                        if (canDelete) null else root.context.getString(R.string.system_app_cannot_delete),
                    )
                    appTitle.visibility = View.INVISIBLE
                    categoryMarker.visibility = View.GONE
                    appMenuLayout.visibility = View.VISIBLE
                    appMenuOpenedListener()
                    moveAccessibilityFocus(appDelete)
                }
                true
            }

            // Configure rename behavior
            fun openRenameEditor() {
                if (appModel.appPackage.isNotEmpty()) {
                    etAppRename.hint = if (appModel is AppModel.Link) WebLink.defaultLabel(appModel.url)
                    else getAppName(etAppRename.context, appModel.appPackage, appModel.user)
                    etAppRename.setText(appModel.appLabel)
                    etAppRename.setSelectAllOnFocus(true)
                    renameLayout.visibility = View.VISIBLE
                    appMenuLayout.visibility = View.GONE
                    appTitle.visibility = View.INVISIBLE
                    categoryMarker.visibility = View.GONE
                    otherProfileIndicator.visibility = View.GONE
                    etAppRename.showKeyboard()
                    etAppRename.imeOptions = EditorInfo.IME_ACTION_DONE
                }
            }
            // The hint (the app's original name) only shows while the field is empty and is
            // also the field's accessible label, so it stays set while typing.
            appRename.setOnClickListener { openRenameEditor() }
            // A blank name drops the rename, so the row goes back to the app's (or the
            // shortcut's) own label rather than borrowing the parent app's name.
            fun saveRename() {
                etAppRename.hideKeyboard()
                if (appModel.appPackage.isNotBlank())
                    appRenameListener(appModel, etAppRename.text.toString().trim())
                closeRenameEditor()
            }
            etAppRename.setOnEditorActionListener { _, actionCode, _ ->
                if (actionCode == EditorInfo.IME_ACTION_DONE) {
                    saveRename()
                    true
                } else false
            }
            tvSaveRename.setOnClickListener { saveRename() }
            appInfo.setOnClickListener { appInfoListener(appModel) }
            appCategory.setOnClickListener { appCategoryListener(appModel) }
            appDelete.setOnClickListener { appDeleteListener(appModel) }
            appMenuClose.setOnClickListener {
                appMenuLayout.visibility = View.GONE
                appTitle.visibility = View.VISIBLE
                categoryMarker.isVisible = showCategoryMarker
            }
            appRenameClose.setOnClickListener {
                closeRenameEditor()
            }

            // TalkBack users get the long-press menu as actions.
            accessibilityActionIds.forEach { ViewCompat.removeAccessibilityAction(appTitle, it) }
            accessibilityActionIds.clear()
            if (appModel.appPackage.isNotEmpty()) {
                fun addAction(label: Int, action: () -> Unit) {
                    accessibilityActionIds += ViewCompat.addAccessibilityAction(
                        appTitle, context.getString(label)
                    ) { _, _ ->
                        action()
                        true
                    }
                }
                addAction(if (isLink) R.string.remove else R.string.delete) { appDeleteListener(appModel) }
                addAction(R.string.rename) { openRenameEditor() }
                addAction(R.string.category) { appCategoryListener(appModel) }
                addAction(if (isLink) R.string.edit else R.string.info) { appInfoListener(appModel) }
            }
        }

        /**
         * The long-pressed title is hidden behind the menu, so a screen reader would be left
         * focused on nothing; hand its focus to the menu's first button instead.
         */
        @SuppressLint("AccessibilityFocus")
        private fun moveAccessibilityFocus(view: View) {
            view.post { view.performAccessibilityAction(AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null) }
        }

        private fun getAppName(context: Context, appPackage: String, user: UserHandle): String {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            return try {
                val activityList = launcherApps.getActivityList(appPackage, user)
                if (activityList.isNotEmpty()) {
                    activityList.first().label.toString()
                } else {
                    val packageManager = context.packageManager
                    packageManager.getApplicationLabel(
                        packageManager.getApplicationInfo(appPackage, 0)
                    ).toString()
                }
            } catch (_: Exception) {
                "" // As a fallback, display an empty string.
            }
        }
    }
}

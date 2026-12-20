package app.olauncher.ui

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.os.Process
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.TextUtils
import android.text.style.BulletSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import app.olauncher.BuildConfig
import app.olauncher.MainActivity
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.Constants
import app.olauncher.data.DockIconStyle
import app.olauncher.data.HomeShortcut
import app.olauncher.data.HomeWidget
import app.olauncher.data.Prefs
import app.olauncher.data.SearchEngine
import app.olauncher.data.ShortcutKind
import app.olauncher.data.WebLink
import app.olauncher.data.WidgetHeight
import app.olauncher.databinding.FragmentSettingsBinding
import app.olauncher.helper.DockIconLoader
import app.olauncher.helper.HomeWidgetHost
import app.olauncher.helper.SmartOrder
import app.olauncher.helper.findInstalledAppStoreByPackage
import app.olauncher.helper.findInstalledAppStores
import app.olauncher.helper.getColorFromAttr
import app.olauncher.helper.isTablet
import app.olauncher.helper.openAppInfo
import app.olauncher.helper.openUrl
import app.olauncher.helper.rateApp
import app.olauncher.helper.resolveAutomaticAppStore
import app.olauncher.helper.shareApp
import app.olauncher.helper.showToast
import java.util.Locale

class SettingsFragment : Fragment(), View.OnClickListener, View.OnLongClickListener {

    private lateinit var prefs: Prefs
    private lateinit var viewModel: MainViewModel
    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private var pendingVisibilityEditor = false

    private val bindWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val widgetId = viewModel.pendingWidgetId
        val provider = viewModel.pendingWidgetProvider
        if (result.resultCode == Activity.RESULT_OK && widgetId != AppWidgetManager.INVALID_APPWIDGET_ID && provider != null) {
            finishOrConfigureWidget(widgetId, provider)
        } else {
            context?.let { viewModel.cancelPendingWidget(it) }
        }
    }

    companion object {
        private const val STATE_PENDING_WIDGET_ID = "pending_widget_id"
        private const val STATE_PENDING_WIDGET_PROVIDER = "pending_widget_provider"
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { root, insets ->
            val safe = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            root.setPadding(safe.left, safe.top, safe.right, safe.bottom)
            insets
        }
        viewModel = activity?.run {
            ViewModelProvider(this)[MainViewModel::class.java]
        } ?: throw Exception("Invalid Activity")
        if (savedInstanceState != null && viewModel.pendingWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            viewModel.pendingWidgetId = savedInstanceState.getInt(
                STATE_PENDING_WIDGET_ID,
                AppWidgetManager.INVALID_APPWIDGET_ID,
            )
            viewModel.pendingWidgetProvider = savedInstanceState.getParcelable(
                STATE_PENDING_WIDGET_PROVIDER,
                AppWidgetProviderInfo::class.java,
            )
        }
        viewModel.widgetAdded.observe(viewLifecycleOwner) { label ->
            if (_binding != null) populateWidgets()
            if (!label.isNullOrBlank()) {
                requireContext().showToast(getString(R.string.widget_added, label))
            }
        }
        viewModel.isOlauncherDefault()

        populateHomeDock()
        populateWidgets()
        populateAppThemeText()
        populateTextSize()
        populateAlignment()
        populateDateBold()
        populateSearchEngine()
        populateAppStore()
        populateSmartOrdering()
        populateWebLinks()
        populateSwipeApps()
        populateSwipeDownAction()
        initClickListeners()
        initObservers()
    }

    override fun onResume() {
        super.onResume()
        populateHomeDock()
        populateWidgets()
        populateWebLinks()
        populateAppStore()
        populateSmartOrdering()
        viewModel.getAppList()
    }

    override fun onClick(view: View) {
        binding.appThemeSelectLayout.visibility = View.GONE
        binding.swipeDownSelectLayout.visibility = View.GONE
        if (view.id != R.id.textSizeMinus && view.id != R.id.textSizePlus) {
            if (binding.textSizesLayout.isVisible) {
                binding.textSizesLayout.visibility = View.GONE
                applyTextSizeScale()
            }
        }
        binding.alignmentSelectLayout.visibility = View.GONE

        when (view.id) {
            R.id.appInfo -> openAppInfo(requireContext(), Process.myUserHandle(), BuildConfig.APPLICATION_ID)
            R.id.setLauncher -> viewModel.resetLauncherLiveData.call()
            R.id.howItWorks -> showQuickGuide()
            R.id.sendFeedback -> requireContext().openUrl(Constants.URL_FEEDBACK)
            R.id.shareApp -> requireContext().shareApp()
            R.id.rateApp -> requireContext().rateApp()
            R.id.searchEngine -> showSearchEngineChooser()
            R.id.appStore -> showAppStoreChooser()
            R.id.alignment -> binding.alignmentSelectLayout.visibility = View.VISIBLE
            R.id.alignmentLeft -> viewModel.updateHomeAlignment(Gravity.START)
            R.id.alignmentCenter -> viewModel.updateHomeAlignment(Gravity.CENTER)
            R.id.alignmentRight -> viewModel.updateHomeAlignment(Gravity.END)
            R.id.dateBold -> toggleDateBold()
            R.id.appThemeText -> binding.appThemeSelectLayout.visibility = View.VISIBLE
            R.id.themeLight -> updateTheme(AppCompatDelegate.MODE_NIGHT_NO)
            R.id.themeDark -> updateTheme(AppCompatDelegate.MODE_NIGHT_YES)
            R.id.themeSystem -> updateTheme(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
            R.id.textSizeValue -> binding.textSizesLayout.visibility = View.VISIBLE
            R.id.tvGestures -> binding.flSwipeDown.visibility = View.VISIBLE

            R.id.textSizeMinus -> adjustTextSizePreview(-0.1f)
            R.id.textSizePlus -> adjustTextSizePreview(0.1f)

            R.id.swipeUpApp -> showAppListIfEnabled(Constants.FLAG_SET_SWIPE_UP_APP)
            R.id.swipeLeftApp -> showAppListIfEnabled(Constants.FLAG_SET_SWIPE_LEFT_APP)
            R.id.swipeRightApp -> showAppListIfEnabled(Constants.FLAG_SET_SWIPE_RIGHT_APP)
            R.id.swipeDownAction -> binding.swipeDownSelectLayout.visibility = View.VISIBLE
            R.id.notifications -> updateSwipeDownAction(Constants.SwipeDownAction.NOTIFICATIONS)
            R.id.search -> updateSwipeDownAction(Constants.SwipeDownAction.SEARCH)

            R.id.github -> requireContext().openUrl(Constants.URL_OLAUNCHER_GITHUB)
            R.id.privacyPolicy -> requireContext().openUrl(Constants.URL_PRIVACY_POLICY)
        }
    }

    override fun onLongClick(view: View): Boolean {
        when (view.id) {
            R.id.alignment -> {
                prefs.appLabelAlignment = prefs.homeAlignment
                requireContext().showToast(getString(R.string.alignment_changed))
            }

            R.id.appThemeText -> {
                binding.appThemeSelectLayout.visibility = View.VISIBLE
                binding.themeSystem.visibility = View.VISIBLE
            }

            R.id.swipeUpApp -> toggleSwipeUp()
            R.id.swipeLeftApp -> toggleSwipeLeft()
            R.id.swipeRightApp -> toggleSwipeRight()
        }
        return true
    }

    private fun initClickListeners() {
        binding.scrollLayout.setOnClickListener(this)
        binding.appInfo.setOnClickListener(this)
        binding.setLauncher.setOnClickListener(this)
        binding.howItWorks.setOnClickListener(this)
        binding.sendFeedback.setOnClickListener(this)
        binding.shareApp.setOnClickListener(this)
        binding.rateApp.setOnClickListener(this)
        binding.searchEngine.setOnClickListener(this)
        binding.appStore.setOnClickListener(this)
        binding.alignment.setOnClickListener(this)
        binding.alignmentLeft.setOnClickListener(this)
        binding.alignmentCenter.setOnClickListener(this)
        binding.alignmentRight.setOnClickListener(this)
        binding.dateBold.setOnClickListener(this)
        binding.swipeUpApp.setOnClickListener(this)
        binding.swipeLeftApp.setOnClickListener(this)
        binding.swipeRightApp.setOnClickListener(this)
        binding.swipeDownAction.setOnClickListener(this)
        binding.search.setOnClickListener(this)
        binding.notifications.setOnClickListener(this)
        binding.appThemeText.setOnClickListener(this)
        binding.themeLight.setOnClickListener(this)
        binding.themeDark.setOnClickListener(this)
        binding.themeSystem.setOnClickListener(this)
        binding.textSizeValue.setOnClickListener(this)
        binding.github.setOnClickListener(this)
        binding.privacyPolicy.setOnClickListener(this)

        binding.homeDockSettings.addDockButton.setOnClickListener {
            if (prefs.homeShortcuts.size >= HomeShortcut.MAX_COUNT) {
                requireContext().showToast(R.string.dock_max_reached)
            } else {
                editDockShortcut(null)
            }
        }
        binding.homeDockSettings.dockIconStyle.setOnClickListener {
            prefs.dockIconStyle = when (prefs.dockIconStyle) {
                DockIconStyle.MONOCHROME -> DockIconStyle.SOFT_TINT
                DockIconStyle.SOFT_TINT -> DockIconStyle.MONOCHROME
            }
            populateHomeDock()
            viewModel.refreshHome()
        }

        binding.widgetSettings.dateWidgetToggle.setOnClickListener {
            prefs.showDateWidget = !prefs.showDateWidget
            populateWidgets()
            viewModel.refreshHome()
        }
        binding.widgetSettings.dateWidgetToggle.setOnLongClickListener {
            showAppList(Constants.FLAG_SET_CALENDAR_APP)
            true
        }
        binding.widgetSettings.addWidget.setOnClickListener { startAddWidgetFlow() }
        binding.widgetSettings.widgetsMonochrome.setOnClickListener {
            prefs.widgetsMonochrome = !prefs.widgetsMonochrome
            populateWidgets()
            viewModel.refreshHome()
        }
        binding.widgetSettings.widgetsFrame.setOnClickListener {
            prefs.widgetsFramed = !prefs.widgetsFramed
            populateWidgets()
            viewModel.refreshHome()
        }

        binding.smartOrderSettings.refreshCategories.setOnClickListener {
            confirmSmartOrderAction(R.string.app_groups, R.string.confirm_refresh_categories, R.string.recategorize) {
                prefs.clearAppCategoryOverrides()
                viewModel.getAppList()
                populateSmartOrdering()
                requireContext().showToast(R.string.categories_refreshed)
            }
        }
        binding.smartOrderSettings.resetLearning.setOnClickListener {
            confirmSmartOrderAction(R.string.usage_learning, R.string.confirm_reset_learning, R.string.reset) {
                prefs.clearUsageLearning()
                viewModel.getAppList()
                populateSmartOrdering()
                requireContext().showToast(R.string.learning_reset)
            }
        }
        binding.smartOrderSettings.pinnedGroups.setOnClickListener { showPinnedGroupsChooser() }
        binding.smartOrderSettings.hiddenFromBrowse.setOnClickListener { showVisibilityEditor() }
        binding.webLinkSettings.addWebLink.setOnClickListener { editWebLink(null) }

        binding.textSizeMinus.setOnClickListener(this)
        binding.textSizePlus.setOnClickListener(this)

        binding.alignment.setOnLongClickListener(this)
        binding.appThemeText.setOnLongClickListener(this)
        binding.swipeUpApp.setOnLongClickListener(this)
        binding.swipeLeftApp.setOnLongClickListener(this)
        binding.swipeRightApp.setOnLongClickListener(this)
    }

    private fun initObservers() {
        viewModel.isOlauncherDefault.observe(viewLifecycleOwner) {
            if (it) {
                binding.setLauncher.text = getString(R.string.change_default_launcher)
            }
        }
        viewModel.homeAppAlignment.observe(viewLifecycleOwner) {
            populateAlignment()
        }
        viewModel.updateSwipeApps.observe(viewLifecycleOwner) {
            populateSwipeApps()
        }
        viewModel.refreshHome.observe(viewLifecycleOwner) {
            populateHomeDock()
            populateWidgets()
        }
        viewModel.appList.observe(viewLifecycleOwner) {
            maybeOpenPendingVisibilityEditor()
        }
        viewModel.privateSpaceLocked.observe(viewLifecycleOwner) {
            maybeOpenPendingVisibilityEditor()
        }
        viewModel.privateSpaceApps.observe(viewLifecycleOwner) {
            maybeOpenPendingVisibilityEditor()
        }
    }

    // --- Home dock (0 to 4 round icon-only bottom buttons) ---

    private fun populateHomeDock() = with(binding.homeDockSettings) {
        val context = requireContext()
        val shortcuts = prefs.homeShortcuts
        dockShortcutList.removeAllViews()
        dockEmptyState.isVisible = shortcuts.isEmpty()
        addDockButton.isVisible = shortcuts.size < HomeShortcut.MAX_COUNT

        dockIconStyle.text = getString(
            when (prefs.dockIconStyle) {
                DockIconStyle.MONOCHROME -> R.string.dock_icon_style_monochrome
                DockIconStyle.SOFT_TINT -> R.string.dock_icon_style_soft_tint
            }
        )
        dockIconStyle.describeAs(R.string.dock_icon_style)

        val density = resources.displayMetrics.density
        val iconSize = (40 * density).toInt()
        val glyphPad = (10 * density).toInt()
        val appIconPad = (7 * density).toInt()
        val rowPadV = (8 * density).toInt()
        val faded = context.getColorFromAttr(R.attr.primaryColorTrans50)
        val primary = context.getColorFromAttr(R.attr.primaryColor)

        shortcuts.forEach { shortcut ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = (56 * density).toInt()
                setPadding(0, rowPadV, 0, rowPadV)
                setBackgroundResource(android.R.drawable.list_selector_background)
                isClickable = true
                isFocusable = true
                setOnClickListener { editDockShortcut(shortcut) }
            }

            val iconView = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(iconSize, iconSize)
                setBackgroundResource(R.drawable.bg_quick_action)
                clipToOutline = true
                scaleType = ImageView.ScaleType.FIT_CENTER
                alpha = if (shortcut.isBound) 1f else 0.5f
                DockIconLoader.bind(this, shortcut, prefs.dockIconStyle, glyphPad, appIconPad)
            }
            row.addView(iconView)

            val name = shortcut.label.ifBlank { shortcut.glyph.label }
            val subtitle = when (shortcut.kind) {
                ShortcutKind.APP_DRAWER -> getString(R.string.dock_type_drawer)
                ShortcutKind.APP -> if (shortcut.isBound) getString(R.string.dock_type_app) else getString(R.string.dock_unbound)
                ShortcutKind.PINNED_SHORTCUT -> getString(R.string.dock_type_shortcut)
                ShortcutKind.WEB_LINK -> "${getString(R.string.dock_type_web)} · ${WebLink.shortAddress(shortcut.url)}"
                ShortcutKind.SSH_LINK -> "${getString(R.string.dock_type_ssh)} · ${HomeShortcut.shortSshLabel(shortcut.url)}"
            }
            val text = SpannableStringBuilder(name).apply {
                val start = length
                append("  ").append(subtitle)
                setSpan(ForegroundColorSpan(faded), start, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(RelativeSizeSpan(0.82f), start, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

            row.addView(TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = (14 * density).toInt()
                }
                setTextAppearance(R.style.TextSmall)
                setTextColor(primary)
                this.text = text
                ellipsize = TextUtils.TruncateAt.END
                maxLines = 1
            })
            row.contentDescription = "$name, $subtitle"
            dockShortcutList.addView(row)
        }
    }

    private fun editDockShortcut(shortcut: HomeShortcut?) {
        DockShortcutEditor.show(
            context = requireContext(),
            prefs = prefs,
            existing = shortcut,
            onPickApp = { draft, customIcon ->
                val persistedDraft = draft.copy(kind = ShortcutKind.APP, url = "")
                viewModel.pendingDockDraft = persistedDraft
                viewModel.pendingDockCustomIcon = customIcon
                showAppList(Constants.FLAG_SET_DOCK_SHORTCUT) {
                    putString(Constants.Key.DOCK_DRAFT_JSON, HomeShortcut.toJson(listOf(persistedDraft)))
                    putBoolean(Constants.Key.DOCK_CUSTOM_ICON, customIcon)
                }
            },
            onSaved = {
                if (_binding != null) populateHomeDock()
                viewModel.refreshHome()
            },
        )
    }

    // --- Home widgets (optional Android AppWidgets in the middle canvas) ---

    private fun populateWidgets() = with(binding.widgetSettings) {
        val context = requireContext()
        val widgets = prefs.homeWidgets
        widgetList.removeAllViews()
        widgetsEmptyState.isVisible = widgets.isEmpty()
        addWidget.isVisible = widgets.size < HomeWidget.MAX_COUNT

        dateWidgetToggle.text = getString(if (prefs.showDateWidget) R.string.on else R.string.off)
        dateWidgetToggle.describeAs(R.string.date_widget)

        widgetsMonochrome.text = getString(if (prefs.widgetsMonochrome) R.string.on else R.string.off)
        widgetsMonochrome.describeAs(R.string.widgets_monochrome)

        widgetsFrame.text = getString(
            if (prefs.widgetsFramed) R.string.widgets_frame_hairline else R.string.widgets_frame_none
        )
        widgetsFrame.describeAs(R.string.widgets_frame)

        val density = resources.displayMetrics.density
        val pad = (8 * density).toInt()
        val faded = context.getColorFromAttr(R.attr.primaryColorTrans50)
        val primary = context.getColorFromAttr(R.attr.primaryColor)

        widgets.forEach { widget ->
            val heightLabel = getString(WidgetHeight.nearest(widget.heightDp).labelRes)
            val name = widget.label.ifBlank { getString(R.string.home_widgets) }
            val text = SpannableStringBuilder(name).apply {
                val start = length
                append("  ").append(heightLabel)
                setSpan(ForegroundColorSpan(faded), start, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(RelativeSizeSpan(0.82f), start, length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            widgetList.addView(TextView(context).apply {
                setTextAppearance(R.style.TextSmall)
                setTextColor(primary)
                this.text = text
                ellipsize = TextUtils.TruncateAt.END
                maxLines = 1
                minHeight = (48 * density).toInt()
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, pad, pad, pad)
                setBackgroundResource(android.R.drawable.list_selector_background)
                contentDescription = "$name, $heightLabel"
                setOnClickListener { showWidgetActionsDialog(widget) }
            })
        }
    }

    private fun startAddWidgetFlow() {
        val context = requireContext()
        if (prefs.homeWidgets.size >= HomeWidget.MAX_COUNT) {
            context.showToast(R.string.widget_max_reached)
            return
        }
        WidgetPickerDialog.show(context) { provider ->
            bindSelectedWidget(provider)
        }
    }

    private fun bindSelectedWidget(provider: AppWidgetProviderInfo) {
        val context = requireContext()
        val manager = AppWidgetManager.getInstance(context)
        if (manager == null) {
            context.showToast(R.string.pin_widget_failed)
            return
        }
        val widgetId = HomeWidgetHost.get(context).allocateAppWidgetId()
        viewModel.pendingWidgetId = widgetId
        viewModel.pendingWidgetProvider = provider

        val allowed = try {
            manager.bindAppWidgetIdIfAllowed(widgetId, provider.profile, provider.provider, null)
        } catch (_: Exception) {
            false
        }
        if (allowed) {
            finishOrConfigureWidget(widgetId, provider)
        } else {
            val bindIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, provider.profile)
            }
            viewModel.isWidgetBinding = true
            try {
                bindWidgetLauncher.launch(bindIntent)
            } catch (_: Exception) {
                viewModel.cancelPendingWidget(context)
                context.showToast(R.string.pin_widget_failed)
            }
        }
    }

    private fun finishOrConfigureWidget(widgetId: Int, provider: AppWidgetProviderInfo) {
        val context = requireContext()
        val needsConfigure = provider.configure != null &&
            (provider.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_CONFIGURATION_OPTIONAL) == 0
        if (needsConfigure) {
            viewModel.isWidgetBinding = true
            try {
                // Launch through AppWidgetHost so work-profile providers run in their own profile.
                HomeWidgetHost.get(context).startAppWidgetConfigureActivityForResult(
                    requireActivity(),
                    widgetId,
                    0,
                    MainActivity.REQUEST_ADD_WIDGET_CONFIGURE,
                    null,
                )
            } catch (_: Exception) {
                viewModel.cancelPendingWidget(context)
                context.showToast(R.string.pin_widget_failed)
            }
        } else {
            viewModel.commitPendingWidget(context)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (::viewModel.isInitialized && viewModel.pendingWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            outState.putInt(STATE_PENDING_WIDGET_ID, viewModel.pendingWidgetId)
            viewModel.pendingWidgetProvider?.let { outState.putParcelable(STATE_PENDING_WIDGET_PROVIDER, it) }
        }
    }

    private fun showWidgetActionsDialog(widget: HomeWidget) {
        val context = requireContext()
        val all = prefs.homeWidgets
        val idx = all.indexOfFirst { it.appWidgetId == widget.appWidgetId }
        val actions = mutableListOf<Pair<String, () -> Unit>>()

        actions += getString(R.string.widget_resize) to { showWidgetResizeDialog(widget) }
        if (idx > 0) {
            actions += getString(R.string.widget_move_up) to {
                prefs.moveHomeWidget(widget.appWidgetId, -1)
                populateWidgets()
                viewModel.refreshHome()
            }
        }
        if (idx in 0 until all.lastIndex) {
            actions += getString(R.string.widget_move_down) to {
                prefs.moveHomeWidget(widget.appWidgetId, 1)
                populateWidgets()
                viewModel.refreshHome()
            }
        }
        val info = AppWidgetManager.getInstance(context)?.getAppWidgetInfo(widget.appWidgetId)
        val reconfigurable = info?.configure != null &&
            (info.widgetFeatures and AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
        if (reconfigurable) {
            actions += getString(R.string.widget_reconfigure) to {
                try {
                    viewModel.isWidgetBinding = true
                    HomeWidgetHost.get(context).startAppWidgetConfigureActivityForResult(
                        requireActivity(),
                        widget.appWidgetId,
                        0,
                        MainActivity.REQUEST_RECONFIGURE_WIDGET,
                        null,
                    )
                } catch (_: Exception) {
                    viewModel.isWidgetBinding = false
                }
            }
        }
        actions += getString(R.string.remove) to {
            HomeWidgetHost.deleteWidgetId(context, widget.appWidgetId)
            prefs.removeHomeWidget(widget.appWidgetId)
            populateWidgets()
            viewModel.refreshHome()
            context.showToast(R.string.widget_removed)
        }

        AlertDialog.Builder(context)
            .setTitle(widget.label.ifBlank { getString(R.string.home_widgets) })
            .setItems(actions.map { it.first }.toTypedArray()) { _, which ->
                actions[which].second.invoke()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun showWidgetResizeDialog(widget: HomeWidget) {
        val context = requireContext()
        val presets = WidgetHeight.entries
        val checked = presets.indexOf(WidgetHeight.nearest(widget.heightDp))
        AlertDialog.Builder(context)
            .setTitle(R.string.widget_resize)
            .setSingleChoiceItems(
                presets.map { getString(it.labelRes) }.toTypedArray(),
                checked,
            ) { dialog, which ->
                prefs.saveHomeWidget(widget.copy(heightDp = presets[which].heightDp))
                populateWidgets()
                viewModel.refreshHome()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    // --- Gestures (including Apps & search option) ---

    private fun showAppListIfEnabled(flag: Int) {
        if ((flag == Constants.FLAG_SET_SWIPE_UP_APP) and !prefs.swipeUpEnabled) {
            requireContext().showToast(getString(R.string.long_press_to_enable))
            return
        }
        if ((flag == Constants.FLAG_SET_SWIPE_LEFT_APP) and !prefs.swipeLeftEnabled) {
            requireContext().showToast(getString(R.string.long_press_to_enable))
            return
        }
        if ((flag == Constants.FLAG_SET_SWIPE_RIGHT_APP) and !prefs.swipeRightEnabled) {
            requireContext().showToast(getString(R.string.long_press_to_enable))
            return
        }
        showAppList(flag)
    }

    private fun toggleSwipeUp() {
        prefs.swipeUpEnabled = !prefs.swipeUpEnabled
        showSwipeAppState(binding.swipeUpApp, prefs.swipeUpEnabled)
        requireContext().showToast(
            getString(if (prefs.swipeUpEnabled) R.string.swipe_up_app_enabled else R.string.swipe_up_app_disabled)
        )
    }

    private fun toggleSwipeLeft() {
        prefs.swipeLeftEnabled = !prefs.swipeLeftEnabled
        showSwipeAppState(binding.swipeLeftApp, prefs.swipeLeftEnabled)
        requireContext().showToast(
            getString(if (prefs.swipeLeftEnabled) R.string.swipe_left_app_enabled else R.string.swipe_left_app_disabled)
        )
    }

    private fun toggleSwipeRight() {
        prefs.swipeRightEnabled = !prefs.swipeRightEnabled
        showSwipeAppState(binding.swipeRightApp, prefs.swipeRightEnabled)
        requireContext().showToast(
            getString(if (prefs.swipeRightEnabled) R.string.swipe_right_app_enabled else R.string.swipe_right_app_disabled)
        )
    }

    private fun showSwipeAppState(view: TextView, enabled: Boolean) {
        view.setTextColor(
            requireContext().getColorFromAttr(if (enabled) R.attr.primaryColor else R.attr.primaryColorTrans50)
        )
        describeSwipeAppState(view, enabled)
    }

    private fun describeSwipeAppState(view: TextView, enabled: Boolean) {
        ViewCompat.setStateDescription(view, getString(if (enabled) R.string.enabled else R.string.disabled))
    }

    private fun TextView.describeAs(@StringRes label: Int) {
        contentDescription = getString(R.string.setting_value, getString(label), text)
    }

    private fun toggleDateBold() {
        prefs.dateBold = !prefs.dateBold
        populateDateBold()
        viewModel.refreshHome()
    }

    private fun showQuickGuide() {
        val off = getString(R.string.guide_gesture_off)
        val swipeDown = getString(
            if (prefs.swipeDownAction == Constants.SwipeDownAction.SEARCH) R.string.search
            else R.string.notifications
        )
        val swipeUp = if (prefs.swipeUpEnabled) prefs.appNameSwipeUp.ifBlank { getString(R.string.none) } else off
        val none = getString(R.string.none)
        val swipeLeft = if (prefs.swipeLeftEnabled) prefs.appNameSwipeLeft.ifBlank { none } else off
        val swipeRight = if (prefs.swipeRightEnabled) prefs.appNameSwipeRight.ifBlank { none } else off
        val guide = SpannableStringBuilder()
        fun heading(res: Int) {
            if (guide.isNotEmpty()) guide.append("\n\n")
            val start = guide.length
            guide.append(getString(res))
            guide.setSpan(StyleSpan(Typeface.BOLD), start, guide.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            guide.setSpan(RelativeSizeSpan(1.15f), start, guide.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        fun line(text: String) {
            guide.append("\n")
            val start = guide.length
            guide.append(text)
            guide.setSpan(BulletSpan(16), start, guide.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        heading(R.string.guide_home_heading)
        line(getString(R.string.guide_search_apps))
        line(getString(R.string.guide_swipe_up, swipeUp))
        line(getString(R.string.guide_long_press))
        line(getString(R.string.guide_swipe_down, swipeDown))
        line(getString(R.string.guide_swipe_left, swipeLeft))
        line(getString(R.string.guide_swipe_right, swipeRight))
        line(getString(R.string.guide_date))
        line(getString(R.string.guide_key))
        line(getString(R.string.guide_widgets))
        line(getString(R.string.guide_search))
        heading(R.string.guide_drawer_heading)
        line(getString(R.string.guide_type))
        line(getString(R.string.guide_enter))
        line(getString(R.string.guide_app_menu))
        line(getString(R.string.guide_categories))
        line(getString(R.string.guide_close_drawer))
        heading(R.string.guide_faq_heading)
        fun question(q: Int, a: Int) {
            guide.append("\n\n")
            val start = guide.length
            guide.append(getString(q))
            guide.setSpan(StyleSpan(Typeface.BOLD), start, guide.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            guide.append("\n").append(getString(a))
        }
        question(R.string.faq_old_launcher_q, R.string.faq_old_launcher_a)
        question(R.string.faq_icons_q, R.string.faq_icons_a)
        question(R.string.faq_wrong_group_q, R.string.faq_wrong_group_a)
        question(R.string.faq_order_q, R.string.faq_order_a)
        question(R.string.faq_fewer_apps_q, R.string.faq_fewer_apps_a)
        question(R.string.faq_web_links_q, R.string.faq_web_links_a)
        question(R.string.faq_online_q, R.string.faq_online_a)
        question(R.string.faq_feedback_q, R.string.faq_feedback_a)

        AlertDialog.Builder(requireContext())
            .setTitle(R.string.how_it_works_title)
            .setMessage(guide)
            .setPositiveButton(R.string.got_it, null)
            .setNeutralButton(R.string.show_tips_again) { _, _ ->
                prefs.resetTips()
                requireContext().showToast(R.string.tips_reset)
            }
            .show()
    }

    private fun populateSearchEngine() {
        binding.searchEngine.text = prefs.searchEngine.displayName(requireContext())
        binding.searchEngine.describeAs(R.string.search_engine)
    }

    private fun showSearchEngineChooser() {
        val engines = SearchEngine.entries
        val checked = engines.indexOf(prefs.searchEngine)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.search_engine)
            .setSingleChoiceItems(engines.map { it.displayName(requireContext()) }.toTypedArray(), checked) { dialog, which ->
                prefs.searchEngine = engines[which]
                populateSearchEngine()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun populateAppStore() {
        val context = requireContext()
        val stores = findInstalledAppStores(context)
        val configured = findInstalledAppStoreByPackage(context, prefs.appStorePackage, stores)
        val auto = resolveAutomaticAppStore(stores)
        binding.appStore.text = when {
            configured != null -> configured.label
            auto != null -> getString(R.string.app_store_automatic_named, auto.label)
            else -> getString(R.string.automatic)
        }
        binding.appStore.describeAs(R.string.app_store)
    }

    private fun showAppStoreChooser() {
        val context = requireContext()
        val stores = findInstalledAppStores(context)
        val configured = findInstalledAppStoreByPackage(context, prefs.appStorePackage, stores)
        val auto = resolveAutomaticAppStore(stores)
        val options = buildList {
            addAll(stores)
            if (configured != null && stores.none { it.packageName == configured.packageName }) {
                add(configured)
            }
        }
        val autoLabel = if (auto != null) {
            getString(R.string.app_store_automatic_named, auto.label)
        } else {
            getString(R.string.automatic)
        }
        val labels = arrayOf(autoLabel) + options.map { it.label }.toTypedArray()
        val checked = if (configured == null) {
            0
        } else {
            options.indexOfFirst { it.packageName == configured.packageName }
                .let { if (it >= 0) it + 1 else 0 }
        }
        AlertDialog.Builder(context)
            .setTitle(R.string.app_store)
            .setSingleChoiceItems(labels, checked) { dialog, which ->
                prefs.appStorePackage = if (which == 0) "" else options[which - 1].packageName
                populateAppStore()
                dialog.dismiss()
            }
            .setNeutralButton(R.string.choose_another_app) { dialog, _ ->
                dialog.dismiss()
                showAppList(Constants.FLAG_SET_APP_STORE)
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun populateDateBold() {
        binding.dateBold.text = getString(if (prefs.dateBold) R.string.on else R.string.off)
        binding.dateBold.describeAs(R.string.bold_date)
    }

    private fun confirmSmartOrderAction(titleRes: Int, messageRes: Int, actionRes: Int, action: () -> Unit) {
        AlertDialog.Builder(requireContext())
            .setTitle(titleRes)
            .setMessage(messageRes)
            .setPositiveButton(actionRes) { dialog, _ ->
                action()
                dialog.dismiss()
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private var pendingTextSizeScale: Float = -1f

    private fun adjustTextSizePreview(delta: Float) {
        val maxScale = if (isTablet(requireContext())) 2.0f else 1.5f
        val current = if (pendingTextSizeScale > 0) pendingTextSizeScale else prefs.textSizeScale
        val newScale = Math.round((current + delta) * 10f) / 10f
        val clamped = newScale.coerceIn(0.5f, maxScale)
        if (clamped == current) return
        pendingTextSizeScale = clamped
        val formatted = String.format(Locale.getDefault(), "%.1f", clamped)
        binding.textSizeValue.text = formatted
        binding.textSizeValue.describeAs(R.string.text_size)
        binding.textSizeCurrent.text = formatted
    }

    private fun applyTextSizeScale() {
        if (pendingTextSizeScale < 0 || prefs.textSizeScale == pendingTextSizeScale) {
            pendingTextSizeScale = -1f
            return
        }
        prefs.textSizeScale = pendingTextSizeScale
        pendingTextSizeScale = -1f
        requireActivity().recreate()
    }

    private fun updateTheme(appTheme: Int) {
        if (AppCompatDelegate.getDefaultNightMode() == appTheme) return
        prefs.appTheme = appTheme
        populateAppThemeText(appTheme)
        setAppTheme(appTheme)
    }

    private fun setAppTheme(theme: Int) {
        if (AppCompatDelegate.getDefaultNightMode() == theme) return
        requireActivity().recreate()
    }

    private fun populateAppThemeText(appTheme: Int = prefs.appTheme) {
        when (appTheme) {
            AppCompatDelegate.MODE_NIGHT_YES -> binding.appThemeText.text = getString(R.string.dark)
            AppCompatDelegate.MODE_NIGHT_NO -> binding.appThemeText.text = getString(R.string.light)
            else -> binding.appThemeText.text = getString(R.string.system_default)
        }
        binding.appThemeText.describeAs(R.string.theme_mode)
    }

    private fun populateTextSize() {
        val formatted = String.format(Locale.getDefault(), "%.1f", prefs.textSizeScale)
        binding.textSizeValue.text = formatted
        binding.textSizeValue.describeAs(R.string.text_size)
        binding.textSizeCurrent.text = formatted
    }

    private fun populateWebLinks() = with(binding.webLinkSettings) {
        webLinkList.removeAllViews()
        val padding = (8 * resources.displayMetrics.density).toInt()
        val faded = requireContext().getColorFromAttr(R.attr.primaryColorTrans50)
        prefs.webLinks.forEach { link ->
            val name = link.displayLabel
            val address = WebLink.shortAddress(link.url)
            val text = SpannableStringBuilder(name)
            if (!address.equals(name, ignoreCase = true)) {
                val start = text.length
                text.append("  ").append(address)
                text.setSpan(ForegroundColorSpan(faded), start, text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
                text.setSpan(RelativeSizeSpan(0.85f), start, text.length, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            webLinkList.addView(TextView(requireContext()).apply {
                setTextAppearance(R.style.TextSmall)
                setTextColor(requireContext().getColorFromAttr(R.attr.primaryColor))
                this.text = text
                ellipsize = TextUtils.TruncateAt.END
                maxLines = 1
                minHeight = (48 * resources.displayMetrics.density).toInt()
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, padding, padding, padding)
                contentDescription = getString(R.string.edit_web_link_named, name)
                setOnClickListener { editWebLink(link) }
            })
        }
    }

    private fun editWebLink(link: WebLink?) {
        WebLinkEditor.show(requireContext(), prefs, link) {
            if (_binding != null) {
                populateWebLinks()
                populateSmartOrdering()
            }
            viewModel.getAppList()
        }
    }

    private fun populateSmartOrdering() = with(binding.smartOrderSettings) {
        val pinned = prefs.pinnedCategories
        pinnedGroups.text = when {
            pinned.isEmpty() -> getString(R.string.none)
            pinned.size == 1 -> pinned.first().displayName
            else -> getString(R.string.pinned_count, pinned.size)
        }
        pinnedGroups.describeAs(R.string.pinned_groups)
        val hiddenCount = prefs.searchOnlyApps.size
        hiddenFromBrowse.text = if (hiddenCount == 0) getString(R.string.none)
        else getString(R.string.hidden_count, hiddenCount)
        hiddenFromBrowse.describeAs(R.string.hidden_from_browse)
        refreshCategories.describeAs(R.string.app_groups)
        resetLearning.describeAs(R.string.usage_learning)
        val preview = SpannableStringBuilder(getString(R.string.up_next_label)).append(' ')
        SmartOrder.currentOrder(prefs)
            .filterNot { it in pinned }
            .take(3)
            .forEachIndexed { index, category ->
                if (index > 0) preview.append("  ·  ")
                val start = preview.length
                preview.append(category.displayName)
                preview.setSpan(
                    ForegroundColorSpan(category.colorFor(requireContext())),
                    start,
                    preview.length,
                    Spannable.SPAN_EXCLUSIVE_EXCLUSIVE,
                )
            }
        topGroups.text = preview
    }

    private fun showPinnedGroupsChooser() {
        val categories = AppCategory.entries
        val pinned = prefs.pinnedCategories.toMutableList()
        val adapter = object : ArrayAdapter<AppCategory>(
            requireContext(),
            android.R.layout.simple_list_item_1,
            categories,
        ) {
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val view = super.getView(position, convertView, parent)
                val category = categories[position]
                val index = pinned.indexOf(category)
                (view as TextView).text =
                    if (index >= 0) getString(R.string.pinned_group_order, index + 1, category.displayName)
                    else category.displayName
                view.alpha = if (index >= 0) 1f else 0.5f
                ViewCompat.setStateDescription(
                    view,
                    getString(if (index >= 0) R.string.pinned else R.string.not_pinned),
                )
                return view
            }
        }
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle(R.string.pin_groups_in_order)
            .setAdapter(adapter, null)
            .setPositiveButton(R.string.done) { d, _ ->
                prefs.pinnedCategories = pinned
                d.dismiss()
                populateSmartOrdering()
                viewModel.getAppList()
            }
            .setNegativeButton(R.string.close, null)
            .create()
        dialog.listView.setOnItemClickListener { _, _, position, _ ->
            val category = categories[position]
            if (!pinned.remove(category)) pinned.add(category)
            adapter.notifyDataSetChanged()
        }
        dialog.show()
    }

    private fun showVisibilityEditor() {
        pendingVisibilityEditor = true
        if (viewModel.appList.value == null) viewModel.getAppList()
        else if (viewModel.privateSpaceLocked.value == null) viewModel.getPrivateSpaceAppList()
        maybeOpenPendingVisibilityEditor()
    }

    private fun maybeOpenPendingVisibilityEditor() {
        if (!pendingVisibilityEditor || _binding == null) return
        val loadedApps = viewModel.appList.value ?: return
        val locked = viewModel.privateSpaceLocked.value ?: return
        val privateApps = if (!locked) viewModel.privateSpaceApps.value ?: return else emptyList()
        pendingVisibilityEditor = false
        VisibilityEditor.show(requireContext(), prefs, loadedApps + privateApps) {
            if (_binding != null) populateSmartOrdering()
            viewModel.getAppList()
        }
    }

    private fun populateAlignment() {
        when (prefs.homeAlignment) {
            Gravity.START -> binding.alignment.text = getString(R.string.left)
            Gravity.CENTER -> binding.alignment.text = getString(R.string.center)
            Gravity.END -> binding.alignment.text = getString(R.string.right)
        }
        binding.alignment.describeAs(R.string.home_layout_alignment)
    }

    private fun populateSwipeDownAction() {
        binding.swipeDownAction.text = when (prefs.swipeDownAction) {
            Constants.SwipeDownAction.NOTIFICATIONS -> getString(R.string.notifications)
            else -> getString(R.string.search)
        }
        binding.swipeDownAction.describeAs(R.string.swipe_down_for)
    }

    private fun updateSwipeDownAction(swipeDownFor: Int) {
        if (prefs.swipeDownAction == swipeDownFor) return
        prefs.swipeDownAction = swipeDownFor
        populateSwipeDownAction()
    }

    private fun populateSwipeApps() {
        binding.swipeUpApp.text = prefs.appNameSwipeUp.ifBlank { getString(R.string.none) }
        binding.swipeUpApp.describeAs(R.string.swipe_up_app)
        if (!prefs.swipeUpEnabled) showSwipeAppState(binding.swipeUpApp, false)
        else describeSwipeAppState(binding.swipeUpApp, true)
        binding.swipeLeftApp.text = prefs.appNameSwipeLeft.ifBlank { getString(R.string.none) }
        binding.swipeRightApp.text = prefs.appNameSwipeRight.ifBlank { getString(R.string.none) }
        binding.swipeLeftApp.describeAs(R.string.swipe_left_app)
        binding.swipeRightApp.describeAs(R.string.swipe_right_app)
        if (!prefs.swipeLeftEnabled) showSwipeAppState(binding.swipeLeftApp, false)
        else describeSwipeAppState(binding.swipeLeftApp, true)
        if (!prefs.swipeRightEnabled) showSwipeAppState(binding.swipeRightApp, false)
        else describeSwipeAppState(binding.swipeRightApp, true)
    }

    private fun showAppList(flag: Int, extraArgs: (Bundle.() -> Unit)? = null) {
        val args = Bundle().apply {
            putInt(Constants.Key.FLAG, flag)
            extraArgs?.invoke(this)
        }
        if (navigateFromSettings(R.id.action_settingsFragment_to_appListFragment, args))
            viewModel.getAppList()
    }

    private fun navigateFromSettings(actionId: Int, args: Bundle? = null): Boolean {
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.settingsFragment) return false
        navController.navigate(actionId, args)
        return true
    }

    override fun onDestroyView() {
        super.onDestroyView()
        pendingVisibilityEditor = false
        _binding = null
    }
}

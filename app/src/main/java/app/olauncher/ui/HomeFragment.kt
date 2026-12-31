package app.olauncher.ui

import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Bundle
import android.os.SystemClock
import android.text.InputType
import android.view.InputDevice
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.animation.DecelerateInterpolator
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.core.view.isInvisible
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.RecyclerView
import app.olauncher.MainViewModel
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.AppModel
import app.olauncher.data.Constants
import app.olauncher.data.DockSize
import app.olauncher.data.DockSpacing
import app.olauncher.data.HomeShortcut
import app.olauncher.data.HomeWidget
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.data.WidgetHeight
import app.olauncher.databinding.FragmentHomeBinding
import app.olauncher.helper.BlauncherWidgetHostView
import app.olauncher.helper.CustomSvgIcons
import app.olauncher.helper.DockIconLoader
import app.olauncher.helper.HomeWidgetHost
import app.olauncher.helper.Onboarding
import app.olauncher.helper.Tip
import app.olauncher.helper.Typefaces
import app.olauncher.helper.detectPasswordManager
import app.olauncher.helper.expandNotificationDrawer
import app.olauncher.helper.getUserHandleFromString
import app.olauncher.helper.hideKeyboard
import app.olauncher.helper.isPackageInstalled
import app.olauncher.helper.isProfileAvailable
import app.olauncher.helper.openCalendar
import app.olauncher.helper.openSshLink
import app.olauncher.helper.openWebLink
import app.olauncher.helper.sendSearch
import app.olauncher.helper.showToast
import app.olauncher.listener.OnSwipeTouchListener
import app.olauncher.listener.ViewSwipeTouchListener
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

/**
 * The home screen and the app drawer, as one surface. At rest it is the date on top, an open
 * middle canvas (blank by default, or optionally holding up to three Android widgets), and 0 to 4
 * optional round icon-only dock buttons along the bottom.
 *
 * Tapping the Apps & search dock button (or typing on a keyboard, scrolling the mouse wheel, or
 * swiping a gesture bound to Apps & search) lifts the app drawer sheet with the combo app/web
 * search bar at the top and smart-ordered app categories below it, while Home fades away.
 */
class HomeFragment : Fragment(), View.OnClickListener, View.OnLongClickListener {

    private companion object {
        const val MAX_KEYBOARD_ATTEMPTS = 3
        const val KEYBOARD_RETRY_DELAY_MS = 120L
        const val SHEET_ANIMATION_MS = 280L
        const val FLING_DP_PER_SECOND = 400f
        const val KEY_SHEET_OPEN = "sheet_open"
        /** A second tap this soon after opening an app is the same tap, not a new launch. */
        const val LAUNCH_DEBOUNCE_MS = 600L
        /** What is left of the other dock buttons while a folder is open. */
        const val FOLDER_OPEN_FADE = 0.4f
        const val LARGE_DOCK_BUTTON_DP = 96
    }

    private lateinit var prefs: Prefs
    private lateinit var viewModel: MainViewModel
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private var coachAnimator: ObjectAnimator? = null
    private val accessibilityActionIds = mutableListOf<Int>()
    private lateinit var drawerList: AppDrawerList

    /** Cached host views per appWidgetId so resume does not needlessly re-inflate live widgets. */
    private val widgetViews = mutableMapOf<Int, BlauncherWidgetHostView>()
    private var renderedWidgetSignature: String = ""
    private var renderedDockSignature: String = ""
    private var lastDockWidthPx: Int = 0
    private var pendingSvgImportCallback: ((CustomSvgIcons.CustomIcon) -> Unit)? = null

    private val importSvgLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        viewModel.isWidgetBinding = false
        val callback = pendingSvgImportCallback
        pendingSvgImportCallback = null
        val ctx = context ?: return@registerForActivityResult
        if (uri == null) return@registerForActivityResult
        val imported = CustomSvgIcons.importFromUri(ctx, uri)
        if (imported == null) {
            ctx.showToast(R.string.dock_custom_svg_invalid)
        } else {
            ctx.showToast(getString(R.string.dock_custom_svg_imported, imported.label))
            callback?.invoke(imported)
        }
    }

    /** How far the sheet is lifted: 0 at rest on Home, 1 fully open. */
    private var sheetProgress = 0f
    private var dragStartProgress = 0f
    private var sheetAnimator: ValueAnimator? = null
    private var sheetTarget = 0f
    private var lastLaunchAt = 0L
    private var folderPopup: HomeFolderPopup? = null
    private lateinit var parentGate: ParentGate
    private var parkedDraft = ""

    /** Back puts the sheet away; while it is down, the activity's own callback swallows back. */
    private val closeSheetOnBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = closeSheet()
    }

    private val closeFolderOnBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            folderPopup?.close()
        }
    }

    /** Back also ends resizing a widget. */
    private val finishResizeOnBack = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() = finishWidgetResize()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        prefs = Prefs(requireContext())
        viewModel = activity?.run {
            ViewModelProvider(this)[MainViewModel::class.java]
        } ?: throw Exception("Invalid Activity")

        parentGate = ParentGate(requireContext(), viewModel.parentGateLimiter)

        initObservers()
        initSwipeTouchListener()
        initPointerAndKeyInput()
        initClickListeners()
        // The sheet first: the search bar's text watcher filters its list.
        initSheet(savedInstanceState?.getBoolean(KEY_SHEET_OPEN) == true)
        initSearchBar()
        initCoachCard()
        binding.homeDock.addOnLayoutChangeListener { v, left, _, right, _, _, _, _, _ ->
            val width = right - left
            if (width > 0 && width != lastDockWidthPx && _binding != null) {
                lastDockWidthPx = width
                v.post { if (_binding != null) populateHomeDock() }
            }
        }
        folderPopup = HomeFolderPopup(
            layer = binding.folderLayer,
            view = binding.homeFolder,
            dock = binding.homeDock,
            behind = listOf(binding.date, binding.widgetScroll, binding.bottomPrompts),
        ) { open ->
            closeFolderOnBack.isEnabled = open
            if (_binding != null) markFolderButtons()
        }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, closeFolderOnBack)
        // Posted, as a view must not change its children while it is being laid out.
        binding.homeContent.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
            v.post { if (_binding != null) refreshFolder() }
        }
    }

    override fun onResume() {
        super.onResume()
        populateHomeScreen()
        restoreSearchDraft()
        // Apps may have been installed, removed or paused while Home was away; an open sheet
        // has to follow, even though it never closed.
        // Dock folders need the list too, ready for a tap and with what was opened since on top.
        if (sheetProgress > 0f || prefs.homeShortcuts.any { it.folder != null }) viewModel.getAppList()
        populateCoachCard()
        updateAccessibilityActions()
        viewModel.isOlauncherDefault()
        showStatusBar()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // Rotating, folding or resizing keeps the sheet where it was.
        outState.putBoolean(KEY_SHEET_OPEN, sheetProgress > 0.5f)
    }

    override fun onPause() {
        super.onPause()
        saveSearchDraft()
        finishWidgetResize()
        folderPopup?.close(animate = false)
        parentGate.dismiss()
        _binding?.searchInput?.hideKeyboard()
        stopCoachAnimation()
    }

    override fun onClick(view: View) {
        when (view.id) {
            R.id.date -> {
                prefs.learnTip(Tip.HOME_SHORTCUTS)
                openCalendarApp()
            }

            R.id.setDefaultLauncher -> viewModel.resetLauncherLiveData.call()
            R.id.coachCard -> when (Onboarding.nextHomeTip(prefs.learnedTips)) {
                Tip.OPEN_DRAWER -> focusSearch()
                Tip.OPEN_SETTINGS -> openSettings()
                Tip.HOME_SHORTCUTS -> {
                    prefs.learnTip(Tip.HOME_SHORTCUTS)
                    populateCoachCard()
                }

                else -> populateCoachCard()
            }
        }
    }

    private fun openCalendarApp() {
        if (prefs.calendarAppPackage.isBlank())
            openCalendar(requireContext())
        else
            launchApp(
                "Calendar",
                prefs.calendarAppPackage,
                prefs.calendarAppClassName,
                prefs.calendarAppUser
            )
    }

    override fun onLongClick(view: View): Boolean {
        when (view.id) {
            R.id.date -> unlockSettings {
                if (openPicker(Constants.FLAG_SET_CALENDAR_APP)) {
                    prefs.learnTip(Tip.HOME_SHORTCUTS)
                    prefs.calendarAppPackage = ""
                    prefs.calendarAppClassName = ""
                    prefs.calendarAppUser = ""
                }
            }

            // Holding the card is holding the empty screen it floats on.
            R.id.coachCard -> openSettings()

            R.id.setDefaultLauncher -> {
                prefs.hideSetDefaultLauncher = true
                binding.setDefaultLauncher.visibility = View.GONE
                if (viewModel.isOlauncherDefault.value != true) {
                    requireContext().showToast(R.string.set_as_default_launcher)
                    unlockSettings { navigateFromHome(R.id.action_mainFragment_to_settingsFragment) }
                }
            }
        }
        return true
    }

    private fun initObservers() {
        viewModel.refreshHome.observe(viewLifecycleOwner) {
            populateHomeScreen()
        }
        viewModel.appList.observe(viewLifecycleOwner) { refreshFolder() }
        viewModel.isOlauncherDefault.observe(viewLifecycleOwner) {
            binding.setDefaultLauncher.isVisible = it.not() && prefs.hideSetDefaultLauncher.not()
        }
        viewModel.closeAppSheet.observe(viewLifecycleOwner) {
            folderPopup?.close(animate = isResumed)
            closeSheet(animate = isResumed)
        }
    }

    private fun initSwipeTouchListener() {
        val context = requireContext()
        binding.mainLayout.setOnTouchListener(getSwipeGestureListener(context))
        binding.homeContent.setOnTouchListener(getSwipeGestureListener(context))
        binding.widgetArea.setOnTouchListener(getSwipeGestureListener(context))
        // Tappable views route their taps through the swipe listener so a swipe that starts
        // on them still works as a gesture.
        binding.date.setOnTouchListener(getViewSwipeTouchListener(context, binding.date))
        binding.coachCard.setOnTouchListener(getViewSwipeTouchListener(context, binding.coachCard))
    }

    /**
     * Keyboard and mouse on Home (ChromeOS, desktop windowing): the wheel opens the app sheet,
     * a right-click opens settings like a long press, a letter starts a search with that letter,
     * and up or Enter opens the sheet, while nothing else has focus.
     */
    private fun initPointerAndKeyInput() {
        binding.mainLayout.setOnGenericMotionListener { _, event ->
            if (event.actionMasked == MotionEvent.ACTION_SCROLL &&
                event.isFromSource(InputDevice.SOURCE_CLASS_POINTER) &&
                event.getAxisValue(MotionEvent.AXIS_VSCROLL) != 0f &&
                sheetProgress == 0f
            ) {
                unlockApps { openSheet() }
                true
            } else false
        }
        binding.mainLayout.setOnContextClickListener {
            openSettings()
            true
        }
        binding.mainLayout.setOnKeyListener { _, keyCode, event ->
            val letter = keyCode in KeyEvent.KEYCODE_A..KeyEvent.KEYCODE_Z
            val opensSheet = letter ||
                    keyCode == KeyEvent.KEYCODE_DPAD_UP ||
                    keyCode == KeyEvent.KEYCODE_ENTER ||
                    keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
            if (!opensSheet || event.isCtrlPressed || event.isAltPressed || event.isMetaPressed)
                return@setOnKeyListener false
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                val typed = event.unicodeChar.takeIf { letter && it != 0 }?.toChar()?.toString().orEmpty()
                unlockApps {
                    if (letter) {
                        binding.searchInput.append(typed)
                        showSearch()
                    } else openSheet()
                }
            }
            true
        }
    }

    /**
     * TalkBack users cannot swipe on the empty space, so every Home gesture is also offered as a
     * custom action on the root. Rebuilt on resume since the gesture settings may have changed.
     */
    private fun updateAccessibilityActions() {
        val root = binding.mainLayout
        accessibilityActionIds.forEach { ViewCompat.removeAccessibilityAction(root, it) }
        accessibilityActionIds.clear()
        fun add(label: String, action: () -> Unit) {
            accessibilityActionIds += ViewCompat.addAccessibilityAction(root, label) { _, _ ->
                action()
                true
            }
        }
        add(getString(R.string.tip_open_drawer_action)) { focusSearch() }
        if (prefs.swipeUpEnabled)
            add(swipeAppLabel(prefs.appNameSwipeUp, R.string.swipe_up_app)) { openSwipeUpApp() }
        add(getString(R.string.tip_open_settings_action)) { openSettings() }
        if (prefs.swipeLeftEnabled)
            add(swipeAppLabel(prefs.appNameSwipeLeft, R.string.swipe_left_app)) { openSwipeLeftApp() }
        if (prefs.swipeRightEnabled)
            add(swipeAppLabel(prefs.appNameSwipeRight, R.string.swipe_right_app)) { openSwipeRightApp() }
        val swipeDownLabel =
            if (prefs.swipeDownAction == Constants.SwipeDownAction.SEARCH) R.string.search else R.string.notifications
        add(getString(swipeDownLabel)) { swipeDownAction() }
    }

    private fun swipeAppLabel(appName: String, fallback: Int): String =
        if (appName.isBlank()) getString(fallback) else getString(R.string.open_app_named, appName)

    private fun initClickListeners() {
        binding.setDefaultLauncher.setOnClickListener(this)
        binding.setDefaultLauncher.setOnLongClickListener(this)
        binding.date.setOnClickListener(this)
        binding.date.setOnLongClickListener(this)
        binding.coachCard.setOnClickListener(this)
        binding.coachCard.setOnLongClickListener(this)
        ViewCompat.replaceAccessibilityAction(
            binding.date, AccessibilityActionCompat.ACTION_CLICK,
            getString(R.string.open_calendar), null
        )
        ViewCompat.replaceAccessibilityAction(
            binding.date, AccessibilityActionCompat.ACTION_LONG_CLICK,
            getString(R.string.choose_calendar_app), null
        )
    }

    private fun initCoachCard() {
        binding.coachDismiss.setOnClickListener {
            prefs.learnAllTips()
            populateCoachCard()
            requireContext().showToast(R.string.tips_skipped, Toast.LENGTH_LONG)
        }
        binding.searchInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) openSheet()
        }
    }

    /** Shows the next unlearned home-screen tip, or hides the card once there is none. */
    private fun populateCoachCard() {
        val binding = _binding ?: return
        val tip = Onboarding.nextHomeTip(prefs.learnedTips)
        binding.coachCard.isVisible = tip != null
        stopCoachAnimation()
        if (tip == null) return

        val step = Onboarding.homeStep(tip)
        val total = Onboarding.homeTips.size
        binding.coachStep.text =
            getString(if (step == 1) R.string.tip_welcome_step else R.string.tip_step, step, total)
        val secondaryGlyph = prefs.homeShortcuts.firstOrNull { it.kind != ShortcutKind.APP_DRAWER }?.glyph
            ?: ShortcutGlyph.KEY
        val content = when (tip) {
            Tip.OPEN_SETTINGS -> CoachContent(
                R.drawable.ic_touch_hold, R.string.tip_open_settings_title,
                R.string.tip_open_settings_body, R.string.tip_open_settings_action,
            )

            Tip.HOME_SHORTCUTS -> CoachContent(
                secondaryGlyph.icon, R.string.tip_home_shortcuts_title,
                R.string.tip_home_shortcuts_body, R.string.got_it,
            )

            else -> CoachContent(
                R.drawable.ic_search, R.string.tip_open_drawer_title,
                R.string.tip_open_drawer_body, R.string.tip_open_drawer_action,
            )
        }
        binding.coachIcon.setImageResource(content.icon)
        binding.coachTitle.setText(content.title)
        binding.coachBody.setText(content.body)
        ViewCompat.replaceAccessibilityAction(
            binding.coachCard,
            AccessibilityActionCompat.ACTION_CLICK,
            getString(content.action),
            null,
        )
        if (isResumed && sheetProgress == 0f) startCoachAnimation()
    }

    /** What the tip card shows for one tip, and what TalkBack calls tapping it. */
    private class CoachContent(
        @param:DrawableRes val icon: Int,
        @param:StringRes val title: Int,
        @param:StringRes val body: Int,
        @param:StringRes val action: Int,
    )

    /** A slow swell on the tip's glyph, the nudge for a tap or a long-press. */
    private fun startCoachAnimation() {
        if (!ValueAnimator.areAnimatorsEnabled()) return
        coachAnimator = ObjectAnimator.ofPropertyValuesHolder(
            binding.coachIcon,
            PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 0.8f),
            PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 0.8f),
        ).apply {
            duration = 700L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            start()
        }
    }

    private fun stopCoachAnimation() {
        coachAnimator?.cancel()
        coachAnimator = null
        _binding?.coachIcon?.apply {
            scaleX = 1f
            scaleY = 1f
        }
    }

    private fun initSheet(startOpen: Boolean) {
        drawerList = AppDrawerList(
            fragment = this,
            recyclerView = binding.appList,
            viewModel = viewModel,
            prefs = prefs,
            isActive = { sheetProgress > 0f },
            onLaunch = ::launchFromSheet,
            onLeave = { closeSheet(animate = false) },
            onAppMenuOpened = ::learnAppMenuTip,
            beforeDialog = { binding.searchInput.hideKeyboard() },
            onOpenSettings = {
                closeSheet(animate = false)
                openSettings()
            },
        )
        binding.drawerTipDismiss.setOnClickListener { learnAppMenuTip() }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, closeSheetOnBack)
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, finishResizeOnBack)
        binding.appList.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                if (newState == RecyclerView.SCROLL_STATE_DRAGGING) _binding?.searchInput?.hideKeyboard()
            }
        })
        binding.sheet.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> applySheetProgress() }
        binding.mainLayout.callback = object : SheetDragLayout.Callback {
            override fun canDragSheet(x: Float, y: Float, up: Boolean): Boolean {
                val canDrag = if (up) {
                    sheetProgress > 0f && sheetProgress < 1f
                } else {
                    sheetProgress > 0f &&
                            (y < binding.sheet.top + binding.sheet.translationY + binding.appList.top ||
                                    !binding.appList.canScrollVertically(-1))
                }
                if (canDrag) {
                    sheetAnimator?.cancel()
                    dragStartProgress = sheetProgress
                    if (!up) binding.searchInput.hideKeyboard()
                }
                return canDrag
            }

            override fun onSheetDrag(dy: Float) {
                val travel = restOffset()
                if (travel > 0f) setSheetProgress(dragStartProgress - dy / travel)
            }

            override fun onSheetRelease(velocityY: Float) {
                val fling = FLING_DP_PER_SECOND * resources.displayMetrics.density
                val open = when {
                    velocityY < -fling -> true
                    velocityY > fling -> false
                    dragStartProgress < 0.5f -> sheetProgress > 0.2f
                    else -> sheetProgress > 0.8f
                }
                if (open) openSheet() else closeSheet()
            }
        }
        setSheetProgress(if (startOpen) 1f else 0f)
    }

    /** Lifts the sheet: the search bar to the top, every app category below it. */
    private fun openSheet() {
        if (_binding == null) return
        animateSheet(1f)
    }

    /** Lowers the sheet back to Home. The search text stays as a draft. */
    private fun closeSheet(animate: Boolean = true) {
        val binding = _binding ?: return
        binding.searchInput.hideKeyboard()
        if (animate) animateSheet(0f)
        else {
            sheetAnimator?.cancel()
            setSheetProgress(0f)
        }
    }

    private fun animateSheet(target: Float) {
        if (sheetAnimator?.isRunning == true && sheetTarget == target) return
        sheetAnimator?.cancel()
        sheetAnimator = null
        sheetTarget = target
        if (sheetProgress == target) return
        val distance = abs(target - sheetProgress)
        sheetAnimator = ValueAnimator.ofFloat(sheetProgress, target).apply {
            duration = (SHEET_ANIMATION_MS * distance).toLong().coerceAtLeast(120L)
            interpolator = DecelerateInterpolator(1.5f)
            addUpdateListener { setSheetProgress(it.animatedValue as Float) }
            start()
        }
    }

    /** Full travel distance of the sheet from completely off-screen at rest to fully open at top. */
    private fun restOffset(): Float {
        val binding = _binding ?: return 0f
        return binding.sheet.height.coerceAtLeast(1).toFloat()
    }

    private fun setSheetProgress(progress: Float) {
        val binding = _binding ?: return
        val old = sheetProgress
        sheetProgress = progress.coerceIn(0f, 1f)
        closeSheetOnBack.isEnabled = sheetProgress > 0f
        if (old == 0f && sheetProgress > 0f) {
            folderPopup?.close()
            viewModel.refreshAppOrder()
            viewModel.getAppList()
            stopCoachAnimation()
            binding.drawerTip.isVisible = !prefs.isTipLearned(Tip.APP_MENU)
        }
        if (old < 1f && sheetProgress == 1f) {
            prefs.learnTip(Tip.OPEN_DRAWER)
        }
        if (old > 0f && sheetProgress == 0f) {
            drawerList.reset()
            restoreParkedDraft()
            populateCoachCard()
        }
        applySheetProgress()
    }

    /** Places the sheet and cross-fades Home and the app drawer for the current [sheetProgress]. */
    private fun applySheetProgress() {
        val binding = _binding ?: return
        val progress = sheetProgress
        val travel = restOffset()
        binding.sheet.translationY = travel * (1f - progress)
        binding.sheet.alpha = (progress * 2f).coerceIn(0f, 1f)
        binding.sheet.isInvisible = progress == 0f
        binding.sheetScrim.alpha = progress

        val homeAlpha = (1f - progress * 2f).coerceAtLeast(0f)
        val appsAlpha = ((progress - 0.2f) / 0.8f).coerceIn(0f, 1f)
        binding.homeContent.alpha = homeAlpha
        binding.homeContent.isInvisible = homeAlpha == 0f
        binding.appList.alpha = appsAlpha
        binding.drawerTip.alpha = appsAlpha
        binding.appList.isInvisible = progress == 0f
    }

    private fun learnAppMenuTip() {
        prefs.learnTip(Tip.APP_MENU)
        _binding?.drawerTip?.isVisible = false
    }

    /** Runs [action], which leads to settings or changes Home, once a parent lock lets it through. */
    private fun unlockSettings(action: () -> Unit) {
        if (prefs.parentLock.coversSettings) parentGate.ask(action) else action()
    }

    /** Runs [action], which brings up the app drawer, once a parent lock lets it through. */
    private fun unlockApps(action: () -> Unit) {
        // Whoever has the drawer open already got past the lock.
        if (prefs.parentLock.coversApps && sheetProgress == 0f) parentGate.ask(action) else action()
    }

    private fun openSettings() = unlockSettings { showSettings() }

    private fun showSettings() {
        if (!navigateFromHome(R.id.action_mainFragment_to_settingsFragment)) return
        prefs.learnTip(Tip.OPEN_SETTINGS)
        viewModel.firstOpen(false)
    }

    private fun initSearchBar() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainLayout) { root, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            root.setPadding(bars.left, bars.top, bars.right, max(bars.bottom, ime.bottom))
            insets
        }
        binding.searchBar.setOnClickListener { focusSearch() }
        binding.searchIcon.setOnClickListener { focusSearch() }
        binding.searchInput.setOnClickListener { focusSearch() }
        binding.searchInput.setOnTouchListener(TapListener { focusSearch() })
        binding.searchSend.setOnClickListener { submitSearch() }
        binding.searchClear.setOnClickListener {
            binding.searchInput.text?.clear()
            prefs.searchDraft = ""
            focusSearch()
        }
        ViewCompat.setAccessibilityDelegate(binding.searchInput, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.hintText = getString(R.string.search_hint)
            }
        })
        binding.searchInput.doAfterTextChanged { text ->
            // A newer search takes the place of one [openCategory] set aside.
            if (!text.isNullOrEmpty()) parkedDraft = ""
            val hasText = !text.isNullOrBlank()
            binding.searchClear.isVisible = hasText
            binding.searchSend.isVisible = hasText
            binding.searchInput.hint = if (text.isNullOrEmpty()) getString(R.string.search_hint) else null
            drawerList.filter(text ?: "")
        }
        binding.searchInput.setRawInputType(InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
        binding.searchInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO) {
                submitSearch()
                true
            } else false
        }
        binding.searchInput.setOnKeyListener { _, keyCode, event ->
            val enter = keyCode == KeyEvent.KEYCODE_ENTER || keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
            if (!enter || event.isShiftPressed) return@setOnKeyListener false
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) submitSearch()
            true
        }
    }

    /** Opens the app drawer sheet, focuses the search composer, and raises the keyboard. */
    private fun focusSearch() = unlockApps { showSearch() }

    private fun showSearch() {
        openSheet()
        val input = binding.searchInput
        if (!input.hasFocus() && !input.requestFocus()) return
        input.setSelection(input.length())
        raiseKeyboard(attempt = 0)
    }

    private fun raiseKeyboard(attempt: Int) {
        val input = _binding?.searchInput ?: return
        if (!input.hasFocus()) return
        input.post {
            val current = _binding?.searchInput ?: return@post
            if (!current.hasFocus()) return@post
            WindowCompat.getInsetsController(requireActivity().window, current)
                .show(WindowInsetsCompat.Type.ime())
            val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
            @Suppress("DEPRECATION")
            imm.showSoftInput(current, InputMethodManager.SHOW_IMPLICIT)
            if (attempt < MAX_KEYBOARD_ATTEMPTS) {
                current.postDelayed({
                    if (_binding != null && !isKeyboardVisible()) raiseKeyboard(attempt + 1)
                }, KEYBOARD_RETRY_DELAY_MS * (attempt + 1))
            }
        }
    }

    private fun isKeyboardVisible(): Boolean {
        val root = _binding?.mainLayout ?: return true
        return ViewCompat.getRootWindowInsets(root)?.isVisible(WindowInsetsCompat.Type.ime()) == true
    }

    private inner class TapListener(private val onTap: () -> Unit) : View.OnTouchListener {
        private var downX = 0f
        private var downY = 0f
        private var moved = false
        private val slop = ViewConfiguration.get(requireContext()).scaledTouchSlop

        override fun onTouch(view: View, event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.x
                    downY = event.y
                    moved = false
                }

                MotionEvent.ACTION_MOVE ->
                    if (abs(event.x - downX) > slop || abs(event.y - downY) > slop) moved = true

                MotionEvent.ACTION_UP -> if (!moved) view.post(onTap)
            }
            return false
        }
    }

    private fun launchFromSheet(app: AppModel) {
        val now = SystemClock.uptimeMillis()
        if (now - lastLaunchAt < LAUNCH_DEBOUNCE_MS) return
        lastLaunchAt = now
        viewModel.selectedApp(app, Constants.FLAG_LAUNCH_APP)
        if (binding.searchInput.text?.isNotEmpty() == true) clearSearch()
        else binding.searchInput.hideKeyboard()
    }

    private fun submitSearch() {
        val query = binding.searchInput.text?.toString()?.trim().orEmpty()
        if (query.isEmpty()) return
        if (sendSearch(requireContext(), prefs.searchEngine, query)) clearSearch()
        else requireContext().showToast(R.string.search_not_available)
    }

    private fun clearSearch() {
        binding.searchInput.text?.clear()
        prefs.searchDraft = ""
        binding.searchInput.hideKeyboard()
    }

    private fun saveSearchDraft() {
        val input = _binding?.searchInput ?: return
        prefs.searchDraft = input.text?.toString().orEmpty().ifEmpty { parkedDraft }
    }

    private fun restoreSearchDraft() {
        val draft = prefs.searchDraft
        if (draft.isBlank() || parkedDraft.isNotEmpty() || binding.searchInput.text?.isNotEmpty() == true) return
        binding.searchInput.setText(draft)
        binding.searchInput.setSelection(draft.length)
    }

    private fun populateHomeScreen() {
        populateDate()
        populateHomeDock()
        refreshFolder()
        populateWidgets()
    }

    private fun populateDate() {
        binding.date.isVisible = prefs.showDateWidget
        if (!prefs.showDateWidget) return
        val dateText = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date())
        binding.date.text = dateText.replace(".,", ",")
        binding.date.typeface = Typefaces.MEDIUM
    }

    /**
     * Renders the 0 to 4 round icon-only buttons along the bottom of Home. Keeps default
     * password-manager slots auto-bound, drops uninstalled apps (never paused profiles), and
     * routes swipe gestures cleanly through each button.
     */
    private fun populateHomeDock() {
        val context = requireContext()
        val rawShortcuts = prefs.homeShortcuts
        var changed = false
        val resolved = rawShortcuts.map { shortcut ->
            var current = shortcut
            if (current.kind == ShortcutKind.APP &&
                current.packageName.isNotBlank() &&
                isProfileAvailable(context, current.user) &&
                !isPackageInstalled(context, current.packageName, current.user)
            ) {
                current = current.copy(packageName = "", activityClassName = null, user = "")
                changed = true
            }
            if (current.kind == ShortcutKind.APP && current.packageName.isBlank() && current.autoPasswordManager) {
                detectPasswordManager(context)?.let { detected ->
                    current = current.copy(
                        label = detected.appLabel,
                        packageName = detected.appPackage,
                        activityClassName = detected.activityClassName,
                        user = detected.user.toString(),
                    )
                    changed = true
                }
            }
            current
        }
        if (changed) prefs.homeShortcuts = resolved

        val dock = binding.homeDock
        if (resolved.isEmpty()) {
            dock.removeAllViews()
            dock.isVisible = false
            renderedDockSignature = ""
            return
        }

        val count = resolved.size
        val density = resources.displayMetrics.density
        val horizontalMarginPx = resources.getDimensionPixelSize(R.dimen.home_margin_horizontal)
        val availableWidthPx = (dock.width.takeIf { it > 0 }
            ?: (resources.displayMetrics.widthPixels - horizontalMarginPx * 2)).coerceAtLeast(1)
        val spacing = prefs.dockIconSpacing
        val large = prefs.dockIconSize == DockSize.LARGE
        val signature = buildString {
            append(availableWidthPx).append(':').append(spacing.name).append(':').append(large)
            resolved.forEach { s ->
                append('|')
                    .append(s.id).append(':')
                    .append(s.kind.name).append(':')
                    .append(s.label).append(':')
                    .append(prefs.shortcutName(s)).append(':')
                    .append(DockIconLoader.iconSignature(context, s)).append(':')
                    .append(s.packageName).append(':')
                    .append(s.activityClassName).append(':')
                    .append(s.shortcutId).append(':')
                    .append(s.user).append(':')
                    .append(s.url).append(':')
                    .append(s.folder).append(':')
                    .append(s.folder?.category?.iconRes)
            }
        }
        if (signature == renderedDockSignature && dock.isVisible && dock.childCount == count) {
            markFolderButtons()
            return
        }

        dock.removeAllViews()
        dock.isVisible = true

        val targetButtonDp = when {
            // As big on a tablet as its dock has room for; a phone's slots cap it below.
            large -> LARGE_DOCK_BUTTON_DP
            count >= 6 -> 48
            count == 5 -> 52
            else -> 56
        }
        val minGapPx = (4 * density).toInt().coerceAtLeast(2)
        val targetButtonPx = (targetButtonDp * density).toInt()
        val slotPx = (availableWidthPx / count).coerceAtLeast(1)
        val buttonSize = minOf(targetButtonPx, (slotPx - minGapPx).coerceAtLeast(1))

        // The spacing presets below are set for standard buttons and grow along with large ones.
        val spread = if (large) LARGE_DOCK_BUTTON_DP / 56f else 1f
        val interiorGapPx: Int
        val outerMarginPx: Int
        when {
            count == 1 -> {
                interiorGapPx = 0
                outerMarginPx = 0
            }

            spacing == DockSpacing.SPREAD -> {
                val maxSpanPx = minOf(availableWidthPx, (520 * density * spread).toInt())
                val leftoverPx = (maxSpanPx - buttonSize * count).coerceAtLeast(0)
                interiorGapPx = leftoverPx / (count - 1)
                outerMarginPx = 0
            }

            spacing == DockSpacing.BALANCED -> {
                val maxSlotPx = (96 * density * spread).toInt()
                val effectiveSlotPx = minOf(slotPx, maxSlotPx)
                val sidePx = ((effectiveSlotPx - buttonSize) / 2).coerceAtLeast(0)
                interiorGapPx = sidePx * 2
                outerMarginPx = sidePx
            }

            else -> { // COMPACT
                val compactMarginDp = when {
                    count >= 6 -> 5
                    count == 5 -> 7
                    count == 4 -> 10
                    else -> 14
                }
                val sidePx = minOf(
                    (compactMarginDp * density * spread).toInt(),
                    ((slotPx - buttonSize) / 2).coerceAtLeast(0),
                )
                interiorGapPx = sidePx * 2
                outerMarginPx = sidePx
            }
        }
        // Less padding too, so large icons are larger even where the buttons have no room to grow.
        val glyphPad = (buttonSize * if (large) 0.16f else 0.21f).toInt()
        val appIconPad = (buttonSize * if (large) 0.08f else 0.12f).toInt()

        resolved.forEachIndexed { index, shortcut ->
            val button = ImageView(context).apply {
                layoutParams = LinearLayout.LayoutParams(buttonSize, buttonSize).apply {
                    marginStart = if (index == 0) outerMarginPx else interiorGapPx
                    marginEnd = if (index == resolved.lastIndex) outerMarginPx else 0
                }
                setBackgroundResource(R.drawable.bg_quick_action_borderless)
                clipToOutline = false
                isClickable = true
                isFocusable = true
                scaleType = ImageView.ScaleType.FIT_CENTER
                alpha = if (shortcut.isBound) 1f else 0.5f
                contentDescription = prefs.shortcutName(shortcut).let {
                    if (shortcut.kind == ShortcutKind.FOLDER) getString(R.string.dock_folder_description, it) else it
                }
                tag = shortcut.id
                DockIconLoader.bind(this, shortcut, glyphPad, appIconPad)
            }
            ViewCompat.replaceAccessibilityAction(
                button,
                AccessibilityActionCompat.ACTION_CLICK,
                if (shortcut.kind == ShortcutKind.APP_DRAWER) getString(R.string.tip_open_drawer_action)
                else if (shortcut.isBound) getString(R.string.open_app_named, button.contentDescription)
                else getString(R.string.choose_password_manager),
                null,
            )
            ViewCompat.replaceAccessibilityAction(
                button,
                AccessibilityActionCompat.ACTION_LONG_CLICK,
                getString(R.string.dock_edit_action),
                null,
            )
            bindTapAndHold(button, onHold = { unlockSettings { editDockShortcut(shortcut) } }) { activateDockShortcut(shortcut) }
            dock.addView(button)
        }
        renderedDockSignature = signature
        markFolderButtons()
    }

    /** Taps and holds on [view] are its own; a swipe that starts on it is still one of Home's gestures. */
    private fun bindTapAndHold(view: View, onHold: () -> Unit, onTap: () -> Unit) {
        view.setOnClickListener { onTap() }
        view.setOnLongClickListener {
            onHold()
            true
        }
        view.setOnTouchListener(object : ViewSwipeTouchListener(requireContext(), view) {
            override fun onSwipeLeft() {
                super.onSwipeLeft()
                openSwipeLeftApp()
            }

            override fun onSwipeRight() {
                super.onSwipeRight()
                openSwipeRightApp()
            }

            override fun onSwipeUp() {
                super.onSwipeUp()
                openSwipeUpApp()
            }

            override fun onSwipeDown() {
                super.onSwipeDown()
                swipeDownAction()
            }

            override fun onClick(view: View) {
                super.onClick(view)
                onTap()
            }

            override fun onLongClick(view: View) {
                super.onLongClick(view)
                onHold()
            }
        })
    }

    /** Lists what the open folder holds, now and whenever its apps, its settings or the layout change. */
    private fun refreshFolder() {
        val popup = folderPopup ?: return
        val shortcut = popup.openId?.let(prefs::homeShortcut)
        val folder = shortcut?.folder ?: return popup.close()
        val apps = viewModel.appList.value ?: return
        popup.show(
            shortcut = shortcut,
            folder = folder,
            name = prefs.shortcutName(shortcut),
            apps = folder.arrange(apps, prefs.searchOnlyApps),
            onOpenApp = ::launchFromFolder,
            onOpenAll = { unlockApps { openCategory(folder.category) } },
            onEdit = {
                unlockSettings {
                    popup.close()
                    editDockShortcut(shortcut)
                }
            },
        )
    }

    /** While a folder is open its button stands out, and tells TalkBack a tap closes it again. */
    private fun markFolderButtons() {
        val openId = folderPopup?.openId
        val shortcuts = prefs.homeShortcuts.associateBy { it.id }
        binding.homeDock.children.forEach { button ->
            val shortcut = shortcuts[button.tag] ?: return@forEach
            val base = if (shortcut.isBound) 1f else 0.5f
            button.alpha = if (openId == null || openId == shortcut.id) base else base * FOLDER_OPEN_FADE
            if (shortcut.kind == ShortcutKind.FOLDER) ViewCompat.setStateDescription(
                button, getString(if (openId == shortcut.id) R.string.expanded else R.string.collapsed),
            )
        }
    }

    private fun launchFromFolder(app: AppModel) {
        val now = SystemClock.uptimeMillis()
        if (now - lastLaunchAt < LAUNCH_DEBOUNCE_MS) return
        lastLaunchAt = now
        viewModel.selectedApp(app, Constants.FLAG_LAUNCH_APP)
    }

    /** Opens the drawer on [category], without the keyboard: there is a list to look through. */
    private fun openCategory(category: AppCategory) {
        // Unsent search text would list its matches instead. Set it aside until the drawer closes.
        val draft = binding.searchInput.text?.toString().orEmpty()
        if (draft.isNotEmpty()) {
            parkedDraft = draft
            binding.searchInput.text?.clear()
        }
        // Sorted before the category is scrolled to, so opening the drawer doesn't move it again.
        viewModel.refreshAppOrder()
        drawerList.openCategory(category)
        openSheet()
    }

    /** Puts back the search text [openCategory] set aside, unless something newer was typed. */
    private fun restoreParkedDraft() {
        val draft = parkedDraft
        parkedDraft = ""
        if (draft.isEmpty() || binding.searchInput.text?.isNotEmpty() == true) return
        binding.searchInput.setText(draft)
        binding.searchInput.setSelection(draft.length)
    }

    private fun activateDockShortcut(shortcut: HomeShortcut) {
        when (shortcut.kind) {
            ShortcutKind.APP_DRAWER -> focusSearch()

            ShortcutKind.APP -> {
                prefs.learnTip(Tip.HOME_SHORTCUTS)
                if (shortcut.packageName.isBlank()) {
                    unlockSettings {
                        requireContext().showToast(R.string.choose_password_manager)
                        pickAppForDockShortcut(shortcut, customIcon = false)
                    }
                    return
                }
                launchApp(
                    appName = shortcut.label,
                    packageName = shortcut.packageName,
                    activityClassName = shortcut.activityClassName,
                    userString = shortcut.user,
                )
            }

            ShortcutKind.PINNED_SHORTCUT -> {
                prefs.learnTip(Tip.HOME_SHORTCUTS)
                launchShortcut(
                    shortcutId = shortcut.shortcutId,
                    packageName = shortcut.packageName,
                    shortcutLabel = shortcut.label,
                    userString = shortcut.user,
                )
            }

            ShortcutKind.WEB_LINK -> {
                prefs.learnTip(Tip.HOME_SHORTCUTS)
                openWebLink(requireContext(), shortcut.url)
            }

            ShortcutKind.SSH_LINK -> {
                prefs.learnTip(Tip.HOME_SHORTCUTS)
                openSshLink(requireContext(), shortcut.url)
            }

            ShortcutKind.FOLDER -> {
                prefs.learnTip(Tip.HOME_SHORTCUTS)
                finishWidgetResize()
                if (folderPopup?.toggle(shortcut.id) != true) return
                if (viewModel.appList.value == null) viewModel.getAppList()
                refreshFolder()
            }
        }
    }

    private fun editDockShortcut(shortcut: HomeShortcut) {
        DockShortcutEditor.show(
            context = requireContext(),
            prefs = prefs,
            existing = shortcut,
            apps = { viewModel.appList.value.orEmpty() },
            onPickApp = { draft, customIcon -> pickAppForDockShortcut(draft, customIcon) },
            onImportSvg = { onImported -> launchSvgImport(onImported) },
            onSaved = {
                prefs.learnTip(Tip.HOME_SHORTCUTS)
                renderedDockSignature = ""
                populateHomeDock()
                populateCoachCard()
            },
        )
    }

    private fun launchSvgImport(onImported: (CustomSvgIcons.CustomIcon) -> Unit) {
        pendingSvgImportCallback = onImported
        viewModel.isWidgetBinding = true
        try {
            importSvgLauncher.launch(arrayOf("image/svg+xml", "*/*"))
        } catch (_: Exception) {
            viewModel.isWidgetBinding = false
            pendingSvgImportCallback = null
            requireContext().showToast(R.string.dock_custom_svg_invalid)
        }
    }

    private fun pickAppForDockShortcut(draft: HomeShortcut, customIcon: Boolean) {
        val persistedDraft = draft.copy(kind = ShortcutKind.APP, url = "")
        viewModel.pendingDockDraft = persistedDraft
        viewModel.pendingDockCustomIcon = customIcon
        openPicker(Constants.FLAG_SET_DOCK_SHORTCUT) {
            putString(Constants.Key.DOCK_DRAFT_JSON, HomeShortcut.toJson(listOf(persistedDraft)))
            putBoolean(Constants.Key.DOCK_CUSTOM_ICON, customIcon)
        }
    }

    /**
     * Renders the optional Android AppWidgets in the middle canvas of Home. When none are added,
     * the container stays GONE so the middle of Home remains a blank surface for gestures.
     */
    private fun populateWidgets() {
        finishWidgetResize()
        val context = requireContext()
        val manager = AppWidgetManager.getInstance(context)
        val valid = HomeWidgetHost.pruneRemovedWidgets(context, prefs)

        val container = binding.widgetContainer
        val monochrome = prefs.widgetsMonochrome
        val signature = valid.joinToString("|") { "${it.appWidgetId}:${it.heightDp}" } +
            ":mono=$monochrome"
        if (signature == renderedWidgetSignature && container.isVisible == valid.isNotEmpty()) {
            return
        }
        renderedWidgetSignature = ""

        val validIds = valid.mapTo(mutableSetOf()) { it.appWidgetId }
        widgetViews.keys.filter { it !in validIds }.forEach { widgetViews.remove(it) }

        container.removeAllViews()
        if (valid.isEmpty() || manager == null) {
            container.isVisible = false
            if (valid.isEmpty()) renderedWidgetSignature = signature
            return
        }

        val host = HomeWidgetHost.get(context)
        val density = resources.displayMetrics.density
        val spacingPx = (12 * density).toInt()

        valid.forEach { widget ->
            val info = manager.getAppWidgetInfo(widget.appWidgetId) ?: return@forEach
            val hostView = widgetViews.getOrPut(widget.appWidgetId) {
                val created = try {
                    host.createView(context.applicationContext, widget.appWidgetId, info) as? BlauncherWidgetHostView
                } catch (_: Exception) {
                    null
                } ?: return@forEach
                created.apply { setAppWidget(widget.appWidgetId, info) }
            }
            (hostView.parent as? ViewGroup)?.removeView(hostView)
            val frame = WidgetFrame(context, hostView, widget.heightDp)
            hostView.applyMonochrome(monochrome)
            hostView.setOnLightBackground(resources.getBoolean(R.bool.light_theme))
            hostView.setOnClickListener { openWidgetApp(widget.appWidgetId, info) }
            hostView.setOnLongClickListener {
                unlockSettings { showWidgetActions(widget, info, frame) }
                true
            }
            hostView.onSwipe = ::onWidgetSwipe
            ViewCompat.replaceAccessibilityAction(
                hostView, AccessibilityActionCompat.ACTION_CLICK,
                getString(R.string.open_app_named, widget.label), null,
            )
            ViewCompat.replaceAccessibilityAction(
                hostView, AccessibilityActionCompat.ACTION_LONG_CLICK,
                getString(R.string.widget_open_menu), null,
            )
            container.addView(
                frame,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    (widget.heightDp * density).toInt(),
                ).apply { if (container.childCount > 0) topMargin = spacingPx },
            )
        }
        container.isVisible = container.childCount > 0
        if (container.childCount == valid.size) renderedWidgetSignature = signature
    }

    /** The parts of a widget it has no action of its own for open its app. */
    private fun openWidgetApp(appWidgetId: Int, info: AppWidgetProviderInfo) {
        val context = requireContext()
        if (!HomeWidgetHost.isWidgetAvailable(context, appWidgetId)) {
            HomeWidgetHost.handleWidgetRemoved(context, appWidgetId)
            return
        }
        val packageName = info.provider.packageName
        val user = info.profile.toString()
        // Some system widgets belong to a package with nothing to open.
        if (isProfileAvailable(context, user) && !isPackageInstalled(context, packageName, user)) return
        launchApp(appName = "", packageName = packageName, activityClassName = null, userString = user)
    }

    private fun onWidgetSwipe(swipe: BlauncherWidgetHostView.Swipe) {
        when (swipe) {
            BlauncherWidgetHostView.Swipe.LEFT -> openSwipeLeftApp()
            BlauncherWidgetHostView.Swipe.RIGHT -> openSwipeRightApp()
            BlauncherWidgetHostView.Swipe.UP -> openSwipeUpApp()
            BlauncherWidgetHostView.Swipe.DOWN -> swipeDownAction()
        }
    }

    private fun showWidgetActions(widget: HomeWidget, info: AppWidgetProviderInfo, frame: WidgetFrame) {
        val actions = WidgetActions(requireActivity(), prefs, viewModel, onChanged = ::populateWidgets)
        // The handle needs a drag, which TalkBack takes over: it gets the list of heights.
        val touchExploration = requireContext().getSystemService(AccessibilityManager::class.java)
            .isTouchExplorationEnabled
        actions.show(
            widget,
            onResize = if (touchExploration) null else ({ startWidgetResize(widget, info, frame) }),
            onOpenSettings = ::showSettings,
        )
    }

    private fun startWidgetResize(widget: HomeWidget, info: AppWidgetProviderInfo, frame: WidgetFrame) {
        finishWidgetResize()
        val minResizeDp = (info.minResizeHeight / resources.displayMetrics.density).toInt()
        frame.startResize(
            minDp = minResizeDp.coerceIn(HomeWidget.MIN_HEIGHT_DP, WidgetHeight.TALL.heightDp),
            maxDp = HomeWidget.MAX_HEIGHT_DP,
        ) { heightDp ->
            finishResizeOnBack.isEnabled = false
            prefs.homeWidgets.find { it.appWidgetId == widget.appWidgetId }
                ?.let { prefs.saveHomeWidget(it.copy(heightDp = heightDp)) }
        }
        finishResizeOnBack.isEnabled = true
        requireContext().showToast(R.string.widget_resize_hint)
    }

    private fun finishWidgetResize() {
        val container = _binding?.widgetContainer ?: return
        for (i in 0 until container.childCount) (container.getChildAt(i) as? WidgetFrame)?.finishResize()
    }

    private fun launchAppOrShortcut(
        appName: String,
        packageName: String,
        activityClassName: String?,
        shortcutId: String?,
        isShortcut: Boolean,
        userString: String,
    ) {
        if (packageName == Constants.SWIPE_APP_DRAWER_PACKAGE) {
            focusSearch()
            return
        }
        if (isShortcut && !shortcutId.isNullOrEmpty()) {
            launchShortcut(
                packageName = packageName,
                shortcutId = shortcutId,
                shortcutLabel = appName,
                userString = userString
            )
        } else {
            launchApp(
                appName = appName,
                packageName = packageName,
                activityClassName = activityClassName,
                userString = userString
            )
        }
    }

    private fun launchShortcut(shortcutId: String, packageName: String, shortcutLabel: String, userString: String) {
        viewModel.selectedApp(
            AppModel.PinnedShortcut(
                shortcutId = shortcutId,
                appLabel = shortcutLabel,
                user = getUserHandleFromString(requireContext(), userString),
                key = null,
                appPackage = packageName,
                isNew = false,
            ),
            Constants.FLAG_LAUNCH_APP
        )
    }

    private fun launchApp(appName: String, packageName: String, activityClassName: String?, userString: String) {
        viewModel.selectedApp(
            AppModel.App(
                appLabel = appName,
                key = null,
                appPackage = packageName,
                activityClassName = activityClassName,
                isNew = false,
                user = getUserHandleFromString(requireContext(), userString)
            ),
            Constants.FLAG_LAUNCH_APP
        )
    }

    private fun pickSwipeAppIfUnset(packageName: String, flag: Int, @StringRes prompt: Int): Boolean {
        if (packageName.isNotBlank()) return false
        // Behind a parent lock an unset swipe does nothing: a child would only meet the question.
        if (prefs.parentLock.coversSettings) return true
        if (openPicker(flag)) requireContext().showToast(prompt)
        return true
    }

    private fun openSwipeRightApp() {
        if (!prefs.swipeRightEnabled) return
        if (pickSwipeAppIfUnset(prefs.appPackageSwipeRight, Constants.FLAG_SET_SWIPE_RIGHT_APP, R.string.choose_swipe_right_app))
            return
        launchAppOrShortcut(
            appName = prefs.appNameSwipeRight,
            packageName = prefs.appPackageSwipeRight,
            activityClassName = prefs.appActivityClassNameRight,
            shortcutId = prefs.shortcutIdSwipeRight,
            isShortcut = prefs.isShortcutSwipeRight,
            userString = prefs.appUserSwipeRight,
        )
    }

    private fun openSwipeUpApp() {
        if (!prefs.swipeUpEnabled) return
        if (pickSwipeAppIfUnset(prefs.appPackageSwipeUp, Constants.FLAG_SET_SWIPE_UP_APP, R.string.choose_swipe_up_app))
            return
        launchAppOrShortcut(
            appName = prefs.appNameSwipeUp,
            packageName = prefs.appPackageSwipeUp,
            activityClassName = prefs.appActivityClassNameSwipeUp,
            shortcutId = prefs.shortcutIdSwipeUp,
            isShortcut = prefs.isShortcutSwipeUp,
            userString = prefs.appUserSwipeUp,
        )
    }

    private fun openSwipeLeftApp() {
        if (!prefs.swipeLeftEnabled) return
        if (pickSwipeAppIfUnset(prefs.appPackageSwipeLeft, Constants.FLAG_SET_SWIPE_LEFT_APP, R.string.choose_swipe_left_app))
            return
        launchAppOrShortcut(
            appName = prefs.appNameSwipeLeft,
            packageName = prefs.appPackageSwipeLeft,
            activityClassName = prefs.appActivityClassNameSwipeLeft,
            shortcutId = prefs.shortcutIdSwipeLeft,
            isShortcut = prefs.isShortcutSwipeLeft,
            userString = prefs.appUserSwipeLeft,
        )
    }

    private fun openPicker(flag: Int, extraArgs: (Bundle.() -> Unit)? = null): Boolean {
        val args = Bundle().apply {
            putInt(Constants.Key.FLAG, flag)
            extraArgs?.invoke(this)
        }
        if (!navigateFromHome(R.id.action_mainFragment_to_appListFragment, args))
            return false
        viewModel.getAppList()
        return true
    }

    private fun navigateFromHome(actionId: Int, args: Bundle? = null): Boolean {
        val navController = findNavController()
        if (navController.currentDestination?.id != R.id.mainFragment) return false
        return try {
            navController.navigate(actionId, args)
            true
        } catch (e: IllegalArgumentException) {
            e.printStackTrace()
            false
        }
    }

    private fun swipeDownAction() {
        when (prefs.swipeDownAction) {
            Constants.SwipeDownAction.SEARCH -> focusSearch()
            else -> expandNotificationDrawer(requireContext())
        }
    }

    private fun showStatusBar() {
        requireActivity().window.insetsController?.show(WindowInsets.Type.statusBars())
    }

    private fun textOnClick(view: View) = onClick(view)

    private fun textOnLongClick(view: View) = onLongClick(view)

    private fun getSwipeGestureListener(context: Context): View.OnTouchListener {
        return object : OnSwipeTouchListener(context) {
            override fun onSwipeLeft() {
                super.onSwipeLeft()
                openSwipeLeftApp()
            }

            override fun onSwipeRight() {
                super.onSwipeRight()
                openSwipeRightApp()
            }

            override fun onSwipeUp() {
                super.onSwipeUp()
                openSwipeUpApp()
            }

            override fun onSwipeDown() {
                super.onSwipeDown()
                swipeDownAction()
            }

            override fun onLongClick() {
                super.onLongClick()
                openSettings()
            }

            override fun onClick() {
                super.onClick()
                finishWidgetResize()
                _binding?.searchInput?.hideKeyboard()
            }
        }
    }

    private fun getViewSwipeTouchListener(context: Context, view: View): View.OnTouchListener {
        return object : ViewSwipeTouchListener(context, view) {
            override fun onSwipeLeft() {
                super.onSwipeLeft()
                openSwipeLeftApp()
            }

            override fun onSwipeRight() {
                super.onSwipeRight()
                openSwipeRightApp()
            }

            override fun onSwipeUp() {
                super.onSwipeUp()
                openSwipeUpApp()
            }

            override fun onSwipeDown() {
                super.onSwipeDown()
                swipeDownAction()
            }

            override fun onLongClick(view: View) {
                super.onLongClick(view)
                textOnLongClick(view)
            }

            override fun onClick(view: View) {
                super.onClick(view)
                textOnClick(view)
            }
        }
    }

    override fun onDestroyView() {
        sheetAnimator?.cancel()
        sheetAnimator = null
        stopCoachAnimation()
        widgetViews.clear()
        renderedWidgetSignature = ""
        renderedDockSignature = ""
        // Already saved with the draft in onPause; the next view restores it from there.
        parkedDraft = ""
        folderPopup?.close(animate = false)
        folderPopup = null
        super.onDestroyView()
        accessibilityActionIds.clear()
        _binding = null
    }
}

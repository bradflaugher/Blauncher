package app.olauncher.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import app.olauncher.R
import app.olauncher.data.DockIconSource
import app.olauncher.data.HomeShortcut
import app.olauncher.data.Prefs
import app.olauncher.data.ShortcutGlyph
import app.olauncher.data.ShortcutKind
import app.olauncher.data.WebLink
import app.olauncher.helper.CustomSvgIcons
import app.olauncher.helper.DockIconLoader
import app.olauncher.helper.showToast

/**
 * Dialog for adding or editing one of the 0-6 round icon buttons along the bottom of Home.
 * Supports Blauncher's own Apps & search sheet, installed Android apps, pinned shortcuts
 * (such as ConnectBot host sessions), web links, and direct `ssh://` links.
 */
object DockShortcutEditor {

    fun show(
        context: Context,
        prefs: Prefs,
        existing: HomeShortcut?,
        onPickApp: (draft: HomeShortcut, userTouchedIcon: Boolean) -> Unit,
        onImportSvg: (((CustomSvgIcons.CustomIcon) -> Unit) -> Unit)? = null,
        onSaved: () -> Unit,
    ) {
        val initial = existing ?: HomeShortcut.appDrawer(
            id = java.util.UUID.randomUUID().toString(),
        )
        var draft = initial
        var userTouchedIcon = existing != null
        var userTouchedLabel = existing != null && existing.label.isNotBlank()

        val view = LayoutInflater.from(context).inflate(R.layout.dialog_dock_shortcut, null)
        val iconRow = view.findViewById<View>(R.id.dockIconRow)
        val iconPreview = view.findViewById<ImageView>(R.id.dockIconPreview)
        val iconSummary = view.findViewById<TextView>(R.id.dockIconSummary)
        val targetRow = view.findViewById<View>(R.id.dockTargetRow)
        val targetSummary = view.findViewById<TextView>(R.id.dockTargetSummary)
        val urlInput = view.findViewById<EditText>(R.id.dockUrlInput)
        val labelInput = view.findViewById<EditText>(R.id.dockLabelInput)
        val orderRow = view.findViewById<View>(R.id.dockOrderRow)
        val orderStatus = view.findViewById<TextView>(R.id.dockOrderStatus)
        val moveLeft = view.findViewById<TextView>(R.id.dockMoveLeft)
        val moveRight = view.findViewById<TextView>(R.id.dockMoveRight)

        val density = context.resources.displayMetrics.density
        val showBorders = prefs.dockIconBorders
        val glyphPad = ((if (showBorders) 13 else 9) * density).toInt()
        val appIconPad = ((if (showBorders) 8 else 5) * density).toInt()
        iconPreview.setBackgroundResource(
            if (showBorders) R.drawable.bg_quick_action else R.drawable.bg_quick_action_borderless
        )

        var updatingFields = false

        fun refreshPreview() {
            DockIconLoader.bind(iconPreview, draft, glyphPad, appIconPad)
            iconSummary.text = when (draft.iconSource) {
                DockIconSource.GLYPH -> draft.glyph.label
                DockIconSource.CUSTOM_SVG -> CustomSvgIcons.labelFor(context, draft.customIconId)
                    ?: context.getString(R.string.dock_custom_svg_fallback)
                DockIconSource.APP_ICON_MONO -> context.getString(R.string.dock_icon_app_mono)
                DockIconSource.APP_ICON_COLOR -> context.getString(R.string.dock_icon_app_color)
            }
            targetSummary.text = when (draft.kind) {
                ShortcutKind.APP_DRAWER -> context.getString(R.string.dock_target_apps_drawer)
                ShortcutKind.APP -> draft.label.ifBlank {
                    draft.packageName.ifBlank { context.getString(R.string.dock_unbound) }
                }
                ShortcutKind.PINNED_SHORTCUT -> "${context.getString(R.string.dock_type_shortcut)} · ${draft.label}"
                ShortcutKind.WEB_LINK -> context.getString(R.string.dock_target_web_link)
                ShortcutKind.SSH_LINK -> context.getString(R.string.dock_target_ssh_link)
            }
            val needsUrl = draft.kind == ShortcutKind.WEB_LINK || draft.kind == ShortcutKind.SSH_LINK
            urlInput.isVisible = needsUrl
            if (needsUrl) {
                urlInput.setHint(
                    if (draft.kind == ShortcutKind.SSH_LINK) R.string.dock_ssh_hint else R.string.dock_web_hint
                )
            }
            updatingFields = true
            if (urlInput.text.toString() != draft.url) {
                urlInput.setText(draft.url)
                urlInput.setSelection(urlInput.text.length)
            }
            if (labelInput.text.toString() != draft.label) {
                labelInput.setText(draft.label)
                labelInput.setSelection(labelInput.text.length)
            }
            updatingFields = false
        }

        val dialogBuilder = AlertDialog.Builder(context)
            .setTitle(if (existing == null) R.string.add_dock_button else R.string.edit_dock_button)
            .setView(view)
            .setPositiveButton(R.string.save_groups, null)
            .setNegativeButton(R.string.close, null)

        if (existing != null) {
            dialogBuilder.setNeutralButton(R.string.remove) { _, _ ->
                prefs.removeHomeShortcut(existing.id)
                onSaved()
            }
        }

        val dialog = dialogBuilder.create()

        // Live in-place order controls when editing an existing button in a multi-button dock.
        if (existing != null) {
            fun refreshOrderControls() {
                val all = prefs.homeShortcuts
                val idx = all.indexOfFirst { it.id == existing.id }
                if (all.size > 1 && idx >= 0) {
                    orderRow.isVisible = true
                    orderStatus.text = context.getString(R.string.dock_position_status, idx + 1, all.size)
                    moveLeft.isEnabled = idx > 0
                    moveLeft.alpha = if (idx > 0) 1f else 0.35f
                    moveRight.isEnabled = idx < all.lastIndex
                    moveRight.alpha = if (idx < all.lastIndex) 1f else 0.35f
                } else {
                    orderRow.isVisible = false
                }
            }
            refreshOrderControls()
            moveLeft.setOnClickListener {
                prefs.moveHomeShortcut(existing.id, -1)
                it.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                onSaved()
                refreshOrderControls()
            }
            moveRight.setOnClickListener {
                prefs.moveHomeShortcut(existing.id, 1)
                it.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                onSaved()
                refreshOrderControls()
            }
        }

        iconRow.setOnClickListener {
            IconPickerDialog.show(context, draft, onImportSvg = onImportSvg) { glyph, source, customId ->
                userTouchedIcon = true
                draft = draft.copy(glyph = glyph, iconSource = source, customIconId = customId)
                refreshPreview()
            }
        }

        targetRow.setOnClickListener {
            val options = arrayOf(
                context.getString(R.string.dock_target_apps_drawer),
                context.getString(R.string.dock_target_app),
                context.getString(R.string.dock_target_web_link),
                context.getString(R.string.dock_target_ssh_link),
            )
            AlertDialog.Builder(context)
                .setTitle(R.string.dock_pick_target)
                .setItems(options) { _, which ->
                    when (which) {
                        0 -> {
                            draft = draft.copy(
                                kind = ShortcutKind.APP_DRAWER,
                                label = context.getString(R.string.dock_target_apps_drawer),
                                glyph = if (userTouchedIcon) draft.glyph else ShortcutGlyph.SEARCH,
                                iconSource = if (userTouchedIcon && draft.iconSource == DockIconSource.CUSTOM_SVG) {
                                    DockIconSource.CUSTOM_SVG
                                } else {
                                    DockIconSource.GLYPH
                                },
                                packageName = "",
                                activityClassName = null,
                                shortcutId = "",
                                user = "",
                                url = "",
                                autoPasswordManager = false,
                            )
                            refreshPreview()
                        }

                        1 -> {
                            // Persist the draft slot before opening the app picker so picking an
                            // app updates this exact slot cleanly.
                            dialog.dismiss()
                            onPickApp(draft, userTouchedIcon)
                        }

                        2 -> {
                            draft = draft.copy(
                                kind = ShortcutKind.WEB_LINK,
                                iconSource = if (userTouchedIcon && draft.iconSource == DockIconSource.CUSTOM_SVG) {
                                    DockIconSource.CUSTOM_SVG
                                } else {
                                    DockIconSource.GLYPH
                                },
                                glyph = if (userTouchedIcon) draft.glyph else ShortcutGlyph.GLOBE,
                                label = if (userTouchedLabel) draft.label else "",
                                packageName = "",
                                activityClassName = null,
                                shortcutId = "",
                                user = "",
                                autoPasswordManager = false,
                            )
                            refreshPreview()
                            urlInput.requestFocus()
                        }

                        3 -> {
                            draft = draft.copy(
                                kind = ShortcutKind.SSH_LINK,
                                iconSource = if (userTouchedIcon && draft.iconSource == DockIconSource.CUSTOM_SVG) {
                                    DockIconSource.CUSTOM_SVG
                                } else {
                                    DockIconSource.GLYPH
                                },
                                glyph = if (userTouchedIcon) draft.glyph else ShortcutGlyph.SSH,
                                label = if (userTouchedLabel) draft.label else "",
                                packageName = "",
                                activityClassName = null,
                                shortcutId = "",
                                user = "",
                                autoPasswordManager = false,
                            )
                            refreshPreview()
                            urlInput.requestFocus()
                        }
                    }
                }
                .setNegativeButton(R.string.close, null)
                .show()
        }

        urlInput.doAfterTextChanged { text ->
            if (updatingFields) return@doAfterTextChanged
            val raw = text?.toString().orEmpty()
            draft = draft.copy(url = raw)
            if (!userTouchedIcon) {
                val suggested = when (draft.kind) {
                    ShortcutKind.SSH_LINK -> ShortcutGlyph.suggestForSsh(raw, labelInput.text?.toString().orEmpty())
                    ShortcutKind.WEB_LINK -> ShortcutGlyph.suggestForWebUrl(raw, labelInput.text?.toString().orEmpty())
                    else -> draft.glyph
                }
                if (suggested != draft.glyph) {
                    draft = draft.copy(glyph = suggested)
                    DockIconLoader.bind(iconPreview, draft, glyphPad, appIconPad)
                    iconSummary.text = draft.glyph.label
                }
            }
        }

        labelInput.doAfterTextChanged { text ->
            if (updatingFields) return@doAfterTextChanged
            val raw = text?.toString().orEmpty()
            userTouchedLabel = raw.isNotBlank()
            draft = draft.copy(label = raw)
            if (!userTouchedIcon && (draft.kind == ShortcutKind.SSH_LINK || draft.kind == ShortcutKind.WEB_LINK)) {
                val suggested = if (draft.kind == ShortcutKind.SSH_LINK) {
                    ShortcutGlyph.suggestForSsh(draft.url, raw)
                } else {
                    ShortcutGlyph.suggestForWebUrl(draft.url, raw)
                }
                if (suggested != draft.glyph) {
                    draft = draft.copy(glyph = suggested)
                    DockIconLoader.bind(iconPreview, draft, glyphPad, appIconPad)
                    iconSummary.text = draft.glyph.label
                }
            }
        }

        refreshPreview()
        dialog.show()

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val rawLabel = labelInput.text?.toString()?.trim().orEmpty()
            val nonAppIconSource = if (draft.iconSource == DockIconSource.CUSTOM_SVG && draft.customIconId.isNotBlank()) {
                DockIconSource.CUSTOM_SVG
            } else {
                DockIconSource.GLYPH
            }
            val nonAppCustomIconId = if (nonAppIconSource == DockIconSource.CUSTOM_SVG) draft.customIconId else ""
            val finalShortcut = when (draft.kind) {
                ShortcutKind.APP_DRAWER -> draft.copy(
                    label = rawLabel.ifBlank { context.getString(R.string.dock_target_apps_drawer) },
                    iconSource = nonAppIconSource,
                    customIconId = nonAppCustomIconId,
                    autoPasswordManager = false,
                )

                ShortcutKind.APP -> {
                    if (draft.packageName.isBlank() && !draft.autoPasswordManager) {
                        context.showToast(R.string.dock_needs_target)
                        return@setOnClickListener
                    }
                    draft.copy(
                        label = rawLabel.ifBlank {
                            draft.label.ifBlank { context.getString(R.string.password_manager) }
                        },
                    )
                }

                ShortcutKind.PINNED_SHORTCUT -> {
                    if (draft.packageName.isBlank() || draft.shortcutId.isBlank()) {
                        context.showToast(R.string.dock_needs_target)
                        return@setOnClickListener
                    }
                    draft.copy(label = rawLabel.ifBlank { draft.label })
                }

                ShortcutKind.WEB_LINK -> {
                    val normalized = WebLink.normalizeUrl(urlInput.text?.toString().orEmpty())
                    if (normalized == null) {
                        urlInput.error = context.getString(R.string.web_link_invalid)
                        return@setOnClickListener
                    }
                    val finalLabel = rawLabel.ifBlank { WebLink.defaultLabel(normalized) }
                    draft.copy(
                        url = normalized,
                        label = finalLabel,
                        glyph = if (userTouchedIcon) draft.glyph else ShortcutGlyph.suggestForWebUrl(normalized, finalLabel),
                        iconSource = nonAppIconSource,
                        customIconId = nonAppCustomIconId,
                        autoPasswordManager = false,
                    )
                }

                ShortcutKind.SSH_LINK -> {
                    val normalized = HomeShortcut.normalizeSshUrl(urlInput.text?.toString().orEmpty())
                    if (normalized == null) {
                        urlInput.error = context.getString(R.string.ssh_link_invalid)
                        return@setOnClickListener
                    }
                    val finalLabel = rawLabel.ifBlank { HomeShortcut.shortSshLabel(normalized) }
                    draft.copy(
                        url = normalized,
                        label = finalLabel,
                        glyph = if (userTouchedIcon) draft.glyph else ShortcutGlyph.suggestForSsh(normalized, finalLabel),
                        iconSource = nonAppIconSource,
                        customIconId = nonAppCustomIconId,
                        autoPasswordManager = false,
                    )
                }
            }
            prefs.saveHomeShortcut(finalShortcut)
            onSaved()
            dialog.dismiss()
        }
    }
}

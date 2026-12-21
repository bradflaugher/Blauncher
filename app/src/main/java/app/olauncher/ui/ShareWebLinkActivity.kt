package app.olauncher.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import app.olauncher.R
import app.olauncher.data.AppCategory
import app.olauncher.data.Prefs
import app.olauncher.data.WebLink
import app.olauncher.helper.showToast

/**
 * Share-sheet receiver for URLs (`ACTION_SEND`, `text/plain`): extracts an http(s) web address
 * from the shared text and opens [WebLinkEditor] over the calling app. Nothing is saved until the
 * user confirms with Save, and dismissing the sheet returns cleanly to the sharing app.
 */
class ShareWebLinkActivity : AppCompatActivity() {

    companion object {
        private const val STATE_URL = "draft_url"
        private const val STATE_LABEL = "draft_label"
        private const val STATE_CATEGORIES = "draft_categories"
        private const val STATE_HIDDEN = "draft_hidden"
        private const val STATE_IS_SSH = "draft_is_ssh"
    }

    private var editorHandle: WebLinkEditor.Handle? = null

    override fun attachBaseContext(context: Context) {
        applyOverrideConfiguration(Configuration().apply {
            fontScale = context.resources.configuration.fontScale * Prefs(context).textSizeScale
        })
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = Prefs(this)
        AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
        super.onCreate(savedInstanceState)

        val sharedIntent = intent
        if (sharedIntent?.action != Intent.ACTION_SEND || sharedIntent.type != "text/plain") {
            finish()
            return
        }

        val sharedText = sharedIntent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
        val sharedSubject = (sharedIntent.getCharSequenceExtra(Intent.EXTRA_SUBJECT)
            ?: sharedIntent.getCharSequenceExtra(Intent.EXTRA_TITLE))?.toString()
        val url = WebLink.extractSharedUrl(sharedText) ?: WebLink.extractSharedUrl(sharedSubject)
        if (url == null) {
            showToast(R.string.share_no_web_link)
            finish()
            return
        }

        val existing = prefs.webLinks.find { WebLink.sameAddress(it.url, url) }
        val suggestedLabel = if (existing == null) WebLink.suggestSharedLabel(sharedSubject, url) else null
        val restoredDraft = savedInstanceState?.let { state ->
            if (!state.containsKey(STATE_URL)) null
            else WebLinkEditor.Draft(
                url = state.getString(STATE_URL).orEmpty(),
                label = state.getString(STATE_LABEL).orEmpty(),
                categories = state.getStringArrayList(STATE_CATEGORIES)
                    .orEmpty()
                    .mapNotNull { runCatching { AppCategory.valueOf(it) }.getOrNull() },
                hideFromBrowse = state.getBoolean(STATE_HIDDEN, false),
                isSsh = state.getBoolean(STATE_IS_SSH, WebLink.isSshUrl(url)),
            )
        }

        editorHandle = WebLinkEditor.show(
            context = this,
            prefs = prefs,
            existing = existing,
            address = if (existing == null) url else null,
            initialLabel = suggestedLabel,
            isSsh = WebLink.isSshUrl(url),
            draft = restoredDraft,
            onDismiss = { if (!isFinishing) finish() },
            onChanged = {},
        )
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        editorHandle?.snapshot?.invoke()?.let { draft ->
            outState.putString(STATE_URL, draft.url)
            outState.putString(STATE_LABEL, draft.label)
            outState.putStringArrayList(STATE_CATEGORIES, ArrayList(draft.categories.map { it.name }))
            outState.putBoolean(STATE_HIDDEN, draft.hideFromBrowse)
            outState.putBoolean(STATE_IS_SSH, draft.isSsh)
        }
    }

    override fun onDestroy() {
        editorHandle?.dialog?.setOnDismissListener(null)
        editorHandle?.dialog?.dismiss()
        editorHandle = null
        super.onDestroy()
    }
}

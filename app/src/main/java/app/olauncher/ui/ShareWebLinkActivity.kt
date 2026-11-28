package app.olauncher.ui

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import app.olauncher.R
import app.olauncher.data.Prefs
import app.olauncher.data.WebLink
import app.olauncher.helper.isEinkDisplay
import app.olauncher.helper.showToast

/**
 * Share-sheet receiver for URLs (`ACTION_SEND`, `text/plain`): extracts an http(s) web address
 * from the shared text and opens [WebLinkEditor] over the calling app. Nothing is saved until the
 * user confirms with Save, and dismissing the sheet returns cleanly to the sharing app.
 */
class ShareWebLinkActivity : AppCompatActivity() {

    private var dialog: AlertDialog? = null

    override fun attachBaseContext(context: Context) {
        applyOverrideConfiguration(Configuration().apply {
            fontScale = context.resources.configuration.fontScale * Prefs(context).textSizeScale
        })
        super.attachBaseContext(context)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val prefs = Prefs(this)
        if (isEinkDisplay()) prefs.appTheme = AppCompatDelegate.MODE_NIGHT_NO
        AppCompatDelegate.setDefaultNightMode(prefs.appTheme)
        super.onCreate(savedInstanceState)

        val sharedIntent = intent
        if (sharedIntent?.action != Intent.ACTION_SEND || sharedIntent.type != "text/plain") {
            finish()
            return
        }

        val sharedText = sharedIntent.getStringExtra(Intent.EXTRA_TEXT)
        val sharedSubject = sharedIntent.getStringExtra(Intent.EXTRA_SUBJECT)
            ?: sharedIntent.getStringExtra(Intent.EXTRA_TITLE)
        val url = WebLink.extractSharedUrl(sharedText) ?: WebLink.extractSharedUrl(sharedSubject)
        if (url == null) {
            showToast(R.string.share_no_web_link)
            finish()
            return
        }

        val existing = prefs.webLinks.find { WebLink.sameAddress(it.url, url) }
        val suggestedLabel = if (existing == null) WebLink.suggestSharedLabel(sharedSubject, url) else null

        dialog = WebLinkEditor.show(
            context = this,
            prefs = prefs,
            existing = existing,
            address = if (existing == null) url else null,
            initialLabel = suggestedLabel,
            onDismiss = { if (!isFinishing) finish() },
            onChanged = {},
        )
    }

    override fun onDestroy() {
        dialog?.setOnDismissListener(null)
        dialog?.dismiss()
        dialog = null
        super.onDestroy()
    }
}

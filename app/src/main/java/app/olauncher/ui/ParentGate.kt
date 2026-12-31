package app.olauncher.ui

import android.content.Context
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AlertDialog
import app.olauncher.R
import app.olauncher.databinding.DialogParentGateBinding
import app.olauncher.helper.AttemptLimiter
import app.olauncher.helper.MathChallenge
import app.olauncher.helper.showToast

/**
 * The question a parent lock asks before it lets anyone through. There is no code to forget:
 * [MathChallenge] is something a grown-up can work out and a young child can't. It keeps small
 * hands out; it is not a security boundary.
 */
class ParentGate(private val context: Context, private val limiter: AttemptLimiter) {

    private var dialog: AlertDialog? = null

    /** Asks a question, and runs [onPassed] once it is answered correctly. */
    fun ask(onPassed: () -> Unit) {
        if (dialog?.isShowing == true) return
        if (limiter.remainingMs > 0) return showPause()

        val builder = AlertDialog.Builder(context)
        val view = DialogParentGateBinding.inflate(LayoutInflater.from(builder.context))
        var challenge = MathChallenge.next()
        fun showQuestion() {
            view.parentQuestion.text =
                context.getString(R.string.parent_gate_question, challenge.left, challenge.right)
        }
        showQuestion()
        val gate = builder
            .setTitle(R.string.parent_gate_title)
            .setView(view.root)
            .setPositiveButton(R.string.parent_gate_unlock, null)
            .setNegativeButton(android.R.string.cancel, null)
            .create()

        fun submit() {
            if (view.parentAnswer.text.isBlank()) return
            if (challenge.accepts(view.parentAnswer.text)) {
                limiter.pass()
                gate.dismiss()
                onPassed()
                return
            }
            limiter.miss()
            if (limiter.remainingMs > 0) {
                gate.dismiss()
                showPause()
                return
            }
            challenge = MathChallenge.next(previous = challenge)
            showQuestion()
            view.parentAnswer.text.clear()
            view.parentHint.setText(R.string.parent_gate_wrong)
        }
        view.parentAnswer.setOnEditorActionListener { _, actionId, event ->
            // The on-screen keyboard sends the action; a hardware Enter comes as a press and a release.
            if (actionId != EditorInfo.IME_ACTION_DONE && event == null) return@setOnEditorActionListener false
            if (event == null || event.action == KeyEvent.ACTION_DOWN) submit()
            true
        }
        dialog = gate
        gate.setOnDismissListener { if (dialog === gate) dialog = null }
        @Suppress("DEPRECATION") // The one way to have a dialog open with its keyboard up.
        gate.window?.setSoftInputMode(
            WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        )
        gate.show()
        // Set after show(), as a listener given to the builder always closes the dialog.
        gate.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener { submit() }
        view.parentAnswer.requestFocus()
    }

    fun dismiss() {
        dialog?.dismiss()
    }

    private fun showPause() {
        val seconds = ((limiter.remainingMs + 999) / 1000).toInt()
        context.showToast(context.resources.getQuantityString(R.plurals.parent_gate_pause, seconds, seconds))
    }
}

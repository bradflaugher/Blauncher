package app.olauncher.helper

import android.content.Context
import android.graphics.Typeface
import app.olauncher.R

/** The two weights the launcher draws names in: the theme's own everywhere, medium for what stands out. */
object Typefaces {
    val MEDIUM: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    /** Light on black, regular on white. */
    fun name(context: Context): Typeface = Typeface.create(context.getString(R.string.name_font), Typeface.NORMAL)

    fun forWeight(context: Context, bold: Boolean): Typeface = if (bold) MEDIUM else name(context)
}

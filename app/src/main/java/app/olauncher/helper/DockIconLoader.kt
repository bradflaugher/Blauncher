package app.olauncher.helper

import android.content.Context
import android.content.pm.LauncherApps
import android.content.res.ColorStateList
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.ColorInt
import app.olauncher.R
import app.olauncher.data.DockIconSource
import app.olauncher.data.DockIconStyle
import app.olauncher.data.HomeShortcut
import app.olauncher.data.ShortcutKind

/**
 * Renders a [HomeShortcut]'s icon into an [ImageView] using either Blauncher's built-in
 * monochrome vector pack, Android 15's [AdaptiveIconDrawable.getMonochrome] themed layer (with
 * an automatic grayscale fallback), or the app's native unthemed icon.
 */
object DockIconLoader {

    private val monochromeFilter = ColorMatrixColorFilter(
        ColorMatrix().apply { setSaturation(0f) }
    )

    fun bind(
        imageView: ImageView,
        shortcut: HomeShortcut,
        style: DockIconStyle,
        glyphPaddingPx: Int,
        appIconPaddingPx: Int,
    ) {
        val context = imageView.context
        val primaryColor = context.getColorFromAttr(R.attr.primaryColor)
        val tintColor = glyphTintColor(context, shortcut, style, primaryColor)

        if (shortcut.kind == ShortcutKind.APP && shortcut.packageName.isNotBlank()) {
            when (shortcut.iconSource) {
                DockIconSource.APP_ICON_MONO -> {
                    val icon = loadAppIcon(context, shortcut)
                    val adaptiveMono = (icon as? AdaptiveIconDrawable)?.monochrome?.mutate()
                    if (adaptiveMono != null) {
                        imageView.setPadding(appIconPaddingPx, appIconPaddingPx, appIconPaddingPx, appIconPaddingPx)
                        imageView.colorFilter = null
                        imageView.imageTintList = ColorStateList.valueOf(tintColor)
                        imageView.setImageDrawable(adaptiveMono)
                        return
                    }
                    if (icon != null) {
                        imageView.setPadding(appIconPaddingPx, appIconPaddingPx, appIconPaddingPx, appIconPaddingPx)
                        imageView.imageTintList = null
                        imageView.colorFilter = monochromeFilter
                        imageView.setImageDrawable(icon.mutate())
                        return
                    }
                }

                DockIconSource.APP_ICON_COLOR -> {
                    val icon = loadAppIcon(context, shortcut)
                    if (icon != null) {
                        imageView.setPadding(appIconPaddingPx, appIconPaddingPx, appIconPaddingPx, appIconPaddingPx)
                        imageView.imageTintList = null
                        imageView.colorFilter = null
                        imageView.setImageDrawable(icon)
                        return
                    }
                }

                DockIconSource.GLYPH -> Unit
            }
        }

        // Built-in vector glyph (also the clean fallback if an app icon couldn't be loaded).
        imageView.setPadding(glyphPaddingPx, glyphPaddingPx, glyphPaddingPx, glyphPaddingPx)
        imageView.colorFilter = null
        imageView.setImageResource(shortcut.glyph.icon)
        imageView.imageTintList = ColorStateList.valueOf(tintColor)
    }

    @ColorInt
    private fun glyphTintColor(
        context: Context,
        shortcut: HomeShortcut,
        style: DockIconStyle,
        @ColorInt primaryColor: Int,
    ): Int = when (style) {
        DockIconStyle.MONOCHROME -> primaryColor
        DockIconStyle.SOFT_TINT -> shortcut.glyph.accentColor(context.isDarkThemeOn())
    }

    private fun loadAppIcon(context: Context, shortcut: HomeShortcut): Drawable? {
        return try {
            val launcher = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val user = getUserHandleFromString(context, shortcut.user)
            val activities = launcher.getActivityList(shortcut.packageName, user)
            val match = activities.firstOrNull {
                !shortcut.activityClassName.isNullOrBlank() &&
                    it.componentName.className == shortcut.activityClassName
            } ?: activities.firstOrNull()
            match?.getBadgedIcon(context.resources.displayMetrics.densityDpi)
        } catch (_: Exception) {
            null
        }
    }
}

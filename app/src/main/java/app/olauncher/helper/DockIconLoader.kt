package app.olauncher.helper

import android.content.Context
import android.content.pm.LauncherApps
import android.content.res.ColorStateList
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import app.olauncher.R
import app.olauncher.data.DockIconSource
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
        glyphPaddingPx: Int,
        appIconPaddingPx: Int,
    ) {
        val context = imageView.context
        val primaryColor = context.getColorFromAttr(R.attr.primaryColor)

        if (shortcut.iconSource == DockIconSource.CUSTOM_SVG && shortcut.customIconId.isNotBlank()) {
            val custom = CustomSvgIcons.loadDrawable(context, shortcut.customIconId, primaryColor)
            if (custom != null) {
                imageView.setPadding(glyphPaddingPx, glyphPaddingPx, glyphPaddingPx, glyphPaddingPx)
                imageView.imageTintList = null
                imageView.colorFilter = null
                imageView.setImageDrawable(custom)
                return
            }
        }

        if (shortcut.kind == ShortcutKind.APP && shortcut.packageName.isNotBlank()) {
            when (shortcut.iconSource) {
                DockIconSource.APP_ICON_MONO -> {
                    val icon = loadAppIcon(context, shortcut)
                    val adaptiveMono = (icon as? AdaptiveIconDrawable)?.monochrome?.mutate()
                    if (adaptiveMono != null) {
                        imageView.setPadding(appIconPaddingPx, appIconPaddingPx, appIconPaddingPx, appIconPaddingPx)
                        imageView.colorFilter = null
                        imageView.imageTintList = ColorStateList.valueOf(primaryColor)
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

                DockIconSource.GLYPH, DockIconSource.CUSTOM_SVG, DockIconSource.CATEGORY -> Unit
            }
        }

        // Built-in vector glyph (also the clean fallback if an app icon couldn't be loaded).
        imageView.setPadding(glyphPaddingPx, glyphPaddingPx, glyphPaddingPx, glyphPaddingPx)
        imageView.colorFilter = null
        imageView.setImageResource(glyphRes(shortcut))
        imageView.imageTintList = ColorStateList.valueOf(primaryColor)
    }

    /** A folder button's icon, for its folder's tab. */
    fun folderIcon(context: Context, shortcut: HomeShortcut): Drawable? {
        val color = context.getColorFromAttr(R.attr.primaryColor)
        if (shortcut.iconSource == DockIconSource.CUSTOM_SVG) {
            CustomSvgIcons.loadDrawable(context, shortcut.customIconId, color)?.let { return it }
        }
        return AppCompatResources.getDrawable(context, glyphRes(shortcut))?.mutate()?.apply { setTint(color) }
    }

    /** Token that changes whenever [shortcut]'s rendered icon may differ (category glyph, SVG presence, or app APK). */
    fun iconSignature(context: Context, shortcut: HomeShortcut): String = when (shortcut.iconSource) {
        DockIconSource.CATEGORY -> "cat:${glyphRes(shortcut)}"
        DockIconSource.GLYPH -> "glyph:${shortcut.glyph.name}"
        DockIconSource.CUSTOM_SVG -> {
            val present = shortcut.customIconId.isNotBlank() &&
                CustomSvgIcons.labelFor(context, shortcut.customIconId) != null
            "svg:${shortcut.customIconId}:$present:${glyphRes(shortcut)}"
        }

        DockIconSource.APP_ICON_MONO, DockIconSource.APP_ICON_COLOR -> {
            val info = resolveActivity(context, shortcut)?.applicationInfo
            val stamp = info?.let { "${it.sourceDir}:${it.icon}" } ?: "none"
            "${shortcut.iconSource.name}:${shortcut.packageName}:${shortcut.activityClassName}:$stamp:${glyphRes(shortcut)}"
        }
    }

    @DrawableRes
    private fun glyphRes(shortcut: HomeShortcut): Int =
        shortcut.folder?.category?.iconRes?.takeIf { shortcut.iconSource == DockIconSource.CATEGORY }
            ?: shortcut.glyph.icon

    private fun resolveActivity(context: Context, shortcut: HomeShortcut) = try {
        val launcher = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val user = getUserHandleFromString(context, shortcut.user)
        val activities = launcher.getActivityList(shortcut.packageName, user)
        activities.firstOrNull {
            !shortcut.activityClassName.isNullOrBlank() &&
                it.componentName.className == shortcut.activityClassName
        } ?: activities.firstOrNull()
    } catch (_: Exception) {
        null
    }

    private fun loadAppIcon(context: Context, shortcut: HomeShortcut): Drawable? = try {
        resolveActivity(context, shortcut)?.getBadgedIcon(context.resources.displayMetrics.densityDpi)
    } catch (_: Exception) {
        null
    }
}

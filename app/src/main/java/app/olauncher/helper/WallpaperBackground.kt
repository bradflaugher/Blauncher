package app.olauncher.helper

import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

/**
 * The window background that lets the system wallpaper show through: it replaces every pixel with
 * a transparent one before anything else is drawn.
 *
 * A plain transparent color draws nothing at all and trusts the frame to start out empty. On some
 * devices (seen on a Samsung tablet) it starts out holding an earlier frame, so the app drawer
 * settled with a dim copy of its own opening animation behind the text. The shader keeps this a
 * real draw: a single color would be simplified back into the clear those devices skip. Its two
 * ends are one step of alpha apart, which can't be seen.
 */
class WallpaperBackground : Drawable() {

    private val paint = Paint().apply { blendMode = BlendMode.SRC }

    override fun onBoundsChange(bounds: Rect) {
        paint.shader = LinearGradient(
            0f, 0f, 0f, bounds.height().coerceAtLeast(1).toFloat(),
            Color.TRANSPARENT, Color.argb(1, 0, 0, 0), Shader.TileMode.CLAMP,
        )
    }

    override fun draw(canvas: Canvas) = canvas.drawRect(bounds, paint)

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

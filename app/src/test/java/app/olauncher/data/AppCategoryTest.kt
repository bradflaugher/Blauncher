package app.olauncher.data

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class AppCategoryTest {

    /** WCAG relative luminance of an opaque ARGB color. */
    private fun luminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val c = ((color shr shift) and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    private fun contrastOnBlack(color: Int): Double = (luminance(color) + 0.05) / 0.05

    @Test
    fun darkThemeColorsMeetTextContrastOnBlack() {
        AppCategory.entries.forEach { category ->
            val ratio = contrastOnBlack(category.color)
            assertTrue("${category.name} is only %.2f:1 on black".format(ratio), ratio >= 4.5)
        }
    }
}

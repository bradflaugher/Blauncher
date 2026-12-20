package app.olauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppCategoryTest {

    @Test
    fun everyCategoryHasUniqueDisplayNameAndGlyph() {
        val names = AppCategory.entries.map { it.displayName }
        assertEquals(AppCategory.entries.size, names.toSet().size)
        AppCategory.entries.forEach { category ->
            assertTrue("${category.name} has blank displayName", category.displayName.isNotBlank())
            assertTrue("${category.name} has invalid iconRes", category.iconRes != 0)
        }
    }
}

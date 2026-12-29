package app.olauncher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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

    @Test
    fun streamlinedCategoriesExcludeRemovedBucketsAndRenameChatToMessages() {
        assertEquals("Messages", AppCategory.COMMUNICATION.displayName)
        listOf("SLEEP", "MAIL", "SOCIAL", "PRODUCTIVITY", "OTHER").forEach { removed ->
            assertNull("$removed should no longer be a built-in category", AppCategory.builtInOrNull(removed))
        }
        assertEquals(15, AppCategory.entries.size)
    }
}

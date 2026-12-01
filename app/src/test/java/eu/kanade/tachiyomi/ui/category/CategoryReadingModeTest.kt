package eu.kanade.tachiyomi.ui.category

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import tachiyomi.domain.category.model.Category
import tachiyomi.domain.category.model.CategoryReadingMode

class CategoryReadingModeTest {

    private fun category(flags: Long) = Category(id = 1, name = "Comics", order = 0, flags = flags, hidden = false)

    @Test
    fun `reading mode round-trips without touching the sort bits`() {
        val sortFlags = 0b01111100L
        for (mode in 0..5) {
            val flags = CategoryReadingMode.withReadingMode(sortFlags, mode)
            assertEquals(mode, CategoryReadingMode.get(category(flags)))
            assertEquals(sortFlags, flags and CategoryReadingMode.MASK.inv())
        }
    }

    @Test
    fun `clearing a reading mode leaves none set`() {
        val flags = CategoryReadingMode.withReadingMode(CategoryReadingMode.withReadingMode(0b100L, 2), 0)
        assertEquals(0, CategoryReadingMode.get(category(flags)))
        assertEquals(0b100L, flags)
    }

    @Test
    fun `existing categories have none set`() {
        assertEquals(0, CategoryReadingMode.get(category(0b01000100L)))
    }
}

package eu.kanade.presentation.library.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The library's category pages: one each, or round and round. */
class LibraryPagesTest {

    @Test
    fun `without wrapping there's a page per category`() {
        val pages = LibraryPages(categoryCount = 2, wrap = false)
        assertEquals(2, pages.pageCount)
        assertEquals(1, pages.startPage(1))
        assertEquals(1, pages.pageFor(1, page = 0))
    }

    @Test
    fun `wrapping, past the last category is the first again - both ways`() {
        // Manga untagged, and comics: swipe right from comics, back to manga.
        val pages = LibraryPages(categoryCount = 2, wrap = true)
        val comics = pages.startPage(1)
        assertEquals(1, pages.categoryOf(comics))
        assertEquals("Past the last", 0, pages.categoryOf(comics + 1))
        assertEquals("Before the first", 1, pages.categoryOf(pages.startPage(0) - 1))
        assertTrue("Room to swipe a long way either way", comics > 500 && pages.pageCount - comics > 500)
    }

    @Test
    fun `wrapping, a tab goes to its category in the same lap`() {
        val pages = LibraryPages(categoryCount = 3, wrap = true)
        val page = pages.startPage(2) + 7
        val target = pages.pageFor(0, page)
        assertEquals(0, pages.categoryOf(target))
        assertTrue("Within the lap", page - target in 0..2)
    }

    @Test
    fun `one category doesn't wrap`() {
        val pages = LibraryPages(categoryCount = 1, wrap = true)
        assertFalse(pages.wraps)
        assertEquals(1, pages.pageCount)
        assertTrue(pages.shows(0, 0))
        assertFalse(pages.shows(1, 0))
    }
}

package eu.kanade.presentation.library.components

import androidx.compose.runtime.Immutable

/**
 * The library pager's pages, for [categoryCount] categories. Where they [wrap], swiping goes round
 * and round them - past the last is the first again - as many pages each way as anyone would swipe,
 * each showing category [categoryOf] it; otherwise there's a page per category.
 */
@Immutable
data class LibraryPages(val categoryCount: Int, val wrap: Boolean) {

    /** Whether swiping goes round: there have to be categories to go round. */
    val wraps: Boolean get() = wrap && categoryCount > 1

    val pageCount: Int get() = if (wraps) categoryCount * LAPS else categoryCount

    /** The category [page] shows. */
    fun categoryOf(page: Int): Int = if (categoryCount <= 0) 0 else page.mod(categoryCount)

    /** The page to start on for [category]: in the middle where they wrap, so there's room both ways. */
    fun startPage(category: Int): Int {
        val coerced = category.coerceIn(0, (categoryCount - 1).coerceAtLeast(0))
        return if (wraps) categoryCount * (LAPS / 2) + coerced else coerced
    }

    /** The page for [category] in the same lap as [page] - where a tab goes. */
    fun pageFor(category: Int, page: Int): Int = if (wraps) page - categoryOf(page) + category else category

    /** Whether [page] shows [category], and is one of these pages. */
    fun shows(page: Int, category: Int): Boolean = page in 0 until pageCount && categoryOf(page) == category

    private companion object {
        /** Times round the categories there's room for: a thousand, half each way. */
        const val LAPS = 1000
    }
}

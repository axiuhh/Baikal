package tachiyomi.domain.category.model

/**
 * A manga category's default reading mode, for series in it without one of their own: kept in
 * the category's flags, so it travels with backups, above the bits the library sort uses.
 * The value is a reader `ReadingMode.flagValue`; 0 means none set.
 */
object CategoryReadingMode {
    private const val SHIFT = 40
    const val MASK: Long = 0x7L shl SHIFT

    fun get(category: Category): Int = ((category.flags and MASK) shr SHIFT).toInt()

    fun withReadingMode(flags: Long, readingMode: Int): Long =
        (flags and MASK.inv()) or ((readingMode.toLong() and 0x7L) shl SHIFT)
}

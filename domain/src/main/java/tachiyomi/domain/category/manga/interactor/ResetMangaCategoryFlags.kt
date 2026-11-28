package tachiyomi.domain.category.manga.interactor

import tachiyomi.domain.category.manga.repository.MangaCategoryRepository
import tachiyomi.domain.category.model.CategoryReadingMode
import tachiyomi.domain.category.model.CategoryUpdate
import tachiyomi.domain.library.model.plus
import tachiyomi.domain.library.service.LibraryPreferences

class ResetMangaCategoryFlags(
    private val preferences: LibraryPreferences,
    private val categoryRepository: MangaCategoryRepository,
) {

    suspend fun await() {
        val sort = preferences.mangaSortingMode().get()
        val sortFlags = sort.type + sort.direction
        // Each category's own reading mode is kept: only the sort is reset.
        categoryRepository.updatePartialMangaCategories(
            categoryRepository.getAllMangaCategories().map { category ->
                CategoryUpdate(
                    id = category.id,
                    flags = (category.flags and CategoryReadingMode.MASK) or
                        (sortFlags and CategoryReadingMode.MASK.inv()),
                )
            },
        )
    }
}

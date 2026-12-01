package eu.kanade.tachiyomi.ui.completed

import androidx.compose.runtime.Immutable
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.ui.continuing.ShelfEntry
import eu.kanade.tachiyomi.ui.continuing.excludedEntries
import eu.kanade.tachiyomi.ui.continuing.hide
import eu.kanade.tachiyomi.ui.continuing.parseHidden
import eu.kanade.tachiyomi.ui.continuing.shelfKey
import eu.kanade.tachiyomi.ui.continuing.shelfTitles
import eu.kanade.tachiyomi.ui.continuing.unhide
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import tachiyomi.domain.entries.anime.interactor.GetLibraryAnime
import tachiyomi.domain.entries.anime.model.asAnimeCover
import tachiyomi.domain.entries.manga.interactor.GetLibraryManga
import tachiyomi.domain.entries.manga.model.asMangaCover
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.library.manga.LibraryManga
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.get

/** A series finished: every chapter read, or every episode watched - its star earned. */
@Immutable
data class CompletedItem(
    val id: Long,
    val isAnime: Boolean,
    val title: String,
    val cover: Any,
    /** Chapters or episodes, all of them done. */
    val total: Long,
    /** When the last of them was read or watched, in epoch milliseconds - when the star was earned. */
    val finishedAt: Long,
    /** Still coming out: caught up for now, with more to come. */
    val ongoing: Boolean,
)

enum class CompletedFilter { ALL, ANIME, MANGA }

/** Every one done: there are some, and none left. */
internal fun LibraryManga.isCompleted(): Boolean = totalChapters > 0 && readCount >= totalChapters

internal fun LibraryAnime.isCompleted(): Boolean = totalCount > 0 && seenCount >= totalCount

/** How a series is kept in the hidden and excluded sets: its kind and id. */
internal val CompletedItem.hiddenKey: String get() = shelfKey(isAnime, id)

/**
 * Every series finished, most recently finished first - each once, whatever its categories - but
 * for those taken off, until finished again after that ([hidden]), and those kept off ([excluded]).
 */
internal fun completedItems(
    manga: List<LibraryManga>,
    anime: List<LibraryAnime>,
    hidden: Map<String, Long> = emptyMap(),
    excluded: Set<String> = emptySet(),
): List<CompletedItem> {
    val read = manga.filter { it.isCompleted() }.distinctBy { it.id }.map {
        CompletedItem(
            id = it.id,
            isAnime = false,
            title = it.manga.title,
            cover = it.manga.asMangaCover(),
            total = it.totalChapters,
            finishedAt = it.lastRead,
            ongoing = it.manga.status == SManga.ONGOING.toLong(),
        )
    }
    val watched = anime.filter { it.isCompleted() }.distinctBy { it.id }.map {
        CompletedItem(
            id = it.id,
            isAnime = true,
            title = it.anime.title,
            cover = it.anime.asAnimeCover(),
            total = it.totalCount,
            finishedAt = it.lastSeen,
            ongoing = it.anime.status == SAnime.ONGOING.toLong(),
        )
    }
    return (read + watched)
        .filter { item -> item.hiddenKey !in excluded }
        .filter { item -> hidden[item.hiddenKey]?.let { item.finishedAt > it } ?: true }
        .sortedByDescending { it.finishedAt }
}

class CompletedScreenModel(
    getLibraryManga: GetLibraryManga = Injekt.get(),
    getLibraryAnime: GetLibraryAnime = Injekt.get(),
    private val uiPreferences: UiPreferences = Injekt.get(),
) : StateScreenModel<CompletedScreenModel.State>(State()) {

    @Immutable
    data class State(
        val loading: Boolean = true,
        val items: ImmutableList<CompletedItem> = persistentListOf(),
        val filter: CompletedFilter = CompletedFilter.ALL,
        /** Series kept off this page. */
        val excluded: ImmutableList<ShelfEntry> = persistentListOf(),
    ) {
        val shown: List<CompletedItem>
            get() = when (filter) {
                CompletedFilter.ALL -> items
                CompletedFilter.ANIME -> items.filter { it.isAnime }
                CompletedFilter.MANGA -> items.filterNot { it.isAnime }
            }

        /** Episodes watched in the shows finished. */
        val episodes: Long get() = items.filter { it.isAnime }.sumOf { it.total }

        /** Chapters read in the series finished. */
        val chapters: Long get() = items.filterNot { it.isAnime }.sumOf { it.total }
    }

    init {
        uiPreferences.splitShelfExcluded()
        screenModelScope.launch {
            combine(
                getLibraryManga.subscribe(),
                getLibraryAnime.subscribe(),
                uiPreferences.completedHidden().changes(),
                uiPreferences.completedExcluded().changes(),
            ) { manga, anime, hidden, excluded ->
                completedItems(manga, anime, parseHidden(hidden), excluded) to
                    excludedEntries(excluded, shelfTitles(manga, anime))
            }.collect { (items, excluded) ->
                mutableState.update {
                    it.copy(loading = false, items = items.toImmutableList(), excluded = excluded.toImmutableList())
                }
            }
        }
    }

    /** Takes [items] off the page - until finished again - and those in [exclude] off it for good. */
    fun remove(items: List<CompletedItem>, exclude: Set<String> = emptySet()) {
        uiPreferences.completedHidden().hide(items.map { it.hiddenKey })
        if (exclude.isNotEmpty()) uiPreferences.completedExcluded().let { it.set(it.get() + exclude) }
    }

    /** Puts [items] back, as they were - [excluded] among them no longer kept off. */
    fun restore(items: List<CompletedItem>, excluded: Set<String> = emptySet()) {
        uiPreferences.completedHidden().unhide(items.map { it.hiddenKey })
        if (excluded.isNotEmpty()) uiPreferences.completedExcluded().let { it.set(it.get() - excluded) }
    }

    /** Lets [entry] back onto this page. */
    fun include(entry: ShelfEntry) {
        uiPreferences.completedExcluded().let { it.set(it.get() - entry.key) }
    }

    fun setFilter(filter: CompletedFilter) {
        mutableState.update { it.copy(filter = filter) }
    }
}

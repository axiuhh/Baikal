package eu.kanade.tachiyomi.ui.continuing

import androidx.compose.runtime.Immutable
import cafe.adriel.voyager.core.model.StateScreenModel
import cafe.adriel.voyager.core.model.screenModelScope
import eu.kanade.domain.ui.UiPreferences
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

/** A series on the go: started, not finished. */
@Immutable
data class ContinueItem(
    val id: Long,
    val isAnime: Boolean,
    val title: String,
    val cover: Any,
    /** Chapters read, or episodes watched. */
    val done: Long,
    val total: Long,
    /** When it was last read or watched, in epoch milliseconds. */
    val lastActivity: Long,
    /** A chapter or episode came out - came into the library - since it was last read or watched. */
    val hasNew: Boolean = false,
) {
    val left: Long get() = (total - done).coerceAtLeast(0)
    val progress: Float get() = if (total <= 0) 0f else (done.toFloat() / total).coerceIn(0f, 1f)
}

enum class ContinueFilter { ALL, ANIME, MANGA }

/** Whether a library series is on the go: started - read, or partly - and with more to go. */
internal fun LibraryManga.isOnTheGo(): Boolean = (readCount > 0 || lastRead > 0) && unreadCount > 0

internal fun LibraryAnime.isOnTheGo(): Boolean = (seenCount > 0 || lastSeen > 0) && unseenCount > 0

/**
 * Whether something's come out since the series was last read or watched: its newest chapter or
 * episode came into the library after that - and there's still one to go.
 */
internal fun hasNewSince(fetchedAt: Long, lastActivity: Long, left: Long): Boolean =
    left > 0 && lastActivity > 0 && fetchedAt > lastActivity

/** How a series is kept in the hidden and excluded sets: its kind and id. */
internal val ContinueItem.hiddenKey: String get() = shelfKey(isAnime, id)

/** Each library series' title, by its key: for the excluded list, of series not on the page. */
internal fun shelfTitles(manga: List<LibraryManga>, anime: List<LibraryAnime>): Map<String, String> =
    manga.associate { shelfKey(false, it.id) to it.manga.title } +
        anime.associate { shelfKey(true, it.id) to it.anime.title }

/** The [excluded] keys as entries, titled, in title order: those still in the library. */
internal fun excludedEntries(excluded: Set<String>, titles: Map<String, String>): List<ShelfEntry> =
    excluded.mapNotNull { key -> titles[key]?.let { ShelfEntry(key, it) } }.sortedBy { it.title.lowercase() }

/**
 * Every series on the go, most recently read or watched first: each once, whatever its categories -
 * but for those taken off, until they're read or watched again after that ([hidden]), and those
 * kept off for good ([excluded]).
 */
internal fun continueItems(
    manga: List<LibraryManga>,
    anime: List<LibraryAnime>,
    hidden: Map<String, Long> = emptyMap(),
    excluded: Set<String> = emptySet(),
): List<ContinueItem> {
    val reading = manga.filter { it.isOnTheGo() }.distinctBy { it.id }.map {
        ContinueItem(
            id = it.id,
            isAnime = false,
            title = it.manga.title,
            cover = it.manga.asMangaCover(),
            done = it.readCount,
            total = it.totalChapters,
            lastActivity = it.lastRead,
            hasNew = hasNewSince(it.chapterFetchedAt, it.lastRead, it.unreadCount),
        )
    }
    val watching = anime.filter { it.isOnTheGo() }.distinctBy { it.id }.map {
        ContinueItem(
            id = it.id,
            isAnime = true,
            title = it.anime.title,
            cover = it.anime.asAnimeCover(),
            done = it.seenCount,
            total = it.totalCount,
            lastActivity = it.lastSeen,
            hasNew = hasNewSince(it.episodeFetchedAt, it.lastSeen, it.unseenCount),
        )
    }
    return (reading + watching)
        .filter { item -> item.hiddenKey !in excluded }
        .filter { item -> hidden[item.hiddenKey]?.let { item.lastActivity > it } ?: true }
        .sortedByDescending { it.lastActivity }
}

class ContinueScreenModel(
    getLibraryManga: GetLibraryManga = Injekt.get(),
    getLibraryAnime: GetLibraryAnime = Injekt.get(),
    private val uiPreferences: UiPreferences = Injekt.get(),
) : StateScreenModel<ContinueScreenModel.State>(State()) {

    @Immutable
    data class State(
        val loading: Boolean = true,
        val items: ImmutableList<ContinueItem> = persistentListOf(),
        val filter: ContinueFilter = ContinueFilter.ALL,
        /** Series kept off this page. */
        val excluded: ImmutableList<ShelfEntry> = persistentListOf(),
        /** Those with something new first; otherwise, most recently read or watched first. */
        val newFirst: Boolean = false,
    ) {
        val shown: List<ContinueItem>
            get() = when (filter) {
                ContinueFilter.ALL -> items
                ContinueFilter.ANIME -> items.filter { it.isAnime }
                ContinueFilter.MANGA -> items.filterNot { it.isAnime }
            }.let { shown -> if (newFirst) shown.sortedByDescending { it.hasNew } else shown }
    }

    init {
        uiPreferences.splitShelfExcluded()
        screenModelScope.launch {
            combine(
                getLibraryManga.subscribe(),
                getLibraryAnime.subscribe(),
                uiPreferences.continueHidden().changes(),
                uiPreferences.continueExcluded().changes(),
            ) { manga, anime, hidden, excluded ->
                continueItems(manga, anime, parseHidden(hidden), excluded) to
                    excludedEntries(excluded, shelfTitles(manga, anime))
            }
                .collect { (items, excluded) ->
                    mutableState.update {
                        it.copy(
                            loading = false,
                            items = items.toImmutableList(),
                            excluded = excluded.toImmutableList(),
                        )
                    }
                }
        }
        screenModelScope.launch {
            uiPreferences.continueNewFirst().changes().collect { newFirst ->
                mutableState.update { it.copy(newFirst = newFirst) }
            }
        }
    }

    fun setNewFirst(newFirst: Boolean) {
        uiPreferences.continueNewFirst().set(newFirst)
    }

    /**
     * Takes [items] off the page - until they're read or watched again - and those of them in
     * [exclude] off it for good.
     */
    fun remove(items: List<ContinueItem>, exclude: Set<String> = emptySet()) {
        uiPreferences.continueHidden().hide(items.map { it.hiddenKey })
        if (exclude.isNotEmpty()) uiPreferences.continueExcluded().let { it.set(it.get() + exclude) }
    }

    /** Puts [items] back, as they were - [excluded] among them no longer kept off. */
    fun restore(items: List<ContinueItem>, excluded: Set<String> = emptySet()) {
        uiPreferences.continueHidden().unhide(items.map { it.hiddenKey })
        if (excluded.isNotEmpty()) uiPreferences.continueExcluded().let { it.set(it.get() - excluded) }
    }

    /** Lets [entry] back onto this page. */
    fun include(entry: ShelfEntry) {
        uiPreferences.continueExcluded().let { it.set(it.get() - entry.key) }
    }

    fun setFilter(filter: ContinueFilter) {
        mutableState.update { it.copy(filter = filter) }
    }
}

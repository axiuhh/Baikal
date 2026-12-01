package eu.kanade.tachiyomi.ui.completed

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertAny
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.theme.TachiyomiTheme
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.entries.anime.model.Anime
import tachiyomi.domain.entries.manga.model.Manga
import tachiyomi.domain.library.anime.LibraryAnime
import tachiyomi.domain.library.manga.LibraryManga
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** The Completed page: every series finished, each with its star. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class CompletedTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun manga(
        id: Long,
        title: String,
        read: Long,
        total: Long,
        lastRead: Long,
        category: Long = 0,
        status: Long = 0,
    ) = LibraryManga(
        manga = Manga.create().copy(id = id, title = title, status = status),
        category = category,
        totalChapters = total,
        readCount = read,
        bookmarkCount = 0,
        latestUpload = 0,
        chapterFetchedAt = 0,
        lastRead = lastRead,
    )

    private fun anime(id: Long, title: String, seen: Long, total: Long, lastSeen: Long) = LibraryAnime(
        anime = Anime.create().copy(id = id, title = title),
        category = 0,
        totalCount = total,
        seenCount = seen,
        bookmarkCount = 0,
        fillermarkCount = 0,
        latestUpload = 0,
        episodeFetchedAt = 0,
        lastSeen = lastSeen,
    )

    private val library = listOf(
        manga(1, "Finished manga", read = 10, total = 10, lastRead = 100),
        // In two categories: one star.
        manga(1, "Finished manga", read = 10, total = 10, lastRead = 100, category = 5),
        manga(2, "Halfway", read = 5, total = 10, lastRead = 300),
        // Nothing out yet: nothing to finish.
        manga(3, "No chapters", read = 0, total = 0, lastRead = 0),
        manga(4, "Caught up", read = 7, total = 7, lastRead = 50, status = 1),
    )
    private val animeLibrary = listOf(
        anime(10, "Finished show", seen = 12, total = 12, lastSeen = 400),
        anime(11, "Watching", seen = 3, total = 12, lastSeen = 500),
    )

    @Test
    fun `finished is every one done - each once, most recently finished first`() {
        val items = completedItems(library, animeLibrary)
        assertEquals(listOf("Finished show", "Finished manga", "Caught up"), items.map { it.title })
        assertTrue(items.last().ongoing)
        // Taken off, until finished again after; kept off, for good.
        assertEquals(
            listOf("Finished show", "Caught up"),
            completedItems(library, animeLibrary, hidden = mapOf("m:1" to 200L)).map { it.title },
        )
        assertEquals(
            listOf("Finished manga", "Caught up"),
            completedItems(library, animeLibrary, excluded = setOf("a:10")).map { it.title },
        )
    }

    @Test
    fun `the page shows the tally, the stars, and opens a series`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        val state = CompletedScreenModel.State(
            loading = false,
            items = completedItems(library, animeLibrary).toImmutableList(),
        )
        var opened: CompletedItem? = null
        var filter: CompletedFilter? = null
        compose.setContent {
            TachiyomiTheme {
                CompletedList(
                    state = state,
                    padding = PaddingValues(),
                    onFilter = { filter = it },
                    onOpen = { opened = it },
                )
            }
        }
        compose.onNodeWithText("3 completed").assertExists()
        compose.onNodeWithText("12 episodes and 17 chapters, all done").assertExists()
        compose.onNodeWithTag("completed_nerpa").assertExists()
        compose.onNodeWithText("Watched all 12 episodes").assertExists()
        // Further down the list: the series still coming out.
        compose.onNodeWithTag("completed_list").performScrollToNode(hasText("Caught up · more coming"))
        compose.onAllNodesWithTag("completed_item").assertAny(hasText("Caught up", substring = true))
        compose.onNodeWithText("Finished manga").performScrollTo().performClick()
        assertEquals(1L, opened?.id)
        compose.onNodeWithTag("completed_list").performScrollToIndex(0)
        compose.onNodeWithText("Anime").performClick()
        assertEquals(CompletedFilter.ANIME, filter)
        // Nerpa's two faces take the same room: the summary doesn't shift as they change.
        val before = compose.onNodeWithTag("completed_nerpa").fetchSemanticsNode().size
        compose.mainClock.advanceTimeBy(3_500)
        assertEquals(before, compose.onNodeWithTag("completed_nerpa").fetchSemanticsNode().size)
    }
}

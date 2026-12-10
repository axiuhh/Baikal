package eu.kanade.tachiyomi.ui.continuing

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.theme.TachiyomiTheme
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
import uy.kohesive.injekt.api.get

/** The Continue page: what's on the go, newest first, and picking one up. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class ContinueTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun manga(
        id: Long,
        title: String,
        read: Long,
        total: Long,
        lastRead: Long,
        category: Long = 0,
        fetchedAt: Long = 0,
    ) =
        LibraryManga(
            manga = Manga.create().copy(id = id, title = title),
            category = category,
            totalChapters = total,
            readCount = read,
            bookmarkCount = 0,
            latestUpload = 0,
            chapterFetchedAt = fetchedAt,
            lastRead = lastRead,
        )

    private fun anime(id: Long, title: String, seen: Long, total: Long, lastSeen: Long, fetchedAt: Long = 0) =
        LibraryAnime(
            anime = Anime.create().copy(id = id, title = title),
            category = 0,
            totalCount = total,
            seenCount = seen,
            bookmarkCount = 0,
            fillermarkCount = 0,
            latestUpload = 0,
            episodeFetchedAt = fetchedAt,
            lastSeen = lastSeen,
        )

    private val library = listOf(
        manga(1, "Started manga", read = 3, total = 10, lastRead = 100),
        // In two categories: listed once.
        manga(1, "Started manga", read = 3, total = 10, lastRead = 100, category = 5),
        manga(2, "Not started", read = 0, total = 10, lastRead = 0),
        manga(3, "Finished", read = 10, total = 10, lastRead = 500),
        // Partway into the first chapter: on the go too.
        manga(4, "Just opened", read = 0, total = 8, lastRead = 50),
    )
    private val animeLibrary = listOf(
        anime(10, "Watching", seen = 5, total = 12, lastSeen = 300),
        anime(11, "Done watching", seen = 12, total = 12, lastSeen = 400),
    )

    @Test
    fun `on the go is started and not finished - each once, newest first`() {
        val items = continueItems(library, animeLibrary)
        assertEquals(listOf("Watching", "Started manga", "Just opened"), items.map { it.title })
        assertEquals(7L, items[1].left)
        assertEquals(0.3f, items[1].progress, 0.001f)
    }

    @Test
    fun `something out since last read or watched is new`() {
        val items = continueItems(
            listOf(
                // Chapters came in after it was last read.
                manga(1, "New chapters", read = 3, total = 10, lastRead = 100, fetchedAt = 200),
                // All in before it was last read.
                manga(2, "Nothing new", read = 3, total = 10, lastRead = 300, fetchedAt = 200),
            ),
            listOf(
                anime(10, "New episode", seen = 5, total = 12, lastSeen = 50, fetchedAt = 400),
                anime(11, "Same as ever", seen = 5, total = 12, lastSeen = 500, fetchedAt = 400),
            ),
        ).associateBy { it.title }
        assertTrue(items.getValue("New chapters").hasNew)
        assertFalse(items.getValue("Nothing new").hasNew)
        assertTrue(items.getValue("New episode").hasNew)
        assertFalse(items.getValue("Same as ever").hasNew)
        // Nothing left to read: nothing new to it.
        assertFalse(hasNewSince(fetchedAt = 200, lastActivity = 100, left = 0))
    }

    @Test
    fun `new ones are marked, and can come first`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        val items = continueItems(
            listOf(manga(1, "Older but new", read = 3, total = 10, lastRead = 100, fetchedAt = 200)),
            listOf(anime(10, "Recent", seen = 5, total = 12, lastSeen = 900, fetchedAt = 400)),
        ).toImmutableList()
        val recent = ContinueScreenModel.State(loading = false, items = items)
        assertEquals(listOf("Recent", "Older but new"), recent.shown.map { it.title })
        val newFirst = recent.copy(newFirst = true)
        assertEquals(listOf("Older but new", "Recent"), newFirst.shown.map { it.title })

        compose.setContent {
            TachiyomiTheme {
                ContinueList(state = newFirst, padding = PaddingValues(), onFilter = {}, onOpen = {}, onResume = {})
            }
        }
        compose.onAllNodesWithTag("continue_new", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithText("New chapter").assertExists()
    }

    @Test
    fun `the page lists them, filters them, and opens and resumes them`() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        var state = ContinueScreenModel.State(
            loading = false,
            items = continueItems(library, animeLibrary).toImmutableList(),
        )
        var opened: ContinueItem? = null
        var resumed: ContinueItem? = null
        compose.setContent {
            TachiyomiTheme {
                ContinueList(
                    state = state,
                    padding = PaddingValues(),
                    onFilter = {},
                    onOpen = { opened = it },
                    onResume = { resumed = it },
                )
            }
        }
        compose.onAllNodesWithTag("continue_item").assertCountEquals(3)
        compose.onNodeWithText("5 of 12 episodes · 7 to go").assertExists()
        compose.onNodeWithText("3 of 10 chapters · 7 to go").assertExists()
        compose.onNodeWithText("Watching").performClick()
        assertEquals(10L, opened?.id)
        compose.onAllNodesWithText("Read")[0].performClick()
        assertEquals("Started manga", resumed?.title)
    }

    @Test
    fun `a series taken off stays off - until it's read or watched again`() {
        // Taken off at 200: "Started manga" (last read 100) stays off; "Watching" (300) was since.
        val hidden = parseHidden(setOf("m:1:200", "a:10:200", "nonsense"))
        val items = continueItems(library, animeLibrary, hidden)
        assertEquals(listOf("Watching", "Just opened"), items.map { it.title })
    }

    @Test
    fun `a series kept off stays off, whatever's read`() {
        val items = continueItems(library, animeLibrary, excluded = setOf("a:10"))
        assertEquals(listOf("Started manga", "Just opened"), items.map { it.title })
        val titles = shelfTitles(library, animeLibrary)
        assertEquals(listOf(ShelfEntry("a:10", "Watching")), excludedEntries(setOf("a:10", "m:999"), titles))
    }

    @Test
    fun `holding one picks it - then a tap picks another, rather than opening it`() {
        runCatching {
            Injekt.get<UiPreferences>()
        }.onFailure { Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore())) }
        var selected by mutableStateOf(emptySet<String>())
        var opened: ContinueItem? = null
        compose.setContent {
            TachiyomiTheme {
                ContinueList(
                    state = ContinueScreenModel.State(
                        loading = false,
                        items = continueItems(library, animeLibrary).toImmutableList(),
                    ),
                    padding = PaddingValues(),
                    onFilter = {},
                    onOpen = { opened = it },
                    onResume = {},
                    selected = selected,
                    onToggle = { item ->
                        selected =
                            if (item.hiddenKey in selected) selected - item.hiddenKey else selected + item.hiddenKey
                    },
                )
            }
        }
        // No X on each any more.
        compose.onAllNodesWithContentDescription("Remove from Continue").assertCountEquals(0)
        compose.onNodeWithText("Watching").performTouchInput { longClick() }
        assertEquals(setOf("a:10"), selected)
        compose.onNodeWithText("Started manga").performClick()
        assertEquals(setOf("a:10", "m:1"), selected)
        assertEquals(null, opened)
    }

    @Test
    fun `removing asks, for each, whether to keep it off for good`() {
        runCatching {
            Injekt.get<UiPreferences>()
        }.onFailure { Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore())) }
        var excluded: Set<String>? = null
        compose.setContent {
            TachiyomiTheme {
                ShelfRemoveDialog(
                    shelf = "Continue",
                    comesBack = "They come back if you read or watch them again.",
                    picked = listOf(ShelfEntry("a:10", "Watching"), ShelfEntry("m:1", "Started manga")),
                    onConfirm = { excluded = it },
                    onDismiss = {},
                )
            }
        }
        compose.onNodeWithText("Remove 2 from Continue?").assertExists()
        compose.onNodeWithTag("shelf_exclude_m:1").performClick()
        compose.onNodeWithText("Remove").performClick()
        assertEquals(setOf("m:1"), excluded)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `with a controller, right from a row reaches its Watch button`() {
        runCatching {
            Injekt.get<UiPreferences>()
        }.onFailure { Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore())) }
        var resumed: ContinueItem? = null
        compose.setContent {
            TachiyomiTheme {
                ContinueList(
                    state = ContinueScreenModel.State(
                        loading = false,
                        items = continueItems(library, animeLibrary).toImmutableList(),
                    ),
                    padding = PaddingValues(),
                    onFilter = {},
                    onOpen = {},
                    onResume = { resumed = it },
                )
            }
        }
        compose.onAllNodesWithTag("continue_item")[0].requestFocus()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        compose.onAllNodesWithText("Watch")[0].assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        assertEquals("Watching", resumed?.title)
    }
}

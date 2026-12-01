package eu.kanade.presentation.effects

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.entries.anime.components.AnimeEpisodeListItem
import eu.kanade.presentation.entries.anime.components.EpisodeDownloadAction
import eu.kanade.presentation.entries.manga.components.ChapterDownloadAction
import eu.kanade.presentation.entries.manga.components.MangaChapterListItem
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.data.download.anime.model.AnimeDownload
import eu.kanade.tachiyomi.data.download.manga.model.MangaDownload
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import tachiyomi.domain.library.service.LibraryPreferences
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** Downloading one chapter or episode with a controller: right from its row to its download button. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class EntryDownloadControllerTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var inputMode: InputModeManager

    @Before
    fun setUp() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
    }

    @OptIn(ExperimentalTestApi::class)
    private fun rightThenA(title: String): Unit = run {
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithText(title).requestFocus()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        compose.onAllNodesWithContentDescription("Download")[0].assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        // And left, back to the row.
        compose.onRoot().performKeyInput { pressKey(Key.DirectionLeft) }
        compose.waitForIdle()
        compose.onNodeWithText(title).assertIsFocused()
    }

    @Test
    fun `a chapter downloads with a controller`() {
        var action: ChapterDownloadAction? = null
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                Column {
                    MangaChapterListItem(
                        title = "Chapter 1",
                        date = null,
                        readProgress = null,
                        scanlator = null,
                        read = false,
                        bookmark = false,
                        selected = false,
                        downloadIndicatorEnabled = true,
                        downloadStateProvider = { MangaDownload.State.NOT_DOWNLOADED },
                        downloadProgressProvider = { 0 },
                        chapterSwipeStartAction = LibraryPreferences.ChapterSwipeAction.Disabled,
                        chapterSwipeEndAction = LibraryPreferences.ChapterSwipeAction.Disabled,
                        onLongClick = {},
                        onClick = {},
                        onDownloadClick = { action = it },
                        onChapterSwipe = {},
                    )
                }
            }
        }
        rightThenA("Chapter 1")
        assertEquals(ChapterDownloadAction.START, action)
    }

    @Test
    fun `an episode downloads with a controller`() {
        var action: EpisodeDownloadAction? = null
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                Column {
                    AnimeEpisodeListItem(
                        title = "Episode 1",
                        date = null,
                        watchProgress = null,
                        scanlator = null,
                        summary = null,
                        previewUrl = null,
                        seen = false,
                        bookmark = false,
                        fillermark = false,
                        selected = false,
                        isAnyEpisodeSelected = false,
                        downloadIndicatorEnabled = true,
                        downloadStateProvider = { AnimeDownload.State.NOT_DOWNLOADED },
                        downloadProgressProvider = { 0 },
                        episodeSwipeStartAction = LibraryPreferences.EpisodeSwipeAction.Disabled,
                        episodeSwipeEndAction = LibraryPreferences.EpisodeSwipeAction.Disabled,
                        onLongClick = {},
                        onClick = {},
                        onDownloadClick = { action = it },
                        onEpisodeSwipe = {},
                    )
                }
            }
        }
        rightThenA("Episode 1")
        assertEquals(EpisodeDownloadAction.START, action)
    }
}

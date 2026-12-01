package eu.kanade.presentation.effects

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.entries.components.ItemHeader
import eu.kanade.presentation.entries.components.JumpToBottomButton
import eu.kanade.presentation.entries.components.rememberJumpToBottom
import eu.kanade.presentation.theme.TachiyomiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** "Jump to bottom" on a series' chapters: labelled, lined up with the downloads, and a controller's. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class JumpToBottomTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var inputMode: InputModeManager
    private lateinit var list: LazyListState
    private val lastChapter = FocusRequester()

    @Before
    fun setUp() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                list = rememberLazyListState()
                val jump = rememberJumpToBottom(
                    scrollToEnd = { list.scrollToItem(list.layoutInfo.totalItemsCount - 1) },
                    landOn = lastChapter,
                )
                LazyColumn(state = list, modifier = Modifier.height(600.dp)) {
                    item {
                        ItemHeader(
                            enabled = true,
                            itemCount = 60,
                            missingItemsCount = 0,
                            onClick = {},
                            isManga = true,
                            trailing = {
                                JumpToBottomButton(onClick = jump)
                            },
                        )
                    }
                    items(60) { row ->
                        // As a chapter row: its download button 8dp from the end, 40dp across.
                        Row(
                            Modifier.fillMaxWidth().testTag("chapter-$row")
                                .then(if (row == 59) Modifier.focusRequester(lastChapter) else Modifier)
                                .clickable {}
                                .padding(start = 16.dp, end = 8.dp),
                        ) {
                            Text("Chapter $row", Modifier.weight(1f).height(48.dp))
                            Box(Modifier.size(40.dp).testTag("download-$row").clickable {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun focusedTag(): String? = compose.onAllNodes(isFocused()).fetchSemanticsNodes()
        .firstOrNull()?.config?.getOrNull(SemanticsProperties.TestTag)

    @Test
    fun `it says what it does, its arrows lined up with the download buttons`() {
        compose.onNodeWithText("Jump to bottom").assertExists()
        val button = compose.onNodeWithTag("jump_to_bottom").getBoundsInRoot()
        val download = compose.onNodeWithTag("download-0").getBoundsInRoot()
        println("Jump ends at ${button.right}, download ends at ${download.right}")
        assertEquals("Same right edge as the downloads", download.right.value, button.right.value, 0.5f)
    }

    @Test
    fun `a tap goes to the last chapter`() {
        compose.onNodeWithTag("jump_to_bottom").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("chapter-59").assertExists()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `a controller gets to it from the first chapter, and goes down with it`() {
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithTag("chapter-0").requestFocus()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        compose.waitForIdle()
        if (focusedTag() != "jump_to_bottom") compose.onRoot().performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        println("Up from the first chapter, then right: ${focusedTag()}")
        compose.onNodeWithTag("jump_to_bottom").assertIsFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        val focused = focusedTag()
        println("After jumping: $focused")
        assertEquals("Focus should land on the last chapter", "chapter-59", focused)
    }
}

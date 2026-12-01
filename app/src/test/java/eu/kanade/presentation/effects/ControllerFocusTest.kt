package eu.kanade.presentation.effects

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.dp
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.FrostedAlertDialog
import eu.kanade.presentation.components.frostedDialogColor
import eu.kanade.presentation.player.components.PlayerSheet
import eu.kanade.presentation.reader.FirstReadingModeDialog
import eu.kanade.presentation.theme.TachiyomiTheme
import eu.kanade.tachiyomi.ui.reader.setting.ReadingMode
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
import tachiyomi.presentation.core.components.material.LocalFrostedIce
import tachiyomi.presentation.core.components.material.PullRefresh
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.components.material.Slider
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** Getting around a screen with a controller: in from the top bar, and not stuck in it. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class ControllerFocusTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var inputMode: InputModeManager

    @Before
    fun setUp() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
    }

    private fun showSettingsLike(frosted: Boolean = true) {
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                CompositionLocalProvider(LocalFrostedIce provides frosted) {
                    Scaffold(
                        topBar = { scrollBehavior ->
                            AppBar(
                                title = "Settings",
                                navigateUp = {},
                                actions = {
                                    IconButton(onClick = {
                                    }) { Icon(Icons.Outlined.Search, contentDescription = "Search") }
                                },
                                scrollBehavior = scrollBehavior,
                            )
                        },
                    ) { padding ->
                        LazyColumn(contentPadding = padding) {
                            items(30) { row ->
                                Text(
                                    "Option $row",
                                    Modifier.fillMaxWidth().height(56.dp).testTag("option-$row").clickable {},
                                )
                            }
                        }
                    }
                }
            }
        }
        // A controller's first press takes the app out of touch mode.
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `down from the top bar goes into the list`() {
        showSettingsLike()
        compose.onNodeWithContentDescription("Search").requestFocus()
        compose.onNodeWithContentDescription("Search").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithTag("option-0").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `down from the top bar goes into the list - frost off too`() {
        showSettingsLike(frosted = false)
        compose.onNodeWithContentDescription("Search").requestFocus()
        compose.onNodeWithContentDescription("Search").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithTag("option-0").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `back up to the top bar and down again - not stuck`() {
        showSettingsLike()
        compose.onNodeWithTag("option-0").requestFocus()
        compose.onNodeWithTag("option-0").performKeyInput { pressKey(Key.DirectionUp) }
        compose.waitForIdle()
        compose.onNodeWithTag("option-0").assertIsNotFocused()
        compose.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithTag("option-0").assertIsFocused()
    }

    @Test
    fun `a screen opened with a controller starts in its content`() {
        var open by mutableStateOf(false)
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                if (open) {
                    // A screen inside a screen, as tabs sit in the home screen: the inner one's content.
                    Scaffold(topBar = { AppBar(title = "Home", navigateUp = {}) }) {
                        Scaffold(
                            topBar = { AppBar(title = "Settings", navigateUp = {}) },
                        ) { padding ->
                            LazyColumn(contentPadding = padding) {
                                items(30) { row ->
                                    Text(
                                        "Option $row",
                                        Modifier.fillMaxWidth().height(56.dp).testTag("option-$row").clickable {},
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        open = true
        compose.waitForIdle()
        compose.onNodeWithTag("option-0").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `the reading mode question can be answered with a controller`() {
        var open by mutableStateOf(false)
        var applied: ReadingMode? = null
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                if (open) {
                    FirstReadingModeDialog(
                        onDismissRequest = {},
                        initial = ReadingMode.RIGHT_TO_LEFT,
                        onApply = { applied = it },
                        onStopAsking = {},
                    )
                }
            }
        }
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        open = true
        compose.waitForIdle()
        // It opens with the first option focused, and the d-pad and A pick and apply one.
        val options = compose.onAllNodes(isSelectable())
        options[0].assertIsFocused()
        options[0].performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        options[1].assertIsFocused()
        options[1].performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        options[1].assertIsSelected()
        compose.onNodeWithText("Apply").requestFocus()
        compose.onNodeWithText("Apply").performKeyInput { pressKey(Key.DirectionCenter) }
        compose.waitForIdle()
        assertEquals(
            "The option picked by controller is applied",
            (ReadingMode.entries - ReadingMode.DEFAULT)[1],
            applied,
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `the player's More sheet can be got around with a controller`() {
        var open by mutableStateOf(false)
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                if (open) {
                    // As in More: a row of choices, like the hardware decoding ones.
                    PlayerSheet(onDismissRequest = {}) {
                        Row {
                            listOf("HW+", "HW", "SW").forEach { decoder ->
                                FilterChip(
                                    selected = decoder == "HW+",
                                    onClick = {},
                                    label = { Text(decoder) },
                                    modifier = Modifier.testTag("decoder-$decoder"),
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        open = true
        compose.waitForIdle()
        compose.onNodeWithTag("decoder-HW+").assertIsFocused()
        compose.onNodeWithTag("decoder-HW+").performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        compose.onNodeWithTag("decoder-HW").assertIsFocused()
    }

    /**
     * A home-like screen: tabs along the bottom or down a rail, and the library inside it - its own
     * screen, with its own top bar, over a long list.
     */
    private fun showHomeLike(rail: Boolean = false) {
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                val tabs: @Composable () -> Unit = {
                    listOf("Anime", "Manga", "More").forEach { tab ->
                        Text(tab, Modifier.size(64.dp).testTag("tab-$tab").clickable {})
                    }
                }
                Scaffold(
                    bottomBar = { if (!rail) Row { tabs() } },
                    startBar = { if (rail) Column { tabs() } },
                ) {
                    Scaffold(
                        topBar = {
                            AppBar(
                                title = "Library",
                                actions = {
                                    IconButton(onClick = {
                                    }) { Icon(Icons.Outlined.Search, contentDescription = "Search") }
                                },
                            )
                        },
                    ) { padding ->
                        LazyColumn(contentPadding = padding, modifier = Modifier.testTag("list")) {
                            items(30) { row ->
                                Text(
                                    "Option $row",
                                    Modifier.fillMaxWidth().height(56.dp).testTag("option-$row").clickable {},
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
    }

    private fun focusedTag(): String? = compose.onAllNodes(isFocused()).fetchSemanticsNodes()
        .firstOrNull()?.config?.getOrNull(SemanticsProperties.TestTag)

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `up from the bottom bar goes into the library`() {
        showHomeLike()
        compose.onNodeWithTag("tab-Manga").requestFocus()
        compose.onNodeWithTag("tab-Manga").performKeyInput { pressKey(Key.DirectionUp) }
        compose.waitForIdle()
        val focused = focusedTag()
        println("Up from the bottom bar: $focused")
        assertTrue("Up should leave the tabs for the list ($focused)", focused?.startsWith("option-") == true)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `across from the rail goes into the library`() {
        showHomeLike(rail = true)
        compose.onNodeWithTag("tab-Manga").requestFocus()
        compose.onNodeWithTag("tab-Manga").performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        val focused = focusedTag()
        println("Right from the rail: $focused")
        assertTrue("Right should leave the rail for the list ($focused)", focused?.startsWith("option-") == true)
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `back up to the top of a list - the first row shows below the top bar`() {
        showSettingsLike()
        compose.onNodeWithTag("option-0").requestFocus()
        repeat(29) { compose.onRoot().performKeyInput { pressKey(Key.DirectionDown) } }
        compose.waitForIdle()
        compose.onNodeWithTag("option-29").assertIsFocused()
        repeat(29) { compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) } }
        compose.waitForIdle()
        compose.onNodeWithTag("option-0").assertIsFocused()
        val row = compose.onNodeWithTag("option-0").getBoundsInRoot()
        val bar = compose.onNodeWithText("Settings").getBoundsInRoot()
        println("First row top ${row.top}, top bar's title bottom ${bar.bottom}")
        assertTrue(
            "The first row (top ${row.top}) shouldn't be under the top bar (${bar.bottom})",
            row.top >= bar.bottom,
        )
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `a slider doesn't trap the d-pad - up and down move on, left and right change it`() {
        var value by mutableStateOf(1)
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                Column {
                    Text("Above", Modifier.fillMaxWidth().height(56.dp).testTag("above").clickable {})
                    Slider(
                        value = value,
                        onValueChange = { value = it },
                        valueRange = 0..2,
                        modifier = Modifier.testTag("slider"),
                    )
                    Text("Below", Modifier.fillMaxWidth().height(56.dp).testTag("below").clickable {})
                }
            }
        }
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag("slider").requestFocus()
        compose.onNodeWithTag("slider").performKeyInput { pressKey(Key.DirectionRight) }
        compose.waitForIdle()
        assertEquals("Right should still change the slider", 2, value)
        compose.onNodeWithTag("slider").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        compose.onNodeWithTag("below").assertIsFocused()
        assertEquals("Down shouldn't change it", 2, value)
        compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        compose.waitForIdle()
        compose.onNodeWithTag("above").assertIsFocused()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `getting around the top of the library with a controller doesn't pull to refresh`() {
        var pulled = 0f
        var refreshes = 0
        compose.setContent {
            TachiyomiTheme {
                inputMode = LocalInputModeManager.current
                Scaffold(topBar = { AppBar(title = "Library", navigateUp = {}) }) { padding ->
                    Box(Modifier.padding(top = padding.calculateTopPadding())) {
                        PullRefresh(
                            refreshing = false,
                            enabled = true,
                            onRefresh = { refreshes++ },
                            indicator = { state -> pulled = maxOf(pulled, state.distanceFraction) },
                        ) {
                            LazyVerticalGrid(columns = GridCells.Fixed(3)) {
                                items(30) { index ->
                                    Box(Modifier.height(120.dp).testTag("cover-$index").clickable {})
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.runOnUiThread { inputMode.requestInputMode(InputMode.Keyboard) }
        compose.onNodeWithTag("cover-0").requestFocus()
        repeat(4) {
            compose.onRoot().performKeyInput { pressKey(Key.DirectionDown) }
            compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        }
        compose.onRoot().performKeyInput { pressKey(Key.DirectionUp) }
        compose.waitForIdle()
        println("Pulled by the d-pad: $pulled, refreshes $refreshes")
        assertEquals("The d-pad shouldn't pull the refresh down", 0f, pulled, 0.001f)
        assertEquals(0, refreshes)
    }

    @Test
    fun `B's close prompt is frosted glass - see-through where the screen behind it blurs`() {
        var closed = false
        var blurredGlass = Color.Unspecified
        var solidGlass = Color.Unspecified
        compose.setContent {
            TachiyomiTheme {
                blurredGlass = frostedDialogColor(blurred = true)
                solidGlass = frostedDialogColor(blurred = false)
                FrostedAlertDialog(
                    onDismissRequest = {},
                    title = "Close Baikal?",
                    confirmText = "Close",
                    onConfirm = { closed = true },
                    dismissText = "Cancel",
                )
            }
        }
        compose.onNodeWithText("Close Baikal?").assertExists()
        compose.onNodeWithTag("frosted_dialog").assertExists()
        println("Glass alpha: blurred ${blurredGlass.alpha}, without blur ${solidGlass.alpha}")
        assertTrue("Glass over a blur should be see-through", blurredGlass.alpha < 0.7f)
        assertTrue("Without blur it should be near-solid, to stay readable", solidGlass.alpha > 0.9f)
        compose.onNodeWithText("Close").performClick()
        assertTrue(closed)
    }
}

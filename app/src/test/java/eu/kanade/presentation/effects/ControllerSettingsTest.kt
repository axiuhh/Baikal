package eu.kanade.presentation.effects

import android.app.Application
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ApplicationProvider
import eu.kanade.domain.controller.ControllerAction
import eu.kanade.domain.controller.ControllerPreferences
import eu.kanade.domain.controller.ControllerSection
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.presentation.more.settings.screen.controller.ControllerBindingsEditor
import eu.kanade.presentation.theme.TachiyomiTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import tachiyomi.core.common.preference.AndroidPreferenceStore
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** Settings > Controller: pick an action, press a button, and that's its button. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class ControllerSettingsTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var preferences: ControllerPreferences

    @Before
    fun setUp() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
        preferences = ControllerPreferences(AndroidPreferenceStore(ApplicationProvider.getApplicationContext()))
        preferences.resetAll()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `picking an action and pressing a button binds it`() {
        compose.setContent {
            TachiyomiTheme {
                ControllerBindingsEditor(preferences, ControllerSection.entries, navigateUp = {})
            }
        }
        val action = ControllerAction.READER_MENU
        compose.onNodeWithTag("controller_bindings").performScrollToNode(hasTestTag("action-${action.name}"))
        compose.onNodeWithTag("binding-${action.name}", useUnmergedTree = true).assertTextEquals("Y")

        compose.onNodeWithTag("action-${action.name}").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("key_capture").performKeyInput { pressKey(Key(KeyEvent.KEYCODE_BUTTON_START)) }
        compose.waitForIdle()

        assertEquals(KeyEvent.KEYCODE_BUTTON_START, preferences.keyFor(action))
        compose.onNodeWithTag("binding-${action.name}", useUnmergedTree = true).assertTextEquals("Start")
        compose.onNodeWithTag("key_capture").assertDoesNotExist()
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun `the d-pad isn't taken as a binding - it gets around the dialog`() {
        compose.setContent {
            TachiyomiTheme {
                ControllerBindingsEditor(preferences, ControllerSection.entries, navigateUp = {})
            }
        }
        val action = ControllerAction.LIBRARY_NEXT_CATEGORY
        compose.onNodeWithTag("action-${action.name}").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("key_capture").performKeyInput { pressKey(Key.DirectionDown) }
        compose.waitForIdle()
        assertEquals(KeyEvent.KEYCODE_BUTTON_R1, preferences.keyFor(action))
    }
}

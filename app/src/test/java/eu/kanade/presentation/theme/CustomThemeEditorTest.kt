package eu.kanade.presentation.theme

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import eu.kanade.domain.ui.UiPreferences
import eu.kanade.domain.ui.model.CustomTheme
import eu.kanade.domain.ui.model.CustomThemeStyle
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.more.settings.screen.appearance.CustomThemeEditor
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import tachiyomi.core.common.preference.InMemoryPreferenceStore
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

/** Making a theme: what's set in the editor is what's saved. */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = Application::class)
class CustomThemeEditorTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        Injekt.addSingleton(UiPreferences(InMemoryPreferenceStore()))
    }

    @Test
    fun `the editor saves the name, colour and style set in it`() {
        var saved: CustomTheme? = null
        compose.setContent {
            TachiyomiTheme {
                CustomThemeEditor(
                    initial = CustomTheme(7, "My theme", 0xFF0B4F6C.toInt()),
                    isNew = true,
                    navigateUp = {},
                    onSave = { saved = it },
                    onDelete = {},
                )
            }
        }
        compose.onNodeWithTag("theme_name").performTextClearance()
        compose.onNodeWithTag("theme_name").performTextInput("Ember")
        // Kept for looking at: app/build/visual-effects/
        compose.drawn("theme_editor", saveAs = "custom-theme-editor")

        // The main colour, by hex code.
        compose.onNodeWithTag("theme_editor").performScrollToNode(hasText("Main color"))
        compose.onNodeWithText("Main color").performClick()
        compose.onNodeWithTag("hex_field").performTextClearance()
        compose.onNodeWithTag("hex_field").performTextInput("#C62828")
        compose.onNodeWithText("OK").performClick()

        compose.onNodeWithTag("theme_editor").performScrollToNode(hasText("Vibrant"))
        compose.onNodeWithText("Vibrant").performClick()
        compose.onNodeWithTag("theme_editor").performScrollToNode(hasTestTag("theme_save"))
        compose.onNodeWithTag("theme_save").performClick()
        compose.waitForIdle()

        val theme = saved!!
        assertEquals(7L, theme.id)
        assertEquals("Ember", theme.name)
        assertEquals("#C62828", "#%06X".format(theme.primary and 0xFFFFFF))
        assertEquals(CustomThemeStyle.VIBRANT, theme.style)
        assertEquals(null, theme.secondary)
    }
}

package eu.kanade.presentation.effects

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.effects.PixelChecks.drawn
import eu.kanade.presentation.entries.manga.components.ExpandableMangaDescription
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * A series' page over the frost: the collapsed description's expand caret doesn't paint a band of
 * background colour over what's behind it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class SeriesPageFrostTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    /** The theme's background: what the old fade painted. */
    private val background = Color(0xFF1B2A38)

    /** What's really behind the page - frost, say. Nothing like the background, to tell them apart. */
    private val behind = Color(0xFF7FD0FF)

    @Test
    fun `the collapsed description fades into what's behind it, not into a band`() {
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = background, surface = background)) {
                Box(Modifier.width(320.dp).background(behind).testTag("page")) {
                    ExpandableMangaDescription(
                        defaultExpandState = false,
                        description = (1..12).joinToString("\n") { "Line $it of a long description" },
                        tagsProvider = { null },
                        onTagSearch = {},
                        onCopyTagToClipboard = {},
                    )
                }
            }
        }
        val page = compose.drawn("page", saveAs = "description-collapsed")
        // The bottom of the description, where the caret is: inside the text's column, right of
        // where its short lines end - where the old band was, and nothing but background now.
        var painted = 0
        var total = 0
        val bottom = page.height - 1
        for (y in bottom - 20 until bottom) {
            for (x in (page.width - 60) until (page.width - 24) step 6) {
                total++
                val pixel = page[x, y]
                val isBackground = abs(pixel.red - background.red) < 0.06f &&
                    abs(pixel.green - background.green) < 0.06f &&
                    abs(pixel.blue - background.blue) < 0.06f
                if (isBackground) painted++
            }
        }
        println("Description: $painted of $total edge pixels painted in the background colour")
        assertTrue("Nothing should be painted over what's behind ($painted of $total were)", painted == 0)
    }
}

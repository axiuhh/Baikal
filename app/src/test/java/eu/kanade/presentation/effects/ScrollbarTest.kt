package eu.kanade.presentation.effects

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import eu.kanade.presentation.effects.PixelChecks.drawn
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode
import org.robolectric.annotation.GraphicsMode
import tachiyomi.presentation.core.components.FastScrollLazyColumn
import kotlin.math.abs

/** The scrollbar: a slim sliver at the edge while scrolling. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class ScrollbarTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val page = Color(0xFF1B2A38)

    @Test
    fun `the fast scroll thumb is a slim sliver`() {
        lateinit var list: LazyListState
        compose.setContent {
            MaterialTheme(colorScheme = darkColorScheme(background = page, primary = Color(0xFF8FD3F0))) {
                list = rememberLazyListState()
                Box(Modifier.size(320.dp, 480.dp).background(page).testTag("list")) {
                    FastScrollLazyColumn(state = list) {
                        items(300) { Text("Row $it", color = page, modifier = Modifier.fillMaxWidth().height(40.dp)) }
                    }
                }
            }
        }
        // A finger's scroll, as the thumb shows for.
        compose.onNodeWithTag("list").performTouchInput {
            swipeUp(startY = bottom - 10f, endY = top + 10f, durationMillis = 300)
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(50)
        val image = compose.drawn("list", saveAs = "scrollbar")
        // How many columns at the right edge carry the thumb's colour, at its widest.
        var widest = 0
        for (y in 0 until image.height) {
            var run = 0
            for (x in image.width - 1 downTo image.width - 40) {
                val p = image[x, y]
                val tinted = abs(p.red - page.red) + abs(p.green - page.green) + abs(p.blue - page.blue) > 0.15f
                if (tinted) run++
            }
            widest = maxOf(widest, run)
        }
        val dp = compose.density.density
        println("Scrollbar: thumb ${widest / dp} dp wide")
        assertTrue("The thumb should show while scrolling", widest > 0)
        assertTrue("The thumb should be slim (${widest / dp} dp)", widest / dp <= 6f)
    }
}

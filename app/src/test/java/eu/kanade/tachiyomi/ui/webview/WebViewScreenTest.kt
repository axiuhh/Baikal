package eu.kanade.tachiyomi.ui.webview

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import cafe.adriel.voyager.navigator.Navigator
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.ConscryptMode

/**
 * "Open in WebView" opens the page in a window of its own - never among the app's screens, under the
 * main window's frost, where a WebView's page flickers and can crash.
 */
@RunWith(RobolectricTestRunner::class)
// The app ships Conscrypt for Android, which can't load on the JVM; nothing here needs TLS.
@ConscryptMode(ConscryptMode.Mode.OFF)
@Config(sdk = [34], application = Application::class)
class WebViewScreenTest {

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun `the page opens in its own window`() {
        compose.setContent { Navigator(WebViewScreen("https://example.org/series/1", "A series", 42L)) }
        compose.waitForIdle()
        val started = shadowOf(compose.activity).nextStartedActivity
        assertEquals(WebViewActivity::class.java.name, started.component?.className)
        assertEquals("https://example.org/series/1", started.getStringExtra("url_key"))
        assertEquals("A series", started.getStringExtra("title_key"))
        assertEquals(42L, started.getLongExtra("source_key", -1))
    }
}

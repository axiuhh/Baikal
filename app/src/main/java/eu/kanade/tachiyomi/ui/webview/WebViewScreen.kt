package eu.kanade.tachiyomi.ui.webview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import eu.kanade.presentation.util.AssistContentScreen
import eu.kanade.presentation.util.Screen

/**
 * A page in WebView - opened in [WebViewActivity], a window of its own, not drawn here among the
 * app's screens. In here, under the main window's Frosted Ice, the page is drawn a second time to be
 * blurred beneath the bars, and a WebView's page can't be: it flickers, and some pages take the app
 * down. In its own window nothing draws over it but its own bar.
 */
class WebViewScreen(
    private val url: String,
    private val initialTitle: String? = null,
    private val sourceId: Long? = null,
) : Screen(), AssistContentScreen {

    override fun onProvideAssistUrl() = url

    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val context = LocalContext.current
        LaunchedEffect(Unit) {
            context.startActivity(WebViewActivity.newIntent(context, url, sourceId, initialTitle))
            // Back here, it's the screen it was opened from.
            navigator.pop()
        }
    }
}

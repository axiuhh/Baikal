package eu.kanade.presentation.webview

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A WebView with its updates uninstalled is years old: Baikal says so, rather than flickering. */
class OutdatedWebViewTest {

    @Test
    fun `old versions are out of date, updated ones aren't`() {
        assertTrue(isOutdatedWebView("114.0.5735.196"))
        assertTrue(isOutdatedWebView("124.0.6367.82"))
        assertFalse(isOutdatedWebView("135.0.7049.38"))
        assertFalse(isOutdatedWebView("146.0.7600.10"))
        // Can't tell: not taken as out of date.
        assertFalse(isOutdatedWebView("unknown"))
    }
}

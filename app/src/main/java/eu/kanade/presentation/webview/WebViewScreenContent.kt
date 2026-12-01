package eu.kanade.presentation.webview

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.graphics.Bitmap
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.kevinnzou.web.AccompanistWebViewClient
import com.kevinnzou.web.LoadingState
import com.kevinnzou.web.WebView
import com.kevinnzou.web.rememberWebViewNavigator
import com.kevinnzou.web.rememberWebViewState
import eu.kanade.presentation.components.AppBar
import eu.kanade.presentation.components.AppBarActions
import eu.kanade.presentation.components.WarningBanner
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.util.system.getHtml
import eu.kanade.tachiyomi.util.system.setDefaultSettings
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import logcat.LogPriority
import tachiyomi.core.common.util.system.logcat
import tachiyomi.i18n.MR
import tachiyomi.i18n.aniyomi.AYMR
import tachiyomi.presentation.core.components.material.LocalFrostedIce
import tachiyomi.presentation.core.components.material.Scaffold
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun WebViewScreenContent(
    onNavigateUp: () -> Unit,
    initialTitle: String?,
    url: String,
    onShare: (String) -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onClearCookies: (String) -> Unit,
    headers: Map<String, String> = emptyMap(),
    onUrlChange: (String) -> Unit = {},
    onRendererGone: () -> Unit = onNavigateUp,
) {
    val state = rememberWebViewState(url = url, additionalHttpHeaders = headers)
    val navigator = rememberWebViewNavigator()
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    var currentUrl by remember { mutableStateOf(url) }
    val outdatedWebView = remember { outdatedWebView() }
    var showCloudflareHelp by remember { mutableStateOf(false) }

    val webClient = remember {
        object : AccompanistWebViewClient() {
            // The page's renderer died - out of memory, or crashed: handled here, or Android takes
            // the whole app down with it. The WebView can't be used again; the screen starts afresh.
            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                logcat(LogPriority.ERROR) { "WebView renderer gone (crashed: ${detail.didCrash()})" }
                onRendererGone()
                return true
            }

            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                super.onPageStarted(view, url, favicon)
                url?.let {
                    currentUrl = it
                    onUrlChange(it)
                }
            }

            override fun onPageFinished(view: WebView, url: String?) {
                super.onPageFinished(view, url)
                scope.launch {
                    val html = view.getHtml()
                    showCloudflareHelp = "window._cf_chl_opt" in html || "Ray ID is" in html
                }
            }

            override fun doUpdateVisitedHistory(
                view: WebView,
                url: String?,
                isReload: Boolean,
            ) {
                super.doUpdateVisitedHistory(view, url, isReload)
                url?.let {
                    currentUrl = it
                    onUrlChange(it)
                }
            }

            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?,
            ): Boolean {
                request?.let {
                    // Don't attempt to open blobs as webpages
                    if (it.url.toString().startsWith("blob:http")) {
                        return false
                    }

                    // Ignore intents urls
                    if (it.url.toString().startsWith("intent://")) {
                        return true
                    }

                    // Continue with request, but with custom headers
                    view?.loadUrl(it.url.toString(), headers)
                }
                return super.shouldOverrideUrlLoading(view, request)
            }
        }
    }

    // No frost here: it draws the screen's content a second time, to blur it under the bars, and a
    // WebView's page - drawn by the GPU on its own terms - can't be drawn twice; it comes out
    // half-drawn, or takes the app down.
    CompositionLocalProvider(LocalFrostedIce provides false) {
        Scaffold(
            topBar = {
                Box {
                    Column {
                        AppBar(
                            title = state.pageTitle ?: initialTitle,
                            subtitle = currentUrl,
                            navigateUp = onNavigateUp,
                            navigationIcon = Icons.Outlined.Close,
                            actions = {
                                AppBarActions(
                                    persistentListOf(
                                        AppBar.Action(
                                            title = stringResource(MR.strings.action_webview_back),
                                            icon = Icons.Outlined.ArrowBack,
                                            onClick = {
                                                if (navigator.canGoBack) {
                                                    navigator.navigateBack()
                                                }
                                            },
                                            enabled = navigator.canGoBack,
                                        ),
                                        AppBar.Action(
                                            title = stringResource(MR.strings.action_webview_forward),
                                            icon = Icons.Outlined.ArrowForward,
                                            onClick = {
                                                if (navigator.canGoForward) {
                                                    navigator.navigateForward()
                                                }
                                            },
                                            enabled = navigator.canGoForward,
                                        ),
                                        AppBar.OverflowAction(
                                            title = stringResource(MR.strings.action_webview_refresh),
                                            onClick = { navigator.reload() },
                                        ),
                                        AppBar.OverflowAction(
                                            title = stringResource(MR.strings.action_share),
                                            onClick = { onShare(currentUrl) },
                                        ),
                                        AppBar.OverflowAction(
                                            title = stringResource(MR.strings.action_open_in_browser),
                                            onClick = { onOpenInBrowser(currentUrl) },
                                        ),
                                        AppBar.OverflowAction(
                                            title = stringResource(MR.strings.pref_clear_cookies),
                                            onClick = { onClearCookies(currentUrl) },
                                        ),
                                    ),
                                )
                            },
                        )

                        // An old WebView - its updates uninstalled, say - flickers and breaks pages:
                        // say so, with the way to update it.
                        if (outdatedWebView != null) {
                            OutdatedWebViewBanner(outdatedWebView)
                        }

                        if (showCloudflareHelp) {
                            Surface(
                                modifier = Modifier.padding(8.dp),
                            ) {
                                WarningBanner(
                                    textRes = MR.strings.information_cloudflare_help,
                                    modifier = Modifier
                                        .clip(MaterialTheme.shapes.small)
                                        .clickable {
                                            uriHandler.openUri(
                                                "https://github.com/axiuhh/Baikal#help",
                                            )
                                        },
                                )
                            }
                        }
                    }
                    when (val loadingState = state.loadingState) {
                        is LoadingState.Initializing -> LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                        )
                        is LoadingState.Loading -> LinearProgressIndicator(
                            progress = { (loadingState as? LoadingState.Loading)?.progress ?: 1f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter),
                        )
                        else -> {}
                    }
                }
            },
        ) { contentPadding ->
            WebView(
                state = state,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                navigator = navigator,
                onCreated = { webView ->
                    webView.setDefaultSettings()

                    // Debug mode (chrome://inspect/#devices)
                    if (BuildConfig.DEBUG &&
                        0 != webView.context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE
                    ) {
                        WebView.setWebContentsDebuggingEnabled(true)
                    }

                    headers["user-agent"]?.let {
                        webView.settings.userAgentString = it
                    }
                },
                client = webClient,
            )
        }
    }
}

/** The WebView in use, where it's older than Baikal's pages want: its package and version. */
internal data class OldWebView(val packageName: String, val version: String)

/**
 * The installed Android System WebView (or Chrome, standing in for it), if it's out of date - older
 * than [RECENT_WEBVIEW_VERSION] - or null. A WebView with its updates uninstalled is the one the
 * phone shipped with, often years old.
 */
internal fun outdatedWebView(): OldWebView? {
    val webView = runCatching { WebView.getCurrentWebViewPackage() }.getOrNull() ?: return null
    val version = webView.versionName ?: return null
    return OldWebView(webView.packageName, version).takeIf { isOutdatedWebView(version) }
}

/** Whether a WebView [version] ("120.0.6099.230") is older than [RECENT_WEBVIEW_VERSION]. */
internal fun isOutdatedWebView(version: String): Boolean =
    (version.substringBefore('.').toIntOrNull() ?: Int.MAX_VALUE) < RECENT_WEBVIEW_VERSION

/** The oldest WebView taken as up to date: spring 2025's. Anything kept updated is well past it. */
internal const val RECENT_WEBVIEW_VERSION = 135

/** An out-of-date WebView, said plainly, and a tap to its page in the Play Store to update it. */
@Composable
private fun OutdatedWebViewBanner(webView: OldWebView) {
    val context = LocalContext.current
    Text(
        text = stringResource(AYMR.strings.webview_outdated, webView.version.substringBefore('.')),
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.error)
            .clickable {
                val store = Intent(Intent.ACTION_VIEW, "market://details?id=${webView.packageName}".toUri())
                val web = Intent(
                    Intent.ACTION_VIEW,
                    "https://play.google.com/store/apps/details?id=${webView.packageName}".toUri(),
                )
                runCatching { context.startActivity(store) }.onFailure { runCatching { context.startActivity(web) } }
            }
            .padding(16.dp)
            .testTag("webview_outdated"),
        color = MaterialTheme.colorScheme.onError,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
    )
}

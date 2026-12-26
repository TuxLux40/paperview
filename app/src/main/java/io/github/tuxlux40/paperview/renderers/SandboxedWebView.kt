package io.github.tuxlux40.paperview.renderers

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.viewinterop.AndroidView
import java.io.ByteArrayInputStream

/**
 * Strictly isolated offline WebView used by [MarkdownRenderer] and [HtmlRenderer].
 * - Blocks all network requests (no external images, fonts, tracking pixels, or scripts).
 * - Disables file:// and content:// access inside the rendered document.
 * - JavaScript is disabled unless explicitly enabled by the caller.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SandboxedWebView(
    html: String,
    isDark: Boolean,
    jsEnabled: Boolean,
    textZoomPercent: Int,
    searchQuery: String,
    searchNavigationTick: Int,
    searchNextDirection: Boolean,
    onMatchCountChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastLoadedSignature by remember { mutableStateOf<Int?>(null) }
    val bgColor = if (isDark) Color.Black.toArgb() else Color(0xFFFAFAFA).toArgb()

    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(bgColor)
                overScrollMode = WebView.OVER_SCROLL_IF_CONTENT_SCROLLS

                settings.apply {
                    javaScriptEnabled = jsEnabled
                    allowFileAccess = false
                    allowContentAccess = false
                    @Suppress("DEPRECATION")
                    allowFileAccessFromFileURLs = false
                    @Suppress("DEPRECATION")
                    allowUniversalAccessFromFileURLs = false
                    blockNetworkLoads = true
                    blockNetworkImage = true
                    loadsImagesAutomatically = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    domStorageEnabled = false
                    databaseEnabled = false
                    setGeolocationEnabled(false)
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    textZoom = textZoomPercent
                    defaultTextEncodingName = "UTF-8"
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    safeBrowsingEnabled = false
                }

                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val url = request?.url ?: return true
                        return url.fragment == null || !isLocalBase(url)
                    }

                    override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
                        val url = request?.url ?: return emptyBlockedResponse()
                        val scheme = url.scheme?.lowercase().orEmpty()
                        return if (scheme == "data" || scheme == "about") {
                            null
                        } else {
                            emptyBlockedResponse()
                        }
                    }

                    private fun isLocalBase(uri: Uri): Boolean {
                        val scheme = uri.scheme?.lowercase().orEmpty()
                        return scheme == "about" || scheme == "data" || uri.host == "paperview.local"
                    }

                    private fun emptyBlockedResponse(): WebResourceResponse =
                        WebResourceResponse("text/plain", "UTF-8", ByteArrayInputStream(ByteArray(0)))
                }

                setFindListener { _, numberOfMatches, isDoneCounting ->
                    if (isDoneCounting) {
                        onMatchCountChanged(numberOfMatches)
                    }
                }

                webViewRef = this
            }
        },
        update = { webView ->
            webView.setBackgroundColor(bgColor)
            if (webView.settings.javaScriptEnabled != jsEnabled) {
                webView.settings.javaScriptEnabled = jsEnabled
            }
            if (webView.settings.textZoom != textZoomPercent) {
                webView.settings.textZoom = textZoomPercent
            }
            val sig = html.hashCode() * 31 + (if (jsEnabled) 1 else 0)
            if (lastLoadedSignature != sig) {
                lastLoadedSignature = sig
                webView.loadDataWithBaseURL(
                    "https://paperview.local/",
                    html,
                    "text/html",
                    "UTF-8",
                    null
                )
            }
        }
    )

    LaunchedEffect(searchQuery, webViewRef) {
        val wv = webViewRef ?: return@LaunchedEffect
        if (searchQuery.isBlank()) {
            wv.clearMatches()
            onMatchCountChanged(0)
        } else {
            wv.findAllAsync(searchQuery)
        }
    }

    LaunchedEffect(searchNavigationTick) {
        if (searchNavigationTick > 0) {
            webViewRef?.findNext(searchNextDirection)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.apply {
                stopLoading()
                clearHistory()
                destroy()
            }
            webViewRef = null
        }
    }
}

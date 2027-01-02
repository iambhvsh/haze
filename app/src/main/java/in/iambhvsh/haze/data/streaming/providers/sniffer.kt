package `in`.iambhvsh.haze.data.streaming.providers

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import `in`.iambhvsh.haze.data.streaming.BROWSER_USER_AGENT
import java.io.ByteArrayInputStream

internal const val SNIFFER_BRIDGE_NAME = "HazeSniffer"

private val AD_AND_TRACKER_MARKERS = listOf(
    "doubleclick.net",
    "googlesyndication.com",
    "googletagmanager.com",
    "google-analytics.com",
    "adsterra",
    "monetag",
    "popads",
    "popcash",
    "propellerads",
    "histats.com",
    "mc.yandex.ru",
    "disable-devtool"
)

private val EMPTY_BLOCKED_RESPONSE =
    WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))

/**
 * Reports XHR/fetch bodies (players often receive their source list as JSON) and nudges
 * players that wait for a click. Only same-origin frames can be reached from here; the
 * network interception above still sees requests made inside cross-origin iframes.
 */
private val INJECTION_SCRIPT =
    """
    (function() {
        if (window.__hazeSnifferInstalled) return;
        window.__hazeSnifferInstalled = true;
        const report = function(text) {
            try { window.$SNIFFER_BRIDGE_NAME.onMetadataFound(text); } catch (_) {}
        };
        const originalOpen = XMLHttpRequest.prototype.open;
        XMLHttpRequest.prototype.open = function() {
            this.addEventListener('load', function() {
                try { report(this.responseText); } catch (_) {}
            });
            return originalOpen.apply(this, arguments);
        };
        const originalFetch = window.fetch;
        window.fetch = function() {
            return originalFetch.apply(this, arguments).then(function(response) {
                response.clone().text().then(report).catch(function() {});
                return response;
            });
        };
        window.open = function() { return null; };
        let attempts = 0;
        const nudge = setInterval(function() {
            attempts++;
            document.querySelectorAll('video').forEach(function(video) {
                video.muted = true;
                const played = video.play();
                if (played && played.catch) played.catch(function() {});
            });
            const selectors = '.vjs-big-play-button, .jw-display-icon-container, .plyr__control--overlaid, ' +
                '#play, .play-button, .play-btn, [aria-label="Play"], button[class*="play"]';
            const button = document.querySelector(selectors);
            if (button) { try { button.click(); } catch (_) {} }
            if (attempts >= 8) clearInterval(nudge);
        }, 1200);
    })();
    """.trimIndent()

internal class MetadataBridge(
    private val onPayload: (String) -> Unit
) {
    @JavascriptInterface
    fun onMetadataFound(payload: String) = onPayload(payload)
}

@SuppressLint("SetJavaScriptEnabled")
internal fun buildSnifferWebView(
    context: Context,
    handler: Handler,
    embedHost: String,
    bridge: MetadataBridge,
    hasStreams: () -> Boolean,
    onStream: (url: String, quality: String?, requestHeaders: Map<String, String>) -> Unit,
    onSubtitle: (url: String) -> Unit,
    onAbort: () -> Unit
): WebView = WebView(context).apply {
    settings.javaScriptEnabled = true
    settings.domStorageEnabled = true
    settings.mediaPlaybackRequiresUserGesture = false
    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
    settings.allowFileAccess = false
    settings.allowContentAccess = false
    settings.setGeolocationEnabled(false)
    settings.cacheMode = WebSettings.LOAD_NO_CACHE
    // Off-screen sniffer never displays images; skipping them cuts RAM and load time on TVs.
    settings.loadsImagesAutomatically = false
    settings.blockNetworkImage = true
    settings.userAgentString = BROWSER_USER_AGENT
    // Popup ads call window.open; without multi-window support those calls go nowhere.
    settings.setSupportMultipleWindows(false)
    settings.javaScriptCanOpenWindowsAutomatically = false
    addJavascriptInterface(bridge, SNIFFER_BRIDGE_NAME)
    webChromeClient = object : WebChromeClient() {
        override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
            result?.cancel()
            return true
        }

        override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
            result?.cancel()
            return true
        }

        override fun onJsPrompt(
            view: WebView?,
            url: String?,
            message: String?,
            defaultValue: String?,
            result: JsPromptResult?
        ): Boolean {
            result?.cancel()
            return true
        }

        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean = true
    }
    webViewClient = object : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            super.onPageFinished(view, url)
            view.evaluateJavascript(INJECTION_SCRIPT, null)
        }

        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
            val scheme = request.url.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") return true
            // Stay on the player: follow server redirects, drop ad navigations.
            if (!request.isForMainFrame || request.isRedirect) return false
            val host = request.url.host.orEmpty()
            return !host.sharesRootWith(embedHost)
        }

        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
            val url = request?.url?.toString().orEmpty()
            if (isAdOrTrackerUrl(url)) {
                return EMPTY_BLOCKED_RESPONSE
            }
            if (url.isPlayableStream()) {
                val headers = request?.requestHeaders.orEmpty()
                handler.post { onStream(url, inferQuality(url), headers) }
            } else if (url.isSubtitle()) {
                handler.post { onSubtitle(url) }
            }
            return super.shouldInterceptRequest(view, request)
        }

        override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: WebResourceResponse?
        ) {
            if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 0) >= 400 && !hasStreams()) {
                handler.post(onAbort)
            }
        }

        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
            if (request?.isForMainFrame == true && !hasStreams()) {
                handler.post(onAbort)
            }
        }

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            handler.post(onAbort)
            return true
        }
    }
}

private fun isAdOrTrackerUrl(url: String): Boolean {
    val lower = url.lowercase()
    return AD_AND_TRACKER_MARKERS.any(lower::contains)
}

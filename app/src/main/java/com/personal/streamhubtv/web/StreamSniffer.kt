package com.personal.streamhubtv.web

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.personal.streamhubtv.data.ExtractedStream
import com.personal.streamhubtv.data.StreamSourceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/**
 * Loads a watch page in a short-lived, ad-blocked headless WebView and intercepts the first
 * `.m3u8` or `.mp4` network request so Media3 ExoPlayer can play it natively on Android TV.
 */
object StreamSniffer {
    @SuppressLint("SetJavaScriptEnabled")
    suspend fun extractStream(
        context: Context,
        pageUrl: String,
        timeoutMs: Long = 10_000L
    ): ExtractedStream? = withTimeoutOrNull(timeoutMs) {
        withContext(Dispatchers.Main) {
            suspendCancellableCoroutine { continuation ->
                val finished = AtomicBoolean(false)
                val webView = WebView(context.applicationContext)

                fun complete(result: ExtractedStream?) {
                    if (finished.compareAndSet(false, true)) {
                        webView.stopLoading()
                        webView.loadUrl("about:blank")
                        webView.destroy()
                        if (continuation.isActive) {
                            continuation.resume(result)
                        }
                    }
                }

                webView.settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(false)
                    userAgentString = StreamSourceEngine.DESKTOP_USER_AGENT
                }

                webView.webChromeClient = object : WebChromeClient() {
                    override fun onCreateWindow(
                        view: WebView?,
                        isDialog: Boolean,
                        isUserGesture: Boolean,
                        resultMsg: android.os.Message?
                    ): Boolean = false
                }

                webView.webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url?.toString()
                        return !AdBlocker.isAllowedNavigationScheme(url) || AdBlocker.isBlocked(url)
                    }

                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): WebResourceResponse? {
                        val url = request?.url?.toString() ?: return null
                        if (AdBlocker.isBlocked(url)) {
                            return AdBlocker.emptyResponse()
                        }
                        if (isMediaStreamUrl(url)) {
                            val referer = request.requestHeaders["Referer"] ?: pageUrl
                            val extracted = ExtractedStream(
                                streamUrl = url,
                                referer = referer,
                                userAgent = StreamSourceEngine.DESKTOP_USER_AGENT
                            )
                            webView.post { complete(extracted) }
                        }
                        return super.shouldInterceptRequest(view, request)
                    }
                }

                continuation.invokeOnCancellation {
                    webView.post {
                        if (finished.compareAndSet(false, true)) {
                            webView.stopLoading()
                            webView.destroy()
                        }
                    }
                }

                webView.loadUrl(pageUrl)
            }
        }
    }

    private fun isMediaStreamUrl(url: String): Boolean {
        val lower = url.lowercase()
        val isStream = lower.contains(".m3u8") ||
            (lower.contains(".mp4") && !lower.contains("preview") && !lower.contains("thumb"))
        val isBlockedTracker = lower.contains("google") || lower.contains("doubleclick") || lower.contains("analytics")
        return isStream && !isBlockedTracker
    }
}

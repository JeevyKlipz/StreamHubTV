package com.personal.streamhubtv.ui.player

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.http.SslError
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.personal.streamhubtv.data.StreamSource
import com.personal.streamhubtv.data.StreamSourceEngine
import com.personal.streamhubtv.ui.theme.NetflixPalette
import com.personal.streamhubtv.web.AdBlocker
import com.personal.streamhubtv.web.TlsHttpClient
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayInputStream

@SuppressLint("SetJavaScriptEnabled")
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvWebViewFallbackScreen(
    title: String,
    initialUrl: String,
    cinejoyUrl: String,
    anikotoUrl: String,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var showToolbar by remember { mutableStateOf(true) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var currentUrl by remember { mutableStateOf(initialUrl) }
    var pageError by remember { mutableStateOf<String?>(null) }
    var pendingSslHandler by remember { mutableStateOf<SslErrorHandler?>(null) }
    var pendingSslHost by remember { mutableStateOf<String?>(null) }
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    // Shared Conscrypt BoringSSL TLS 1.3 client bypasses older Android TV WebView SSL/TLS failures.
    val tlsBridgeClient = remember { TlsHttpClient.client }

    val webView = remember(context) {
        WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setBackgroundColor(android.graphics.Color.BLACK)
            keepScreenOn = true
            isFocusable = true
            isFocusableInTouchMode = true

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                useWideViewPort = true
                loadWithOverviewMode = true
                mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: android.os.Message?
                ): Boolean = false

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    customFullscreenView = view
                    customViewCallback = callback
                }

                override fun onHideCustomView() {
                    customViewCallback?.onCustomViewHidden()
                    customFullscreenView = null
                    customViewCallback = null
                }
            }

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    if (url != null) currentUrl = url
                    pageError = null
                    pendingSslHandler = null
                    pendingSslHost = null
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    if (url != null) currentUrl = url
                    loadProgress = 100
                }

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
                    if (!AdBlocker.isAllowedNavigationScheme(url)) {
                        return AdBlocker.emptyResponse()
                    }

                    // Bridge GET requests through Conscrypt TLS 1.3 OkHttp so older TVs never hit ERR_SSL_PROTOCOL_ERROR.
                    if (request.method.equals("GET", ignoreCase = true)) {
                        val bridged = fetchViaTlsBridge(
                            client = tlsBridgeClient,
                            url = url,
                            requestHeaders = request.requestHeaders,
                            onError = if (request.isForMainFrame) { msg ->
                                view?.post { pageError = "TLS Bridge: $msg" }
                            } else null
                        )
                        if (bridged != null) return bridged
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val desc = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                            "${error?.description} (${error?.errorCode})"
                        } else {
                            "Unable to load page"
                        }
                        pageError = "Load error: $desc"
                    }
                }

                override fun onReceivedHttpError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    errorResponse: WebResourceResponse?
                ) {
                    if (request?.isForMainFrame == true && (errorResponse?.statusCode ?: 200) >= 400) {
                        pageError = "HTTP ${errorResponse?.statusCode} from ${request.url?.host ?: "site"}"
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    pendingSslHandler = handler
                    pendingSslHost = error?.url ?: currentUrl
                    pageError = "SSL certificate rejected by TV (${error?.primaryError ?: "cert error"}). Older TVs often need 'Continue Anyway'."
                }
            }
        }
    }

    // Load after composition attaches the WebView to the window.
    LaunchedEffect(webView, initialUrl) {
        pageError = null
        loadProgress = 10
        webView.loadUrl(initialUrl)
    }

    DisposableEffect(webView) {
        onDispose {
            pendingSslHandler?.cancel()
            pendingSslHandler = null
            webView.evaluateJavascript("document.querySelectorAll('video, audio').forEach(el => el.pause());", null)
            webView.stopLoading()
            webView.destroy()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { webView },
            modifier = Modifier.fillMaxSize()
        )

        // HTML5 Fullscreen video overlay
        val fsView = customFullscreenView
        if (fsView != null) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        setBackgroundColor(android.graphics.Color.BLACK)
                        (fsView.parent as? ViewGroup)?.removeView(fsView)
                        addView(
                            fsView,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT
                            )
                        )
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Top loading progress bar
        if (loadProgress in 1..99 && fsView == null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(Color.White.copy(alpha = 0.15f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(loadProgress / 100f)
                        .background(NetflixPalette.Crimson)
                )
            }
        }

        // Visible error / SSL diagnostic overlay (opaque background hides Chromium's chrome-error icon)
        if (pageError != null && fsView == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(NetflixPalette.Background)
            ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(32.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(NetflixPalette.Surface.copy(alpha = 0.96f))
                    .padding(24.dp)
            ) {
                Text(
                    text = "Page Failed to Load",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = pageError!!,
                    color = NetflixPalette.TextSecondary,
                    fontSize = 14.sp
                )
                Text(
                    text = currentUrl,
                    color = NetflixPalette.TextMuted,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val sslHandler = pendingSslHandler
                    if (sslHandler != null) {
                        Button(
                            onClick = {
                                pageError = null
                                pendingSslHandler = null
                                sslHandler.proceed()
                            },
                            colors = ButtonDefaults.colors(
                                containerColor = NetflixPalette.Crimson,
                                contentColor = Color.White,
                                focusedContainerColor = Color.White,
                                focusedContentColor = Color.Black
                            )
                        ) {
                            Text("Continue Anyway", fontWeight = FontWeight.Bold)
                        }
                    }

                    Button(
                        onClick = {
                            pageError = null
                            pendingSslHandler?.cancel()
                            pendingSslHandler = null
                            webView.reload()
                        },
                        colors = ButtonDefaults.colors(
                            containerColor = Color.White.copy(alpha = 0.16f),
                            contentColor = Color.White,
                            focusedContainerColor = Color.White,
                            focusedContentColor = Color.Black
                        )
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                }
            }
            }
        }

        if (showToolbar && fsView == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 44.dp, vertical = 22.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xE6060609))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Exit", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Hub")
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (loadProgress in 1..99) "Loading $loadProgress% — $currentUrl" else currentUrl,
                        color = NetflixPalette.TextMuted,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        pageError = null
                        webView.loadUrl(cinejoyUrl)
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White,
                        focusedContainerColor = NetflixPalette.Crimson,
                        focusedContentColor = Color.White
                    )
                ) {
                    Text(StreamSource.MOVIES.displayName)
                }

                Button(
                    onClick = {
                        pageError = null
                        webView.loadUrl(anikotoUrl)
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White,
                        focusedContainerColor = NetflixPalette.Crimson,
                        focusedContentColor = Color.White
                    )
                ) {
                    Text(StreamSource.ANIME.displayName)
                }

                Button(
                    onClick = {
                        pageError = null
                        webView.reload()
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reload", modifier = Modifier.size(16.dp))
                }

                Button(
                    onClick = { showToolbar = false },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.12f),
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Hide bar", modifier = Modifier.size(16.dp))
                }
            }
        } else if (fsView == null) {
            Button(
                onClick = { showToolbar = true },
                colors = ButtonDefaults.colors(
                    containerColor = Color(0xCC121218),
                    contentColor = Color.White,
                    focusedContainerColor = NetflixPalette.Crimson,
                    focusedContentColor = Color.White
                ),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(28.dp)
            ) {
                Icon(Icons.Rounded.Public, contentDescription = "Show toolbar", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Controls")
            }
        }
    }
}

private fun fetchViaTlsBridge(
    client: OkHttpClient,
    url: String,
    requestHeaders: Map<String, String>?,
    onError: ((String) -> Unit)? = null
): WebResourceResponse? {
    return try {
        val builder = Request.Builder().url(url)
        val cookieManager = CookieManager.getInstance()
        val cookie = cookieManager.getCookie(url)
        if (!cookie.isNullOrBlank()) {
            builder.header("Cookie", cookie)
        }
        builder.header("User-Agent", StreamSourceEngine.DESKTOP_USER_AGENT)
        val allowedForwardHeaders = setOf("accept", "accept-language", "referer", "origin", "range")
        requestHeaders?.forEach { (key, value) ->
            if (key.lowercase() in allowedForwardHeaders && value.isNotBlank()) {
                runCatching { builder.header(key, value) }
            }
        }

        val response = client.newCall(builder.build()).execute()
        response.headers("Set-Cookie").forEach { setCookie ->
            cookieManager.setCookie(url, setCookie)
        }

        val contentType = response.header("Content-Type") ?: "text/html; charset=utf-8"
        val mimeType = contentType.substringBefore(';').trim().ifBlank { "text/html" }
        val charset = contentType.substringAfter("charset=", "")
            .substringBefore(';')
            .trim()
            .ifBlank { "utf-8" }

        val headersMap = linkedMapOf<String, String>()
        for (i in 0 until response.headers.size) {
            val name = response.headers.name(i)
            if (!name.equals("Content-Encoding", ignoreCase = true) &&
                !name.equals("Content-Length", ignoreCase = true)
            ) {
                headersMap[name] = response.headers.value(i)
            }
        }

        val status = response.code
        if (status !in 100..299 && status !in 400..599) {
            response.close()
            return null
        }
        val reason = response.message.filter { it.code in 32..126 }.ifBlank { "OK" }
        val stream = response.body?.byteStream() ?: ByteArrayInputStream(ByteArray(0))

        WebResourceResponse(mimeType, charset, status, reason, headersMap, stream)
    } catch (e: Exception) {
        onError?.invoke("${e.javaClass.simpleName}: ${e.localizedMessage ?: "connection failed"}")
        null
    }
}

package com.personal.streamhubtv.ui.player

import android.annotation.SuppressLint
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.runtime.getValue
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
    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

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

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                mediaPlaybackRequiresUserGesture = false
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                useWideViewPort = true
                loadWithOverviewMode = true
                userAgentString = StreamSourceEngine.DESKTOP_USER_AGENT
            }

            webChromeClient = object : WebChromeClient() {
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
                    val url = request?.url?.toString()
                    if (AdBlocker.isBlocked(url)) {
                        return AdBlocker.emptyResponse()
                    }
                    return super.shouldInterceptRequest(view, request)
                }
            }

            loadUrl(initialUrl)
        }
    }

    DisposableEffect(webView) {
        onDispose {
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

        if (showToolbar && fsView == null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xE6121218))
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

                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Button(
                    onClick = { webView.loadUrl(cinejoyUrl) },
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
                    onClick = { webView.loadUrl(anikotoUrl) },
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
                    onClick = { webView.reload() },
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
                    .padding(14.dp)
            ) {
                Icon(Icons.Rounded.Public, contentDescription = "Show toolbar", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Controls")
            }
        }
    }
}

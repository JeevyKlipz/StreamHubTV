package com.personal.streamhubtv

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import org.conscrypt.Conscrypt
import java.security.Security
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.personal.streamhubtv.data.StreamSource
import com.personal.streamhubtv.ui.NavDestination
import com.personal.streamhubtv.ui.StreamHubViewModel
import com.personal.streamhubtv.ui.TvRoute
import com.personal.streamhubtv.ui.components.TvNavigationRail
import com.personal.streamhubtv.ui.player.NativeTvPlayerScreen
import com.personal.streamhubtv.ui.player.TvWebViewFallbackScreen
import com.personal.streamhubtv.ui.screens.DetailsScreen
import com.personal.streamhubtv.ui.screens.HomeBrowseScreen
import com.personal.streamhubtv.ui.screens.SearchScreen
import com.personal.streamhubtv.ui.screens.SettingsScreen
import com.personal.streamhubtv.ui.theme.NetflixPalette
import com.personal.streamhubtv.ui.theme.StreamHubTvTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Install Conscrypt BoringSSL provider for full TLS 1.3 support on older Android TVs.
        runCatching {
            Security.insertProviderAt(Conscrypt.newProvider(), 1)
        }

        // Fullscreen immersive TV mode (removes top-left status/decor bar artifacts).
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        setContent {
            StreamHubTvTheme {
                StreamHubTvRoot()
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun StreamHubTvRoot(viewModel: StreamHubViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsState()

    BackHandler(enabled = state.route !is TvRoute.MainShell) {
        viewModel.navigateBack()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NetflixPalette.Background)
    ) {
        when (val route = state.route) {
            is TvRoute.MainShell -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    TvNavigationRail(
                        selected = state.selectedNav,
                        onSelect = { dest ->
                            if (dest == NavDestination.LIVE_WEB) {
                                viewModel.openInWebView("CineJoy Live", state.cinejoyUrl, StreamSource.MOVIES)
                            } else {
                                viewModel.selectNav(dest)
                            }
                        }
                    )

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        when (state.selectedNav) {
                            NavDestination.HOME,
                            NavDestination.MOVIES,
                            NavDestination.SERIES,
                            NavDestination.ANIME -> {
                                HomeBrowseScreen(
                                    state = state,
                                    featuredHeroFlow = viewModel.featuredHero,
                                    onFocusItem = viewModel::setFeaturedHero,
                                    onOpenDetails = viewModel::openDetails,
                                    onPlayItem = { viewModel.playMedia(it) },
                                    onOpenWeb = viewModel::openInWebView,
                                    onRefresh = viewModel::refreshCatalogs
                                )
                            }
                            NavDestination.SEARCH -> {
                                SearchScreen(
                                    state = state,
                                    onSearch = viewModel::performSearch,
                                    onOpenDetails = viewModel::openDetails,
                                    onFocusItem = viewModel::setFeaturedHero
                                )
                            }
                            NavDestination.SETTINGS -> {
                                SettingsScreen(
                                    cinejoyUrl = state.cinejoyUrl,
                                    anikotoUrl = state.anikotoUrl,
                                    onSaveMirrors = viewModel::saveMirrors,
                                    onResetMirrors = viewModel::resetMirrors,
                                    onClearHistory = viewModel::clearWatchHistory
                                )
                            }
                            NavDestination.LIVE_WEB -> {
                                HomeBrowseScreen(
                                    state = state,
                                    featuredHeroFlow = viewModel.featuredHero,
                                    onFocusItem = viewModel::setFeaturedHero,
                                    onOpenDetails = viewModel::openDetails,
                                    onPlayItem = { viewModel.playMedia(it) },
                                    onOpenWeb = viewModel::openInWebView,
                                    onRefresh = viewModel::refreshCatalogs
                                )
                            }
                        }
                    }
                }
            }

            is TvRoute.Details -> {
                val detail = state.currentDetail
                if (detail != null) {
                    DetailsScreen(
                        detail = detail,
                        isLoading = state.isLoadingDetail,
                        onBack = { viewModel.navigateBack() },
                        onPlay = { item, watchUrl, title ->
                            viewModel.playMedia(item = item, watchUrl = watchUrl, title = title)
                        },
                        onOpenWeb = viewModel::openInWebView
                    )
                }
            }

            is TvRoute.ExtractingStream -> {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp)
                ) {
                    CircularProgressIndicator(color = NetflixPalette.Crimson)
                    Text(
                        text = "Finding HD stream for ${route.title}...",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Button(
                        onClick = { viewModel.openInWebView(route.title, route.watchUrl, route.item.source) },
                        colors = ButtonDefaults.colors(
                            containerColor = Color.White.copy(alpha = 0.14f),
                            contentColor = Color.White,
                            focusedContainerColor = Color.White,
                            focusedContentColor = Color.Black
                        )
                    ) {
                        Text("Skip to WebView Player")
                    }
                }
            }

            is TvRoute.NativePlayer -> {
                NativeTvPlayerScreen(
                    stream = route.stream,
                    title = route.title,
                    resumePositionMs = route.resumePositionMs,
                    onSaveProgress = { pos, dur -> viewModel.savePlaybackProgress(route.item, pos, dur) },
                    onFallbackToWebView = {
                        viewModel.openInWebView(route.title, route.watchUrl, route.item.source)
                    },
                    onBack = { viewModel.navigateBack() }
                )
            }

            is TvRoute.WebFallback -> {
                TvWebViewFallbackScreen(
                    title = route.title,
                    initialUrl = route.url,
                    cinejoyUrl = state.cinejoyUrl,
                    anikotoUrl = state.anikotoUrl,
                    onBack = { viewModel.navigateBack() }
                )
            }
        }
    }
}

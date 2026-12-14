package com.personal.streamhubtv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.personal.streamhubtv.data.AppSettingsStore
import com.personal.streamhubtv.data.MediaDetail
import com.personal.streamhubtv.data.MediaItem
import com.personal.streamhubtv.data.StreamSource
import com.personal.streamhubtv.ui.NavDestination
import com.personal.streamhubtv.ui.StreamHubUiState
import com.personal.streamhubtv.ui.components.HeroBillboard
import com.personal.streamhubtv.ui.components.PosterCarouselRow
import com.personal.streamhubtv.ui.theme.NetflixPalette
import kotlinx.coroutines.flow.StateFlow

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun HomeBrowseScreen(
    state: StreamHubUiState,
    featuredHeroFlow: StateFlow<MediaItem?>,
    onFocusItem: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onPlayItem: (MediaItem) -> Unit,
    onOpenWeb: (String, String, StreamSource) -> Unit,
    onRefresh: () -> Unit
) {
    val showMovies = state.selectedNav == NavDestination.HOME || state.selectedNav == NavDestination.MOVIES
    val showAnime = state.selectedNav == NavDestination.HOME || state.selectedNav == NavDestination.ANIME

    LazyColumn(
        contentPadding = PaddingValues(start = 24.dp, end = 32.dp, top = 20.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(key = "hero") {
            IsolatedHeroSection(
                selectedNav = state.selectedNav,
                featuredHeroFlow = featuredHeroFlow,
                fallbackMoviesHero = state.moviesCatalog.firstOrNull(),
                fallbackAnimeHero = state.animeCatalog.firstOrNull(),
                cinejoyUrl = state.cinejoyUrl,
                anikotoUrl = state.anikotoUrl,
                isLoadingCatalog = state.isLoadingCatalog,
                statusBanner = state.statusBanner,
                onPlayItem = onPlayItem,
                onOpenDetails = onOpenDetails,
                onOpenWeb = onOpenWeb,
                onRefresh = onRefresh
            )
        }

        if (state.selectedNav == NavDestination.HOME && state.continueWatching.isNotEmpty()) {
            item(key = "continue_watching") {
                PosterCarouselRow(
                    title = "Continue Watching",
                    items = state.continueWatching,
                    onItemFocused = onFocusItem,
                    onItemClick = onOpenDetails
                )
            }
        }

        if (showMovies && state.moviesCatalog.isNotEmpty()) {
            item(key = "movies_row") {
                PosterCarouselRow(
                    title = "CineJoy — Featured Movies & Shows",
                    items = state.moviesCatalog,
                    onItemFocused = onFocusItem,
                    onItemClick = onOpenDetails
                )
            }
        }

        if (showAnime && state.animeCatalog.isNotEmpty()) {
            item(key = "anime_row") {
                PosterCarouselRow(
                    title = "AniKoto — Popular & Recent Anime",
                    items = state.animeCatalog,
                    onItemFocused = onFocusItem,
                    onItemClick = onOpenDetails
                )
            }
        }

        item(key = "live_hub_shortcuts") {
            LivePortalShortcutsRow(
                cinejoyUrl = state.cinejoyUrl,
                anikotoUrl = state.anikotoUrl,
                onOpenWeb = onOpenWeb,
                onRefresh = onRefresh
            )
        }
    }
}

@Composable
private fun IsolatedHeroSection(
    selectedNav: NavDestination,
    featuredHeroFlow: StateFlow<MediaItem?>,
    fallbackMoviesHero: MediaItem?,
    fallbackAnimeHero: MediaItem?,
    cinejoyUrl: String,
    anikotoUrl: String,
    isLoadingCatalog: Boolean,
    statusBanner: String?,
    onPlayItem: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onOpenWeb: (String, String, StreamSource) -> Unit,
    onRefresh: () -> Unit
) {
    val focusedHero by featuredHeroFlow.collectAsState()
    val heroItem = when (selectedNav) {
        NavDestination.MOVIES -> focusedHero?.takeIf { it.source == StreamSource.MOVIES } ?: fallbackMoviesHero
        NavDestination.ANIME -> focusedHero?.takeIf { it.source == StreamSource.ANIME } ?: fallbackAnimeHero
        else -> focusedHero ?: fallbackMoviesHero ?: fallbackAnimeHero
    }

    if (heroItem != null) {
        HeroBillboard(
            item = heroItem,
            onPlay = onPlayItem,
            onDetails = onOpenDetails,
            onOpenWeb = { onOpenWeb(it.title, it.detailUrl, it.source) }
        )
    } else {
        QuickLaunchBanner(
            cinejoyUrl = cinejoyUrl,
            anikotoUrl = anikotoUrl,
            isLoading = isLoadingCatalog,
            statusBanner = statusBanner,
            onOpenWeb = onOpenWeb,
            onRefresh = onRefresh
        )
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuickLaunchBanner(
    cinejoyUrl: String,
    anikotoUrl: String,
    isLoading: Boolean,
    statusBanner: String?,
    onOpenWeb: (String, String, StreamSource) -> Unit,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF1A090B), NetflixPalette.Surface, NetflixPalette.Background)
                )
            )
            .padding(32.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.CenterStart),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "STREAMHUB TV",
                color = NetflixPalette.Crimson,
                fontSize = 13.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp
            )
            Text(
                text = if (isLoading) "Loading CineJoy & AniKoto..." else "Ready to Watch",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold
            )
            if (statusBanner != null) {
                Text(
                    text = statusBanner,
                    color = NetflixPalette.TextSecondary,
                    fontSize = 14.sp,
                    maxLines = 2
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { onOpenWeb("CineJoy Movies", cinejoyUrl, StreamSource.MOVIES) },
                    colors = ButtonDefaults.colors(
                        containerColor = NetflixPalette.Crimson,
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.Movie, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open CineJoy", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { onOpenWeb("AniKoto Anime", anikotoUrl, StreamSource.ANIME) },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.LiveTv, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Open AniKoto", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRefresh,
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.10f),
                        contentColor = NetflixPalette.TextSecondary,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Retry Catalog")
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LivePortalShortcutsRow(
    cinejoyUrl: String,
    anikotoUrl: String,
    onOpenWeb: (String, String, StreamSource) -> Unit,
    onRefresh: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Direct Ad-Blocked Portals",
            color = NetflixPalette.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 6.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            PortalTile(
                title = "CineJoy Live",
                subtitle = cinejoyUrl,
                onClick = { onOpenWeb("CineJoy", cinejoyUrl, StreamSource.MOVIES) }
            )
            PortalTile(
                title = "AniKoto Live",
                subtitle = anikotoUrl,
                onClick = { onOpenWeb("AniKoto", anikotoUrl, StreamSource.ANIME) }
            )
            PortalTile(
                title = "Refresh Catalogs",
                subtitle = "Sync latest posters",
                onClick = onRefresh
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun PortalTile(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(10.dp))
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NetflixPalette.Surface,
            focusedContainerColor = NetflixPalette.SurfaceElevated
        ),
        modifier = Modifier
            .width(230.dp)
            .height(82.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1)
            Spacer(Modifier.height(4.dp))
            Text(
                subtitle,
                color = NetflixPalette.TextSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SearchScreen(
    state: StreamHubUiState,
    onSearch: (String) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onFocusItem: (MediaItem) -> Unit
) {
    var draftQuery by remember(state.searchQuery) { mutableStateOf(state.searchQuery) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Search CineJoy & AniKoto",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = draftQuery,
                onValueChange = { draftQuery = it },
                placeholder = { Text("Search movies, shows, or anime...", color = NetflixPalette.TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(draftQuery) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = NetflixPalette.Crimson,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                    focusedContainerColor = NetflixPalette.Surface,
                    unfocusedContainerColor = NetflixPalette.Surface
                ),
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = { onSearch(draftQuery) },
                colors = ButtonDefaults.colors(
                    containerColor = NetflixPalette.Crimson,
                    contentColor = Color.White,
                    focusedContainerColor = Color.White,
                    focusedContentColor = Color.Black
                )
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Search", fontWeight = FontWeight.Bold)
            }
        }

        if (state.isSearching) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NetflixPalette.Crimson)
            }
        } else if (state.searchResults.isNotEmpty()) {
            val movieMatches = state.searchResults.filter { it.source == StreamSource.MOVIES }
            val animeMatches = state.searchResults.filter { it.source == StreamSource.ANIME }

            LazyColumn(verticalArrangement = Arrangement.spacedBy(22.dp)) {
                if (movieMatches.isNotEmpty()) {
                    item {
                        PosterCarouselRow(
                            title = "Movies (${movieMatches.size})",
                            items = movieMatches,
                            onItemFocused = onFocusItem,
                            onItemClick = onOpenDetails
                        )
                    }
                }
                if (animeMatches.isNotEmpty()) {
                    item {
                        PosterCarouselRow(
                            title = "Anime (${animeMatches.size})",
                            items = animeMatches,
                            onItemFocused = onFocusItem,
                            onItemClick = onOpenDetails
                        )
                    }
                }
            }
        } else if (state.searchQuery.length >= 2) {
            Text(
                text = "No parsed results found for \"${state.searchQuery}\". Try Live Web in the sidebar if the site uses dynamic search.",
                color = NetflixPalette.TextSecondary,
                fontSize = 15.sp
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun DetailsScreen(
    detail: MediaDetail,
    isLoading: Boolean,
    onBack: () -> Unit,
    onPlay: (MediaItem, String, String) -> Unit,
    onOpenWeb: (String, String, StreamSource) -> Unit
) {
    val item = detail.item

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NetflixPalette.Background)
    ) {
        AsyncImage(
            model = item.backdropUrl.ifBlank { item.posterUrl },
            contentDescription = item.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to NetflixPalette.Background.copy(alpha = 0.97f),
                        0.58f to NetflixPalette.Background.copy(alpha = 0.85f),
                        1.0f to NetflixPalette.Background.copy(alpha = 0.55f)
                    )
                )
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Back")
                }
            }

            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    AsyncImage(
                        model = item.posterUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(180.dp)
                            .height(265.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(NetflixPalette.Surface)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = item.source.badge,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.4.sp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(NetflixPalette.Crimson)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        )

                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 38.sp
                        )

                        Text(
                            text = detail.synopsis.ifBlank { "Ready to stream." },
                            color = NetflixPalette.TextSecondary,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(Modifier.height(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val firstEp = detail.episodes.firstOrNull()
                            Button(
                                onClick = {
                                    onPlay(
                                        item,
                                        firstEp?.watchUrl ?: item.detailUrl,
                                        if (firstEp != null) "${item.title} — ${firstEp.title}" else item.title
                                    )
                                },
                                colors = ButtonDefaults.colors(
                                    containerColor = NetflixPalette.Crimson,
                                    contentColor = Color.White,
                                    focusedContainerColor = Color.White,
                                    focusedContentColor = Color.Black
                                ),
                                scale = ButtonDefaults.scale(focusedScale = 1.06f)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (firstEp != null) "Play Episode ${firstEp.number}" else "Play Now",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = { onOpenWeb(item.title, item.detailUrl, item.source) },
                                colors = ButtonDefaults.colors(
                                    containerColor = Color.White.copy(alpha = 0.16f),
                                    contentColor = Color.White,
                                    focusedContainerColor = Color.White,
                                    focusedContentColor = Color.Black
                                ),
                                scale = ButtonDefaults.scale(focusedScale = 1.06f)
                            ) {
                                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Watch in WebView")
                            }
                        }
                    }
                }
            }

            if (isLoading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            color = NetflixPalette.Crimson,
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.5.dp
                        )
                        Text("Loading episodes...", color = NetflixPalette.TextSecondary, fontSize = 14.sp)
                    }
                }
            }

            if (detail.episodes.isNotEmpty()) {
                item {
                    Text(
                        text = "Episodes (${detail.episodes.size})",
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(detail.episodes, key = { it.watchUrl }) { ep ->
                            Surface(
                                onClick = { onPlay(item, ep.watchUrl, "${item.title} — ${ep.title}") },
                                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
                                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.07f),
                                border = ClickableSurfaceDefaults.border(
                                    focusedBorder = Border(border = BorderStroke(2.dp, Color.White), shape = RoundedCornerShape(8.dp))
                                ),
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = NetflixPalette.SurfaceElevated,
                                    focusedContainerColor = NetflixPalette.Crimson
                                ),
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(74.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "EP ${ep.number}",
                                        color = Color.White.copy(alpha = 0.8f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = ep.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SettingsScreen(
    cinejoyUrl: String,
    anikotoUrl: String,
    onSaveMirrors: (String, String) -> Boolean,
    onResetMirrors: () -> Unit,
    onClearHistory: () -> Unit
) {
    var draftCinejoy by remember(cinejoyUrl) { mutableStateOf(cinejoyUrl) }
    var draftAnikoto by remember(anikotoUrl) { mutableStateOf(anikotoUrl) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val cinejoyValid = AppSettingsStore.isValidHttpUrl(draftCinejoy)
    val anikotoValid = AppSettingsStore.isValidHttpUrl(draftAnikoto)

    LazyColumn(
        contentPadding = PaddingValues(horizontal = 36.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Mirror & App Settings",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.ExtraBold
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CineJoy (Movies) Mirror URL", color = NetflixPalette.TextSecondary, fontSize = 14.sp)
                OutlinedTextField(
                    value = draftCinejoy,
                    onValueChange = { draftCinejoy = it; feedback = null },
                    singleLine = true,
                    isError = !cinejoyValid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NetflixPalette.Crimson,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedContainerColor = NetflixPalette.Surface,
                        unfocusedContainerColor = NetflixPalette.Surface
                    ),
                    modifier = Modifier.fillMaxWidth(0.75f)
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("AniKoto (Anime) Mirror URL", color = NetflixPalette.TextSecondary, fontSize = 14.sp)
                OutlinedTextField(
                    value = draftAnikoto,
                    onValueChange = { draftAnikoto = it; feedback = null },
                    singleLine = true,
                    isError = !anikotoValid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = NetflixPalette.Crimson,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                        focusedContainerColor = NetflixPalette.Surface,
                        unfocusedContainerColor = NetflixPalette.Surface
                    ),
                    modifier = Modifier.fillMaxWidth(0.75f)
                )
            }
        }

        if (feedback != null) {
            item {
                Text(
                    text = feedback!!,
                    color = if (feedback!!.startsWith("Saved") || feedback!!.startsWith("Reset") || feedback!!.startsWith("Cleared")) {
                        Color(0xFF4ADE80)
                    } else {
                        NetflixPalette.Crimson
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = {
                        feedback = if (onSaveMirrors(draftCinejoy, draftAnikoto)) {
                            "Saved mirrors and refreshed catalogs."
                        } else {
                            "Enter valid http:// or https:// URLs."
                        }
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = NetflixPalette.Crimson,
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Text("Save & Refresh", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        onResetMirrors()
                        feedback = "Reset mirrors to defaults."
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = Color.White,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Text("Reset to Defaults")
                }

                Button(
                    onClick = {
                        onClearHistory()
                        feedback = "Cleared Continue Watching history."
                    },
                    colors = ButtonDefaults.colors(
                        containerColor = Color.White.copy(alpha = 0.10f),
                        contentColor = NetflixPalette.TextSecondary,
                        focusedContainerColor = Color.White,
                        focusedContentColor = Color.Black
                    )
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Clear History")
                }
            }
        }
    }
}

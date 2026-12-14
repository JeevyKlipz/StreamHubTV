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
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.personal.streamhubtv.data.AppSettingsStore
import com.personal.streamhubtv.data.MediaDetail
import com.personal.streamhubtv.data.MediaItem
import com.personal.streamhubtv.data.StreamSource
import com.personal.streamhubtv.ui.NavDestination
import com.personal.streamhubtv.ui.StreamHubUiState
import com.personal.streamhubtv.ui.components.AmbientHeroBackdrop
import com.personal.streamhubtv.ui.components.CinemaActionButton
import com.personal.streamhubtv.ui.components.CinemaHeroStage
import com.personal.streamhubtv.ui.components.PosterCarouselRow
import com.personal.streamhubtv.ui.components.SkeletonCarouselRow
import com.personal.streamhubtv.ui.theme.NetflixPalette
import kotlinx.coroutines.flow.StateFlow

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
    val showSeries = state.selectedNav == NavDestination.HOME || state.selectedNav == NavDestination.SERIES
    val showAnime = state.selectedNav == NavDestination.HOME || state.selectedNav == NavDestination.ANIME

    Box(modifier = Modifier.fillMaxSize()) {
        // Isolated edge-to-edge ambient cinema backdrop (only recomposes this slot on hero focus change)
        IsolatedAmbientBackdrop(
            selectedNav = state.selectedNav,
            featuredHeroFlow = featuredHeroFlow,
            fallbackMovie = state.moviesCatalog.firstOrNull(),
            fallbackSeries = state.seriesCatalog.firstOrNull(),
            fallbackAnime = state.animeCatalog.firstOrNull()
        )

        LazyColumn(
            contentPadding = PaddingValues(start = 24.dp, end = 36.dp, top = 12.dp, bottom = 52.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "hero_stage") {
                IsolatedHeroStage(
                    selectedNav = state.selectedNav,
                    featuredHeroFlow = featuredHeroFlow,
                    fallbackMovie = state.moviesCatalog.firstOrNull(),
                    fallbackSeries = state.seriesCatalog.firstOrNull(),
                    fallbackAnime = state.animeCatalog.firstOrNull(),
                    isLoading = state.isLoadingCatalog,
                    statusBanner = state.statusBanner,
                    cinejoyUrl = state.cinejoyUrl,
                    anikotoUrl = state.anikotoUrl,
                    onPlayItem = onPlayItem,
                    onOpenDetails = onOpenDetails,
                    onOpenWeb = onOpenWeb,
                    onRefresh = onRefresh
                )
            }

            if (state.isLoadingCatalog && state.moviesCatalog.isEmpty() && state.animeCatalog.isEmpty()) {
                item(key = "skeleton_1") { SkeletonCarouselRow("Top 10 Movies Today") }
                item(key = "skeleton_2") { SkeletonCarouselRow("Trending Anime") }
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
                item(key = "top_10_movies") {
                    PosterCarouselRow(
                        title = "Top 10 Movies Today",
                        items = state.moviesCatalog.take(10),
                        showRankNumbers = true,
                        onItemFocused = onFocusItem,
                        onItemClick = onOpenDetails
                    )
                }
            }

            if (showSeries && state.seriesCatalog.isNotEmpty()) {
                item(key = "trending_series") {
                    PosterCarouselRow(
                        title = "Trending TV Series",
                        items = state.seriesCatalog,
                        onItemFocused = onFocusItem,
                        onItemClick = onOpenDetails
                    )
                }
            }

            if (showAnime && state.animeCatalog.isNotEmpty()) {
                item(key = "trending_anime") {
                    PosterCarouselRow(
                        title = "AniKoto — Trending & Latest Anime",
                        items = state.animeCatalog,
                        onItemFocused = onFocusItem,
                        onItemClick = onOpenDetails
                    )
                }
            }

            if (showMovies && state.moviesCatalog.size > 10) {
                item(key = "more_movies") {
                    PosterCarouselRow(
                        title = "Popular Movies",
                        items = state.moviesCatalog.drop(10),
                        onItemFocused = onFocusItem,
                        onItemClick = onOpenDetails
                    )
                }
            }
        }
    }
}

@Composable
private fun IsolatedAmbientBackdrop(
    selectedNav: NavDestination,
    featuredHeroFlow: StateFlow<MediaItem?>,
    fallbackMovie: MediaItem?,
    fallbackSeries: MediaItem?,
    fallbackAnime: MediaItem?
) {
    val focusedHero by featuredHeroFlow.collectAsState()
    val heroItem = resolveHero(selectedNav, focusedHero, fallbackMovie, fallbackSeries, fallbackAnime)
    AmbientHeroBackdrop(item = heroItem)
}

@Composable
private fun IsolatedHeroStage(
    selectedNav: NavDestination,
    featuredHeroFlow: StateFlow<MediaItem?>,
    fallbackMovie: MediaItem?,
    fallbackSeries: MediaItem?,
    fallbackAnime: MediaItem?,
    isLoading: Boolean,
    statusBanner: String?,
    cinejoyUrl: String,
    anikotoUrl: String,
    onPlayItem: (MediaItem) -> Unit,
    onOpenDetails: (MediaItem) -> Unit,
    onOpenWeb: (String, String, StreamSource) -> Unit,
    onRefresh: () -> Unit
) {
    val focusedHero by featuredHeroFlow.collectAsState()
    val heroItem = resolveHero(selectedNav, focusedHero, fallbackMovie, fallbackSeries, fallbackAnime)

    if (heroItem != null) {
        CinemaHeroStage(
            item = heroItem,
            onPlay = onPlayItem,
            onDetails = onOpenDetails,
            onOpenWeb = { onOpenWeb(it.title, it.detailUrl, it.source) }
        )
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .padding(top = 36.dp, bottom = 16.dp)
        ) {
            Text(
                text = if (isLoading) "Loading Cinema Catalog..." else "StreamHub TV",
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Black
            )
            if (statusBanner != null) {
                Text(text = statusBanner, color = NetflixPalette.TextSecondary, fontSize = 14.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CinemaActionButton(
                    label = "Retry Catalog",
                    icon = Icons.Rounded.Refresh,
                    isPrimary = true,
                    onClick = onRefresh
                )
                CinemaActionButton(
                    label = "Open CineJoy",
                    icon = Icons.Rounded.Public,
                    onClick = { onOpenWeb("CineJoy", cinejoyUrl, StreamSource.MOVIES) }
                )
                CinemaActionButton(
                    label = "Open AniKoto",
                    icon = Icons.Rounded.Public,
                    onClick = { onOpenWeb("AniKoto", anikotoUrl, StreamSource.ANIME) }
                )
            }
        }
    }
}

private fun resolveHero(
    selectedNav: NavDestination,
    focusedHero: MediaItem?,
    fallbackMovie: MediaItem?,
    fallbackSeries: MediaItem?,
    fallbackAnime: MediaItem?
): MediaItem? = when (selectedNav) {
    NavDestination.MOVIES -> focusedHero?.takeIf { it.mediaType == "movie" } ?: fallbackMovie
    NavDestination.SERIES -> focusedHero?.takeIf { it.mediaType == "series" } ?: fallbackSeries
    NavDestination.ANIME -> focusedHero?.takeIf { it.source == StreamSource.ANIME } ?: fallbackAnime
    else -> focusedHero ?: fallbackMovie ?: fallbackSeries ?: fallbackAnime
}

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
            .padding(horizontal = 32.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Search Movies, Series & Anime",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Black
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = draftQuery,
                onValueChange = { draftQuery = it },
                placeholder = { Text("Search any movie, show, or anime...", color = NetflixPalette.TextMuted) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch(draftQuery) }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = NetflixPalette.Hairline,
                    focusedContainerColor = NetflixPalette.Surface,
                    unfocusedContainerColor = NetflixPalette.Surface
                ),
                modifier = Modifier.weight(1f)
            )

            CinemaActionButton(
                label = "Search",
                icon = Icons.Rounded.Search,
                isPrimary = true,
                onClick = { onSearch(draftQuery) }
            )
        }

        if (state.isSearching) {
            Box(modifier = Modifier.fillMaxWidth().padding(top = 48.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = NetflixPalette.Crimson)
            }
        } else if (state.searchResults.isNotEmpty()) {
            val movieMatches = state.searchResults.filter { it.mediaType == "movie" }
            val seriesMatches = state.searchResults.filter { it.mediaType == "series" }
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
                if (seriesMatches.isNotEmpty()) {
                    item {
                        PosterCarouselRow(
                            title = "TV Series (${seriesMatches.size})",
                            items = seriesMatches,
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
                text = "No results found for \"${state.searchQuery}\".",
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
                        0.0f to NetflixPalette.Background.copy(alpha = 0.98f),
                        0.58f to NetflixPalette.Background.copy(alpha = 0.86f),
                        1.0f to NetflixPalette.Background.copy(alpha = 0.45f)
                    )
                )
        )

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                CinemaActionButton(
                    label = "Back",
                    icon = Icons.Rounded.ArrowBack,
                    onClick = onBack
                )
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
                            .width(176.dp)
                            .height(264.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NetflixPalette.Surface)
                    )

                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = item.source.badge,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.6.sp,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(NetflixPalette.Crimson)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                            if (item.rating.isNotBlank()) {
                                Text("★ ${item.rating}", color = NetflixPalette.Gold, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            if (item.year.isNotBlank()) {
                                Text(item.year, color = NetflixPalette.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }

                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Black,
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
                            CinemaActionButton(
                                label = if (firstEp != null) "Play Episode ${firstEp.number}" else "Play Now",
                                icon = Icons.Rounded.PlayArrow,
                                isPrimary = true,
                                onClick = {
                                    onPlay(
                                        item,
                                        firstEp?.watchUrl ?: item.detailUrl,
                                        if (firstEp != null) "${item.title} — ${firstEp.title}" else item.title
                                    )
                                }
                            )

                            CinemaActionButton(
                                label = "Watch in Web Player",
                                icon = Icons.Rounded.Public,
                                onClick = { onOpenWeb(item.title, item.detailUrl, item.source) }
                            )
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
                            modifier = Modifier.size(20.dp),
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
                        fontSize = 19.sp,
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
                                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.06f),
                                border = ClickableSurfaceDefaults.border(
                                    border = Border(BorderStroke(1.dp, NetflixPalette.Hairline), shape = RoundedCornerShape(8.dp)),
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
                                        color = Color.White.copy(alpha = 0.78f),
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
                fontWeight = FontWeight.Black
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("CineJoy (Movies & Series) Mirror URL", color = NetflixPalette.TextSecondary, fontSize = 14.sp)
                OutlinedTextField(
                    value = draftCinejoy,
                    onValueChange = { draftCinejoy = it; feedback = null },
                    singleLine = true,
                    isError = !cinejoyValid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = NetflixPalette.Hairline,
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
                        focusedBorderColor = Color.White,
                        unfocusedBorderColor = NetflixPalette.Hairline,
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                CinemaActionButton(
                    label = "Save & Refresh",
                    isPrimary = true,
                    onClick = {
                        feedback = if (onSaveMirrors(draftCinejoy, draftAnikoto)) {
                            "Saved mirrors and refreshed catalogs."
                        } else {
                            "Enter valid http:// or https:// URLs."
                        }
                    }
                )
                CinemaActionButton(
                    label = "Reset to Defaults",
                    onClick = {
                        onResetMirrors()
                        feedback = "Reset mirrors to defaults."
                    }
                )
                CinemaActionButton(
                    label = "Clear History",
                    icon = Icons.Rounded.DeleteOutline,
                    onClick = {
                        onClearHistory()
                        feedback = "Cleared Continue Watching history."
                    }
                )
            }
        }
    }
}

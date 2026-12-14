package com.personal.streamhubtv.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import com.personal.streamhubtv.data.MediaItem
import com.personal.streamhubtv.ui.NavDestination
import com.personal.streamhubtv.ui.theme.NetflixPalette

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TvNavigationRail(
    selected: NavDestination,
    onSelect: (NavDestination) -> Unit,
    modifier: Modifier = Modifier
) {
    // Fixed width prevents layout churn & horizontal row shifts when crossing focus between rail and posters.
    Column(
        modifier = modifier
            .fillMaxHeight()
            .width(184.dp)
            .background(
                Brush.horizontalGradient(
                    0.0f to Color(0xF2050508),
                    0.85f to Color(0xCC060609),
                    1.0f to Color.Transparent
                )
            )
            .padding(top = 28.dp, bottom = 24.dp, start = 14.dp, end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Minimalist Cinema Wordmark
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(NetflixPalette.Crimson),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "S",
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = "STREAMHUB",
                color = Color.White,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
                letterSpacing = 2.sp,
                maxLines = 1
            )
        }

        Spacer(Modifier.height(14.dp))

        NavDestination.entries.forEach { dest ->
            val isSelected = dest == selected
            Surface(
                onClick = { onSelect(dest) },
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                scale = ClickableSurfaceDefaults.scale(focusedScale = 1.0f),
                border = ClickableSurfaceDefaults.border(
                    focusedBorder = Border(
                        border = BorderStroke(1.5.dp, Color.White),
                        shape = RoundedCornerShape(10.dp)
                    )
                ),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = if (isSelected) Color.White.copy(alpha = 0.09f) else Color.Transparent,
                    focusedContainerColor = Color.White,
                    contentColor = if (isSelected) Color.White else NetflixPalette.TextSecondary,
                    focusedContentColor = Color.Black
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp)
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(NetflixPalette.Crimson)
                        )
                        Spacer(Modifier.width(8.dp))
                    } else {
                        Spacer(Modifier.width(11.dp))
                    }
                    Icon(
                        imageVector = iconFor(dest),
                        contentDescription = dest.label,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = dest.label,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun iconFor(dest: NavDestination): ImageVector = when (dest) {
    NavDestination.HOME -> Icons.Rounded.Home
    NavDestination.MOVIES -> Icons.Rounded.Movie
    NavDestination.SERIES -> Icons.Rounded.LiveTv
    NavDestination.ANIME -> Icons.Rounded.AutoAwesome
    NavDestination.SEARCH -> Icons.Rounded.Search
    NavDestination.LIVE_WEB -> Icons.Rounded.Public
    NavDestination.SETTINGS -> Icons.Rounded.Settings
}

/**
 * Full-bleed edge-to-edge ambient cinema backdrop pinned behind the Home screen,
 * smoothly crossfading as the user settles on different posters.
 */
@Composable
fun AmbientHeroBackdrop(
    item: MediaItem?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = item?.backdropUrl?.ifBlank { item.posterUrl }.orEmpty(),
            animationSpec = tween(durationMillis = 360),
            label = "ambient_backdrop"
        ) { url ->
            if (url.isNotBlank()) {
                val request = remember(url) {
                    ImageRequest.Builder(context)
                        .data(url)
                        .size(Size(1280, 720))
                        .precision(Precision.INEXACT)
                        .crossfade(false)
                        .build()
                }
                AsyncImage(
                    model = request,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.76f)
                        .align(Alignment.TopEnd)
                )
            }
        }

        // Left-to-right cinematic shadow vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to NetflixPalette.Background,
                        0.28f to NetflixPalette.Background.copy(alpha = 0.88f),
                        0.58f to NetflixPalette.Background.copy(alpha = 0.38f),
                        1.0f to Color.Transparent
                    )
                )
        )

        // Bottom-to-top cinema fade into pure OLED black
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to NetflixPalette.Background.copy(alpha = 0.42f),
                        0.72f to NetflixPalette.Background.copy(alpha = 0.94f),
                        1.0f to NetflixPalette.Background
                    )
                )
        )
    }
}

/**
 * Studio-grade Hero metadata & CTA stage (with transparent title logo when available).
 */
@Composable
fun CinemaHeroStage(
    item: MediaItem,
    onPlay: (MediaItem) -> Unit,
    onDetails: (MediaItem) -> Unit,
    onOpenWeb: (MediaItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    Column(
        modifier = modifier
            .fillMaxWidth(0.62f)
            .padding(top = 26.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Metadata eyebrow pill row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = when (item.mediaType) {
                    "series" -> "SERIES"
                    "anime" -> "ANIME"
                    else -> "FILM"
                },
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(NetflixPalette.Crimson)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )

            if (item.rating.isNotBlank()) {
                Text(
                    text = "★ ${item.rating}",
                    color = NetflixPalette.Gold,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (item.year.isNotBlank()) {
                Text(
                    text = item.year,
                    color = NetflixPalette.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (item.genres.isNotEmpty()) {
                Text(
                    text = item.genres.joinToString("  •  "),
                    color = NetflixPalette.TextSecondary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Transparent Studio Logo (Netflix / Apple TV+ signature look) or Bold Display Title
        if (item.logoUrl.isNotBlank()) {
            val logoRequest = remember(item.logoUrl) {
                ImageRequest.Builder(context)
                    .data(item.logoUrl)
                    .size(Size(640, 220))
                    .precision(Precision.INEXACT)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = logoRequest,
                contentDescription = item.title,
                contentScale = ContentScale.Fit,
                alignment = Alignment.CenterStart,
                modifier = Modifier
                    .height(82.dp)
                    .fillMaxWidth(0.75f)
            )
        } else {
            Text(
                text = item.title,
                color = Color.White,
                fontSize = 38.sp,
                fontWeight = FontWeight.Black,
                lineHeight = 42.sp,
                letterSpacing = (-0.5).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (item.synopsis.isNotBlank()) {
            Text(
                text = item.synopsis,
                color = NetflixPalette.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(4.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CinemaActionButton(
                label = "Play",
                icon = Icons.Rounded.PlayArrow,
                isPrimary = true,
                onClick = { onPlay(item) }
            )
            CinemaActionButton(
                label = "More Info",
                icon = Icons.Rounded.Info,
                isPrimary = false,
                onClick = { onDetails(item) }
            )
            CinemaActionButton(
                label = "Web Player",
                icon = Icons.Rounded.Public,
                isPrimary = false,
                onClick = { onOpenWeb(item) }
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun CinemaActionButton(
    label: String,
    icon: ImageVector? = null,
    isPrimary: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.05f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isPrimary) Color.Transparent else NetflixPalette.Hairline
                ),
                shape = RoundedCornerShape(8.dp)
            ),
            focusedBorder = Border(
                border = BorderStroke(2.dp, Color.White),
                shape = RoundedCornerShape(8.dp)
            )
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (isPrimary) Color.White else NetflixPalette.Glass,
            contentColor = if (isPrimary) Color.Black else Color.White,
            focusedContainerColor = if (isPrimary) NetflixPalette.Crimson else Color.White,
            focusedContentColor = if (isPrimary) Color.White else Color.Black
        ),
        modifier = Modifier.height(42.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun PosterCarouselRow(
    title: String,
    items: List<MediaItem>,
    onItemFocused: (MediaItem) -> Unit,
    onItemClick: (MediaItem) -> Unit,
    showRankNumbers: Boolean = false,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = NetflixPalette.TextPrimary,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.2.sp,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(if (showRankNumbers) 22.dp else 14.dp)
        ) {
            if (showRankNumbers) {
                itemsIndexed(items.take(10), key = { _, item -> "top10_${item.id}" }) { index, item ->
                    TopTenPosterCard(
                        rank = index + 1,
                        item = item,
                        onFocused = { onItemFocused(item) },
                        onClick = { onItemClick(item) }
                    )
                }
            } else {
                items(items, key = { it.id }) { item ->
                    PosterCard(
                        item = item,
                        onFocused = { onItemFocused(item) },
                        onClick = { onItemClick(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopTenPosterCard(
    rank: Int,
    item: MediaItem,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = rank.toString(),
            color = Color.White.copy(alpha = 0.22f),
            fontSize = 86.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = (-4).sp,
            modifier = Modifier.padding(end = 2.dp)
        )
        PosterCard(item = item, onFocused = onFocused, onClick = onClick)
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PosterCard(
    item: MediaItem,
    onFocused: () -> Unit,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val posterRequest = remember(item.posterUrl) {
        ImageRequest.Builder(context)
            .data(item.posterUrl)
            .size(Size(280, 420))
            .precision(Precision.INEXACT)
            .crossfade(false)
            .build()
    }

    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(8.dp)),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1.07f),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                shape = RoundedCornerShape(8.dp)
            ),
            focusedBorder = Border(
                border = BorderStroke(2.5.dp, NetflixPalette.FocusBorder),
                shape = RoundedCornerShape(8.dp)
            )
        ),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = NetflixPalette.Surface,
            focusedContainerColor = NetflixPalette.SurfaceElevated
        ),
        modifier = Modifier
            .width(136.dp)
            .height(204.dp)
            .onFocusChanged { if (it.isFocused) onFocused() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = posterRequest,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Crisp rating/episode pill (top-right)
            if (item.qualityBadge.isNotBlank()) {
                Text(
                    text = item.qualityBadge,
                    color = if (item.qualityBadge.startsWith("★")) NetflixPalette.Gold else Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xCC060609))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(5.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            // Continue Watching crimson progress bar
            if (item.progressFraction > 0f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(Color.Black.copy(alpha = 0.65f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(item.progressFraction)
                            .background(NetflixPalette.Crimson)
                    )
                }
            }
        }
    }
}

@Composable
fun SkeletonCarouselRow(title: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            color = NetflixPalette.TextMuted,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
        )
        LazyRow(
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(7) {
                Box(
                    modifier = Modifier
                        .width(136.dp)
                        .height(204.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NetflixPalette.Surface)
                )
            }
        }
    }
}

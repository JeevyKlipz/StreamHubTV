package com.personal.streamhubtv.data

enum class StreamSource(
    val displayName: String,
    val badge: String,
    val defaultUrl: String,
    val prefKey: String
) {
    MOVIES(
        displayName = "Movies",
        badge = "CINEJOY",
        defaultUrl = "https://cinejoy.pk/",
        prefKey = "cinejoy_url"
    ),
    ANIME(
        displayName = "Anime",
        badge = "ANIKOTO",
        defaultUrl = "https://anikototv.bz/home",
        prefKey = "anikoto_url"
    )
}

data class MediaItem(
    val id: String,
    val title: String,
    val detailUrl: String,
    val posterUrl: String,
    val backdropUrl: String = posterUrl,
    val logoUrl: String = "",
    val source: StreamSource,
    val mediaType: String = "movie", // "movie", "series", "anime"
    val qualityBadge: String = "",
    val rating: String = "",
    val year: String = "",
    val genres: List<String> = emptyList(),
    val synopsis: String = "",
    val progressFraction: Float = 0f
)

data class EpisodeItem(
    val number: String,
    val title: String,
    val watchUrl: String
)

data class MediaDetail(
    val item: MediaItem,
    val synopsis: String,
    val episodes: List<EpisodeItem>,
    val directStreamUrl: String? = null,
    val refererUrl: String = item.detailUrl
)

data class ExtractedStream(
    val streamUrl: String,
    val referer: String,
    val userAgent: String
)

data class WatchProgress(
    val itemId: String,
    val title: String,
    val detailUrl: String,
    val posterUrl: String,
    val source: StreamSource,
    val positionMs: Long,
    val durationMs: Long,
    val updatedAt: Long
) {
    val fraction: Float
        get() = if (durationMs > 0L) {
            (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0.03f, 0.98f)
        } else {
            0.05f
        }
}

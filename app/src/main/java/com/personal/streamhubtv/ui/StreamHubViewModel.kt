package com.personal.streamhubtv.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.personal.streamhubtv.data.AppSettingsStore
import com.personal.streamhubtv.data.ExtractedStream
import com.personal.streamhubtv.data.MediaDetail
import com.personal.streamhubtv.data.MediaItem
import com.personal.streamhubtv.data.StreamSource
import com.personal.streamhubtv.data.StreamSourceEngine
import com.personal.streamhubtv.data.WatchProgress
import com.personal.streamhubtv.web.StreamSniffer
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class NavDestination(val label: String) {
    HOME("Home"),
    MOVIES("Movies"),
    SERIES("TV Shows"),
    ANIME("Anime"),
    SEARCH("Search"),
    LIVE_WEB("Live Web"),
    SETTINGS("Settings")
}

sealed interface TvRoute {
    data object MainShell : TvRoute
    data class Details(val item: MediaItem) : TvRoute
    data class ExtractingStream(val title: String, val watchUrl: String, val item: MediaItem) : TvRoute
    data class NativePlayer(
        val stream: ExtractedStream,
        val item: MediaItem,
        val title: String,
        val watchUrl: String,
        val resumePositionMs: Long
    ) : TvRoute
    data class WebFallback(
        val title: String,
        val url: String,
        val source: StreamSource
    ) : TvRoute
}

data class StreamHubUiState(
    val selectedNav: NavDestination = NavDestination.HOME,
    val route: TvRoute = TvRoute.MainShell,
    val cinejoyUrl: String = StreamSource.MOVIES.defaultUrl,
    val anikotoUrl: String = StreamSource.ANIME.defaultUrl,
    val moviesCatalog: List<MediaItem> = emptyList(),
    val seriesCatalog: List<MediaItem> = emptyList(),
    val animeCatalog: List<MediaItem> = emptyList(),
    val continueWatching: List<MediaItem> = emptyList(),
    val isLoadingCatalog: Boolean = true,
    val searchQuery: String = "",
    val searchResults: List<MediaItem> = emptyList(),
    val isSearching: Boolean = false,
    val currentDetail: MediaDetail? = null,
    val isLoadingDetail: Boolean = false,
    val statusBanner: String? = null
)

class StreamHubViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = AppSettingsStore(application)
    private val engine = StreamSourceEngine()

    private val _uiState = MutableStateFlow(
        StreamHubUiState(
            cinejoyUrl = settingsStore.getMirrorUrl(StreamSource.MOVIES),
            anikotoUrl = settingsStore.getMirrorUrl(StreamSource.ANIME)
        )
    )
    val uiState: StateFlow<StreamHubUiState> = _uiState.asStateFlow()

    // Isolated from root uiState so moving D-pad focus across posters never recomposes the rail or carousels.
    private val _featuredHero = MutableStateFlow<MediaItem?>(null)
    val featuredHero: StateFlow<MediaItem?> = _featuredHero.asStateFlow()
    private var heroFocusJob: Job? = null

    init {
        refreshContinueWatching()
        refreshCatalogs()
    }

    fun selectNav(destination: NavDestination) {
        _uiState.update { it.copy(selectedNav = destination, route = TvRoute.MainShell, statusBanner = null) }
    }

    fun setFeaturedHero(item: MediaItem) {
        if (_featuredHero.value?.id == item.id) return
        heroFocusJob?.cancel()
        heroFocusJob = viewModelScope.launch {
            delay(140L)
            _featuredHero.value = item
        }
    }

    fun refreshCatalogs() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCatalog = true, statusBanner = null) }
            val moviesUrl = settingsStore.getMirrorUrl(StreamSource.MOVIES)
            val animeUrl = settingsStore.getMirrorUrl(StreamSource.ANIME)

            val moviesDeferred = async { engine.fetchTrendingMovies(moviesUrl) }
            val seriesDeferred = async { engine.fetchTrendingSeries(moviesUrl) }
            val animeDeferred = async { engine.fetchAnimeCatalog(animeUrl) }

            val movies = moviesDeferred.await()
            val series = seriesDeferred.await()
            val anime = animeDeferred.await()
            val hero = movies.firstOrNull() ?: series.firstOrNull() ?: anime.firstOrNull()

            if (_featuredHero.value == null && hero != null) {
                _featuredHero.value = hero
            }

            _uiState.update {
                it.copy(
                    moviesCatalog = movies,
                    seriesCatalog = series,
                    animeCatalog = anime,
                    isLoadingCatalog = false,
                    statusBanner = if (movies.isEmpty() && series.isEmpty() && anime.isEmpty()) {
                        val detail = engine.lastError?.let { " ($it)" }.orEmpty()
                        "Network unavailable$detail. Check your TV's Wi-Fi or open Live Web."
                    } else null
                )
            }
        }
    }

    fun performSearch(query: String) {
        val trimmed = query.trim()
        _uiState.update { it.copy(searchQuery = query) }
        if (trimmed.length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val moviesUrl = settingsStore.getMirrorUrl(StreamSource.MOVIES)
            val animeUrl = settingsStore.getMirrorUrl(StreamSource.ANIME)
            val combined = engine.searchAll(trimmed, moviesUrl, animeUrl)
            _uiState.update { it.copy(searchResults = combined, isSearching = false) }
        }
    }

    fun openDetails(item: MediaItem) {
        _uiState.update {
            it.copy(
                route = TvRoute.Details(item),
                currentDetail = MediaDetail(item = item, synopsis = item.synopsis, episodes = emptyList()),
                isLoadingDetail = true
            )
        }
        viewModelScope.launch {
            val detail = engine.fetchDetails(item)
            _uiState.update { state ->
                if (state.route is TvRoute.Details) {
                    state.copy(currentDetail = detail, isLoadingDetail = false)
                } else {
                    state
                }
            }
        }
    }

    fun playMedia(item: MediaItem, watchUrl: String = item.detailUrl, title: String = item.title) {
        _uiState.update {
            it.copy(route = TvRoute.ExtractingStream(title = title, watchUrl = watchUrl, item = item))
        }
        viewModelScope.launch {
            val cachedDirect = _uiState.value.currentDetail?.directStreamUrl
                ?.takeIf { watchUrl == item.detailUrl }

            val extracted = if (cachedDirect != null) {
                ExtractedStream(
                    streamUrl = cachedDirect,
                    referer = watchUrl,
                    userAgent = StreamSourceEngine.DESKTOP_USER_AGENT
                )
            } else {
                StreamSniffer.extractStream(getApplication(), watchUrl, timeoutMs = 9_000L)
            }

            if (extracted != null) {
                val resumeMs = settingsStore.getSavedPositionMs(item.id)
                _uiState.update {
                    it.copy(
                        route = TvRoute.NativePlayer(
                            stream = extracted,
                            item = item,
                            title = title,
                            watchUrl = watchUrl,
                            resumePositionMs = resumeMs
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        route = TvRoute.WebFallback(
                            title = title,
                            url = watchUrl,
                            source = item.source
                        )
                    )
                }
            }
        }
    }

    fun openInWebView(title: String, url: String, source: StreamSource) {
        _uiState.update {
            it.copy(route = TvRoute.WebFallback(title = title, url = url, source = source))
        }
    }

    fun savePlaybackProgress(item: MediaItem, positionMs: Long, durationMs: Long) {
        if (positionMs <= 3_000L) return
        settingsStore.saveWatchProgress(
            WatchProgress(
                itemId = item.id,
                title = item.title,
                detailUrl = item.detailUrl,
                posterUrl = item.posterUrl,
                source = item.source,
                positionMs = positionMs,
                durationMs = durationMs,
                updatedAt = System.currentTimeMillis()
            )
        )
        refreshContinueWatching()
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value.route
        return when (current) {
            is TvRoute.MainShell -> false
            is TvRoute.NativePlayer,
            is TvRoute.WebFallback,
            is TvRoute.ExtractingStream -> {
                val detail = _uiState.value.currentDetail
                _uiState.update {
                    it.copy(
                        route = if (detail != null) TvRoute.Details(detail.item) else TvRoute.MainShell
                    )
                }
                true
            }
            is TvRoute.Details -> {
                _uiState.update { it.copy(route = TvRoute.MainShell, currentDetail = null) }
                true
            }
        }
    }

    fun saveMirrors(moviesUrl: String, animeUrl: String): Boolean {
        val okMovies = settingsStore.setMirrorUrl(StreamSource.MOVIES, moviesUrl)
        val okAnime = settingsStore.setMirrorUrl(StreamSource.ANIME, animeUrl)
        if (!okMovies || !okAnime) return false

        _featuredHero.value = null
        _uiState.update {
            it.copy(
                cinejoyUrl = settingsStore.getMirrorUrl(StreamSource.MOVIES),
                anikotoUrl = settingsStore.getMirrorUrl(StreamSource.ANIME)
            )
        }
        refreshCatalogs()
        return true
    }

    fun resetMirrors() {
        settingsStore.resetMirrorsToDefaults()
        _featuredHero.value = null
        _uiState.update {
            it.copy(
                cinejoyUrl = StreamSource.MOVIES.defaultUrl,
                anikotoUrl = StreamSource.ANIME.defaultUrl
            )
        }
        refreshCatalogs()
    }

    fun clearWatchHistory() {
        settingsStore.clearWatchHistory()
        refreshContinueWatching()
    }

    private fun refreshContinueWatching() {
        val items = settingsStore.getContinueWatching().map { progress ->
            MediaItem(
                id = progress.itemId,
                title = progress.title,
                detailUrl = progress.detailUrl,
                posterUrl = progress.posterUrl,
                backdropUrl = progress.posterUrl,
                source = progress.source,
                qualityBadge = "RESUME",
                progressFraction = progress.fraction
            )
        }
        _uiState.update { it.copy(continueWatching = items) }
    }
}

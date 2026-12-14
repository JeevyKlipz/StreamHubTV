package com.personal.streamhubtv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class StreamSourceEngine {
    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        private const val CINEMETA_MOVIES_TOP = "https://v3-cinemeta.strem.io/catalog/movie/top.json"
        private const val CINEMETA_SERIES_TOP = "https://v3-cinemeta.strem.io/catalog/series/top.json"
    }

    @Volatile
    var lastError: String? = null
        private set

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    suspend fun fetchTrendingMovies(cinejoyBaseUrl: String): List<MediaItem> =
        withContext(Dispatchers.IO) {
            fetchCinemetaCatalog(
                endpoint = CINEMETA_MOVIES_TOP,
                mediaType = "movie",
                cinejoyOrigin = extractOrigin(cinejoyBaseUrl)
            )
        }

    suspend fun fetchTrendingSeries(cinejoyBaseUrl: String): List<MediaItem> =
        withContext(Dispatchers.IO) {
            fetchCinemetaCatalog(
                endpoint = CINEMETA_SERIES_TOP,
                mediaType = "series",
                cinejoyOrigin = extractOrigin(cinejoyBaseUrl)
            )
        }

    suspend fun fetchAnimeCatalog(anikotoBaseUrl: String): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val html = fetchText(anikotoBaseUrl) ?: return@withContext emptyList()
            val doc = Jsoup.parse(html, anikotoBaseUrl)
            parseAnikotoCards(doc, anikotoBaseUrl)
        }

    suspend fun searchAll(
        query: String,
        cinejoyBaseUrl: String,
        anikotoBaseUrl: String
    ): List<MediaItem> = withContext(Dispatchers.IO) {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        val cinejoyOrigin = extractOrigin(cinejoyBaseUrl)
        val anikotoOrigin = extractOrigin(anikotoBaseUrl)

        val movies = fetchCinemetaCatalog(
            endpoint = "https://v3-cinemeta.strem.io/catalog/movie/top/search=$encoded.json",
            mediaType = "movie",
            cinejoyOrigin = cinejoyOrigin
        )
        val series = fetchCinemetaCatalog(
            endpoint = "https://v3-cinemeta.strem.io/catalog/series/top/search=$encoded.json",
            mediaType = "series",
            cinejoyOrigin = cinejoyOrigin
        )
        val animeHtml = fetchText("$anikotoOrigin/filter?keyword=$encoded")
        val anime = if (animeHtml != null) {
            parseAnikotoCards(Jsoup.parse(animeHtml, "$anikotoOrigin/filter?keyword=$encoded"), anikotoOrigin)
        } else {
            emptyList()
        }
        movies + series + anime
    }

    suspend fun fetchDetails(item: MediaItem): MediaDetail = withContext(Dispatchers.IO) {
        if (item.source == StreamSource.ANIME) {
            val html = fetchText(item.detailUrl)
            if (html != null) {
                val doc = Jsoup.parse(html, item.detailUrl)
                val synopsis = doc.selectFirst(
                    "meta[name=description], .description, .synopsis, .film-description, .summary"
                )?.let { el ->
                    if (el.tagName().equals("meta", ignoreCase = true)) el.attr("content") else el.text()
                }?.trim().orEmpty().ifBlank { item.synopsis.ifBlank { "Stream in HD on AniKoto." } }

                val episodes = parseEpisodes(doc, item.detailUrl)
                val directStream = findDirectStreamInHtml(html)
                return@withContext MediaDetail(
                    item = item.copy(synopsis = synopsis),
                    synopsis = synopsis,
                    episodes = episodes,
                    directStreamUrl = directStream,
                    refererUrl = item.detailUrl
                )
            }
        }

        MediaDetail(
            item = item,
            synopsis = item.synopsis.ifBlank { "Ready to stream on ${item.source.badge}." },
            episodes = emptyList(),
            directStreamUrl = null,
            refererUrl = item.detailUrl
        )
    }

    private fun fetchCinemetaCatalog(
        endpoint: String,
        mediaType: String,
        cinejoyOrigin: String
    ): List<MediaItem> {
        val raw = fetchText(endpoint) ?: return emptyList()
        return runCatching {
            val root = JSONObject(raw)
            val metas = root.optJSONArray("metas") ?: return emptyList()
            val results = mutableListOf<MediaItem>()
            for (i in 0 until metas.length()) {
                val obj = metas.optJSONObject(i) ?: continue
                val imdbId = obj.optString("id").trim()
                val tmdbId = obj.opt("moviedb_id")?.toString()?.trim().orEmpty()
                val title = obj.optString("name").trim()
                if (title.isBlank()) continue

                val poster = obj.optString("poster").trim()
                if (poster.isBlank()) continue

                val background = obj.optString("background").trim().ifBlank { poster }
                val logo = obj.optString("logo").trim()
                val rating = obj.optString("imdbRating").trim()
                val year = obj.optString("releaseInfo").trim().take(4)
                val synopsis = obj.optString("description").trim()

                val genres = buildList {
                    val arr = obj.optJSONArray("genres")
                    if (arr != null) {
                        for (g in 0 until minOf(arr.length(), 3)) {
                            val label = arr.optString(g).trim()
                            if (label.isNotEmpty()) add(label)
                        }
                    }
                }

                val routeType = if (mediaType == "series") "tv" else "movie"
                val watchUrl = if (tmdbId.isNotEmpty() && tmdbId != "null") {
                    "$cinejoyOrigin/watch/$routeType/$tmdbId"
                } else {
                    "$cinejoyOrigin/"
                }

                results.add(
                    MediaItem(
                        id = "CINEMETA:$mediaType:$imdbId",
                        title = title,
                        detailUrl = watchUrl,
                        posterUrl = poster,
                        backdropUrl = background,
                        logoUrl = logo,
                        source = StreamSource.MOVIES,
                        mediaType = mediaType,
                        qualityBadge = if (rating.isNotBlank()) "★ $rating" else "HD",
                        rating = rating,
                        year = year,
                        genres = genres,
                        synopsis = synopsis
                    )
                )
                if (results.size >= 30) break
            }
            results
        }.getOrDefault(emptyList())
    }

    private fun parseAnikotoCards(doc: Document, baseUrl: String): List<MediaItem> {
        val seen = LinkedHashSet<String>()
        val results = mutableListOf<MediaItem>()

        // Exact AniKoto DOM: div.item > div.ani.poster > a[href] + img[src, alt] + .ep-status.sub/.dub + .meta .right
        val nodes = doc.select("div.item, .ani.poster, .flw-item, article")
        for (node in nodes) {
            val anchor = node.selectFirst("a[href]") ?: continue
            val href = anchor.absUrl("href")
            if (!href.startsWith("http://") && !href.startsWith("https://")) continue
            if (href.trimEnd('/') == baseUrl.trimEnd('/')) continue

            val img = node.selectFirst("img") ?: continue
            val poster = extractImageUrl(img)
            if (poster.isBlank()) continue

            val title = node.selectFirst(".d-title, .film-name, .name, h3, h2")?.text()?.trim()
                ?.ifBlank { null }
                ?: img.attr("alt").trim().ifBlank { null }
                ?: anchor.attr("title").trim().ifBlank { null }
                ?: continue
            if (title.length < 2) continue

            val subEp = node.selectFirst(".ep-status.sub")?.text()?.trim().orEmpty()
            val dubEp = node.selectFirst(".ep-status.dub")?.text()?.trim().orEmpty()
            val rightType = node.selectFirst(".meta .right")?.text()?.trim().orEmpty()

            val badge = when {
                subEp.isNotBlank() && dubEp.isNotBlank() -> "SUB $subEp · DUB"
                subEp.isNotBlank() -> "EP $subEp"
                rightType.isNotBlank() -> rightType.uppercase()
                else -> "ANIME"
            }

            if (seen.add(href)) {
                results.add(
                    MediaItem(
                        id = "ANIKOTO:${href.hashCode()}",
                        title = title,
                        detailUrl = href,
                        posterUrl = poster,
                        backdropUrl = poster,
                        source = StreamSource.ANIME,
                        mediaType = "anime",
                        qualityBadge = badge.take(14),
                        genres = listOfNotNull(rightType.takeIf { it.isNotBlank() }, "Anime"),
                        synopsis = "Watch $title online in HD on AniKoto."
                    )
                )
            }
            if (results.size >= 30) break
        }
        return results
    }

    private fun extractImageUrl(img: Element): String {
        val attrs = listOf("data-src", "data-original", "data-lazy-src", "src")
        for (attr in attrs) {
            val abs = img.absUrl(attr)
            if (abs.startsWith("http://") || abs.startsWith("https://")) return abs
        }
        return ""
    }

    private fun parseEpisodes(doc: Document, detailUrl: String): List<EpisodeItem> {
        val seen = LinkedHashSet<String>()
        val list = mutableListOf<EpisodeItem>()
        for (el in doc.select(".episodes a[href], .ep-item a[href], a[href*='/ep-'], a[href*='episode']")) {
            val href = el.absUrl("href")
            if (href.isBlank() || href == detailUrl || !href.startsWith("http")) continue
            if (!seen.add(href)) continue
            val label = el.attr("title").ifBlank { el.text() }.trim()
            val num = Regex("\\d+").find(label)?.value ?: (list.size + 1).toString()
            list.add(
                EpisodeItem(
                    number = num,
                    title = label.ifBlank { "Episode $num" }.take(40),
                    watchUrl = href
                )
            )
            if (list.size >= 100) break
        }
        return list
    }

    private fun findDirectStreamInHtml(html: String): String? {
        val m3u8 = Regex("""https?://[^\s"'<>\\]+\.m3u8[^\s"'<>\\]*""").find(html)?.value
        if (m3u8 != null) return m3u8
        return Regex("""https?://[^\s"'<>\\]+\.mp4[^\s"'<>\\]*""").find(html)?.value
    }

    private fun fetchText(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "application/json, text/html, */*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    lastError = "HTTP ${response.code} from ${request.url.host}"
                    return null
                }
                response.body?.string()
            }
        } catch (e: Exception) {
            lastError = "${e.javaClass.simpleName}: ${e.localizedMessage ?: "network error"}"
            null
        }
    }

    private fun extractOrigin(url: String): String {
        return Regex("""^(https?://[^/]+)""").find(url)?.groupValues?.getOrNull(1) ?: url
    }
}

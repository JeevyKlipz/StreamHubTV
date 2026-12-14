package com.personal.streamhubtv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

class StreamSourceEngine {
    companion object {
        const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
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

    suspend fun fetchCatalog(source: StreamSource, baseUrl: String): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val html = fetchHtml(baseUrl) ?: return@withContext emptyList()
            val doc = Jsoup.parse(html, baseUrl)
            parseMediaCards(doc, source, baseUrl)
        }

    suspend fun search(query: String, source: StreamSource, baseUrl: String): List<MediaItem> =
        withContext(Dispatchers.IO) {
            val encoded = URLEncoder.encode(query.trim(), "UTF-8")
            val trimmedBase = baseUrl.trimEnd('/')
            val origin = extractOrigin(trimmedBase)

            val candidates = when (source) {
                StreamSource.MOVIES -> listOf(
                    "$origin/?s=$encoded",
                    "$origin/search?keyword=$encoded",
                    "$origin/search/$encoded"
                )
                StreamSource.ANIME -> listOf(
                    "$origin/filter?keyword=$encoded",
                    "$origin/search?keyword=$encoded",
                    "$origin/?s=$encoded"
                )
            }

            for (searchUrl in candidates) {
                val html = fetchHtml(searchUrl) ?: continue
                val doc = Jsoup.parse(html, searchUrl)
                val parsed = parseMediaCards(doc, source, searchUrl)
                if (parsed.isNotEmpty()) {
                    return@withContext parsed
                }
            }
            emptyList()
        }

    suspend fun fetchDetails(item: MediaItem): MediaDetail = withContext(Dispatchers.IO) {
        val html = fetchHtml(item.detailUrl)
            ?: return@withContext MediaDetail(
                item = item,
                synopsis = item.synopsis.ifBlank { "Open in player to start watching." },
                episodes = emptyList()
            )

        val doc = Jsoup.parse(html, item.detailUrl)

        val synopsis = doc.selectFirst(
            "meta[name=description], .description, .synopsis, .film-description, .entry-content p, .summary, .overview"
        )?.let { el ->
            if (el.tagName().equals("meta", ignoreCase = true)) el.attr("content") else el.text()
        }?.trim().orEmpty().ifBlank {
            item.synopsis.ifBlank { "Ready to stream from ${item.source.badge}." }
        }

        val ogImage = doc.selectFirst("meta[property=og:image]")?.attr("abs:content").orEmpty()
        val updatedItem = item.copy(
            backdropUrl = ogImage.ifBlank { item.backdropUrl },
            synopsis = synopsis
        )

        val episodes = parseEpisodes(doc, item.detailUrl)
        val directStream = findDirectStreamInHtml(html)

        MediaDetail(
            item = updatedItem,
            synopsis = synopsis,
            episodes = episodes,
            directStreamUrl = directStream,
            refererUrl = item.detailUrl
        )
    }

    private fun fetchHtml(url: String): String? {
        return try {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", DESKTOP_USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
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

    private fun parseMediaCards(doc: Document, source: StreamSource, baseUrl: String): List<MediaItem> {
        val selectors = listOf(
            ".flw-item",
            ".film_list-wrap .item",
            ".movie-item",
            ".ml-item",
            "article.item",
            "article",
            ".items .item",
            ".poster",
            ".card"
        )

        val seenUrls = LinkedHashSet<String>()
        val results = mutableListOf<MediaItem>()

        for (selector in selectors) {
            val nodes = doc.select(selector)
            for (node in nodes) {
                val item = extractCard(node, source) ?: continue
                if (seenUrls.add(item.detailUrl)) {
                    results.add(item)
                }
                if (results.size >= 30) break
            }
            if (results.size >= 8) break
        }

        // Broad fallback: any anchor wrapping an image with meaningful alt/title
        if (results.isEmpty()) {
            for (anchor in doc.select("a[href]")) {
                val img = anchor.selectFirst("img") ?: continue
                val href = anchor.absUrl("href")
                if (!isLikelyDetailLink(href, baseUrl)) continue
                val poster = extractImageUrl(img)
                if (poster.isBlank()) continue
                val title = anchor.attr("title").ifBlank { img.attr("alt") }.ifBlank { anchor.text() }.trim()
                if (title.length < 2) continue
                if (seenUrls.add(href)) {
                    results.add(
                        MediaItem(
                            id = "${source.name}:${href.hashCode()}",
                            title = title,
                            detailUrl = href,
                            posterUrl = poster,
                            source = source
                        )
                    )
                }
                if (results.size >= 24) break
            }
        }

        return results
    }

    private fun extractCard(node: Element, source: StreamSource): MediaItem? {
        val anchor = node.selectFirst("a[href]") ?: return null
        val href = anchor.absUrl("href")
        if (!href.startsWith("http://") && !href.startsWith("https://")) return null

        val img = node.selectFirst("img") ?: return null
        val poster = extractImageUrl(img)
        if (poster.isBlank()) return null

        val title = node.selectFirst(".film-name, .title, h2, h3, h4, .name")?.text()?.trim()
            ?.ifBlank { null }
            ?: anchor.attr("title").trim().ifBlank { null }
            ?: img.attr("alt").trim().ifBlank { null }
            ?: return null

        if (title.length < 2) return null

        val quality = node.selectFirst(".quality, .tick-item, .badge, .ep, .mli-quality")?.text()?.trim().orEmpty()
        val year = node.selectFirst(".fdi-item, .year, .date")?.text()?.trim().orEmpty()
            .takeIf { it.matches(Regex("^(19|20)\\d{2}$")) }.orEmpty()

        return MediaItem(
            id = "${source.name}:${href.hashCode()}",
            title = title,
            detailUrl = href,
            posterUrl = poster,
            backdropUrl = poster,
            source = source,
            qualityBadge = quality.take(10),
            year = year
        )
    }

    private fun extractImageUrl(img: Element): String {
        val attrs = listOf("data-src", "data-original", "data-lazy-src", "src")
        for (attr in attrs) {
            val abs = img.absUrl(attr)
            if (abs.startsWith("http://") || abs.startsWith("https://")) {
                return abs
            }
        }
        return ""
    }

    private fun parseEpisodes(doc: Document, detailUrl: String): List<EpisodeItem> {
        val epSelectors = listOf(
            ".ep-item",
            ".episodes a[href]",
            ".episode-list a[href]",
            "a[href*='episode']",
            "a[href*='watch']"
        )
        val seen = LinkedHashSet<String>()
        val list = mutableListOf<EpisodeItem>()

        for (selector in epSelectors) {
            for (el in doc.select(selector)) {
                val anchor = if (el.tagName().equals("a", true)) el else el.selectFirst("a[href]") ?: continue
                val href = anchor.absUrl("href")
                if (href.isBlank() || href == detailUrl || !href.startsWith("http")) continue
                if (!seen.add(href)) continue

                val label = anchor.attr("title").ifBlank { anchor.text() }.trim()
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
            if (list.isNotEmpty()) break
        }
        return list
    }

    private fun findDirectStreamInHtml(html: String): String? {
        val m3u8 = Regex("""https?://[^\s"'<>\\]+\.m3u8[^\s"'<>\\]*""").find(html)?.value
        if (m3u8 != null) return m3u8
        return Regex("""https?://[^\s"'<>\\]+\.mp4[^\s"'<>\\]*""").find(html)?.value
    }

    private fun isLikelyDetailLink(href: String, baseUrl: String): Boolean {
        if (!href.startsWith("http://") && !href.startsWith("https://")) return false
        if (href.trimEnd('/') == baseUrl.trimEnd('/')) return false
        val lower = href.lowercase()
        val ignored = listOf("login", "register", "contact", "dmca", "privacy", "terms", "facebook", "twitter", "telegram", "discord")
        return ignored.none { lower.contains(it) }
    }

    private fun extractOrigin(url: String): String {
        val match = Regex("""^(https?://[^/]+)""").find(url)
        return match?.groupValues?.getOrNull(1) ?: url
    }
}

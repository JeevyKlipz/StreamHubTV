package com.personal.streamhubtv.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject

class AppSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "streamhub_tv_prefs",
        Context.MODE_PRIVATE
    )

    fun getMirrorUrl(source: StreamSource): String {
        val raw = prefs.getString(source.prefKey, null)?.trim()
        return if (!raw.isNullOrEmpty() && isValidHttpUrl(raw)) raw else source.defaultUrl
    }

    fun setMirrorUrl(source: StreamSource, url: String): Boolean {
        val trimmed = url.trim()
        if (!isValidHttpUrl(trimmed)) return false
        prefs.edit().putString(source.prefKey, trimmed).apply()
        return true
    }

    fun resetMirrorsToDefaults() {
        prefs.edit()
            .putString(StreamSource.MOVIES.prefKey, StreamSource.MOVIES.defaultUrl)
            .putString(StreamSource.ANIME.prefKey, StreamSource.ANIME.defaultUrl)
            .apply()
    }

    fun getContinueWatching(): List<WatchProgress> {
        val raw = prefs.getString(KEY_CONTINUE_WATCHING, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val source = runCatching {
                        StreamSource.valueOf(obj.optString("source", StreamSource.MOVIES.name))
                    }.getOrDefault(StreamSource.MOVIES)
                    add(
                        WatchProgress(
                            itemId = obj.getString("itemId"),
                            title = obj.getString("title"),
                            detailUrl = obj.getString("detailUrl"),
                            posterUrl = obj.optString("posterUrl", ""),
                            source = source,
                            positionMs = obj.optLong("positionMs", 0L),
                            durationMs = obj.optLong("durationMs", 0L),
                            updatedAt = obj.optLong("updatedAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAt }
        }.getOrDefault(emptyList())
    }

    fun saveWatchProgress(progress: WatchProgress) {
        val existing = getContinueWatching()
            .filterNot { it.itemId == progress.itemId }
            .toMutableList()

        // Drop completed items (> 95% watched) from Continue Watching
        if (progress.durationMs <= 0L || progress.positionMs < (progress.durationMs * 0.95).toLong()) {
            existing.add(0, progress)
        }

        val capped = existing.take(MAX_HISTORY_ITEMS)
        val array = JSONArray()
        capped.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("itemId", item.itemId)
                    put("title", item.title)
                    put("detailUrl", item.detailUrl)
                    put("posterUrl", item.posterUrl)
                    put("source", item.source.name)
                    put("positionMs", item.positionMs)
                    put("durationMs", item.durationMs)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        prefs.edit().putString(KEY_CONTINUE_WATCHING, array.toString()).apply()
    }

    fun getSavedPositionMs(itemId: String): Long {
        return getContinueWatching().firstOrNull { it.itemId == itemId }?.positionMs ?: 0L
    }

    fun clearWatchHistory() {
        prefs.edit().remove(KEY_CONTINUE_WATCHING).apply()
    }

    companion object {
        private const val KEY_CONTINUE_WATCHING = "continue_watching_v1"
        private const val MAX_HISTORY_ITEMS = 20

        fun isValidHttpUrl(raw: String): Boolean {
            val trimmed = raw.trim()
            val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host ?: return false
            return (scheme == "http" || scheme == "https") && host.isNotBlank()
        }
    }
}

package com.auralis.youtube.tv.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class TvLibraryStore(context: Context) {

    private val prefs = context.getSharedPreferences("auralis_tv_library", Context.MODE_PRIVATE)

    private val _history = MutableStateFlow(loadVideoList(KEY_HISTORY))
    val history: StateFlow<List<VideoItem>> = _history.asStateFlow()

    private val _watchLater = MutableStateFlow(loadVideoList(KEY_WATCH_LATER))
    val watchLater: StateFlow<List<VideoItem>> = _watchLater.asStateFlow()

    private val _subscriptions = MutableStateFlow(loadChannelList(KEY_SUBSCRIPTIONS))
    val subscriptions: StateFlow<List<ChannelItem>> = _subscriptions.asStateFlow()

    private val _recentSearches = MutableStateFlow(loadStringList(KEY_RECENT_SEARCHES))
    val recentSearches: StateFlow<List<String>> = _recentSearches.asStateFlow()

    fun recordHistory(video: VideoItem, positionMs: Long = 0L) {
        val current = _history.value.toMutableList()
        current.removeAll { it.url == video.url || it.id == video.id }
        current.add(0, video.copy(resumePositionMs = positionMs))
        val trimmed = current.take(MAX_HISTORY)
        _history.value = trimmed
        saveVideoList(KEY_HISTORY, trimmed)
    }

    fun updateResumePosition(videoUrl: String, positionMs: Long) {
        val current = _history.value.toMutableList()
        val idx = current.indexOfFirst { it.url == videoUrl }
        if (idx >= 0) {
            current[idx] = current[idx].copy(resumePositionMs = positionMs)
            _history.value = current
            saveVideoList(KEY_HISTORY, current)
        }
    }

    fun getResumePosition(videoUrl: String): Long {
        return _history.value.firstOrNull { it.url == videoUrl }?.resumePositionMs ?: 0L
    }

    fun toggleWatchLater(video: VideoItem): Boolean {
        val current = _watchLater.value.toMutableList()
        val exists = current.any { it.url == video.url || it.id == video.id }
        if (exists) {
            current.removeAll { it.url == video.url || it.id == video.id }
        } else {
            current.add(0, video)
        }
        val trimmed = current.take(MAX_WATCH_LATER)
        _watchLater.value = trimmed
        saveVideoList(KEY_WATCH_LATER, trimmed)
        return !exists
    }

    fun isInWatchLater(videoUrl: String): Boolean {
        return _watchLater.value.any { it.url == videoUrl }
    }

    fun toggleSubscription(channel: ChannelItem): Boolean {
        val current = _subscriptions.value.toMutableList()
        val exists = current.any { it.url == channel.url }
        if (exists) {
            current.removeAll { it.url == channel.url }
        } else {
            current.add(0, channel)
        }
        _subscriptions.value = current
        saveChannelList(KEY_SUBSCRIPTIONS, current)
        return !exists
    }

    fun isSubscribed(channelUrl: String): Boolean {
        return _subscriptions.value.any { it.url == channelUrl }
    }

    fun addSearchQuery(query: String) {
        val clean = query.trim()
        if (clean.isEmpty()) return
        val current = _recentSearches.value.toMutableList()
        current.removeAll { it.equals(clean, ignoreCase = true) }
        current.add(0, clean)
        val trimmed = current.take(12)
        _recentSearches.value = trimmed
        saveStringList(KEY_RECENT_SEARCHES, trimmed)
    }

    fun clearHistory() {
        _history.value = emptyList()
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private fun saveVideoList(key: String, list: List<VideoItem>) {
        val arr = JSONArray()
        list.forEach { v ->
            arr.put(JSONObject().apply {
                put("id", v.id)
                put("url", v.url)
                put("title", v.title)
                put("channelName", v.channelName)
                put("channelUrl", v.channelUrl)
                put("thumbnailUrl", v.thumbnailUrl)
                put("channelAvatarUrl", v.channelAvatarUrl)
                put("durationSec", v.durationSec)
                put("viewCount", v.viewCount)
                put("uploadedText", v.uploadedText)
                put("isLive", v.isLive)
                put("resumePositionMs", v.resumePositionMs)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun loadVideoList(key: String): List<VideoItem> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        VideoItem(
                            id = o.optString("id"),
                            url = o.optString("url"),
                            title = o.optString("title"),
                            channelName = o.optString("channelName"),
                            channelUrl = o.optString("channelUrl"),
                            thumbnailUrl = o.optString("thumbnailUrl"),
                            channelAvatarUrl = o.optString("channelAvatarUrl"),
                            durationSec = o.optLong("durationSec", -1L),
                            viewCount = o.optLong("viewCount", -1L),
                            uploadedText = o.optString("uploadedText"),
                            isLive = o.optBoolean("isLive", false),
                            resumePositionMs = o.optLong("resumePositionMs", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveChannelList(key: String, list: List<ChannelItem>) {
        val arr = JSONArray()
        list.forEach { c ->
            arr.put(JSONObject().apply {
                put("url", c.url)
                put("name", c.name)
                put("avatarUrl", c.avatarUrl)
                put("subscriberCount", c.subscriberCount)
                put("description", c.description)
            })
        }
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun loadChannelList(key: String): List<ChannelItem> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        ChannelItem(
                            url = o.optString("url"),
                            name = o.optString("name"),
                            avatarUrl = o.optString("avatarUrl"),
                            subscriberCount = o.optLong("subscriberCount", -1L),
                            description = o.optString("description")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun saveStringList(key: String, list: List<String>) {
        val arr = JSONArray(list)
        prefs.edit().putString(key, arr.toString()).apply()
    }

    private fun loadStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optString(i)
                    if (s.isNotBlank()) add(s)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    companion object {
        private const val KEY_HISTORY = "watch_history"
        private const val KEY_WATCH_LATER = "watch_later"
        private const val KEY_SUBSCRIPTIONS = "subscriptions"
        private const val KEY_RECENT_SEARCHES = "recent_searches"
        private const val MAX_HISTORY = 60
        private const val MAX_WATCH_LATER = 100
    }
}


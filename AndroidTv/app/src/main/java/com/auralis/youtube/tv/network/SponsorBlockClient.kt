package com.auralis.youtube.tv.network

import com.auralis.youtube.tv.data.SkipSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.security.MessageDigest

class SponsorBlockClient {

    suspend fun fetchSegments(
        videoId: String,
        categories: Set<String>
    ): List<SkipSegment> = withContext(Dispatchers.IO) {
        if (videoId.isBlank() || categories.isEmpty()) return@withContext emptyList()

        try {
            val hashPrefix = sha256Prefix(videoId, 4)
            val categoriesJson = JSONArray(categories.toList()).toString()
            val encodedCategories = URLEncoder.encode(categoriesJson, "UTF-8")
            val url = "https://sponsor.ajay.app/api/skipSegments/$hashPrefix?categories=$encodedCategories"

            val request = Request.Builder()
                .url(url)
                .header("Accept", "application/json")
                .build()

            OkHttpDownloader.sharedClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext emptyList()
                val body = response.body?.string() ?: return@withContext emptyList()
                val rootArray = JSONArray(body)
                val segments = mutableListOf<SkipSegment>()

                for (i in 0 until rootArray.length()) {
                    val videoObj = rootArray.optJSONObject(i) ?: continue
                    if (videoObj.optString("videoID") != videoId) continue
                    val segArray = videoObj.optJSONArray("segments") ?: continue
                    for (j in 0 until segArray.length()) {
                        val segObj = segArray.optJSONObject(j) ?: continue
                        val range = segObj.optJSONArray("segment") ?: continue
                        if (range.length() < 2) continue
                        val startMs = (range.optDouble(0, 0.0) * 1000.0).toLong()
                        val endMs = (range.optDouble(1, 0.0) * 1000.0).toLong()
                        if (endMs <= startMs) continue
                        segments.add(
                            SkipSegment(
                                uuid = segObj.optString("UUID", "$i-$j"),
                                startMs = startMs,
                                endMs = endMs,
                                category = segObj.optString("category", "sponsor")
                            )
                        )
                    }
                }
                segments.sortedBy { it.startMs }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun sha256Prefix(input: String, length: Int): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return hex.take(length)
    }
}


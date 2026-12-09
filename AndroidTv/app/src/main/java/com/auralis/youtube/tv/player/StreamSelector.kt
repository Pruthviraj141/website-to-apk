package com.auralis.youtube.tv.player

import com.auralis.youtube.tv.data.AppSettings
import com.auralis.youtube.tv.data.CodecPref
import com.auralis.youtube.tv.data.PlayableVideo
import com.auralis.youtube.tv.data.VideoStreamOption

object StreamSelector {

    fun selectBestStream(
        video: PlayableVideo,
        settings: AppSettings
    ): VideoStreamOption? {
        val options = video.streamOptions
        if (options.isEmpty()) return null

        val maxHeight = settings.qualityPref.maxHeight
        val withinCap = options.filter { it.height in 1..maxHeight }
        val pool = withinCap.ifEmpty { options }

        return pool.maxWithOrNull(
            compareBy<VideoStreamOption> { opt ->
                if (settings.codecPref == CodecPref.H264_COMPAT) {
                    codecPriorityH264(opt.codec)
                } else {
                    codecPriorityAuto(opt.codec)
                }
            }
                .thenBy { it.height }
                .thenBy { it.fps }
                .thenBy { !it.isProgressive }
        )
    }

    private fun codecPriorityH264(codec: String): Int {
        val c = codec.lowercase()
        return when {
            c.contains("avc") || c.contains("h264") -> 3
            c.contains("vp9") -> 2
            c.contains("av01") || c.contains("av1") -> 0
            else -> 1
        }
    }

    private fun codecPriorityAuto(codec: String): Int {
        val c = codec.lowercase()
        return when {
            c.contains("vp9") -> 3
            c.contains("avc") || c.contains("h264") -> 2
            c.contains("av01") || c.contains("av1") -> 1
            else -> 0
        }
    }
}


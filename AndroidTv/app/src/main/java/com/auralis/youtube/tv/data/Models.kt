package com.auralis.youtube.tv.data

import org.schabi.newpipe.extractor.stream.StreamType

data class VideoItem(
    val id: String,
    val url: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val thumbnailUrl: String,
    val channelAvatarUrl: String = "",
    val durationSec: Long = -1L,
    val viewCount: Long = -1L,
    val uploadedText: String = "",
    val isLive: Boolean = false,
    val resumePositionMs: Long = 0L
)

data class ChannelItem(
    val url: String,
    val name: String,
    val avatarUrl: String,
    val subscriberCount: Long = -1L,
    val description: String = ""
)

data class HomeFeedSection(
    val id: String,
    val title: String,
    val items: List<VideoItem>
)

data class VideoStreamOption(
    val label: String,
    val height: Int,
    val fps: Int,
    val codec: String,
    val videoUrl: String,
    val audioUrl: String?,
    val isProgressive: Boolean
)

data class SubtitleOption(
    val label: String,
    val languageTag: String,
    val url: String,
    val mimeType: String
)

data class SkipSegment(
    val uuid: String,
    val startMs: Long,
    val endMs: Long,
    val category: String
)

data class PlayableVideo(
    val id: String,
    val url: String,
    val title: String,
    val channelName: String,
    val channelUrl: String,
    val channelAvatarUrl: String,
    val thumbnailUrl: String,
    val durationSec: Long,
    val viewCount: Long,
    val likeCount: Long,
    val description: String,
    val isLive: Boolean,
    val streamType: StreamType,
    val dashMpdUrl: String?,
    val hlsUrl: String?,
    val streamOptions: List<VideoStreamOption>,
    val subtitles: List<SubtitleOption>,
    val relatedVideos: List<VideoItem>,
    val skipSegments: List<SkipSegment>
)

enum class VideoQualityPref(val label: String, val maxHeight: Int) {
    AUTO_1080P("Auto (Up to 1080p)", 1080),
    UHD_2160P("4K UHD (2160p)", 2160),
    FHD_1080P("Full HD (1080p)", 1080),
    HD_720P("HD (720p)", 720),
    SD_480P("SD (480p)", 480)
}

enum class CodecPref(val label: String) {
    H264_COMPAT("H.264 Compat (Best for Thomson TV)"),
    AUTO("Auto (H.264 / VP9)")
}

data class AppSettings(
    val qualityPref: VideoQualityPref = VideoQualityPref.AUTO_1080P,
    val codecPref: CodecPref = CodecPref.H264_COMPAT,
    val sponsorBlockEnabled: Boolean = true,
    val skipSponsor: Boolean = true,
    val skipSelfPromo: Boolean = true,
    val skipIntroOutro: Boolean = true,
    val skipInteraction: Boolean = false
) {
    fun activeSponsorBlockCategories(): Set<String> {
        if (!sponsorBlockEnabled) return emptySet()
        val set = mutableSetOf<String>()
        if (skipSponsor) set.add("sponsor")
        if (skipSelfPromo) set.add("selfpromo")
        if (skipIntroOutro) {
            set.add("intro")
            set.add("outro")
        }
        if (skipInteraction) set.add("interaction")
        return set
    }
}

enum class SearchFilter(val label: String, val contentFilter: String?) {
    ALL("All", null),
    VIDEOS("Videos", "videos"),
    CHANNELS("Channels", "channels")
}

data class SearchResults(
    val videos: List<VideoItem>,
    val channels: List<ChannelItem>
)

data class ChannelDetail(
    val url: String,
    val name: String,
    val avatarUrl: String,
    val bannerUrl: String,
    val subscriberCount: Long,
    val description: String,
    val videos: List<VideoItem>
)


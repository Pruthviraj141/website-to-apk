package com.auralis.youtube.tv.data

import com.auralis.youtube.tv.network.SponsorBlockClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.kiosk.KioskInfo
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType

class YouTubeRepository(
    private val sponsorBlockClient: SponsorBlockClient = SponsorBlockClient()
) {
    private val youtube = ServiceList.YouTube

    suspend fun loadHomeSections(
        subscribedChannels: List<ChannelItem>
    ): List<HomeFeedSection> = withContext(Dispatchers.IO) {
        coroutineScope {
            val subTask = async {
                if (subscribedChannels.isEmpty()) return@async null
                val subVideos = subscribedChannels.take(5).map { ch ->
                    async { runCatching { loadChannelVideos(ch.url, limit = 6) }.getOrDefault(emptyList()) }
                }.awaitAll().flatten().distinctBy { it.id }.take(18)
                if (subVideos.isNotEmpty()) {
                    HomeFeedSection("subscriptions", "From Your Subscriptions", subVideos)
                } else null
            }

            // Query active category kiosks (safe even after YouTube removed global /feed/trending)
            val kioskDefs = listOf(
                "trending_music" to "Trending Music",
                "trending_gaming" to "Gaming",
                "trending_movies_and_shows" to "Movies & Trailers",
                "live" to "Live Now"
            )

            val kioskTasks = kioskDefs.map { (kioskId, label) ->
                async {
                    runCatching {
                        val available = youtube.kioskList.availableKiosks
                        if (!available.contains(kioskId)) return@runCatching null
                        val extractor = youtube.kioskList.getExtractorById(kioskId, null)
                        val info = KioskInfo.getInfo(extractor)
                        val videos = info.relatedItems
                            .filterIsInstance<StreamInfoItem>()
                            .map { it.toVideoItem() }
                            .take(18)
                        if (videos.isNotEmpty()) HomeFeedSection(kioskId, label, videos) else null
                    }.getOrNull()
                }
            }

            // Curated search carousels guarantee rich TV home rows regardless of regional kiosk changes
            val curatedQueries = listOf(
                "popular" to ("Popular on YouTube" to "trending videos today"),
                "tech" to ("Tech & Reviews" to "technology reviews 4k"),
                "podcasts" to ("Podcasts & Conversations" to "podcast full episode"),
                "sports" to ("Sports Highlights" to "sports highlights today")
            )

            val curatedTasks = curatedQueries.map { (id, pair) ->
                async {
                    runCatching {
                        val videos = searchVideos(pair.second, limit = 16)
                        if (videos.isNotEmpty()) HomeFeedSection(id, pair.first, videos) else null
                    }.getOrNull()
                }
            }

            val sections = mutableListOf<HomeFeedSection>()
            subTask.await()?.let { sections.add(it) }
            curatedTasks.firstOrNull()?.await()?.let { sections.add(it) }
            kioskTasks.awaitAll().filterNotNull().forEach { sections.add(it) }
            curatedTasks.drop(1).awaitAll().filterNotNull().forEach { sections.add(it) }
            sections
        }
    }

    suspend fun search(query: String, filter: SearchFilter = SearchFilter.ALL): SearchResults =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext SearchResults(emptyList(), emptyList())

            val contentFilters = filter.contentFilter?.let { listOf(it) } ?: emptyList()
            val qh = youtube.searchQHFactory.fromQuery(clean, contentFilters, "")
            val extractor = youtube.getSearchExtractor(qh)
            extractor.fetchPage()

            val items = extractor.initialPage.items
            val videos = items.filterIsInstance<StreamInfoItem>().map { it.toVideoItem() }
            val channels = items.filterIsInstance<ChannelInfoItem>().map { it.toChannelItem() }
            SearchResults(videos = videos, channels = channels)
        }

    suspend fun getSuggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        runCatching {
            youtube.suggestionExtractor.suggestionList(clean).take(8)
        }.getOrDefault(emptyList())
    }

    suspend fun loadChannel(channelUrl: String): ChannelDetail = withContext(Dispatchers.IO) {
        val info = ChannelInfo.getInfo(youtube, channelUrl)
        val videos = loadChannelVideosFromInfo(info, limit = 24)
        ChannelDetail(
            url = info.url,
            name = info.name,
            avatarUrl = bestImageUrl(info.avatars),
            bannerUrl = bestImageUrl(info.banners),
            subscriberCount = info.subscriberCount,
            description = info.description ?: "",
            videos = videos
        )
    }

    suspend fun loadPlayableVideo(
        videoUrl: String,
        sponsorBlockCategories: Set<String>
    ): PlayableVideo = withContext(Dispatchers.IO) {
        coroutineScope {
            val infoDeferred = async { StreamInfo.getInfo(youtube, videoUrl) }
            val info = infoDeferred.await()
            val sbDeferred = async {
                sponsorBlockClient.fetchSegments(info.id, sponsorBlockCategories)
            }

            val bestAudio = info.audioStreams
                .filter { it.isUrl && it.content.isNotBlank() }
                .sortedByDescending {
                    // Prefer AAC/M4A for broadest hardware compatibility on Thomson TVs, then bitrate
                    val isM4a = it.format?.name?.contains("M4A", ignoreCase = true) == true
                    (if (isM4a) 1_000_000 else 0) + it.averageBitrate
                }
                .firstOrNull()

            val adaptiveOptions = info.videoOnlyStreams
                .filter { it.isUrl && it.content.isNotBlank() && bestAudio != null }
                .map { v ->
                    val codec = v.codec ?: v.format?.name ?: "h264"
                    VideoStreamOption(
                        label = "${v.getResolution()}${if (v.fps > 30) "${v.fps}" else ""} (${shortCodecName(codec)})",
                        height = v.height,
                        fps = v.fps,
                        codec = codec,
                        videoUrl = v.content,
                        audioUrl = bestAudio?.content,
                        isProgressive = false
                    )
                }

            val progressiveOptions = info.videoStreams
                .filter { it.isUrl && it.content.isNotBlank() }
                .map { v ->
                    val codec = v.codec ?: v.format?.name ?: "mp4"
                    VideoStreamOption(
                        label = "${v.getResolution()} (Muxed)",
                        height = v.height,
                        fps = v.fps,
                        codec = codec,
                        videoUrl = v.content,
                        audioUrl = null,
                        isProgressive = true
                    )
                }

            val combinedOptions = (adaptiveOptions + progressiveOptions)
                .distinctBy { "${it.height}-${it.fps}-${shortCodecName(it.codec)}-${it.isProgressive}" }
                .sortedWith(
                    compareByDescending<VideoStreamOption> { it.height }
                        .thenByDescending { it.fps }
                        .thenByDescending { it.codec.contains("avc", ignoreCase = true) }
                )

            val subtitleOptions = info.subtitles
                .filter { it.isUrl && it.content.isNotBlank() }
                .map { sub ->
                    SubtitleOption(
                        label = sub.displayLanguageName.ifBlank { sub.languageTag },
                        languageTag = sub.languageTag,
                        url = sub.content,
                        mimeType = sub.format?.mimeType ?: "text/vtt"
                    )
                }

            val related = info.relatedItems
                .filterIsInstance<StreamInfoItem>()
                .map { it.toVideoItem() }
                .take(20)

            val isLive = info.streamType == StreamType.LIVE_STREAM ||
                info.streamType == StreamType.AUDIO_LIVE_STREAM

            PlayableVideo(
                id = info.id,
                url = info.url,
                title = info.name,
                channelName = info.uploaderName ?: "",
                channelUrl = info.uploaderUrl ?: "",
                channelAvatarUrl = bestImageUrl(info.uploaderAvatars),
                thumbnailUrl = bestImageUrl(info.thumbnails),
                durationSec = info.duration,
                viewCount = info.viewCount,
                likeCount = info.likeCount,
                description = info.description?.content ?: "",
                isLive = isLive,
                streamType = info.streamType,
                dashMpdUrl = info.dashMpdUrl?.takeIf { it.isNotBlank() },
                hlsUrl = info.hlsUrl?.takeIf { it.isNotBlank() },
                streamOptions = combinedOptions,
                subtitles = subtitleOptions,
                relatedVideos = related,
                skipSegments = sbDeferred.await()
            )
        }
    }

    private fun searchVideos(query: String, limit: Int): List<VideoItem> {
        val qh = youtube.searchQHFactory.fromQuery(query, listOf("videos"), "")
        val extractor = youtube.getSearchExtractor(qh)
        extractor.fetchPage()
        return extractor.initialPage.items
            .filterIsInstance<StreamInfoItem>()
            .map { it.toVideoItem() }
            .take(limit)
    }

    private fun loadChannelVideos(channelUrl: String, limit: Int): List<VideoItem> {
        val info = ChannelInfo.getInfo(youtube, channelUrl)
        return loadChannelVideosFromInfo(info, limit)
    }

    private fun loadChannelVideosFromInfo(info: ChannelInfo, limit: Int): List<VideoItem> {
        val videosTab = info.tabs.firstOrNull { tab ->
            tab.contentFilters.contains(ChannelTabs.VIDEOS)
        } ?: info.tabs.firstOrNull() ?: return emptyList()

        val tabInfo = ChannelTabInfo.getInfo(youtube, videosTab)
        return tabInfo.relatedItems
            .filterIsInstance<StreamInfoItem>()
            .map { it.toVideoItem() }
            .take(limit)
    }

    private fun StreamInfoItem.toVideoItem(): VideoItem {
        val id = extractVideoId(url)
        return VideoItem(
            id = id,
            url = url,
            title = name ?: "",
            channelName = uploaderName ?: "",
            channelUrl = uploaderUrl ?: "",
            thumbnailUrl = bestImageUrl(thumbnails),
            channelAvatarUrl = bestImageUrl(uploaderAvatars),
            durationSec = duration,
            viewCount = viewCount,
            uploadedText = textualUploadDate ?: "",
            isLive = streamType == StreamType.LIVE_STREAM || streamType == StreamType.AUDIO_LIVE_STREAM
        )
    }

    private fun ChannelInfoItem.toChannelItem(): ChannelItem {
        return ChannelItem(
            url = url,
            name = name ?: "",
            avatarUrl = bestImageUrl(thumbnails),
            subscriberCount = subscriberCount,
            description = description ?: ""
        )
    }

    private fun bestImageUrl(images: List<Image>?): String {
        if (images.isNullOrEmpty()) return ""
        return images.maxByOrNull { it.width }?.url ?: images.first().url
    }

    private fun shortCodecName(codec: String): String {
        return when {
            codec.contains("avc", ignoreCase = true) || codec.contains("h264", ignoreCase = true) -> "H.264"
            codec.contains("vp9", ignoreCase = true) -> "VP9"
            codec.contains("av01", ignoreCase = true) || codec.contains("av1", ignoreCase = true) -> "AV1"
            else -> codec.take(6).uppercase()
        }
    }

    private fun extractVideoId(url: String): String {
        val vMatch = Regex("[?&]v=([a-zA-Z0-9_-]{6,})").find(url)
        if (vMatch != null) return vMatch.groupValues[1]
        return url.substringAfterLast('/').substringBefore('?')
    }
}


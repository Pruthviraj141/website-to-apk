package com.auralis.youtube.tv.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.source.SingleSampleMediaSource
import androidx.media3.session.MediaSession
import com.auralis.youtube.tv.data.PlayableVideo
import com.auralis.youtube.tv.data.SubtitleOption
import com.auralis.youtube.tv.data.VideoStreamOption
import com.auralis.youtube.tv.network.OkHttpDownloader

@OptIn(UnstableApi::class)
class ExoPlayerManager(private val context: Context) {

    private val dataSourceFactory = OkHttpDataSource.Factory(OkHttpDownloader.sharedClient)

    var player: ExoPlayer? = null
        private set

    private var mediaSession: MediaSession? = null

    fun getOrCreatePlayer(): ExoPlayer {
        player?.let { return it }

        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                15_000, // minBufferMs - fast & memory-safe for Thomson TVs
                45_000, // maxBufferMs
                1_500,  // bufferForPlaybackMs - quick start
                3_000   // bufferForPlaybackAfterRebufferMs
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        val created = ExoPlayer.Builder(context)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()

        mediaSession = MediaSession.Builder(context, created).build()
        player = created
        return created
    }

    fun play(
        video: PlayableVideo,
        streamOption: VideoStreamOption?,
        subtitleOption: SubtitleOption?,
        startPositionMs: Long = 0L
    ) {
        val exo = getOrCreatePlayer()
        val mediaSource = buildMediaSource(video, streamOption, subtitleOption) ?: return

        exo.setMediaSource(mediaSource)
        if (startPositionMs > 2_000L && !video.isLive) {
            exo.seekTo(startPositionMs)
        }
        exo.prepare()
        exo.playWhenReady = true
    }

    fun switchQualityOrSubtitles(
        video: PlayableVideo,
        streamOption: VideoStreamOption?,
        subtitleOption: SubtitleOption?
    ) {
        val exo = player ?: return
        val currentPos = exo.currentPosition.coerceAtLeast(0L)
        val wasPlaying = exo.playWhenReady
        val mediaSource = buildMediaSource(video, streamOption, subtitleOption) ?: return
        exo.setMediaSource(mediaSource, currentPos)
        exo.prepare()
        exo.playWhenReady = wasPlaying
    }

    private fun buildMediaSource(
        video: PlayableVideo,
        streamOption: VideoStreamOption?,
        subtitleOption: SubtitleOption?
    ): MediaSource? {
        val metadata = MediaMetadata.Builder()
            .setTitle(video.title)
            .setArtist(video.channelName)
            .build()

        val baseSource: MediaSource = when {
            video.isLive && !video.hlsUrl.isNullOrBlank() -> {
                HlsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(
                        MediaItem.Builder()
                            .setUri(video.hlsUrl)
                            .setMediaMetadata(metadata)
                            .build()
                    )
            }

            streamOption != null && streamOption.isProgressive -> {
                ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(
                        MediaItem.Builder()
                            .setUri(streamOption.videoUrl)
                            .setMediaMetadata(metadata)
                            .build()
                    )
            }

            streamOption != null && !streamOption.audioUrl.isNullOrBlank() -> {
                val videoSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(
                        MediaItem.Builder()
                            .setUri(streamOption.videoUrl)
                            .setMediaMetadata(metadata)
                            .build()
                    )
                val audioSource = ProgressiveMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(MediaItem.fromUri(streamOption.audioUrl))
                MergingMediaSource(true, videoSource, audioSource)
            }

            !video.dashMpdUrl.isNullOrBlank() -> {
                DashMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(
                        MediaItem.Builder()
                            .setUri(video.dashMpdUrl)
                            .setMediaMetadata(metadata)
                            .build()
                    )
            }

            !video.hlsUrl.isNullOrBlank() -> {
                HlsMediaSource.Factory(dataSourceFactory)
                    .createMediaSource(
                        MediaItem.Builder()
                            .setUri(video.hlsUrl)
                            .setMediaMetadata(metadata)
                            .build()
                    )
            }

            else -> return null
        }

        if (subtitleOption == null) return baseSource

        val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(subtitleOption.url))
            .setMimeType(subtitleOption.mimeType)
            .setLanguage(subtitleOption.languageTag)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()

        val subSource = SingleSampleMediaSource.Factory(dataSourceFactory)
            .createMediaSource(subConfig, C.TIME_UNSET)

        return MergingMediaSource(baseSource, subSource)
    }

    fun release() {
        mediaSession?.release()
        mediaSession = null
        player?.release()
        player = null
    }
}


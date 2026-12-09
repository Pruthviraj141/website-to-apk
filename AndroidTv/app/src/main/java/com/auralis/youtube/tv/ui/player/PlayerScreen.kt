package com.auralis.youtube.tv.ui.player

import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.auralis.youtube.tv.data.AppSettings
import com.auralis.youtube.tv.data.ChannelItem
import com.auralis.youtube.tv.data.PlayableVideo
import com.auralis.youtube.tv.data.SubtitleOption
import com.auralis.youtube.tv.data.VideoItem
import com.auralis.youtube.tv.data.VideoStreamOption
import com.auralis.youtube.tv.player.ExoPlayerManager
import com.auralis.youtube.tv.player.StreamSelector
import com.auralis.youtube.tv.ui.theme.TvColors
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    playableVideo: PlayableVideo?,
    initialVideo: VideoItem,
    isLoading: Boolean,
    errorMessage: String?,
    settings: AppSettings,
    resumePositionMs: Long,
    isSaved: Boolean,
    isSubscribed: Boolean,
    onRetry: () -> Unit,
    onSavePosition: (String, Long) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit,
    onToggleSubscribe: (ChannelItem) -> Unit,
    onPlayRelated: (VideoItem) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val playerManager = remember { ExoPlayerManager(context) }
    val rootFocus = remember { FocusRequester() }

    var showOverlay by remember { mutableStateOf(false) }
    var lastInteractionTick by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(true) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var bufferedMs by remember { mutableLongStateOf(0L) }
    var currentStream by remember { mutableStateOf<VideoStreamOption?>(null) }
    var currentSubtitle by remember { mutableStateOf<SubtitleOption?>(null) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var statusBadgeText by remember { mutableStateOf<String?>(null) }
    var skippedSegmentIds by remember { mutableStateOf(setOf<String>()) }

    fun saveAndExit() {
        val pos = playerManager.player?.currentPosition ?: 0L
        if (pos > 0L) {
            onSavePosition(initialVideo.url, pos)
        }
        onExit()
    }

    BackHandler {
        if (showOverlay) {
            showOverlay = false
            runCatching { rootFocus.requestFocus() }
        } else {
            saveAndExit()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val pos = playerManager.player?.currentPosition ?: 0L
            if (pos > 0L) {
                onSavePosition(initialVideo.url, pos)
            }
            playerManager.release()
        }
    }

    LaunchedEffect(playableVideo) {
        if (playableVideo != null) {
            skippedSegmentIds = emptySet()
            val selected = StreamSelector.selectBestStream(playableVideo, settings)
            currentStream = selected
            currentSubtitle = null
            playbackSpeed = 1.0f
            playerManager.play(
                video = playableVideo,
                streamOption = selected,
                subtitleOption = null,
                startPositionMs = resumePositionMs
            )
            runCatching { rootFocus.requestFocus() }
        }
    }

    // Auto-hide overlay after 5s of inactivity
    LaunchedEffect(showOverlay, lastInteractionTick) {
        if (showOverlay) {
            delay(5_000L)
            showOverlay = false
            runCatching { rootFocus.requestFocus() }
        }
    }

    // Clear floating seek/SponsorBlock badge after 2.2s
    LaunchedEffect(statusBadgeText) {
        if (statusBadgeText != null) {
            delay(2_200L)
            statusBadgeText = null
        }
    }

    // Real-time progress polling + SponsorBlock auto-skip
    LaunchedEffect(playableVideo) {
        while (true) {
            val exo = playerManager.player
            if (exo != null) {
                isPlaying = exo.isPlaying
                positionMs = exo.currentPosition.coerceAtLeast(0L)
                durationMs = exo.duration.coerceAtLeast(0L)
                bufferedMs = exo.bufferedPosition.coerceAtLeast(0L)

                if (playableVideo != null && !playableVideo.isLive && exo.isPlaying) {
                    val activeSeg = playableVideo.skipSegments.firstOrNull { seg ->
                        !skippedSegmentIds.contains(seg.uuid) &&
                            positionMs >= seg.startMs &&
                            positionMs < seg.endMs - 400L
                    }
                    if (activeSeg != null) {
                        skippedSegmentIds = skippedSegmentIds + activeSeg.uuid
                        exo.seekTo(activeSeg.endMs)
                        val label = activeSeg.category.replaceFirstChar { it.uppercase() }
                        statusBadgeText = "Skipped $label (SponsorBlock)"
                    }
                }
            }
            delay(350L)
        }
    }

    fun seekBy(deltaMs: Long) {
        val exo = playerManager.player ?: return
        val maxDur = exo.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
        val target = (exo.currentPosition + deltaMs).coerceIn(0L, maxDur)
        exo.seekTo(target)
        positionMs = target
        statusBadgeText = if (deltaMs < 0) "-10s" else "+10s"
    }

    fun togglePlayPause() {
        val exo = playerManager.player ?: return
        if (exo.playbackState == Player.STATE_ENDED) {
            exo.seekTo(0L)
            exo.play()
            statusBadgeText = "Replay"
        } else if (exo.isPlaying) {
            exo.pause()
            statusBadgeText = "Paused"
        } else {
            exo.play()
            statusBadgeText = "Playing"
        }
        isPlaying = exo.isPlaying
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(rootFocus)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                if (playableVideo == null) return@onPreviewKeyEvent false

                when (event.key) {
                    Key.Back, Key.Escape -> {
                        if (showOverlay) {
                            showOverlay = false
                            runCatching { rootFocus.requestFocus() }
                        } else {
                            saveAndExit()
                        }
                        true
                    }

                    Key.MediaPlayPause -> {
                        togglePlayPause()
                        true
                    }

                    Key.MediaRewind -> {
                        seekBy(-10_000L)
                        true
                    }

                    Key.MediaFastForward -> {
                        seekBy(10_000L)
                        true
                    }

                    Key.MediaNext, Key.ChannelUp -> {
                        playableVideo.relatedVideos.firstOrNull()?.let { onPlayRelated(it) }
                        true
                    }

                    Key.DirectionCenter, Key.Enter -> {
                        if (!showOverlay) {
                            togglePlayPause()
                            true
                        } else {
                            lastInteractionTick++
                            false
                        }
                    }

                    Key.DirectionLeft -> {
                        if (!showOverlay) {
                            seekBy(-10_000L)
                            true
                        } else {
                            lastInteractionTick++
                            false
                        }
                    }

                    Key.DirectionRight -> {
                        if (!showOverlay) {
                            seekBy(10_000L)
                            true
                        } else {
                            lastInteractionTick++
                            false
                        }
                    }

                    Key.DirectionUp, Key.DirectionDown, Key.Menu, Key.Info -> {
                        if (!showOverlay) {
                            showOverlay = true
                            lastInteractionTick++
                            true
                        } else {
                            lastInteractionTick++
                            false
                        }
                    }

                    else -> false
                }
            }
    ) {
        if (playableVideo != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        keepScreenOn = true
                        layoutParams = FrameLayout.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        player = playerManager.getOrCreatePlayer()
                    }
                },
                update = { view ->
                    if (view.player == null) {
                        view.player = playerManager.getOrCreatePlayer()
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (isLoading) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = initialVideo.title,
                        color = TvColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Loading ad-free stream…",
                        color = TvColors.AccentGreen,
                        fontSize = 14.sp
                    )
                }
            }
        } else if (errorMessage != null && playableVideo == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Could not load video",
                        color = TvColors.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = errorMessage,
                        color = TvColors.TextSecondary,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(18.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.colors(
                            containerColor = TvColors.PrimaryRed,
                            focusedContainerColor = TvColors.FocusBorder,
                            contentColor = Color.White,
                            focusedContentColor = TvColors.Background
                        )
                    ) {
                        Text("Retry")
                    }
                }
            }
        }

        // Subtle SponsorBlock / Seek / Play-Pause status pill
        AnimatedVisibility(
            visible = statusBadgeText != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(28.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(TvColors.Background.copy(alpha = 0.88f))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(
                    text = statusBadgeText ?: "",
                    color = TvColors.AccentGreen,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Full D-Pad Overlay Controls
        AnimatedVisibility(
            visible = showOverlay && playableVideo != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (playableVideo != null) {
                PlayerOverlayControls(
                    video = playableVideo,
                    isPlaying = isPlaying,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    bufferedMs = bufferedMs,
                    currentStream = currentStream,
                    currentSubtitle = currentSubtitle,
                    playbackSpeed = playbackSpeed,
                    isSaved = isSaved,
                    isSubscribed = isSubscribed,
                    onTogglePlayPause = { togglePlayPause() },
                    onSeekBy = { delta -> seekBy(delta) },
                    onSelectStream = { opt ->
                        currentStream = opt
                        playerManager.switchQualityOrSubtitles(playableVideo, opt, currentSubtitle)
                    },
                    onSelectSubtitle = { sub ->
                        currentSubtitle = sub
                        playerManager.switchQualityOrSubtitles(playableVideo, currentStream, sub)
                    },
                    onSelectSpeed = { speed ->
                        playbackSpeed = speed
                        playerManager.player?.setPlaybackSpeed(speed)
                    },
                    onToggleWatchLater = { onToggleWatchLater(initialVideo) },
                    onToggleSubscribe = {
                        if (playableVideo.channelUrl.isNotBlank()) {
                            onToggleSubscribe(
                                ChannelItem(
                                    url = playableVideo.channelUrl,
                                    name = playableVideo.channelName,
                                    avatarUrl = playableVideo.channelAvatarUrl
                                )
                            )
                        }
                    },
                    onPlayRelated = { rel ->
                        val pos = playerManager.player?.currentPosition ?: 0L
                        if (pos > 0L) onSavePosition(initialVideo.url, pos)
                        onPlayRelated(rel)
                    },
                    onExit = { saveAndExit() },
                    onUserInteraction = { lastInteractionTick++ }
                )
            }
        }
    }
}


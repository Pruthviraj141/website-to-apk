package com.auralis.youtube.tv.ui.player

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.FilterChip
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Text
import com.auralis.youtube.tv.data.PlayableVideo
import com.auralis.youtube.tv.data.SubtitleOption
import com.auralis.youtube.tv.data.VideoItem
import com.auralis.youtube.tv.data.VideoStreamOption
import com.auralis.youtube.tv.ui.components.VideoCard
import com.auralis.youtube.tv.ui.theme.TvColors
import com.auralis.youtube.tv.ui.theme.formatCount
import com.auralis.youtube.tv.ui.theme.formatTimeMs

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PlayerOverlayControls(
    video: PlayableVideo,
    isPlaying: Boolean,
    positionMs: Long,
    durationMs: Long,
    bufferedMs: Long,
    currentStream: VideoStreamOption?,
    currentSubtitle: SubtitleOption?,
    playbackSpeed: Float,
    isSaved: Boolean,
    isSubscribed: Boolean,
    onTogglePlayPause: () -> Unit,
    onSeekBy: (Long) -> Unit,
    onSelectStream: (VideoStreamOption) -> Unit,
    onSelectSubtitle: (SubtitleOption?) -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleWatchLater: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onPlayRelated: (VideoItem) -> Unit,
    onExit: () -> Unit,
    onUserInteraction: () -> Unit
) {
    val playPauseFocus = remember { FocusRequester() }
    var activePicker by remember { mutableStateOf<String?>(null) }
    var seekBarFocused by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        runCatching { playPauseFocus.requestFocus() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.25f),
                        Color.Black.copy(alpha = 0.92f)
                    )
                )
            )
            .padding(horizontal = 36.dp, vertical = 26.dp)
    ) {
        // Top metadata & secondary actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    color = TvColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val meta = buildList {
                    if (video.channelName.isNotBlank()) add(video.channelName)
                    if (video.viewCount > 0L) add(formatCount(video.viewCount, "views"))
                    currentStream?.let { add(it.label) }
                }.joinToString("  •  ")
                Text(
                    text = meta,
                    color = TvColors.TextSecondary,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OverlayActionButton(
                    label = if (isSubscribed) "Subscribed" else "Subscribe",
                    highlighted = isSubscribed,
                    onClick = {
                        onUserInteraction()
                        onToggleSubscribe()
                    }
                )
                OverlayActionButton(
                    icon = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                    label = if (isSaved) "Saved" else "Save",
                    onClick = {
                        onUserInteraction()
                        onToggleWatchLater()
                    }
                )
                if (video.streamOptions.isNotEmpty()) {
                    OverlayActionButton(
                        icon = Icons.Default.HighQuality,
                        label = currentStream?.let { "${it.height}p" } ?: "Quality",
                        onClick = {
                            onUserInteraction()
                            activePicker = if (activePicker == "quality") null else "quality"
                        }
                    )
                }
                OverlayActionButton(
                    icon = Icons.Default.Speed,
                    label = "${playbackSpeed}x",
                    onClick = {
                        onUserInteraction()
                        activePicker = if (activePicker == "speed") null else "speed"
                    }
                )
                if (video.subtitles.isNotEmpty()) {
                    OverlayActionButton(
                        icon = Icons.Default.ClosedCaption,
                        label = currentSubtitle?.languageTag?.uppercase() ?: "CC Off",
                        onClick = {
                            onUserInteraction()
                            activePicker = if (activePicker == "cc") null else "cc"
                        }
                    )
                }
            }
        }

        // Inline picker bar (Quality / Speed / Captions)
        if (activePicker != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(14.dp))
                    .background(TvColors.Surface.copy(alpha = 0.96f))
                    .padding(16.dp)
            ) {
                when (activePicker) {
                    "quality" -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(video.streamOptions) { opt ->
                                FilterChip(
                                    selected = opt == currentStream,
                                    onClick = {
                                        onUserInteraction()
                                        onSelectStream(opt)
                                        activePicker = null
                                    }
                                ) {
                                    Text(opt.label)
                                }
                            }
                        }
                    }

                    "speed" -> {
                        val speeds = listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(speeds) { s ->
                                FilterChip(
                                    selected = playbackSpeed == s,
                                    onClick = {
                                        onUserInteraction()
                                        onSelectSpeed(s)
                                        activePicker = null
                                    }
                                ) {
                                    Text("${s}x")
                                }
                            }
                        }
                    }

                    "cc" -> {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            item {
                                FilterChip(
                                    selected = currentSubtitle == null,
                                    onClick = {
                                        onUserInteraction()
                                        onSelectSubtitle(null)
                                        activePicker = null
                                    }
                                ) {
                                    Text("Off")
                                }
                            }
                            items(video.subtitles) { sub ->
                                FilterChip(
                                    selected = sub == currentSubtitle,
                                    onClick = {
                                        onUserInteraction()
                                        onSelectSubtitle(sub)
                                        activePicker = null
                                    }
                                ) {
                                    Text(sub.label)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom controls: Progress bar + Transport + Up Next
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Interactive D-pad Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (video.isLive) "LIVE" else formatTimeMs(positionMs),
                        color = if (video.isLive) TvColors.PrimaryRed else TvColors.TextPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!video.isLive && durationMs > 0L) {
                        Text(
                            text = formatTimeMs(durationMs),
                            color = TvColors.TextSecondary,
                            fontSize = 13.sp
                        )
                    }
                }

                val safeDuration = durationMs.coerceAtLeast(1L)
                val progressFraction = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
                val bufferedFraction = (bufferedMs.toFloat() / safeDuration).coerceIn(0f, 1f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (seekBarFocused) 12.dp else 7.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.22f))
                        .then(
                            if (seekBarFocused) {
                                Modifier.border(2.dp, TvColors.AccentAmber, RoundedCornerShape(6.dp))
                            } else Modifier
                        )
                        .onFocusChanged { seekBarFocused = it.isFocused }
                        .focusable()
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown && !video.isLive) {
                                when (event.key) {
                                    Key.DirectionLeft -> {
                                        onUserInteraction()
                                        onSeekBy(-10_000L)
                                        true
                                    }

                                    Key.DirectionRight -> {
                                        onUserInteraction()
                                        onSeekBy(10_000L)
                                        true
                                    }

                                    else -> false
                                }
                            } else false
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(bufferedFraction)
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.35f))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progressFraction)
                            .fillMaxSize()
                            .background(TvColors.PrimaryRed)
                    )
                    // SponsorBlock segment markers
                    if (!video.isLive && durationMs > 0L) {
                        video.skipSegments.forEach { seg ->
                            val startFrac = (seg.startMs.toFloat() / safeDuration).coerceIn(0f, 1f)
                            val widthFrac = ((seg.endMs - seg.startMs).toFloat() / safeDuration).coerceIn(0.005f, 1f - startFrac)
                            Row(modifier = Modifier.fillMaxSize()) {
                                if (startFrac > 0f) Spacer(modifier = Modifier.weight(startFrac))
                                Box(
                                    modifier = Modifier
                                        .weight(widthFrac)
                                        .fillMaxSize()
                                        .background(TvColors.AccentGreen)
                                )
                                val rem = (1f - startFrac - widthFrac).coerceAtLeast(0f)
                                if (rem > 0f) Spacer(modifier = Modifier.weight(rem))
                            }
                        }
                    }
                }
            }

            // Main Transport Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                IconButton(
                    onClick = {
                        onUserInteraction()
                        onExit()
                    },
                    colors = IconButtonDefaults.colors(
                        containerColor = TvColors.Surface,
                        focusedContainerColor = TvColors.FocusBorder,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = TvColors.Background
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }

                IconButton(
                    onClick = {
                        onUserInteraction()
                        onSeekBy(-10_000L)
                    },
                    colors = IconButtonDefaults.colors(
                        containerColor = TvColors.Surface,
                        focusedContainerColor = TvColors.FocusBorder,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = TvColors.Background
                    )
                ) {
                    Icon(Icons.Default.Replay10, contentDescription = "Rewind 10 seconds")
                }

                IconButton(
                    onClick = {
                        onUserInteraction()
                        onTogglePlayPause()
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .focusRequester(playPauseFocus),
                    colors = IconButtonDefaults.colors(
                        containerColor = TvColors.PrimaryRed,
                        focusedContainerColor = TvColors.FocusBorder,
                        contentColor = Color.White,
                        focusedContentColor = TvColors.Background
                    ),
                    shape = IconButtonDefaults.shape(CircleShape)
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(30.dp)
                    )
                }

                IconButton(
                    onClick = {
                        onUserInteraction()
                        onSeekBy(10_000L)
                    },
                    colors = IconButtonDefaults.colors(
                        containerColor = TvColors.Surface,
                        focusedContainerColor = TvColors.FocusBorder,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = TvColors.Background
                    )
                ) {
                    Icon(Icons.Default.Forward10, contentDescription = "Forward 10 seconds")
                }

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "D-Pad Left/Right: Seek ±10s  •  Center: Play/Pause  •  Back: Exit",
                    color = TvColors.TextSecondary,
                    fontSize = 12.sp
                )
            }

            // Up Next carousel
            if (video.relatedVideos.isNotEmpty()) {
                Text(
                    text = "Up Next",
                    color = TvColors.TextPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 4.dp),
                    modifier = Modifier.focusRestorer()
                ) {
                    items(video.relatedVideos.take(12), key = { it.url }) { rel ->
                        VideoCard(
                            video = rel,
                            cardWidth = 196.dp,
                            onClick = {
                                onUserInteraction()
                                onPlayRelated(rel)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverlayActionButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.colors(
            containerColor = if (highlighted) TvColors.PrimaryRed else TvColors.Surface.copy(alpha = 0.9f),
            focusedContainerColor = TvColors.FocusBorder,
            contentColor = TvColors.TextPrimary,
            focusedContentColor = TvColors.Background
        ),
        border = ButtonDefaults.border(
            border = Border(BorderStroke(1.dp, TvColors.Border)),
            focusedBorder = Border(BorderStroke(2.dp, TvColors.AccentAmber))
        )
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}


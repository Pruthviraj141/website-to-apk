package com.auralis.youtube.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.auralis.youtube.tv.data.HomeFeedSection
import com.auralis.youtube.tv.data.VideoItem
import com.auralis.youtube.tv.ui.components.ProvideTvPivotSpec
import com.auralis.youtube.tv.ui.components.VideoCard
import com.auralis.youtube.tv.ui.theme.TvColors
import com.auralis.youtube.tv.ui.theme.formatCount
import com.auralis.youtube.tv.ui.theme.formatDuration

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun HomeScreen(
    sections: List<HomeFeedSection>,
    continueWatching: List<VideoItem>,
    watchLaterUrls: Set<String>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onToggleWatchLater: (VideoItem) -> Unit
) {
    if (isLoading && sections.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Loading YouTube TV…",
                    color = TvColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Ad-Free Stream Engine + SponsorBlock Active",
                    color = TvColors.AccentGreen,
                    fontSize = 13.sp
                )
            }
        }
        return
    }

    if (errorMessage != null && sections.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Unable to load YouTube feed",
                    color = TvColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage,
                    color = TvColors.TextSecondary,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.colors(
                        containerColor = TvColors.PrimaryRed,
                        focusedContainerColor = TvColors.FocusBorder,
                        contentColor = Color.White,
                        focusedContentColor = TvColors.Background
                    )
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Retry", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val allSections = buildList {
        val resumeList = continueWatching.filter { it.resumePositionMs > 5_000L }.take(12)
        if (resumeList.isNotEmpty()) {
            add(HomeFeedSection("continue_watching", "Continue Watching", resumeList))
        }
        addAll(sections)
    }

    val featuredVideo = sections.firstOrNull()?.items?.firstOrNull()
        ?: continueWatching.firstOrNull()

    ProvideTvPivotSpec(pivotFraction = 0.16f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            if (featuredVideo != null) {
                item(key = "hero_banner") {
                    FeaturedHeroBanner(
                        video = featuredVideo,
                        isSaved = watchLaterUrls.contains(featuredVideo.url),
                        onWatch = { onPlayVideo(featuredVideo) },
                        onToggleWatchLater = { onToggleWatchLater(featuredVideo) }
                    )
                }
            }

            items(allSections, key = { it.id }) { section ->
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = section.title,
                        color = TvColors.TextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(start = 32.dp, bottom = 12.dp)
                    )
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRestorer(),
                        contentPadding = PaddingValues(horizontal = 32.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(section.items, key = { "${section.id}-${it.url}" }) { video ->
                            VideoCard(
                                video = video,
                                onClick = { onPlayVideo(video) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedHeroBanner(
    video: VideoItem,
    isSaved: Boolean,
    onWatch: () -> Unit,
    onToggleWatchLater: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp, end = 32.dp, top = 20.dp)
            .height(250.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(TvColors.Surface)
    ) {
        AsyncImage(
            model = video.thumbnailUrl,
            contentDescription = video.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            TvColors.Background.copy(alpha = 0.96f),
                            TvColors.Background.copy(alpha = 0.78f),
                            Color.Transparent
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(0.65f)
                .padding(28.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = TvColors.AccentGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "AD-FREE • SPONSORBLOCK ACTIVE",
                    color = TvColors.AccentGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = video.title,
                color = TvColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            val meta = buildList {
                if (video.channelName.isNotBlank()) add(video.channelName)
                if (video.viewCount > 0L) add(formatCount(video.viewCount, "views"))
                if (video.durationSec > 0L) add(formatDuration(video.durationSec))
            }.joinToString("  •  ")

            Text(
                text = meta,
                color = TvColors.TextSecondary,
                fontSize = 13.sp,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = onWatch,
                    colors = ButtonDefaults.colors(
                        containerColor = TvColors.PrimaryRed,
                        focusedContainerColor = TvColors.FocusBorder,
                        contentColor = Color.White,
                        focusedContentColor = TvColors.Background
                    ),
                    border = ButtonDefaults.border(
                        focusedBorder = Border(BorderStroke(2.dp, TvColors.AccentAmber))
                    )
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Watch Now", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onToggleWatchLater,
                    colors = ButtonDefaults.colors(
                        containerColor = TvColors.Surface.copy(alpha = 0.85f),
                        focusedContainerColor = TvColors.FocusBorder,
                        contentColor = TvColors.TextPrimary,
                        focusedContentColor = TvColors.Background
                    )
                ) {
                    Icon(
                        imageVector = if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isSaved) "Saved" else "Watch Later")
                }
            }
        }
    }
}


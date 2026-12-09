package com.auralis.youtube.tv.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.auralis.youtube.tv.data.ChannelDetail
import com.auralis.youtube.tv.data.ChannelItem
import com.auralis.youtube.tv.data.VideoItem
import com.auralis.youtube.tv.ui.components.ProvideTvPivotSpec
import com.auralis.youtube.tv.ui.components.VideoCard
import com.auralis.youtube.tv.ui.theme.TvColors
import com.auralis.youtube.tv.ui.theme.formatCount

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun ChannelScreen(
    channelDetail: ChannelDetail?,
    isLoading: Boolean,
    isSubscribed: Boolean,
    onToggleSubscribe: (ChannelItem) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onBack: () -> Unit
) {
    if (isLoading || channelDetail == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (isLoading) "Loading channel…" else "Channel unavailable",
                color = TvColors.TextPrimary,
                fontSize = 18.sp
            )
        }
        return
    }

    val rows = channelDetail.videos.chunked(4)

    ProvideTvPivotSpec(pivotFraction = 0.16f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "channel_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(TvColors.Surface)
                        .padding(22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = channelDetail.avatarUrl,
                        contentDescription = channelDetail.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(TvColors.SurfaceElevated)
                    )
                    Spacer(modifier = Modifier.width(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = channelDetail.name,
                            color = TvColors.TextPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (channelDetail.subscriberCount > 0L) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatCount(channelDetail.subscriberCount, "subscribers"),
                                color = TvColors.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                        if (channelDetail.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = channelDetail.description,
                                color = TvColors.TextSecondary,
                                fontSize = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                onToggleSubscribe(
                                    ChannelItem(
                                        url = channelDetail.url,
                                        name = channelDetail.name,
                                        avatarUrl = channelDetail.avatarUrl,
                                        subscriberCount = channelDetail.subscriberCount,
                                        description = channelDetail.description
                                    )
                                )
                            },
                            colors = ButtonDefaults.colors(
                                containerColor = if (isSubscribed) TvColors.SurfaceElevated else TvColors.PrimaryRed,
                                focusedContainerColor = TvColors.FocusBorder,
                                contentColor = Color.White,
                                focusedContentColor = TvColors.Background
                            )
                        ) {
                            Text(
                                text = if (isSubscribed) "Subscribed ✓" else "Subscribe",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        OutlinedButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Back")
                        }
                    }
                }
            }

            items(rows.size, key = { "ch_row_$it" }) { idx ->
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    modifier = Modifier.focusRestorer()
                ) {
                    items(rows[idx], key = { it.url }) { video ->
                        VideoCard(video = video, onClick = { onPlayVideo(video) })
                    }
                }
            }
        }
    }
}


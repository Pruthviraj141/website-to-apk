package com.auralis.youtube.tv.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Text
import com.auralis.youtube.tv.data.ChannelItem
import com.auralis.youtube.tv.data.VideoItem
import com.auralis.youtube.tv.ui.components.ChannelCard
import com.auralis.youtube.tv.ui.components.ProvideTvPivotSpec
import com.auralis.youtube.tv.ui.components.VideoCard
import com.auralis.youtube.tv.ui.theme.TvColors

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun LibraryScreen(
    subscriptions: List<ChannelItem>,
    watchLater: List<VideoItem>,
    history: List<VideoItem>,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelItem) -> Unit,
    onClearHistory: () -> Unit
) {
    if (subscriptions.isEmpty() && watchLater.isEmpty() && history.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Your Library is Empty",
                    color = TvColors.TextPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Watch videos, save to Watch Later, or subscribe to channels to see them here.",
                    color = TvColors.TextSecondary,
                    fontSize = 14.sp
                )
            }
        }
        return
    }

    ProvideTvPivotSpec(pivotFraction = 0.16f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp)
        ) {
            if (subscriptions.isNotEmpty()) {
                item(key = "subs_row") {
                    Column {
                        Text(
                            text = "Subscribed Channels (${subscriptions.size})",
                            color = TvColors.TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 32.dp, bottom = 12.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 32.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.focusRestorer()
                        ) {
                            items(subscriptions, key = { it.url }) { ch ->
                                ChannelCard(channel = ch, onClick = { onOpenChannel(ch) })
                            }
                        }
                    }
                }
            }

            if (watchLater.isNotEmpty()) {
                item(key = "watch_later_row") {
                    Column {
                        Text(
                            text = "Watch Later (${watchLater.size})",
                            color = TvColors.TextPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(start = 32.dp, bottom = 12.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 32.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.focusRestorer()
                        ) {
                            items(watchLater, key = { "wl_${it.url}" }) { video ->
                                VideoCard(video = video, onClick = { onPlayVideo(video) })
                            }
                        }
                    }
                }
            }

            if (history.isNotEmpty()) {
                item(key = "history_row") {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 32.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Watch History (${history.size})",
                                color = TvColors.TextPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = onClearHistory,
                                colors = ButtonDefaults.colors(
                                    containerColor = TvColors.Surface,
                                    focusedContainerColor = TvColors.FocusBorder,
                                    contentColor = TvColors.TextPrimary,
                                    focusedContentColor = TvColors.Background
                                )
                            ) {
                                Text("Clear History", fontSize = 13.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 32.dp),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            modifier = Modifier.focusRestorer()
                        ) {
                            items(history, key = { "hist_${it.url}" }) { video ->
                                VideoCard(video = video, onClick = { onPlayVideo(video) })
                            }
                        }
                    }
                }
            }
        }
    }
}


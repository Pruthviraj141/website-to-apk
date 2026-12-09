package com.auralis.youtube.tv.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.FilterChip
import androidx.tv.material3.Icon
import androidx.tv.material3.Text
import com.auralis.youtube.tv.data.ChannelItem
import com.auralis.youtube.tv.data.SearchFilter
import com.auralis.youtube.tv.data.SearchResults
import com.auralis.youtube.tv.data.VideoItem
import com.auralis.youtube.tv.ui.components.ChannelCard
import com.auralis.youtube.tv.ui.components.ProvideTvPivotSpec
import com.auralis.youtube.tv.ui.components.TvKeyboard
import com.auralis.youtube.tv.ui.components.VideoCard
import com.auralis.youtube.tv.ui.theme.TvColors

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SearchScreen(
    query: String,
    filter: SearchFilter,
    suggestions: List<String>,
    recentSearches: List<String>,
    results: SearchResults,
    isSearching: Boolean,
    onQueryChange: (String) -> Unit,
    onFilterChange: (SearchFilter) -> Unit,
    onExecuteSearch: (String) -> Unit,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenChannel: (ChannelItem) -> Unit
) {
    var showTvKeyboard by remember { mutableStateOf(true) }
    var searchFieldFocused by remember { mutableStateOf(false) }

    ProvideTvPivotSpec(pivotFraction = 0.16f) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(key = "search_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(TvColors.Surface)
                            .border(
                                BorderStroke(
                                    width = if (searchFieldFocused) 2.5.dp else 1.dp,
                                    color = if (searchFieldFocused) TvColors.FocusBorder else TvColors.Border
                                ),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = TvColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (query.isEmpty()) {
                                    Text(
                                        text = "Search YouTube videos, channels, music…",
                                        color = TvColors.TextSecondary,
                                        fontSize = 15.sp
                                    )
                                }
                                BasicTextField(
                                    value = query,
                                    onValueChange = onQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        color = TvColors.TextPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    cursorBrush = SolidColor(TvColors.PrimaryRed),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = { onExecuteSearch(query) }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { searchFieldFocused = it.isFocused }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { showTvKeyboard = !showTvKeyboard },
                        colors = ButtonDefaults.colors(
                            containerColor = TvColors.Surface,
                            focusedContainerColor = TvColors.FocusBorder,
                            contentColor = TvColors.TextPrimary,
                            focusedContentColor = TvColors.Background
                        )
                    ) {
                        Icon(Icons.Default.Keyboard, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showTvKeyboard) "Hide Keys" else "TV Keys")
                    }

                    Button(
                        onClick = { onExecuteSearch(query) },
                        colors = ButtonDefaults.colors(
                            containerColor = TvColors.PrimaryRed,
                            focusedContainerColor = TvColors.FocusBorder,
                            contentColor = TvColors.TextPrimary,
                            focusedContentColor = TvColors.Background
                        )
                    ) {
                        Text("Search", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (showTvKeyboard) {
                item(key = "tv_keyboard") {
                    TvKeyboard(
                        onChar = { ch -> onQueryChange(query + ch) },
                        onSpace = { onQueryChange("$query ") },
                        onBackspace = { if (query.isNotEmpty()) onQueryChange(query.dropLast(1)) },
                        onClear = { onQueryChange("") },
                        onSearch = {
                            showTvKeyboard = false
                            onExecuteSearch(query)
                        }
                    )
                }
            }

            item(key = "filters") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SearchFilter.entries.forEach { itemFilter ->
                        FilterChip(
                            selected = filter == itemFilter,
                            onClick = { onFilterChange(itemFilter) }
                        ) {
                            Text(itemFilter.label)
                        }
                    }
                }
            }

            val chipTerms = if (suggestions.isNotEmpty()) suggestions else recentSearches
            if (chipTerms.isNotEmpty()) {
                item(key = "suggestions") {
                    Column {
                        Text(
                            text = if (suggestions.isNotEmpty()) "Suggestions" else "Recent Searches",
                            color = TvColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.focusRestorer()
                        ) {
                            items(chipTerms, key = { it }) { term ->
                                Button(
                                    onClick = {
                                        onQueryChange(term)
                                        showTvKeyboard = false
                                        onExecuteSearch(term)
                                    },
                                    colors = ButtonDefaults.colors(
                                        containerColor = TvColors.Surface,
                                        focusedContainerColor = TvColors.FocusBorder,
                                        contentColor = TvColors.TextPrimary,
                                        focusedContentColor = TvColors.Background
                                    ),
                                    border = ButtonDefaults.border(
                                        border = Border(BorderStroke(1.dp, TvColors.Border))
                                    )
                                ) {
                                    Text(term, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }

            if (isSearching) {
                item(key = "searching") {
                    Text(
                        text = "Searching YouTube…",
                        color = TvColors.TextSecondary,
                        fontSize = 16.sp
                    )
                }
            }

            if (results.channels.isNotEmpty()) {
                item(key = "channel_results") {
                    Column {
                        Text(
                            text = "Channels",
                            color = TvColors.TextPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.focusRestorer()
                        ) {
                            items(results.channels, key = { it.url }) { ch ->
                                ChannelCard(channel = ch, onClick = { onOpenChannel(ch) })
                            }
                        }
                    }
                }
            }

            if (results.videos.isNotEmpty()) {
                val rows = results.videos.chunked(4)
                item(key = "videos_heading") {
                    Text(
                        text = "Videos (${results.videos.size})",
                        color = TvColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(rows.size, key = { "row_$it" }) { idx ->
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
}


package com.auralis.youtube.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.DrawerValue
import androidx.tv.material3.Icon
import androidx.tv.material3.NavigationDrawer
import androidx.tv.material3.NavigationDrawerItem
import androidx.tv.material3.Text
import com.auralis.youtube.tv.data.ChannelDetail
import com.auralis.youtube.tv.data.ChannelItem
import com.auralis.youtube.tv.data.HomeFeedSection
import com.auralis.youtube.tv.data.PlayableVideo
import com.auralis.youtube.tv.data.SearchFilter
import com.auralis.youtube.tv.data.SearchResults
import com.auralis.youtube.tv.data.VideoItem
import com.auralis.youtube.tv.ui.player.PlayerScreen
import com.auralis.youtube.tv.ui.screens.ChannelScreen
import com.auralis.youtube.tv.ui.screens.HomeScreen
import com.auralis.youtube.tv.ui.screens.LibraryScreen
import com.auralis.youtube.tv.ui.screens.SearchScreen
import com.auralis.youtube.tv.ui.screens.SettingsScreen
import com.auralis.youtube.tv.ui.theme.AuralisTvTheme
import com.auralis.youtube.tv.ui.theme.TvColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class TvTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Default.Home),
    SEARCH("Search", Icons.Default.Search),
    LIBRARY("Library", Icons.Default.VideoLibrary),
    SETTINGS("Settings", Icons.Default.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as TvApplication
        setContent {
            AuralisTvTheme {
                AuralisTvApp(app)
            }
        }
    }
}

@Composable
private fun AuralisTvApp(app: TvApplication) {
    val scope = rememberCoroutineScope()
    val settings by app.settingsStore.settings.collectAsState()
    val history by app.libraryStore.history.collectAsState()
    val watchLater by app.libraryStore.watchLater.collectAsState()
    val subscriptions by app.libraryStore.subscriptions.collectAsState()
    val recentSearches by app.libraryStore.recentSearches.collectAsState()

    var selectedTab by remember { mutableStateOf(TvTab.HOME) }

    // Home state
    var homeSections by remember { mutableStateOf<List<HomeFeedSection>>(emptyList()) }
    var homeLoading by remember { mutableStateOf(true) }
    var homeError by remember { mutableStateOf<String?>(null) }

    // Search state
    var searchQuery by remember { mutableStateOf("") }
    var searchFilter by remember { mutableStateOf(SearchFilter.ALL) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var searchResults by remember { mutableStateOf(SearchResults(emptyList(), emptyList())) }
    var isSearching by remember { mutableStateOf(false) }
    var suggestionJob by remember { mutableStateOf<Job?>(null) }

    // Channel detail overlay state
    var activeChannelUrl by remember { mutableStateOf<String?>(null) }
    var channelDetail by remember { mutableStateOf<ChannelDetail?>(null) }
    var channelLoading by remember { mutableStateOf(false) }

    // Fullscreen Video Player state
    var activeVideo by remember { mutableStateOf<VideoItem?>(null) }
    var playableVideo by remember { mutableStateOf<PlayableVideo?>(null) }
    var playerLoading by remember { mutableStateOf(false) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var playerJob by remember { mutableStateOf<Job?>(null) }

    fun loadHome() {
        scope.launch {
            homeLoading = true
            homeError = null
            runCatching {
                app.repository.loadHomeSections(subscriptions)
            }.onSuccess { list ->
                homeSections = list
                homeLoading = false
            }.onFailure { err ->
                homeError = err.message ?: "Network error"
                homeLoading = false
            }
        }
    }

    fun executeSearch(q: String, filter: SearchFilter = searchFilter) {
        val clean = q.trim()
        if (clean.isEmpty()) return
        app.libraryStore.addSearchQuery(clean)
        scope.launch {
            isSearching = true
            runCatching {
                app.repository.search(clean, filter)
            }.onSuccess { res ->
                searchResults = res
                isSearching = false
            }.onFailure {
                isSearching = false
            }
        }
    }

    fun openChannel(channel: ChannelItem) {
        activeChannelUrl = channel.url
        channelDetail = null
        channelLoading = true
        scope.launch {
            runCatching {
                app.repository.loadChannel(channel.url)
            }.onSuccess { detail ->
                channelDetail = detail
                channelLoading = false
            }.onFailure {
                channelLoading = false
            }
        }
    }

    fun openPlayer(video: VideoItem) {
        activeVideo = video
        playableVideo = null
        playerLoading = true
        playerError = null
        app.libraryStore.recordHistory(video, app.libraryStore.getResumePosition(video.url))
        playerJob?.cancel()
        playerJob = scope.launch {
            runCatching {
                app.repository.loadPlayableVideo(
                    videoUrl = video.url,
                    sponsorBlockCategories = settings.activeSponsorBlockCategories()
                )
            }.onSuccess { pv ->
                playableVideo = pv
                playerLoading = false
            }.onFailure { err ->
                playerError = err.message ?: "Stream extraction failed"
                playerLoading = false
            }
        }
    }

    LaunchedEffect(Unit) {
        loadHome()
    }

    val currentVideo = activeVideo
    if (currentVideo != null) {
        PlayerScreen(
            playableVideo = playableVideo,
            initialVideo = currentVideo,
            isLoading = playerLoading,
            errorMessage = playerError,
            settings = settings,
            resumePositionMs = app.libraryStore.getResumePosition(currentVideo.url),
            isSaved = watchLater.any { it.url == currentVideo.url },
            isSubscribed = playableVideo?.channelUrl?.let { chUrl ->
                subscriptions.any { it.url == chUrl }
            } ?: false,
            onRetry = { openPlayer(currentVideo) },
            onSavePosition = { url, pos -> app.libraryStore.updateResumePosition(url, pos) },
            onToggleWatchLater = { app.libraryStore.toggleWatchLater(it) },
            onToggleSubscribe = { app.libraryStore.toggleSubscription(it) },
            onPlayRelated = { rel -> openPlayer(rel) },
            onExit = {
                playerJob?.cancel()
                activeVideo = null
                playableVideo = null
            }
        )
        return
    }

    if (activeChannelUrl != null) {
        BackHandler {
            activeChannelUrl = null
            channelDetail = null
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TvColors.Background)
        ) {
            ChannelScreen(
                channelDetail = channelDetail,
                isLoading = channelLoading,
                isSubscribed = subscriptions.any { it.url == activeChannelUrl },
                onToggleSubscribe = { app.libraryStore.toggleSubscription(it) },
                onPlayVideo = { openPlayer(it) },
                onBack = {
                    activeChannelUrl = null
                    channelDetail = null
                }
            )
        }
        return
    }

    BackHandler(enabled = selectedTab != TvTab.HOME) {
        selectedTab = TvTab.HOME
    }

    NavigationDrawer(
        drawerContent = { drawerValue ->
            Column(
                modifier = Modifier
                    .background(TvColors.Surface)
                    .fillMaxHeight()
                    .padding(horizontal = 12.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (drawerValue == DrawerValue.Open) {
                    Text(
                        text = "YouTube TV",
                        color = TvColors.PrimaryRed,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                }

                TvTab.entries.forEach { tab ->
                    NavigationDrawerItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        leadingContent = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    ) {
                        Text(
                            text = tab.label,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(TvColors.Background)
        ) {
            when (selectedTab) {
                TvTab.HOME -> {
                    HomeScreen(
                        sections = homeSections,
                        continueWatching = history,
                        watchLaterUrls = watchLater.map { it.url }.toSet(),
                        isLoading = homeLoading,
                        errorMessage = homeError,
                        onRetry = { loadHome() },
                        onPlayVideo = { openPlayer(it) },
                        onToggleWatchLater = { app.libraryStore.toggleWatchLater(it) }
                    )
                }

                TvTab.SEARCH -> {
                    SearchScreen(
                        query = searchQuery,
                        filter = searchFilter,
                        suggestions = suggestions,
                        recentSearches = recentSearches,
                        results = searchResults,
                        isSearching = isSearching,
                        onQueryChange = { newQ ->
                            searchQuery = newQ
                            suggestionJob?.cancel()
                            suggestionJob = scope.launch {
                                delay(280L)
                                suggestions = app.repository.getSuggestions(newQ)
                            }
                        },
                        onFilterChange = { newFilter ->
                            searchFilter = newFilter
                            if (searchQuery.isNotBlank()) executeSearch(searchQuery, newFilter)
                        },
                        onExecuteSearch = { q -> executeSearch(q) },
                        onPlayVideo = { openPlayer(it) },
                        onOpenChannel = { openChannel(it) }
                    )
                }

                TvTab.LIBRARY -> {
                    LibraryScreen(
                        subscriptions = subscriptions,
                        watchLater = watchLater,
                        history = history,
                        onPlayVideo = { openPlayer(it) },
                        onOpenChannel = { openChannel(it) },
                        onClearHistory = { app.libraryStore.clearHistory() }
                    )
                }

                TvTab.SETTINGS -> {
                    SettingsScreen(
                        settings = settings,
                        onUpdateSettings = { app.settingsStore.update(it) },
                        onClearHistory = { app.libraryStore.clearHistory() }
                    )
                }
            }
        }
    }
}


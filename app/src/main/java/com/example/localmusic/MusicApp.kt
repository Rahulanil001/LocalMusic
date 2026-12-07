package com.example.localmusic

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class LibraryTab(val label: String, val icon: ImageVector) {
    SONGS("Songs", Icons.Filled.LibraryMusic),
    FAVORITES("Favorites", Icons.Filled.Favorite),
    ALBUMS("Albums", Icons.Filled.Album),
    FOLDERS("Folders", Icons.Filled.Folder)
}

private data class AlbumGroup(
    val albumId: Long,
    val title: String,
    val artist: String,
    val songs: List<Song>
)

@Composable
fun MusicApp(player: Player) {
    val context = LocalContext.current
    val audioPermission = if (Build.VERSION.SDK_INT >= 33)
        Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val audioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted = it }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    var songs by remember { mutableStateOf(emptyList<Song>()) }
    var loading by remember { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var showPlayer by rememberSaveable { mutableStateOf(false) }
    var selectedTab by rememberSaveable { mutableStateOf(LibraryTab.SONGS) }
    var openFolder by rememberSaveable { mutableStateOf<String?>(null) }
    var openAlbumId by rememberSaveable { mutableStateOf<Long?>(null) }

    var showEqualizer by rememberSaveable { mutableStateOf(false) }
    var showSleepTimer by rememberSaveable { mutableStateOf(false) }
    var showQueue by rememberSaveable { mutableStateOf(false) }

    val favorites by AppPreferences.favorites.collectAsState()
    val sortOrder by AppPreferences.sortOrder.collectAsState()
    val eqState by AudioEngine.eqState.collectAsState()
    val sleepState by AudioEngine.sleepTimerState.collectAsState()

    LaunchedEffect(Unit) { if (!granted) audioLauncher.launch(audioPermission) }

    LaunchedEffect(granted) {
        if (granted) {
            loading = true
            songs = withContext(Dispatchers.IO) { loadSongs(context) }
            loading = false
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val ui = rememberPlayerUiState(player)
    val current = remember(songs, ui.currentMediaId) {
        songs.firstOrNull { it.id.toString() == ui.currentMediaId }
    }

    val activeFavoriteCount = remember(songs, favorites) {
        songs.count { it.id in favorites }
    }

    val sortedSongs = remember(songs, sortOrder) {
        when (sortOrder) {
            SortOrder.TITLE -> songs.sortedBy { it.title.lowercase() }
            SortOrder.ARTIST -> songs.sortedWith(compareBy({ it.artist.lowercase() }, { it.title.lowercase() }))
            SortOrder.DURATION -> songs.sortedByDescending { it.durationMs }
            SortOrder.RECENT -> songs.sortedByDescending { it.dateAdded }
        }
    }

    val filtered = remember(sortedSongs, query) {
        if (query.isBlank()) sortedSongs else sortedSongs.filter {
            it.title.contains(query, true) ||
                it.artist.contains(query, true) ||
                it.album.contains(query, true)
        }
    }

    val favoriteSongs = remember(filtered, favorites) {
        filtered.filter { it.id in favorites }
    }

    val folders = remember(filtered) {
        filtered.groupBy { it.folder }.toList().sortedBy { folderName(it.first).lowercase() }
    }

    val albums = remember(filtered) {
        filtered.groupBy { it.albumId }
            .map { (albumId, list) ->
                val first = list.first()
                AlbumGroup(
                    albumId = albumId,
                    title = first.album,
                    artist = first.artist,
                    songs = list.sortedBy { it.title.lowercase() }
                )
            }
            .sortedBy { it.title.lowercase() }
    }

    val openAlbum = remember(albums, openAlbumId) {
        openAlbumId?.let { id -> albums.firstOrNull { it.albumId == id } }
    }

    BackHandler(enabled = showPlayer) { showPlayer = false }
    BackHandler(enabled = !showPlayer && selectedTab == LibraryTab.FOLDERS && openFolder != null) {
        openFolder = null
    }
    BackHandler(enabled = !showPlayer && selectedTab == LibraryTab.ALBUMS && openAlbumId != null) {
        openAlbumId = null
    }

    fun playList(list: List<Song>, index: Int, shuffle: Boolean = false) {
        if (list.isEmpty()) return
        player.shuffleModeEnabled = shuffle
        player.setMediaItems(list.map { it.toMediaItem() }, index.coerceIn(list.indices), 0L)
        player.prepare()
        player.play()
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                LibraryHeader(
                    songCount = songs.size,
                    favoriteCount = activeFavoriteCount,
                    query = query,
                    onQueryChange = { query = it },
                    selectedTab = selectedTab,
                    onSelectTab = { tab ->
                        selectedTab = tab
                        openFolder = null
                        openAlbumId = null
                    },
                    sortOrder = sortOrder,
                    onSelectSort = { AppPreferences.setSortOrder(it) },
                    showSortBar = selectedTab == LibraryTab.SONGS || selectedTab == LibraryTab.FAVORITES,
                    eqEnabled = eqState.enabled,
                    sleepState = sleepState,
                    onOpenEqualizer = { showEqualizer = true },
                    onOpenSleepTimer = { showSleepTimer = true }
                )
            },
            bottomBar = {
                if (current != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        MiniPlayer(
                            song = current,
                            ui = ui,
                            player = player,
                            isFavorite = current.id in favorites,
                            onToggleFavorite = { AppPreferences.toggleFavorite(current.id) },
                            onOpen = { showPlayer = true }
                        )
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when {
                    !granted -> PermissionState(onRequest = { audioLauncher.launch(audioPermission) })
                    loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                    songs.isEmpty() -> EmptyLibraryState(
                        icon = Icons.Filled.MusicNote,
                        title = "No music found",
                        subtitle = "Add audio files to your device storage and reopen the app."
                    )
                    filtered.isEmpty() -> EmptyLibraryState(
                        icon = Icons.Filled.Search,
                        title = "No matches for \"$query\"",
                        subtitle = "Try another song title, artist, or album."
                    )
                    selectedTab == LibraryTab.FAVORITES -> FavoritesView(
                        songs = favoriteSongs,
                        currentSongId = current?.id,
                        isPlaying = ui.isPlaying,
                        favorites = favorites,
                        onPlayAll = { playList(favoriteSongs, 0, shuffle = false) },
                        onShuffleAll = { playList(favoriteSongs, favoriteSongs.indices.random(), shuffle = true) },
                        onSongClick = { song -> playList(favoriteSongs, favoriteSongs.indexOf(song)) },
                        onToggleFavorite = { AppPreferences.toggleFavorite(it) }
                    )
                    selectedTab == LibraryTab.ALBUMS && openAlbum == null -> AlbumsGridView(
                        albums = albums,
                        onAlbumClick = { openAlbumId = it.albumId }
                    )
                    selectedTab == LibraryTab.ALBUMS && openAlbum != null -> CollectionSongsView(
                        title = openAlbum.title,
                        subtitle = "${openAlbum.artist} • ${openAlbum.songs.size} tracks",
                        headerSong = openAlbum.songs.firstOrNull(),
                        songs = openAlbum.songs,
                        currentSongId = current?.id,
                        isPlaying = ui.isPlaying,
                        favorites = favorites,
                        onBack = { openAlbumId = null },
                        onPlayAll = { playList(openAlbum.songs, 0, shuffle = false) },
                        onShuffleAll = { playList(openAlbum.songs, openAlbum.songs.indices.random(), shuffle = true) },
                        onSongClick = { song -> playList(openAlbum.songs, openAlbum.songs.indexOf(song)) },
                        onToggleFavorite = { AppPreferences.toggleFavorite(it) }
                    )
                    selectedTab == LibraryTab.FOLDERS && openFolder == null -> FoldersListView(
                        folders = folders,
                        onFolderClick = { openFolder = it }
                    )
                    selectedTab == LibraryTab.FOLDERS && openFolder != null -> {
                        val folderPath = openFolder ?: ""
                        val folderSongs = filtered.filter { it.folder == folderPath }
                        CollectionSongsView(
                            title = folderName(folderPath),
                            subtitle = if (folderPath.isNotEmpty()) folderPath else "Internal storage",
                            headerSong = folderSongs.firstOrNull(),
                            songs = folderSongs,
                            currentSongId = current?.id,
                            isPlaying = ui.isPlaying,
                            favorites = favorites,
                            onBack = { openFolder = null },
                            onPlayAll = { playList(folderSongs, 0, shuffle = false) },
                            onShuffleAll = { playList(folderSongs, folderSongs.indices.random(), shuffle = true) },
                            onSongClick = { song -> playList(folderSongs, folderSongs.indexOf(song)) },
                            onToggleFavorite = { AppPreferences.toggleFavorite(it) }
                        )
                    }
                    else -> SongsListView(
                        songs = filtered,
                        currentSongId = current?.id,
                        isPlaying = ui.isPlaying,
                        favorites = favorites,
                        onPlayAll = { playList(filtered, 0, shuffle = false) },
                        onShuffleAll = { playList(filtered, filtered.indices.random(), shuffle = true) },
                        onSongClick = { song -> playList(filtered, filtered.indexOf(song)) },
                        onToggleFavorite = { AppPreferences.toggleFavorite(it) }
                    )
                }
            }
        }

        // Full-Screen Immersive Player Overlay
        AnimatedVisibility(
            visible = showPlayer && current != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
        ) {
            current?.let { activeSong ->
                FullPlayer(
                    song = activeSong,
                    ui = ui,
                    player = player,
                    isFavorite = activeSong.id in favorites,
                    eqState = eqState,
                    sleepState = sleepState,
                    onToggleFavorite = { AppPreferences.toggleFavorite(activeSong.id) },
                    onOpenEqualizer = { showEqualizer = true },
                    onOpenSleepTimer = { showSleepTimer = true },
                    onOpenQueue = { showQueue = true },
                    onClose = { showPlayer = false }
                )
            }
        }

        if (showEqualizer) {
            EqualizerSheet(onDismiss = { showEqualizer = false })
        }
        if (showSleepTimer) {
            SleepTimerSheet(onDismiss = { showSleepTimer = false })
        }
        if (showQueue) {
            QueueSheet(
                songs = songs,
                ui = ui,
                player = player,
                favorites = favorites,
                onToggleFavorite = { AppPreferences.toggleFavorite(it) },
                onDismiss = { showQueue = false }
            )
        }
    }
}

@Composable
private fun LibraryHeader(
    songCount: Int,
    favoriteCount: Int,
    query: String,
    onQueryChange: (String) -> Unit,
    selectedTab: LibraryTab,
    onSelectTab: (LibraryTab) -> Unit,
    sortOrder: SortOrder,
    onSelectSort: (SortOrder) -> Unit,
    showSortBar: Boolean,
    eqEnabled: Boolean,
    sleepState: SleepTimerUiState,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(top = 10.dp, bottom = 6.dp)
    ) {
        // Brand Row + Quick Feature Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.linearGradient(listOf(BrandViolet, BrandRose))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp)
            ) {
                Text(
                    text = "Local Music",
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1
                )
                Text(
                    text = if (songCount > 0) "$songCount tracks • $favoriteCount favorites"
                    else "Offline music player",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Sleep Timer Quick Action / Live Badge
            if (sleepState.isActive) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenSleepTimer)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.Bedtime,
                            contentDescription = "Sleep timer",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (sleepState.endOfTrack) "Track" else formatTime(sleepState.remainingMs),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }
            } else {
                IconButton(onClick = onOpenSleepTimer) {
                    Icon(
                        Icons.Filled.Bedtime,
                        contentDescription = "Sleep Timer",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.width(4.dp))

            // Equalizer Quick Action
            Surface(
                shape = CircleShape,
                color = if (eqEnabled) MaterialTheme.colorScheme.primaryContainer
                else Color.Transparent,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenEqualizer)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Filled.GraphicEq,
                        contentDescription = "Equalizer",
                        tint = if (eqEnabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search Field
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            placeholder = {
                Text(
                    "Search songs, artists, albums...",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            leadingIcon = {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Filled.Clear, "Clear search")
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        )

        Spacer(Modifier.height(12.dp))

        // Segmented Pill Navigation Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LibraryTab.entries.forEach { tab ->
                val selected = tab == selectedTab
                val bgColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surfaceContainer,
                    label = "tabBg"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "tabFg"
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = bgColor,
                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onSelectTab(tab) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        val label = if (tab == LibraryTab.FAVORITES && favoriteCount > 0) {
                            "${tab.label} ($favoriteCount)"
                        } else {
                            tab.label
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = contentColor
                        )
                    }
                }
            }
        }

        if (showSortBar) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Sort:",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(end = 2.dp)
                )
                SortOrder.entries.forEach { order ->
                    val active = sortOrder == order
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer
                        else Color.Transparent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectSort(order) }
                    ) {
                        Text(
                            text = order.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayShuffleActionRow(
    countLabel: String,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = onPlayAll,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Play All")
        }
        FilledTonalButton(
            onClick = onShuffleAll,
            shape = RoundedCornerShape(14.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(Icons.Filled.Shuffle, null, Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Shuffle")
        }
        Text(
            text = countLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SongsListView(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    favorites: Set<Long>,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Song) -> Unit,
    onToggleFavorite: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            PlayShuffleActionRow(
                countLabel = "${songs.size} tracks",
                onPlayAll = onPlayAll,
                onShuffleAll = onShuffleAll
            )
        }
        items(songs, key = { it.id }) { song ->
            SongRow(
                song = song,
                isCurrent = song.id == currentSongId,
                isPlaying = isPlaying,
                isFavorite = song.id in favorites,
                onClick = { onSongClick(song) },
                onToggleFavorite = { onToggleFavorite(song.id) }
            )
        }
    }
}

@Composable
private fun FavoritesView(
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    favorites: Set<Long>,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Song) -> Unit,
    onToggleFavorite: (Long) -> Unit
) {
    if (songs.isEmpty()) {
        EmptyLibraryState(
            icon = Icons.Filled.Favorite,
            iconTint = BrandRose,
            title = "No favorites yet",
            subtitle = "Tap the heart icon on any song or in the player to build your favorites collection."
        )
        return
    }

    val totalDurationMs = remember(songs) { songs.sumOf { it.durationMs } }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    BrandRose.copy(alpha = 0.22f),
                                    BrandViolet.copy(alpha = 0.14f)
                                )
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = CircleShape,
                                color = BrandRose.copy(alpha = 0.2f),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Favorite,
                                        contentDescription = null,
                                        tint = BrandRose
                                    )
                                }
                            }
                            Column(Modifier.padding(start = 12.dp)) {
                                Text("Liked Songs", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${songs.size} ${if (songs.size == 1) "song" else "songs"} • ${formatTotalDuration(totalDurationMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onPlayAll,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandRose,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Play")
                            }
                            FilledTonalButton(
                                onClick = onShuffleAll,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Shuffle, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Shuffle")
                            }
                        }
                    }
                }
            }
        }
        items(songs, key = { it.id }) { song ->
            SongRow(
                song = song,
                isCurrent = song.id == currentSongId,
                isPlaying = isPlaying,
                isFavorite = song.id in favorites,
                onClick = { onSongClick(song) },
                onToggleFavorite = { onToggleFavorite(song.id) }
            )
        }
    }
}

@Composable
private fun AlbumsGridView(
    albums: List<AlbumGroup>,
    onAlbumClick: (AlbumGroup) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(2) }) {
            Text(
                "${albums.size} albums",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        items(albums, key = { it.albumId }) { album ->
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onAlbumClick(album) }
            ) {
                Column(Modifier.padding(10.dp)) {
                    Box {
                        AlbumArt(
                            song = album.songs.firstOrNull(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp)),
                            sizePx = 360
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(6.dp)
                        ) {
                            Text(
                                "${album.songs.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = album.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = album.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun FoldersListView(
    folders: List<Pair<String, List<Song>>>,
    onFolderClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(folders, key = { it.first }) { (path, list) ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onFolderClick(path) }
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(46.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Filled.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    ) {
                        Text(
                            text = folderName(path),
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${list.size} ${if (list.size == 1) "song" else "songs"}" +
                                if (path.isNotEmpty()) " • $path" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CollectionSongsView(
    title: String,
    subtitle: String,
    headerSong: Song?,
    songs: List<Song>,
    currentSongId: Long?,
    isPlaying: Boolean,
    favorites: Set<Long>,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onSongClick: (Song) -> Unit,
    onToggleFavorite: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back")
                }
                AlbumArt(
                    song = headerSong,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    sizePx = 160
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            PlayShuffleActionRow(
                countLabel = "${songs.size} tracks",
                onPlayAll = onPlayAll,
                onShuffleAll = onShuffleAll
            )
        }
        items(songs, key = { it.id }) { song ->
            SongRow(
                song = song,
                isCurrent = song.id == currentSongId,
                isPlaying = isPlaying,
                isFavorite = song.id in favorites,
                onClick = { onSongClick(song) },
                onToggleFavorite = { onToggleFavorite(song.id) }
            )
        }
    }
}

@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val bgColor = if (isCurrent) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        Color.Transparent
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(52.dp),
            contentAlignment = Alignment.Center
        ) {
            AlbumArt(
                song = song,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp)),
                sizePx = 160
            )
            if (isCurrent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedNowPlayingBars(isPlaying = isPlaying, color = Color.White)
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, end = 4.dp)
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isCurrent) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${song.artist} • ${formatTime(song.durationMs)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        FavoriteIconButton(
            isFavorite = isFavorite,
            onToggle = onToggleFavorite,
            iconSize = 20.dp
        )
    }
}

@Composable
fun MiniPlayer(
    song: Song,
    ui: PlayerUiState,
    player: Player,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onOpen: () -> Unit
) {
    val palette = rememberArtworkPalette(song)
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.35f)),
        shadowElevation = 10.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onOpen)
            .pointerInput(song.id) {
                detectHorizontalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum < -90f) player.seekToNextMediaItem()
                        else if (dragAccum > 90f) player.seekToPreviousMediaItem()
                        dragAccum = 0f
                    },
                    onHorizontalDrag = { _, dragAmount ->
                        dragAccum += dragAmount
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier.background(
                Brush.horizontalGradient(
                    listOf(
                        palette.dominant.copy(alpha = 0.25f),
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArt(
                    song = song,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    sizePx = 160
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                ) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FavoriteIconButton(
                    isFavorite = isFavorite,
                    onToggle = onToggleFavorite,
                    iconSize = 20.dp
                )

                FilledIconButton(
                    onClick = { if (ui.isPlaying) player.pause() else player.play() },
                    modifier = Modifier.size(38.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (ui.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (ui.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(onClick = { player.seekToNextMediaItem() }) {
                    Icon(Icons.Filled.SkipNext, "Next")
                }
            }

            LinearProgressIndicator(
                progress = {
                    if (ui.duration > 0) (ui.position.toFloat() / ui.duration).coerceIn(0f, 1f) else 0f
                },
                color = palette.accent,
                trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
            )
        }
    }
}

@Composable
fun FullPlayer(
    song: Song,
    ui: PlayerUiState,
    player: Player,
    isFavorite: Boolean,
    eqState: EqualizerUiState,
    sleepState: SleepTimerUiState,
    onToggleFavorite: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onOpenQueue: () -> Unit,
    onClose: () -> Unit
) {
    val palette = rememberArtworkPalette(song)
    val accentGlow = lerp(palette.accent, Color.White, 0.18f)
    val backdropBase = Color(0xFF0A0C12)
    val artScale by animateFloatAsState(
        targetValue = if (ui.isPlaying) 1f else 0.92f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "artScale"
    )

    var dragging by remember { mutableStateOf(false) }
    var dragValue by remember { mutableFloatStateOf(0f) }
    val sliderValue = if (dragging) dragValue else ui.position.toFloat()
    var swipeAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        lerp(backdropBase, palette.dominant, 0.62f),
                        lerp(backdropBase, palette.accent, 0.25f),
                        backdropBase
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Close player",
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "NOW PLAYING",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f)
                    )
                    Text(
                        text = song.album,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onOpenQueue) {
                    Icon(
                        Icons.AutoMirrored.Filled.QueueMusic,
                        contentDescription = "Playing queue",
                        tint = Color.White
                    )
                }
            }

            // Hero Artwork with Swipe-to-Skip
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(song.id) {
                        detectHorizontalDragGestures(
                            onDragStart = { swipeAccum = 0f },
                            onDragEnd = {
                                if (swipeAccum < -110f) player.seekToNextMediaItem()
                                else if (swipeAccum > 110f) player.seekToPreviousMediaItem()
                                swipeAccum = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                swipeAccum += dragAmount
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                AlbumArt(
                    song = song,
                    sizePx = 900,
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .aspectRatio(1f)
                        .scale(artScale)
                        .shadow(
                            elevation = 28.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = palette.accent,
                            spotColor = palette.accent
                        )
                        .clip(RoundedCornerShape(28.dp))
                )
            }

            Spacer(Modifier.height(14.dp))

            // Track Info + Favorite Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 1,
                        modifier = Modifier.basicMarquee()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = song.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FavoriteIconButton(
                    isFavorite = isFavorite,
                    onToggle = onToggleFavorite,
                    iconSize = 28.dp,
                    inactiveTint = Color.White.copy(alpha = 0.75f)
                )
            }

            Spacer(Modifier.height(14.dp))

            // Seek Bar & Timestamps
            val maxDuration = ui.duration.toFloat().coerceAtLeast(1f)
            Slider(
                value = sliderValue.coerceIn(0f, maxDuration),
                onValueChange = {
                    dragging = true
                    dragValue = it
                },
                onValueChangeFinished = {
                    player.seekTo(dragValue.toLong())
                    ui.position = dragValue.toLong()
                    dragging = false
                },
                valueRange = 0f..maxDuration,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = accentGlow,
                    inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatTime(sliderValue.toLong()),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
                Text(
                    text = formatTime(ui.duration),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            Spacer(Modifier.height(12.dp))

            // Main Transport Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ControlIconWithIndicator(
                    active = ui.shuffle,
                    accent = accentGlow,
                    onClick = { player.shuffleModeEnabled = !ui.shuffle }
                ) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (ui.shuffle) accentGlow else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(24.dp)
                    )
                }

                IconButton(
                    onClick = { player.seekToPreviousMediaItem() },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        Icons.Filled.SkipPrevious,
                        contentDescription = "Previous",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                FilledIconButton(
                    onClick = { if (ui.isPlaying) player.pause() else player.play() },
                    modifier = Modifier
                        .size(76.dp)
                        .shadow(18.dp, CircleShape, spotColor = accentGlow),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0A0C12)
                    )
                ) {
                    Icon(
                        imageVector = if (ui.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (ui.isPlaying) "Pause" else "Play",
                        modifier = Modifier.size(40.dp)
                    )
                }

                IconButton(
                    onClick = { player.seekToNextMediaItem() },
                    modifier = Modifier.size(52.dp)
                ) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = "Next",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                val repeatActive = ui.repeatMode != Player.REPEAT_MODE_OFF
                ControlIconWithIndicator(
                    active = repeatActive,
                    accent = accentGlow,
                    onClick = {
                        player.repeatMode = when (ui.repeatMode) {
                            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                            else -> Player.REPEAT_MODE_OFF
                        }
                    }
                ) {
                    Icon(
                        imageVector = if (ui.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne
                        else Icons.Filled.Repeat,
                        contentDescription = "Repeat",
                        tint = if (repeatActive) accentGlow else Color.White.copy(alpha = 0.72f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Bottom Quick Utility Pills (Equalizer, Sleep Timer, Queue)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val eqLabel = if (eqState.enabled) {
                    val preset = eqState.presetNames.getOrNull(eqState.selectedPreset) ?: "Custom"
                    "EQ • $preset"
                } else {
                    "Equalizer"
                }
                PlayerUtilityPill(
                    icon = Icons.Filled.GraphicEq,
                    label = eqLabel,
                    active = eqState.enabled,
                    accent = accentGlow,
                    onClick = onOpenEqualizer,
                    modifier = Modifier.weight(1f)
                )

                val sleepLabel = when {
                    sleepState.isActive && sleepState.endOfTrack -> "End of track"
                    sleepState.isActive -> formatTime(sleepState.remainingMs)
                    else -> "Sleep Timer"
                }
                PlayerUtilityPill(
                    icon = Icons.Filled.Bedtime,
                    label = sleepLabel,
                    active = sleepState.isActive,
                    accent = BrandCyan,
                    onClick = onOpenSleepTimer,
                    modifier = Modifier.weight(1f)
                )

                PlayerUtilityPill(
                    icon = Icons.AutoMirrored.Filled.QueueMusic,
                    label = "Queue",
                    active = false,
                    accent = accentGlow,
                    onClick = onOpenQueue,
                    modifier = Modifier.weight(0.78f)
                )
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun ControlIconWithIndicator(
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onClick) {
            icon()
        }
        Box(
            modifier = Modifier
                .size(5.dp)
                .clip(CircleShape)
                .background(if (active) accent else Color.Transparent)
        )
    }
}

@Composable
private fun PlayerUtilityPill(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) accent.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.1f),
        border = BorderStroke(
            1.dp,
            if (active) accent.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f)
        ),
        modifier = modifier
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) accent else Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) Color.White else Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PermissionState(onRequest: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.LibraryMusic,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("Access Your Music", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Grant audio permission so Local Music can scan and play songs stored on your device.",
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(20.dp))
        Button(onClick = onRequest, shape = RoundedCornerShape(14.dp)) {
            Text("Grant Permission")
        }
    }
}

@Composable
private fun EmptyLibraryState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = CircleShape,
            color = iconTint.copy(alpha = 0.14f),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

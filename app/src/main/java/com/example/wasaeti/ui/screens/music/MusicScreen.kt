package com.example.wasaeti.ui.screens.music

import android.Manifest
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.wasaeti.R
import com.example.wasaeti.data.media.MediaPermissions
import com.example.wasaeti.domain.models.MediaPermissionStatus
import com.example.wasaeti.domain.models.Song
import com.example.wasaeti.ui.components.MediaPermissionCard
import com.example.wasaeti.ui.components.SectionEmptyScreen
import com.example.wasaeti.ui.components.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Music: every song on the phone, with a search box, a sort, cover art and a player bar.
 * The whole list is handed to the media session as one queue, so a song that ends moves on
 * by itself, shuffle and repeat are the player's own, and playback keeps going with the app
 * in the background with the standard notification and lock-screen controls.
 */
/** The colours taken from his own design: the light lavender page, the purple, and the
 *  lavender tint of the row that is playing. */
private val MusicBackground = Color(0xFFF3EFFD)
private val MusicPurple = Color(0xFF653BDB)
private val MusicNowTint = Color(0xFFE5D3FF)
private val MusicInk = Color(0xFF1B1533)
private val MusicMuted = Color(0xFF8A86A0)

@Composable
fun MusicScreen(
    onOpenPlayer: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: MusicViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    // The shared connection: the music session outlives this screen, so the screen only
    // attaches its listener and detaches it on the way out. Declared first because the
    // sleep timer and the transport controls above the listener all use it.
    val controller = com.example.wasaeti.playback.rememberMediaController()
    val songs by viewModel.songs.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    var permission by remember { mutableStateOf(MediaPermissions.audioStatus(context)) }
    var playingId by remember { mutableStateOf<Long?>(null) }
    var isPlaying by remember { mutableStateOf(false) }
    var playingTitle by remember { mutableStateOf("") }
    var playingArtist by remember { mutableStateOf("") }
    var playingAlbumId by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var shuffle by remember { mutableStateOf(false) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var sleepMinutes by remember { mutableIntStateOf(0) }
    var brokenFile by remember { mutableStateOf(false) }
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val activePlaylist by viewModel.activePlaylist.collectAsStateWithLifecycle()
    var showNewPlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var actionSong by remember { mutableStateOf<Song?>(null) }
    var sleepLeft by remember { mutableIntStateOf(0) }

    fun syncFromPlayer(player: Player) {
        val id = player.currentMediaItem?.mediaId?.toLongOrNull()
        playingId = id
        val song = viewModel.songs.value.firstOrNull { it.id == id }
        if (song != null) {
            playingTitle = song.title
            playingArtist = if (song.artist.isBlank() || song.artist == "<unknown>") {
                song.album
            } else {
                song.artist
            }
            playingAlbumId = song.albumId
            durationMs = song.durationMs
        }
        // The real length comes from the player once it knows the file, so the bar never
        // shows a made-up total.
        val known = player.duration
        if (known > 0) durationMs = known
        if (positionMs > durationMs) positionMs = durationMs
        shuffle = player.shuffleModeEnabled
        repeatMode = player.repeatMode
    }

    fun playFrom(list: List<Song>, index: Int) {
        val player = controller ?: return
        if (list.isEmpty() || index !in list.indices) return
        player.setMediaItems(list.map { it.toMediaItem() }, index, 0L)
        player.prepare()
        player.play()
        // Tapping a song opens the full player on it.
        onOpenPlayer()
        playingId = list[index].id
        positionMs = 0L
        syncFromPlayer(player)
    }

    // Coming back to the section shows the song he was on, stopped where it stopped.
    LaunchedEffect(controller, songs) {
        val player = controller ?: return@LaunchedEffect
        if (player.currentMediaItem != null) return@LaunchedEffect
        val lastId = viewModel.prefs.lastSongId
        if (lastId == 0L) return@LaunchedEffect
        val index = songs.indexOfFirst { it.id == lastId }
        if (index < 0) return@LaunchedEffect
        val position = viewModel.prefs.lastPositionMs
        player.setMediaItems(songs.map { it.toMediaItem() }, index, position)
        player.prepare()
        player.pause()
        player.shuffleModeEnabled = viewModel.prefs.shuffle
        player.repeatMode = viewModel.prefs.repeatMode
        syncFromPlayer(player)
        positionMs = position
    }

    LaunchedEffect(controller) {
        var lastPositionWrite = 0L
        while (true) {
            controller?.let { player ->
                if (player.isPlaying) {
                    if (player.duration > 0) durationMs = player.duration
                    // The position is no longer copied into state on every tick: nothing on
                    // this screen read it (the bar it fed is not composed), so the write only
                    // invalidated work. The resume point is still saved below.
                    // Written every few seconds, not every tick: this is a disk write.
                    val now = android.os.SystemClock.elapsedRealtime()
                    if (now - lastPositionWrite > 5_000L) {
                        lastPositionWrite = now
                        viewModel.prefs.lastPositionMs = player.currentPosition
                    }
                }
            }
            delay(500)
        }
    }

    // Sleep timer: it counts down in the screen, then pauses the player.
    LaunchedEffect(sleepMinutes) {
        if (sleepMinutes <= 0) {
            sleepLeft = 0
            return@LaunchedEffect
        }
        sleepLeft = sleepMinutes
        while (sleepLeft > 0) {
            delay(60_000)
            sleepLeft -= 1
        }
        controller?.pause()
        sleepMinutes = 0
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permission = MediaPermissions.audioStatus(context)
        if (permission == MediaPermissionStatus.FULL) viewModel.reload()
    }

    val listener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            controller?.let {
                syncFromPlayer(it)
                viewModel.prefs.lastSongId = it.currentMediaItem?.mediaId?.toLongOrNull() ?: 0L
                viewModel.prefs.lastPositionMs = it.currentPosition
            }
        }

        override fun onPlayerError(error: androidx.media3.common.PlaybackException) {
            // One unreadable file must not stop the music: move on and say so.
            brokenFile = true
            val player = controller
            if (player != null && player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.play()
            } else {
                player?.pause()
            }
        }

        override fun onShuffleModeEnabledChanged(enabled: Boolean) {
            shuffle = enabled
        }

        override fun onRepeatModeChanged(mode: Int) {
            repeatMode = mode
        }
    }

    DisposableEffect(controller) {
        val player = controller ?: return@DisposableEffect onDispose { }
        player.addListener(listener)
        syncFromPlayer(player)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(permission) {
        if (permission == MediaPermissionStatus.FULL && songs.isEmpty()) viewModel.reload()
    }

    if (permission != MediaPermissionStatus.FULL) {
        MediaPermissionCard(
            status = permission,
            onOpenSettings = {
                val intent = android.content.Intent(
                    android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package", context.packageName, null),
                )
                context.startActivity(intent)
            },
            onRequest = {
                permissionLauncher.launch(
                    if (Build.VERSION.SDK_INT >= 33) {
                        arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
                    } else {
                        arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                    },
                )
            },
            modifier = modifier,
        )
        return
    }

    if (loading && songs.isEmpty()) {
        // Centred with a label, so a slow read reads as work in progress and not as a
        // stray circle drawn on the corner of the screen.
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            CircularProgressIndicator()
            Text(
                text = stringResource(R.string.music_loading),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
        return
    }

    if (songs.isEmpty()) {
        SectionEmptyScreen(
            icon = Icons.Filled.MusicNote,
            emptyTitle = stringResource(R.string.empty_music_title),
            emptyMessage = stringResource(R.string.empty_music_message),
            modifier = modifier,
        )
        return
    }

    val visible by viewModel.visibleSongs.collectAsStateWithLifecycle()
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MusicBackground),
    ) {
        // Top row: the title with its note on the right, the gear on the left.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 10.dp, end = 18.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.nav_music),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MusicInk,
            )
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = MusicPurple,
                modifier = Modifier
                    .padding(start = 8.dp)
                    .size(24.dp),
            )
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
            IconButton(onClick = { haptics.tick(); onOpenSettings() }) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = MusicPurple,
                )
            }
        }

        // The search field.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color.White)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = viewModel::setQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MusicInk),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(MusicPurple),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.music_search) + "...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MusicMuted,
                        )
                    }
                    inner()
                },
            )
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MusicPurple,
                modifier = Modifier.size(20.dp),
            )
        }

        // The three sort pills, the active one solid purple.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MusicSort.entries.forEach { option ->
                MusicPill(
                    text = stringResource(
                        when (option) {
                            MusicSort.NAME -> R.string.music_sort_name
                            MusicSort.DATE -> R.string.music_sort_date
                            MusicSort.DURATION -> R.string.music_sort_duration
                        },
                    ),
                    icon = when (option) {
                        MusicSort.NAME -> Icons.Filled.MusicNote
                        MusicSort.DATE -> Icons.Filled.Schedule
                        MusicSort.DURATION -> Icons.Filled.BarChart
                    },
                    active = sort == option,
                    onClick = {
                        haptics.tick()
                        viewModel.setSort(option)
                    },
                )
            }
        }

        // The two action pills.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MusicPill(
                text = stringResource(R.string.music_playlist_all),
                icon = Icons.Filled.GridView,
                active = activePlaylist == null,
                onClick = {
                    haptics.tick()
                    viewModel.selectPlaylist(null)
                },
            )
            MusicPill(
                text = stringResource(R.string.music_playlist_new),
                icon = Icons.Filled.Add,
                active = false,
                onClick = {
                    haptics.tick()
                    newPlaylistName = ""
                    showNewPlaylist = true
                },
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
        ) {
            itemsIndexed(items = visible, key = { _, song -> song.id }) { index, song ->
                MusicSongRow(
                    song = song,
                    playing = song.id == playingId,
                    isPlaying = isPlaying,
                    onClick = { playFrom(visible, index) },
                    onTogglePlay = {
                        controller?.let { if (it.isPlaying) it.pause() else it.play() }
                    },
                    onMenu = { actionSong = song },
                )
            }
            if (visible.isEmpty() && activePlaylist != null) {
                item {
                    Text(
                        text = stringResource(R.string.music_playlist_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MusicMuted,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        }

        if (brokenFile) {
            Text(
                text = stringResource(R.string.music_broken_file),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp),
            )
        }

        // The mini player, above the bar, while a song is loaded.
        if (playingId != null) {
            MusicMiniPlayer(
                title = playingTitle,
                artist = playingArtist,
                albumId = playingAlbumId,
                isPlaying = isPlaying,
                onToggle = { controller?.let { if (it.isPlaying) it.pause() else it.play() } },
                onOpen = onOpenPlayer,
            )
        }
    }

    if (showNewPlaylist) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { showNewPlaylist = false },
            title = { Text(text = stringResource(R.string.music_playlist_new)) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    singleLine = true,
                    label = { Text(text = stringResource(R.string.music_playlist_name)) },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newPlaylistName.isNotBlank(),
                    onClick = {
                        viewModel.createPlaylist(newPlaylistName.trim())
                        showNewPlaylist = false
                    },
                ) { Text(text = stringResource(R.string.music_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showNewPlaylist = false }) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
        )
    }

    actionSong?.let { song ->
        val favourite = viewModel.prefs.favourites().contains(song.id)
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { actionSong = null },
            title = { Text(text = stringResource(R.string.music_song_options)) },
            text = {
                Column {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MusicInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(if (favourite) R.string.music_remove_favourite else R.string.music_add_favourite),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MusicPurple,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.tick()
                                viewModel.prefs.toggleFavourite(song.id)
                                actionSong = null
                            }
                            .padding(vertical = 12.dp),
                    )
                    if (playlists.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.music_add_to_playlist),
                            style = MaterialTheme.typography.labelLarge,
                            color = MusicMuted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                        playlists.forEach { playlist ->
                            Text(
                                text = playlist.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MusicInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        haptics.tick()
                                        viewModel.addToPlaylist(playlist.id, song.id)
                                        actionSong = null
                                    }
                                    .padding(vertical = 10.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val index = visible.indexOfFirst { it.id == song.id }
                    if (index >= 0) playFrom(visible, index)
                    actionSong = null
                }) { Text(text = stringResource(R.string.music_play)) }
            },
            dismissButton = {
                TextButton(onClick = { actionSong = null }) {
                    Text(text = stringResource(R.string.delete_cancel))
                }
            },
        )
    }
}

/** A pill button: solid purple when it is the active one, white otherwise. */
@Composable
private fun MusicPill(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) MusicPurple else Color.White)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) Color.White else MusicInk,
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.White else MusicPurple,
            modifier = Modifier
                .padding(start = 6.dp)
                .size(16.dp),
        )
    }
}

/** The mini player above the bar: cover, title, artist, pause, and the way into the player. */
@Composable
private fun MusicMiniPlayer(
    title: String,
    artist: String,
    albumId: Long,
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White)
            .clickable {
                haptics.tick()
                onOpen()
            }
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(12.dp)),
        ) {
            AlbumArt(albumId = albumId, size = 46.dp)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MusicInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = artist,
                style = MaterialTheme.typography.bodySmall,
                color = MusicMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(MusicPurple)
                .clickable {
                    haptics.tick()
                    onToggle()
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowUp,
            contentDescription = null,
            tint = MusicMuted,
            modifier = Modifier
                .padding(start = 6.dp)
                .size(20.dp),
        )
    }
}

/** One song row: cover on the right, name and artist, length, and the options button. */
@Composable
private fun MusicSongRow(
    song: Song,
    playing: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onTogglePlay: () -> Unit,
    onMenu: () -> Unit,
) {
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (playing) MusicNowTint else Color.White)
            .clickable {
                haptics.tick()
                onClick()
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(14.dp)),
        ) {
            AlbumArt(albumId = song.albumId, size = 52.dp)
        }
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = MusicInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (song.artist.isBlank() || song.artist == "<unknown>") song.album else song.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MusicMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (playing) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(MusicPurple)
                    .clickable {
                        haptics.tick()
                        onTogglePlay()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        } else {
            Text(
                text = com.example.wasaeti.ui.components.formatDuration(song.durationMs),
                style = MaterialTheme.typography.bodySmall,
                color = MusicMuted,
            )
        }
        IconButton(onClick = onMenu, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = Icons.Filled.MoreVert,
                contentDescription = stringResource(R.string.music_song_options),
                tint = MusicPurple,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** The player that sits at the top of the music section, the way the design shows it. */
@Composable
private fun MusicNowPlaying(
    title: String,
    artist: String,
    albumId: Long,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    shuffle: Boolean,
    repeatMode: Int,
    onSeek: (Long) -> Unit,
    onToggle: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit,
    onOpen: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(200.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(onClick = onOpen),
        ) {
            AlbumArt(albumId = albumId, size = 200.dp)
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 12.dp, start = 24.dp, end = 24.dp),
        )
        Text(
            text = artist,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp, start = 24.dp, end = 24.dp),
        )
        Slider(
            value = if (durationMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f,
            onValueChange = { fraction -> onSeek((fraction * durationMs).toLong()) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 2.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatDuration(positionMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatDuration((durationMs - positionMs).coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onShuffle) {
                Icon(
                    Icons.Filled.Shuffle,
                    contentDescription = stringResource(R.string.music_shuffle),
                    tint = if (shuffle) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(onClick = onPrevious) {
                Icon(
                    Icons.Filled.SkipPrevious,
                    contentDescription = stringResource(R.string.music_previous),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(30.dp),
                )
            }
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = stringResource(
                        if (isPlaying) R.string.player_pause else R.string.cd_play,
                    ),
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(34.dp),
                )
            }
            IconButton(onClick = onNext) {
                Icon(
                    Icons.Filled.SkipNext,
                    contentDescription = stringResource(R.string.music_next),
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(30.dp),
                )
            }
            IconButton(onClick = onRepeat) {
                Icon(
                    imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) {
                        Icons.Filled.RepeatOne
                    } else {
                        Icons.Filled.Repeat
                    },
                    contentDescription = stringResource(R.string.music_repeat),
                    tint = if (repeatMode == Player.REPEAT_MODE_OFF) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                )
            }
        }
    }
}

private fun Song.toMediaItem(): MediaItem = MediaItem.Builder()
    .setUri(uri)
    .setMediaId(id.toString())
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(albumArtUri(albumId))
            .build(),
    )
    .build()

/** Where the phone keeps the cover for an album. */
private fun albumArtUri(albumId: Long): Uri? =
    if (albumId <= 0L) null else ContentUris.withAppendedId(ALBUM_ART_URI, albumId)

private val ALBUM_ART_URI: Uri = Uri.parse("content://media/external/audio/albumart")

@Composable
private fun AlbumArt(albumId: Long, size: Dp) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(initialValue = null, albumId) {
        value = if (albumId <= 0L) {
            null
        } else {
            withContext(Dispatchers.IO) { loadAlbumArt(context, albumId, size) }?.asImageBitmap()
        }
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surface),
        contentAlignment = Alignment.Center,
    ) {
        val shown = bitmap
        if (shown != null) {
            Image(
                bitmap = shown,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(size * 0.5f),
            )
        }
    }
}

private fun loadAlbumArt(context: Context, albumId: Long, size: Dp): Bitmap? {
    val uri = albumArtUri(albumId) ?: return null
    val target = with(context.resources.displayMetrics) { (size.value * density).toInt() }
        .coerceAtLeast(1)
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= target && sample < 16) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        }
    }.getOrNull()
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SongRow(
    song: Song,
    playing: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AlbumArt(albumId = song.albumId, size = 40.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (playing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (song.artist.isBlank() || song.artist == "<unknown>") {
                    song.album
                } else {
                    "${song.artist} · ${song.album}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = formatDuration(song.durationMs),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

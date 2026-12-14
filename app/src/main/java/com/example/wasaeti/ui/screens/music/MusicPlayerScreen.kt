package com.example.wasaeti.ui.screens.music

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.wasaeti.R
import com.example.wasaeti.ui.components.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The player follows the app's purple, not the withdrawn black-and-gold design: the same
 * background, card and accent colours every other section uses. The names are kept so the
 * screen below reads unchanged.
 */
private val Gold = Color(0xFFC4B5FD)
private val GoldDeep = Color(0xFF7C3AED)
private val PlayerBlack = Color(0xFF120A1F)
private val RowBlack = Color(0xFF1E1330)
private val LightPurple = Color(0xFFC4B5FD)

/**
 * The full music player, opened by tapping a song. It drives the same media session as the
 * music list, so the song that was tapped is already playing and nothing restarts here.
 */
@Composable
fun MusicPlayerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isPlaying by remember { mutableStateOf(false) }
    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var title by remember { mutableStateOf("") }
    var artist by remember { mutableStateOf("") }
    var albumId by remember { mutableLongStateOf(0L) }
    var repeatMode by remember { mutableIntStateOf(Player.REPEAT_MODE_OFF) }
    var shuffle by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(1f) }
    var queue by remember { mutableStateOf<List<QueueRow>>(emptyList()) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val prefs = remember { com.example.wasaeti.data.music.MusicPrefs(context) }
    val playlistStore = remember { com.example.wasaeti.data.music.PlaylistStore(context) }
    val playlists by playlistStore.playlists.collectAsStateWithLifecycle(initialValue = emptyList())
    var showPlaylists by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var favourite by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    fun readQueue(player: Player) {
        queue = (0 until player.mediaItemCount).map { index ->
            val item = player.getMediaItemAt(index)
            QueueRow(
                index = index,
                title = item.mediaMetadata.title?.toString().orEmpty(),
                artist = item.mediaMetadata.artist?.toString().orEmpty(),
                albumId = albumIdOf(item.mediaMetadata.artworkUri?.toString()),
            )
        }
        currentIndex = player.currentMediaItemIndex
    }

    fun sync(player: Player) {
        val item = player.currentMediaItem
        title = item?.mediaMetadata?.title?.toString().orEmpty()
        artist = item?.mediaMetadata?.artist?.toString().orEmpty()
        albumId = albumIdOf(item?.mediaMetadata?.artworkUri?.toString())
        isPlaying = player.isPlaying
        repeatMode = player.repeatMode
        shuffle = player.shuffleModeEnabled
        volume = player.volume
        val currentId = item?.mediaId?.toLongOrNull()
        favourite = currentId != null && prefs.favourites().contains(currentId)
        readQueue(player)
    }

    // The shared connection to the playback session, so opening the player never has to
    // connect a controller of its own.
    val controller = com.example.wasaeti.playback.rememberMediaController()
    val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(playing: Boolean) {
            isPlaying = playing
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            controller?.let { sync(it) }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            controller?.let { sync(it) }
        }

        override fun onRepeatModeChanged(mode: Int) {
            repeatMode = mode
        }

        override fun onShuffleModeEnabledChanged(enabled: Boolean) {
            shuffle = enabled
        }
    }

    DisposableEffect(controller) {
        val player = controller ?: return@DisposableEffect onDispose { }
        player.addListener(playerListener)
        sync(player)
        onDispose { player.removeListener(playerListener) }
    }

    LaunchedEffect(controller) {
        while (true) {
            controller?.let { player ->
                if (player.duration > 0) durationMs = player.duration
                positionMs = player.currentPosition
            }
            delay(400)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PlayerBlack, Color(0xFF1E1330)))),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back), tint = Gold)
                }
                Text(
                    text = stringResource(R.string.music_player_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = Gold,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                Icon(Icons.Filled.Headphones, contentDescription = null, tint = Gold)
                // The three dots used to do nothing. It now opens the same two actions the
                // song list offers: add to a playlist, and the favourite toggle.
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.player_menu), tint = Gold)
                    }
                    androidx.compose.material3.DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(stringResource(R.string.music_add_to_playlist)) },
                            onClick = {
                                menuOpen = false
                                showPlaylists = true
                            },
                        )
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(stringResource(if (favourite) R.string.music_remove_favourite else R.string.music_add_favourite)) },
                            onClick = {
                                menuOpen = false
                                val id = controller?.currentMediaItem?.mediaId?.toLongOrNull()
                                if (id != null) favourite = prefs.toggleFavourite(id).contains(id)
                            },
                        )
                    }
                }
            }

            // The disc, with the waveform either side.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Waveform(playing = isPlaying, modifier = Modifier.size(width = 60.dp, height = 90.dp))
                Disc(albumId = albumId, playing = isPlaying, modifier = Modifier.size(220.dp))
                Waveform(playing = isPlaying, modifier = Modifier.size(width = 60.dp, height = 90.dp))
            }

            Text(
                text = title.ifBlank { stringResource(R.string.music_no_song) },
                style = MaterialTheme.typography.headlineSmall,
                color = Gold,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, start = 24.dp, end = 24.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Filled.Person,
                    contentDescription = null,
                    tint = Gold.copy(alpha = 0.75f),
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = artist.ifBlank { stringResource(R.string.music_unknown_artist) },
                    style = MaterialTheme.typography.bodyMedium,
                    color = Gold.copy(alpha = 0.75f),
                    modifier = Modifier.padding(start = 4.dp),
                )
            }

            // Progress: elapsed on the right, total on the left, gold bar between them.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formatDuration(if (durationMs > 0) (durationMs - positionMs).coerceAtLeast(0) else 0L),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f),
                )
                GoldScrubber(
                    positionMs = positionMs,
                    durationMs = durationMs,
                    onSeek = { target -> controller?.seekTo(target) },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                )
                Text(
                    text = formatDuration(positionMs),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }

            // Transport
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 18.dp, end = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = {
                    controller?.let { it.repeatMode = nextRepeat(it.repeatMode) }
                }) {
                    Icon(
                        imageVector = if (repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = stringResource(R.string.music_repeat),
                        tint = if (repeatMode == Player.REPEAT_MODE_OFF) Gold.copy(alpha = 0.5f) else Gold,
                    )
                }
                IconButton(onClick = {
                    controller?.let { if (it.currentPosition > 3_000L) it.seekTo(0L) else if (it.hasPreviousMediaItem()) it.seekToPreviousMediaItem() }
                }) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = stringResource(R.string.music_previous), tint = Gold, modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier
                        .size(74.dp)
                        .clip(CircleShape)
                        .background(Brush.radialGradient(listOf(Gold, GoldDeep)))
                        .clickable {
                            haptics.tick()
                            controller?.let { if (it.isPlaying) it.pause() else it.play() }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(if (isPlaying) R.string.player_pause else R.string.cd_play),
                        tint = Color.Black,
                        modifier = Modifier.size(40.dp),
                    )
                }
                IconButton(onClick = { controller?.let { if (it.hasNextMediaItem()) it.seekToNextMediaItem() } }) {
                    Icon(Icons.Filled.SkipNext, contentDescription = stringResource(R.string.music_next), tint = Gold, modifier = Modifier.size(34.dp))
                }
                IconButton(onClick = { controller?.let { it.shuffleModeEnabled = !it.shuffleModeEnabled } }) {
                    Icon(
                        Icons.Filled.Shuffle,
                        contentDescription = stringResource(R.string.music_shuffle),
                        tint = if (shuffle) Gold else Gold.copy(alpha = 0.5f),
                    )
                }
            }

            // The ten-second jumps: they move the real audio, not a decoration.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, start = 44.dp, end = 44.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TenSecondPill(
                    label = "10s",
                    minus = true,
                    onClick = {
                        haptics.tick()
                        controller?.let {
                            it.seekTo((it.currentPosition - 10_000L).coerceAtLeast(0L))
                        }
                    },
                )
                TenSecondPill(
                    label = "10s",
                    minus = false,
                    onClick = {
                        haptics.tick()
                        controller?.let {
                            val end = if (it.duration > 0) it.duration else it.currentPosition + 10_000L
                            it.seekTo((it.currentPosition + 10_000L).coerceAtMost(end))
                        }
                    },
                )
            }

            // Volume
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.VolumeDown, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                GoldScrubber(
                    positionMs = (volume * 1000).toLong(),
                    durationMs = 1000L,
                    onSeek = { target ->
                        volume = target / 1000f
                        controller?.volume = volume
                    },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                )
                Icon(Icons.Filled.VolumeUp, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
            }

            // Queue
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.PlaylistPlay, contentDescription = null, tint = Gold, modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(R.string.player_queue),
                    style = MaterialTheme.typography.titleSmall,
                    color = Gold,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 8.dp),
                    textAlign = TextAlign.End,
                )
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                itemsIndexed(items = queue, key = { index, row -> "${row.index}-$index" }) { index, row ->
                    val current = index == currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 3.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (current) Gold.copy(alpha = 0.12f) else RowBlack)
                            .clickable { controller?.seekTo(index, 0L) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AlbumCover(albumId = row.albumId, size = 38.dp)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp),
                        ) {
                            Text(
                                text = row.title,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (current) Gold else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = row.artist,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (current) {
                            Waveform(playing = isPlaying, modifier = Modifier.size(width = 26.dp, height = 22.dp))
                        } else {
                            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White.copy(alpha = 0.25f), modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (showPlaylists) {
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { showPlaylists = false },
                    title = { Text(text = stringResource(R.string.music_add_to_playlist)) },
                    text = {
                        Column {
                            if (playlists.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.music_playlist_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                            playlists.forEach { playlist ->
                                Text(
                                    text = playlist.name,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            val id = controller?.currentMediaItem?.mediaId?.toLongOrNull()
                                            if (id != null) {
                                                scope.launch { playlistStore.addSong(playlist.id, id) }
                                            }
                                            showPlaylists = false
                                        }
                                        .padding(vertical = 10.dp),
                                )
                            }
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(onClick = { showPlaylists = false }) {
                            Text(text = stringResource(R.string.close))
                        }
                    },
                )
            }

            // Bottom bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0E0E10))
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BottomAction(
                    icon = Icons.Filled.PlaylistAdd,
                    label = stringResource(R.string.music_add_to_playlist),
                ) { showPlaylists = true }
                BottomAction(
                    icon = if (favourite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    label = stringResource(R.string.cd_favourite),
                ) {
                    val id = controller?.currentMediaItem?.mediaId?.toLongOrNull()
                    if (id != null) favourite = prefs.toggleFavourite(id).contains(id)
                }
            }
        }
    }
}

private data class QueueRow(
    val index: Int,
    val title: String,
    val artist: String,
    val albumId: Long,
)

private fun albumIdOf(artwork: String?): Long {
    if (artwork.isNullOrBlank()) return 0L
    return artwork.substringAfterLast('/').toLongOrNull() ?: 0L
}

private fun nextRepeat(mode: Int): Int = when (mode) {
    Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
    Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
    else -> Player.REPEAT_MODE_OFF
}

@Composable
private fun BottomAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 4.dp),
    ) {
        Icon(icon, contentDescription = null, tint = Gold, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Gold,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

/** The big disc: the cover art inside a glowing gold ring. */
@Composable
private fun Disc(albumId: Long, playing: Boolean, modifier: Modifier = Modifier) {
    val cover by rememberAlbumArt(albumId, 320.dp)
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Gold.copy(alpha = 0.45f), Color.Transparent),
                    center = center,
                    radius = radius,
                ),
                radius = radius,
            )
            drawCircle(color = Gold, radius = radius * 0.98f, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx()))
        }
        Box(
            modifier = Modifier
                .size(196.dp)
                .clip(CircleShape)
                .background(Color(0xFF16110A)),
            contentAlignment = Alignment.Center,
        ) {
            val image = cover
            if (image != null) {
                Image(
                    bitmap = image,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                )
            } else {
                Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Gold, modifier = Modifier.size(72.dp))
            }
        }
    }
}

/** Small animated bars, used beside the disc and on the row that is playing. */
@Composable
private fun Waveform(playing: Boolean, modifier: Modifier = Modifier) {
    var phase by remember { mutableIntStateOf(0) }
    LaunchedEffect(playing) {
        while (playing) {
            delay(120)
            phase += 1
        }
    }
    Canvas(modifier = modifier) {
        val bars = 7
        val width = size.width / (bars * 2 - 1)
        for (index in 0 until bars) {
            val factor = if (playing) {
                0.35f + 0.65f * ((index * 7 + phase * 3) % 5) / 4f
            } else {
                0.3f
            }
            val height = size.height * factor
            drawRoundRect(
                color = Gold.copy(alpha = 0.85f),
                topLeft = Offset(x = index * width * 2, y = (size.height - height) / 2f),
                size = Size(width, height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(width / 2f),
            )
        }
    }
}

/** The gold progress bar: thin track, filled part and a round handle you can drag. */
@Composable
private fun GoldScrubber(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf<Float?>(null) }
    val fraction = dragging ?: if (durationMs > 0) {
        (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    } else {
        0f
    }
    Canvas(
        modifier = modifier
            .height(26.dp)
            .scrubInput(
                onFraction = { value -> dragging = value },
                onCommit = { value ->
                    onSeek((value * durationMs).toLong())
                    dragging = null
                },
            ),
    ) {
        val height = 4.dp.toPx()
        val top = (size.height - height) / 2f
        drawRoundRect(
            color = Color.White.copy(alpha = 0.18f),
            topLeft = Offset(0f, top),
            size = Size(size.width, height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
        )
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(GoldDeep, Gold)),
            topLeft = Offset(0f, top),
            size = Size(size.width * fraction, height),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(height / 2f),
        )
        drawCircle(color = Gold, radius = 7.dp.toPx(), center = Offset(size.width * fraction, size.height / 2f))
    }
}

private fun Modifier.scrubInput(
    onFraction: (Float) -> Unit,
    onCommit: (Float) -> Unit,
): Modifier = this
    .pointerInput(Unit) {
        detectTapGestures { offset ->
            onCommit((offset.x / size.width).coerceIn(0f, 1f))
        }
    }
    .pointerInput(Unit) {
        detectHorizontalDragGestures(
            onDragStart = { offset -> onFraction((offset.x / size.width).coerceIn(0f, 1f)) },
            onDragEnd = { onCommit(lastFraction) },
            onDragCancel = { onCommit(lastFraction) },
            onHorizontalDrag = { change, _ ->
                lastFraction = (change.position.x / size.width).coerceIn(0f, 1f)
                onFraction(lastFraction)
            },
        )
    }

private var lastFraction = 0f

@Composable
private fun rememberAlbumArt(
    albumId: Long,
    size: androidx.compose.ui.unit.Dp,
): androidx.compose.runtime.State<ImageBitmap?> {
    val context = LocalContext.current
    return produceState<ImageBitmap?>(initialValue = null, albumId) {
        value = if (albumId <= 0L) {
            null
        } else {
            withContext(Dispatchers.IO) { loadArt(context, albumId) }?.asImageBitmap()
        }
    }
}

@Composable
private fun AlbumCover(albumId: Long, size: androidx.compose.ui.unit.Dp) {
    val art by rememberAlbumArt(albumId, size)
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF221A0C)),
        contentAlignment = Alignment.Center,
    ) {
        val image = art
        if (image != null) {
            Image(bitmap = image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Gold.copy(alpha = 0.7f), modifier = Modifier.size(size * 0.5f))
        }
    }
}

private fun loadArt(context: Context, albumId: Long): Bitmap? {
    val uri: Uri = android.content.ContentUris.withAppendedId(
        Uri.parse("content://media/external/audio/albumart"),
        albumId,
    )
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream -> BitmapFactory.decodeStream(stream) }
    }.getOrNull()
}

/** A rounded ten-second jump button. */
@Composable
private fun TenSecondPill(
    label: String,
    minus: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
            .clickable(onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (minus) Icons.Filled.Replay10 else Icons.Filled.Forward10,
            contentDescription = null,
            tint = Gold,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = if (minus) "-$label" else "+$label",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}

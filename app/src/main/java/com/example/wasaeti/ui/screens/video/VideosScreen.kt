package com.example.wasaeti.ui.screens.video

import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.wasaeti.R
import com.example.wasaeti.data.media.MediaPermissions
import com.example.wasaeti.domain.models.MediaPermissionStatus
import com.example.wasaeti.domain.models.VideoItem
import com.example.wasaeti.ui.components.MediaPermissionCard
import com.example.wasaeti.ui.components.ThumbnailImage
import com.example.wasaeti.ui.components.formatDuration
import com.example.wasaeti.ui.feedback.rememberHaptics
import com.example.wasaeti.ui.screens.common.MediaCountsViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The very light screen colour from the reference, and the purple he wants kept exact. */
private val VideoScreenBackground = Color(0xFFF9FAFE)
private val VideoAccent = Color(0xFF4C35CE)
private val VideoTitleInk = Color(0xFF121212)
private val VideoDateInk = Color(0xFF8A8A96)

/**
 * The videos section, laid out the way the reference he sent is laid out: a light screen,
 * the title at the top right, the count under it in the purple, then one plain vertical
 * list. Each row has the thumbnail on the right with the length written on it, the name and
 * the file date to its left, and the three-dot options button at the far left.
 *
 * Nothing here reads a file directly: the list asks the repository for one page at a time
 * and every cell shows the system thumbnail of the real file on the phone.
 */
@Composable
fun VideosScreen(
    onOpenVideo: (Long) -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: VideosViewModel = hiltViewModel(),
    countsViewModel: MediaCountsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(MediaPermissions.status(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        status = MediaPermissions.status(context)
    }

    val summary by countsViewModel.summary.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        // Only the permission is re-checked here; the list follows MediaStore changes.
        status = MediaPermissions.status(context)
    }

    val favourites by viewModel.favourites.collectAsStateWithLifecycle()

    // Long press selects, and the actions live here in the list - never inside the player.
    var selection by remember { mutableStateOf<Map<Long, VideoItem>>(emptyMap()) }
    var detailsVideo by remember { mutableStateOf<VideoItem?>(null) }
    var renameTarget by remember { mutableStateOf<VideoItem?>(null) }
    var renameText by remember { mutableStateOf("") }
    var pendingRename by remember { mutableStateOf<Pair<VideoItem, String>?>(null) }

    // Renaming another app's file needs Android's own consent first; the new name is kept
    // until that comes back, then written.
    val renameLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        val pending = pendingRename
        pendingRename = null
        if (result.resultCode == android.app.Activity.RESULT_OK && pending != null) {
            runCatching {
                val values = android.content.ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, pending.second)
                }
                context.contentResolver.update(pending.first.uri, values, null, null)
            }
        }
    }

    fun startRename(video: VideoItem, newName: String) {
        if (newName.isBlank() || newName == video.name) return
        pendingRename = video to newName
        runCatching {
            val request = MediaStore.createWriteRequest(context.contentResolver, listOf(video.uri))
            renameLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        }.onFailure { pendingRename = null }
    }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { /* MediaStore tells the list about the removal by itself. */ }

    fun deleteSelected(videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        runCatching {
            val request = MediaStore.createDeleteRequest(
                context.contentResolver,
                videos.map { it.uri },
            )
            deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            selection = emptyMap()
        }
    }

    fun shareSelected(videos: List<VideoItem>) {
        if (videos.isEmpty()) return
        val share = Intent(Intent.ACTION_SEND_MULTIPLE)
            .setType("video/*")
            .putParcelableArrayListExtra(
                Intent.EXTRA_STREAM,
                ArrayList(videos.map { it.uri }),
            )
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            context.startActivity(Intent.createChooser(share, context.getString(R.string.photos_share)))
        }
    }

    fun deleteVideo(video: VideoItem) {
        runCatching {
            val request = MediaStore.createDeleteRequest(
                context.contentResolver,
                listOf(video.uri),
            )
            deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
        }
    }

    fun shareVideo(video: VideoItem) {
        val share = Intent(Intent.ACTION_SEND)
            .setType("video/*")
            .putExtra(Intent.EXTRA_STREAM, video.uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            context.startActivity(Intent.createChooser(share, context.getString(R.string.photos_share)))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            // This page has no bar above it any more: its own title row is the first thing
            // on the screen, so it takes the status bar's height itself instead of sitting
            // under the clock.
            .statusBarsPadding()
            .background(VideoScreenBackground),
    ) {
        if (!status.canRead) {
            MediaPermissionCard(
                status = status,
                onRequest = { permissionLauncher.launch(MediaPermissions.required()) },
                onOpenSettings = {
                    val intent = Intent(
                        android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    )
                    context.startActivity(intent)
                },
            )
            return@Column
        }

        // One header row, as the reference shows it: the title on the right, the count
        // pill in the middle, and the gear on the left. The three sat on separate lines
        // before, which took a third of the screen before the first video.
        val arabicNumbers = LocalConfiguration.current.locales[0].language == "ar"
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.nav_videos),
                    color = VideoTitleInk,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = stringResource(R.string.settings_title),
                        tint = VideoDateInk,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(50))
                    .background(VideoAccent.copy(alpha = 0.12f))
                    .padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = VideoAccent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = arabicIndic(
                        stringResource(R.string.videos_count, summary.videoCount),
                        arabicNumbers,
                    ),
                    color = VideoAccent,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }

        VideoList(
            viewModel = viewModel,
            favourites = favourites,
            selection = selection,
            onOpenVideo = onOpenVideo,
            onToggleFavourite = viewModel::toggleFavourite,
            onShare = { video -> shareVideo(video) },
            onDelete = { video -> deleteVideo(video) },
            onSelect = { video ->
                selection = if (selection.containsKey(video.id)) {
                    selection - video.id
                } else {
                    selection + (video.id to video)
                }
            },
            onClearSelection = { selection = emptyMap() },
            onShareSelected = { videos -> shareSelected(videos) },
            onDeleteSelected = { videos -> deleteSelected(videos) },
            onDetails = { video -> detailsVideo = video },
            onRename = { video ->
                renameTarget = video
                renameText = video.name
            },
        )

        renameTarget?.let { video ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { renameTarget = null },
                title = { Text(text = stringResource(R.string.videos_rename)) },
                text = {
                    androidx.compose.material3.OutlinedTextField(
                        value = renameText,
                        onValueChange = { renameText = it },
                        singleLine = true,
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        val name = renameText.trim()
                        renameTarget = null
                        startRename(video, name)
                    }) { Text(text = stringResource(R.string.music_create)) }
                },
                dismissButton = {
                    TextButton(onClick = { renameTarget = null }) {
                        Text(text = stringResource(R.string.delete_cancel))
                    }
                },
            )
        }

        detailsVideo?.let { video ->
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { detailsVideo = null },
                title = { Text(text = stringResource(R.string.videos_details)) },
                text = {
                    Column {
                        DetailLine(stringResource(R.string.videos_details_name), video.name)
                        DetailLine(stringResource(R.string.videos_details_date), fileDate(video.dateAddedSeconds))
                        DetailLine(
                            stringResource(R.string.videos_details_length),
                            formatDuration(video.durationMs),
                        )
                        DetailLine(
                            stringResource(R.string.videos_details_size),
                            com.example.wasaeti.ui.components.formatSize(video.sizeBytes),
                        )
                        if (video.width > 0 && video.height > 0) {
                            DetailLine(
                                stringResource(R.string.videos_details_size_pixels),
                                "${video.width} x ${video.height}",
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { detailsVideo = null }) {
                        Text(text = stringResource(R.string.close))
                    }
                },
            )
        }
    }
}

/** The list itself: one plain row per video, in the order the reference shows. */
@Composable
private fun VideoList(
    viewModel: VideosViewModel,
    favourites: Set<Long>,
    selection: Map<Long, VideoItem>,
    onOpenVideo: (Long) -> Unit,
    onToggleFavourite: (Long) -> Unit,
    onShare: (VideoItem) -> Unit,
    onDelete: (VideoItem) -> Unit,
    onSelect: (VideoItem) -> Unit,
    onClearSelection: () -> Unit,
    onShareSelected: (List<VideoItem>) -> Unit,
    onDeleteSelected: (List<VideoItem>) -> Unit,
    onDetails: (VideoItem) -> Unit,
    onRename: (VideoItem) -> Unit,
) {
    val selectedVideos = selection.values.toList()
    val videos = viewModel.videos.collectAsLazyPagingItems()
    val mediaChanges by viewModel.mediaChanges.collectAsStateWithLifecycle()
    // The first value is just the counter's starting point. Refreshing on it threw away the
    // page that was already loading and started the whole scan again, which is what made the
    // page look stuck when it was opened.
    var seenMediaChange by remember { mutableStateOf(mediaChanges) }
    LaunchedEffect(mediaChanges) {
        if (mediaChanges != seenMediaChange) {
            seenMediaChange = mediaChanges
            videos.refresh()
        }
    }

    if (videos.itemCount == 0 && videos.loadState.refresh is LoadState.Loading) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = VideoAccent)
        }
        return
    }

    if (videos.itemCount == 0 && videos.loadState.refresh is LoadState.NotLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.empty_videos_title),
                fontSize = 16.sp,
                color = VideoTitleInk,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = stringResource(R.string.empty_videos_message),
                fontSize = 14.sp,
                color = VideoDateInk,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (selection.isNotEmpty()) {
            VideoSelectionBar(
                count = selection.size,
                onShare = { onShareSelected(selectedVideos) },
                onDelete = { onDeleteSelected(selectedVideos) },
                onClear = onClearSelection,
            )
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
        items(
            count = videos.itemCount,
            key = { index -> "video-${videos.peek(index)?.id ?: index}" },
        ) { index ->
            val video = videos[index]
            if (video != null) {
                VideoRow(
                    video = video,
                    isFavourite = favourites.contains(video.id),
                    selected = selection.containsKey(video.id),
                    onOpen = {
                        if (selection.isEmpty()) onOpenVideo(video.id) else onSelect(video)
                    },
                    onLongPress = { onSelect(video) },
                    onToggleFavourite = { onToggleFavourite(video.id) },
                    onShare = { onShare(video) },
                    onDelete = { onDelete(video) },
                    onDetails = { onDetails(video) },
                    onRename = { onRename(video) },
                )
            }
        }
        }
    }
}

/**
 * One row. In a right-to-left layout the first child sits at the right edge, so the order
 * here is: the thumbnail, then the name and date, then the three dots at the far left.
 */
@Composable
private fun VideoRow(
    video: VideoItem,
    isFavourite: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onToggleFavourite: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onDetails: () -> Unit,
    onRename: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberHaptics()
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) VideoAccent.copy(alpha = 0.12f) else Color.White)
            .combinedClickable(
                onClick = {
                    haptics.tick()
                    onOpen()
                },
                onLongClick = {
                    haptics.longPress()
                    onLongPress()
                },
            )
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = VideoAccent,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .size(20.dp),
            )
        }
        // The thumbnail, on the right, with the length written on it.
        Box(
            modifier = Modifier
                .width(158.dp)
                .height(90.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF14141A)),
        ) {
            ThumbnailImage(
                uri = video.uri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
            )
            Text(
                text = formatDuration(video.durationMs),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
            )
        }

        // The name and the file date, to the left of the thumbnail.
        // Start is the right-hand side in a right-to-left layout, which is where the
        // reference puts the name: against the thumbnail.
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // A favourite he can see, not only a menu line: the star shows on the card.
                if (isFavourite) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = stringResource(R.string.cd_favourite),
                        tint = VideoAccent,
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .size(14.dp),
                    )
                }
                Text(
                    text = video.name,
                    color = VideoTitleInk,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 5.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.CalendarMonth,
                    contentDescription = null,
                    tint = VideoDateInk,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = arabicIndic(
                        fileDate(video.dateAddedSeconds),
                        androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "ar",
                    ),
                    color = VideoDateInk,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(start = 5.dp),
                )
            }
        }

        // The options button, at the far left.
        Box {
            IconButton(
                onClick = { menuOpen = true },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = stringResource(R.string.videos_menu_play),
                    tint = VideoAccent,
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.videos_menu_play)) },
                    onClick = {
                        menuOpen = false
                        onOpen()
                    },
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = stringResource(
                                if (isFavourite) {
                                    R.string.videos_menu_favourite_remove
                                } else {
                                    R.string.videos_menu_favourite_add
                                },
                            ),
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onToggleFavourite()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.photos_share)) },
                    onClick = {
                        menuOpen = false
                        onShare()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.videos_rename)) },
                    onClick = {
                        menuOpen = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.videos_details)) },
                    onClick = {
                        menuOpen = false
                        onDetails()
                    },
                )
                DropdownMenuItem(
                    text = { Text(text = stringResource(R.string.photos_delete)) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

/** The file's own date, written the way the reference writes it. */
// Built once: the row date used to allocate a formatter for every visible card.
private val fileDateFormat: ThreadLocal<SimpleDateFormat> =
    ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }

private fun fileDate(seconds: Long): String {
    if (seconds <= 0L) return ""
    return fileDateFormat.get()?.format(Date(seconds * 1000L)).orEmpty()
}

/** The bar that appears while videos are selected: share, delete, and a way out. */
@Composable
private fun VideoSelectionBar(
    count: Int,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onClear: () -> Unit,
) {
    val haptics = rememberHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$count",
            color = VideoAccent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
        )
        androidx.compose.foundation.layout.Spacer(modifier = Modifier.weight(1f))
        IconButton(
            onClick = {
                haptics.tick()
                onShare()
            },
        ) {
            Icon(
                imageVector = Icons.Filled.Share,
                contentDescription = stringResource(R.string.photos_share),
                tint = VideoAccent,
            )
        }
        IconButton(
            onClick = {
                haptics.tick()
                onDelete()
            },
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = stringResource(R.string.photos_delete),
                tint = VideoAccent,
            )
        }
        IconButton(
            onClick = {
                haptics.tick()
                onClear()
            },
        ) {
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = stringResource(R.string.photos_clear_selection),
                tint = VideoDateInk,
            )
        }
    }
}

/** One label and value in the details dialog. */
@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = VideoDateInk,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = VideoTitleInk,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

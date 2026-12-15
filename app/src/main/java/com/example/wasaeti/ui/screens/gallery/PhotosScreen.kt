package com.example.wasaeti.ui.screens.gallery

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.example.wasaeti.R
import com.example.wasaeti.data.media.MediaPermissions
import com.example.wasaeti.domain.models.Album
import com.example.wasaeti.domain.models.MediaPermissionStatus
import com.example.wasaeti.domain.models.PhotoItem
import com.example.wasaeti.ui.components.MediaPermissionCard
import com.example.wasaeti.ui.components.ThumbnailImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Photos: albums on top, the grid below. Tapping a photo selects it and pins an action bar
 * to the bottom of the screen with move, delete and share; a double tap opens the photo.
 * Selecting several photos applies the chosen action to all of them.
 */
@Composable
fun PhotosScreen(
    onOpenPhoto: (bucketId: String?, photoId: Long) -> Unit,
    onSendToVault: (List<Uri>) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PhotosViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var status by remember { mutableStateOf(MediaPermissions.status(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        status = MediaPermissions.status(context)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        status = MediaPermissions.status(context)
    }

    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val selectedAlbum by viewModel.selectedAlbum.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()

    var selection by remember { mutableStateOf<Set<Long>>(emptySet()) }
    val knownUris = remember { mutableStateMapOf<Long, Uri>() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(status) {
        if (status.canRead) viewModel.refreshAlbums()
    }

    // The phone asks for its own confirmation before anything is deleted, so the delete is
    // one system dialog for the whole selection.
    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selection = emptySet()
            viewModel.refreshAlbums()
        }
    }

    fun selectedUris(): List<Uri> = selection.mapNotNull { knownUris[it] }

    fun deleteSelected() {
        val uris = selectedUris()
        if (uris.isEmpty()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val request = runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, uris)
            }.getOrNull()
            if (request != null) {
                deleteLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
                return
            }
        }
        scope.launch {
            withContext(Dispatchers.IO) {
                uris.forEach { uri -> runCatching { context.contentResolver.delete(uri, null, null) } }
            }
            selection = emptySet()
            viewModel.refreshAlbums()
        }
    }

    fun shareSelected() {
        val uris = selectedUris()
        if (uris.isEmpty()) return
        val share = Intent(Intent.ACTION_SEND_MULTIPLE)
            .setType("image/*")
            .putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        runCatching {
            context.startActivity(
                Intent.createChooser(share, context.getString(R.string.photos_share)),
            )
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        if (!status.canRead) {
            MediaPermissionCard(
                status = status,
                onRequest = { permissionLauncher.launch(MediaPermissions.required()) },
                onOpenSettings = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null),
                        ),
                    )
                },
            )
            return@Column
        }

        if (status == MediaPermissionStatus.PARTIAL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.permission_partial_message),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.TextButton(
                    onClick = { permissionLauncher.launch(MediaPermissions.required()) },
                ) {
                    Text(text = stringResource(R.string.permission_partial_action))
                }
            }
        }

        PhotosFilterRow(selected = filter, onSelect = viewModel::selectFilter)

        if (filter == PhotoFilter.ALBUMS) {
            AlbumRow(
                albums = albums,
                selectedAlbum = selectedAlbum,
                onSelect = viewModel::selectAlbum,
            )
        }

        // These four are remembered so the grids below keep the same parameters from one
        // recomposition to the next. Tapping a photo used to hand the grid a new set and a
        // new lambda, so the whole item list was rebuilt and every loaded photo was peeked
        // again on every tap.
        val toggle: (Long) -> Unit = remember {
            { id -> selection = if (selection.contains(id)) selection - id else selection + id }
        }
        val register: (Long, Uri) -> Unit = remember { { id, uri -> knownUris[id] = uri } }
        val selectionNow = rememberUpdatedState(selection)
        val favouritesNow = rememberUpdatedState(favourites)
        val isSelected: (Long) -> Boolean = remember { { id -> selectionNow.value.contains(id) } }
        val hasSelection: () -> Boolean = remember { { selection.isNotEmpty() } }
        val isFavourite: (Long) -> Boolean = remember { { id -> favouritesNow.value.contains(id) } }

        if (filter == PhotoFilter.FAVOURITES) {
            FavouriteGrid(
                viewModel = viewModel,
                isSelected = isSelected,
                hasSelection = hasSelection,
                onToggle = toggle,
                onOpenPhoto = onOpenPhoto,
                modifier = Modifier.weight(1f),
            )
        } else {
            PhotoGrid(
                viewModel = viewModel,
                isFavourite = isFavourite,
                isSelected = isSelected,
                hasSelection = hasSelection,
                onRegister = register,
                onToggle = toggle,
                onOpenPhoto = onOpenPhoto,
                modifier = Modifier.weight(1f),
            )
        }

        if (selection.isNotEmpty()) {
            PhotoActionBar(
                count = selection.size,
                actions = listOf(
                    PhotoAction(
                        label = R.string.photos_move,
                        icon = Icons.Filled.Lock,
                        onClick = {
                            val uris = selectedUris()
                            if (uris.isNotEmpty()) onSendToVault(uris)
                            selection = emptySet()
                        },
                    ),
                    PhotoAction(
                        label = R.string.photos_delete,
                        icon = Icons.Filled.Delete,
                        onClick = { deleteSelected() },
                    ),
                    PhotoAction(
                        label = R.string.photos_share,
                        icon = Icons.Filled.Share,
                        onClick = { shareSelected() },
                    ),
                ),
                onClear = { selection = emptySet() },
            )
        }
    }
}

private data class PhotoAction(
    val label: Int,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

/** The bar that sits at the bottom while photos are selected. It never covers the grid. */
@Composable
private fun PhotoActionBar(
    count: Int,
    actions: List<PhotoAction>,
    onClear: () -> Unit,
) {
    val barHaptics = com.example.wasaeti.ui.feedback.rememberHaptics()
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 3.dp,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.photos_selected, count),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                androidx.compose.material3.IconButton(
                    onClick = {
                        barHaptics.tick()
                        onClear()
                    },
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.photos_clear_selection),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                actions.forEach { action ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .combinedClickable(
                                onClick = {
                                    barHaptics.tick()
                                    action.onClick()
                                },
                            )
                            .padding(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = action.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(24.dp),
                        )
                        Text(
                            text = stringResource(action.label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumRow(
    albums: List<Album>,
    selectedAlbum: String?,
    onSelect: (String?) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            FilterChip(
                selected = selectedAlbum == null,
                onClick = { onSelect(null) },
                label = { Text(text = stringResource(R.string.albums_all)) },
            )
        }
        items(count = albums.size, key = { index -> albums[index].bucketId }) { index ->
            val album = albums[index]
            FilterChip(
                selected = selectedAlbum == album.bucketId,
                onClick = { onSelect(album.bucketId) },
                label = { Text(text = album.name) },
            )
        }
    }
}

@Composable
private fun PhotoGrid(
    viewModel: PhotosViewModel,
    isFavourite: (Long) -> Boolean,
    isSelected: (Long) -> Boolean,
    hasSelection: () -> Boolean,
    onRegister: (Long, Uri) -> Unit,
    onToggle: (Long) -> Unit,
    onOpenPhoto: (bucketId: String?, photoId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val photos = viewModel.photos.collectAsLazyPagingItems()
    val mediaChanges by viewModel.mediaChanges.collectAsStateWithLifecycle()
    // Only a real change refreshes. Refreshing on the counter's first value restarted the
    // scan that was already running, so the page sat empty for the whole second scan.
    var seenMediaChange by remember { mutableStateOf(mediaChanges) }
    LaunchedEffect(mediaChanges) {
        if (mediaChanges != seenMediaChange) {
            seenMediaChange = mediaChanges
            photos.refresh()
            viewModel.refreshAlbums()
        }
    }
    val album by viewModel.selectedAlbum.collectAsStateWithLifecycle()

    if (photos.itemCount == 0 && photos.loadState.refresh is LoadState.Loading) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(vertical = 48.dp),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.CircularProgressIndicator()
        }
        return
    }

    if (photos.itemCount == 0 && photos.loadState.refresh is LoadState.NotLoading) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.empty_photos_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.empty_photos_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        return
    }

    val dayCache = remember { HashMap<Long, Long>() }
    // Which index starts a new day is worked out once per loaded page, not on every
    // recomposition: the loop below used to peek every loaded photo and convert a date for
    // it each time a selection or a favourite changed, which is the stutter he felt.
    val dayStarts = remember(photos.itemCount) {
        val starts = ArrayList<Pair<Int, Long>>()
        var lastDay = Long.MIN_VALUE
        for (index in 0 until photos.itemCount) {
            val photo = photos.peek(index)
            val day = photo?.let {
                dayCache.getOrPut(it.id) { dayOf(it.dateAddedSeconds) }
            } ?: Long.MIN_VALUE
            if (index == 0 || day != lastDay) {
                lastDay = day
                starts.add(index to day)
            }
        }
        starts
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        var nextStart = 0
        for (index in 0 until photos.itemCount) {
            // One header per day, from the list worked out above, not from a fresh pass.
            if (nextStart < dayStarts.size && dayStarts[nextStart].first == index) {
                val day = dayStarts[nextStart].second
                nextStart++
                item(span = { GridItemSpan(maxLineSpan) }, key = "day-$day") {
                    DayHeader(seconds = photos.peek(index)?.dateAddedSeconds ?: 0L)
                }
            }
            item(key = "photo-${photos.peek(index)?.id ?: index}") {
                val loaded = photos[index]
                if (loaded != null) {
                    LaunchedEffect(loaded.id) { onRegister(loaded.id, loaded.uri) }
                    val haptics = com.example.wasaeti.ui.feedback.rememberHaptics()
                    PhotoCell(
                        photo = loaded,
                        isFavourite = isFavourite(loaded.id),
                        selected = isSelected(loaded.id),
                        onClick = {
                            haptics.tick()
                            if (hasSelection()) onToggle(loaded.id) else onOpenPhoto(album, loaded.id)
                        },
                        onLongClick = {
                            haptics.longPress()
                            onToggle(loaded.id)
                        },
                    )
                }
            }
        }
    }
}

/** The favourites filter: the saved photos themselves, in the same day groups as the grid. */
@Composable
private fun FavouriteGrid(
    viewModel: PhotosViewModel,
    isSelected: (Long) -> Boolean,
    hasSelection: () -> Boolean,
    onToggle: (Long) -> Unit,
    onOpenPhoto: (bucketId: String?, photoId: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    // Looked up only while this filter is open: the favourites are read one id at a time,
    // and a big library should not pay for that while he is looking at كل الصور.
    val photos by viewModel.favouritePhotos.collectAsStateWithLifecycle()
    if (photos.isEmpty()) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = stringResource(R.string.empty_favorites_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.empty_favorites_message),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        var lastDay = Long.MIN_VALUE
        photos.forEachIndexed { index, photo ->
            val day = dayOf(photo.dateAddedSeconds)
            if (index == 0 || day != lastDay) {
                lastDay = day
                item(span = { GridItemSpan(maxLineSpan) }, key = "day-$index") {
                    DayHeader(seconds = photo.dateAddedSeconds)
                }
            }
            item(key = "fav-${photo.id}") {
                PhotoCell(
                    photo = photo,
                    isFavourite = true,
                    selected = isSelected(photo.id),
                    onClick = {
                        if (hasSelection()) onToggle(photo.id) else onOpenPhoto(null, photo.id)
                    },
                    onLongClick = { onToggle(photo.id) },
                )
            }
        }
    }
}

/** The three filters the design puts above the grid. */
@Composable
private fun PhotosFilterRow(selected: PhotoFilter, onSelect: (PhotoFilter) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PhotosChip(R.string.photos_filter_all, selected == PhotoFilter.ALL) {
            onSelect(PhotoFilter.ALL)
        }
        PhotosChip(R.string.photos_filter_albums, selected == PhotoFilter.ALBUMS) {
            onSelect(PhotoFilter.ALBUMS)
        }
        PhotosChip(R.string.photos_filter_favourites, selected == PhotoFilter.FAVOURITES) {
            onSelect(PhotoFilter.FAVOURITES)
        }
    }
}

@Composable
private fun PhotosChip(label: Int, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(percent = 50))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 8.dp),
    ) {
        Text(
            text = stringResource(label),
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun DayHeader(seconds: Long) {
    Text(
        text = dayLabel(seconds),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

/** The day a photo was taken, as a number, so two photos can be compared. */
private fun dayOf(seconds: Long): Long =
    java.time.Instant.ofEpochSecond(seconds)
        .atZone(java.time.ZoneId.systemDefault())
        .toLocalDate()
        .toEpochDay()

/** اليوم, الأمس, then the date, in the language the phone is set to. */
@Composable
private fun dayLabel(seconds: Long): String {
    val zone = java.time.ZoneId.systemDefault()
    val date = java.time.Instant.ofEpochSecond(seconds).atZone(zone).toLocalDate()
    val today = java.time.LocalDate.now(zone)
    return when (date) {
        today -> stringResource(R.string.photos_today)
        today.minusDays(1) -> stringResource(R.string.photos_yesterday)
        else -> date.format(
            java.time.format.DateTimeFormatter.ofPattern("d MMMM", java.util.Locale.getDefault()),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PhotoCell(
    photo: PhotoItem,
    isFavourite: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        ThumbnailImage(
            uri = photo.uri,
            contentDescription = photo.name,
            modifier = Modifier.fillMaxSize(),
        )
        if (isFavourite && !selected) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = stringResource(R.string.cd_favourite),
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(16.dp),
            )
        }
        if (selected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

package com.example.playlistmaker.playlists.ui.compose

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.playlistmaker.R
import com.example.playlistmaker.playlists.domain.model.PlaylistDetailsResult
import com.example.playlistmaker.playlists.ui.viewmodel.PlaylistViewModel
import com.example.playlistmaker.search.domain.model.TrackItem
import com.example.playlistmaker.ui.components.PlaylistCover
import com.example.playlistmaker.ui.components.TrackRow

@Composable
fun PlaylistScreen(
    viewModel: PlaylistViewModel,
    playlistId: Long,
    onBack: () -> Unit,
    onTrackClick: (TrackItem) -> Unit,
    onEdit: () -> Unit,
) {
    val context = LocalContext.current
    val result by viewModel.playlistDetails.observeAsState()
    val deleteError by viewModel.deletePlaylistError.observeAsState()
    val currentOnBack by rememberUpdatedState(onBack)
    // Keep the last displayed data if a later operation fails.
    var details by remember(playlistId) { mutableStateOf<PlaylistDetailsResult.Success?>(null) }

    LaunchedEffect(result) {
        when (val value = result) {
            is PlaylistDetailsResult.Success -> details = value
            is PlaylistDetailsResult.Error -> Toast.makeText(context, value.message, Toast.LENGTH_SHORT).show()
            null -> Unit
        }
    }
    LaunchedEffect(deleteError) {
        deleteError?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
    }
    LaunchedEffect(viewModel) {
        viewModel.playlistDeleted.collect { currentOnBack() }
    }

    PlaylistContent(
        details = details,
        onBack = onBack,
        onTrackClick = onTrackClick,
        onEdit = onEdit,
        onShare = { (result as? PlaylistDetailsResult.Success)?.let { sharePlaylist(context, it) } },
        onDeleteTrack = { viewModel.deleteTrackFromPlaylist(playlistId, it.trackId) },
        onDeletePlaylist = { viewModel.deletePlaylist(playlistId) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistContent(
    details: PlaylistDetailsResult.Success?,
    onBack: () -> Unit,
    onTrackClick: (TrackItem) -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onDeleteTrack: (TrackItem) -> Unit,
    onDeletePlaylist: () -> Unit,
) {
    val playlist = details?.playlist
    val tracks = details?.tracks.orEmpty()
    val density = LocalDensity.current
    val sheetColor = colorResource(R.color.playlist_sheet_background)
    val sheetTextColor = colorResource(R.color.playlist_menu_text)
    val black = colorResource(R.color.black)
    val grey = colorResource(R.color.light_grey)
    var showMenu by remember { mutableStateOf(false) }
    var deletePlaylist by remember { mutableStateOf(false) }
    var trackToDelete by remember { mutableStateOf<TrackItem?>(null) }
    var headerHeight by remember { mutableStateOf(0) }
    val count = pluralStringResource(R.plurals.playlist_track_count, tracks.size, tracks.size)
    val duration = stringResource(R.string.playlist_duration_minutes, (details?.totalDurationMs ?: 0L) / 60_000)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val availableHeight = maxHeight
        val headerDp = with(density) { headerHeight.toDp() }
        val peek = if (headerHeight == 0) 96.dp else
            (availableHeight - headerDp - 24.dp).coerceIn(56.dp.coerceAtMost(availableHeight), availableHeight)

        BottomSheetScaffold(
            scaffoldState = rememberBottomSheetScaffoldState(),
            sheetPeekHeight = peek.coerceAtMost(availableHeight),
            sheetContainerColor = sheetColor,
            sheetContentColor = sheetTextColor,
            sheetShape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            sheetDragHandle = { SheetHandle() },
            containerColor = grey,
            sheetContent = {
                Column(Modifier.fillMaxWidth().height(availableHeight)) {
                    if (details != null && tracks.isEmpty()) {
                        Text(
                            stringResource(R.string.empty_playlist_tracks),
                            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 102.dp, start = 16.dp, end = 16.dp),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
                        ) {
                            items(tracks, key = { it.trackId }) { track ->
                                TrackRow(
                                    track = track,
                                    onLongClick = { trackToDelete = track },
                                    onClick = { onTrackClick(track) },
                                )
                            }
                        }
                    }
                }
            },
        ) { _ ->
            Column(Modifier.fillMaxWidth().onSizeChanged { headerHeight = it.height }) {
                Column(
                    modifier = Modifier.fillMaxWidth().height(360.dp).background(
                        if (playlist?.coverPath.isNullOrBlank()) grey else colorResource(R.color.white),
                    ),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp).size(48.dp)) {
                        Icon(painterResource(R.drawable.ic_vector_buck_16), stringResource(R.string.back), tint = black)
                    }
                    PlaylistCover(
                        path = playlist?.coverPath.orEmpty(),
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 7.dp).size(width = 236.dp, height = 233.dp),
                        placeholderSize = 233.dp,
                    )
                }
                Text(
                    playlist?.name.orEmpty(),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 24.dp),
                    color = black,
                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    playlist?.description.orEmpty(),
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    color = black,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    stringResource(R.string.playlist_meta, duration, count),
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp),
                    color = black,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                )
                Row(
                    Modifier.padding(start = 16.dp, top = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    IconButton(onClick = onShare, modifier = Modifier.size(40.dp), enabled = playlist != null) {
                        Icon(painterResource(R.drawable.ic_share), stringResource(R.string.share), tint = black)
                    }
                    IconButton(onClick = { showMenu = true }, modifier = Modifier.size(40.dp), enabled = playlist != null) {
                        Icon(painterResource(R.drawable.ic_menu), stringResource(R.string.edit_playlist_information), tint = black)
                    }
                }
            }
        }
    }

    if (showMenu && playlist != null) {
        ModalBottomSheet(
            onDismissRequest = { showMenu = false },
            containerColor = sheetColor,
            contentColor = sheetTextColor,
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
            dragHandle = { SheetHandle() },
        ) {
            Column(Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
                Row(
                    Modifier.fillMaxWidth().height(61.dp).padding(horizontal = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlaylistCover(playlist.coverPath, Modifier.size(45.dp), 45.dp)
                    Column(Modifier.padding(start = 8.dp)) {
                        Text(playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(count, style = MaterialTheme.typography.bodySmall, color = colorResource(R.color.grey))
                    }
                }
                Spacer(Modifier.height(8.dp))
                MenuItem(stringResource(R.string.share)) { showMenu = false; onShare() }
                MenuItem(stringResource(R.string.edit_playlist_information)) { showMenu = false; onEdit() }
                MenuItem(stringResource(R.string.delete_playlist)) { showMenu = false; deletePlaylist = true }
            }
        }
    }

    val pendingTrack = trackToDelete
    if (pendingTrack != null) {
        AlertDialog(
            onDismissRequest = { trackToDelete = null },
            title = { Text(stringResource(R.string.delete_track_title)) },
            confirmButton = {
                TextButton(onClick = { trackToDelete = null; onDeleteTrack(pendingTrack) }) {
                    Text(stringResource(R.string.yes_uppercase))
                }
            },
            dismissButton = {
                TextButton(onClick = { trackToDelete = null }) { Text(stringResource(R.string.no_uppercase)) }
            },
        )
    }
    if (deletePlaylist) {
        AlertDialog(
            onDismissRequest = { deletePlaylist = false },
            text = { Text(stringResource(R.string.delete_playlist_message)) },
            confirmButton = {
                TextButton(onClick = { deletePlaylist = false; onDeletePlaylist() }) {
                    Text(stringResource(R.string.yes_uppercase))
                }
            },
            dismissButton = {
                TextButton(onClick = { deletePlaylist = false }) { Text(stringResource(R.string.no_uppercase)) }
            },
        )
    }
}

@Composable
private fun SheetHandle() {
    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(50.dp, 4.dp).background(colorResource(R.color.light_grey)))
    }
}

@Composable
private fun MenuItem(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(61.dp).clickable(onClick = onClick).padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun sharePlaylist(context: Context, result: PlaylistDetailsResult.Success) {
    if (result.tracks.isEmpty()) {
        Toast.makeText(context, R.string.share_playlist_empty, Toast.LENGTH_SHORT).show()
        return
    }
    val shareText = buildString {
        appendLine(result.playlist.name)
        appendLine(result.playlist.description)
        appendLine(context.getString(R.string.playlist_tracks_count, result.tracks.size))
        result.tracks.forEachIndexed { index, track ->
            val seconds = track.trackTimeMillis / 1000
            val duration = "%02d:%02d".format(seconds / 60, seconds % 60)
            appendLine("${index + 1}. ${track.artistName} - ${track.trackName} ($duration)")
        }
    }.trimEnd()
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    context.startActivity(Intent.createChooser(intent, context.getString(R.string.share_playlist_chooser)))
}


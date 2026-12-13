package com.example.playlistmaker.player.ui.compose

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.playlistmaker.R
import com.example.playlistmaker.player.ui.viewmodel.PlayerViewModel
import com.example.playlistmaker.playlists.domain.model.Playlist
import com.example.playlistmaker.search.domain.model.TrackItem
import com.example.playlistmaker.ui.theme.PlaylistMakerTheme

@Composable
fun PlayerScreen(
    track: TrackItem,
    viewModel: PlayerViewModel,
    showPlaylists: Boolean,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onShowPlaylists: () -> Unit,
    onDismissPlaylists: () -> Unit,
    onNewPlaylist: () -> Unit,
) {
    val state by viewModel.state.observeAsState()
    val isFavorite by viewModel.isFavorite.observeAsState(false)
    val playlists by viewModel.playlistsState.observeAsState(emptyList())

    PlayerContent(
        track = track,
        isPlaying = state?.isPlaying == true,
        isFavorite = isFavorite,
        currentTime = viewModel.rules.formatDuration(state?.currentPosition ?: 0L),
        duration = viewModel.rules.formatDuration(track.trackTimeMillis),
        onBack = onBack,
        onPlayPause = onPlayPause,
        onFavorite = viewModel::onFavoriteClicked,
        onShowPlaylists = onShowPlaylists,
    )
    if (showPlaylists) {
        AddToPlaylistSheet(
            playlists = playlists,
            onDismiss = onDismissPlaylists,
            onNewPlaylist = onNewPlaylist,
            onPlaylistClick = viewModel::addTrackToPlaylist,
        )
    }
}

@Composable
private fun PlayerContent(
    track: TrackItem,
    isPlaying: Boolean,
    isFavorite: Boolean,
    currentTime: String,
    duration: String,
    onBack: () -> Unit,
    onPlayPause: () -> Unit,
    onFavorite: () -> Unit,
    onShowPlaylists: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Column(
        Modifier.fillMaxSize().background(colors.background).verticalScroll(rememberScrollState()),
    ) {
        IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp).size(48.dp)) {
            Icon(painterResource(R.drawable.ic_vector_buck_16), stringResource(R.string.back), tint = colors.onBackground)
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Artwork(track.getCoverArtwork(), Modifier.padding(top = 30.dp).fillMaxWidth().aspectRatio(1f))
            Text(
                text = track.trackName,
                modifier = Modifier.padding(top = 24.dp),
                color = colors.onBackground,
                style = typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artistName,
                modifier = Modifier.padding(top = 12.dp),
                color = colors.onBackground,
                style = typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 30.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onShowPlaylists, modifier = Modifier.size(51.dp)) {
                    Image(painterResource(R.drawable.button_queue), stringResource(R.string.add_to_playlist), Modifier.fillMaxSize())
                }
                IconButton(onClick = onPlayPause, modifier = Modifier.size(100.dp)) {
                    Image(
                        painterResource(if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                        if (isPlaying) "Пауза" else "Воспроизвести",
                        Modifier.fillMaxSize().padding(2.dp),
                    )
                }
                IconButton(onClick = onFavorite, modifier = Modifier.size(51.dp)) {
                    Image(
                        painterResource(if (isFavorite) R.drawable.button_favorite_border_like else R.drawable.button_favorite_border_day),
                        if (isFavorite) "Удалить из избранного" else "Добавить в избранное",
                        Modifier.fillMaxSize(),
                    )
                }
            }
            Text(
                text = currentTime,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                style = typography.titleSmall,
                color = colors.onBackground,
            )
        }
        Spacer(Modifier.height(30.dp))
        TrackDetail(stringResource(R.string.duration), duration)
        val album = track.collectionName
        if (!album.isNullOrEmpty()) TrackDetail(stringResource(R.string.collectionName), album)
        val releaseDate = track.releaseDate
        if (!releaseDate.isNullOrEmpty()) TrackDetail(stringResource(R.string.Date), releaseDate)
        TrackDetail(stringResource(R.string.primaryGenreName), track.primaryGenreName)
        TrackDetail(stringResource(R.string.country), track.country)
    }
}

@Composable
private fun TrackDetail(label: String, value: String) {
    val style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp)
    Row(
        modifier = Modifier.fillMaxWidth().height(32.dp).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = colorResource(R.color.grey), style = style, modifier = Modifier.weight(1f))
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onBackground,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.End,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddToPlaylistSheet(
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onNewPlaylist: () -> Unit,
    onPlaylistClick: (Playlist) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colorResource(R.color.playlist_sheet_background),
        contentColor = colors.onBackground,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.85f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.add_to_playlist), style = MaterialTheme.typography.titleMedium)
            Button(
                onClick = onNewPlaylist,
                modifier = Modifier.padding(top = 16.dp),
                shape = RoundedCornerShape(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.onBackground, contentColor = colors.background),
            ) {
                Text(stringResource(R.string.new_playlist), style = MaterialTheme.typography.labelLarge)
            }
            LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 16.dp)) {
                items(playlists, key = { it.id }) { playlist ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(61.dp).clickable { onPlaylistClick(playlist) }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Artwork(playlist.coverPath, Modifier.size(45.dp).clip(RoundedCornerShape(8.dp)))
                        Column(Modifier.padding(start = 8.dp).weight(1f)) {
                            Text(playlist.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                pluralStringResource(R.plurals.playlist_track_count, playlist.trackCount, playlist.trackCount),
                                style = MaterialTheme.typography.bodySmall,
                                color = colorResource(R.color.grey),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Artwork(path: String, modifier: Modifier) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val isPreview = LocalInspectionMode.current
    BoxWithConstraints(modifier) {
        val size = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        var bitmap by remember(path, size) { mutableStateOf<Bitmap?>(null) }
        DisposableEffect(context, path, size, isPreview) {
            if (isPreview || path.isBlank()) {
                onDispose { }
            } else {
                val requests = Glide.with(context)
                val target = object : CustomTarget<Bitmap>(size, size) {
                    override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                        bitmap = resource
                    }
                    override fun onLoadCleared(placeholder: Drawable?) {
                        bitmap = null
                    }
                }
                requests.asBitmap().load(path).centerCrop().into(target)
                onDispose { requests.clear(target) }
            }
        }
        val image = bitmap
        if (image == null) {
            Image(painterResource(R.drawable.ic_placeholder), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Image(image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}


package com.example.playlistmaker.ui.components

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.playlistmaker.R
import com.example.playlistmaker.search.domain.model.TrackItem
import com.example.playlistmaker.ui.theme.Grey
import com.example.playlistmaker.ui.theme.PlaylistMakerTheme

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrackRow(
    track: TrackItem,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val secondaryColor = if (isSystemInDarkTheme()) colors.onBackground else Grey

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = 13.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackArtwork(track.getCoverArtwork())
        Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
            Text(
                text = track.trackName,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = track.artistName,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Image(painterResource(R.drawable.ic_point), contentDescription = null)
                Text(
                    text = formatDuration(track.trackTimeMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = secondaryColor,
                    maxLines = 1,
                )
            }
        }
        Image(
            painter = painterResource(R.drawable.light_mode3_24),
            contentDescription = null,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
    }
}

@Composable
private fun TrackArtwork(url: String) {
    val context = LocalContext.current
    val size = with(LocalDensity.current) { 45.dp.roundToPx() }
    val isPreview = LocalInspectionMode.current
    var bitmap by remember(url, size) { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(context, url, size, isPreview) {
        if (isPreview || url.isBlank()) {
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
            requests.asBitmap().load(url).fitCenter().into(target)
            onDispose { requests.clear(target) }
        }
    }

    val artwork = bitmap
    if (artwork == null) {
        Image(painterResource(R.drawable.ic_placeholder), null, Modifier.size(45.dp))
    } else {
        Image(artwork.asImageBitmap(), null, Modifier.size(45.dp))
    }
}

private fun formatDuration(millis: Long): String {
    val totalSeconds = millis / 1000
    return String.format("%d:%02d", totalSeconds / 60, totalSeconds % 60)
}



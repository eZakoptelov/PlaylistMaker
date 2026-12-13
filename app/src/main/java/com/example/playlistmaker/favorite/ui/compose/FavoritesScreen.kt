package com.example.playlistmaker.favorite.ui.compose

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.playlistmaker.R
import com.example.playlistmaker.favorite.ui.viewModel.FavoritesState
import com.example.playlistmaker.search.domain.model.TrackItem
import com.example.playlistmaker.ui.components.MediaEmptyState
import com.example.playlistmaker.ui.components.TrackRow

@Composable
fun FavoritesScreen(state: FavoritesState, onTrackClick: (TrackItem) -> Unit) {
    when (state) {
        FavoritesState.Empty -> MediaEmptyState(R.string.Your_library_is_empty, 106.dp)
        is FavoritesState.Content -> LazyColumn(Modifier.fillMaxSize()) {
            items(state.tracks) { track ->
                TrackRow(track) { onTrackClick(track) }
            }
        }
    }
}

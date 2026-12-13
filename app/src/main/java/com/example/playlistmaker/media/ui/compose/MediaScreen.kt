package com.example.playlistmaker.media.ui.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.playlistmaker.R
import com.example.playlistmaker.favorite.ui.compose.FavoritesScreen
import com.example.playlistmaker.favorite.ui.viewModel.FavoritesState
import com.example.playlistmaker.playlists.domain.model.Playlist
import com.example.playlistmaker.playlists.ui.compose.PlaylistsScreen
import com.example.playlistmaker.search.domain.model.TrackItem
import kotlinx.coroutines.launch

@Composable
fun MediaScreen(
    favorites: FavoritesState,
    playlists: List<Playlist>,
    onTrackClick: (TrackItem) -> Unit,
    onNewPlaylistClick: () -> Unit,
    onPlaylistClick: (Long) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.colorScheme
    val titles = listOf(R.string.tab_favorites, R.string.tab_playlists)

    Column(Modifier.fillMaxSize().background(colors.background)) {
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            titles.forEachIndexed { index, title ->
                val selected = pagerState.currentPage == index
                Box(
                    modifier = Modifier.weight(1f).height(48.dp).selectable(
                        selected = selected,
                        role = Role.Tab,
                        onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(title),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onBackground,
                    )
                    if (selected) {
                        Box(
                            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                                .height(2.dp).background(colors.onBackground),
                        )
                    }
                }
            }
        }
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f),
        ) { page ->
            when (page) {
                0 -> FavoritesScreen(favorites, onTrackClick)
                1 -> PlaylistsScreen(playlists, onNewPlaylistClick, onPlaylistClick)
            }
        }
    }
}


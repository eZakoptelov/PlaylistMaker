package com.example.playlistmaker.main.ui.compose

import android.content.IntentFilter
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.playlistmaker.R
import com.example.playlistmaker.favorite.ui.viewModel.FavoritesState
import com.example.playlistmaker.favorite.ui.viewModel.FavoritesTrackViewModel
import com.example.playlistmaker.main.ui.activity.MainActivity
import com.example.playlistmaker.media.ui.compose.MediaScreen
import com.example.playlistmaker.player.ui.compose.PlayerRoute
import com.example.playlistmaker.player.ui.compose.PlayerServiceEffect
import com.example.playlistmaker.player.ui.viewmodel.PlayerViewModel
import com.example.playlistmaker.playlists.ui.compose.NewPlaylistScreen
import com.example.playlistmaker.playlists.ui.compose.PlaylistScreen
import com.example.playlistmaker.playlists.ui.viewmodel.NewPlaylistViewModel
import com.example.playlistmaker.playlists.ui.viewmodel.PlaylistViewModel
import com.example.playlistmaker.playlists.ui.viewmodel.PlaylistsViewModel
import com.example.playlistmaker.search.domain.model.TrackItem
import com.example.playlistmaker.search.ui.compose.SearchScreen
import com.example.playlistmaker.search.ui.viewmodel.SearchViewModel
import com.example.playlistmaker.settings.ui.compose.SettingsScreen
import com.example.playlistmaker.settings.ui.viewmodel.SettingsViewModel
import com.example.playlistmaker.ui.theme.PlaylistMakerTheme
import com.example.playlistmaker.utils.NetworkUtils
import com.example.playlistmaker.utils.receiver.NetworkChangeReceiver
import org.koin.core.context.GlobalContext

private enum class BottomDestination(val route: String, val title: Int, val icon: Int) {
    Search(SEARCH, R.string.search, R.drawable.ic_search_day_2),
    Media(MEDIA, R.string.Mediateka, R.drawable.ic_media_day),
    Settings(SETTINGS, R.string.settings, R.drawable.ic_settings_day),
}

@Composable
fun PlaylistMakerApp(activity: MainActivity) {
    val navController = rememberNavController()
    val entry by navController.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val keyboardVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val showBottomBar = BottomDestination.entries.any { it.route == route } && !keyboardVisible

    // Keep the existing service connection while creating a playlist from the player.
    val playerEntry = when (route) {
        PLAYER -> entry
        NEW_PLAYLIST -> navController.previousBackStackEntry?.takeIf {
            it.destination.route == PLAYER
        }
        else -> null
    }
    if (playerEntry != null) {
        val track by playerEntry.savedStateHandle.getStateFlow<TrackItem?>(TRACK_KEY, null)
            .collectAsState()
        val viewModel = destinationViewModel<PlayerViewModel>(playerEntry)
        track?.let { PlayerServiceEffect(activity, it, viewModel) }
    }

    PlaylistMakerTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize().systemBarsPadding().imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showBottomBar) {
                    PlaylistBottomBar(route) { destination ->
                        navController.navigate(destination) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                }
            },
        ) { padding ->
            PlaylistNavHost(navController, Modifier.padding(padding), activity)
        }
    }
}

@Composable
private fun PlaylistBottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    BottomAppBar(
        modifier = Modifier.height(56.dp).selectableGroup(),
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp,
        contentPadding = PaddingValues(0.dp),
        windowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        BottomDestination.entries.forEach { destination ->
            val selected = currentRoute == destination.route
            val color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onBackground
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().selectable(
                    selected = selected,
                    role = Role.Tab,
                    onClick = { if (!selected) onNavigate(destination.route) },
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(painterResource(destination.icon), null, Modifier.size(24.dp), tint = color)
                Text(
                    text = stringResource(destination.title),
                    style = MaterialTheme.typography.labelMedium,
                    color = color,
                )
            }
        }
    }
}

@Composable
private fun PlaylistNavHost(
    navController: NavHostController,
    modifier: Modifier,
    activity: MainActivity,
) {
    NavHost(
        navController = navController,
        startDestination = MEDIA,
        modifier = modifier,
        enterTransition = { EnterTransition.None },
        exitTransition = { ExitTransition.None },
        popEnterTransition = { EnterTransition.None },
        popExitTransition = { ExitTransition.None },
    ) {
        composable(SEARCH) { entry ->
            NetworkReceiverEffect(entry)
            SearchScreen(
                viewModel = destinationViewModel<SearchViewModel>(entry),
                onTrackClick = navController::openPlayer,
            )
        }
        composable(MEDIA) { entry ->
            val favoritesViewModel = destinationViewModel<FavoritesTrackViewModel>(entry)
            val playlistsViewModel = destinationViewModel<PlaylistsViewModel>(entry)
            val favorites by favoritesViewModel.state.observeAsState(FavoritesState.Empty)
            val playlists by playlistsViewModel.playlistsState.observeAsState(emptyList())
            MediaScreen(
                favorites = favorites,
                playlists = playlists,
                onTrackClick = navController::openPlayer,
                onNewPlaylistClick = { navController.navigate("newPlaylist/0") },
                onPlaylistClick = { navController.navigate("playlist/$it") },
            )
        }
        composable(SETTINGS) { entry ->
            SettingsScreen(
                viewModel = destinationViewModel<SettingsViewModel>(entry),
                onBack = { activity.onBackPressedDispatcher.onBackPressed() },
            )
        }
        composable(PLAYER, arguments = listOf(navArgument("trackId") { type = NavType.LongType })) { entry ->
            NetworkReceiverEffect(entry)
            val track by entry.savedStateHandle.getStateFlow<TrackItem?>(TRACK_KEY, null).collectAsState()
            val viewModel = destinationViewModel<PlayerViewModel>(entry)
            val currentTrack = track
            if (currentTrack != null) {
                PlayerRoute(
                    track = currentTrack,
                    viewModel = viewModel,
                    lifecycleOwner = entry,
                    onBack = { navController.popBackStack() },
                    onNewPlaylist = { navController.navigate("newPlaylist/0") },
                )
            } else {
                Text(stringResource(R.string.track_load_error))
            }
        }
        composable(NEW_PLAYLIST, arguments = listOf(navArgument(PLAYLIST_ID) { type = NavType.LongType })) { entry ->
            val playlistId = requireNotNull(entry.arguments).getLong(PLAYLIST_ID)
            NewPlaylistScreen(
                viewModel = destinationViewModel<NewPlaylistViewModel>(entry),
                playlistId = playlistId,
                onBack = { navController.popBackStack() },
            )
        }
        composable(PLAYLIST, arguments = listOf(navArgument(PLAYLIST_ID) { type = NavType.LongType })) { entry ->
            val playlistId = requireNotNull(entry.arguments).getLong(PLAYLIST_ID)
            val viewModel = destinationViewModel<PlaylistViewModel>(entry)
            DisposableEffect(entry, viewModel, playlistId) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) viewModel.loadPlaylistDetails(playlistId)
                }
                entry.lifecycle.addObserver(observer)
                onDispose { entry.lifecycle.removeObserver(observer) }
            }
            PlaylistScreen(
                viewModel = viewModel,
                playlistId = playlistId,
                onBack = { navController.popBackStack() },
                onTrackClick = navController::openPlayer,
                onEdit = { navController.navigate("newPlaylist/$playlistId") },
            )
        }
    }
}

private fun NavHostController.openPlayer(track: TrackItem) {
    navigate("player/${track.trackId}") { launchSingleTop = true }
    // Search results are not all stored in Room. Keep the existing Parcelable in saved state.
    currentBackStackEntry?.savedStateHandle?.set(TRACK_KEY, track)
}

@Composable
private inline fun <reified T : ViewModel> destinationViewModel(entry: NavBackStackEntry): T =
    remember(entry) {
        val factory = object : ViewModelProvider.Factory {
            override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
                return modelClass.cast(GlobalContext.get().get<T>())
                    ?: error("Cannot create ${modelClass.name}")
            }
        }
        ViewModelProvider(entry, factory)[T::class.java]
    }

@Composable
private fun NetworkReceiverEffect(entry: NavBackStackEntry) {
    val context = LocalContext.current
    DisposableEffect(entry, context) {
        val receiver = NetworkChangeReceiver { NetworkUtils.isInternetAvailable(it) }
        var registered = false
        fun unregister() {
            if (registered) {
                context.unregisterReceiver(receiver)
                registered = false
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> if (!registered) {
                    ContextCompat.registerReceiver(
                        context, receiver,
                        IntentFilter(NetworkChangeReceiver.ACTION_CONNECTIVITY_CHANGE),
                        ContextCompat.RECEIVER_NOT_EXPORTED,
                    )
                    registered = true
                }
                Lifecycle.Event.ON_PAUSE -> unregister()
                else -> Unit
            }
        }
        entry.lifecycle.addObserver(observer)
        onDispose {
            entry.lifecycle.removeObserver(observer)
            unregister()
        }
    }
}
private const val SEARCH = "search"
private const val MEDIA = "media"
private const val SETTINGS = "settings"
private const val PLAYER = "player/{trackId}"
private const val PLAYLIST = "playlist/{playlistId}"
private const val NEW_PLAYLIST = "newPlaylist/{playlistId}"
private const val TRACK_KEY = "track"
private const val PLAYLIST_ID = "playlistId"
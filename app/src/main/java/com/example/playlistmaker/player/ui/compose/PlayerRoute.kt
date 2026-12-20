package com.example.playlistmaker.player.ui.compose

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Observer
import androidx.lifecycle.LifecycleOwner
import com.example.playlistmaker.main.ui.activity.MainActivity
import com.example.playlistmaker.player.service.PlayerService
import com.example.playlistmaker.player.ui.viewmodel.PlayerUiState
import com.example.playlistmaker.player.ui.viewmodel.PlayerViewModel
import com.example.playlistmaker.search.domain.model.TrackItem

@Composable
fun PlayerRoute(
    track: TrackItem,
    viewModel: PlayerViewModel,
    lifecycleOwner: LifecycleOwner,
    onBack: () -> Unit,
    onNewPlaylist: () -> Unit,
) {
    val context = LocalContext.current
    var showPlaylists by remember { mutableStateOf(false) }
    var notificationPermissionRequested by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (!granted) {
            Toast.makeText(context, "Разрешите уведомления, чтобы видеть трек в системной шторке", Toast.LENGTH_LONG).show()
        }
    }

    DisposableEffect(viewModel, lifecycleOwner, context) {
        val errorObserver = Observer<PlayerUiState> { state ->
            if (!state.error.isNullOrBlank()) {
                Toast.makeText(context, state.error, Toast.LENGTH_LONG).show()
            }
        }

        val statusObserver = Observer<String> { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            if (message.startsWith("Добавлено")) showPlaylists = false
        }
        viewModel.state.observe(lifecycleOwner, errorObserver)
        viewModel.addTrackStatus.observe(lifecycleOwner, statusObserver)
        onDispose {
            viewModel.state.removeObserver(errorObserver)
            viewModel.addTrackStatus.removeObserver(statusObserver)
        }
    }

    PlayerScreen(
        track = track,
        viewModel = viewModel,
        showPlaylists = showPlaylists,
        onBack = onBack,
        onPlayPause = {
            if (viewModel.state.value?.isPlaying == true) {
                viewModel.pause()
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !notificationPermissionRequested &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermissionRequested = true
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                viewModel.play()
            }
        },
        onShowPlaylists = {
            viewModel.loadPlaylists()
            showPlaylists = true
        },
        onDismissPlaylists = { showPlaylists = false },
        onNewPlaylist = {
            showPlaylists = false
            onNewPlaylist()
        },
    )
}

@Composable
fun PlayerServiceEffect(activity: MainActivity, track: TrackItem, viewModel: PlayerViewModel) {
    DisposableEffect(activity, viewModel, track.trackId) {
        viewModel.loadTrack(track)
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service as? PlayerService.LocalBinder ?: return
                viewModel.attachPlayerService(binder.getService())
                if (activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                    viewModel.onAppForegrounded()
                } else {
                    viewModel.onAppBackgrounded()
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                viewModel.detachPlayerService()
            }
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onAppForegrounded()
                Lifecycle.Event.ON_STOP -> if (!activity.isFinishing && !activity.isChangingConfigurations) {
                    viewModel.onAppBackgrounded()
                }
                else -> Unit
            }
        }
        val bound = track.previewUrl?.let { url ->
            val intent = Intent(activity, PlayerService::class.java).apply {
                putExtra(PlayerService.EXTRA_TRACK_ID, track.trackId)
                putExtra(PlayerService.EXTRA_TRACK_URL, url)
                putExtra(PlayerService.EXTRA_ARTIST_NAME, track.artistName)
                putExtra(PlayerService.EXTRA_TRACK_NAME, track.trackName)
                putExtra(PlayerService.EXTRA_TRACK_DURATION, track.trackTimeMillis)
            }
            activity.bindService(intent, connection, Context.BIND_AUTO_CREATE)
        } ?: false
        activity.lifecycle.addObserver(observer)
        onDispose {
            activity.lifecycle.removeObserver(observer)
            if (!activity.isChangingConfigurations) viewModel.stop()
            viewModel.detachPlayerService()
            if (bound) activity.unbindService(connection)
        }
    }
}

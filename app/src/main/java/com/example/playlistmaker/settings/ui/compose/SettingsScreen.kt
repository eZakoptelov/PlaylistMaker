package com.example.playlistmaker.settings.ui.compose

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.playlistmaker.R
import com.example.playlistmaker.settings.ui.viewmodel.SettingsUiIntent
import com.example.playlistmaker.settings.ui.viewmodel.SettingsUiState
import com.example.playlistmaker.settings.ui.viewmodel.SettingsViewModel
import com.example.playlistmaker.ui.theme.Grey
import com.example.playlistmaker.ui.theme.LightGrey

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit,
) {
    val state by viewModel.state.observeAsState()
    val context = LocalContext.current

    LaunchedEffect(state) {
        when (val currentState = state) {
            is SettingsUiState.LaunchIntent -> {
                viewModel.onActionHandled()
                val intent = if (currentState.intent.action == Intent.ACTION_SEND) {
                    Intent.createChooser(currentState.intent, null)
                } else {
                    currentState.intent
                }
                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.error_open_app, Toast.LENGTH_SHORT).show()
                }
            }
            SettingsUiState.FinishActivity -> {
                viewModel.onActionHandled()
                onBack()
            }
            else -> Unit
        }
    }

    SettingsContent(
        isDark = (state as? SettingsUiState.Content)?.isDark ?: isSystemInDarkTheme(),
        onAction = viewModel::processInput,
    )
}

@Composable
private fun SettingsContent(
    isDark: Boolean,
    onAction: (SettingsUiIntent) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
    ) {
        Text(
            text = stringResource(R.string.settings),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 40.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 61.dp)
                .padding(start = 16.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.dark_theme_settings),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f),
            )
            Switch(
                checked = isDark,
                onCheckedChange = { onAction(SettingsUiIntent.ThemeToggled(it)) },
                colors = SwitchDefaults.colors(
                    uncheckedThumbColor = Grey,
                    uncheckedTrackColor = LightGrey,
                    uncheckedBorderColor = Color.Transparent,
                ),
            )
        }
        SettingsRow(R.string.share_the_app, R.drawable.ic_mode_24) {
            onAction(SettingsUiIntent.ShareAppClicked)
        }
        SettingsRow(R.string.write_to_support, R.drawable.ic_support_24) {
            onAction(SettingsUiIntent.SupportClicked)
        }
        SettingsRow(R.string.user_agreement, R.drawable.light_mode3_24) {
            onAction(SettingsUiIntent.AgreementClicked)
        }
    }
}

@Composable
private fun SettingsRow(
    textRes: Int,
    iconRes: Int,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 61.dp)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(textRes),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f),
        )
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.Unspecified,
        )
    }
}


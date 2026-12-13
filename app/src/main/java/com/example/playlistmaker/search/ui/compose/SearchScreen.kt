package com.example.playlistmaker.search.ui.compose

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.playlistmaker.R
import com.example.playlistmaker.search.domain.model.TrackItem
import com.example.playlistmaker.search.ui.viewmodel.SearchUiState
import com.example.playlistmaker.search.ui.viewmodel.SearchViewModel
import com.example.playlistmaker.ui.components.TrackRow
import com.example.playlistmaker.ui.theme.Black
import com.example.playlistmaker.ui.theme.Grey
import com.example.playlistmaker.ui.theme.LightBlack
import com.example.playlistmaker.ui.theme.LightGrey
import com.example.playlistmaker.ui.theme.YsText
import com.example.playlistmaker.utils.Constants
import com.example.playlistmaker.utils.debounce

@Composable
fun SearchScreen(viewModel: SearchViewModel, onTrackClick: (TrackItem) -> Unit) {
    val state by viewModel.uiState.observeAsState(SearchUiState.Idle)
    var query by rememberSaveable { mutableStateOf("") }
    var isFocused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val openTrack by rememberUpdatedState(onTrackClick)
    val clickTrack = remember(viewModel, scope) {
        debounce<TrackItem>(Constants.CLICK_DEBOUNCE_DELAY, scope, false) { track ->
            viewModel.addToHistory(track)
            openTrack(track)
        }
    }

    LaunchedEffect(state) {
        when (val current = state) {
            is SearchUiState.Success -> {
                val first = current.tracks.firstOrNull()
                if (first == null) focusManager.clearFocus()
                else viewModel.addToHistory(first)
            }
            is SearchUiState.Error -> {
                Toast.makeText(context, current.message, Toast.LENGTH_SHORT).show()
                focusManager.clearFocus()
            }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxWidth().height(56.dp).padding(start = 16.dp, top = 10.dp)) {
            Text(stringResource(R.string.input_hint), style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground)
        }
        SearchField(
            query = query,
            onQueryChange = { value ->
                query = value
                if (value.isBlank()) viewModel.getInitialHistory()
                else viewModel.searchDebounce(value.trim())
            },
            onFocusChange = { focused ->
                isFocused = focused
                if (focused && query.isBlank()) viewModel.getInitialHistory()
            },
            onClear = {
                query = ""
                keyboard?.hide()
                viewModel.getInitialHistory()
            },
            onDone = {
                if (query.isBlank()) viewModel.getInitialHistory()
                else {
                    viewModel.searchImmediately(query.trim())
                    keyboard?.hide()
                }
            },
        )

        when (val current = state) {
            SearchUiState.Idle -> Unit
            SearchUiState.Loading -> Box(
                Modifier.fillMaxWidth().padding(top = 140.dp),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator(Modifier.size(44.dp)) }
            is SearchUiState.Success -> {
                if (current.tracks.isEmpty()) {
                    SearchMessage(isError = false, onRetry = {})
                } else {
                    LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                        items(current.tracks) { track -> TrackRow(track) { clickTrack(track) } }
                    }
                }
            }
            is SearchUiState.Error -> SearchMessage(isError = true, onRetry = {
                if (query.isNotBlank()) viewModel.searchImmediately(query.trim())
                else Toast.makeText(context, R.string.empty_search_query, Toast.LENGTH_SHORT).show()
            })
            is SearchUiState.History -> if (isFocused && current.history.isNotEmpty()) {
                LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
                    item {
                        Box(Modifier.fillMaxWidth().height(52.dp).padding(top = 18.dp),
                            contentAlignment = Alignment.TopCenter) {
                            Text(stringResource(R.string.You_were_looking_for),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                    items(current.history) { track -> TrackRow(track) { clickTrack(track) } }
                    item {
                        Box(Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 16.dp),
                            contentAlignment = Alignment.Center) {
                            SearchButton(stringResource(R.string.Clear_the_history), 148.dp) {
                                viewModel.clearHistory()
                                Toast.makeText(context, R.string.history_cleared, Toast.LENGTH_SHORT).show()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onClear: () -> Unit,
    onDone: () -> Unit,
) {
    val hintColor = if (isSystemInDarkTheme()) LightBlack else Grey
    val textStyle = TextStyle(fontFamily = YsText, fontSize = 16.sp, color = Black)
    Box(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center) {
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth().height(36.dp).onFocusChanged {
                onFocusChange(it.isFocused)
            },
            singleLine = true,
            textStyle = textStyle,
            cursorBrush = SolidColor(Black),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp))
                        .background(LightGrey).padding(start = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Image(painterResource(R.drawable.ic_search), contentDescription = null)
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) Text(stringResource(R.string.input_hint),
                            style = textStyle.copy(color = hintColor))
                        innerTextField()
                    }
                    if (query.isNotBlank()) {
                        Box(Modifier.width(40.dp).height(36.dp).clickable(role = Role.Button, onClick = onClear),
                            contentAlignment = Alignment.Center) {
                            Image(painterResource(R.drawable.ic_search_clear_16),
                                contentDescription = stringResource(R.string.cancel))
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun SearchMessage(isError: Boolean, onRetry: () -> Unit) {
    val dark = isSystemInDarkTheme()
    val image = if (isError) {
        R.drawable.no_connection
    } else {
        if (dark) R.drawable.errors_night else R.drawable.errors_day
    }
    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item {
            Image(painterResource(image), contentDescription = null,
                modifier = Modifier.padding(top = if (isError) 126.dp else 102.dp).size(120.dp))
            Text(
                text = stringResource(if (isError) R.string.error_connection else R.string.nothing_was_found),
                modifier = Modifier.padding(top = 16.dp, start = 24.dp, end = 24.dp)
                    .padding(vertical = if (isError) 16.dp else 0.dp),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            if (isError) {
                Box(Modifier.padding(top = 24.dp, bottom = 24.dp)) {
                    SearchButton(stringResource(R.string.update), 91.dp, onRetry)
                }
            }
        }
    }
}

@Composable
private fun SearchButton(text: String, width: Dp, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = Modifier.width(width).height(36.dp).clip(RoundedCornerShape(54.dp))
            .background(colors.onBackground).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = colors.background)
    }
}

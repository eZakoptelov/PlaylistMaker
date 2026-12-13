package com.example.playlistmaker.playlists.ui.compose

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Environment
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.exifinterface.media.ExifInterface
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.example.playlistmaker.R
import com.example.playlistmaker.playlists.ui.viewmodel.NewPlaylistViewModel
import com.example.playlistmaker.ui.theme.Blue
import com.example.playlistmaker.ui.theme.Grey
import com.example.playlistmaker.ui.theme.White
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.platform.LocalResources
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NewPlaylistScreen(
    viewModel: NewPlaylistViewModel,
    playlistId: Long,
    onBack: () -> Unit,
) {
    val resources = LocalResources.current
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val navigateBack by rememberUpdatedState(onBack)
    val isEditMode = playlistId > 0L
    var name by rememberSaveable(playlistId) { mutableStateOf("") }
    var description by rememberSaveable(playlistId) { mutableStateOf("") }
    var coverPath by rememberSaveable(playlistId) { mutableStateOf<String?>(null) }
    var isLoaded by rememberSaveable(playlistId) { mutableStateOf(!isEditMode) }
    var showExitDialog by rememberSaveable(playlistId) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var isSavingImage by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel, playlistId) {
        coroutineScope {
            launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.playlistCreated.collect { createdName ->
                    isSaving = false
                    if (createdName.isNotEmpty()) {
                        Toast.makeText(
                            context,
                            resources.getString(R.string.playlist_created, createdName),
                            Toast.LENGTH_SHORT
                        ).show()
                        navigateBack()
                    } else {
                        Toast.makeText(context, R.string.playlist_create_error, Toast.LENGTH_SHORT).show()
                    }
                }
            }
            launch(start = CoroutineStart.UNDISPATCHED) {
                viewModel.playlistUpdated.collect { success ->
                    isSaving = false
                    val message = if (success) R.string.playlist_update_success else R.string.playlist_update_error
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                    if (success) navigateBack()
                }
            }
            if (isEditMode && !isLoaded) {
                launch(start = CoroutineStart.UNDISPATCHED) {
                    viewModel.playlistLoaded.collect { playlist ->
                        if (playlist.id == playlistId) {
                            name = playlist.name
                            description = playlist.description
                            coverPath = playlist.coverPath
                            isLoaded = true
                        }
                    }
                }
                viewModel.loadPlaylist(playlistId)
            }
        }
    }

    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            isSavingImage = true
            scope.launch {
                try {
                    val path = saveImageToPrivateStorage(context.applicationContext, uri)
                    if (path != null) {
                        coverPath = path
                    } else {
                        Toast.makeText(context, R.string.image_load_error, Toast.LENGTH_SHORT).show()
                    }
                } finally {
                    isSavingImage = false
                }
            }
        }
    }

    val handleBack: () -> Unit = {
        focusManager.clearFocus()
        if (!isEditMode && (name.isNotBlank() || description.isNotBlank() || !coverPath.isNullOrBlank() || isSavingImage)) {
            showExitDialog = true
        } else {
            navigateBack()
        }
    }
    BackHandler(onBack = handleBack)

    NewPlaylistContent(
        name = name,
        description = description,
        coverPath = coverPath,
        isEditMode = isEditMode,
        canEdit = isLoaded && !isSaving,
        canPickCover = isLoaded && !isSaving && !isSavingImage,
        canSave = isLoaded && name.isNotBlank() && !isSaving && !isSavingImage,
        onNameChange = { name = it },
        onDescriptionChange = { description = it },
        onPickCover = {
            focusManager.clearFocus()
            pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        },
        onBack = handleBack,
        onSave = {
            isSaving = true
            focusManager.clearFocus()
            if (isEditMode) {
                viewModel.updatePlaylist(playlistId, name.trim(), description.trim(), coverPath.orEmpty())
            } else {
                viewModel.createPlaylist(name.trim(), description.trim(), coverPath)
            }
        },
    )

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.exit_dialog_title)) },
            text = { Text(stringResource(R.string.exit_dialog_message)) },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text(stringResource(R.string.exit_dialog_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = { showExitDialog = false; navigateBack() }) {
                    Text(stringResource(R.string.exit_dialog_confirm))
                }
            },
        )
    }
}

@Composable
private fun NewPlaylistContent(
    name: String,
    description: String,
    coverPath: String?,
    isEditMode: Boolean,
    canEdit: Boolean,
    canPickCover: Boolean,
    canSave: Boolean,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onPickCover: () -> Unit,
    onBack: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = Grey,
        unfocusedBorderColor = Grey,
        focusedLabelColor = Grey,
        unfocusedLabelColor = Grey,
        focusedTextColor = colors.onBackground,
        unfocusedTextColor = colors.onBackground,
    )
    val fieldShape = RoundedCornerShape(8.dp)
    val keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done)
    Column(Modifier.fillMaxSize().background(colors.background)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp, top = 4.dp).size(48.dp)) {
                Icon(painterResource(R.drawable.ic_vector_buck_16), stringResource(R.string.back), tint = colors.onBackground)
            }
            Text(
                stringResource(if (isEditMode) R.string.edit_playlist else R.string.new_playlist),
                modifier = Modifier.padding(start = 16.dp),
                style = typography.titleLarge,
                color = colors.onBackground,
            )
        }
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            EditablePlaylistCover(coverPath, canPickCover, onPickCover)
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth(),
                label = { Text(stringResource(R.string.title)) },
                singleLine = true,
                enabled = canEdit,
                keyboardOptions = keyboardOptions,
                textStyle = typography.bodyLarge,
                shape = fieldShape,
                colors = fieldColors,
            )
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp).fillMaxWidth(),
                label = { Text(stringResource(R.string.description)) },
                singleLine = true,
                enabled = canEdit,
                keyboardOptions = keyboardOptions,
                textStyle = typography.bodyLarge,
                shape = fieldShape,
                colors = fieldColors,
            )
        }
        Button(
            onClick = onSave,
            enabled = canSave,
            modifier = Modifier.padding(start = 17.dp, end = 17.dp, bottom = 32.dp).fillMaxWidth().height(44.dp),
            shape = fieldShape,
            colors = ButtonDefaults.buttonColors(
                containerColor = Blue,
                contentColor = White,
                disabledContainerColor = Grey,
                disabledContentColor = White,
            ),
            contentPadding = PaddingValues(0.dp),
        ) {
            Text(
                stringResource(if (isEditMode) R.string.save_playlist else R.string.create),
                style = typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            )
        }
    }
}

@Composable
private fun EditablePlaylistCover(path: String?, enabled: Boolean, onClick: () -> Unit) {
    val context = LocalContext.current
    val density = LocalDensity.current
    BoxWithConstraints(
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 26.dp)
            .fillMaxWidth().height(312.dp).clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val width = with(density) { maxWidth.roundToPx() }.coerceAtLeast(1)
        val height = with(density) { maxHeight.roundToPx() }.coerceAtLeast(1)
        var bitmap by remember(path, width, height) { mutableStateOf<Bitmap?>(null) }
        DisposableEffect(context, path, width, height) {
            if (path.isNullOrBlank()) {
                onDispose { }
            } else {
                val requests = Glide.with(context)
                val target = object : CustomTarget<Bitmap>(width, height) {
                    override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                        bitmap = resource
                    }
                    override fun onLoadCleared(placeholder: Drawable?) {
                        bitmap = null
                    }
                }
                requests.asBitmap().load(File(path)).centerCrop().into(target)
                onDispose { requests.clear(target) }
            }
        }
        val image = bitmap
        if (image != null) {
            Image(image.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Box(
                modifier = Modifier.fillMaxSize().background(White).drawBehind {
                    val strokeWidth = 1.dp.toPx()
                    drawRoundRect(
                        color = Grey,
                        topLeft = Offset(strokeWidth / 2, strokeWidth / 2),
                        size = Size(size.width - strokeWidth, size.height - strokeWidth),
                        cornerRadius = CornerRadius(8.dp.toPx()),
                        style = Stroke(strokeWidth, pathEffect = PathEffect.dashPathEffect(floatArrayOf(30.dp.toPx(), 30.dp.toPx()))),
                    )
                },
                contentAlignment = Alignment.Center,
            ) {
                Image(painterResource(R.drawable.button_playlist), null, Modifier.size(80.dp))
            }
        }
    }
}


private suspend fun saveImageToPrivateStorage(context: Context, uri: Uri): String? {
    return withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val rotation = resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).rotationDegrees
            } ?: return@withContext null
            val bitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            } ?: return@withContext null
            val correctedBitmap = if (rotation != 0) {
                val matrix = Matrix().apply {
                    postRotate(rotation.toFloat())
                }

                Bitmap.createBitmap(
                    bitmap,
                    0,
                    0,
                    bitmap.width,
                    bitmap.height,
                    matrix,
                    true
                ).also {
                    if (it !== bitmap) bitmap.recycle()
                }
            } else {
                bitmap
            }

            val directory = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                "myalbum"
            )

            if (!directory.exists() && !directory.mkdirs()) {
                correctedBitmap.recycle()
                return@withContext null
            }

            val file = File(
                directory,
                "cover_${System.currentTimeMillis()}.jpg"
            )

            val saved = FileOutputStream(file).use { output ->
                correctedBitmap.compress(
                    Bitmap.CompressFormat.JPEG,
                    80,
                    output
                )
            }

            correctedBitmap.recycle()

            if (saved) file.absolutePath else null
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            null
        }
    }
}

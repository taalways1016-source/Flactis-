package com.example.flactis.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.flactis.files.FileCategory
import com.example.flactis.files.ManagedFileItem
import com.example.flactis.ui.FlactisViewModel
import com.example.flactis.ui.components.FlactisActionButton
import com.example.flactis.ui.components.GlassCard
import com.example.flactis.ui.components.SectionHeader
import com.example.ui.theme.LocalFlactisTokens

@Composable
fun MediaFilesScreen(
    viewModel: FlactisViewModel,
    initialTab: Int = 0
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    val spec = LocalFlactisTokens.current.themeSpec

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = spec.surface.copy(alpha = 0.8f),
            contentColor = spec.primary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Music Control") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Files & Gallery") })
        }

        if (selectedTab == 0) {
            MusicTab(viewModel)
        } else {
            FilesGalleryTab(viewModel)
        }
    }
}

@Composable
private fun MusicTab(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val volSnapshot by viewModel.volumeSnapshot.collectAsStateWithLifecycle()

    var searchQuery by remember { mutableStateOf("") }
    var mediaVolume by remember(volSnapshot.mediaCurrent) { mutableStateOf(volSnapshot.mediaCurrent.toFloat()) }
    var feedback by remember { mutableStateOf("") }

    val musicFolderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.setMusicRootTree(uri)
        }
    }

    val filteredTracks = remember(musicState.tracks, searchQuery) {
        if (searchQuery.isBlank()) musicState.tracks
        else musicState.tracks.filter {
            it.title.contains(searchQuery, true) ||
                it.artist.contains(searchQuery, true) ||
                it.album.contains(searchQuery, true)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard(borderColor = spec.primary) {
                SectionHeader(
                    title = musicState.currentTrack?.title ?: "FLACTIS Audio Deck",
                    subtitle = musicState.currentTrack?.let { "${it.artist} • ${it.album}" } ?: musicState.statusText
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { feedback = viewModel.musicManager.previousTrack().second }) {
                        Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = spec.onBackground, modifier = Modifier.size(32.dp))
                    }
                    IconButton(
                        onClick = { feedback = viewModel.musicManager.togglePlayPause().second },
                        modifier = Modifier.testTag("music_play_pause_btn")
                    ) {
                        Icon(
                            if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = "Play or Pause",
                            tint = spec.primary,
                            modifier = Modifier.size(42.dp)
                        )
                    }
                    IconButton(onClick = { feedback = viewModel.musicManager.nextTrack().second }) {
                        Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = spec.onBackground, modifier = Modifier.size(32.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("Media Volume: ${mediaVolume.toInt()} / ${volSnapshot.mediaMax}", style = MaterialTheme.typography.labelSmall)
                Slider(
                    value = mediaVolume,
                    onValueChange = {
                        mediaVolume = it
                        viewModel.systemControlManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, it.toInt())
                    },
                    valueRange = 0f..volSnapshot.mediaMax.toFloat()
                )
                if (feedback.isNotBlank()) {
                    Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FlactisActionButton(
                    text = "Select Music Folder",
                    icon = Icons.Rounded.LibraryMusic,
                    onClick = { musicFolderPicker.launch(null) },
                    modifier = Modifier.weight(1f)
                )
                FlactisActionButton(
                    text = "YT Music",
                    onClick = {
                        feedback = viewModel.musicManager.launchOnlineMusicApp(
                            "com.google.android.apps.youtube.music",
                            "YouTube Music"
                        ).second
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search song, artist, or album...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (filteredTracks.isEmpty()) {
            item {
                GlassCard {
                    Text(
                        "No local tracks loaded yet. Tap 'Select Music Folder' to grant scoped access to your local music directory.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            itemsIndexed(filteredTracks) { idx, track ->
                val actualIndex = musicState.tracks.indexOf(track)
                GlassCard(
                    cornerRadius = 14.dp,
                    onClick = { feedback = viewModel.musicManager.playTrackAt(actualIndex).second }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${track.artist} • ${track.album}", style = MaterialTheme.typography.labelSmall, color = spec.onSurface)
                        }
                        Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${track.title}", tint = spec.primary)
                    }
                }
            }
        }
    }
}

@Composable
private fun FilesGalleryTab(viewModel: FlactisViewModel) {
    val spec = LocalFlactisTokens.current.themeSpec
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val files by viewModel.managedFiles.collectAsStateWithLifecycle()

    var selectedCategory by remember { mutableStateOf(FileCategory.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var pickedGalleryUris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var feedback by remember { mutableStateOf("") }

    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var renameTarget by remember { mutableStateOf<ManagedFileItem?>(null) }
    var renameInput by remember { mutableStateOf("") }
    var deleteTarget by remember { mutableStateOf<ManagedFileItem?>(null) }
    var copySource by remember { mutableStateOf<ManagedFileItem?>(null) }
    var movePending by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.setFilesRootTree(uri)
        }
    }

    val copyDestPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { destUri ->
        val src = copySource
        if (destUri != null && src != null) {
            viewModel.filesManager.persistTreePermission(destUri)
            feedback = viewModel.filesManager.copyOrMoveItem(src.uri, destUri, movePending).second
            viewModel.refreshFiles(selectedCategory)
        }
        copySource = null
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        pickedGalleryUris = uris
        feedback = if (uris.isNotEmpty()) "Selected ${uris.size} media items via Android Photo Picker." else ""
    }

    val filteredFiles = remember(files, searchQuery) {
        if (searchQuery.isBlank()) files
        else files.filter { it.name.contains(searchQuery, true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            GlassCard {
                SectionHeader(
                    title = "Files & Gallery (Scoped Storage)",
                    subtitle = "Zero broad storage permissions: uses Android Photo Picker & Storage Access Framework"
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "Pick Photos/Video",
                        icon = Icons.Rounded.PhotoLibrary,
                        onClick = {
                            photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Select Folder",
                        icon = Icons.Rounded.FolderOpen,
                        onClick = { folderPicker.launch(null) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlactisActionButton(
                        text = "New Folder",
                        icon = Icons.Rounded.CreateNewFolder,
                        enabled = settings.filesTreeUri.isNotBlank(),
                        onClick = { showCreateFolderDialog = true },
                        modifier = Modifier.weight(1f)
                    )
                    FlactisActionButton(
                        text = "Downloads",
                        onClick = { feedback = viewModel.filesManager.openSystemDownloads().second },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (feedback.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(feedback, style = MaterialTheme.typography.bodyMedium, color = spec.primary)
                }
            }
        }

        if (pickedGalleryUris.isNotEmpty()) {
            item {
                SectionHeader(title = "Selected Gallery Media")
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pickedGalleryUris.forEach { uri ->
                        AsyncImage(
                            model = uri,
                            contentDescription = "Gallery thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(92.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { viewModel.filesManager.openFile(uri, "") }
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FileCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = cat
                            if (cat == FileCategory.DOWNLOADS) {
                                feedback = viewModel.filesManager.openSystemDownloads().second
                            } else {
                                viewModel.refreshFiles(cat)
                            }
                        },
                        label = { Text(cat.label) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search files in selected folder...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp)
            )
        }

        if (settings.filesTreeUri.isBlank()) {
            item {
                GlassCard {
                    Text(
                        "Tap 'Select Folder' to authorize a local directory (e.g. Documents or Downloads) for browsing, creating folders, renaming, copying, moving, and deleting files.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        } else {
            items(filteredFiles, key = { it.uri.toString() }) { item ->
                GlassCard(
                    cornerRadius = 14.dp,
                    onClick = {
                        if (!item.isDirectory) {
                            feedback = viewModel.filesManager.openFile(item.uri, item.mimeType).second
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.category == FileCategory.IMAGES && !item.isDirectory) {
                            AsyncImage(
                                model = item.uri,
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Icon(
                                imageVector = when {
                                    item.isDirectory -> Icons.Rounded.Folder
                                    item.category == FileCategory.IMAGES -> Icons.Rounded.Image
                                    else -> Icons.Rounded.Description
                                },
                                contentDescription = null,
                                tint = spec.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                if (item.isDirectory) "Folder" else "${item.sizeBytes / 1024} KB • ${item.category.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = spec.onSurface
                            )
                        }
                        IconButton(onClick = {
                            renameTarget = item
                            renameInput = item.name
                        }) {
                            Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = spec.onSurface)
                        }
                        if (!item.isDirectory) {
                            IconButton(onClick = {
                                copySource = item
                                movePending = false
                                copyDestPicker.launch(null)
                            }) {
                                Icon(Icons.Rounded.FileCopy, contentDescription = "Copy", tint = spec.onSurface)
                            }
                        }
                        IconButton(onClick = { deleteTarget = item }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showCreateFolderDialog) {
        AlertDialog(
            onDismissRequest = { showCreateFolderDialog = false },
            title = { Text("Create New Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val uri = Uri.parse(settings.filesTreeUri)
                    feedback = viewModel.filesManager.createFolder(uri, newFolderName).second
                    newFolderName = ""
                    showCreateFolderDialog = false
                    viewModel.refreshFiles(selectedCategory)
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename File") },
            text = {
                OutlinedTextField(
                    value = renameInput,
                    onValueChange = { renameInput = it },
                    label = { Text("New name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    feedback = viewModel.filesManager.renameItem(target.uri, renameInput).second
                    renameTarget = null
                    viewModel.refreshFiles(selectedCategory)
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("This permanently deletes the selected item from your device storage.") },
            confirmButton = {
                TextButton(onClick = {
                    feedback = viewModel.filesManager.deleteItem(target.uri, target.name).second
                    deleteTarget = null
                    viewModel.refreshFiles(selectedCategory)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

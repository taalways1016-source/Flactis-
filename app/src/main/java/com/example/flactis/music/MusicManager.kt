package com.example.flactis.music

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LocalAudioTrack(
    val uri: Uri,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long
)

data class MusicPlaybackState(
    val tracks: List<LocalAudioTrack> = emptyList(),
    val currentTrackIndex: Int = -1,
    val isPlaying: Boolean = false,
    val statusText: String = "Select a local music folder or control active media apps"
) {
    val currentTrack: LocalAudioTrack?
        get() = tracks.getOrNull(currentTrackIndex)
}

class MusicManager(context: Context) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var mediaPlayer: MediaPlayer? = null

    private val _state = MutableStateFlow(MusicPlaybackState())
    val state: StateFlow<MusicPlaybackState> = _state.asStateFlow()

    fun loadTracksFromTreeUri(treeUriString: String) {
        if (treeUriString.isBlank()) return
        val treeUri = runCatching { Uri.parse(treeUriString) }.getOrNull() ?: return
        val root = DocumentFile.fromTreeUri(appContext, treeUri) ?: return
        val found = mutableListOf<LocalAudioTrack>()
        collectAudioFiles(root, found, depth = 0)
        _state.value = _state.value.copy(
            tracks = found.sortedBy { it.title.lowercase() },
            currentTrackIndex = if (found.isNotEmpty() && _state.value.currentTrackIndex < 0) 0 else _state.value.currentTrackIndex,
            statusText = if (found.isEmpty()) "No audio files found in selected folder." else "Loaded ${found.size} local tracks."
        )
    }

    private fun collectAudioFiles(dir: DocumentFile, out: MutableList<LocalAudioTrack>, depth: Int) {
        if (depth > 3 || out.size >= 250) return
        dir.listFiles().forEach { file ->
            if (file.isDirectory) {
                collectAudioFiles(file, out, depth + 1)
            } else if (file.isFile) {
                val mime = file.type.orEmpty()
                val name = file.name.orEmpty()
                if (mime.startsWith("audio/") || name.endsWith(".mp3", true) ||
                    name.endsWith(".wav", true) || name.endsWith(".m4a", true) ||
                    name.endsWith(".flac", true) || name.endsWith(".ogg", true)
                ) {
                    val meta = extractMetadata(file.uri, name)
                    out += meta
                }
            }
        }
    }

    private fun extractMetadata(uri: Uri, fallbackName: String): LocalAudioTrack {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(appContext, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
                ?: fallbackName.substringBeforeLast('.')
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() } ?: "Unknown Artist"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?.takeIf { it.isNotBlank() } ?: "Local Library"
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            LocalAudioTrack(uri, title, artist, album, dur)
        } catch (_: Exception) {
            LocalAudioTrack(uri, fallbackName.substringBeforeLast('.'), "Unknown Artist", "Local Library", 0L)
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun playTrackAt(index: Int): Pair<Boolean, String> {
        val tracks = _state.value.tracks
        val track = tracks.getOrNull(index) ?: return false to "No track selected."
        return runCatching {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setDataSource(appContext, track.uri)
                prepare()
                start()
                setOnCompletionListener {
                    nextTrack()
                }
            }
            _state.value = _state.value.copy(
                currentTrackIndex = index,
                isPlaying = true,
                statusText = "Playing ${track.title}"
            )
            true to "Playing ${track.title} by ${track.artist}."
        }.getOrElse {
            false to "Unable to play ${track.title}."
        }
    }

    fun searchAndPlay(query: String): Pair<Boolean, String> {
        val q = query.trim().lowercase()
        val idx = _state.value.tracks.indexOfFirst {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.album.lowercase().contains(q)
        }
        return if (idx >= 0) {
            playTrackAt(idx)
        } else {
            // Dispatch system media search or open supported music app
            val intent = Intent("android.media.action.MEDIA_PLAY_FROM_SEARCH").apply {
                putExtra(android.app.SearchManager.QUERY, query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { appContext.startActivity(intent) }.isSuccess) {
                true to "Searching \"$query\" in your installed music app."
            } else {
                false to "No local track matching \"$query\" found. Select your music folder in Music Library."
            }
        }
    }

    fun togglePlayPause(): Pair<Boolean, String> {
        val player = mediaPlayer
        if (player != null) {
            return if (player.isPlaying) {
                player.pause()
                _state.value = _state.value.copy(isPlaying = false, statusText = "Paused")
                true to "Music paused."
            } else {
                player.start()
                _state.value = _state.value.copy(isPlaying = true, statusText = "Playing")
                true to "Music resumed."
            }
        }
        if (_state.value.tracks.isNotEmpty()) {
            val idx = _state.value.currentTrackIndex.coerceAtLeast(0)
            return playTrackAt(idx)
        }
        return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, "Toggled active media playback.")
    }

    fun pause(): Pair<Boolean, String> {
        val player = mediaPlayer
        if (player != null && player.isPlaying) {
            player.pause()
            _state.value = _state.value.copy(isPlaying = false, statusText = "Paused")
            return true to "Music paused."
        }
        return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE, "Sent pause command to active media session.")
    }

    fun nextTrack(): Pair<Boolean, String> {
        val tracks = _state.value.tracks
        if (tracks.isNotEmpty() && mediaPlayer != null) {
            val nextIdx = (_state.value.currentTrackIndex + 1) % tracks.size
            return playTrackAt(nextIdx)
        }
        return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Skipped to next track.")
    }

    fun previousTrack(): Pair<Boolean, String> {
        val tracks = _state.value.tracks
        if (tracks.isNotEmpty() && mediaPlayer != null) {
            val prevIdx = if (_state.value.currentTrackIndex <= 0) tracks.lastIndex else _state.value.currentTrackIndex - 1
            return playTrackAt(prevIdx)
        }
        return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Returned to previous track.")
    }

    fun dispatchMediaKey(keyCode: Int, successMsg: String): Pair<Boolean, String> {
        val audio = audioManager ?: return false to "Audio service unavailable."
        val eventTime = SystemClock.uptimeMillis()
        audio.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0))
        audio.dispatchMediaKeyEvent(KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0))
        return true to successMsg
    }

    fun launchOnlineMusicApp(packageName: String, label: String): Pair<Boolean, String> {
        val launch = appContext.packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        } ?: return false to "$label is not installed."
        return runCatching {
            appContext.startActivity(launch)
            true to "Opened $label."
        }.getOrElse { false to "Could not open $label." }
    }

    fun release() {
        mediaPlayer?.release()
        mediaPlayer = null
    }
}

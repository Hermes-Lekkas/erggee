package com.example

import android.app.Application
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.MediaPlayer
import android.media.MediaMetadataRetriever
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.IBinder
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.isActive
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class SongSortOrder {
    NAME,
    SIZE,
    DATE
}

data class Song(
    val id: String,
    val title: String,
    val artist: String,
    val coverUrl: String,
    val streamUrl: String,
    val sizeInMb: Double,
    val dateAddedEpochMs: Long,
    val duration: String,
    val isOffline: Boolean = true
) {
    val formattedSize: String
        get() = String.format(Locale.getDefault(), "%.1f MB", sizeInMb)

    val formattedDate: String
        get() {
            val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            return sdf.format(Date(dateAddedEpochMs))
        }
}

enum class DynamicIslandPlacement {
    AUTOMATIC_CAMERA_CUTOUT,
    CENTER_BELOW_NOTCH,
    STATUS_BAR_OVERLAP,
    FLOATING_BOTTOM
}

data class MusicUiState(
    val originalSongs: List<Song> = emptyList(),
    val sortedSongs: List<Song> = emptyList(),
    val currentSong: Song? = null,
    val isPlaying: Boolean = false,
    val isExpanded: Boolean = false,
    val highQualityEnabled: Boolean = true,
    val offlinePlaybackEnabled: Boolean = true,
    val sortOrder: SongSortOrder = SongSortOrder.NAME,
    val permissionGranted: Boolean = false,
    val isLoading: Boolean = false,
    val scanAttempted: Boolean = false,
    val dynamicIslandEnabled: Boolean = true,
    val isOverlayGranted: Boolean = false,
    val dynamicIslandPlacement: DynamicIslandPlacement = DynamicIslandPlacement.AUTOMATIC_CAMERA_CUTOUT,
    val dynamicIslandOffset: Float = 0f,
    val dynamicIslandOffsetX: Float = 0f,
    val dynamicIslandWidthPercent: Float = 100f,
    val dynamicIslandHeightPercent: Float = 100f,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L
)

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(MusicUiState())
    val uiState: StateFlow<MusicUiState> = _uiState.asStateFlow()

    private var playbackService: MusicPlaybackService? = null
    private var isBound = false
    private var serviceJob: Job? = null

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicPlaybackService.LocalBinder
            playbackService = binder.getService()
            isBound = true
            serviceJob?.cancel()
            serviceJob = viewModelScope.launch {
                binder.getService().serviceState.collect { sState ->
                    _uiState.update { ui ->
                        ui.copy(
                            currentSong = sState.currentSong,
                            isPlaying = sState.isPlaying,
                            currentPositionMs = sState.currentPositionMs,
                            durationMs = sState.durationMs
                        )
                    }
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            playbackService = null
            isBound = false
            serviceJob?.cancel()
        }
    }

    init {
        loadPrefs()
        checkPermissionAndScan(false)
        checkOverlayPermission()
        val context = getApplication<Application>().applicationContext
        val intent = Intent(context, MusicPlaybackService::class.java)
        try {
            context.startService(intent)
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun checkOverlayPermission() {
        val context = getApplication<Application>().applicationContext
        val isGranted = android.provider.Settings.canDrawOverlays(context)
        _uiState.update { it.copy(isOverlayGranted = isGranted) }
        
        if (isGranted && _uiState.value.dynamicIslandEnabled) {
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            context.startService(intent)
        } else {
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            context.stopService(intent)
        }
    }

    fun checkPermissionAndScan(forceDeepScan: Boolean = false) {
        val context = getApplication<Application>().applicationContext
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_MEDIA_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }

        _uiState.update { it.copy(permissionGranted = hasPermission) }

        if (hasPermission) {
            scanSongs(forceDeepScan)
        }
    }

    fun onPermissionResult(granted: Boolean) {
        _uiState.update { it.copy(permissionGranted = granted) }
        if (granted) {
            scanSongs(true)
        } else {
            _uiState.update { it.copy(scanAttempted = true, isLoading = false) }
        }
    }

    fun scanSongs(forceDeepScan: Boolean) {
        _uiState.update { it.copy(isLoading = true, scanAttempted = true) }
        viewModelScope.launch {
            val songs = queryAudioFiles(forceDeepScan)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    originalSongs = songs,
                    sortedSongs = sortSongs(songs, state.sortOrder)
                )
            }
        }
    }

    private suspend fun queryAudioFiles(forceDeepScan: Boolean): List<Song> = withContext(Dispatchers.IO) {
        val songList = mutableListOf<Song>()
        val scannedPaths = mutableSetOf<String>()
        val context = getApplication<Application>().applicationContext
        
        val sharedPrefs = context.getSharedPreferences("music_app_prefs", android.content.Context.MODE_PRIVATE)
        val hasScannedBefore = sharedPrefs.getBoolean("has_scanned_before", false)
        val shouldDeepScan = forceDeepScan || !hasScannedBefore

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA
        )

        // Broad select of audio with duration within bounds, avoiding restrictive filters
        val selection = "${MediaStore.Audio.Media.DURATION} > ? AND ${MediaStore.Audio.Media.DURATION} < ?"
        val selectionArgs = arrayOf(
            "30000",   // 30 seconds in ms
            "360000"   // 6 minutes in ms
        )

        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"
        val queryUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        try {
            context.contentResolver.query(
                queryUri,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateAddedColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Unknown Track"
                    val artist = cursor.getString(artistColumn) ?: "Unknown Artist"
                    val albumId = cursor.getLong(albumIdColumn)
                    val durationMs = cursor.getLong(durationColumn)
                    val sizeBytes = cursor.getLong(sizeColumn)
                    val dateAddedSeconds = cursor.getLong(dateAddedColumn)
                    val pathOnDisk = cursor.getString(dataColumn)

                    val minutes = (durationMs / 1000) / 60
                    val seconds = (durationMs / 1000) % 60
                    val durationText = String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)

                    val sizeMb = sizeBytes / (1024.0 * 1024.0)
                    val dateAddedMs = dateAddedSeconds * 1000L

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val coverUrl = "content://media/external/audio/albumart/$albumId"

                    if (pathOnDisk != null) {
                        scannedPaths.add(pathOnDisk)
                    }

                    songList.add(
                        Song(
                            id = id.toString(),
                            title = title,
                            artist = if (artist.trim().lowercase(Locale.getDefault()) == "<unknown>") "Unknown Artist" else artist,
                            coverUrl = coverUrl,
                            streamUrl = contentUri.toString(),
                            sizeInMb = sizeMb,
                            dateAddedEpochMs = dateAddedMs,
                            duration = durationText
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Direct directory recursive scanning fallback
        if (shouldDeepScan) {
            try {
                val rootMusic = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC)
                val rootDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                val rootExternal = Environment.getExternalStorageDirectory()

                val targetDirs = listOf(rootMusic, rootDownloads, rootExternal).distinct()

                for (dir in targetDirs) {
                    if (dir.exists() && dir.isDirectory) {
                        scanDir(dir, songList, scannedPaths, context)
                    }
                }
                sharedPrefs.edit().putBoolean("has_scanned_before", true).apply()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        songList
    }

    private fun scanDir(dir: File, songList: MutableList<Song>, scannedPaths: MutableSet<String>, context: Context) {
        val files = dir.listFiles() ?: return
        for (file in files) {
            if (file.isDirectory) {
                if (file.name.equals("Android", ignoreCase = true) || file.name.startsWith(".")) {
                    continue
                }
                scanDir(file, songList, scannedPaths, context)
            } else if (file.isFile) {
                val absolutePath = file.absolutePath
                if (scannedPaths.contains(absolutePath)) continue

                val extension = file.extension.lowercase(Locale.getDefault())
                val isAudioFormat = extension in listOf(
                    "mp3", "m4a", "wav", "aac", "flac", "ogg", "opus", "mp4", "3gp", "amr", "mid", "midi", "wma"
                )

                if (isAudioFormat) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(absolutePath)
                        val durationStr = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        val durationMs = durationStr?.toLongOrNull() ?: 0L

                        if (durationMs > 30000L && durationMs < 360000L) {
                            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: file.nameWithoutExtension
                            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                            val sizeInMb = file.length() / (1024.0 * 1024.0)
                            val dateAddedEpochMs = file.lastModified()

                            val minutes = (durationMs / 1000) / 60
                            val seconds = (durationMs / 1000) % 60
                            val durationText = String.format(Locale.getDefault(), "%d:%02d", minutes, seconds)

                            val fileUri = Uri.fromFile(file).toString()

                            try {
                                MediaScannerConnection.scanFile(context, arrayOf(file.absolutePath), null, null)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }

                            songList.add(
                                Song(
                                    id = "local_${absolutePath.hashCode()}",
                                    title = title,
                                    artist = if (artist.trim().lowercase(Locale.getDefault()) == "<unknown>") "Unknown Artist" else artist,
                                    coverUrl = "",
                                    streamUrl = fileUri,
                                    sizeInMb = sizeInMb,
                                    dateAddedEpochMs = dateAddedEpochMs,
                                    duration = durationText
                                )
                            )
                            scannedPaths.add(absolutePath)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    } finally {
                        try {
                            retriever.release()
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }
            }
        }
    }

    private fun sortSongs(songs: List<Song>, order: SongSortOrder): List<Song> {
        return when (order) {
            SongSortOrder.NAME -> songs.sortedBy { it.title.lowercase() }
            SongSortOrder.SIZE -> songs.sortedByDescending { it.sizeInMb }
            SongSortOrder.DATE -> songs.sortedByDescending { it.dateAddedEpochMs }
        }
    }

    fun setSortOrder(order: SongSortOrder) {
        _uiState.update { state ->
            val sorted = sortSongs(state.originalSongs, order)
            state.copy(
                sortOrder = order,
                sortedSongs = sorted
            )
        }
    }

    fun playSong(song: Song) {
        if (playbackService == null) {
            val context = getApplication<Application>().applicationContext
            val intent = Intent(context, MusicPlaybackService::class.java)
            context.startService(intent)
            context.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
        
        playbackService?.playSong(song, _uiState.value.sortedSongs) ?: run {
            viewModelScope.launch {
                var retryCount = 0
                while (playbackService == null && retryCount < 10) {
                    delay(100)
                    retryCount++
                }
                playbackService?.playSong(song, _uiState.value.sortedSongs)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        playbackService?.seekTo(positionMs)
    }

    fun togglePlayPause() {
        if (playbackService == null && _uiState.value.currentSong != null) {
            _uiState.value.currentSong?.let { playSong(it) }
        } else {
            playbackService?.togglePlayPause()
        }
    }

    fun nextSong() {
        playbackService?.nextSong()
    }

    fun previousSong() {
        playbackService?.previousSong()
    }

    fun expandNowPlaying() {
        _uiState.update { it.copy(isExpanded = true) }
    }

    fun collapseNowPlaying() {
        _uiState.update { it.copy(isExpanded = false) }
    }

    fun toggleHighQuality(enabled: Boolean) {
        _uiState.update { it.copy(highQualityEnabled = enabled) }
        savePrefs()
    }

    fun toggleOfflinePlayback(enabled: Boolean) {
        _uiState.update { it.copy(offlinePlaybackEnabled = enabled) }
        savePrefs()
    }

    fun toggleDynamicIsland(enabled: Boolean) {
        _uiState.update { it.copy(dynamicIslandEnabled = enabled) }
        savePrefs()
        checkOverlayPermission()
    }

    fun setDynamicIslandPlacement(placement: DynamicIslandPlacement) {
        _uiState.update { it.copy(dynamicIslandPlacement = placement) }
        savePrefs()
    }

    fun setDynamicIslandOffset(offset: Float) {
        _uiState.update { it.copy(dynamicIslandOffset = offset) }
        savePrefs()
    }
    
    fun setDynamicIslandOffsetX(offsetX: Float) {
        _uiState.update { it.copy(dynamicIslandOffsetX = offsetX) }
        savePrefs()
    }

    fun setDynamicIslandWidthPercent(percent: Float) {
        _uiState.update { it.copy(dynamicIslandWidthPercent = percent) }
        savePrefs()
    }

    fun setDynamicIslandHeightPercent(percent: Float) {
        _uiState.update { it.copy(dynamicIslandHeightPercent = percent) }
        savePrefs()
    }

    private fun savePrefs() {
        val prefs = getApplication<Application>().getSharedPreferences("music_app_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putBoolean("di_enabled", _uiState.value.dynamicIslandEnabled)
            putString("di_placement", _uiState.value.dynamicIslandPlacement.name)
            putFloat("di_offset_y", _uiState.value.dynamicIslandOffset)
            putFloat("di_offset_x", _uiState.value.dynamicIslandOffsetX)
            putFloat("di_width", _uiState.value.dynamicIslandWidthPercent)
            putFloat("di_height", _uiState.value.dynamicIslandHeightPercent)
            apply()
        }
    }
    
    private fun loadPrefs() {
        val prefs = getApplication<Application>().getSharedPreferences("music_app_prefs", Context.MODE_PRIVATE)
        _uiState.update { 
            it.copy(
                dynamicIslandEnabled = prefs.getBoolean("di_enabled", true),
                dynamicIslandPlacement = try { DynamicIslandPlacement.valueOf(prefs.getString("di_placement", "AUTOMATIC_CAMERA_CUTOUT") ?: "AUTOMATIC_CAMERA_CUTOUT") } catch (e: Exception) { DynamicIslandPlacement.AUTOMATIC_CAMERA_CUTOUT },
                dynamicIslandOffset = prefs.getFloat("di_offset_y", 0f),
                dynamicIslandOffsetX = prefs.getFloat("di_offset_x", 0f),
                dynamicIslandWidthPercent = prefs.getFloat("di_width", 100f),
                dynamicIslandHeightPercent = prefs.getFloat("di_height", 100f)
            )
        }
    }


    override fun onCleared() {
        super.onCleared()
        if (isBound) {
            try {
                val context = getApplication<Application>().applicationContext
                context.unbindService(serviceConnection)
            } catch (e: Exception) {
                e.printStackTrace()
            }
            isBound = false
        }
        serviceJob?.cancel()
    }
}

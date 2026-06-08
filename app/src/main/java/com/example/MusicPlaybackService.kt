package com.example

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class MusicPlaybackService : Service() {

    private val binder = LocalBinder()

    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var progressJob: Job? = null

    // Observe state from ViewModel
    private val _serviceState = MutableStateFlow(ServiceState())
    val serviceState: StateFlow<ServiceState> = _serviceState.asStateFlow()

    data class ServiceState(
        val currentSong: Song? = null,
        val isPlaying: Boolean = false,
        val currentPositionMs: Long = 0L,
        val durationMs: Long = 0L,
        val queue: List<Song> = emptyList()
    )

    inner class LocalBinder : Binder() {
        fun getService(): MusicPlaybackService = this@MusicPlaybackService
    }

    override fun onBind(intent: Intent?): IBinder {
        return binder
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        setupMediaSession()
    }

    private fun setupMediaSession() {
        mediaSession = MediaSession(this, "MusicPlaybackService").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    togglePlayPause()
                }

                override fun onPause() {
                    togglePlayPause()
                }

                override fun onSkipToNext() {
                    nextSong()
                }

                override fun onSkipToPrevious() {
                    previousSong()
                }

                override fun onStop() {
                    stopService()
                }

                override fun onSeekTo(pos: Long) {
                    this@MusicPlaybackService.seekTo(pos)
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_TOGGLE -> togglePlayPause()
            ACTION_NEXT -> nextSong()
            ACTION_PREVIOUS -> previousSong()
            ACTION_STOP -> stopService()
        }
        return START_NOT_STICKY
    }

    fun playSong(song: Song, queue: List<Song>) {
        _serviceState.update {
            it.copy(
                currentSong = song,
                isPlaying = true,
                currentPositionMs = 0L,
                durationMs = 0L,
                queue = queue
            )
        }

        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaPlayer = null
        stopProgressUpdater()

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(applicationContext, Uri.parse(song.streamUrl))
                prepare()
                start()
                val duration = duration.toLong()
                _serviceState.update { it.copy(durationMs = duration) }
                startProgressUpdater()
                setOnCompletionListener {
                    nextSong()
                }
            }
            updateMediaSessionMetadata()
            updateMediaSessionState()
            showNotification()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun togglePlayPause() {
        val current = _serviceState.value
        val song = current.currentSong ?: return
        val currentIsPlaying = current.isPlaying

        _serviceState.update { it.copy(isPlaying = !currentIsPlaying) }

        try {
            if (currentIsPlaying) {
                mediaPlayer?.pause()
            } else {
                if (mediaPlayer == null) {
                    playSong(song, current.queue)
                } else {
                    mediaPlayer?.start()
                }
            }
            updateMediaSessionState()
            showNotification()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun nextSong() {
        val current = _serviceState.value
        val songsList = current.queue
        val currentSong = current.currentSong
        val currentIdx = songsList.indexOf(currentSong)
        if (currentIdx >= 0 && songsList.isNotEmpty()) {
            val nextIdx = (currentIdx + 1) % songsList.size
            playSong(songsList[nextIdx], songsList)
        }
    }

    fun previousSong() {
        val current = _serviceState.value
        val songsList = current.queue
        val currentSong = current.currentSong
        val currentIdx = songsList.indexOf(currentSong)
        if (currentIdx > 0 && songsList.isNotEmpty()) {
            playSong(songsList[currentIdx - 1], songsList)
        } else if (songsList.isNotEmpty()) {
            playSong(songsList.last(), songsList)
        }
    }

    fun seekTo(positionMs: Long) {
        mediaPlayer?.let {
            it.seekTo(positionMs.toInt())
            _serviceState.update { state -> state.copy(currentPositionMs = positionMs) }
            updateMediaSessionState()
        }
    }

    private fun startProgressUpdater() {
        progressJob?.cancel()
        progressJob = serviceScope.launch {
            while (isActive) {
                mediaPlayer?.let { player ->
                    if (player.isPlaying) {
                        val currentPos = player.currentPosition.toLong()
                        _serviceState.update { it.copy(currentPositionMs = currentPos) }
                        if (currentPos % 1000L < 150L) { // Every ~1 sec, update media session
                            updateMediaSessionState()
                        }
                    }
                }
                delay(100L)
            }
        }
    }

    private fun stopProgressUpdater() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun loadAlbumArt(context: Context, song: Song): android.graphics.Bitmap? {
        if (!song.coverUrl.isNullOrEmpty() && song.coverUrl.contains("content://")) {
            try {
                val uri = Uri.parse(song.coverUrl)
                context.contentResolver.openInputStream(uri).use { inputStream ->
                    if (inputStream != null) {
                        return android.graphics.BitmapFactory.decodeStream(inputStream)
                    }
                }
            } catch (e: Exception) {
                // Fail silently and use fallback
            }
        }
        try {
            return android.graphics.BitmapFactory.decodeResource(context.resources, R.drawable.app_image)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return null
    }

    private fun updateMediaSessionMetadata() {
        val song = _serviceState.value.currentSong ?: return
        val artBitmap = loadAlbumArt(this, song)
        val metadataBuilder = android.media.MediaMetadata.Builder()
            .putString(android.media.MediaMetadata.METADATA_KEY_TITLE, song.title)
            .putString(android.media.MediaMetadata.METADATA_KEY_ARTIST, song.artist)
            .putLong(android.media.MediaMetadata.METADATA_KEY_DURATION, _serviceState.value.durationMs)
        
        if (artBitmap != null) {
            metadataBuilder.putBitmap(android.media.MediaMetadata.METADATA_KEY_ALBUM_ART, artBitmap)
            metadataBuilder.putBitmap(android.media.MediaMetadata.METADATA_KEY_DISPLAY_ICON, artBitmap)
        }
        
        mediaSession?.setMetadata(metadataBuilder.build())
    }

    private fun updateMediaSessionState() {
        val state = _serviceState.value
        val playState = if (state.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        
        val stateBuilder = PlaybackState.Builder()
            .setActions(
                PlaybackState.ACTION_PLAY or
                PlaybackState.ACTION_PAUSE or
                PlaybackState.ACTION_PLAY_PAUSE or
                PlaybackState.ACTION_SKIP_TO_NEXT or
                PlaybackState.ACTION_SKIP_TO_PREVIOUS or
                PlaybackState.ACTION_SEEK_TO or
                PlaybackState.ACTION_STOP
            )
            .setState(playState, state.currentPositionMs, 1.0f)
            
        mediaSession?.setPlaybackState(stateBuilder.build())
    }

    private fun showNotification() {
        val state = _serviceState.value
        val song = state.currentSong ?: return

        // PendingIntent to launch the app UI on click
        val clickIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val clickPendingIntent = PendingIntent.getActivity(
            this, 0, clickIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Actions intents
        val prevPending = createPendingIntent(ACTION_PREVIOUS)
        val togglePending = createPendingIntent(ACTION_TOGGLE)
        val nextPending = createPendingIntent(ACTION_NEXT)
        val stopPending = createPendingIntent(ACTION_STOP)

        val isPlaying = state.isPlaying
        val playPauseIcon = if (isPlaying) R.drawable.ic_pause else R.drawable.ic_play
        val playPauseTitle = if (isPlaying) "Pause" else "Play"

        // Build notification using Notification.Builder for maximum system standard and zero dependencies
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            Notification.Builder(this)
        }

        val artBitmap = loadAlbumArt(this, song)

        builder.apply {
            setContentTitle(song.title)
            setContentText(song.artist)
            setSmallIcon(R.drawable.ic_play)
            setContentIntent(clickPendingIntent)
            setOngoing(isPlaying)
            setVisibility(Notification.VISIBILITY_PUBLIC) // Shows controls on Lockscreen/Secure screens
            if (artBitmap != null) {
                setLargeIcon(artBitmap)
            }
            
            // Add custom high-quality modern material vector actions
            addAction(Notification.Action.Builder(R.drawable.ic_prev, "Previous", prevPending).build())
            addAction(Notification.Action.Builder(playPauseIcon, playPauseTitle, togglePending).build())
            addAction(Notification.Action.Builder(R.drawable.ic_next, "Next", nextPending).build())
            addAction(Notification.Action.Builder(R.drawable.ic_stop, "Stop", stopPending).build())
        }

        // Configure MediaStyle
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val mediaStyle = Notification.MediaStyle()
                .setMediaSession(mediaSession?.sessionToken)
                .setShowActionsInCompactView(0, 1, 2)
            builder.setStyle(mediaStyle)
        }

        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createPendingIntent(actionStr: String): PendingIntent {
        val intent = Intent(this, MusicPlaybackService::class.java).apply { action = actionStr }
        return PendingIntent.getService(
            this, actionStr.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stopService() {
        stopProgressUpdater()
        try {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        }
        mediaPlayer = null

        _serviceState.update {
            it.copy(isPlaying = false)
        }

        mediaSession?.isActive = false
        mediaSession?.release()

        stopForeground(true)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Music Playback Controls",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows controls for active offline music streaming"
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopService()
        serviceScope.cancel()
    }

    companion object {
        const val NOTIFICATION_ID = 404
        const val CHANNEL_ID = "offline_music_channel"

        const val ACTION_PLAY = "com.example.musicapp.ACTION_PLAY"
        const val ACTION_TOGGLE = "com.example.musicapp.ACTION_TOGGLE"
        const val ACTION_NEXT = "com.example.musicapp.ACTION_NEXT"
        const val ACTION_PREVIOUS = "com.example.musicapp.ACTION_PREVIOUS"
        const val ACTION_STOP = "com.example.musicapp.ACTION_STOP"
    }
}

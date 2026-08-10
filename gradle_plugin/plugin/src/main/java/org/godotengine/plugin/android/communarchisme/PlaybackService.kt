package org.godotengine.plugin.android.communarchisme

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import androidx.media.session.MediaButtonReceiver

/**
 * Foreground Service qui joue REELLEMENT l'audio (via MediaPlayer), affiche la
 * notification persistante, et expose les controles via MediaSession (lockscreen).
 *
 * L'audio est lu depuis un chemin de fichier natif absolu (pas un res:// Godot) --
 * voir Communarchisme.playSong(). Ce chemin doit deja exister sur le disque
 * (extrait au prealable cote GDScript vers OS.get_user_data_dir()).
 */
class PlaybackService : Service() {

    inner class LocalBinder : Binder() {
        fun getService(): PlaybackService = this@PlaybackService
    }

    private val binder = LocalBinder()
    private lateinit var mediaSession: MediaSessionCompat
    private var plugin: Communarchisme? = null

    private var mediaPlayer: MediaPlayer? = null
    private var currentPath: String? = null

    companion object {
        private const val CHANNEL_ID = "communarchisme_playback"
        private const val NOTIF_ID = 1
    }

    override fun onCreate() {
        super.onCreate()
        mediaSession = MediaSessionCompat(this, "CommunarchismeSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { resumePlayback() }
                override fun onPause() { pausePlayback() }
            })
            isActive = true
        }
        startForeground(NOTIF_ID, buildNotification(false))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder = binder

    // Appele par Communarchisme.kt juste apres le bind, pour pouvoir relayer les
    // changements d'etat (notif/lockscreen/fin de piste) jusqu'a GDScript.
    fun setPlugin(plugin: Communarchisme) {
        this.plugin = plugin
    }

    private fun notifyToggle(isPlaying: Boolean) {
        plugin?.onToggleRequested(isPlaying)
    }

    // --- Controle de lecture ---------------------------------------------------

    fun playSong(path: String) {
        if (path != currentPath || mediaPlayer == null) {
            mediaPlayer?.release()
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(path)
                setOnCompletionListener {
                    updateState(false)
                    notifyToggle(false)
                }
                prepare()
                seekTo(0)
                start()
            }
            currentPath = path
        } else {
            mediaPlayer?.seekTo(0)
            mediaPlayer?.start()
        }
        updateState(true)
        // Pas de notifyToggle ici : cet appel vient deja de GDScript, pas besoin
        // de le relayer vers lui-meme.
    }

    fun pausePlayback() {
        if (mediaPlayer?.isPlaying == true) {
            mediaPlayer?.pause()
        }
        updateState(false)
        notifyToggle(false)
    }

    private fun resumePlayback() {
        if (mediaPlayer != null) {
            mediaPlayer?.seekTo(0)
            mediaPlayer?.start()
            updateState(true)
            notifyToggle(true)
        }
    }

    // --- Notification / MediaSession -------------------------------------------

    fun updateState(isPlaying: Boolean) {
        val state = PlaybackStateCompat.Builder()
            .setActions(PlaybackStateCompat.ACTION_PLAY or PlaybackStateCompat.ACTION_PAUSE)
            .setState(
                if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                1f
            ).build()
        mediaSession.setPlaybackState(state)
        startForeground(NOTIF_ID, buildNotification(isPlaying))
    }

    private fun buildNotification(isPlaying: Boolean): Notification {
        createChannelIfNeeded()

        // TODO: remplacer par des icones monochromes custom (res/drawable/) avant prod.
        val playPauseIcon =
            if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play

        val playPauseAction = NotificationCompat.Action(
            playPauseIcon, "Play/Pause",
            MediaButtonReceiver.buildMediaButtonPendingIntent(
                this, PlaybackStateCompat.ACTION_PLAY_PAUSE
            )
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Communarchisme")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .addAction(playPauseAction)
            .setStyle(
                MediaStyle()
                    .setMediaSession(mediaSession.sessionToken)
                    .setShowActionsInCompactView(0)
            )
            .setOngoing(isPlaying)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "Lecture audio", NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        mediaPlayer?.release()
        mediaPlayer = null
        mediaSession.release()
        super.onDestroy()
    }
}

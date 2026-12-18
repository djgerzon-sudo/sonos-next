package com.partyrockers.appsonos.playback

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.media.app.NotificationCompat.MediaStyle
import android.support.v4.media.session.MediaSessionCompat
import com.partyrockers.appsonos.MainActivity
import com.partyrockers.appsonos.R
import com.partyrockers.appsonos.sonos.LocalHttpServer

/**
 * Servicio en primer plano que mantiene viva la sesión multimedia y el servidor
 * HTTP que Sonos utiliza para leer los archivos del teléfono.
 */
class PlaybackSessionService : Service() {
    private lateinit var mediaSession: MediaSessionCompat

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        mediaSession = MediaSessionCompat(this, "SonosNextSession").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { PlaybackSessionBridge.onPlayPause?.invoke() }
                override fun onPause() { PlaybackSessionBridge.onPlayPause?.invoke() }
                override fun onSkipToNext() { PlaybackSessionBridge.onNext?.invoke() }
                override fun onSkipToPrevious() { PlaybackSessionBridge.onPrevious?.invoke() }
            })
            isActive = true
        }
        PlaybackSessionBridge.session = mediaSession
        startForeground(NOTIFICATION_ID, buildNotification("Sonos Next", "Listo para reproducir"))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> PlaybackSessionBridge.onPlayPause?.invoke()
            ACTION_NEXT -> PlaybackSessionBridge.onNext?.invoke()
            ACTION_PREVIOUS -> PlaybackSessionBridge.onPrevious?.invoke()
        }
        return START_STICKY
    }

    fun refreshNotification(title: String, artist: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(title, artist))
    }

    private fun buildNotification(title: String, artist: String): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(title)
            .setContentText(artist)
            .setContentIntent(openApp)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .addAction(android.R.drawable.ic_media_previous, "Anterior", servicePendingIntent(ACTION_PREVIOUS, 1))
            .addAction(android.R.drawable.ic_media_pause, "Play/Pausa", servicePendingIntent(ACTION_PLAY_PAUSE, 2))
            .addAction(android.R.drawable.ic_media_next, "Siguiente", servicePendingIntent(ACTION_NEXT, 3))
            .setStyle(MediaStyle().setMediaSession(mediaSession.sessionToken).setShowActionsInCompactView(0, 1, 2))
            .build()
    }

    private fun servicePendingIntent(action: String, requestCode: Int): PendingIntent =
        PendingIntent.getService(
            this, requestCode, Intent(this, PlaybackSessionService::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Reproducción Sonos Next", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        PlaybackSessionBridge.session = null
        mediaSession.release()
        streamServer.stop()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "sonos_next_playback"
        const val NOTIFICATION_ID = 4201
        const val ACTION_PLAY_PAUSE = "com.partyrockers.appsonos.PLAY_PAUSE"
        const val ACTION_NEXT = "com.partyrockers.appsonos.NEXT"
        const val ACTION_PREVIOUS = "com.partyrockers.appsonos.PREVIOUS"
        val streamServer = LocalHttpServer()
    }
}

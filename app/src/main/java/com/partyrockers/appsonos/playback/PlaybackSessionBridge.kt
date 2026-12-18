package com.partyrockers.appsonos.playback

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media.session.MediaButtonReceiver
import androidx.media.VolumeProviderCompat
import android.media.AudioManager
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import com.partyrockers.appsonos.data.Track

/**
 * Puente entre PlayerViewModel y la sesión multimedia del sistema.
 * La sesión recibe controles Bluetooth, auriculares y pantalla bloqueada.
 */
object PlaybackSessionBridge {
    @Volatile var onPlayPause: (() -> Unit)? = null
    @Volatile var onNext: (() -> Unit)? = null
    @Volatile var onPrevious: (() -> Unit)? = null
    @Volatile var onVolume: ((Int) -> Unit)? = null
    @Volatile var session: MediaSessionCompat? = null
    @Volatile private var remoteVolumeProvider: VolumeProviderCompat? = null
    @Volatile private var lastTrack: Track? = null
    @Volatile private var lastPlaying: Boolean = false
    @Volatile private var lastSonosActive: Boolean = false
    @Volatile private var lastVolume: Int = 50

    fun attach(mediaSession: MediaSessionCompat) {
        session = mediaSession
        publish(lastTrack, lastPlaying, lastSonosActive, lastVolume)
    }

    fun start(context: Context) {
        ContextCompat.startForegroundService(
            context,
            android.content.Intent(context, PlaybackSessionService::class.java),
        )
    }

    fun publish(track: Track?, playing: Boolean, sonosActive: Boolean, volume: Int) {
        lastTrack = track
        lastPlaying = playing
        lastSonosActive = sonosActive
        lastVolume = volume.coerceIn(0, 100)
        val mediaSession = session ?: return
        if (track == null) {
            mediaSession.setMetadata(null)
        } else {
            mediaSession.setMetadata(
                MediaMetadataCompat.Builder()
                    .putString(MediaMetadataCompat.METADATA_KEY_TITLE, track.title)
                    .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, track.artist)
                    .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, track.album)
                    .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, track.durationSeconds * 1000L)
                    .build(),
            )
        }
        val actions = PlaybackStateCompat.ACTION_PLAY or
            PlaybackStateCompat.ACTION_PAUSE or
            PlaybackStateCompat.ACTION_PLAY_PAUSE or
            PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
            PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS
        mediaSession.setPlaybackState(
            PlaybackStateCompat.Builder()
                .setActions(actions)
                .setState(
                    if (playing) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED,
                    PlaybackStateCompat.PLAYBACK_POSITION_UNKNOWN,
                    if (playing) 1f else 0f,
                )
                .build(),
        )
        if (sonosActive) {
            val provider = object : VolumeProviderCompat(VOLUME_CONTROL_ABSOLUTE, 100, volume.coerceIn(0, 100)) {
                override fun onSetVolumeTo(volume: Int) {
                    onVolume?.invoke(volume.coerceIn(0, 100))
                }
                override fun onAdjustVolume(direction: Int) {
                    val next = (currentVolume + direction * 5).coerceIn(0, 100)
                    onVolume?.invoke(next)
                }
            }
            remoteVolumeProvider = provider
            mediaSession.setPlaybackToRemote(provider)
        } else {
            remoteVolumeProvider = null
            mediaSession.setPlaybackToLocal(AudioManager.STREAM_MUSIC)
        }
    }
}
